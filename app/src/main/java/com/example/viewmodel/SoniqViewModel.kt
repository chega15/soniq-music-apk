package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoniqAudioEngine
import com.example.data.DemoMusicCatalog
import com.example.data.SoniqPreferencesRepository
import com.example.data.remote.GlobalMusicRepository
import com.example.data.remote.LyricsRepository
import com.example.model.AlbumDetail
import com.example.model.AppLanguage
import com.example.model.ArtistProfileDetail
import com.example.model.AudioSourceType
import com.example.model.BackdropStyle
import com.example.model.BottomTab
import com.example.model.CustomAccent
import com.example.model.LyricsDisplayMode
import com.example.model.MusicGenre
import com.example.model.OnlineAlbum
import com.example.model.OnlineArtist
import com.example.model.RepeatMode
import com.example.model.SearchSuggestion
import com.example.model.SearchTabFilter
import com.example.model.SoniqPreferences
import com.example.model.ThemeMode
import com.example.model.Track
import com.example.model.TrackLyricsData
import com.example.model.UserPlaylist
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

data class SoniqUiState(
    val catalog: List<Track> = DemoMusicCatalog.tracks,
    val preferences: SoniqPreferences = SoniqPreferences(),
    val activeTab: BottomTab = BottomTab.HOME,
    val selectedHomeGenre: MusicGenre = MusicGenre.ALL,
    // Global live search state
    val searchQuery: String = "",
    val searchGenre: MusicGenre = MusicGenre.ALL,
    val searchTabFilter: SearchTabFilter = SearchTabFilter.ALL,
    val isSearching: Boolean = false,
    val hasPerformedRemoteSearch: Boolean = false,
    val searchError: Boolean = false,
    val searchSuggestions: List<SearchSuggestion> = emptyList(),
    val showSuggestions: Boolean = false,
    val remoteArtists: List<OnlineArtist> = emptyList(),
    val remoteSongs: List<Track> = emptyList(),
    val remoteAlbums: List<OnlineAlbum> = emptyList(),
    // Artist profile & album detail overlays
    val openedArtist: OnlineArtist? = null,
    val artistProfileDetail: ArtistProfileDetail? = null,
    val isLoadingArtistProfile: Boolean = false,
    val artistProfileError: Boolean = false,
    val openedAlbum: OnlineAlbum? = null,
    val albumDetail: AlbumDetail? = null,
    val isLoadingAlbumDetail: Boolean = false,
    val albumDetailError: Boolean = false,
    // Player & queue
    val activeQueue: List<Track> = DemoMusicCatalog.tracks,
    val currentTrack: Track = DemoMusicCatalog.tracks.first(),
    val isPlaying: Boolean = false,
    val isPreparingAudio: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = DemoMusicCatalog.tracks.first().durationMs,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.ALL,
    val showNowPlaying: Boolean = false,
    val showLyrics: Boolean = false,
    val lyricsDisplayMode: LyricsDisplayMode = LyricsDisplayMode.ORIGINAL,
    val lyricsData: TrackLyricsData? = null,
    val isLoadingLyrics: Boolean = false,
    val lyricsError: Boolean = false,
    val lyricsTargetLanguage: AppLanguage = AppLanguage.ES,
    val isTranslatingLyrics: Boolean = false,
    val lyricsTranslationError: Boolean = false,
    val translatedLines: List<String> = emptyList(),
    val playbackErrorTrackId: String? = null,
    val statusMessage: String? = null
) {
    val activeLyricIndex: Int
        get() {
            val data = lyricsData
            val lines = data?.lines ?: currentTrack.lyrics
            val isSynced = data?.isSynced ?: currentTrack.lyrics.isNotEmpty()
            if (lines.isEmpty() || !isSynced) return -1
            val idx = lines.indexOfLast { it.timestampMs <= positionMs }
            return if (idx >= 0) idx else 0
        }

    val filteredHomeTracks: List<Track>
        get() = if (selectedHomeGenre == MusicGenre.ALL) catalog
        else catalog.filter { it.genre == selectedHomeGenre }

    val knownTracksById: Map<String, Track>
        get() = buildMap {
            catalog.forEach { put(it.id, it) }
            preferences.savedRemoteTracks.forEach { put(it.id, it) }
            remoteSongs.forEach { put(it.id, it) }
            artistProfileDetail?.topTracks?.forEach { put(it.id, it) }
            albumDetail?.tracks?.forEach { put(it.id, it) }
            activeQueue.forEach { put(it.id, it) }
        }

    val recentlyPlayedTracks: List<Track>
        get() {
            val map = knownTracksById
            val fromHistory = preferences.recentTrackIds.mapNotNull { map[it] }
            return if (fromHistory.isNotEmpty()) fromHistory else catalog.take(4)
        }

    val favoriteTracks: List<Track>
        get() {
            val map = knownTracksById
            return preferences.likedTrackIds.mapNotNull { map[it] }
        }

    val allLibraryTracks: List<Track>
        get() = (catalog + preferences.savedRemoteTracks).distinctBy { it.id }

    val localSearchMatches: List<Track>
        get() {
            val q = searchQuery.trim().lowercase()
            return catalog.filter { track ->
                val matchesGenre = searchGenre == MusicGenre.ALL || track.genre == searchGenre
                val matchesQuery = q.isEmpty() ||
                    track.title.lowercase().contains(q) ||
                    track.artist.lowercase().contains(q) ||
                    track.album.lowercase().contains(q) ||
                    track.descriptionEs.lowercase().contains(q) ||
                    track.descriptionEn.lowercase().contains(q) ||
                    track.lyrics.any {
                        it.original.lowercase().contains(q) || it.translation.lowercase().contains(q)
                    }
                matchesGenre && matchesQuery
            }
        }
}

