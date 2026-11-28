package io.music_assistant.client.tv.video

import co.touchlab.kermit.Logger
import io.music_assistant.client.api.Request
import io.music_assistant.client.api.ServiceClient
import io.music_assistant.client.data.factory.MediaItemFactory
import io.music_assistant.client.data.model.client.items.MusicVideo
import io.music_assistant.client.data.model.server.ServerMediaItem
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Where the TV reads the picture of a music video (fork). */
@Serializable
data class MusicVideoSource(
    @SerialName("url") val url: String,
    /** "file", "remux" (seek by asking again with ?start=) or "hls". */
    @SerialName("kind") val kind: String,
    @SerialName("seekable") val seekable: Boolean,
    /** Unix time after which the URL may no longer work. */
    @SerialName("expires_at") val expiresAt: Long,
) {
    val isRemux: Boolean get() = kind == KIND_REMUX
    val isHls: Boolean get() = kind == KIND_HLS

    private companion object {
        const val KIND_REMUX = "remux"
        const val KIND_HLS = "hls"
    }
}

/** The music videos of the server, for the TV app (fork). */
class TvMusicVideos(private val client: ServiceClient, private val factory: MediaItemFactory) {
    private val log = Logger.withTag("TvMusicVideos")

    /** The music videos of the library, sorted by name, or null when they failed to load. */
    suspend fun library(search: String?): List<MusicVideo>? {
        val request = Request(
            command = "music/music_videos/library_items",
            args = buildJsonObject {
                search?.takeIf { it.isNotBlank() }?.let { put("search", it) }
                put("sort_field", "sort_name")
                put("limit", LIBRARY_LIMIT)
            },
        )
        return client.sendRequest(request)
            .onFailure { log.w(it) { "Music videos failed to load" } }
            .getOrNull()
            ?.resultAs<List<ServerMediaItem>>()
            ?.let { factory.createList(it).filterIsInstance<MusicVideo>() }
    }

    /** Where the picture of a music video is read, or null when it can not be shown. */
    suspend fun source(itemId: String, provider: String): MusicVideoSource? {
        val request = Request(
            command = "music/music_videos/video_url",
            args = buildJsonObject {
                put("item_id", itemId)
                put("provider_instance_id_or_domain", provider)
            },
        )
        return client.sendRequest(request)
            .onFailure { log.w(it) { "Video of $provider/$itemId failed to load" } }
            .getOrNull()
            ?.resultAs<MusicVideoSource>()
    }

    private companion object {
        // the library listing answers in one message, which the server caps at about 9 MB
        const val LIBRARY_LIMIT = 500
    }
}
