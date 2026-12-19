package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SoniqStrings
import com.example.model.MusicGenre
import com.example.model.OnlineAlbum
import com.example.model.OnlineArtist
import com.example.model.SearchSuggestion
import com.example.model.SearchTabFilter
import com.example.model.SuggestionType
import com.example.model.Track
import com.example.ui.components.SoniqArtworkImage
import com.example.ui.components.TrackRowItem
import com.example.ui.components.formatFansCount
import com.example.viewmodel.SoniqUiState

@Composable
fun SearchScreen(
    state: SoniqUiState,
    strings: SoniqStrings,
    bottomPadding: PaddingValues,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: (String?) -> Unit,
    onDismissSuggestions: () -> Unit,
    onSelectSearchTab: (SearchTabFilter) -> Unit,
    onSelectGenre: (MusicGenre) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onOpenArtist: (OnlineArtist) -> Unit,
    onOpenAlbum: (OnlineAlbum) -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val primary = MaterialTheme.colorScheme.primary

    val genreCards = listOf(
        MusicGenre.ELECTRONIC to R.drawable.img_bg_nocturne,
        MusicGenre.AMBIENT to R.drawable.img_bg_aurora,
        MusicGenre.LOFI to R.drawable.img_bg_vinyl,
        MusicGenre.ACOUSTIC to R.drawable.img_bg_sunset
    )

    val trendingSuggestions = listOf(
        "Enrique Iglesias",
        "Shakira",
        "Coldplay",
        "Bad Bunny",
        "Daft Punk",
        "Adele"
    )

    val showRemoteResults = state.searchQuery.isNotBlank() && state.searchGenre == MusicGenre.ALL
    val hasAnyRemoteData = state.remoteArtists.isNotEmpty() ||
        state.remoteSongs.isNotEmpty() ||
        state.remoteAlbums.isNotEmpty()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = 16.dp,
            bottom = bottomPadding.calculateBottomPadding() + 28.dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = strings.navSearch,
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Global Search Bar
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_input"),
                    placeholder = {
                        Text(
                            text = strings.searchPlaceholder,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    },
                    leadingIcon = {
                        if (state.isSearching) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = primary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = primary
                            )
                        }
                    },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty() || state.searchGenre != MusicGenre.ALL) {
                            IconButton(
                                onClick = {
                                    onQueryChange("")
                                    onSelectGenre(MusicGenre.ALL)
                                },
                                modifier = Modifier.testTag("search_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = strings.searchClear
                                )
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            keyboard?.hide()
                            onSubmitSearch(null)
                        }
                    ),
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.74f),
                        focusedBorderColor = primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    )
                )

                Text(
                    text = strings.searchHintGlobal,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }

        // Live Autocomplete Suggestions Card while typing
        item {
            AnimatedVisibility(visible = state.showSuggestions && state.searchSuggestions.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                    tonalElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.searchSuggestionsLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = primary
                            )
                            Text(
                                text = strings.close,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onDismissSuggestions() }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                        state.searchSuggestions.forEachIndexed { idx, suggestion ->
                            if (idx > 0) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                )
                            }
                            SuggestionRow(
                                suggestion = suggestion,
                                strings = strings,
                                onClick = {
                                    keyboard?.hide()
                                    onDismissSuggestions()
                                    when (suggestion.type) {
                                        SuggestionType.ARTIST -> suggestion.artistRef?.let { onOpenArtist(it) }
                                        SuggestionType.ALBUM -> suggestion.albumRef?.let { onOpenAlbum(it) }
                                        SuggestionType.SONG -> suggestion.trackRef?.let { track ->
                                            onPlayTrack(track, state.remoteSongs.ifEmpty { listOf(track) })
                                        }
                                        SuggestionType.QUERY -> onSubmitSearch(suggestion.text)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // Empty query state: Quick trending global artists + Photographic local style cards
        if (!showRemoteResults && state.searchGenre == MusicGenre.ALL) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.searchTrendingLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(trendingSuggestions) { suggestion ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    keyboard?.hide()
                                    onSubmitSearch(suggestion)
                                },
                                label = { Text(suggestion) },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.testTag("trending_${suggestion.lowercase().replace(" ", "_")}")
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.searchExploreGenres,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    genreCards.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { (genre, drawableRes) ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(86.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { onSelectGenre(genre) }
                                        .testTag("search_genre_card_${genre.name.lowercase()}")
                                ) {
                                    Image(
                                        painter = painterResource(id = drawableRes),
                                        contentDescription = strings.genreName(genre),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(
                                                        Color.Black.copy(alpha = 0.72f),
                                                        Color.Black.copy(alpha = 0.35f)
                                                    )
                                                )
                                            )
                                    )
                                    Text(
                                        text = strings.genreName(genre),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = strings.searchLocalDemoSection,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            items(state.catalog, key = { "search_demo_${it.id}" }) { track ->
                TrackRowItem(
                    track = track,
                    isCurrent = state.currentTrack.id == track.id,
                    isPlaying = state.isPlaying && state.currentTrack.id == track.id,
                    isLiked = track.id in state.preferences.likedTrackIds,
                    strings = strings,
                    onClick = { onPlayTrack(track, state.catalog) },
                    onToggleLike = { onToggleLike(track) }
                )
            }
        } else if (state.searchGenre != MusicGenre.ALL) {
            // Genre Browse mode for SONIQ Original tracks
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.genreName(state.searchGenre),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    OutlinedButton(
                        onClick = { onSelectGenre(MusicGenre.ALL) },
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(strings.searchClear)
                    }
                }
            }

            items(state.localSearchMatches, key = { "genre_match_${it.id}" }) { track ->
                TrackRowItem(
                    track = track,
                    isCurrent = state.currentTrack.id == track.id,
                    isPlaying = state.isPlaying && state.currentTrack.id == track.id,
                    isLiked = track.id in state.preferences.likedTrackIds,
                    strings = strings,
                    onClick = { onPlayTrack(track, state.localSearchMatches) },
                    onToggleLike = { onToggleLike(track) }
                )
            }
        } else {
            // Live Global Search Results Mode!
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SearchTabFilter.entries) { tab ->
                        val selected = state.searchTabFilter == tab
                        val count = when (tab) {
                            SearchTabFilter.ALL -> null
                            SearchTabFilter.ARTISTS -> state.remoteArtists.size
                            SearchTabFilter.SONGS -> state.remoteSongs.size + state.localSearchMatches.size
                            SearchTabFilter.ALBUMS -> state.remoteAlbums.size
                        }
                        val label = if (count != null && state.hasPerformedRemoteSearch) {
                            "${strings.searchTabName(tab)} ($count)"
                        } else {
                            strings.searchTabName(tab)
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectSearchTab(tab) },
                            label = { Text(label) },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("search_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            if (state.isSearching && !hasAnyRemoteData) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(strings.searchLoadingLabel, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else if (state.searchError) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.80f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = strings.searchNetworkError,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = { onSubmitSearch(null) },
                                shape = RoundedCornerShape(50)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.searchRetry)
                            }
                        }
                    }
                }
            } else if (state.hasPerformedRemoteSearch && !hasAnyRemoteData && state.localSearchMatches.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SearchOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = strings.searchNoResultsTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = strings.searchNoResultsBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = { onQueryChange("") },
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(strings.searchClear)
                        }
                    }
                }
            } else {
                // Honest legal licensing & preview disclaimer when commercial 30s previews appear
                if (state.remoteSongs.any { it.isPreviewOnly }) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = strings.searchPreviewNoticeTitle,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = strings.searchPreviewNoticeBody,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // ARTISTS section
                if ((state.searchTabFilter == SearchTabFilter.ALL || state.searchTabFilter == SearchTabFilter.ARTISTS) &&
                    state.remoteArtists.isNotEmpty()
                ) {
                    item {
                        Text(
                            text = strings.searchArtistsSection,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    if (state.searchTabFilter == SearchTabFilter.ALL) {
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(state.remoteArtists.take(10), key = { "art_row_${it.id}" }) { artist ->
                                    ArtistCircleCard(
                                        artist = artist,
                                        strings = strings,
                                        onClick = { onOpenArtist(artist) }
                                    )
                                }
                            }
                        }
                    } else {
                        items(state.remoteArtists, key = { "art_list_${it.id}" }) { artist ->
                            ArtistListRow(
                                artist = artist,
                                strings = strings,
                                onClick = { onOpenArtist(artist) }
                            )
                        }
                    }
                }

                // SONGS section
                if ((state.searchTabFilter == SearchTabFilter.ALL || state.searchTabFilter == SearchTabFilter.SONGS) &&
                    (state.remoteSongs.isNotEmpty() || state.localSearchMatches.isNotEmpty())
                ) {
                    item {
                        Text(
                            text = strings.searchSongsSection,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    val songQueue = state.remoteSongs + state.localSearchMatches
                    val displayedSongs = if (state.searchTabFilter == SearchTabFilter.ALL) {
                        state.remoteSongs.take(10)
                    } else {
                        state.remoteSongs
                    }
                    items(displayedSongs, key = { "rem_s_${it.id}" }) { track ->
                        TrackRowItem(
                            track = track,
                            isCurrent = state.currentTrack.id == track.id,
                            isPlaying = state.isPlaying && state.currentTrack.id == track.id,
                            isLiked = track.id in state.preferences.likedTrackIds,
                            strings = strings,
                            showSourceBadge = true,
                            onClick = { onPlayTrack(track, songQueue) },
                            onToggleLike = { onToggleLike(track) }
                        )
                    }

                    if (state.localSearchMatches.isNotEmpty()) {
                        items(state.localSearchMatches, key = { "loc_s_${it.id}" }) { track ->
                            TrackRowItem(
                                track = track,
                                isCurrent = state.currentTrack.id == track.id,
                                isPlaying = state.isPlaying && state.currentTrack.id == track.id,
                                isLiked = track.id in state.preferences.likedTrackIds,
                                strings = strings,
                                showSourceBadge = true,
                                onClick = { onPlayTrack(track, songQueue) },
                                onToggleLike = { onToggleLike(track) }
                            )
                        }
                    }
                }

                // ALBUMS section
                if ((state.searchTabFilter == SearchTabFilter.ALL || state.searchTabFilter == SearchTabFilter.ALBUMS) &&
                    state.remoteAlbums.isNotEmpty()
                ) {
                    item {
                        Text(
                            text = strings.searchAlbumsSection,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    if (state.searchTabFilter == SearchTabFilter.ALL) {
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(state.remoteAlbums.take(10), key = { "alb_row_${it.id}" }) { album ->
                                    AlbumGridCard(
                                        album = album,
                                        onClick = { onOpenAlbum(album) }
                                    )
                                }
                            }
                        }
                    } else {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                state.remoteAlbums.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        pair.forEach { album ->
                                            AlbumGridCard(
                                                album = album,
                                                onClick = { onOpenAlbum(album) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (pair.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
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
}

@Composable
private fun SuggestionRow(
    suggestion: SearchSuggestion,
    strings: SoniqStrings,
    onClick: () -> Unit
) {
    val typeLabel = when (suggestion.type) {
        SuggestionType.ARTIST -> strings.suggestionArtist
        SuggestionType.SONG -> strings.suggestionSong
        SuggestionType.ALBUM -> strings.suggestionAlbum
        SuggestionType.QUERY -> ""
    }
    val fallbackIcon = when (suggestion.type) {
        SuggestionType.ARTIST -> Icons.Rounded.Person
        SuggestionType.ALBUM -> Icons.Rounded.Album
        else -> Icons.Rounded.MusicNote
    }
    val shape = if (suggestion.type == SuggestionType.ARTIST) CircleShape else RoundedCornerShape(8.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!suggestion.imageUrl.isNullOrBlank()) {
            SoniqArtworkImage(
                artworkUrl = suggestion.imageUrl,
                fallbackRes = R.drawable.img_bg_nocturne,
                contentDescription = suggestion.text,
                modifier = Modifier
                    .size(40.dp)
                    .clip(shape)
            )
        } else {
            Surface(
                shape = shape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = fallbackIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = suggestion.text,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = listOf(typeLabel, suggestion.subtitle).filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ArtistCircleCard(
    artist: OnlineArtist,
    strings: SoniqStrings,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(106.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
            .testTag("artist_card_${artist.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        SoniqArtworkImage(
            artworkUrl = artist.pictureUrl,
            fallbackRes = R.drawable.img_bg_nocturne,
            contentDescription = artist.name,
            modifier = Modifier
                .size(92.dp)
                .clip(CircleShape)
        )
        Text(
            text = artist.name,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (artist.fansCount > 0L) {
            Text(
                text = strings.fansCount(formatFansCount(artist.fansCount)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ArtistListRow(
    artist: OnlineArtist,
    strings: SoniqStrings,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("artist_list_${artist.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.74f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SoniqArtworkImage(
                artworkUrl = artist.pictureUrl,
                fallbackRes = R.drawable.img_bg_nocturne,
                contentDescription = artist.name,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = artist.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = buildList {
                    add(artist.sourceProvider)
                    if (artist.fansCount > 0L) add(strings.fansCount(formatFansCount(artist.fansCount)))
                    if (artist.albumsCount > 0) add(strings.albumsCount(artist.albumsCount))
                }.joinToString(" · ")
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Text(
                text = strings.suggestionArtist.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun AlbumGridCard(
    album: OnlineAlbum,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(148.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("album_card_${album.id}")
    ) {
        SoniqArtworkImage(
            artworkUrl = album.coverUrl,
            fallbackRes = R.drawable.img_bg_vinyl,
            contentDescription = album.title,
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(16.dp))
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = album.title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        val year = album.releaseDate?.take(4)
        Text(
            text = listOfNotNull(album.artistName, year).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
