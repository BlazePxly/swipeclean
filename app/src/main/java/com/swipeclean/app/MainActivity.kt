package com.swipeclean.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.swipeclean.app.ui.SwipeCleanApp
import com.swipeclean.app.ui.SwipeCleanViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: SwipeCleanViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            var hasPermission by remember { mutableStateOf(checkMediaPermission()) }

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) {
                hasPermission = checkMediaPermission()
                if (hasPermission) {
                    viewModel.loadGallery()
                }
            }

            LaunchedEffect(hasPermission) {
                if (hasPermission && uiState.allMedia.isEmpty()) {
                    viewModel.loadGallery()
                }
            }

            SwipeCleanApp(
                hasMediaPermission = hasPermission,
                uiState = uiState,
                onRequestPermission = {
                    permissionLauncher.launch(requiredMediaPermissions())
                },
                onToggleDarkMode = viewModel::toggleDarkMode,
                onSelectTab = viewModel::selectTab,
                onSelectMonth = viewModel::selectMonth,
                onSelectFilter = viewModel::setFilter,
                onSwipeCard = viewModel::swipeTopCard,
                onUndo = viewModel::undoLastSwipe,
                onRestoreItem = viewModel::restoreFromTrash,
                onRestoreAll = viewModel::restoreAllTrash,
                onResetKeptHistory = viewModel::resetKeptHistory,
                buildTrashIntentSender = viewModel::buildTrashIntentSender,
                onExecuteLegacyDelete = viewModel::executeLegacyDelete,
                onTrashCompleted = { viewModel.onTrashCompleted() },
                onClearBanner = viewModel::clearStatusBanner
            )
        }
    }

    private fun requiredMediaPermissions(): Array<String> {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO
            )
            else -> arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE
            )
        }
    }

    private fun checkMediaPermission(): Boolean {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
                hasGranted(Manifest.permission.READ_MEDIA_IMAGES) ||
                    hasGranted(Manifest.permission.READ_MEDIA_VIDEO) ||
                    hasGranted(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                hasGranted(Manifest.permission.READ_MEDIA_IMAGES) &&
                    hasGranted(Manifest.permission.READ_MEDIA_VIDEO)
            }
            else -> {
                hasGranted(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }
    }

    private fun hasGranted(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
    }
}
