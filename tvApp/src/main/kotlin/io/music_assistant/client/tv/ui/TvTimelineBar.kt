package io.music_assistant.client.tv.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The progress bar of Now playing. [selected] is the remote on it: the bar thickens, takes the
 * accent color and shows a knob, and Left/Right seek from there.
 */
@Composable
fun TvTimelineBar(progress: Float, selected: Boolean, modifier: Modifier = Modifier, height: Dp = 6.dp) {
    val accent = MaterialTheme.colorScheme.primary
    val barHeight by animateDpAsState(if (selected) SELECTED_HEIGHT else height, label = "timeline")
    BoxWithConstraints(modifier.fillMaxWidth().height(KNOB_SIZE), contentAlignment = Alignment.CenterStart) {
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(barHeight).clip(RoundedCornerShape(barHeight / 2)),
            color = if (selected) accent else Color.White,
            trackColor = Color.White.copy(alpha = 0.25f),
            drawStopIndicator = {},
        )
        if (selected) {
            Box(
                Modifier
                    .offset(x = (maxWidth - KNOB_SIZE) * progress)
                    .size(KNOB_SIZE)
                    .clip(CircleShape)
                    .background(Color.White),
            )
        }
    }
}

private val SELECTED_HEIGHT = 10.dp
private val KNOB_SIZE = 22.dp
