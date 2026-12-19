package com.swipeclean.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.swipeclean.app.model.MediaItem
import com.swipeclean.app.model.MediaType
import com.swipeclean.app.model.SwipeDirection
import com.swipeclean.app.ui.theme.AppleColors
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun SwipeCard(
    item: MediaItem,
    isTopCard: Boolean,
    programmaticSwipe: SwipeDirection?,
    onProgrammaticSwipeConsumed: () -> Unit,
    onSwiped: (SwipeDirection) -> Unit,
    onInfoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val screenWidthPx = with(density) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
    val swipeThresholdPx = screenWidthPx * 0.28f
    val dismissDistancePx = screenWidthPx * 1.25f

    val offsetX = remember(item.id) { Animatable(0f) }
    val offsetY = remember(item.id) { Animatable(0f) }

    LaunchedEffect(programmaticSwipe, isTopCard, item.id) {
        if (isTopCard && programmaticSwipe != null) {
            val targetX = if (programmaticSwipe == SwipeDirection.LEFT_DELETE) {
                -dismissDistancePx
            } else {
                dismissDistancePx
            }
            offsetX.animateTo(targetX, animationSpec = tween(durationMillis = 220))
            onProgrammaticSwipeConsumed()
            onSwiped(programmaticSwipe)
        }
    }

    val dragFraction = (abs(offsetX.value) / swipeThresholdPx).coerceIn(0f, 1f)
    val isDraggingLeft = offsetX.value < 0f
    val isDraggingRight = offsetX.value > 0f

    val cardModifier = if (isTopCard) {
        modifier
            .fillMaxSize()
            .graphicsLayer {
                translationX = offsetX.value
                translationY = offsetY.value * 0.2f
                rotationZ = (offsetX.value / screenWidthPx) * 14f
            }
            .pointerInput(item.id) {
                detectDragGestures(
                    onDragEnd = {
                        scope.launch {
                            when {
                                offsetX.value < -swipeThresholdPx -> {
                                    offsetX.animateTo(-dismissDistancePx, tween(200))
                                    onSwiped(SwipeDirection.LEFT_DELETE)
                                }
                                offsetX.value > swipeThresholdPx -> {
                                    offsetX.animateTo(dismissDistancePx, tween(200))
                                    onSwiped(SwipeDirection.RIGHT_KEEP)
                                }
                                else -> {
                                    launch {
                                        offsetX.animateTo(
                                            0f,
                                            spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                                        )
                                    }
                                    launch {
                                        offsetY.animateTo(
                                            0f,
                                            spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                                        )
                                    }
                                }
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            launch { offsetX.animateTo(0f, spring()) }
                            launch { offsetY.animateTo(0f, spring()) }
                        }
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            offsetX.snapTo(offsetX.value + dragAmount.x)
                            offsetY.snapTo(offsetY.value + dragAmount.y)
                        }
                    }
                )
            }
    } else {
        modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = 0.95f
                scaleY = 0.95f
                translationY = 26f
                alpha = 0.65f
            }
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color(0xFF111113),
        shadowElevation = if (isTopCard) 12.dp else 4.dp,
        modifier = cardModifier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (item.type) {
                MediaType.PHOTO -> {
                    AsyncImage(
                        model = item.contentUri,
                        contentDescription = item.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                MediaType.VIDEO -> {
                    VideoPlayerBox(
                        uri = item.contentUri,
                        durationLabel = item.formattedDuration,
                        isTopCard = isTopCard
                    )
                }
            }

            // Color tint wash during drag
            if (isTopCard && dragFraction > 0.02f) {
                val washColor = if (isDraggingLeft) AppleColors.Red else AppleColors.Green
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(washColor.copy(alpha = dragFraction * 0.28f))
                )
            }

            // HAPUS stamp (top-right when swiping left)
            if (isTopCard && isDraggingLeft && dragFraction > 0.1f) {
                SwipeStamp(
                    text = "HAPUS",
                    color = AppleColors.Red,
                    alpha = dragFraction,
                    rotation = 12f,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 48.dp, end = 20.dp)
                )
            }

            // SIMPAN stamp (top-left when swiping right)
            if (isTopCard && isDraggingRight && dragFraction > 0.1f) {
                SwipeStamp(
                    text = "SIMPAN",
                    color = AppleColors.Green,
                    alpha = dragFraction,
                    rotation = -12f,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 48.dp, start = 20.dp)
                )
            }

            // Minimalist 1-line bottom gradient metadata overlay
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.72f)
                            )
                        )
                    )
                    .padding(start = 16.dp, end = 14.dp, top = 40.dp, bottom = 14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.shortDateLabel,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "·",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = item.formattedSize,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f))
                        .clickable(onClick = onInfoClick)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Detail file",
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SwipeStamp(
    text: String,
    color: Color,
    alpha: Float,
    rotation: Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .graphicsLayer {
                this.alpha = alpha
                this.rotationZ = rotation
            }
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.52f))
            .border(BorderStroke(2.5.dp, color), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        )
    }
}
