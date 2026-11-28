package io.music_assistant.client.tv.video

import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sign

/**
 * Keeps the muted picture of a music video in step with the player that plays its audio (fork).
 *
 * The player position is the reference: the video seeks when it is far off, and plays slightly
 * faster or slower when it is close, so the picture never jumps for a small drift. The same rules
 * as the web frontend (`music_video_sync.ts`).
 */
object MusicVideoSync {
    /** Seconds of drift above which the video seeks instead of changing its speed. */
    const val SEEK_DRIFT = 0.3

    /** Seconds of drift below which the video plays at normal speed. */
    const val IN_SYNC_DRIFT = 0.04

    /** Seconds of drift above which a remuxed stream, which cannot seek, is restarted. */
    const val RESTART_DRIFT = 2.0

    /** The most the playback speed moves away from 1 to catch up. */
    const val MAX_SPEED_CHANGE = 0.05

    private const val SPEED_PER_SECOND = 0.5

    data class State(
        /** Where the player is in the item, in seconds. */
        val playerPosition: Double,
        val playerPlaying: Boolean,
        /** Where the video is, in seconds from the start of the item. */
        val videoPosition: Double,
        /** Whether the video can seek by itself (false for a remuxed file). */
        val seekable: Boolean,
    )

    data class Action(
        val play: Boolean,
        val speed: Double = 1.0,
        /** Seek the video to this position, when set. */
        val seekTo: Double? = null,
        /** Reload a stream that cannot seek from this position, when set. */
        val restartAt: Double? = null,
    )

    /** Returns what the video has to do to follow the player. */
    fun decide(state: State): Action {
        val drift = state.playerPosition - state.videoPosition
        val distance = abs(drift)
        return when {
            !state.playerPlaying ->
                // a paused player shows its frame: only a seekable video moves to it
                Action(play = false, seekTo = state.playerPosition.takeIf { state.seekable && distance > SEEK_DRIFT })
            !state.seekable && distance > RESTART_DRIFT -> Action(play = true, restartAt = state.playerPosition)
            state.seekable && distance > SEEK_DRIFT -> Action(play = true, seekTo = state.playerPosition)
            distance <= IN_SYNC_DRIFT -> Action(play = true)
            else -> Action(play = true, speed = 1 + sign(drift) * min(MAX_SPEED_CHANGE, distance * SPEED_PER_SECOND))
        }
    }

    /** Returns the URL that starts a remuxed music video at [start] seconds. */
    fun remuxUrlAt(url: String, start: Double): String {
        if (start <= 0) return url
        val separator = if ("?" in url) "&" else "?"
        return "$url${separator}start=${"%.3f".format(java.util.Locale.ROOT, start)}"
    }
}