class SoniqViewModel(application: Application) : AndroidViewModel(application) {

    private val preferencesRepository = SoniqPreferencesRepository(application.applicationContext)
    private val audioEngine = SoniqAudioEngine(application.applicationContext)
    private val musicRepository = GlobalMusicRepository()
    private val lyricsRepository = LyricsRepository()

    private val _uiState = MutableStateFlow(SoniqUiState())
    val uiState: StateFlow<SoniqUiState> = _uiState.asStateFlow()

    private var positionTickerJob: Job? = null
    private var prepareJob: Job? = null
    private var suggestJob: Job? = null
    private var searchJob: Job? = null
    private var artistProfileJob: Job? = null
    private var albumDetailJob: Job? = null
    private var lyricsJob: Job? = null
    private var translateJob: Job? = null

    init {
        audioEngine.setOnCompletionListener {
            onTrackCompleted()
        }
        viewModelScope.launch {
            preferencesRepository.preferencesFlow.collect { prefs ->
                _uiState.update { it.copy(preferences = prefs) }
            }
        }
        // Preload bundled lyrics for the initial featured track
        fetchLyricsForTrack(_uiState.value.currentTrack)
    }

    fun selectTab(tab: BottomTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectHomeGenre(genre: MusicGenre) {
        _uiState.update { it.copy(selectedHomeGenre = genre) }
    }

    fun selectSearchTab(tab: SearchTabFilter) {
        _uiState.update { it.copy(searchTabFilter = tab) }
    }

    fun selectSearchGenre(genre: MusicGenre) {
        _uiState.update {
            it.copy(
                searchGenre = genre,
                searchQuery = if (genre == MusicGenre.ALL) it.searchQuery else ""
            )
        }
        if (genre != MusicGenre.ALL) {
            searchJob?.cancel()
            suggestJob?.cancel()
            _uiState.update {
                it.copy(
                    hasPerformedRemoteSearch = false,
                    showSuggestions = false,
                    remoteArtists = emptyList(),
                    remoteSongs = emptyList(),
                    remoteAlbums = emptyList(),
                    searchError = false
                )
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update {
            it.copy(
                searchQuery = query,
                searchGenre = if (query.isNotBlank()) MusicGenre.ALL else it.searchGenre,
                searchError = false
            )
        }
        suggestJob?.cancel()
        searchJob?.cancel()

        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _uiState.update {
                it.copy(
                    isSearching = false,
                    hasPerformedRemoteSearch = false,
                    showSuggestions = false,
                    searchSuggestions = emptyList(),
                    remoteArtists = emptyList(),
                    remoteSongs = emptyList(),
                    remoteAlbums = emptyList()
                )
            }
            return
        }

        if (trimmed.length >= 2) {
            _uiState.update { it.copy(showSuggestions = true) }
            suggestJob = viewModelScope.launch {
                delay(240L)
                val suggestions = musicRepository.fetchSuggestions(
                    rawQuery = trimmed,
                    language = _uiState.value.preferences.language
                )
                if (_uiState.value.searchQuery.trim() == trimmed) {
                    _uiState.update { it.copy(searchSuggestions = suggestions) }
                }
            }

            // Also run live global search smoothly after brief typing pause
            searchJob = viewModelScope.launch {
                delay(520L)
                performGlobalSearchInternal(trimmed, hideSuggestions = false)
            }
        }
    }

    fun submitSearch(queryOverride: String? = null) {
        val target = (queryOverride ?: _uiState.value.searchQuery).trim()
        if (target.isEmpty()) return
        suggestJob?.cancel()
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                searchQuery = target,
                searchGenre = MusicGenre.ALL,
                showSuggestions = false
            )
        }
        searchJob = viewModelScope.launch {
            performGlobalSearchInternal(target, hideSuggestions = true)
        }
    }

