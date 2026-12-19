package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.R
import com.example.model.AppLanguage
import com.example.model.AudioSourceType
import com.example.model.BackdropStyle
import com.example.model.CustomAccent
import com.example.model.MusicGenre
import com.example.model.SoniqPreferences
import com.example.model.ThemeMode
import com.example.model.Track
import com.example.model.UserPlaylist
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.soniqDataStore: DataStore<Preferences> by preferencesDataStore(name = "soniq_preferences")

class SoniqPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CUSTOM_ACCENT = stringPreferencesKey("custom_accent")
        val CUSTOM_DARK_BASE = booleanPreferencesKey("custom_dark_base")
        val BACKDROP_STYLE = stringPreferencesKey("backdrop_style")
        val BACKDROP_INTENSITY = floatPreferencesKey("backdrop_intensity")
        val LANGUAGE = stringPreferencesKey("language")
        val LIKED_TRACKS = stringSetPreferencesKey("liked_tracks")
        val RECENT_TRACKS = stringPreferencesKey("recent_tracks")
        val PLAYLISTS = stringPreferencesKey("playlists")
        val SAVED_REMOTE_TRACKS = stringPreferencesKey("saved_remote_tracks")
    }

    val preferencesFlow: Flow<SoniqPreferences> = context.soniqDataStore.data.map { prefs ->
        val themeMode = runCatching {
            ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name)
        }.getOrDefault(ThemeMode.DARK)

        val recent = prefs[Keys.RECENT_TRACKS]
            ?.split(",")
            ?.filter { it.isNotBlank() }
            ?: emptyList()

        val playlists = parsePlaylists(prefs[Keys.PLAYLISTS])
        val savedRemote = parseRemoteTracks(prefs[Keys.SAVED_REMOTE_TRACKS])

        SoniqPreferences(
            themeMode = themeMode,
            customAccent = CustomAccent.fromKey(prefs[Keys.CUSTOM_ACCENT]),
            customUseDarkBase = prefs[Keys.CUSTOM_DARK_BASE] ?: true,
            backdropStyle = BackdropStyle.fromKey(prefs[Keys.BACKDROP_STYLE]),
            backdropIntensity = (prefs[Keys.BACKDROP_INTENSITY] ?: 0.55f).coerceIn(0f, 1f),
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            likedTrackIds = prefs[Keys.LIKED_TRACKS] ?: emptySet(),
            recentTrackIds = recent,
            playlists = playlists,
            savedRemoteTracks = savedRemote
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.soniqDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setCustomAccent(accent: CustomAccent) {
        context.soniqDataStore.edit { it[Keys.CUSTOM_ACCENT] = accent.key }
    }

    suspend fun setCustomDarkBase(useDark: Boolean) {
        context.soniqDataStore.edit { it[Keys.CUSTOM_DARK_BASE] = useDark }
    }

    suspend fun setBackdropStyle(style: BackdropStyle) {
        context.soniqDataStore.edit { it[Keys.BACKDROP_STYLE] = style.key }
    }

    suspend fun setBackdropIntensity(intensity: Float) {
        context.soniqDataStore.edit { it[Keys.BACKDROP_INTENSITY] = intensity.coerceIn(0f, 1f) }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.soniqDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun toggleLike(track: Track) {
        context.soniqDataStore.edit { prefs ->
            val current = (prefs[Keys.LIKED_TRACKS] ?: emptySet()).toMutableSet()
            val added = current.add(track.id)
            if (!added) {
                current.remove(track.id)
            }
            prefs[Keys.LIKED_TRACKS] = current
            if (added && track.isRemote) {
                val existing = parseRemoteTracks(prefs[Keys.SAVED_REMOTE_TRACKS])
                val updated = (listOf(track) + existing.filterNot { it.id == track.id }).take(60)
                prefs[Keys.SAVED_REMOTE_TRACKS] = serializeRemoteTracks(updated)
            }
        }
    }

    suspend fun cacheRemoteTrack(track: Track) {
        if (!track.isRemote) return
        context.soniqDataStore.edit { prefs ->
            val existing = parseRemoteTracks(prefs[Keys.SAVED_REMOTE_TRACKS])
            val updated = (listOf(track) + existing.filterNot { it.id == track.id }).take(60)
            prefs[Keys.SAVED_REMOTE_TRACKS] = serializeRemoteTracks(updated)
        }
    }

    suspend fun recordRecent(track: Track) {
        context.soniqDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_TRACKS]
                ?.split(",")
                ?.filter { it.isNotBlank() && it != track.id }
                ?: emptyList()
            val updated = (listOf(track.id) + current).take(8)
            prefs[Keys.RECENT_TRACKS] = updated.joinToString(",")
            if (track.isRemote) {
                val existing = parseRemoteTracks(prefs[Keys.SAVED_REMOTE_TRACKS])
                val saved = (listOf(track) + existing.filterNot { it.id == track.id }).take(60)
                prefs[Keys.SAVED_REMOTE_TRACKS] = serializeRemoteTracks(saved)
            }
        }
    }

    suspend fun savePlaylists(playlists: List<UserPlaylist>) {
        context.soniqDataStore.edit { prefs ->
            prefs[Keys.PLAYLISTS] = serializePlaylists(playlists)
        }
    }

    private fun serializePlaylists(playlists: List<UserPlaylist>): String {
        val array = JSONArray()
        for (playlist in playlists) {
            val obj = JSONObject()
            obj.put("id", playlist.id)
            obj.put("name", playlist.name)
            val ids = JSONArray()
            playlist.trackIds.forEach { ids.put(it) }
            obj.put("trackIds", ids)
            array.put(obj)
        }
        return array.toString()
    }

    private fun parsePlaylists(raw: String?): List<UserPlaylist> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val idsJson = obj.optJSONArray("trackIds") ?: JSONArray()
                    val ids = buildList {
                        for (j in 0 until idsJson.length()) {
                            add(idsJson.getString(j))
                        }
                    }
                    add(
                        UserPlaylist(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            trackIds = ids
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeRemoteTracks(tracks: List<Track>): String {
        val array = JSONArray()
        for (t in tracks) {
            array.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("artist", t.artist)
                    put("album", t.album)
                    put("durationMs", t.durationMs)
                    put("artworkUrl", t.artworkUrl ?: "")
                    put("audioStreamUrl", t.audioStreamUrl ?: "")
                    put("externalUrl", t.externalUrl ?: "")
                    put("sourceProvider", t.sourceProvider)
                    put("sourceType", t.sourceType.name)
                    put("artistId", t.artistId ?: "")
                    put("albumId", t.albumId ?: "")
                    put("releaseDate", t.releaseDate ?: "")
                    put("genreLabel", t.genreLabel ?: "")
                }
            )
        }
        return array.toString()
    }

    private fun parseRemoteTracks(raw: String?): List<Track> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val sourceType = runCatching {
                        AudioSourceType.valueOf(obj.optString("sourceType", AudioSourceType.PREVIEW_30S.name))
                    }.getOrDefault(AudioSourceType.PREVIEW_30S)
                    add(
                        Track(
                            id = obj.getString("id"),
                            title = obj.optString("title", "—"),
                            artist = obj.optString("artist", "—"),
                            album = obj.optString("album", ""),
                            genre = MusicGenre.ALL,
                            durationMs = obj.optLong("durationMs", 30_000L),
                            coverRes = R.drawable.img_bg_nocturne,
                            artworkUrl = obj.optString("artworkUrl").takeIf { it.isNotBlank() },
                            audioStreamUrl = obj.optString("audioStreamUrl").takeIf { it.isNotBlank() },
                            externalUrl = obj.optString("externalUrl").takeIf { it.isNotBlank() },
                            sourceProvider = obj.optString("sourceProvider", "Deezer"),
                            sourceType = sourceType,
                            artistId = obj.optString("artistId").takeIf { it.isNotBlank() },
                            albumId = obj.optString("albumId").takeIf { it.isNotBlank() },
                            releaseDate = obj.optString("releaseDate").takeIf { it.isNotBlank() },
                            genreLabel = obj.optString("genreLabel").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
