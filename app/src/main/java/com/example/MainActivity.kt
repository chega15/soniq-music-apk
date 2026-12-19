package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.stringsFor
import com.example.model.BottomTab
import com.example.model.ThemeMode
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.PhotographicBackdrop
import com.example.ui.components.SoniqLogo
import com.example.ui.screens.AlbumDetailScreen
import com.example.ui.screens.ArtistProfileScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.LyricsScreen
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.SoniqTheme
import com.example.viewmodel.SoniqViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: SoniqViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val prefs = state.preferences
            val isDark = when (prefs.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.CUSTOM -> prefs.customUseDarkBase
            }

            LaunchedEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    }
                )
            }

            SoniqTheme(
                themeMode = prefs.themeMode,
                customAccent = prefs.customAccent,
                customUseDarkBase = prefs.customUseDarkBase
            ) {
                SoniqMusicApp(viewModel = viewModel)
            }
        }
    }
}

private data class NavDestinationItem(
    val tab: BottomTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
private fun SoniqMusicApp(viewModel: SoniqViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = remember(state.preferences.language) {
        stringsFor(state.preferences.language)
    }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusMessage) {
        val message = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearStatusMessage()
    }

    val hasOverlayOpen = state.showLyrics || state.showNowPlaying ||
        state.openedAlbum != null || state.openedArtist != null

    BackHandler(enabled = !hasOverlayOpen && state.activeTab != BottomTab.HOME) {
        viewModel.selectTab(BottomTab.HOME)
    }

    val navItems = remember(strings) {
        listOf(
            NavDestinationItem(BottomTab.HOME, strings.navHome, Icons.Rounded.Home, Icons.Outlined.Home),
            NavDestinationItem(BottomTab.SEARCH, strings.navSearch, Icons.Rounded.Search, Icons.Outlined.Search),
            NavDestinationItem(BottomTab.LIBRARY, strings.navLibrary, Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic),
            NavDestinationItem(BottomTab.SETTINGS, strings.navSettings, Icons.Rounded.Settings, Icons.Outlined.Settings)
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 600.dp

        PhotographicBackdrop(
            backdropStyle = state.preferences.backdropStyle,
            intensity = state.preferences.backdropIntensity
        )

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!isExpanded) {
                    Column {
                        MiniPlayerBar(
                            track = state.currentTrack,
                            isPlaying = state.isPlaying,
                            isPreparing = state.isPreparingAudio,
                            positionMs = state.positionMs,
                            durationMs = state.durationMs,
                            strings = strings,
                            onOpenPlayer = viewModel::openNowPlaying,
                            onTogglePlayPause = viewModel::togglePlayPause,
                            onNext = viewModel::skipNext,
                            onOpenLyrics = { viewModel.openLyrics() }
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                            tonalElevation = 6.dp
                        ) {
                            navItems.forEach { item ->
                                val selected = state.activeTab == item.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize()) {
                if (isExpanded) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                            .navigationBarsPadding(),
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        header = {
                            SoniqLogo(
                                compact = true,
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp)
                            )
                        }
                    ) {
                        navItems.forEach { item ->
                            val selected = state.activeTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag("rail_${item.tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .statusBarsPadding(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentPadding = PaddingValues(
                        bottom = if (isExpanded) 96.dp else innerPadding.calculateBottomPadding()
                    )

                    Crossfade(
                        targetState = state.activeTab,
                        animationSpec = tween(220),
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp),
                        label = "tab_crossfade"
                    ) { tab ->
                        when (tab) {
                            BottomTab.HOME -> HomeScreen(
                                state = state,
                                strings = strings,
                                bottomPadding = contentPadding,
                                onPlayTrack = { track, open -> viewModel.playTrack(track, open, state.filteredHomeTracks) },
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onOpenLyrics = viewModel::openLyrics,
                                onToggleLike = viewModel::toggleLike,
                                onSelectGenre = viewModel::selectHomeGenre,
                                onCycleTheme = viewModel::cycleQuickTheme
                            )

                            BottomTab.SEARCH -> SearchScreen(
                                state = state,
                                strings = strings,
                                bottomPadding = contentPadding,
                                onQueryChange = viewModel::updateSearchQuery,
                                onSubmitSearch = viewModel::submitSearch,
                                onDismissSuggestions = viewModel::dismissSuggestions,
                                onSelectSearchTab = viewModel::selectSearchTab,
                                onSelectGenre = viewModel::selectSearchGenre,
                                onPlayTrack = { track, queue -> viewModel.playTrack(track, false, queue) },
                                onToggleLike = viewModel::toggleLike,
                                onOpenArtist = viewModel::openArtistProfile,
                                onOpenAlbum = viewModel::openAlbumDetail
                            )

                            BottomTab.LIBRARY -> LibraryScreen(
                                state = state,
                                strings = strings,
                                bottomPadding = contentPadding,
                                onPlayTrack = { track, queue -> viewModel.playTrack(track, false, queue) },
                                onToggleLike = viewModel::toggleLike,
                                onExploreHome = { viewModel.selectTab(BottomTab.HOME) },
                                onCreatePlaylist = viewModel::createPlaylist,
                                onDeletePlaylist = viewModel::deletePlaylist,
                                onAddTrackToPlaylist = viewModel::addTrackToPlaylist,
                                onRemoveTrackFromPlaylist = viewModel::removeTrackFromPlaylist
                            )

                            BottomTab.SETTINGS -> SettingsScreen(
                                state = state,
                                strings = strings,
                                bottomPadding = contentPadding,
                                onSetThemeMode = viewModel::setThemeMode,
                                onSetCustomAccent = viewModel::setCustomAccent,
                                onSetCustomDarkBase = viewModel::setCustomDarkBase,
                                onSetBackdropStyle = viewModel::setBackdropStyle,
                                onSetBackdropIntensity = viewModel::setBackdropIntensity,
                                onSetLanguage = viewModel::setLanguage
                            )
                        }
                    }

                    if (isExpanded) {
                        MiniPlayerBar(
                            track = state.currentTrack,
                            isPlaying = state.isPlaying,
                            isPreparing = state.isPreparingAudio,
                            positionMs = state.positionMs,
                            durationMs = state.durationMs,
                            strings = strings,
                            onOpenPlayer = viewModel::openNowPlaying,
                            onTogglePlayPause = viewModel::togglePlayPause,
                            onNext = viewModel::skipNext,
                            onOpenLyrics = { viewModel.openLyrics() },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .widthIn(max = 640.dp)
                                .padding(bottom = 8.dp)
                        )
                    }
                }
            }
        }

        // Artist Profile Overlay
        AnimatedVisibility(
            visible = state.openedArtist != null,
            enter = slideInVertically(initialOffsetY = { it / 2 }, animationSpec = tween(260)),
            exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(220))
        ) {
            state.openedArtist?.let { artist ->
                ArtistProfileScreen(
                    state = state,
                    artist = artist,
                    strings = strings,
                    onClose = viewModel::closeArtistProfile,
                    onRetry = { viewModel.openArtistProfile(artist) },
                    onPlayTrack = { track, queue -> viewModel.playTrack(track, false, queue) },
                    onToggleLike = viewModel::toggleLike,
                    onOpenAlbum = viewModel::openAlbumDetail
                )
            }
        }

        // Album Detail Overlay (stacks over Artist Profile if opened from discography!)
        AnimatedVisibility(
            visible = state.openedAlbum != null,
            enter = slideInVertically(initialOffsetY = { it / 2 }, animationSpec = tween(260)),
            exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(220))
        ) {
            state.openedAlbum?.let { album ->
                AlbumDetailScreen(
                    state = state,
                    album = album,
                    strings = strings,
                    onClose = viewModel::closeAlbumDetail,
                    onRetry = { viewModel.openAlbumDetail(album) },
                    onPlayTrack = { track, queue -> viewModel.playTrack(track, false, queue) },
                    onToggleLike = viewModel::toggleLike,
                    onOpenArtist = { id, name, provider, pic ->
                        viewModel.closeAlbumDetail()
                        viewModel.openArtistByIdAndName(id, name, provider, pic)
                    }
                )
            }
        }

        // Mini player docked above Artist / Album overlays so user keeps playback control while browsing!
        AnimatedVisibility(
            visible = (state.openedArtist != null || state.openedAlbum != null) && !state.showNowPlaying && !state.showLyrics,
            enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(200)),
            exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(180)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .widthIn(max = 640.dp)
                .padding(bottom = 8.dp)
        ) {
            MiniPlayerBar(
                track = state.currentTrack,
                isPlaying = state.isPlaying,
                isPreparing = state.isPreparingAudio,
                positionMs = state.positionMs,
                durationMs = state.durationMs,
                strings = strings,
                onOpenPlayer = viewModel::openNowPlaying,
                onTogglePlayPause = viewModel::togglePlayPause,
                onNext = viewModel::skipNext,
                onOpenLyrics = { viewModel.openLyrics() }
            )
        }

        // Full-screen Now Playing Overlay
        AnimatedVisibility(
            visible = state.showNowPlaying,
            enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(300)),
            exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(250))
        ) {
            NowPlayingScreen(
                state = state,
                strings = strings,
                onClose = viewModel::closeNowPlaying,
                onTogglePlayPause = viewModel::togglePlayPause,
                onSeekTo = viewModel::seekTo,
                onNext = viewModel::skipNext,
                onPrevious = viewModel::skipPrevious,
                onToggleShuffle = viewModel::toggleShuffle,
                onCycleRepeat = viewModel::cycleRepeatMode,
                onToggleLike = viewModel::toggleLike,
                onOpenLyrics = { viewModel.openLyrics() },
                onOpenArtist = { id, name, provider, pic ->
                    viewModel.closeNowPlaying()
                    viewModel.openArtistByIdAndName(id, name, provider, pic)
                },
                onSelectTrackFromQueue = { viewModel.playTrack(it) },
                onAddTrackToPlaylist = viewModel::addTrackToPlaylist,
                onCreatePlaylistAndNavigate = {
                    viewModel.closeNowPlaying()
                    viewModel.selectTab(BottomTab.LIBRARY)
                }
            )
        }

        // Full-screen Lyrics Overlay
        AnimatedVisibility(
            visible = state.showLyrics,
            enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(280)),
            exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(230))
        ) {
            LyricsScreen(
                state = state,
                strings = strings,
                onClose = viewModel::closeLyrics,
                onSetDisplayMode = viewModel::setLyricsDisplayMode,
                onToggleTranslate = viewModel::toggleTranslateLyrics,
                onSetTargetLanguage = viewModel::setLyricsTargetLanguage,
                onRetryLoadLyrics = viewModel::retryLoadLyrics,
                onSeekTo = viewModel::seekTo,
                onTogglePlayPause = viewModel::togglePlayPause,
                onNext = viewModel::skipNext,
                onPrevious = viewModel::skipPrevious
            )
        }
    }
}