    fun dismissSuggestions() {
        _uiState.update { it.copy(showSuggestions = false) }
    }

    private suspend fun performGlobalSearchInternal(query: String, hideSuggestions: Boolean) {
        _uiState.update {
            it.copy(
                isSearching = true,
                searchError = false,
                showSuggestions = if (hideSuggestions) false else it.showSuggestions
            )
        }

        val result = musicRepository.searchAll(
            rawQuery = query,
            language = _uiState.value.preferences.language
        )

        if (_uiState.value.searchQuery.trim() != query) return

        val failedCompletely = result.providersReachable == 0 &&
            result.artists.isEmpty() && result.songs.isEmpty() && result.albums.isEmpty()

        _uiState.update {
            it.copy(
                isSearching = false,
                hasPerformedRemoteSearch = true,
                searchError = failedCompletely,
                remoteArtists = result.artists,
                remoteSongs = result.songs,
                remoteAlbums = result.albums
            )
        }
    }

    fun openArtistProfile(artist: OnlineArtist) {
        artistProfileJob?.cancel()
        _uiState.update {
            it.copy(
                openedArtist = artist,
                artistProfileDetail = null,
                isLoadingArtistProfile = true,
                artistProfileError = false,
                showSuggestions = false
            )
        }
        artistProfileJob = viewModelScope.launch {
            val res = musicRepository.loadArtistProfile(artist, _uiState.value.preferences.language)
            res.onSuccess { detail ->
                _uiState.update {
                    it.copy(
                        openedArtist = detail.artist,
                        artistProfileDetail = detail,
                        isLoadingArtistProfile = false,
                        artistProfileError = false
                    )
                }
            }.onFailure {
                _uiState.update {
                    it.copy(
                        isLoadingArtistProfile = false,
                        artistProfileError = true
                    )
                }
            }
        }
    }

    fun openArtistByIdAndName(artistId: String?, artistName: String, provider: String, pictureUrl: String? = null) {
        val resolvedId = artistId ?: "search:$artistName"
        openArtistProfile(
            OnlineArtist(
                id = resolvedId,
                name = artistName,
                pictureUrl = pictureUrl,
                sourceProvider = provider
            )
        )
    }

    fun closeArtistProfile() {
        artistProfileJob?.cancel()
        _uiState.update {
            it.copy(
                openedArtist = null,
                artistProfileDetail = null,
                isLoadingArtistProfile = false,
                artistProfileError = false
            )
        }
    }

