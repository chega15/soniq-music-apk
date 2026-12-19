package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.SoniqStrings
import com.example.model.AudioSourceType
import com.example.model.BackdropStyle
import com.example.model.Track
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.SyneFontFamily

fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%d:%02d".format(min, sec)
}

fun formatFansCount(count: Long): String = when {
    count >= 1_000_000L -> "%.1fM".format(count / 1_000_000.0)
    count >= 1_000L -> "%.1fK".format(count / 1_000.0)
    else -> count.toString()
}

fun openExternalUrl(context: Context, url: String?) {
    if (url.isNullOrBlank()) return
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    }
}

fun backdropDrawableFor(style: BackdropStyle): Int? = when (style) {
    BackdropStyle.NOCTURNE -> R.drawable.img_bg_nocturne
    BackdropStyle.AURORA -> R.drawable.img_bg_aurora
    BackdropStyle.VINYL -> R.drawable.img_bg_vinyl
    BackdropStyle.SUNSET -> R.drawable.img_bg_sunset
    BackdropStyle.NONE -> null
}

@Composable
fun SoniqArtworkImage(
    artworkUrl: String?,
    @DrawableRes fallbackRes: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    if (!artworkUrl.isNullOrBlank()) {
        AsyncImage(
            model = artworkUrl,
            contentDescription = contentDescription,
            contentScale = contentScale,
            placeholder = painterResource(id = fallbackRes),
            error = painterResource(id = fallbackRes),
            modifier = modifier
        )
    } else {
        Image(
            painter = painterResource(id = fallbackRes),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}

@Composable
fun SoniqLogo(
    modifier: Modifier = Modifier,
    showSubtitle: Boolean = false,
    subtitleText: String = "",
    compact: Boolean = false
) {
    val primary = MaterialTheme.colorScheme.primary
    val onBg = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(if (compact) 10.dp else 12.dp),
            color = primary.copy(alpha = 0.16f),
            modifier = Modifier.size(if (compact) 34.dp else 40.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (compact) 6.dp else 7.dp)
            ) {
                val w = size.width
                val h = size.height
                val stroke = Stroke(width = w * 0.13f, cap = StrokeCap.Round)
                drawArc(
                    color = primary,
                    startAngle = 140f,
                    sweepAngle = 215f,
                    useCenter = false,
                    topLeft = Offset(w * 0.14f, h * 0.05f),
                    size = Size(w * 0.72f, h * 0.48f),
                    style = stroke
                )
                drawArc(
                    color = onBg.copy(alpha = 0.92f),
                    startAngle = -40f,
                    sweepAngle = 215f,
                    useCenter = false,
                    topLeft = Offset(w * 0.14f, h * 0.47f),
                    size = Size(w * 0.72f, h * 0.48f),
                    style = stroke
                )
                drawCircle(
                    color = primary,
                    radius = w * 0.09f,
                    center = Offset(w * 0.5f, h * 0.5f)
                )
            }
        }

        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "SONIQ",
                    fontFamily = SyneFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 19.sp else 22.sp,
                    letterSpacing = 2.4.sp,
                    color = onBg
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(primary.copy(alpha = 0.18f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "MUSIC",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.Bold,
                        color = primary
                    )
                }
            }
            if (showSubtitle && subtitleText.isNotEmpty()) {
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun PhotographicBackdrop(
    backdropStyle: BackdropStyle,
    intensity: Float,
    modifier: Modifier = Modifier,
    overrideDrawableRes: Int? = null,
    overrideImageUrl: String? = null
) {
    val isDark = LocalIsDarkTheme.current
    val baseColor = MaterialTheme.colorScheme.background
    val targetRes = overrideDrawableRes ?: backdropDrawableFor(backdropStyle)
    val clampedIntensity = intensity.coerceIn(0f, 1f)
    val alpha = if (isDark) {
        (0.28f + clampedIntensity * 0.56f).coerceIn(0f, 0.88f)
    } else {
        (0.14f + clampedIntensity * 0.36f).coerceIn(0f, 0.52f)
    }

    Box(modifier = modifier.fillMaxSize().background(baseColor)) {
        if (!overrideImageUrl.isNullOrBlank()) {
            AsyncImage(
                model = overrideImageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                alpha = alpha,
                placeholder = targetRes?.let { painterResource(id = it) },
                error = targetRes?.let { painterResource(id = it) }
            )
        } else {
            Crossfade(
                targetState = targetRes,
                animationSpec = tween(durationMillis = 550),
                label = "backdrop_crossfade"
            ) { resId ->
                if (resId != null && clampedIntensity > 0.01f) {
                    Image(
                        painter = painterResource(id = resId),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        alpha = alpha
                    )
                }
            }
        }

        val topAlpha = if (isDark) (0.72f - clampedIntensity * 0.32f) else (0.86f - clampedIntensity * 0.25f)
        val midAlpha = if (isDark) (0.82f - clampedIntensity * 0.22f) else (0.90f - clampedIntensity * 0.20f)
        val botAlpha = if (isDark) 0.96f else 0.97f

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to baseColor.copy(alpha = topAlpha.coerceIn(0.25f, 0.95f)),
                        0.45f to baseColor.copy(alpha = midAlpha.coerceIn(0.45f, 0.96f)),
                        1.0f to baseColor.copy(alpha = botAlpha)
                    )
                )
        )
    }
}

