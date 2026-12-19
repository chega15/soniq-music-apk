package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SoniqStrings
import com.example.model.AppLanguage
import com.example.model.LyricLine
import com.example.model.LyricsDisplayMode
import com.example.model.TrackLyricsData
import com.example.ui.components.PhotographicBackdrop
import com.example.ui.components.SoniqArtworkImage
import com.example.ui.components.formatDuration
import com.example.viewmodel.SoniqUiState

@Composable
fun LyricsScreen(
    state: SoniqUiState,
    strings: SoniqStrings,
    onClose: () -> Unit,
    onSetDisplayMode: (LyricsDisplayMode) -> Unit,
    onToggleTranslate: () -> Unit,
    onSetTargetLanguage: (AppLanguage) -> Unit,
    onRetryLoadLyrics: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }

    val track = state.currentTrack
    val lyricsData = state.lyricsData?.takeIf { it.trackId == track.id }
    val primary = MaterialTheme.colorScheme.primary
    val activeIdx = if (lyricsData != null && lyricsData.isSynced) state.activeLyricIndex else -1
    val listState = rememberLazyListState()

    LaunchedEffect(activeIdx, track.id, lyricsData?.isSynced) {
        if (lyricsData != null && lyricsData.isSynced && activeIdx in lyricsData.lines.indices) {
            listState.animateScrollToItem(index = (activeIdx - 1).coerceAtLeast(0))
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        PhotographicBackdrop(
            backdropStyle = state.preferences.backdropStyle,
            intensity = 0.72f,
            overrideDrawableRes = track.coverRes,
            overrideImageUrl = track.artworkUrl
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            LyricsHeader(
                title = track.title,
                artist = track.artist,
                artworkUrl = track.artworkUrl,
                coverRes = track.coverRes,
                lyricsData = lyricsData,
                strings = strings,
                onClose = onClose
            )

            if (lyricsData != null && lyricsData.lines.isNotEmpty() && !lyricsData.isInstrumental) {
                LyricsControlsBar(
                    displayMode = state.lyricsDisplayMode,
                    targetLanguage = state.lyricsTargetLanguage,
                    detectedLanguage = lyricsData.detectedLanguage,
                    isTranslating = state.isTranslatingLyrics,
                    translationError = state.lyricsTranslationError,
                    strings = strings,
                    onSetDisplayMode = onSetDisplayMode,
                    onToggleTranslate = onToggleTranslate,
                    onSetTargetLanguage = onSetTargetLanguage
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when {
                    state.isLoadingLyrics && lyricsData == null -> {
                        LyricsLoadingState(message = strings.lyricsLoading)
                    }

                    state.lyricsError -> {
                        LyricsStatusState(
                            icon = Icons.Rounded.CloudOff,
                            title = strings.lyricsErrorTitle,
                            body = strings.searchNetworkError,
                            actionLabel = strings.lyricsRetry,
                            onAction = onRetryLoadLyrics,
                            tag = "lyrics_retry_button"
                        )
                    }

                    lyricsData == null -> {
                        LyricsStatusState(
                            icon = Icons.Rounded.Lyrics,
                            title = strings.lyricsNotFoundTitle,
                            body = strings.lyricsNotFoundBody,
                            actionLabel = strings.lyricsRetry,
                            onAction = onRetryLoadLyrics,
                            tag = "lyrics_retry_empty_button"
                        )
                    }

                    lyricsData.isInstrumental -> {
                        LyricsStatusState(
                            icon = Icons.Rounded.MusicNote,
                            title = strings.lyricsInstrumentalTitle,
                            body = strings.lyricsInstrumentalBody
                        )
                    }

                    else -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 22.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (lyricsData.isSynced) strings.lyricsTapHint else strings.lyricsPlainHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.lyricsSourceLabel(lyricsData.sourceName),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = primary.copy(alpha = 0.85f),
                                    maxLines = 1
                                )
                            }

                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(if (lyricsData.isSynced) 16.dp else 12.dp)
                            ) {
                                itemsIndexed(lyricsData.lines) { index, line ->
                                    val translatedText = state.translatedLines
                                        .getOrNull(index)
                                        ?.takeIf { it.isNotBlank() }
                                        ?: line.translation.ifBlank { line.original }

                                    LyricLineRow(
                                        index = index,
                                        line = line,
                                        translatedText = translatedText,
                                        isSynced = lyricsData.isSynced,
                                        isActive = lyricsData.isSynced && index == activeIdx,
                                        isPast = lyricsData.isSynced && activeIdx >= 0 && index < activeIdx,
                                        displayMode = state.lyricsDisplayMode,
                                        onSeekTo = onSeekTo
                                    )
                                }
                            }
                        }
                    }
                }
            }

            LyricsTransportBar(
                positionMs = state.positionMs,
                durationMs = state.durationMs,
                isPlaying = state.isPlaying,
                strings = strings,
                onSeekTo = onSeekTo,
                onTogglePlayPause = onTogglePlayPause,
                onNext = onNext,
                onPrevious = onPrevious
            )
        }
    }
}