    fun openAlbumDetail(album: OnlineAlbum) {
        albumDetailJob?.cancel()
        _uiState.update {
            it.copy(
                openedAlbum = album,
                albumDetail = null,
                isLoadingAlbumDetail = true,
                albumDetailError = false,
                showSuggestions = false
            )
        }
        albumDetailJob = viewModelScope.launch {
            val res = musicRepository.loadAlbumDetail(album, _uiState.value.preferences.language)
            res.onSuccess { detail ->
                _uiState.update {
                    it.copy(
                        openedAlbum = detail.album,
                        albumDetail = detail,
                        isLoadingAlbumDetail = false,
                        albumDetailError = false
                    )
                }
            }.onFailure {
                _uiState.update {
                    it.copy(
                        isLoadingAlbumDetail = false,
                        albumDetailError = true
                    )
                }
            }
        }
    }

    fun closeAlbumDetail() {
        albumDetailJob?.cancel()
        _uiState.update {
            it.copy(
                openedAlbum = null,
                albumDetail = null,
                isLoadingAlbumDetail = false,
                albumDetailError = false
            )
        }
    }

    fun openNowPlaying() {
        _uiState.update { it.copy(showNowPlaying = true) }
    }

    fun closeNowPlaying() {
        _uiState.update { it.copy(showNowPlaying = false) }
    }

    fun openLyrics(track: Track? = null) {
        val target = track ?: _uiState.value.currentTrack
        val switchingTrack = target.id != _uiState.value.currentTrack.id
        if (switchingTrack) {
            playTrack(target)
        }
        _uiState.update {
            it.copy(
                showLyrics = true,
                lyricsTargetLanguage = it.preferences.language
            )
        }
        // Always ensure real lyrics are fetched for the active track without interrupting playback
        val currentData = _uiState.value.lyricsData
        if (currentData?.trackId != target.id || _uiState.value.lyricsError) {
            fetchLyricsForTrack(target)
        }
    }

    fun closeLyrics() {
        _uiState.update { it.copy(showLyrics = false) }
    }

    fun retryLoadLyrics() {
        fetchLyricsForTrack(_uiState.value.currentTrack)
    }

    fun setLyricsDisplayMode(mode: LyricsDisplayMode) {
        _uiState.update {
            it.copy(
                lyricsDisplayMode = mode,
                lyricsTranslationError = false
            )
        }
        if (mode == LyricsDisplayMode.TRANSLATION || mode == LyricsDisplayMode.BILINGUAL) {
            ensureLyricsTranslated()
        }
    }

    fun toggleTranslateLyrics() {
        val nextMode = if (_uiState.value.lyricsDisplayMode == LyricsDisplayMode.TRANSLATION) {
            LyricsDisplayMode.ORIGINAL
        } else {
            LyricsDisplayMode.TRANSLATION
        }
        setLyricsDisplayMode(nextMode)
    }

    fun setLyricsTargetLanguage(language: AppLanguage) {
        if (_uiState.value.lyricsTargetLanguage == language &&
            _uiState.value.translatedLines.isNotEmpty()
        ) {
            return
        }
        _uiState.update {
            it.copy(
                lyricsTargetLanguage = language,
                translatedLines = emptyList(),
                lyricsTranslationError = false
            )
        }
        if (_uiState.value.lyricsDisplayMode != LyricsDisplayMode.ORIGINAL) {
            ensureLyricsTranslated()
        }
    }

    private fun fetchLyricsForTrack(track: Track) {
        lyricsJob?.cancel()
        translateJob?.cancel()
        _uiState.update {
            it.copy(
                lyricsData = if (it.lyricsData?.trackId == track.id) it.lyricsData else null,
                isLoadingLyrics = true,
                lyricsError = false,
                translatedLines = emptyList(),
                isTranslatingLyrics = false,
                lyricsTranslationError = false
            )
        }
        lyricsJob = viewModelScope.launch {
            val result = lyricsRepository.fetchLyrics(track)
            if (_uiState.value.currentTrack.id != track.id) return@launch
            result.onSuccess { data ->
                val defaultTarget = if (data != null && data.detectedLanguage == _uiState.value.lyricsTargetLanguage) {
                    if (data.detectedLanguage == AppLanguage.ES) AppLanguage.EN else AppLanguage.ES
                } else {
                    _uiState.value.lyricsTargetLanguage
                }
                _uiState.update {
                    it.copy(
                        lyricsData = data,
                        isLoadingLyrics = false,
                        lyricsError = false,
                        lyricsTargetLanguage = defaultTarget
                    )
                }
                if (_uiState.value.lyricsDisplayMode != LyricsDisplayMode.ORIGINAL &&
                    data != null && data.lines.isNotEmpty()
                ) {
                    ensureLyricsTranslated()
                }
            }.onFailure {
                _uiState.update {
                    it.copy(
                        isLoadingLyrics = false,
                        lyricsError = true
                    )
                }
            }
        }
    }

