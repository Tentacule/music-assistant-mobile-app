package io.music_assistant.client.data.model.server

import io.music_assistant.client.data.factory.MediaItemFactory
import io.music_assistant.client.data.model.client.MediaType
import io.music_assistant.client.data.model.client.VideoType
import io.music_assistant.client.data.model.client.items.MusicVideo
import io.music_assistant.client.data.model.client.items.Track
import io.music_assistant.client.ui.compose.item.opensItemDetails
import io.music_assistant.client.utils.myJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Pins the fork's `music_video` items: a playlist or a queue can mix them with tracks, and the
 * phone shows them as track rows that play on tap.
 */
class MusicVideoMappingTest {
    private val factory = MediaItemFactory(StubServiceClient())

    private val videoJson = """
        {
          "item_id": "7",
          "provider": "library",
          "name": "Karma Police",
          "media_type": "music_video",
          "uri": "library://music_video/7",
          "duration": 263,
          "artists": [
            {"item_id": "3", "provider": "library", "name": "Radiohead", "media_type": "artist"}
          ],
          "video_type": "concert",
          "track": {"item_id": "12", "provider": "library", "name": "Karma Police", "media_type": "track"},
          "provider_mappings": []
        }
    """.trimIndent()

    private val trackJson = """
        {"item_id": "12", "provider": "library", "name": "Airbag", "media_type": "track", "provider_mappings": []}
    """.trimIndent()

    @Test
    fun `a music video keeps its type, artists and linked track`() {
        val video = assertIs<MusicVideo>(factory.create(myJson.decodeFromString<ServerMediaItem>(videoJson)))

        assertEquals(MediaType.MUSIC_VIDEO, video.mediaType)
        assertEquals(VideoType.CONCERT, video.videoType)
        assertEquals("Radiohead", video.subtitle)
        assertEquals(263.0, video.duration)
        assertTrue(video.playsOnTap)
        assertTrue(video.isPlayable)
        assertEquals("12", assertNotNull(video.linkedTrack).itemId)
        assertFalse(video.opensItemDetails, "no page loads a music video")
    }

    @Test
    fun `a mixed playlist keeps both item types in order`() {
        val items = factory.createList(
            myJson.decodeFromString<List<ServerMediaItem>>("[$trackJson,$videoJson]"),
        )

        assertEquals(2, items.size, "a music video must not be dropped from a playlist")
        assertIs<Track>(items[0])
        assertIs<MusicVideo>(items[1])
    }

    @Test
    fun `a missing or unknown video type is a music video`() {
        assertEquals(VideoType.MUSIC_VIDEO, VideoType.fromServer(null))
        assertEquals(VideoType.MUSIC_VIDEO, VideoType.fromServer("making_of"))
        assertEquals(VideoType.DOCUMENTARY, VideoType.fromServer("documentary"))
    }
}
