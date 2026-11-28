package io.music_assistant.client.tv.video

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.music_assistant.client.data.model.client.ClickContext
import io.music_assistant.client.data.model.client.VideoType
import io.music_assistant.client.data.model.client.items.AppMediaItem
import io.music_assistant.client.data.model.client.items.MusicVideo
import io.music_assistant.client.data.play.PlayMode
import io.music_assistant.client.settings.ViewMode
import io.music_assistant.client.tv.R
import io.music_assistant.client.ui.compose.common.CenteredProgress
import io.music_assistant.client.ui.compose.common.DataState
import io.music_assistant.client.ui.compose.common.ToastHost
import io.music_assistant.client.ui.compose.common.items.MusicVideoWithMenu
import io.music_assistant.client.ui.compose.common.items.ProvideClickActions
import io.music_assistant.client.ui.compose.common.rememberToastState
import io.music_assistant.client.ui.compose.common.viewmodel.ActionsViewModel
import io.music_assistant.client.ui.compose.grid.gridItemMinSize
import io.music_assistant.client.ui.compose.nav.TopBarLayout

/**
 * The Videos tab of the TV app (fork): the videos of the library as a grid, with a filter on their
 * type (music videos, concerts, documentaries, interviews). OK plays one; its picture then shows in
 * Now playing.
 */
@Composable
fun TvMusicVideosScreen(
    viewModel: TvMusicVideosViewModel,
    actionsViewModel: ActionsViewModel,
    contentPadding: PaddingValues,
    onNavigateClick: (AppMediaItem) -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val toastState = rememberToastState()
    LaunchedEffect(Unit) { actionsViewModel.toasts.collect { toastState.showToast(it) } }

    TopBarLayout(topBar = { MusicVideosTopBar(onBack) }) {
        Column(Modifier.fillMaxSize()) {
            VideoTypeFilter(selected = state.videoType, onSelected = viewModel::onVideoTypeChanged)
            Box(Modifier.weight(1f)) {
                VideoList(
                    videos = state.videos,
                    contentPadding = contentPadding,
                    onNavigateClick = onNavigateClick,
                    onPlayClick = viewModel::onPlayClick,
                    actionsViewModel = actionsViewModel,
                )
            }
        }
        ToastHost(toastState = toastState, modifier = Modifier.fillMaxSize().padding(bottom = 48.dp))
    }
}

@Composable
private fun VideoList(
    videos: DataState<List<MusicVideo>>,
    contentPadding: PaddingValues,
    onNavigateClick: (AppMediaItem) -> Unit,
    onPlayClick: (MusicVideo, PlayMode) -> Unit,
    actionsViewModel: ActionsViewModel,
) {
    when (videos) {
        is DataState.Loading -> CenteredProgress()
        is DataState.Data -> if (videos.data.isEmpty()) {
            Message(stringResource(R.string.tv_music_videos_empty))
        } else {
            MusicVideoGrid(
                videos = videos.data,
                contentPadding = contentPadding,
                onNavigateClick = onNavigateClick,
                onPlayClick = onPlayClick,
                actionsViewModel = actionsViewModel,
            )
        }
        else -> Message(stringResource(R.string.tv_music_videos_failed))
    }
}

/** All, then one chip per video type; OK on a chip lists only its videos. */
@Composable
private fun VideoTypeFilter(selected: VideoType?, onSelected: (VideoType?) -> Unit) {
    val choices = listOf<VideoType?>(null) + VideoType.entries
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        choices.forEach { videoType ->
            FilterChip(
                selected = videoType == selected,
                onClick = { onSelected(videoType) },
                label = { Text(stringResource(videoType.labelRes())) },
            )
        }
    }
}

private fun VideoType?.labelRes(): Int = when (this) {
    null -> R.string.tv_video_type_all
    VideoType.MUSIC_VIDEO -> R.string.tv_video_type_music_video
    VideoType.CONCERT -> R.string.tv_video_type_concert
    VideoType.DOCUMENTARY -> R.string.tv_video_type_documentary
    VideoType.INTERVIEW -> R.string.tv_video_type_interview
}

@Composable
private fun MusicVideoGrid(
    videos: List<MusicVideo>,
    contentPadding: PaddingValues,
    onNavigateClick: (AppMediaItem) -> Unit,
    onPlayClick: (MusicVideo, PlayMode) -> Unit,
    actionsViewModel: ActionsViewModel,
) {
    ProvideClickActions(ClickContext.LIBRARY) {
        LazyVerticalGrid(
            modifier = Modifier.fillMaxSize(),
            columns = GridCells.Adaptive(minSize = gridItemMinSize()),
            contentPadding = contentPadding + PaddingValues(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(videos, key = { "${it.provider}/${it.itemId}" }) { video ->
                MusicVideoWithMenu(
                    item = video,
                    viewMode = ViewMode.GRID,
                    navigateToItem = onNavigateClick,
                    onPlayOption = onPlayClick,
                    playlistActions = actionsViewModel,
                    libraryActions = actionsViewModel,
                    providerIconFetcher = null,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MusicVideosTopBar(onBack: () -> Unit) {
    TopAppBar(
        title = { Text(stringResource(R.string.tv_nav_music_videos)) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
            }
        },
    )
}

@Composable
private fun Message(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}