    private fun ensureLyricsTranslated() {
        val state = _uiState.value
        val data = state.lyricsData ?: return
        if (data.lines.isEmpty()) return

        val targetLang = state.lyricsTargetLanguage
        // Fast path for bundled original SONIQ tracks that already include bilingual lyrics
        if (data.pretranslatedLanguage != null) {
            val lines = if (targetLang == data.pretranslatedLanguage) {
                data.lines.map { it.translation }
            } else {
                data.lines.map { it.original }
            }
            _uiState.update {
                it.copy(
                    translatedLines = lines,
                    isTranslatingLyrics = false,
                    lyricsTranslationError = false
                )
            }
            return
        }

        if (data.detectedLanguage == targetLang) {
            _uiState.update {
                it.copy(
                    translatedLines = data.lines.map { l -> l.original },
                    isTranslatingLyrics = false,
                    lyricsTranslationError = false
                )
            }
            return
        }

        translateJob?.cancel()
        _uiState.update { it.copy(isTranslatingLyrics = true, lyricsTranslationError = false) }
        translateJob = viewModelScope.launch {
            val res = lyricsRepository.translateLines(
                trackId = data.trackId,
                lines = data.lines.map { it.original },
                sourceLang = data.detectedLanguage,
                targetLang = targetLang
            )
            if (_uiState.value.currentTrack.id != data.trackId) return@launch
            res.onSuccess { translated ->
                _uiState.update {
                    it.copy(
                        translatedLines = translated,
                        isTranslatingLyrics = false,
                        lyricsTranslationError = false
                    )
                }
            }.onFailure {
                _uiState.update {
                    it.copy(
                        isTranslatingLyrics = false,
                        lyricsTranslationError = true
                    )
                }
            }
        }
    }

    fun playTrack(
        track: Track,
        openPlayer: Boolean = false,
        queue: List<Track>? = null
    ) {
        if (track.sourceType == AudioSourceType.METADATA_ONLY || !track.hasPlayableAudio) {
            _uiState.update {
                it.copy(
                    currentTrack = track,
                    isPlaying = false,
                    isPreparingAudio = false,
                    showNowPlaying = openPlayer || it.showNowPlaying,
                    playbackErrorTrackId = track.id,
                    activeQueue = queue ?: it.activeQueue
                )
            }
            return
        }

        val state = _uiState.value
        val newQueue = queue?.filter { it.hasPlayableAudio }?.takeIf { it.isNotEmpty() } ?: state.activeQueue

        if (state.currentTrack.id == track.id && audioEngine.isPrepared(track.id)) {
            if (!state.isPlaying) {
                audioEngine.play()
                _uiState.update {
                    it.copy(
                        isPlaying = true,
                        activeQueue = newQueue,
                        showNowPlaying = openPlayer || it.showNowPlaying,
                        playbackErrorTrackId = null
                    )
                }
                startTicker()
            } else if (openPlayer) {
                _uiState.update { it.copy(showNowPlaying = true, activeQueue = newQueue) }
            }
            return
        }

        prepareJob?.cancel()
        positionTickerJob?.cancel()

        _uiState.update {
            it.copy(
                currentTrack = track,
                activeQueue = newQueue,
                isPreparingAudio = true,
                isPlaying = false,
                positionMs = 0L,
                durationMs = if (track.isPreviewOnly) 30_000L else track.durationMs,
                showNowPlaying = openPlayer || it.showNowPlaying,
                playbackErrorTrackId = null
            )
        }

        // Keep lyrics synchronized whenever the active track changes
        fetchLyricsForTrack(track)

        prepareJob = viewModelScope.launch {
            preferencesRepository.recordRecent(track)
            val result = audioEngine.prepareAndPlay(track, startPositionMs = 0L, autoPlay = true)
            result.onSuccess { actualDurationMs ->
                _uiState.update {
                    it.copy(
                        isPreparingAudio = false,
                        isPlaying = true,
                        positionMs = 0L,
                        durationMs = actualDurationMs.coerceAtLeast(1L),
                        playbackErrorTrackId = null
                    )
                }
                startTicker()
            }.onFailure {
                _uiState.update {
                    it.copy(
                        isPreparingAudio = false,
                        isPlaying = false,
                        playbackErrorTrackId = track.id
                    )
                }
            }
        }
    }

