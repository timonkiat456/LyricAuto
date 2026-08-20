package com.example.lyricsauto

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.max

/**
 * Fetches and caches synced lyrics for the currently playing track.
 * Uses LRCLIB (https://lrclib.net) — a free, keyless, open lyrics API
 * that returns LRC-format synced lyrics when available.
 */
class LyricsRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    // In-memory cache keyed by "artist|title" so we don't refetch on every metadata tick.
    private var cachedKey: String? = null
    private var cachedLines: List<LyricLine> = emptyList()

    suspend fun getLyrics(nowPlaying: NowPlaying): List<LyricLine> = withContext(Dispatchers.IO) {
        val title = nowPlaying.title ?: return@withContext emptyList()
        val artist = nowPlaying.artist ?: ""
        val key = "$artist|$title"

        if (key == cachedKey) return@withContext cachedLines

        val lines = fetchFromLrclib(title, artist, nowPlaying.durationMs)
        cachedKey = key
        cachedLines = lines
        lines
    }

    private fun fetchFromLrclib(title: String, artist: String, durationMs: Long?): List<LyricLine> {
        val q = URLEncoder.encode(title, "UTF-8")
        val a = URLEncoder.encode(artist, "UTF-8")
        var url = "https://lrclib.net/api/get?track_name=$q&artist_name=$a"
        if (durationMs != null) {
            url += "&duration=${durationMs / 1000}"
        }

        val request = Request.Builder().url(url).build()

        return try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return emptyList()
                val body = response.body?.string() ?: return emptyList()
                val json = JSONObject(body)

                val synced = json.optString("syncedLyrics", "")
                if (synced.isNotBlank()) {
                    parseLrc(synced)
                } else {
                    val plain = json.optString("plainLyrics", "")
                    plain.lines()
                        .filter { it.isNotBlank() }
                        .map { LyricLine(timeMs = null, text = it.trim()) }
                }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * Parses standard LRC format, e.g.:
     *   [00:12.34]Some lyric line
     *   [01:05.10]Another line
     */
    private fun parseLrc(lrc: String): List<LyricLine> {
        val lineRegex = Regex("""\[(\d{2}):(\d{2})\.(\d{2,3})]\s*(.*)""")
        val result = mutableListOf<LyricLine>()

        for (rawLine in lrc.lines()) {
            val match = lineRegex.find(rawLine) ?: continue
            val (min, sec, frac, text) = match.destructured
            val fracMs = if (frac.length == 2) frac.toLong() * 10 else frac.toLong()
            val timeMs = min.toLong() * 60_000 + sec.toLong() * 1000 + fracMs
            if (text.isNotBlank()) {
                result.add(LyricLine(timeMs, text.trim()))
            }
        }
        return result.sortedBy { it.timeMs ?: 0L }
    }

    /**
     * Given the current playback position, returns the index of the active line
     * (the last line whose timestamp is <= positionMs), or -1 if none yet / unsynced.
     */
    fun currentLineIndex(lines: List<LyricLine>, positionMs: Long): Int {
        if (lines.isEmpty() || lines.first().timeMs == null) return -1
        var idx = -1
        for (i in lines.indices) {
            val t = lines[i].timeMs ?: continue
            if (t <= positionMs) idx = i else break
        }
        return max(idx, -1)
    }
}
