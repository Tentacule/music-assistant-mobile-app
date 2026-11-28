package io.music_assistant.client.tv.video

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MusicVideoSyncTest {
    private fun playing(videoPosition: Double, seekable: Boolean = true) =
        MusicVideoSync.decide(MusicVideoSync.State(100.0, true, videoPosition, seekable))

    @Test
    fun aVideoInStepPlaysAtNormalSpeed() {
        assertEquals(MusicVideoSync.Action(play = true), playing(100.0 - MusicVideoSync.IN_SYNC_DRIFT / 2))
    }

    @Test
    fun aVideoSlightlyOffChangesItsSpeedWithinTheLimit() {
        val behind = playing(99.9)
        val ahead = playing(100.1)
        assertTrue(behind.speed > 1.0)
        assertTrue(ahead.speed < 1.0)
        assertNull(behind.seekTo)
        assertTrue(behind.speed - 1.0 <= MusicVideoSync.MAX_SPEED_CHANGE)
    }

    @Test
    fun aVideoFarOffSeeksToThePlayer() {
        assertEquals(100.0, playing(100.0 - MusicVideoSync.SEEK_DRIFT - 1).seekTo)
    }

    @Test
    fun aRemuxedVideoRestartsOnlyWhenFarOff() {
        assertEquals(100.0, playing(100.0 - MusicVideoSync.RESTART_DRIFT - 1, seekable = false).restartAt)
        val near = playing(100.0 - MusicVideoSync.SEEK_DRIFT - 0.5, seekable = false)
        assertNull(near.restartAt)
        assertNull(near.seekTo)
        assertTrue(near.speed > 1.0)
    }

    @Test
    fun aPausedPlayerPausesTheVideoOnItsFrame() {
        assertEquals(
            MusicVideoSync.Action(play = false, seekTo = 42.0),
            MusicVideoSync.decide(MusicVideoSync.State(42.0, false, 10.0, true)),
        )
        assertEquals(
            MusicVideoSync.Action(play = false),
            MusicVideoSync.decide(MusicVideoSync.State(42.0, false, 10.0, false)),
        )
    }

    @Test
    fun theRemuxUrlCarriesTheStartPosition() {
        assertEquals("http://ma/v?start=12.500", MusicVideoSync.remuxUrlAt("http://ma/v", 12.5))
        assertEquals("http://ma/v?x=1&start=3.000", MusicVideoSync.remuxUrlAt("http://ma/v?x=1", 3.0))
        assertEquals("http://ma/v", MusicVideoSync.remuxUrlAt("http://ma/v", 0.0))
    }
}

class MusicVideoSourceTest {
    @Test
    fun theAnswerOfVideoUrlIsRead() {
        val answer = kotlinx.serialization.json.Json.parseToJsonElement(
            """{"url":"https://cdn/master.m3u8","kind":"hls","seekable":true,"expires_at":1795891286,"web_playable":true}""",
        )
        val source = MusicVideoSource.fromJson(answer)
        assertEquals(MusicVideoSource("https://cdn/master.m3u8", "hls", true, 1795891286L), source)
        assertTrue(source?.isHls == true)
        assertNull(MusicVideoSource.fromJson(kotlinx.serialization.json.Json.parseToJsonElement("""{"kind":"hls"}""")))
    }
}
