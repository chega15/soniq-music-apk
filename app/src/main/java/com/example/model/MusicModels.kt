package com.example.model

import androidx.annotation.DrawableRes
import com.example.R

enum class AppLanguage(val code: String) {
    ES("es"),
    EN("en");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: ES
    }
}

enum class ThemeMode {
    DARK,
    LIGHT,
    CUSTOM
}

enum class CustomAccent(val key: String) {
    AMBER("amber"),
    EMERALD("emerald"),
    CYAN("cyan"),
    ROSE("rose"),
    VIOLET("violet");

    companion object {
        fun fromKey(key: String?): CustomAccent =
            entries.firstOrNull { it.key == key } ?: AMBER
    }
}

enum class BackdropStyle(val key: String) {
    NOCTURNE("nocturne"),
    AURORA("aurora"),
    VINYL("vinyl"),
    SUNSET("sunset"),
    NONE("none");

    companion object {
        fun fromKey(key: String?): BackdropStyle =
            entries.firstOrNull { it.key == key } ?: NOCTURNE
    }
}

enum class LyricsDisplayMode {
    ORIGINAL,
    TRANSLATION,
    BILINGUAL
}

enum class RepeatMode {
    OFF,
    ALL,
    ONE
}

enum class BottomTab {
    HOME,
    SEARCH,
    LIBRARY,
    SETTINGS
}

enum class MusicGenre {
    ALL,
    ELECTRONIC,
    AMBIENT,
    LOFI,
    ACOUSTIC
}

enum class SynthStyle {
    SYNTH_NOCTURNE,
    LOFI_WARM,
    AMBIENT_PAD,
    CHILLWAVE,
    PIANO_DREAM,
    DEEP_AURORA
}

enum class AudioSourceType {
    LOCAL_SYNTH,
    FULL_STREAM,
    PREVIEW_30S,
    METADATA_ONLY
}

enum class SearchTabFilter {
    ALL,
    ARTISTS,
    SONGS,
    ALBUMS
}

data class LyricLine(
    val timestampMs: Long,
    val original: String,
    val translation: String
)

data class TrackLyricsData(
    val trackId: String,
    val lines: List<LyricLine>,
    val isSynced: Boolean,
    val isInstrumental: Boolean,
    val detectedLanguage: AppLanguage,
    val sourceName: String,
    val pretranslatedLanguage: AppLanguage? = null
)

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: MusicGenre,
    val durationMs: Long,
    @DrawableRes val coverRes: Int = R.drawable.img_bg_nocturne,
    val bpm: Int = 90,
    val keyLabel: String = "—",
    val originalLang: AppLanguage = AppLanguage.ES,
    val chordProgression: List<List<Double>> = emptyList(),
    val synthStyle: SynthStyle = SynthStyle.SYNTH_NOCTURNE,
    val descriptionEs: String = "",
    val descriptionEn: String = "",
    val lyrics: List<LyricLine> = emptyList(),
    // Remote real catalog fields
    val artworkUrl: String? = null,
    val audioStreamUrl: String? = null,
    val externalUrl: String? = null,
    val sourceProvider: String = "SONIQ",
    val sourceType: AudioSourceType = AudioSourceType.LOCAL_SYNTH,
    val artistId: String? = null,
    val albumId: String? = null,
    val releaseDate: String? = null,
    val genreLabel: String? = null,
    val isExplicit: Boolean = false
) {
    val isRemote: Boolean get() = sourceType != AudioSourceType.LOCAL_SYNTH
    val isFullPlayable: Boolean get() = sourceType == AudioSourceType.LOCAL_SYNTH || sourceType == AudioSourceType.FULL_STREAM
    val isPreviewOnly: Boolean get() = sourceType == AudioSourceType.PREVIEW_30S
    val hasPlayableAudio: Boolean get() = sourceType != AudioSourceType.METADATA_ONLY &&
        (sourceType == AudioSourceType.LOCAL_SYNTH || !audioStreamUrl.isNullOrBlank())
}

data class OnlineArtist(
    val id: String,
    val name: String,
    val pictureUrl: String?,
    val sourceProvider: String,
    val fansCount: Long = 0L,
    val albumsCount: Int = 0,
    val externalUrl: String? = null,
    val genreLabel: String? = null
)

data class OnlineAlbum(
    val id: String,
    val title: String,
    val artistName: String,
    val artistId: String?,
    val coverUrl: String?,
    val releaseDate: String?,
    val trackCount: Int,
    val sourceProvider: String,
    val externalUrl: String? = null,
    val genreLabel: String? = null
)

data class ArtistProfileDetail(
    val artist: OnlineArtist,
    val topTracks: List<Track>,
    val albums: List<OnlineAlbum>
)

data class AlbumDetail(
    val album: OnlineAlbum,
    val tracks: List<Track>,
    val label: String? = null
)

data class SearchSuggestion(
    val id: String,
    val text: String,
    val subtitle: String,
    val type: SuggestionType,
    val imageUrl: String?,
    val artistRef: OnlineArtist? = null,
    val trackRef: Track? = null,
    val albumRef: OnlineAlbum? = null
)

enum class SuggestionType {
    ARTIST,
    SONG,
    ALBUM,
    QUERY
}

data class UserPlaylist(
    val id: String,
    val name: String,
    val trackIds: List<String>
)

data class SoniqPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val customAccent: CustomAccent = CustomAccent.AMBER,
    val customUseDarkBase: Boolean = true,
    val backdropStyle: BackdropStyle = BackdropStyle.NOCTURNE,
    val backdropIntensity: Float = 0.55f,
    val language: AppLanguage = AppLanguage.ES,
    val likedTrackIds: Set<String> = emptySet(),
    val recentTrackIds: List<String> = emptyList(),
    val playlists: List<UserPlaylist> = emptyList(),
    val savedRemoteTracks: List<Track> = emptyList()
)
