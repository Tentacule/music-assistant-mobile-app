package io.music_assistant.client.ui.compose.library.series

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.music_assistant.client.data.model.client.AlbumSeriesSource
import io.music_assistant.client.data.model.client.AlbumSeriesType
import io.music_assistant.client.data.model.client.AlbumVisibility
import io.music_assistant.client.data.model.client.items.MediaCollection
import musicassistantclient.composeapp.generated.resources.Res
import musicassistantclient.composeapp.generated.resources.album_series_name
import musicassistantclient.composeapp.generated.resources.album_series_new
import musicassistantclient.composeapp.generated.resources.album_series_sequence
import musicassistantclient.composeapp.generated.resources.album_series_sequence_hint
import musicassistantclient.composeapp.generated.resources.album_series_source_custom
import musicassistantclient.composeapp.generated.resources.album_series_source_musicbrainz
import musicassistantclient.composeapp.generated.resources.album_series_type
import musicassistantclient.composeapp.generated.resources.album_series_type_album_series
import musicassistantclient.composeapp.generated.resources.album_series_type_personal
import musicassistantclient.composeapp.generated.resources.album_series_type_ranked_list
import musicassistantclient.composeapp.generated.resources.album_series_visibility_all
import musicassistantclient.composeapp.generated.resources.album_series_visibility_hidden
import musicassistantclient.composeapp.generated.resources.album_series_visibility_visible
import musicassistantclient.composeapp.generated.resources.common_cancel
import musicassistantclient.composeapp.generated.resources.common_save
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The label of a series type. */
val AlbumSeriesType.label: StringResource
    get() = when (this) {
        AlbumSeriesType.ALBUM_SERIES -> Res.string.album_series_type_album_series
        AlbumSeriesType.RANKED_LIST -> Res.string.album_series_type_ranked_list
        AlbumSeriesType.PERSONAL -> Res.string.album_series_type_personal
    }

/** The label of a series source. */
val AlbumSeriesSource.label: StringResource
    get() = when (this) {
        AlbumSeriesSource.MUSICBRAINZ -> Res.string.album_series_source_musicbrainz
        AlbumSeriesSource.CUSTOM -> Res.string.album_series_source_custom
    }

/** The label of an album visibility filter of a series. */
val AlbumVisibility.label: StringResource
    get() = when (this) {
        AlbumVisibility.VISIBLE -> Res.string.album_series_visibility_visible
        AlbumVisibility.HIDDEN -> Res.string.album_series_visibility_hidden
        AlbumVisibility.ALL -> Res.string.album_series_visibility_all
    }

/** Creates a series of the user's own: its name and type. */
@Composable
fun CreateAlbumSeriesDialog(
    title: String,
    onCreate: (name: String, type: AlbumSeriesType) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(AlbumSeriesType.PERSONAL) }
    SeriesDialog(
        title = title,
        canSave = name.isNotBlank(),
        onSave = { onCreate(name.trim(), type) },
        onDismiss = onDismiss,
    ) {
        SeriesNameField(name) { name = it }
        SeriesTypeChoice(type) { type = it }
    }
}

/** Changes the type of a series. */
@Composable
fun AlbumSeriesTypeDialog(
    title: String,
    current: AlbumSeriesType,
    onSave: (AlbumSeriesType) -> Unit,
    onDismiss: () -> Unit,
) {
    var type by remember { mutableStateOf(current) }
    SeriesDialog(title = title, canSave = true, onSave = { onSave(type) }, onDismiss = onDismiss) {
        SeriesTypeChoice(type) { type = it }
    }
}

/** Gives an album a number in a series; an empty one takes the number away. */
@Composable
fun AlbumSeriesSequenceDialog(
    title: String,
    current: String?,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var sequence by remember { mutableStateOf(current.orEmpty()) }
    SeriesDialog(title = title, canSave = true, onSave = { onSave(sequence) }, onDismiss = onDismiss) {
        SeriesSequenceField(sequence) { sequence = it }
    }
}

/**
 * Adds an album to one of [series], or to a new series of the user's own, with an optional
 * number. [onAdd] gets the picked series, or null with the name and type of the new one.
 */
@Composable
fun AddToAlbumSeriesDialog(
    title: String,
    series: List<MediaCollection>,
    onAdd: (series: MediaCollection?, newName: String, newType: AlbumSeriesType, sequence: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var picked by remember(series) { mutableStateOf(series.firstOrNull { it.isCustomSeries }) }
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(AlbumSeriesType.PERSONAL) }
    var sequence by remember { mutableStateOf("") }
    SeriesDialog(
        title = title,
        canSave = picked != null || name.isNotBlank(),
        onSave = { onAdd(picked, name.trim(), type, sequence) },
        onDismiss = onDismiss,
    ) {
        LazyColumn(modifier = Modifier.heightIn(max = 240.dp).selectableGroup()) {
            item(key = "new") {
                ChoiceRow(stringResource(Res.string.album_series_new), selected = picked == null) { picked = null }
            }
            items(series, key = { it.itemId }) { option ->
                ChoiceRow(option.name, selected = picked?.itemId == option.itemId) { picked = option }
            }
        }
        if (picked == null) {
            SeriesNameField(name) { name = it }
            SeriesTypeChoice(type) { type = it }
        }
        SeriesSequenceField(sequence) { sequence = it }
    }
}

@Composable
private fun SeriesDialog(
    title: String,
    canSave: Boolean,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = {
                    onSave()
                    onDismiss()
                },
            ) { Text(stringResource(Res.string.common_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.common_cancel)) }
        },
    )
}

@Composable
private fun SeriesNameField(name: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = name,
        onValueChange = onChange,
        label = { Text(stringResource(Res.string.album_series_name)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun SeriesSequenceField(sequence: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = sequence,
        onValueChange = onChange,
        label = { Text(stringResource(Res.string.album_series_sequence)) },
        placeholder = { Text(stringResource(Res.string.album_series_sequence_hint)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun SeriesTypeChoice(type: AlbumSeriesType, onChange: (AlbumSeriesType) -> Unit) {
    Column(modifier = Modifier.selectableGroup()) {
        Text(stringResource(Res.string.album_series_type), style = MaterialTheme.typography.labelLarge)
        AlbumSeriesType.entries.forEach { option ->
            ChoiceRow(stringResource(option.label), selected = option == type) { onChange(option) }
        }
    }
}

@Composable
private fun ChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(label, modifier = Modifier.weight(1f))
    }
}
