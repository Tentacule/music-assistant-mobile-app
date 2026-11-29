package io.music_assistant.client.tv

import io.music_assistant.client.data.MainDataSource
import io.music_assistant.client.data.model.client.PlayerData
import io.music_assistant.client.ui.compose.common.action.PlayerAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * The remote's relative seeks (the >> and << keys, Left/Right on the Now playing timeline).
 *
 * Every press moves a target, shown at once; one absolute seek goes out when the presses stop.
 * Sending one seek per press restarted the stream each time, and each seek counted from a
 * position that the last one had not reached yet, so the audio and the picture of a music video
 * jumped back and forth. The target stays shown until the player reports it.
 */
class TvSeeker(private val dataSource: MainDataSource) {
    /** A target the player has not reached yet; [key] is the position key of its player. */
    data class Pending(val key: String, val targetSec: Double)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val _pending = MutableStateFlow<Pending?>(null)
    val pending: StateFlow<Pending?> = _pending.asStateFlow()
    private var job: Job? = null

    /** Moves the target of [data] by [offsetSec]; false when its content cannot seek. */
    fun seekBy(data: PlayerData, offsetSec: Double): Boolean {
        val key = data.positionKey ?: return false
        if (!data.canSeekContent) return false
        val duration = data.player.currentMedia?.duration?.takeIf { it > 0 }
        val from = _pending.value?.takeIf { it.key == key }?.targetSec ?: position(data, key)
        val target = (from + offsetSec).coerceAtLeast(0.0)
            .let { t -> duration?.let { t.coerceAtMost((it - END_MARGIN_SEC).coerceAtLeast(0.0)) } ?: t }
        _pending.value = Pending(key, target)
        job?.cancel()
        job = scope.launch {
            delay(COMMIT_DELAY_MS)
            dataSource.playerAction(data, PlayerAction.SeekTo(target.toLong()))
            // Keep showing the target until the player reports it, or give up.
            val sentAt = System.currentTimeMillis()
            while (System.currentTimeMillis() - sentAt < REACH_TIMEOUT_MS) {
                val now = dataSource.positionTracker.effectiveSec(key)
                if (now != null && abs(now - target) <= REACHED_TOLERANCE_SEC) break
                delay(POLL_MS)
            }
            _pending.value = null
        }
        return true
    }

    private fun position(data: PlayerData, key: String): Double =
        dataSource.positionTracker.effectiveSec(key) ?: data.queueInfo?.elapsedTime ?: 0.0

    private companion object {
        /** How long after the last press the seek goes out. */
        const val COMMIT_DELAY_MS = 600L

        /** How long the target waits for the player to report it. */
        const val REACH_TIMEOUT_MS = 5_000L
        const val REACHED_TOLERANCE_SEC = 1.5
        const val POLL_MS = 100L

        /** A seek to the very end would skip to the next item. */
        const val END_MARGIN_SEC = 1.0
    }
}
