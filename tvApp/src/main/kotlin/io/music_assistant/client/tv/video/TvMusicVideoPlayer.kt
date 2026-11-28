package io.music_assistant.client.tv.video

import android.view.Gravity
import android.view.TextureView
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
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

/** Seconds before the expiry of a video URL at which a new one is asked for. */
private const val RENEW_BEFORE_EXPIRY_S = 60L
private const val MS_PER_SECOND = 1000L

/**
 * The muted picture of a music video (fork), in step with the player that plays its audio:
 * [positionSec] and [playing] are the player's. Shows nothing while the video loads or when the
 * server can not give one, so the caller keeps its artwork behind it.
 */
@OptIn(UnstableApi::class)
@Composable
fun TvMusicVideoPlayer(
    video: MusicVideo,
    positionSec: State<Double>,
    playing: Boolean,
    modifier: Modifier = Modifier,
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
            remuxStart = positionSec.value
            load(MusicVideoSync.remuxUrlAt(current.url, remuxStart), hls = false)
        } else {
            load(current.url, current.isHls)
        }
        while (true) {
            val action = MusicVideoSync.decide(
                MusicVideoSync.State(
                    playerPosition = positionSec.value,
                    playerPlaying = isPlaying,
                    videoPosition = remuxStart + player.currentPosition / MS_PER_SECOND.toDouble(),
                    seekable = current.seekable,
                ),
            )
            action.restartAt?.let { start ->
                remuxStart = start
                load(MusicVideoSync.remuxUrlAt(current.url, start), hls = false)
            }
            action.seekTo?.let { target ->
                player.seekTo(((target - remuxStart) * MS_PER_SECOND).toLong().coerceAtLeast(0))
            }
            player.setPlaybackSpeed(action.speed.toFloat())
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
