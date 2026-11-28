package io.music_assistant.client.tv.video

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import io.music_assistant.client.data.model.client.items.MusicVideo

/** How long the artist and title of a new music video stay on screen, as on a music TV channel. */
const val MUSIC_VIDEO_CAPTION_MS = 6_000L

private val captionShadow = Shadow(color = Color.Black, blurRadius = 8f)

/**
 * The artist and the title of a music video, for the bottom left corner of Now playing (fork):
 * shown for a few seconds when a music video starts, like the captions of a music TV channel.
 */
@Composable
fun MusicVideoCaption(video: MusicVideo, modifier: Modifier = Modifier) {
    Column(modifier) {
        if (video.subtitle.isNotBlank()) {
            Text(
                video.subtitle,
                style = MaterialTheme.typography.titleLarge.copy(shadow = captionShadow),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            video.displayName,
            style = MaterialTheme.typography.headlineMedium.copy(shadow = captionShadow, fontWeight = FontWeight.SemiBold),
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
