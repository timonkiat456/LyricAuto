package com.example.lyricsauto

/**
 * One line of lyrics with its timestamp (in milliseconds from track start).
 * If [timeMs] is null, the lyrics are unsynced (plain text only, no timing).
 */
data class LyricLine(
    val timeMs: Long?,
    val text: String
)

data class NowPlaying(
    val title: String?,
    val artist: String?,
    val album: String?,
    val durationMs: Long?
)
