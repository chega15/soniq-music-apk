package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SoniqStrings
import com.example.model.OnlineAlbum
import com.example.model.OnlineArtist
import com.example.model.Track
import com.example.ui.components.PhotographicBackdrop
import com.example.ui.components.SoniqArtworkImage
import com.example.ui.components.TrackRowItem
import com.example.ui.components.formatFansCount
import com.example.ui.components.openExternalUrl
import com.example.viewmodel.SoniqUiState

@Composable
fun ArtistProfileScreen(
    state: SoniqUiState,
    artist: OnlineArtist,
    strings: SoniqStrings,
    onClose: () -> Unit,
    onRetry: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onOpenAlbum: (OnlineAlbum) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    val detail = state.artistProfileDetail
    val activeArtist = detail?.artist ?: artist
    val primary = MaterialTheme.colorScheme.primary

    Box(modifier = modifier.fillMaxSize()) {
        PhotographicBackdrop(
            backdropStyle = state.preferences.backdropStyle,
            intensity = 0.72f,
            overrideImageUrl = activeArtist.pictureUrl,
            overrideDrawableRes = R.drawable.img_bg_nocturne
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Artist Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                ) {
                    SoniqArtworkImage(
                        artworkUrl = activeArtist.pictureUrl,
                        fallbackRes = R.drawable.img_bg_nocturne,
                        contentDescription = activeArtist.name,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Black.copy(alpha = 0.55f),
                                    0.5f to Color.Black.copy(alpha = 0.35f),
                                    1.0f to MaterialTheme.colorScheme.background
                                )
                            )
                    )

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                            .testTag("artist_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.close,
                            tint = Color.White
                        )
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = primary.copy(alpha = 0.9f)
                        ) {
                            Text(
                                text = "${strings.artistProfileTitle.uppercase()} · ${activeArtist.sourceProvider.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        Text(
                            text = activeArtist.name,
                            style = MaterialTheme.typography.displaySmall,
                            fontSize = 34.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        val metaParts = buildList {
                            if (activeArtist.fansCount > 0L) {
                                add(strings.fansCount(formatFansCount(activeArtist.fansCount)))
                            }
                            if (activeArtist.albumsCount > 0) {
                                add(strings.albumsCount(activeArtist.albumsCount))
                            }
                            activeArtist.genreLabel?.takeIf { it.isNotBlank() }?.let { add(it) }
                        }
                        if (metaParts.isNotEmpty()) {
                            Text(
                                text = metaParts.joinToString(" · "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Action Buttons Row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val playableTop = detail?.topTracks?.filter { it.hasPlayableAudio }.orEmpty()
                    Button(
                        onClick = {
                            val first = playableTop.firstOrNull() ?: return@Button
                            onPlayTrack(first, playableTop)
                        },
                        enabled = playableTop.isNotEmpty(),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("artist_play_top_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.artistPlayTop, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    if (!activeArtist.externalUrl.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = { openExternalUrl(context, activeArtist.externalUrl) },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("artist_external_link_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(activeArtist.sourceProvider)
                        }
                    }
                }
            }

            // Honest preview disclaimer notice
            if (detail != null && detail.topTracks.any { it.isPreviewOnly }) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                    ) {
                        Text(
                            text = strings.searchPreviewNoticeBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // Loading / Error States
            if (state.isLoadingArtistProfile) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(strings.loadingProfile, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else if (state.artistProfileError) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = strings.profileLoadError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(onClick = onRetry, shape = RoundedCornerShape(50)) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.searchRetry)
                        }
                    }
                }
            } else if (detail != null) {
                // Top Songs
                if (detail.topTracks.isNotEmpty()) {
                    item {
                        Text(
                            text = strings.artistTopSongs,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                    items(detail.topTracks, key = { "art_top_${it.id}" }) { track ->
                        TrackRowItem(
                            track = track,
                            isCurrent = state.currentTrack.id == track.id,
                            isPlaying = state.isPlaying && state.currentTrack.id == track.id,
                            isLiked = track.id in state.preferences.likedTrackIds,
                            strings = strings,
                            showSourceBadge = true,
                            onClick = { onPlayTrack(track, detail.topTracks) },
                            onToggleLike = { onToggleLike(track) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                // Discography Albums
                if (detail.albums.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Album,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = strings.artistDiscography,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(detail.albums, key = { "art_alb_${it.id}" }) { album ->
                                Column(
                                    modifier = Modifier
                                        .width(152.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onOpenAlbum(album) }
                                        .testTag("artist_album_${album.id}")
                                ) {
                                    SoniqArtworkImage(
                                        artworkUrl = album.coverUrl,
                                        fallbackRes = R.drawable.img_bg_vinyl,
                                        contentDescription = album.title,
                                        modifier = Modifier
                                            .size(152.dp)
                                            .shadow(8.dp, RoundedCornerShape(16.dp))
                                            .clip(RoundedCornerShape(16.dp))
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = album.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val year = album.releaseDate?.take(4) ?: ""
                                    Text(
                                        text = listOf(year, album.sourceProvider).filter { it.isNotBlank() }.joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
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
