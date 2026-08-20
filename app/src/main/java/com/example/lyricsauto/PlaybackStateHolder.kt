package com.example.lyricsauto

import android.media.session.PlaybackState

/**
 * Simple process-wide holder so MediaListenerService (which observes the
 * system's active media session) and the Car App screen (which renders
 * lyrics on the head unit) can share state without a full bind/IPC setup.
 */
object PlaybackStateHolder {

    @Volatile var nowPlaying: NowPlaying = NowPlaying(null, null, null, null)
        private set

    @Volatile private var lastKnownPositionMs: Long = 0L
    @Volatile private var lastUpdateTimeMs: Long = System.currentTimeMillis()
    @Volatile private var playbackSpeed: Float = 1.0f
    @Volatile private var isPlaying: Boolean = false

    var onChanged: (() -> Unit)? = null

    fun updateMetadata(nowPlaying: NowPlaying) {
        this.nowPlaying = nowPlaying
        onChanged?.invoke()
    }

    fun updatePlaybackState(state: PlaybackState) {
        lastKnownPositionMs = state.position
        lastUpdateTimeMs = System.currentTimeMillis()
        playbackSpeed = state.playbackSpeed
        isPlaying = state.state == PlaybackState.STATE_PLAYING
        onChanged?.invoke()
    }

    /** Estimated current position, extrapolated from the last known sample. */
    fun estimatedPositionMs(): Long {
        if (!isPlaying) return lastKnownPositionMs
        val elapsed = System.currentTimeMillis() - lastUpdateTimeMs
        return lastKnownPositionMs + (elapsed * playbackSpeed).toLong()
    }
}
