package com.swipeclean.app.ui

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swipeclean.app.ui.screens.MonthsScreen
import com.swipeclean.app.ui.screens.PermissionScreen
import com.swipeclean.app.ui.screens.SwipeScreen
import com.swipeclean.app.ui.screens.TrashScreen
import com.swipeclean.app.ui.theme.LocalSwipeCleanColors
import com.swipeclean.app.ui.theme.SwipeCleanTheme

@Composable
fun SwipeCleanApp(
    hasMediaPermission: Boolean,
    uiState: SwipeCleanUiState,
    onRequestPermission: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onSelectTab: (AppTab) -> Unit,
    onSelectMonth: (String) -> Unit,
    onSelectFilter: (com.swipeclean.app.model.MediaFilter) -> Unit,
    onSwipeCard: (com.swipeclean.app.model.SwipeDirection) -> Unit,
    onUndo: () -> Unit,
    onRestoreItem: (com.swipeclean.app.model.MediaItem) -> Unit,
    onRestoreAll: () -> Unit,
    onResetKeptHistory: () -> Unit,
    buildTrashIntentSender: () -> android.content.IntentSender?,
    onExecuteLegacyDelete: () -> Unit,
    onTrashCompleted: () -> Unit,
    onClearBanner: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showLegacyDeleteConfirm by remember { mutableStateOf(false) }

    val trashLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            onTrashCompleted()
        }
    }

    LaunchedEffect(uiState.statusBanner) {
        val message = uiState.statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onClearBanner()
    }

    SwipeCleanTheme(darkTheme = uiState.isDarkMode) {
        val colors = LocalSwipeCleanColors.current

        if (!hasMediaPermission) {
            PermissionScreen(onRequestPermission = onRequestPermission)
            return@SwipeCleanTheme
        }

        Scaffold(
            containerColor = colors.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CompactHeaderBar(
                    uiState = uiState,
                    onHeaderTitleClick = { onSelectTab(AppTab.MONTHS) },
                    onToggleDarkMode = onToggleDarkMode
                )
            },
            bottomBar = {
                AppleBottomTabBar(
                    activeTab = uiState.activeTab,
                    trashCount = uiState.trashQueue.size,
                    onSelectTab = onSelectTab
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (uiState.isLoading && uiState.allMedia.isEmpty()) {
                    CircularProgressIndicator(
                        color = colors.accentBlue,
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else {
                    when (uiState.activeTab) {
                        AppTab.SWIPE -> SwipeScreen(
                            uiState = uiState,
                            onSelectMonth = onSelectMonth,
                            onSwipeCard = onSwipeCard,
                            onUndo = onUndo,
                            onOpenTrash = { onSelectTab(AppTab.TRASH) },
                            onResetKeptHistory = onResetKeptHistory
                        )
                        AppTab.MONTHS -> MonthsScreen(
                            uiState = uiState,
                            onSelectMonth = onSelectMonth,
                            onSelectFilter = onSelectFilter,
                            onResetKeptHistory = onResetKeptHistory
                        )
                        AppTab.TRASH -> TrashScreen(
                            uiState = uiState,
                            onRestoreItem = onRestoreItem,
                            onRestoreAll = onRestoreAll,
                            onConfirmTrash = {
                                val sender = buildTrashIntentSender()
                                if (sender != null) {
                                    trashLauncher.launch(IntentSenderRequest.Builder(sender).build())
                                } else {
                                    showLegacyDeleteConfirm = true
                                }
                            }
                        )
                    }
                }
            }
        }

        if (showLegacyDeleteConfirm) {
            AlertDialog(
                onDismissRequest = { showLegacyDeleteConfirm = false },
                containerColor = colors.surface,
                titleContentColor = colors.label,
                textContentColor = colors.secondaryLabel,
                shape = RoundedCornerShape(24.dp),
                title = { Text("Hapus ${uiState.trashQueue.size} Item?") },
                text = {
                    Text("Menghapus permanen akan membebaskan ${uiState.formattedTrashSize} penyimpanan.")
                },
                dismissButton = {
                    TextButton(onClick = { showLegacyDeleteConfirm = false }) {
                        Text("Batal", color = colors.accentBlue)
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showLegacyDeleteConfirm = false
                            onExecuteLegacyDelete()
                        }
                    ) {
                        Text("Hapus", color = colors.deleteRed, fontWeight = FontWeight.SemiBold)
                    }
                }
            )
        }
    }
}

@Composable
private fun CompactHeaderBar(
    uiState: SwipeCleanUiState,
    onHeaderTitleClick: () -> Unit,
    onToggleDarkMode: () -> Unit
) {
    val colors = LocalSwipeCleanColors.current
    val title = when (uiState.activeTab) {
        AppTab.SWIPE -> uiState.selectedMonthLabel
        AppTab.MONTHS -> "Per Bulan"
        AppTab.TRASH -> "Sampah"
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(enabled = uiState.activeTab == AppTab.SWIPE, onClick = onHeaderTitleClick)
                .padding(vertical = 2.dp)
        ) {
            Text(
                text = title,
                color = colors.label,
                style = MaterialTheme.typography.headlineSmall
            )
            if (uiState.activeTab == AppTab.SWIPE) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Pilih bulan",
                    tint = colors.secondaryLabel,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (uiState.activeTab == AppTab.SWIPE) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(colors.surfaceElevated)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "${uiState.activeDeck.size} tersisa",
                        color = colors.secondaryLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceElevated)
                    .clickable(onClick = onToggleDarkMode)
            ) {
                Icon(
                    imageVector = if (colors.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = "Ubah tema",
                    tint = colors.label,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun AppleBottomTabBar(
    activeTab: AppTab,
    trashCount: Int,
    onSelectTab: (AppTab) -> Unit
) {
    val colors = LocalSwipeCleanColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface.copy(alpha = 0.94f))
            .navigationBarsPadding()
    ) {
        HorizontalDivider(thickness = 0.5.dp, color = colors.hairline)
        Row(
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 12.dp)
        ) {
            TabBarItem(
                label = "Swipe",
                icon = Icons.Outlined.Style,
                selected = activeTab == AppTab.SWIPE,
                badgeCount = 0,
                onClick = { onSelectTab(AppTab.SWIPE) }
            )
            TabBarItem(
                label = "Bulan",
                icon = Icons.Outlined.CalendarMonth,
                selected = activeTab == AppTab.MONTHS,
                badgeCount = 0,
                onClick = { onSelectTab(AppTab.MONTHS) }
            )
            TabBarItem(
                label = "Sampah",
                icon = Icons.Outlined.DeleteOutline,
                selected = activeTab == AppTab.TRASH,
                badgeCount = trashCount,
                onClick = { onSelectTab(AppTab.TRASH) }
            )
        }
    }
}

@Composable
private fun TabBarItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    badgeCount: Int,
    onClick: () -> Unit
) {
    val colors = LocalSwipeCleanColors.current
    val tint = if (selected) colors.accentBlue else colors.secondaryLabel

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 6.dp)
    ) {
        Box {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(23.dp)
            )
            if (badgeCount > 0) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 8.dp, y = (-4).dp)
                        .clip(CircleShape)
                        .background(colors.deleteRed)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