@Composable
fun EqualizerBars(
    isPlaying: Boolean,
    color: Color = MaterialTheme.colorScheme.primary,
    height: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "eq")
    val bar1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            tween(420, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "bar1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(
            tween(560, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "bar2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            tween(370, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "bar3"
    )

    val levels = if (isPlaying) listOf(bar1, bar2, bar3) else listOf(0.32f, 0.55f, 0.28f)

    Canvas(
        modifier = modifier
            .width(18.dp)
            .height(height)
    ) {
        val barWidth = size.width * 0.24f
        val gap = (size.width - barWidth * 3f) / 2f
        levels.forEachIndexed { index, ratio ->
            val bh = size.height * ratio
            val x = index * (barWidth + gap)
            drawRoundRect(
                color = color,
                topLeft = Offset(x, size.height - bh),
                size = Size(barWidth, bh),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun AudioSourceBadge(
    sourceType: AudioSourceType,
    strings: SoniqStrings,
    modifier: Modifier = Modifier
) {
    val (label, bgColor, fgColor) = when (sourceType) {
        AudioSourceType.LOCAL_SYNTH -> Triple(
            "SONIQ",
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
            MaterialTheme.colorScheme.primary
        )
        AudioSourceType.FULL_STREAM -> Triple(
            strings.badgeFullAudio,
            Color(0xFF10B981).copy(alpha = 0.22f),
            Color(0xFF10B981)
        )
        AudioSourceType.PREVIEW_30S -> Triple(
            strings.badgePreview30s,
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        )
        AudioSourceType.METADATA_ONLY -> Triple(
            strings.badgeNoAudio,
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
            MaterialTheme.colorScheme.onErrorContainer
        )
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .padding(horizontal = 5.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = fgColor,
            maxLines = 1
        )
    }
}

@Composable
fun TrackRowItem(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isLiked: Boolean,
    strings: SoniqStrings,
    onClick: () -> Unit,
    onToggleLike: () -> Unit,
    modifier: Modifier = Modifier,
    showSourceBadge: Boolean = false,
    trackNumber: Int? = null,
    trailingSlot: (@Composable () -> Unit)? = null
) {
    val primary = MaterialTheme.colorScheme.primary
    val containerColor = if (isCurrent) {
        primary.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.74f)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("track_row_${track.id}"),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        tonalElevation = if (isCurrent) 2.dp else 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (trackNumber != null) {
                Box(
                    modifier = Modifier.width(26.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCurrent) {
                        EqualizerBars(isPlaying = isPlaying, color = primary, height = 14.dp)
                    } else {
                        Text(
                            text = trackNumber.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
            }

            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                SoniqArtworkImage(
                    artworkUrl = track.artworkUrl,
                    fallbackRes = track.coverRes,
                    contentDescription = strings.albumArtDesc(track.title),
                    modifier = Modifier.fillMaxSize()
                )
                if (isCurrent && trackNumber == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        EqualizerBars(isPlaying = isPlaying, color = primary, height = 18.dp)
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isCurrent) primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (showSourceBadge || track.isRemote) {
                        AudioSourceBadge(sourceType = track.sourceType, strings = strings)
                    }
                    Text(
                        text = if (track.isRemote) {
                            "${track.artist} · ${track.sourceProvider}"
                        } else {
                            "${track.artist} · ${strings.genreName(track.genre)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = formatDuration(track.durationMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 2.dp)
            )

            IconButton(
                onClick = onToggleLike,
                modifier = Modifier.testTag("like_btn_${track.id}")
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isLiked) strings.unlikeAction else strings.likeAction,
                    tint = if (isLiked) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(21.dp)
                )
            }

            if (trailingSlot != null) {
                trailingSlot()
            }
        }
    }
}

@Composable
fun MiniPlayerBar(
    track: Track,
    isPlaying: Boolean,
    isPreparing: Boolean,
    positionMs: Long,
    durationMs: Long,
    strings: SoniqStrings,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenLyrics: (() -> Unit)? = null
) {
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    val primary = MaterialTheme.colorScheme.primary

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenPlayer)
            .testTag("mini_player_bar"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
        tonalElevation = 6.dp,
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SoniqArtworkImage(
                    artworkUrl = track.artworkUrl,
                    fallbackRes = track.coverRes,
                    contentDescription = strings.albumArtDesc(track.title),
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (track.isRemote) {
                            AudioSourceBadge(sourceType = track.sourceType, strings = strings)
                        }
                    }
                    Text(
                        text = if (isPreparing) strings.preparingAudio else "${track.artist} · ${formatDuration(positionMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.testTag("mini_player_play_pause")
                ) {
                    if (isPreparing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = primary
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) strings.pauseNow else strings.playNow,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                if (onOpenLyrics != null) {
                    IconButton(
                        onClick = onOpenLyrics,
                        modifier = Modifier.testTag("mini_player_lyrics")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lyrics,
                            contentDescription = strings.lyrics,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onNext,
                    modifier = Modifier.testTag("mini_player_next")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = strings.nextAction,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = primary,
                trackColor = primary.copy(alpha = 0.16f)
            )
        }
    }
}
