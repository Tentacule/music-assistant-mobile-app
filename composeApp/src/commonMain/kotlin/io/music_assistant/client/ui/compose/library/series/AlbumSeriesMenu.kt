package io.music_assistant.client.ui.compose.library.series

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import io.music_assistant.client.data.model.client.AlbumSeriesType
import io.music_assistant.client.data.model.client.AlbumVisibility
import io.music_assistant.client.data.model.client.items.Album
import io.music_assistant.client.data.model.client.items.AppMediaItem
import io.music_assistant.client.data.model.client.items.MediaCollection
import io.music_assistant.client.data.model.server.ServerMediaItem
import io.music_assistant.client.ui.compose.common.ConfirmationDialog
import io.music_assistant.client.ui.compose.common.LocalGrantedScopes
import io.music_assistant.client.ui.compose.common.OverflowMenuOption
import io.music_assistant.client.ui.compose.common.items.ExtraMenuEntry
import musicassistantclient.composeapp.generated.resources.Res
import musicassistantclient.composeapp.generated.resources.album_series_add
import musicassistantclient.composeapp.generated.resources.album_series_delete
import musicassistantclient.composeapp.generated.resources.album_series_delete_message
import musicassistantclient.composeapp.generated.resources.album_series_edit_sequence
import musicassistantclient.composeapp.generated.resources.album_series_edit_type
import musicassistantclient.composeapp.generated.resources.album_series_hidden_count
import musicassistantclient.composeapp.generated.resources.album_series_remove_album
import musicassistantclient.composeapp.generated.resources.album_series_restore_album
import musicassistantclient.composeapp.generated.resources.common_delete
import org.jetbrains.compose.resources.stringResource

/**
 * The album series entries of the header menu of [item]: "Add to a series" on a library album;
 * the album filter, "Change the type" and "Delete" (one's own series) on an album series. The
 * dialogs they open are composed here as well.
 */
@Composable
fun albumSeriesMenuOptions(item: AppMediaItem): List<OverflowMenuOption> {
    val actions = LocalAlbumSeriesActions.current ?: return emptyList()
    val canEdit = LocalGrantedScopes.current.canEditLibrary
    return when {
        item is Album && item.provider == ServerMediaItem.LIBRARY_PROVIDER && canEdit ->
            addToSeriesOptions(item, actions)
        item is MediaCollection && item.isAlbumSeries -> seriesOptions(item, actions, canEdit)
        else -> emptyList()
    }
}

@Composable
private fun addToSeriesOptions(album: Album, actions: AlbumSeriesActions): List<OverflowMenuOption> {
    var open by remember { mutableStateOf(false) }
    var options by remember { mutableStateOf<List<MediaCollection>?>(null) }
    if (open) {
        LaunchedEffect(album.itemId) { options = actions.seriesOptions(album) }
        options?.let { series ->
            AddToAlbumSeriesDialog(
                title = stringResource(Res.string.album_series_add),
                series = series,
                onAdd = { picked, name, type, sequence -> actions.onAddToSeries(album, picked, name, type, sequence) },
                onDismiss = {
                    open = false
                    options = null
                },
            )
        }
    }
    return listOf(
        OverflowMenuOption(
            title = stringResource(Res.string.album_series_add),
            icon = Icons.AutoMirrored.Filled.PlaylistAdd,
            onClick = { open = true },
        ),
    )
}

@Composable
private fun seriesOptions(
    series: MediaCollection,
    actions: AlbumSeriesActions,
    canEdit: Boolean,
): List<OverflowMenuOption> {
    var editType by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    if (editType) {
        AlbumSeriesTypeDialog(
            title = stringResource(Res.string.album_series_edit_type),
            current = series.seriesType ?: AlbumSeriesType.ALBUM_SERIES,
            onSave = { actions.onSetType(series, it) },
            onDismiss = { editType = false },
        )
    }
    if (confirmDelete) {
        ConfirmationDialog(
            title = stringResource(Res.string.album_series_delete),
            message = stringResource(Res.string.album_series_delete_message, series.name),
            confirmLabel = stringResource(Res.string.common_delete),
            onConfirm = { actions.onDelete(series) },
            onDismiss = { confirmDelete = false },
        )
    }
    val visibility = AlbumVisibility.entries.map { option ->
        OverflowMenuOption(
            title = stringResource(option.label),
            icon = if (option == AlbumVisibility.VISIBLE) Icons.Default.Visibility else Icons.Default.VisibilityOff,
            trailingIcon = Icons.Default.Check.takeIf { option == actions.visibility },
            onClick = { actions.onVisibilityChanged(option) },
        )
    }
    val edits = if (canEdit) {
        listOfNotNull(
            OverflowMenuOption(
                title = stringResource(Res.string.album_series_edit_type),
                icon = Icons.Default.Category,
                onClick = { editType = true },
            ),
            OverflowMenuOption(
                title = stringResource(Res.string.album_series_delete),
                icon = Icons.Default.Delete,
                onClick = { confirmDelete = true },
            ).takeIf { series.isCustomSeries },
        )
    } else {
        emptyList()
    }
    return visibility + edits
}

/**
 * The entries of an album listed in [series]: renumber it and take it out, or put it back when
 * it was removed. The renumber dialog is composed by the caller through [onRenumber].
 */
fun albumInSeriesEntries(
    series: MediaCollection,
    album: Album,
    actions: AlbumSeriesActions,
    onRenumber: (Album) -> Unit,
): List<ExtraMenuEntry> =
    if (album.itemId in actions.hiddenIds) {
        listOf(ExtraMenuEntry(Res.string.album_series_restore_album) { actions.onRestoreAlbum(series, album) })
    } else {
        listOf(
            ExtraMenuEntry(Res.string.album_series_edit_sequence) { onRenumber(album) },
            ExtraMenuEntry(Res.string.album_series_remove_album) { actions.onRemoveAlbum(series, album) },
        )
    }

/** "List of best albums · MusicBrainz · 2 removed": what kind of series [series] is. */
@Composable
fun AlbumSeriesKindLine(series: MediaCollection, textAlign: TextAlign, modifier: Modifier = Modifier) {
    val parts = listOfNotNull(
        series.seriesType?.let { stringResource(it.label) },
        series.seriesSource?.let { stringResource(it.label) },
        series.hiddenItemIds.size.takeIf { it > 0 }?.let { stringResource(Res.string.album_series_hidden_count, it) },
    )
    if (parts.isEmpty()) return
    Text(
        text = parts.joinToString(" · "),
        textAlign = textAlign,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}
