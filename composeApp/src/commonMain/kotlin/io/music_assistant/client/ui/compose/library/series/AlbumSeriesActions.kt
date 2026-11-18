package io.music_assistant.client.ui.compose.library.series

import androidx.compose.runtime.staticCompositionLocalOf
import io.music_assistant.client.data.model.client.AlbumSeriesType
import io.music_assistant.client.data.model.client.AlbumVisibility
import io.music_assistant.client.data.model.client.items.Album
import io.music_assistant.client.data.model.client.items.MediaCollection

/**
 * The album series edits of the item page: add an album to a series, change the type of a
 * series or delete it, renumber an album in it, take it out or put it back. The page provides
 * them through [LocalAlbumSeriesActions], so the header menu and the album rows reach them.
 */
interface AlbumSeriesActions {
    /** Which albums of the open series the albums tab lists. */
    val visibility: AlbumVisibility

    /** The library ids of the listed albums that were removed from the open series. */
    val hiddenIds: List<String>

    fun onVisibilityChanged(visibility: AlbumVisibility)

    /** The series [album] can be added to. */
    suspend fun seriesOptions(album: Album): List<MediaCollection>

    /** Adds [album] to [series], or to a new series of the user's own when it is null. */
    fun onAddToSeries(
        album: Album,
        series: MediaCollection?,
        newName: String,
        newType: AlbumSeriesType,
        sequence: String,
    )

    fun onSetType(series: MediaCollection, type: AlbumSeriesType)

    fun onDelete(series: MediaCollection)

    fun onSetSequence(series: MediaCollection, album: Album, sequence: String)

    fun onRemoveAlbum(series: MediaCollection, album: Album)

    fun onRestoreAlbum(series: MediaCollection, album: Album)
}

/** The series edits of the open item page; null outside of it. */
val LocalAlbumSeriesActions = staticCompositionLocalOf<AlbumSeriesActions?> { null }
