package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SoniqStrings
import com.example.model.AudioSourceType
import com.example.model.RepeatMode
import com.example.model.Track
import com.example.ui.components.AudioSourceBadge
import com.example.ui.components.PhotographicBackdrop
import com.example.ui.components.SoniqArtworkImage
import com.example.ui.components.TrackRowItem
import com.example.ui.components.formatDuration
import com.example.ui.components.openExternalUrl
import com.example.viewmodel.SoniqUiState

@Composable
fun NowPlayingScreen(
    state: SoniqUiState,
    strings: SoniqStrings,
    onClose: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: (Track) -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenArtist: (String?, String, String, String?) -> Unit,
    onSelectTrackFromQueue: (Track) -> Unit,
    onAddTrackToPlaylist: (String, Track, String) -> Unit,
    onCreatePlaylistAndNavigate: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    val track = state.currentTrack
    val isLiked = track.id in state.preferences.likedTrackIds
    val primary = MaterialTheme.colorScheme.primary
    val artScale by animateFloatAsState(
        targetValue = if (state.isPlaying) 1.0f else 0.92f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
        label = "art_scale"
    )

    var showQueueSheet by remember { mutableStateOf(false) }
    var showPlaylistMenu by remember { mutableStateOf(false) }
    var isDraggingSlider by remember { mutableStateOf(false) }
    var sliderDragFraction by remember { mutableFloatStateOf(0f) }

    val duration = state.durationMs.coerceAtLeast(1L)
    val currentFraction = if (isDraggingSlider) {
        sliderDragFraction
    } else {
        (state.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    }

    if (showQueueSheet) {
        AlertDialog(
            onDismissRequest = { showQueueSheet = false },
            title = { Text(strings.queueTitle) },
            text = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(300.dp)
                ) {
                    val queue = state.activeQueue.ifEmpty { state.catalog }
                    items(queue, key = { "q_${it.id}" }) { item ->
                        TrackRowItem(
                            track = item,
                            isCurrent = item.id == track.id,
                            isPlaying = state.isPlaying && item.id == track.id,
                            isLiked = item.id in state.preferences.likedTrackIds,
                            strings = strings,
                            showSourceBadge = item.isRemote,
                            onClick = {
                                onSelectTrackFromQueue(item)
                                showQueueSheet = false
                            },
                            onToggleLike = { onToggleLike(item) }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQueueSheet = false }) {
                    Text(strings.close)
                }
            }
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        PhotographicBackdrop(
            backdropStyle = state.preferences.backdropStyle,
            intensity = 0.75f,
            overrideDrawableRes = track.coverRes,
            overrideImageUrl = track.artworkUrl
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            val isWide = maxWidth >= 600.dp

            Column(modifier = Modifier.fillMaxSize()) {
                // Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("player_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = strings.close,
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = strings.nowPlaying,
                                style = MaterialTheme.typography.labelSmall,
                                color = primary
                            )
                            if (track.isRemote) {
                                AudioSourceBadge(sourceType = track.sourceType, strings = strings)
                            }
                        }
                        Text(
                            text = track.album.ifBlank { track.sourceProvider },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box {
                        IconButton(
                            onClick = {
                                if (state.preferences.playlists.isEmpty()) {
                                    onCreatePlaylistAndNavigate()
                                } else {
                                    showPlaylistMenu = true
                                }
                            },
                            modifier = Modifier.testTag("player_add_playlist_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                contentDescription = strings.addToPlaylist,
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        DropdownMenu(
                            expanded = showPlaylistMenu,
                            onDismissRequest = { showPlaylistMenu = false }
                        ) {
                            state.preferences.playlists.forEach { playlist ->
                                DropdownMenuItem(
                                    text = { Text(playlist.name) },
                                    onClick = {
                                        onAddTrackToPlaylist(
                                            playlist.id,
                                            track,
                                            strings.addedToPlaylist(playlist.name)
                                        )
                                        showPlaylistMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (isWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtworkPane(
                            track = track,
                            scale = artScale,
                            strings = strings,
                            modifier = Modifier.weight(0.46f)
                        )
                        ControlsPane(
                            state = state,
                            track = track,
                            isLiked = isLiked,
                            currentFraction = currentFraction,
                            duration = duration,
                            strings = strings,
                            onSliderChange = {
                                isDraggingSlider = true
                                sliderDragFraction = it
                            },
                            onSliderFinish = {
                                isDraggingSlider = false
                                onSeekTo((sliderDragFraction * duration).toLong())
                            },
                            onToggleLike = { onToggleLike(track) },
                            onToggleShuffle = onToggleShuffle,
                            onPrevious = onPrevious,
                            onTogglePlayPause = onTogglePlayPause,
                            onNext = onNext,
                            onCycleRepeat = onCycleRepeat,
                            onOpenLyrics = onOpenLyrics,
                            onOpenArtist = {
                                if (track.isRemote) {
                                    onOpenArtist(track.artistId, track.artist, track.sourceProvider, track.artworkUrl)
                                }
                            },
                            onOpenExternal = { openExternalUrl(context, track.externalUrl) },
                            onOpenQueue = { showQueueSheet = true },
                            modifier = Modifier.weight(0.54f)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ArtworkPane(
                            track = track,
                            scale = artScale,
                            strings = strings,
                            modifier = Modifier
                                .fillMaxWidth(0.88f)
                                .aspectRatio(1f)
                        )

                        ControlsPane(
                            state = state,
                            track = track,
                            isLiked = isLiked,
                            currentFraction = currentFraction,
                            duration = duration,
                            strings = strings,
                            onSliderChange = {
                                isDraggingSlider = true
                                sliderDragFraction = it
                            },
                            onSliderFinish = {
                                isDraggingSlider = false
                                onSeekTo((sliderDragFraction * duration).toLong())
                            },
                            onToggleLike = { onToggleLike(track) },
                            onToggleShuffle = onToggleShuffle,
                            onPrevious = onPrevious,
                            onTogglePlayPause = onTogglePlayPause,
                            onNext = onNext,
                            onCycleRepeat = onCycleRepeat,
                            onOpenLyrics = onOpenLyrics,
                            onOpenArtist = {
                                if (track.isRemote) {
                                    onOpenArtist(track.artistId, track.artist, track.sourceProvider, track.artworkUrl)
                                }
                            },
                            onOpenExternal = { openExternalUrl(context, track.externalUrl) },
                            onOpenQueue = { showQueueSheet = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtworkPane(
    track: Track,
    scale: Float,
    strings: SoniqStrings,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .scale(scale)
            .shadow(22.dp, RoundedCornerShape(30.dp), ambientColor = Color.Black.copy(alpha = 0.6f))
            .clip(RoundedCornerShape(30.dp))
    ) {
        SoniqArtworkImage(
            artworkUrl = track.artworkUrl,
            fallbackRes = track.coverRes,
            contentDescription = strings.albumArtDesc(track.title),
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun ControlsPane(
    state: SoniqUiState,
    track: Track,
    isLiked: Boolean,
    currentFraction: Float,
    duration: Long,
    strings: SoniqStrings,
    onSliderChange: (Float) -> Unit,
    onSliderFinish: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenArtist: () -> Unit,
    onOpenExternal: () -> Unit,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (track.isRemote) {
                        "${track.artist} · ${track.sourceProvider}"
                    } else {
                        "${track.artist} · ${strings.genreName(track.genre)} · ${track.keyLabel}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (track.isRemote) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (track.isRemote) {
                        Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onOpenArtist)
                    } else Modifier
                )
            }
            IconButton(
                onClick = onToggleLike,
                modifier = Modifier.testTag("player_like_button")
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isLiked) strings.unlikeAction else strings.likeAction,
                    tint = if (isLiked) primary else MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        // Live lyric preview snippet from currently loaded lyrics + honest 30s preview notice
        val loadedLines = state.lyricsData?.lines ?: track.lyrics
        val currentLyric = if (state.activeLyricIndex in loadedLines.indices) loadedLines[state.activeLyricIndex] else null
        if (track.isPreviewOnly) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = strings.previewBannerPlayer(track.sourceProvider),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        } else if (track.sourceType == AudioSourceType.METADATA_ONLY) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = strings.noAudioAvailable,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
        if (currentLyric != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenLyrics)
                    .testTag("player_lyric_preview"),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lyrics,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = currentLyric.original,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (state.playbackErrorTrackId == track.id && track.sourceType != AudioSourceType.METADATA_ONLY) {
            Text(
                text = strings.playbackError,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        // Seek Bar & Tabular Timestamps
        Column {
            Slider(
                value = currentFraction,
                onValueChange = onSliderChange,
                onValueChangeFinished = onSliderFinish,
                enabled = track.hasPlayableAudio,
                colors = SliderDefaults.colors(
                    thumbColor = primary,
                    activeTrackColor = primary,
                    inactiveTrackColor = primary.copy(alpha = 0.24f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("player_seek_slider")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatDuration((currentFraction * duration).toLong()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatDuration(duration),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Primary Transport Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggleShuffle,
                modifier = Modifier.testTag("player_shuffle_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = strings.shuffleAction,
                    tint = if (state.shuffleEnabled) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
            }

            IconButton(
                onClick = onPrevious,
                modifier = Modifier.testTag("player_previous_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = strings.previousAction,
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(36.dp)
                )
            }

            Surface(
                shape = CircleShape,
                color = if (track.hasPlayableAudio) primary else MaterialTheme.colorScheme.surfaceVariant,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .clickable(enabled = track.hasPlayableAudio, onClick = onTogglePlayPause)
                    .testTag("player_play_pause_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (state.isPreparingAudio) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 3.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (state.isPlaying) strings.pauseNow else strings.playNow,
                            tint = if (track.hasPlayableAudio) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = onNext,
                modifier = Modifier.testTag("player_next_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = strings.nextAction,
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(36.dp)
                )
            }

            IconButton(
                onClick = onCycleRepeat,
                modifier = Modifier.testTag("player_repeat_button")
            ) {
                val repeatIcon = if (state.repeatMode == RepeatMode.ONE) {
                    Icons.Rounded.RepeatOne
                } else {
                    Icons.Rounded.Repeat
                }
                Icon(
                    imageVector = repeatIcon,
                    contentDescription = strings.repeatAction,
                    tint = if (state.repeatMode == RepeatMode.OFF) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        primary
                    },
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // Bottom Action Pills: LETRAS button is ALWAYS visible + Queue + optional provider link
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onOpenLyrics,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .weight(1f)
                    .testTag("player_open_lyrics_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lyrics,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.lyrics.uppercase(), maxLines = 1)
            }

            OutlinedButton(
                onClick = onOpenQueue,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .weight(1f)
                    .testTag("player_open_queue_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.queueTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        if (track.isRemote && !track.externalUrl.isNullOrBlank()) {
            TextButton(
                onClick = onOpenExternal,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .testTag("player_open_external_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (track.isPreviewOnly) {
                        strings.openFullOnProvider(track.sourceProvider)
                    } else {
                        strings.openOnProvider(track.sourceProvider)
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
