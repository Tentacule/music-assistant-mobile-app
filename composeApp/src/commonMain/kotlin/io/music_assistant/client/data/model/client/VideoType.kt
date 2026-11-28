package io.music_assistant.client.data.model.client

/** What a video of an artist shows (fork). */
enum class VideoType(val serverValue: String) {
    MUSIC_VIDEO("music_video"),
    CONCERT("concert"),
    DOCUMENTARY("documentary"),
    INTERVIEW("interview"),
    ;

    companion object {
        /** The type the server sends; a missing or unknown one is a music video. */
        fun fromServer(raw: String?): VideoType = entries.firstOrNull { it.serverValue == raw } ?: MUSIC_VIDEO
    }
}
