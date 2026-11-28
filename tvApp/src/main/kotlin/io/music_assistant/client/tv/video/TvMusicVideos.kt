package io.music_assistant.client.tv.video

import co.touchlab.kermit.Logger
import io.music_assistant.client.api.Request
import io.music_assistant.client.api.ServiceClient
import io.music_assistant.client.data.factory.MediaItemFactory
import io.music_assistant.client.data.model.client.VideoType
import io.music_assistant.client.data.model.client.items.MusicVideo
import io.music_assistant.client.data.model.server.ServerMediaItem
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/**
 * Where the TV reads the picture of a music video (fork). Read by hand from the answer of
 * `music/music_videos/video_url`: the TV module does not run the serialization compiler plugin.
 */
data class MusicVideoSource(
    val url: String,
    /** "file", "remux" (seek by asking again with ?start=) or "hls". */
    val kind: String,
    val seekable: Boolean,
    /** Unix time after which the URL may no longer work. */
    val expiresAt: Long,
) {
    val isRemux: Boolean get() = kind == KIND_REMUX
    val isHls: Boolean get() = kind == KIND_HLS

    companion object {
        private const val KIND_REMUX = "remux"
        private const val KIND_HLS = "hls"

        /** Reads the answer of `video_url`, or returns null when it is not one. */
        fun fromJson(json: JsonElement?): MusicVideoSource? {
            val fields = json as? JsonObject ?: return null
            fun text(key: String) = fields[key]?.jsonPrimitive?.contentOrNull
            return MusicVideoSource(
                url = text("url") ?: return null,
                kind = text("kind") ?: return null,
                seekable = fields["seekable"]?.jsonPrimitive?.booleanOrNull ?: false,
                expiresAt = fields["expires_at"]?.jsonPrimitive?.longOrNull ?: 0L,
            )
        }
    }
}

/** The music videos of the server, for the TV app (fork). */
class TvMusicVideos(private val client: ServiceClient, private val factory: MediaItemFactory) {
    private val log = Logger.withTag("TvMusicVideos")

    /**
     * The videos of the library, of [videoType] when given, sorted by name, or null when
     * they failed to load.
     */
    suspend fun library(search: String?, videoType: VideoType? = null): List<MusicVideo>? {
        val request = Request(
            command = "music/music_videos/library_items",
            args = buildJsonObject {
                search?.takeIf { it.isNotBlank() }?.let { put("search", it) }
                videoType?.let { put("video_type", it.serverValue) }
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
            ?.let { MusicVideoSource.fromJson(it.result) }
    }

    private companion object {
        // the library listing answers in one message, which the server caps at about 9 MB
        const val LIBRARY_LIMIT = 500
    }
}
