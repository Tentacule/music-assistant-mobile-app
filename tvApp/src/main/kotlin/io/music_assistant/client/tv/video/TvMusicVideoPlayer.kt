package io.music_assistant.client.tv.video

import android.view.Gravity
import android.view.TextureView
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import io.music_assistant.client.data.model.client.items.MusicVideo
import kotlinx.coroutines.delay
import org.koin.compose.koinInject

/** How often the video is brought back in step with the player. */
private const val SYNC_INTERVAL_MS = 250L

/**
 * The least time between two seeks: a seek makes ExoPlayer load again, and a new seek before it
 * is ready would only restart that load.
 */
private const val SEEK_COOLDOWN_MS = 2_000L

/** Seconds before the expiry of a video URL at which a new one is asked for. */
private const val RENEW_BEFORE_EXPIRY_S = 60L
private const val MS_PER_SECOND = 1000L

/**
 * The muted picture of a music video (fork), in step with the player that plays its audio:
 * [playerPosition] (read on every check, so it must be interpolated, not ticked) and [playing]
 * are the player's. While [holdAt] gives a position (a seek on its way, or a player that waits
 * for its audio after one), the picture waits there, paused, instead of chasing a position that
 * jumps. Shows nothing while the video loads or when the server can not give one, so the caller
 * keeps its artwork behind it until [onFirstFrame]: a picture narrower than the screen (4:3) would
 * leave the edges of that artwork on its sides.
 */
@OptIn(UnstableApi::class)
@Composable
fun TvMusicVideoPlayer(
    video: MusicVideo,
    playerPosition: () -> Double,
    playing: Boolean,
    holdAt: () -> Double? = { null },
    onFirstFrame: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    // A new video gets a new player and a new view: one reused from the last video kept its
    // picture behind the new one, and drew the new one at its size in a corner.
    key(video.provider, video.itemId) {
        VideoPicture(video, playerPosition, playing, holdAt, onFirstFrame, modifier)
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoPicture(
    video: MusicVideo,
    playerPosition: () -> Double,
    playing: Boolean,
    holdAt: () -> Double?,
    onFirstFrame: () -> Unit,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val musicVideos: TvMusicVideos = koinInject()
    val source by produceState<MusicVideoSource?>(null, video.provider, video.itemId) {
        while (true) {
            val loaded = musicVideos.source(video.itemId, video.provider) ?: return@produceState
            value = loaded
            val renewInMs = (loaded.expiresAt - RENEW_BEFORE_EXPIRY_S) * MS_PER_SECOND - System.currentTimeMillis()
            if (renewInMs <= 0) return@produceState
            delay(renewInMs)
        }
    }
    val player = remember {
        ExoPlayer.Builder(context).build().apply { volume = 0f }
    }
    DisposableEffect(player) { onDispose { player.release() } }
    val isPlaying by rememberUpdatedState(playing)
    val currentPlayerPosition by rememberUpdatedState(playerPosition)
    val currentHoldAt by rememberUpdatedState(holdAt)
    val currentOnFirstFrame by rememberUpdatedState(onFirstFrame)
    // where a remuxed stream started in the item: its position counts from there
    var remuxStart by remember { mutableDoubleStateOf(0.0) }

    fun load(url: String, hls: Boolean) {
        val item = MediaItem.Builder().setUri(url)
            .apply { if (hls) setMimeType(MimeTypes.APPLICATION_M3U8) }
            .build()
        player.setMediaItem(item)
        player.prepare()
    }

    LaunchedEffect(source) {
        val current = source ?: return@LaunchedEffect
        remuxStart = 0.0
        if (current.isRemux) {
            // a remuxed stream starts where the player is
            remuxStart = currentPlayerPosition()
            load(MusicVideoSync.remuxUrlAt(current.url, remuxStart), hls = false)
        } else {
            load(current.url, current.isHls)
        }
        var lastSeekAt = 0L
        while (true) {
            val ready = player.playbackState == Player.STATE_READY
            val hold = currentHoldAt()
            val action = MusicVideoSync.decide(
                MusicVideoSync.State(
                    playerPosition = hold ?: currentPlayerPosition(),
                    playerPlaying = isPlaying && hold == null,
                    videoPosition = remuxStart + player.currentPosition / MS_PER_SECOND.toDouble(),
                    seekable = current.seekable,
                ),
            )
            action.restartAt?.let { start ->
                remuxStart = start
                load(MusicVideoSync.remuxUrlAt(current.url, start), hls = false)
            }
            val now = System.currentTimeMillis()
            // a video still loading has no position to judge, and a seek needs time to land; a
            // paused video only shows a frame, and ExoPlayer folds seeks that come in a row
            val canSeek = !action.play || (ready && now - lastSeekAt >= SEEK_COOLDOWN_MS)
            if (action.seekTo != null && canSeek) {
                player.seekTo(((action.seekTo - remuxStart) * MS_PER_SECOND).toLong().coerceAtLeast(0))
                lastSeekAt = now
            }
            player.setPlaybackSpeed(if (ready) action.speed.toFloat() else 1f)
            player.playWhenReady = action.play
            delay(SYNC_INTERVAL_MS)
        }
    }

    if (source != null) {
        // a TextureView draws like any view, so the Compose layers around it can not hide it
        AndroidView(
            modifier = modifier,
            factory = {
                AspectRatioFrameLayout(it).apply {
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    val texture = TextureView(it)
                    addView(texture, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT, Gravity.CENTER))
                    player.setVideoTextureView(texture)
                    player.addListener(
                        object : Player.Listener {
                            override fun onRenderedFirstFrame() = currentOnFirstFrame()

                            override fun onVideoSizeChanged(videoSize: VideoSize) {
                                if (videoSize.height > 0) {
                                    setAspectRatio(videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height)
                                }
                            }
                        },
                    )
                }
            },
        )
    }
}
