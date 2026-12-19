package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SoniqStrings
import com.example.model.OnlineAlbum
import com.example.model.Track
import com.example.ui.components.PhotographicBackdrop
import com.example.ui.components.SoniqArtworkImage
import com.example.ui.components.TrackRowItem
import com.example.ui.components.openExternalUrl
import com.example.viewmodel.SoniqUiState

@Composable
fun AlbumDetailScreen(
    state: SoniqUiState,
    album: OnlineAlbum,
    strings: SoniqStrings,
    onClose: () -> Unit,
    onRetry: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onOpenArtist: (String?, String, String, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    val detail = state.albumDetail
    val activeAlbum = detail?.album ?: album
    val tracks = detail?.tracks.orEmpty()
    val primary = MaterialTheme.colorScheme.primary

    Box(modifier = modifier.fillMaxSize()) {
        PhotographicBackdrop(
            backdropStyle = state.preferences.backdropStyle,
            intensity = 0.72f,
            overrideImageUrl = activeAlbum.coverUrl,
            overrideDrawableRes = R.drawable.img_bg_vinyl
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("album_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.close,
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = activeAlbum.sourceProvider.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Cover + Header Info
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SoniqArtworkImage(
                        artworkUrl = activeAlbum.coverUrl,
                        fallbackRes = R.drawable.img_bg_vinyl,
                        contentDescription = activeAlbum.title,
                        modifier = Modifier
                            .size(210.dp)
                            .shadow(18.dp, RoundedCornerShape(24.dp))
                            .clip(RoundedCornerShape(24.dp))
                    )

                    Text(
                        text = activeAlbum.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = activeAlbum.artistName,
                        style = MaterialTheme.typography.titleMedium,
                        color = primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onOpenArtist(
                                    activeAlbum.artistId,
                                    activeAlbum.artistName,
                                    activeAlbum.sourceProvider,
                                    activeAlbum.coverUrl
                                )
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("album_artist_link")
                    )

                    val meta = buildList {
                        activeAlbum.releaseDate?.take(4)?.takeIf { it.isNotBlank() }?.let { add(it) }
                        if (activeAlbum.trackCount > 0) add(strings.tracksCount(activeAlbum.trackCount))
                        detail?.label?.let { add(it) }
                    }.joinToString(" · ")
                    if (meta.isNotEmpty()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val playable = tracks.filter { it.hasPlayableAudio }
                        Button(
                            onClick = {
                                val first = playable.firstOrNull() ?: return@Button
                                onPlayTrack(first, playable)
                            },
                            enabled = playable.isNotEmpty(),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("album_play_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.albumPlayButton)
                        }

                        if (!activeAlbum.externalUrl.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = { openExternalUrl(context, activeAlbum.externalUrl) },
                                shape = RoundedCornerShape(50)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(activeAlbum.sourceProvider)
                            }
                        }
                    }
                }
            }

            if (state.isLoadingAlbumDetail) {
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
                        Text(strings.loadingAlbum, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else if (state.albumDetailError) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = strings.albumLoadError,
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
            } else if (tracks.isNotEmpty()) {
                if (tracks.any { it.isPreviewOnly }) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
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

                item {
                    Text(
                        text = strings.albumTracklistTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                itemsIndexed(tracks, key = { idx, t -> "alb_t_${idx}_${t.id}" }) { index, track ->
                    TrackRowItem(
                        track = track,
                        isCurrent = state.currentTrack.id == track.id,
                        isPlaying = state.isPlaying && state.currentTrack.id == track.id,
                        isLiked = track.id in state.preferences.likedTrackIds,
                        strings = strings,
                        showSourceBadge = true,
                        trackNumber = index + 1,
                        onClick = { onPlayTrack(track, tracks) },
                        onToggleLike = { onToggleLike(track) }
                    )
                }
            }
        }
    }
}
