package io.music_assistant.client.tv.video

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.music_assistant.client.data.ItemDetailsMainDataSource
import io.music_assistant.client.data.model.client.VideoType
import io.music_assistant.client.data.model.client.items.MusicVideo
import io.music_assistant.client.data.play.PlayDispatcher
import io.music_assistant.client.data.play.PlayMode
import io.music_assistant.client.data.play.PlayRequest
import io.music_assistant.client.ui.compose.common.DataState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The music videos of the library, for the Music videos tab of the TV app (fork). */
class TvMusicVideosViewModel(
    private val musicVideos: TvMusicVideos,
    private val mainDataSource: ItemDetailsMainDataSource,
    private val playDispatcher: PlayDispatcher,
) : ViewModel() {
    data class State(
        val searchQuery: String = "",
        /** Only the videos of this type; null lists every type. */
        val videoType: VideoType? = null,
        val videos: DataState<List<MusicVideo>> = DataState.Loading(),
    )

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()
    private var loadJob: Job? = null

    init {
        load()
    }

    fun onSearchQueryChanged(query: String) {
        _state.update { it.copy(searchQuery = query) }
        load()
    }

    fun onVideoTypeChanged(videoType: VideoType?) {
        if (videoType == _state.value.videoType) return
        _state.update { it.copy(videoType = videoType) }
        load()
    }

    fun reload() = load()

    /** Plays a music video on the selected player: its audio there, its picture on the TV. */
    fun onPlayClick(item: MusicVideo, mode: PlayMode) {
        val queueId = mainDataSource.selectedPlayer?.queueOrPlayerId ?: return
        item.mediaUri?.let { mediaUri ->
            playDispatcher.play(
                PlayRequest(
                    queueOrPlayerId = queueId,
                    media = listOf(mediaUri),
                    option = mode.option,
                    shuffle = mode.shuffle,
                    startFromBeginning = mode.startFromBeginning,
                ),
            )
        }
    }

    private fun load() {
        val (query, videoType) = _state.value.let { it.searchQuery to it.videoType }
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.update { it.copy(videos = DataState.Loading()) }
            val videos = musicVideos.library(query, videoType)
            _state.update {
                it.copy(videos = videos?.let { list -> DataState.Data(list) } ?: DataState.Error())
            }
        }
    }
}
