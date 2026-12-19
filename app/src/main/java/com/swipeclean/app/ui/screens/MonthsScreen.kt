package com.swipeclean.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import com.swipeclean.app.model.MediaFilter
import com.swipeclean.app.model.MonthBucket
import com.swipeclean.app.ui.SwipeCleanUiState
import com.swipeclean.app.ui.theme.LocalSwipeCleanColors

@Composable
fun MonthsScreen(
    uiState: SwipeCleanUiState,
    onSelectMonth: (String) -> Unit,
    onSelectFilter: (MediaFilter) -> Unit,
    onResetKeptHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalSwipeCleanColors.current
    val context = LocalContext.current
    val thumbLoader = remember(context) {
        ImageLoader.Builder(context)
            .components { add(VideoFrameDecoder.Factory()) }
            .build()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // Filter Segmented Pill + Reset Keep link
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surfaceElevated)
                    .padding(3.dp)
            ) {
                MediaFilter.entries.forEach { filter ->
                    val selected = uiState.filter == filter
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) colors.surface else colors.surfaceElevated)
                            .clickable { onSelectFilter(filter) }
                            .padding(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = filter.label,
                            color = if (selected) colors.label else colors.secondaryLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (uiState.keptIds.isNotEmpty()) {
                TextButton(onClick = onResetKeptHistory) {
                    Text(
                        text = "Reset Keep",
                        color = colors.accentBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (uiState.monthBuckets.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Text(
                    text = "Belum ada media untuk filter ini",
                    color = colors.secondaryLabel,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(uiState.monthBuckets, key = { it.monthKey }) { bucket ->
                    MonthBucketCard(
                        bucket = bucket,
                        isSelected = bucket.monthKey == uiState.selectedMonthKey,
                        imageLoader = thumbLoader,
                        onClick = { onSelectMonth(bucket.monthKey) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthBucketCard(
    bucket: MonthBucket,
    isSelected: Boolean,
    imageLoader: ImageLoader,
    onClick: () -> Unit
) {
    val colors = LocalSwipeCleanColors.current
    val context = LocalContext.current
    val border = if (isSelected) BorderStroke(1.5.dp, colors.accentBlue) else null
    val cardColor = if (isSelected) colors.accentBlue.copy(alpha = 0.1f) else colors.surface

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cardColor,
        border = border,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surfaceElevated)
            ) {
                bucket.previewItem?.let { item ->
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(item.contentUri)
                            .crossfade(true)
                            .build(),
                        imageLoader = imageLoader,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = bucket.label,
                        color = colors.label,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (bucket.remainingCount == 0) {
                            "Selesai ✓"
                        } else {
                            "${bucket.remainingCount} tersisa"
                        },
                        color = if (bucket.remainingCount == 0) colors.keepGreen else colors.secondaryLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(3.dp))

                val doneCount = bucket.totalCount - bucket.remainingCount
                Text(
                    text = "${bucket.formattedRemainingSize} belum disortir · $doneCount/${bucket.totalCount}",
                    color = colors.secondaryLabel,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.surfaceElevated)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(bucket.progressFraction.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(colors.accentBlue)
                    )
                }
            }
        }
    }
}