@Composable
private fun LyricsHeader(
    title: String,
    artist: String,
    artworkUrl: String?,
    coverRes: Int,
    lyricsData: TrackLyricsData?,
    strings: SoniqStrings,
    onClose: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onClose,
            modifier = Modifier.testTag("lyrics_close_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = strings.close,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(30.dp)
            )
        }

        Spacer(modifier = Modifier.width(4.dp))

        SoniqArtworkImage(
            artworkUrl = artworkUrl,
            fallbackRes = coverRes,
            contentDescription = strings.albumArtDesc(title),
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(10.dp))
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = artist,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (lyricsData != null && lyricsData.lines.isNotEmpty() && !lyricsData.isInstrumental) {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (lyricsData.isSynced) {
                    primary.copy(alpha = 0.20f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                },
                modifier = Modifier.padding(end = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (lyricsData.isSynced) {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = if (lyricsData.isSynced) strings.lyricsSyncedBadge else strings.lyricsPlainBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (lyricsData.isSynced) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun LyricsControlsBar(
    displayMode: LyricsDisplayMode,
    targetLanguage: AppLanguage,
    detectedLanguage: AppLanguage,
    isTranslating: Boolean,
    translationError: Boolean,
    strings: SoniqStrings,
    onSetDisplayMode: (LyricsDisplayMode) -> Unit,
    onToggleTranslate: () -> Unit,
    onSetTargetLanguage: (AppLanguage) -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.76f),
            tonalElevation = 4.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val tabs = listOf(
                    Triple(LyricsDisplayMode.ORIGINAL, strings.lyricsOriginal, "lyrics_mode_original"),
                    Triple(
                        LyricsDisplayMode.TRANSLATION,
                        if (displayMode == LyricsDisplayMode.TRANSLATION) strings.lyricsTranslation else strings.lyricsTranslateAction,
                        "lyrics_translate_button"
                    ),
                    Triple(LyricsDisplayMode.BILINGUAL, strings.lyricsBilingual, "lyrics_mode_bilingual")
                )

                tabs.forEach { (mode, label, tag) ->
                    val selected = displayMode == mode
                    val bgColor by animateColorAsState(
                        targetValue = if (selected) primary else Color.Transparent,
                        animationSpec = tween(220),
                        label = "lyrics_tab_bg"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .background(bgColor)
                            .clickable {
                                if (mode == LyricsDisplayMode.TRANSLATION) {
                                    onToggleTranslate()
                                } else {
                                    onSetDisplayMode(mode)
                                }
                            }
                            .testTag(tag),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 6.dp)
                        ) {
                            if (mode == LyricsDisplayMode.TRANSLATION) {
                                Icon(
                                    imageVector = Icons.Rounded.Translate,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else primary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected || mode == LyricsDisplayMode.TRANSLATION) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    selected -> MaterialTheme.colorScheme.onPrimary
                                    mode == LyricsDisplayMode.TRANSLATION -> primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                AppLanguage.ES to "ES · Español",
                AppLanguage.EN to "EN · English"
            ).forEach { (lang, label) ->
                val isSelected = targetLanguage == lang
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) {
                        primary.copy(alpha = 0.22f)
                    } else {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.56f)
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .clickable { onSetTargetLanguage(lang) }
                        .testTag("lyrics_lang_${lang.name.lowercase()}")
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            if (isTranslating) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = primary
                    )
                    Text(
                        text = strings.lyricsTranslating,
                        style = MaterialTheme.typography.labelSmall,
                        color = primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Text(
                    text = strings.lyricsOriginalBadge(detectedLanguage),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    maxLines = 1
                )
            }
        }

        AnimatedVisibility(visible = translationError) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.88f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.lyricsTranslationError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun LyricLineRow(
    index: Int,
    line: LyricLine,
    translatedText: String,
    isSynced: Boolean,
    isActive: Boolean,
    isPast: Boolean,
    displayMode: LyricsDisplayMode,
    onSeekTo: (Long) -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val textColor by animateColorAsState(
        targetValue = when {
            !isSynced -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.92f)
            isActive -> MaterialTheme.colorScheme.onBackground
            isPast -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.58f)
            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f)
        },
        animationSpec = tween(240),
        label = "lyric_color"
    )
    val scale by animateFloatAsState(
        targetValue = if (isActive) 1.0f else if (isSynced) 0.96f else 1.0f,
        animationSpec = tween(240),
        label = "lyric_scale"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (isActive) primary.copy(alpha = 0.16f) else Color.Transparent
            )
            .then(
                if (isSynced) Modifier.clickable { onSeekTo(line.timestampMs) } else Modifier
            )
            .padding(horizontal = 14.dp, vertical = if (isSynced) 12.dp else 6.dp)
            .testTag("lyric_line_$index"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isActive) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(primary)
            )
            Spacer(modifier = Modifier.width(12.dp))
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (isSynced) {
                Text(
                    text = formatDuration(line.timestampMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isActive) primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                )
            }

            when (displayMode) {
                LyricsDisplayMode.ORIGINAL -> {
                    Text(
                        text = line.original,
                        style = MaterialTheme.typography.headlineMedium,
                        fontSize = if (isActive) 23.sp else 19.sp,
                        lineHeight = if (isActive) 31.sp else 26.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                        color = textColor
                    )
                }

                LyricsDisplayMode.TRANSLATION -> {
                    Text(
                        text = translatedText,
                        style = MaterialTheme.typography.headlineMedium,
                        fontSize = if (isActive) 23.sp else 19.sp,
                        lineHeight = if (isActive) 31.sp else 26.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                        color = textColor
                    )
                }

                LyricsDisplayMode.BILINGUAL -> {
                    Text(
                        text = line.original,
                        style = MaterialTheme.typography.headlineMedium,
                        fontSize = if (isActive) 21.sp else 18.sp,
                        lineHeight = if (isActive) 28.sp else 24.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                        color = textColor
                    )
                    if (translatedText != line.original) {
                        Text(
                            text = translatedText,
                            style = MaterialTheme.typography.bodyLarge,
                            fontSize = if (isActive) 16.sp else 14.sp,
                            color = if (isActive) primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LyricsLoadingState(message: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun LyricsStatusState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    tag: String = "lyrics_status_action"
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(tag)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = actionLabel, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun LyricsTransportBar(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    strings: SoniqStrings,
    onSeekTo: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val duration = durationMs.coerceAtLeast(1L)
    var isDraggingSlider by remember { mutableStateOf(false) }
    var sliderDragFraction by remember { mutableFloatStateOf(0f) }
    val currentFraction = if (isDraggingSlider) {
        sliderDragFraction
    } else {
        (positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        tonalElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Slider(
                value = currentFraction,
                onValueChange = { frac ->
                    isDraggingSlider = true
                    sliderDragFraction = frac
                },
                onValueChangeFinished = {
                    isDraggingSlider = false
                    onSeekTo((sliderDragFraction * duration).toLong())
                },
                colors = SliderDefaults.colors(
                    thumbColor = primary,
                    activeTrackColor = primary,
                    inactiveTrackColor = primary.copy(alpha = 0.24f)
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatDuration((currentFraction * duration).toLong()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconButton(
                        onClick = onPrevious,
                        modifier = Modifier.testTag("lyrics_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = strings.previousAction,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = primary,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onTogglePlayPause)
                            .testTag("lyrics_play_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) strings.pauseNow else strings.playNow,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onNext,
                        modifier = Modifier.testTag("lyrics_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = strings.nextAction,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Text(
                    text = formatDuration(duration),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
