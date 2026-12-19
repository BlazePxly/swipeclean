package com.swipeclean.app.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swipeclean.app.model.MediaItem
import com.swipeclean.app.model.SwipeDirection
import com.swipeclean.app.ui.SwipeCleanUiState
import com.swipeclean.app.ui.components.SwipeCard
import com.swipeclean.app.ui.theme.LocalSwipeCleanColors

@Composable
fun SwipeScreen(
    uiState: SwipeCleanUiState,
    onSelectMonth: (String) -> Unit,
    onSwipeCard: (SwipeDirection) -> Unit,
    onUndo: () -> Unit,
    onOpenTrash: () -> Unit,
    onResetKeptHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalSwipeCleanColors.current
    var pendingButtonSwipe by remember { mutableStateOf<SwipeDirection?>(null) }
    var infoItem by remember { mutableStateOf<MediaItem?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
    ) {
        // Slim Month Quick-Switcher Strip
        if (uiState.monthBuckets.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            ) {
                items(uiState.monthBuckets, key = { it.monthKey }) { bucket ->
                    val isSelected = bucket.monthKey == uiState.selectedMonthKey
                    val pillBg = if (isSelected) colors.label else colors.surfaceElevated
                    val pillFg = if (isSelected) colors.background else colors.secondaryLabel

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(pillBg)
                            .clickable { onSelectMonth(bucket.monthKey) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = bucket.shortLabel,
                            color = pillFg,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = bucket.remainingCount.toString(),
                            color = pillFg.copy(alpha = 0.7f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Hero Swipe Card Stage (maximized height)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val deck = uiState.activeDeck
            if (deck.isEmpty()) {
                EmptyMonthState(
                    uiState = uiState,
                    onSelectMonth = onSelectMonth,
                    onOpenTrash = onOpenTrash,
                    onResetKeptHistory = onResetKeptHistory
                )
            } else {
                val visibleCards = deck.take(2).reversed()
                visibleCards.forEachIndexed { index, item ->
                    val isTop = index == visibleCards.lastIndex
                    key(item.id) {
                        SwipeCard(
                            item = item,
                            isTopCard = isTop,
                            programmaticSwipe = if (isTop) pendingButtonSwipe else null,
                            onProgrammaticSwipeConsumed = { pendingButtonSwipe = null },
                            onSwiped = onSwipeCard,
                            onInfoClick = { infoItem = item }
                        )
                    }
                }
            }
        }

        // Minimalist Floating Action Row
        val controlsEnabled = uiState.activeDeck.isNotEmpty()
        Row(
            horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 10.dp)
        ) {
            // Undo
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(46.dp)
                    .alpha(if (uiState.canUndo) 1f else 0.3f)
                    .clip(CircleShape)
                    .background(colors.surfaceElevated)
                    .clickable(enabled = uiState.canUndo) { onUndo() }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "Undo",
                    tint = colors.label,
                    modifier = Modifier.size(22.dp)
                )
            }

            // Delete (Swipe Left)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(58.dp)
                    .alpha(if (controlsEnabled) 1f else 0.3f)
                    .clip(CircleShape)
                    .background(colors.deleteRed)
                    .clickable(enabled = controlsEnabled && pendingButtonSwipe == null) {
                        pendingButtonSwipe = SwipeDirection.LEFT_DELETE
                    }
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Hapus",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }

            // Keep (Swipe Right)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(58.dp)
                    .alpha(if (controlsEnabled) 1f else 0.3f)
                    .clip(CircleShape)
                    .background(colors.keepGreen)
                    .clickable(enabled = controlsEnabled && pendingButtonSwipe == null) {
                        pendingButtonSwipe = SwipeDirection.RIGHT_KEEP
                    }
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Simpan",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }

    infoItem?.let { item ->
        AlertDialog(
            onDismissRequest = { infoItem = null },
            containerColor = colors.surface,
            titleContentColor = colors.label,
            textContentColor = colors.label,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Detail File",
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    InfoRow("Nama", item.displayName)
                    InfoRow("Tanggal", "${item.shortDateLabel} · ${item.monthLabel}")
                    InfoRow("Folder", item.bucketName)
                    InfoRow("Resolusi", item.resolutionLabel)
                    InfoRow("Ukuran", item.formattedSize)
                    if (item.durationMs > 0L) {
                        InfoRow("Durasi", item.formattedDuration)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { infoItem = null }) {
                    Text("Tutup", color = colors.accentBlue, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val colors = LocalSwipeCleanColors.current
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(text = label, color = colors.secondaryLabel, fontSize = 13.sp)
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = value, color = colors.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun EmptyMonthState(
    uiState: SwipeCleanUiState,
    onSelectMonth: (String) -> Unit,
    onOpenTrash: () -> Unit,
    onResetKeptHistory: () -> Unit
) {
    val colors = LocalSwipeCleanColors.current
    val nextBucket = uiState.monthBuckets.firstOrNull {
        it.monthKey != uiState.selectedMonthKey && it.remainingCount > 0
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = colors.surface,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(colors.keepGreen.copy(alpha = 0.16f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = colors.keepGreen,
                    modifier = Modifier.size(30.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = if (uiState.allMedia.isEmpty()) "Galeri Kosong" else "${uiState.selectedMonthLabel} Bersih!",
                color = colors.label,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (uiState.allMedia.isEmpty()) {
                    "Tidak ada foto atau video ditemukan di galeri."
                } else {
                    "Semua foto & video di bulan ini sudah selesai disortir."
                },
                color = colors.secondaryLabel,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))

            if (nextBucket != null) {
                Button(
                    onClick = { onSelectMonth(nextBucket.monthKey) },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentBlue),
                    modifier = Modifier.fillMaxWidth(0.78f)
                ) {
                    Text("Lanjut ke ${nextBucket.label}", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (uiState.trashQueue.isNotEmpty()) {
                Button(
                    onClick = onOpenTrash,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.deleteRed),
                    modifier = Modifier.fillMaxWidth(0.78f)
                ) {
                    Text(
                        "Review Sampah (${uiState.trashQueue.size})",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (uiState.keptIds.isNotEmpty()) {
                TextButton(onClick = onResetKeptHistory) {
                    Text(
                        "Tampilkan Ulang Foto yang Disimpan",
                        color = colors.accentBlue,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
