package io.music_assistant.client.data.model.client

/** The kind of an album series: numbered volumes, a list of best albums, or one's own. */
enum class AlbumSeriesType(val serverValue: String) {
    ALBUM_SERIES("album_series"),
    RANKED_LIST("ranked_list"),
    PERSONAL("personal"),
    ;

    companion object {
        fun fromServer(value: String?): AlbumSeriesType? = entries.firstOrNull { it.serverValue == value }
    }
}

/** Where an album series comes from: MusicBrainz (refreshed with the metadata) or the user. */
enum class AlbumSeriesSource(val serverValue: String) {
    MUSICBRAINZ("musicbrainz"),
    CUSTOM("custom"),
    ;

    companion object {
        fun fromServer(value: String?): AlbumSeriesSource? = entries.firstOrNull { it.serverValue == value }
    }
}

/**
 * Which albums of a series are listed, sent as `album_visibility`: those in it, those removed
 * from it, or both.
 */
enum class AlbumVisibility(val serverValue: String) {
    VISIBLE("visible"),
    HIDDEN("hidden"),
    ALL("all"),
}