    fun togglePlayPause() {
        val state = _uiState.value
        if (state.isPreparingAudio) return

        if (audioEngine.isPrepared(state.currentTrack.id)) {
            if (state.isPlaying) {
                audioEngine.pause()
                positionTickerJob?.cancel()
                _uiState.update { it.copy(isPlaying = false) }
            } else {
                audioEngine.play()
                _uiState.update { it.copy(isPlaying = true, playbackErrorTrackId = null) }
                startTicker()
            }
        } else {
            playTrack(state.currentTrack, openPlayer = false)
        }
    }

    fun seekTo(positionMs: Long) {
        val state = _uiState.value
        val clamped = positionMs.coerceIn(0L, state.durationMs.coerceAtLeast(1L))
        if (audioEngine.isPrepared(state.currentTrack.id)) {
            audioEngine.seekTo(clamped)
            _uiState.update { it.copy(positionMs = clamped) }
        } else if (state.currentTrack.hasPlayableAudio) {
            prepareJob?.cancel()
            positionTickerJob?.cancel()
            _uiState.update {
                it.copy(isPreparingAudio = true, positionMs = clamped, playbackErrorTrackId = null)
            }
            prepareJob = viewModelScope.launch {
                val result = audioEngine.prepareAndPlay(state.currentTrack, clamped, autoPlay = true)
                result.onSuccess { actualDurationMs ->
                    _uiState.update {
                        it.copy(
                            isPreparingAudio = false,
                            isPlaying = true,
                            positionMs = clamped,
                            durationMs = actualDurationMs.coerceAtLeast(1L)
                        )
                    }
                    startTicker()
                }.onFailure {
                    _uiState.update {
                        it.copy(
                            isPreparingAudio = false,
                            isPlaying = false,
                            playbackErrorTrackId = state.currentTrack.id
                        )
                    }
                }
            }
        }
    }

    fun skipNext() {
        val state = _uiState.value
        val list = state.activeQueue.ifEmpty { state.catalog }
        if (list.isEmpty()) return
        val nextTrack = if (state.shuffleEnabled && list.size > 1) {
            list.filterNot { it.id == state.currentTrack.id }.random()
        } else {
            val currentIdx = list.indexOfFirst { it.id == state.currentTrack.id }.coerceAtLeast(0)
            list[(currentIdx + 1) % list.size]
        }
        playTrack(nextTrack, queue = list)
    }

    fun skipPrevious() {
        val state = _uiState.value
        if (state.positionMs > 3_500L && audioEngine.isPrepared(state.currentTrack.id)) {
            seekTo(0L)
            return
        }
        val list = state.activeQueue.ifEmpty { state.catalog }
        if (list.isEmpty()) return
        val currentIdx = list.indexOfFirst { it.id == state.currentTrack.id }.coerceAtLeast(0)
        val prevIdx = if (currentIdx - 1 < 0) list.lastIndex else currentIdx - 1
        playTrack(list[prevIdx], queue = list)
    }

