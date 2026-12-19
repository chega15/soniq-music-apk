package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SoniqStrings
import com.example.model.Track
import com.example.ui.components.TrackRowItem
import com.example.viewmodel.SoniqUiState

private enum class LibraryFilter {
    FAVORITES,
    ALL,
    PLAYLISTS
}

@Composable
fun LibraryScreen(
    state: SoniqUiState,
    strings: SoniqStrings,
    bottomPadding: PaddingValues,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onExploreHome: () -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onAddTrackToPlaylist: (String, Track, String) -> Unit,
    onRemoveTrackFromPlaylist: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeFilter by remember { mutableStateOf(LibraryFilter.FAVORITES) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var openedPlaylistId by remember { mutableStateOf<String?>(null) }

    val openedPlaylist = state.preferences.playlists.firstOrNull { it.id == openedPlaylistId }
    val knownMap = state.knownTracksById

    BackHandler(enabled = openedPlaylist != null) {
        openedPlaylistId = null
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = {
                showCreateDialog = false
                newPlaylistName = ""
            },
            title = { Text(strings.libraryNewPlaylist) },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    placeholder = { Text(strings.libraryPlaylistNameHint) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playlist_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreatePlaylist(newPlaylistName)
                        newPlaylistName = ""
                        showCreateDialog = false
                    },
                    enabled = newPlaylistName.isNotBlank(),
                    modifier = Modifier.testTag("playlist_create_confirm")
                ) {
                    Text(strings.libraryCreate)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showCreateDialog = false
                    newPlaylistName = ""
                }) {
                    Text(strings.libraryCancel)
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = 16.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (openedPlaylist != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = { openedPlaylistId = null },
                            modifier = Modifier.testTag("playlist_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.close
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text(
                                text = openedPlaylist.name,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = strings.tracksCount(openedPlaylist.trackIds.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            onDeletePlaylist(openedPlaylist.id)
                            openedPlaylistId = null
                        },
                        modifier = Modifier.testTag("playlist_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = strings.libraryDelete,
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            val playlistTracks = openedPlaylist.trackIds.mapNotNull { knownMap[it] }
            if (playlistTracks.isEmpty()) {
                item {
                    Text(
                        text = strings.libraryEmptyPlaylistDetail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                    )
                }
            } else {
                items(playlistTracks, key = { "pl_track_${it.id}" }) { track ->
                    TrackRowItem(
                        track = track,
                        isCurrent = state.currentTrack.id == track.id,
                        isPlaying = state.isPlaying && state.currentTrack.id == track.id,
                        isLiked = track.id in state.preferences.likedTrackIds,
                        strings = strings,
                        showSourceBadge = track.isRemote,
                        onClick = { onPlayTrack(track, playlistTracks) },
                        onToggleLike = { onToggleLike(track) },
                        trailingSlot = {
                            IconButton(
                                onClick = { onRemoveTrackFromPlaylist(openedPlaylist.id, track.id) }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RemoveCircleOutline,
                                    contentDescription = strings.libraryRemoveFromPlaylist,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    )
                }
            }

            val availableToAdd = state.allLibraryTracks.filter { it.id !in openedPlaylist.trackIds }
            if (availableToAdd.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.libraryAddTracks,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                items(availableToAdd, key = { "pl_add_${it.id}" }) { track ->
                    TrackRowItem(
                        track = track,
                        isCurrent = state.currentTrack.id == track.id,
                        isPlaying = state.isPlaying && state.currentTrack.id == track.id,
                        isLiked = track.id in state.preferences.likedTrackIds,
                        strings = strings,
                        showSourceBadge = track.isRemote,
                        onClick = {
                            onAddTrackToPlaylist(
                                openedPlaylist.id,
                                track,
                                strings.addedToPlaylist(openedPlaylist.name)
                            )
                        },
                        onToggleLike = { onToggleLike(track) },
                        trailingSlot = {
                            IconButton(
                                onClick = {
                                    onAddTrackToPlaylist(
                                        openedPlaylist.id,
                                        track,
                                        strings.addedToPlaylist(openedPlaylist.name)
                                    )
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = strings.libraryAddTracks,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    )
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.libraryTitle,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    OutlinedButton(
                        onClick = { showCreateDialog = true },
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("new_playlist_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = strings.libraryNewPlaylist,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        LibraryFilter.FAVORITES to strings.libraryFavorites,
                        LibraryFilter.ALL to strings.libraryAllTracks,
                        LibraryFilter.PLAYLISTS to strings.libraryPlaylists
                    ).forEach { (filter, label) ->
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { activeFilter = filter },
                            label = { Text(label, style = MaterialTheme.typography.labelLarge) },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                            ),
                            modifier = Modifier.testTag("library_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            when (activeFilter) {
                LibraryFilter.FAVORITES -> {
                    val favorites = state.favoriteTracks
                    if (favorites.isEmpty()) {
                        item {
                            EmptyLibraryCard(
                                icon = {
                                    Icon(
                                        imageVector = Icons.Rounded.FavoriteBorder,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(44.dp)
                                    )
                                },
                                title = strings.libraryEmptyFavoritesTitle,
                                body = strings.libraryEmptyFavoritesBody,
                                actionLabel = strings.libraryExploreButton,
                                onAction = onExploreHome
                            )
                        }
                    } else {
                        items(favorites, key = { "fav_${it.id}" }) { track ->
                            TrackRowItem(
                                track = track,
                                isCurrent = state.currentTrack.id == track.id,
                                isPlaying = state.isPlaying && state.currentTrack.id == track.id,
                                isLiked = true,
                                strings = strings,
                                showSourceBadge = track.isRemote,
                                onClick = { onPlayTrack(track, favorites) },
                                onToggleLike = { onToggleLike(track) }
                            )
                        }
                    }
                }

                LibraryFilter.ALL -> {
                    val all = state.allLibraryTracks
                    items(all, key = { "lib_all_${it.id}" }) { track ->
                        TrackRowItem(
                            track = track,
                            isCurrent = state.currentTrack.id == track.id,
                            isPlaying = state.isPlaying && state.currentTrack.id == track.id,
                            isLiked = track.id in state.preferences.likedTrackIds,
                            strings = strings,
                            showSourceBadge = track.isRemote,
                            onClick = { onPlayTrack(track, all) },
                            onToggleLike = { onToggleLike(track) }
                        )
                    }
                }

                LibraryFilter.PLAYLISTS -> {
                    val playlists = state.preferences.playlists
                    if (playlists.isEmpty()) {
                        item {
                            EmptyLibraryCard(
                                icon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(44.dp)
                                    )
                                },
                                title = strings.libraryEmptyPlaylistsTitle,
                                body = strings.libraryEmptyPlaylistsBody,
                                actionLabel = strings.libraryNewPlaylist,
                                onAction = { showCreateDialog = true }
                            )
                        }
                    } else {
                        items(playlists, key = { "pl_${it.id}" }) { playlist ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { openedPlaylistId = playlist.id }
                                    .testTag("playlist_card_${playlist.id}"),
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                                tonalElevation = 2.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LibraryMusic,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = playlist.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = strings.tracksCount(playlist.trackIds.size),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeletePlaylist(playlist.id) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = strings.libraryDelete,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyLibraryCard(
    icon: @Composable () -> Unit,
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            icon()
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(50)
            ) {
                Text(actionLabel)
            }
        }
    }
}
