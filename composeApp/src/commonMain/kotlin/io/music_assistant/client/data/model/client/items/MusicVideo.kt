package io.music_assistant.client.data.model.client.items

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OndemandVideo
import io.music_assistant.client.data.model.client.ImageInfo
import io.music_assistant.client.data.model.client.ImageType
import io.music_assistant.client.data.model.client.MediaType
import io.music_assistant.client.data.model.client.Metadata
import io.music_assistant.client.data.model.client.VideoType
import io.music_assistant.client.data.model.server.ProviderMapping

/**
 * A music video of the fork. It plays like a track: the player gets its audio. The phone shows it
 * as a track row; the TV app also shows its picture, muted, in sync with the player.
 */
data class MusicVideo(
    override val itemId: String,
    override val provider: String,
    override val name: String,
    override val providerMappings: List<ProviderMapping>?,
    override val metadata: Metadata?,
    override val favorite: Boolean?,
    override val sortName: String? = null,
    override val uri: String?,
    override val images: Map<ImageType, ImageInfo>,
    override val duration: Double?,
    override val isPlayable: Boolean,
    val artists: List<Artist>,
    /** The library track of the same recording, when the server linked one. */
    val linkedTrack: Track? = null,
    /** What the video shows: a clip, a concert, a documentary or an interview. */
    val videoType: VideoType = VideoType.MUSIC_VIDEO,
    override val position: Int?,
    override val version: String?,
) : AppMediaItem(), PlayableItem {
    override val mediaType: MediaType = MediaType.MUSIC_VIDEO
    override val playsOnTap: Boolean = true
    override val displayName =
        "${name}${version?.trim()?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()}"
    override val subtitle = artists.joinToString(separator = ", ") { it.displayName }
    override val parentName: String? = null
    override val defaultIcon = Icons.Default.OndemandVideo

    override fun withFavorite(favorite: Boolean?) = copy(favorite = favorite)
}
