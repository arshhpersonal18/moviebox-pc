package com.moviebox.desktop.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.moviebox.desktop.core.model.HistoryEntry
import com.moviebox.desktop.core.model.MediaItem
import com.moviebox.desktop.core.model.PlayableSource
import com.moviebox.desktop.core.network.api.TmdbImageUrls

val EaseOutExpo = CubicBezierEasing(0.2f, 0f, 0f, 1f)

enum class GlassLevel {
    SUBTLE,
    PROMINENT,
    AMBIENT
}

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    level: GlassLevel = GlassLevel.SUBTLE,
    shape: Shape = RoundedCornerShape(14.dp),
    borderColor: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val c = MovieboxTheme.colors
    val fill = when (level) {
        GlassLevel.SUBTLE -> c.glassSubtle
        GlassLevel.PROMINENT -> c.glassProminent
        GlassLevel.AMBIENT -> c.glassAmbient
    }
    val stroke = borderColor ?: when (level) {
        GlassLevel.SUBTLE -> c.lineSoft
        GlassLevel.PROMINENT -> c.line
        GlassLevel.AMBIENT -> c.lineSoft
    }
    val highlight = if (c.isDark) Color(0x12FFFFFF) else Color(0x38FFFFFF)

    Box(
        modifier = modifier
            .clip(shape)
            .background(fill)
            .background(Brush.verticalGradient(listOf(highlight, Color.Transparent), endY = 70f))
            .border(BorderStroke(1.dp, stroke), shape),
        content = content
    )
}