    fun toggleShuffle() {
        _uiState.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun cycleRepeatMode() {
        _uiState.update {
            val next = when (it.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            it.copy(repeatMode = next)
        }
    }

    private fun onTrackCompleted() {
        val state = _uiState.value
        when (state.repeatMode) {
            RepeatMode.ONE -> {
                seekTo(0L)
                audioEngine.play()
                _uiState.update { it.copy(isPlaying = true, positionMs = 0L) }
                startTicker()
            }
            RepeatMode.ALL -> skipNext()
            RepeatMode.OFF -> {
                val list = state.activeQueue.ifEmpty { state.catalog }
                val currentIdx = list.indexOfFirst { it.id == state.currentTrack.id }
                if (currentIdx in 0 until list.lastIndex) {
                    skipNext()
                } else {
                    positionTickerJob?.cancel()
                    _uiState.update { it.copy(isPlaying = false, positionMs = it.durationMs) }
                }
            }
        }
    }

    private fun startTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = viewModelScope.launch {
            while (isActive) {
                if (audioEngine.isPlaying()) {
                    _uiState.update { state ->
                        val realDur = audioEngine.durationMs()
                        val dur = if (realDur > 0L) realDur else state.durationMs
                        state.copy(
                            positionMs = audioEngine.currentPositionMs().coerceAtMost(dur),
                            durationMs = dur
                        )
                    }
                }
                delay(180L)
            }
        }
    }

    fun toggleLike(track: Track) {
        viewModelScope.launch {
            preferencesRepository.toggleLike(track)
        }
    }

    fun toggleLikeById(trackId: String) {
        val track = _uiState.value.knownTracksById[trackId] ?: return
        toggleLike(track)
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun cycleQuickTheme() {
        val next = when (_uiState.value.preferences.themeMode) {
            ThemeMode.DARK -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.CUSTOM
            ThemeMode.CUSTOM -> ThemeMode.DARK
        }
        setThemeMode(next)
    }

    fun setCustomAccent(accent: CustomAccent) {
        viewModelScope.launch {
            preferencesRepository.setCustomAccent(accent)
            if (_uiState.value.preferences.themeMode != ThemeMode.CUSTOM) {
                preferencesRepository.setThemeMode(ThemeMode.CUSTOM)
            }
        }
    }

    fun setCustomDarkBase(useDark: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setCustomDarkBase(useDark)
        }
    }

    fun setBackdropStyle(style: BackdropStyle) {
        viewModelScope.launch {
            preferencesRepository.setBackdropStyle(style)
        }
    }

    fun setBackdropIntensity(intensity: Float) {
        viewModelScope.launch {
            preferencesRepository.setBackdropIntensity(intensity)
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            preferencesRepository.setLanguage(language)
        }
    }

    fun createPlaylist(rawName: String) {
        val name = rawName.trim()
        if (name.isEmpty()) return
        val newPlaylist = UserPlaylist(
            id = UUID.randomUUID().toString(),
            name = name,
            trackIds = emptyList()
        )
        viewModelScope.launch {
            val updated = _uiState.value.preferences.playlists + newPlaylist
            preferencesRepository.savePlaylists(updated)
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            val updated = _uiState.value.preferences.playlists.filterNot { it.id == playlistId }
            preferencesRepository.savePlaylists(updated)
        }
    }

    fun addTrackToPlaylist(playlistId: String, track: Track, confirmationMessage: String) {
        viewModelScope.launch {
            if (track.isRemote) {
                preferencesRepository.cacheRemoteTrack(track)
            }
            val updated = _uiState.value.preferences.playlists.map { playlist ->
                if (playlist.id == playlistId && track.id !in playlist.trackIds) {
                    playlist.copy(trackIds = playlist.trackIds + track.id)
                } else {
                    playlist
                }
            }
            preferencesRepository.savePlaylists(updated)
            _uiState.update { it.copy(statusMessage = confirmationMessage) }
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        viewModelScope.launch {
            val updated = _uiState.value.preferences.playlists.map { playlist ->
                if (playlist.id == playlistId) {
                    playlist.copy(trackIds = playlist.trackIds.filterNot { it == trackId })
                } else {
                    playlist
                }
            }
            preferencesRepository.savePlaylists(updated)
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        positionTickerJob?.cancel()
        prepareJob?.cancel()
        suggestJob?.cancel()
        searchJob?.cancel()
        artistProfileJob?.cancel()
        albumDetailJob?.cancel()
        lyricsJob?.cancel()
        translateJob?.cancel()
        audioEngine.releasePlayer()
    }
}
