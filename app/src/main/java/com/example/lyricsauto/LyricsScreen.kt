package com.example.lyricsauto

import android.os.Handler
import android.os.Looper
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.car.app.model.ListTemplate
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Renders the currently playing track's lyrics as a short scrolling list,
 * with the active line highlighted. Uses ListTemplate, which is within the
 * Car App Library's allowed template set for glanceable, non-video content.
 */
class LyricsScreen(carContext: CarContext) : Screen(carContext), DefaultLifecycleObserver {

    private val repo = LyricsRepository()
    private val scope = CoroutineScope(Dispatchers.Main)
    private var refreshJob: Job? = null
    private var currentLines: List<LyricLine> = emptyList()

    private val refreshHandler = Handler(Looper.getMainLooper())
    private val refreshIntervalMs = 500L

    private val tickRunnable = object : Runnable {
        override fun run() {
            invalidate()
            refreshHandler.postDelayed(this, refreshIntervalMs)
        }
    }

    init {
        lifecycle.addObserver(this)
        PlaybackStateHolder.onChanged = { onNowPlayingChanged() }
    }

    override fun onStart(owner: LifecycleOwner) {
        refreshHandler.post(tickRunnable)
        onNowPlayingChanged()
    }

    override fun onStop(owner: LifecycleOwner) {
        refreshHandler.removeCallbacks(tickRunnable)
    }

    private fun onNowPlayingChanged() {
        refreshJob?.cancel()
        refreshJob = scope.launch {
            currentLines = repo.getLyrics(PlaybackStateHolder.nowPlaying)
            invalidate()
        }
    }

    override fun onGetTemplate(): Template {
        val nowPlaying = PlaybackStateHolder.nowPlaying
        val title = nowPlaying.title ?: "Nothing playing"

        if (currentLines.isEmpty()) {
            val emptyList = ItemList.Builder()
                .addItem(
                    Row.Builder()
                        .setTitle("No lyrics found")
                        .addText("Play a track to see synced lyrics here")
                        .build()
                )
                .build()

            return ListTemplate.Builder()
                .setTitle(title)
                .setHeaderAction(Action.APP_ICON)
                .setSingleList(emptyList)
                .build()
        }

        val position = PlaybackStateHolder.estimatedPositionMs()
        val activeIndex = repo.currentLineIndex(currentLines, position)

        // Show a small window of lines around the active one so the list stays
        // short and glanceable rather than dumping the whole song.
        val windowStart = (activeIndex - 1).coerceAtLeast(0)
        val windowEnd = (activeIndex + 3).coerceAtMost(currentLines.size)
        val visibleLines = if (activeIndex == -1) currentLines.take(4) else currentLines.subList(windowStart, windowEnd)

        val listBuilder = ItemList.Builder()
        visibleLines.forEachIndexed { i, line ->
            val globalIndex = if (activeIndex == -1) i else windowStart + i
            val isActive = globalIndex == activeIndex
            listBuilder.addItem(
                Row.Builder()
                    .setTitle(if (isActive) "▶ ${line.text}" else line.text)
                    .build()
            )
        }

        return ListTemplate.Builder()
            .setTitle(nowPlaying.artist?.let { "$title — $it" } ?: title)
            .setHeaderAction(Action.APP_ICON)
            .setSingleList(listBuilder.build())
            .build()
    }
}