@Composable
fun MovieboxLogo(modifier: Modifier = Modifier, size: Int = 32) {
    val c = MovieboxTheme.colors
    Canvas(modifier = modifier.size(size.dp)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = this.size.minDimension * 0.068f

        val hex = Path().apply {
            moveTo(w * 0.50f, h * 0.10f)
            lineTo(w * 0.86f, h * 0.29f)
            lineTo(w * 0.86f, h * 0.71f)
            lineTo(w * 0.50f, h * 0.90f)
            lineTo(w * 0.14f, h * 0.71f)
            lineTo(w * 0.14f, h * 0.29f)
            close()
        }
        drawPath(hex, color = c.cyan, style = Stroke(width = stroke, join = StrokeJoin.Round))

        val mPath = Path().apply {
            moveTo(w * 0.29f, h * 0.66f)
            lineTo(w * 0.29f, h * 0.37f)
            lineTo(w * 0.50f, h * 0.56f)
            lineTo(w * 0.71f, h * 0.37f)
            lineTo(w * 0.71f, h * 0.66f)
        }
        drawPath(
            mPath,
            color = c.paper,
            style = Stroke(width = stroke * 1.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        val diamond = Path().apply {
            moveTo(w * 0.50f, h * 0.24f)
            lineTo(w * 0.57f, h * 0.32f)
            lineTo(w * 0.50f, h * 0.40f)
            lineTo(w * 0.43f, h * 0.32f)
            close()
        }
        drawPath(diamond, color = c.cyan)
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val c = MovieboxTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = c.paper
        )
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = c.cyan,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun DesktopPosterCard(
    item: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 152.dp
) {
    val c = MovieboxTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (hovered || focused) 1.03f else 1f,
        animationSpec = tween(160, easing = EaseOutExpo),
        label = "poster_hover"
    )
    val borderCol by animateColorAsState(
        targetValue = if (hovered || focused) c.cyan else c.lineSoft,
        animationSpec = tween(160),
        label = "poster_border"
    )
    val shape = RoundedCornerShape(10.dp)

    Column(
        modifier = modifier
            .width(width)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .hoverable(interactionSource)
            .focusable(interactionSource = interactionSource)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(shape)
                .background(c.surfaceHigh)
                .border(if (hovered || focused) 1.5.dp else 1.dp, borderCol, shape)
        ) {
            AsyncImage(
                model = TmdbImageUrls.poster(item.posterPath),
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (item.voteAverage >= 7.0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(c.glassProminent)
                        .border(1.dp, c.lineSoft, RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "%.1f".format(item.voteAverage),
                        color = c.cyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = c.paper,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = listOfNotNull(item.year, item.type.label).joinToString(" · "),
            style = MaterialTheme.typography.labelSmall,
            color = c.muted,
            maxLines = 1
        )
    }
}

@Composable
fun DesktopLandscapeCard(
    title: String,
    subtitle: String,
    imageUrl: String?,
    progressFraction: Float? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 264.dp
) {
    val c = MovieboxTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val borderCol by animateColorAsState(
        targetValue = if (hovered || focused) c.cyan else c.lineSoft,
        animationSpec = tween(160),
        label = "land_border"
    )
    val shape = RoundedCornerShape(12.dp)

    Column(
        modifier = modifier
            .width(width)
            .hoverable(interactionSource)
            .focusable(interactionSource = interactionSource)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(shape)
                .background(c.surfaceHigh)
                .border(if (hovered || focused) 1.5.dp else 1.dp, borderCol, shape)
        ) {
            AsyncImage(
                model = imageUrl,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color(0xB807080A)))
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0xBD07080A))
                    .border(1.dp, if (hovered) c.cyan else Color(0x40FFFFFF), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Open",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            if (progressFraction != null && progressFraction > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color(0x40FFFFFF))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                            .background(c.cyan)
                    )
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = c.paper,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = c.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MediaRow(
    title: String,
    items: List<MediaItem>,
    onClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    if (items.isEmpty()) return
    Column(modifier = modifier) {
        SectionHeader(title = title, actionLabel = actionLabel, onAction = onAction)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            itemsIndexed(items, key = { idx, it -> "${title}_${idx}_${it.type}_${it.id}" }) { _, item ->
                DesktopPosterCard(item = item, onClick = { onClick(item) })
            }
        }
    }
}

@Composable
fun PublicDomainRow(
    title: String,
    items: List<PlayableSource.PublicDomain>,
    onClick: (PlayableSource.PublicDomain) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    Column(modifier = modifier) {
        SectionHeader(title = title)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            itemsIndexed(items, key = { idx, it -> "pd_${idx}_${it.identifier}" }) { _, item ->
                DesktopLandscapeCard(
                    title = item.title,
                    subtitle = listOfNotNull(item.year, "Internet Archive · Public Domain").joinToString(" · "),
                    imageUrl = item.thumbnailUrl,
                    onClick = { onClick(item) }
                )
            }
        }
    }
}

@Composable
fun ContinueWatchingRow(
    entries: List<HistoryEntry>,
    onClick: (HistoryEntry) -> Unit
) {
    val resumable = entries.filter { it.hasResumeProgress || it.sourceUri != null }
    if (resumable.isEmpty()) return
    Column {
        SectionHeader("Continue Watching")
        LazyRow(
            contentPadding = PaddingValues(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            itemsIndexed(resumable, key = { _, it -> "cw_${it.mediaKey}" }) { _, entry ->
                val subtitle = buildList {
                    entry.sourceLabel?.let { add(it) }
                    if (entry.seasonNumber != null && entry.episodeNumber != null) {
                        add("S${entry.seasonNumber} · E${entry.episodeNumber}")
                    }
                }.joinToString(" · ").ifBlank { entry.type.label }
                DesktopLandscapeCard(
                    title = entry.title,
                    subtitle = subtitle,
                    imageUrl = TmdbImageUrls.backdrop(entry.backdropPath) ?: TmdbImageUrls.poster(entry.posterPath),
                    progressFraction = if (entry.hasResumeProgress) entry.progressFraction else null,
                    onClick = { onClick(entry) }
                )
            }
        }
    }
}

@Composable
fun SkeletonBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(10.dp)
) {
    val c = MovieboxTheme.colors
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "skeleton_alpha"
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(c.surfaceHigh.copy(alpha = alpha))
    )
}

@Composable
fun SkeletonRow(titleWidth: Dp = 160.dp) {
    Column(Modifier.padding(vertical = 8.dp)) {
        SkeletonBox(
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 10.dp)
                .width(titleWidth)
                .height(20.dp),
            shape = RoundedCornerShape(6.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            userScrollEnabled = false
        ) {
            items(7) {
                Column(Modifier.width(152.dp)) {
                    SkeletonBox(Modifier.fillMaxWidth().aspectRatio(2f / 3f))
                    Spacer(Modifier.height(8.dp))
                    SkeletonBox(Modifier.width(110.dp).height(14.dp), RoundedCornerShape(4.dp))
                }
            }
        }
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val c = MovieboxTheme.colors
    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        level = GlassLevel.SUBTLE,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(c.surfaceHigh)
                    .border(1.dp, c.lineSoft, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = c.cyan, modifier = Modifier.size(22.dp))
            }
            Text(title, style = MaterialTheme.typography.titleLarge, color = c.paper, textAlign = TextAlign.Center)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = c.muted, textAlign = TextAlign.Center)
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(containerColor = c.cyan, contentColor = c.cyanInk),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(actionLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun ErrorStatePanel(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    EmptyStatePanel(
        icon = Icons.Outlined.ErrorOutline,
        title = "Unable to load",
        subtitle = message,
        modifier = modifier,
        actionLabel = "Retry",
        onAction = onRetry
    )
}
