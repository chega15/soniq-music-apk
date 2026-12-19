package com.example.data.remote

import android.util.Log
import com.example.model.AppLanguage
import com.example.model.LyricLine
import com.example.model.Track
import com.example.model.TrackLyricsData
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * Fetches real lyrics (synchronized LRC or plain text) from LRCLIB (free open lyrics catalog)
 * and translates them on-demand via MyMemory Translation API.
 * Never invents or fabricates lyrics.
 */
class LyricsRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val lyricsCache = ConcurrentHashMap<String, TrackLyricsData>()
    private val translationCache = ConcurrentHashMap<String, List<String>>()

    suspend fun fetchLyrics(track: Track): Result<TrackLyricsData?> {
        // 1. Instant bundled original lyrics for SONIQ studio compositions
        if (track.lyrics.isNotEmpty()) {
            val bundled = TrackLyricsData(
                trackId = track.id,
                lines = track.lyrics,
                isSynced = true,
                isInstrumental = false,
                detectedLanguage = track.originalLang,
                sourceName = "SONIQ Original",
                pretranslatedLanguage = if (track.originalLang == AppLanguage.ES) AppLanguage.EN else AppLanguage.ES
            )
            return Result.success(bundled)
        }

        // 2. Check cache
        lyricsCache[track.id]?.let { return Result.success(it) }

        return withContext(Dispatchers.IO) {
            try {
                // 3. Exact lookup via LRCLIB /api/get
                val exactRecord = fetchLrclibExact(track)
                ensureActive()

                val bestRecord = exactRecord ?: fetchLrclibSearchBest(track)
                ensureActive()

                if (bestRecord == null) {
                    return@withContext Result.success(null)
                }

                val isInstrumental = bestRecord.optBoolean("instrumental", false)
                val syncedRaw = bestRecord.optString("syncedLyrics").takeIf {
                    it.isNotBlank() && it != "null"
                }
                val plainRaw = bestRecord.optString("plainLyrics").takeIf {
                    it.isNotBlank() && it != "null"
                }

                val data = when {
                    isInstrumental && syncedRaw == null && plainRaw == null -> {
                        TrackLyricsData(
                            trackId = track.id,
                            lines = emptyList(),
                            isSynced = false,
                            isInstrumental = true,
                            detectedLanguage = AppLanguage.EN,
                            sourceName = "LRCLIB"
                        )
                    }
                    syncedRaw != null -> {
                        val parsed = parseLrcLyrics(syncedRaw)
                        if (parsed.isEmpty() && plainRaw != null) {
                            val plainLines = parsePlainLyrics(plainRaw)
                            TrackLyricsData(
                                trackId = track.id,
                                lines = plainLines,
                                isSynced = false,
                                isInstrumental = false,
                                detectedLanguage = detectLanguage(plainLines.map { it.original }),
                                sourceName = "LRCLIB"
                            )
                        } else {
                            TrackLyricsData(
                                trackId = track.id,
                                lines = parsed,
                                isSynced = parsed.isNotEmpty(),
                                isInstrumental = false,
                                detectedLanguage = detectLanguage(parsed.map { it.original }),
                                sourceName = "LRCLIB"
                            )
                        }
                    }
                    plainRaw != null -> {
                        val plainLines = parsePlainLyrics(plainRaw)
                        TrackLyricsData(
                            trackId = track.id,
                            lines = plainLines,
                            isSynced = false,
                            isInstrumental = false,
                            detectedLanguage = detectLanguage(plainLines.map { it.original }),
                            sourceName = "LRCLIB"
                        )
                    }
                    else -> null
                }

                if (data != null) {
                    lyricsCache[track.id] = data
                }
                Result.success(data)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Throwable) {
                Log.w("LyricsRepository", "Failed to fetch lyrics for ${track.title}", e)
                Result.failure(e)
            }
        }
    }

    suspend fun translateLines(
        trackId: String,
        lines: List<String>,
        sourceLang: AppLanguage,
        targetLang: AppLanguage
    ): Result<List<String>> {
        if (lines.isEmpty()) return Result.success(emptyList())
        if (sourceLang == targetLang) return Result.success(lines)

        val cacheKey = "$trackId:${sourceLang.code}:${targetLang.code}"
        translationCache[cacheKey]?.let { return Result.success(it) }

        return withContext(Dispatchers.IO) {
            try {
                val translated = mutableListOf<String>()
                var idx = 0
                // Chunk lines cleanly within MyMemory 500-byte per-request limit
                while (idx < lines.size) {
                    ensureActive()
                    val batch = mutableListOf<String>()
                    var charCount = 0
                    while (idx < lines.size) {
                        val line = lines[idx].trim().ifEmpty { " " }
                        val projected = charCount + line.length + 2
                        if (batch.isNotEmpty() && projected > 360) break
                        batch.add(line)
                        charCount = projected
                        idx++
                    }

                    val joined = batch.joinToString("\n")
                    val rawTranslated = requestMyMemory(
                        text = joined,
                        fromCode = sourceLang.code,
                        toCode = targetLang.code
                    )
                    val split = rawTranslated.split("\n")
                    if (split.size == batch.size) {
                        translated.addAll(split.map { it.trim() })
                    } else {
                        // Safe line-by-line fallback for that batch so lines remain 1:1 aligned
                        for (single in batch) {
                            ensureActive()
                            if (single.isBlank()) {
                                translated.add("")
                            } else {
                                val res = runCatching {
                                    requestMyMemory(single, sourceLang.code, targetLang.code).trim()
                                }.getOrDefault(single)
                                translated.add(res)
                            }
                        }
                    }
                }

                translationCache[cacheKey] = translated
                Result.success(translated)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Throwable) {
                Log.w("LyricsRepository", "Translation failed for $trackId", e)
                Result.failure(e)
            }
        }
    }

    private fun fetchLrclibExact(track: Track): JSONObject? {
        return runCatching {
            val cleanTitle = cleanTrackTitle(track.title)
            val params = buildString {
                append("artist_name=").append(encode(track.artist))
                append("&track_name=").append(encode(cleanTitle))
                if (track.album.isNotBlank() && !track.album.equals("Audius", ignoreCase = true)) {
                    append("&album_name=").append(encode(track.album))
                }
                // Only pass duration when it represents full track length (not a 30s preview clip!)
                if (!track.isPreviewOnly && track.durationMs >= 40_000L) {
                    append("&duration=").append(track.durationMs / 1000L)
                }
            }
            val url = "https://lrclib.net/api/get?$params"
            val request = lrclibRequest(url)
            client.newCall(request).execute().use { response ->
                if (response.code == 404) return@use null
                if (!response.isSuccessful) throw IllegalStateException("LRCLIB HTTP ${response.code}")
                val body = response.body?.string() ?: return@use null
                JSONObject(body)
            }
        }.getOrNull()
    }

    private fun fetchLrclibSearchBest(track: Track): JSONObject? {
        val cleanTitle = cleanTrackTitle(track.title)
        val url = "https://lrclib.net/api/search?track_name=${encode(cleanTitle)}&artist_name=${encode(track.artist)}"
        val arr = executeLrclibSearch(url)
        val fallbackArr = if (arr.length() == 0) {
            executeLrclibSearch("https://lrclib.net/api/search?q=${encode("${track.artist} $cleanTitle")}")
        } else {
            arr
        }
        if (fallbackArr.length() == 0) return null

        var bestObj: JSONObject? = null
        var bestScore = -1.0
        val targetDurSec = if (!track.isPreviewOnly && track.durationMs >= 40_000L) {
            track.durationMs / 1000.0
        } else null

        for (i in 0 until fallbackArr.length()) {
            val obj = fallbackArr.getJSONObject(i)
            val hasSynced = obj.optString("syncedLyrics").let { it.isNotBlank() && it != "null" }
            val hasPlain = obj.optString("plainLyrics").let { it.isNotBlank() && it != "null" }
            val isInstrumental = obj.optBoolean("instrumental", false)
            if (!hasSynced && !hasPlain && !isInstrumental) continue

            val titleMatch = if (obj.optString("trackName").lowercase().contains(cleanTitle.lowercase())) 2.0 else 0.0
            val artistMatch = if (obj.optString("artistName").lowercase().contains(track.artist.lowercase().take(10))) 2.0 else 0.0
            val syncBonus = if (hasSynced) 3.0 else if (hasPlain) 1.0 else 0.2
            val durPenalty = if (targetDurSec != null) {
                val recDur = obj.optDouble("duration", targetDurSec)
                (abs(recDur - targetDurSec) / 30.0).coerceAtMost(2.0)
            } else 0.0
            val score = titleMatch + artistMatch + syncBonus - durPenalty
            if (score > bestScore) {
                bestScore = score
                bestObj = obj
            }
        }
        return bestObj
    }

    private fun executeLrclibSearch(url: String): JSONArray {
        val request = lrclibRequest(url)
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("LRCLIB search HTTP ${response.code}")
            }
            val body = response.body?.string() ?: "[]"
            return JSONArray(body)
        }
    }

    private fun lrclibRequest(url: String): Request =
        Request.Builder()
            .url(url)
            .header("User-Agent", "SONIQMusic/1.1 (Android; JetpackCompose)")
            .header("Accept", "application/json")
            .build()

    private fun requestMyMemory(text: String, fromCode: String, toCode: String): String {
        val url = "https://api.mymemory.translated.net/get?q=${encode(text)}&langpair=$fromCode|$toCode"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "SONIQMusic/1.1")
            .header("Accept", "application/json")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("MyMemory HTTP ${response.code}")
            }
            val json = JSONObject(response.body?.string() ?: "{}")
            val responseData = json.optJSONObject("responseData")
            val translatedText = responseData?.optString("translatedText")
                ?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Empty translation response")
            val status = json.optInt("responseStatus", 200)
            if (status >= 400 || translatedText.contains("MYMEMORY WARNING", ignoreCase = true)) {
                throw IllegalStateException("Translation quota exceeded")
            }
            return translatedText
        }
    }

    private fun parseLrcLyrics(lrc: String): List<LyricLine> {
        val timeRegex = Regex("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?]")
        val result = mutableListOf<LyricLine>()
        for (rawLine in lrc.lines()) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) continue
            val matches = timeRegex.findAll(trimmed).toList()
            if (matches.isEmpty()) continue
            val text = trimmed.replace(timeRegex, "").trim()
            if (text.isEmpty()) continue
            for (match in matches) {
                val min = match.groupValues[1].toLongOrNull() ?: 0L
                val sec = match.groupValues[2].toLongOrNull() ?: 0L
                val fracRaw = match.groupValues[3]
                val msPart = when (fracRaw.length) {
                    0 -> 0L
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    else -> fracRaw.take(3).toLongOrNull() ?: 0L
                }
                val totalMs = min * 60_000L + sec * 1000L + msPart
                result.add(LyricLine(timestampMs = totalMs, original = text, translation = ""))
            }
        }
        return result.sortedBy { it.timestampMs }
    }

    private fun parsePlainLyrics(plain: String): List<LyricLine> =
        plain.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapIndexed { idx, line ->
                LyricLine(timestampMs = idx * 4_000L, original = line, translation = "")
            }

    private fun cleanTrackTitle(title: String): String =
        title
            .replace(Regex("\\s*\\(feat\\..*?\\)", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s*\\[feat\\..*?]", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s*-\\s*Remaster(ed)?.*$", RegexOption.IGNORE_CASE), "")
            .trim()

    private fun detectLanguage(lines: List<String>): AppLanguage {
        val sample = lines.take(24).joinToString(" ").lowercase()
        val spanishHits = Regex("\\b(que|para|como|pero|todo|esta|estoy|eres|tengo|quiero|cuando|donde|amor|corazón|noche|vida|bailando|contigo|conmigo|más|sin|solo|soy|por)\\b")
            .findAll(sample).count() +
            sample.count { it in "áéíóúñ¿¡" }
        val englishHits = Regex("\\b(the|you|and|that|with|have|this|from|your|just|like|love|know|when|don't|can't|will|been|into|never|night|heart|baby|yeah)\\b")
            .findAll(sample).count()
        return if (spanishHits >= englishHits) AppLanguage.ES else AppLanguage.EN
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")
}
