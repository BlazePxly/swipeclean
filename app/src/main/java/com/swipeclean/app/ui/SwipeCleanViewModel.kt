package com.swipeclean.app.ui

import android.app.Application
import android.content.IntentSender
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.swipeclean.app.data.KeepPreferences
import com.swipeclean.app.data.MediaRepository
import com.swipeclean.app.model.MediaFilter
import com.swipeclean.app.model.MediaFormatters
import com.swipeclean.app.model.MediaItem
import com.swipeclean.app.model.MediaType
import com.swipeclean.app.model.MonthBucket
import com.swipeclean.app.model.SwipeDirection
import com.swipeclean.app.model.SwipeHistoryEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab {
    SWIPE,
    MONTHS,
    TRASH
}

data class SwipeCleanUiState(
    val isLoading: Boolean = false,
    val isDarkMode: Boolean = true,
    val activeTab: AppTab = AppTab.SWIPE,
    val filter: MediaFilter = MediaFilter.ALL,
    val selectedMonthKey: String? = null,
    val allMedia: List<MediaItem> = emptyList(),
    val keptIds: Set<Long> = emptySet(),
    val trashQueue: List<MediaItem> = emptyList(),
    val history: List<SwipeHistoryEntry> = emptyList(),
    val monthBuckets: List<MonthBucket> = emptyList(),
    val activeDeck: List<MediaItem> = emptyList(),
    val statusBanner: String? = null
) {
    val selectedMonthLabel: String
        get() = selectedMonthKey?.let { MediaFormatters.monthLabelFromKey(it) } ?: "Galeri"

    val trashTotalBytes: Long
        get() = trashQueue.sumOf { it.sizeBytes }

    val formattedTrashSize: String
        get() = MediaFormatters.formatSize(trashTotalBytes)

    val canUndo: Boolean
        get() = history.isNotEmpty()
}

class SwipeCleanViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MediaRepository(application)
    private val prefs = KeepPreferences(application)

    private val _uiState = MutableStateFlow(
        SwipeCleanUiState(
            isDarkMode = prefs.isDarkMode(),
            keptIds = prefs.getKeptIds()
        )
    )
    val uiState: StateFlow<SwipeCleanUiState> = _uiState.asStateFlow()

    fun loadGallery() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val loaded = repository.loadGalleryMedia()
            val kept = prefs.getKeptIds()
            _uiState.update { current ->
                recomputeDerivedState(
                    current.copy(
                        isLoading = false,
                        allMedia = loaded,
                        keptIds = kept
                    )
                )
            }
        }
    }

    fun toggleDarkMode() {
        val next = !_uiState.value.isDarkMode
        prefs.setDarkMode(next)
        _uiState.update { it.copy(isDarkMode = next) }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectMonth(monthKey: String) {
        _uiState.update { current ->
            recomputeDerivedState(
                current.copy(
                    selectedMonthKey = monthKey,
                    activeTab = AppTab.SWIPE
                )
            )
        }
    }

    fun setFilter(filter: MediaFilter) {
        _uiState.update { current ->
            recomputeDerivedState(current.copy(filter = filter))
        }
    }

    fun swipeTopCard(direction: SwipeDirection) {
        val item = _uiState.value.activeDeck.firstOrNull() ?: return
        _uiState.update { current ->
            val nextKept = current.keptIds.toMutableSet()
            val nextTrash = current.trashQueue.toMutableList()

            when (direction) {
                SwipeDirection.RIGHT_KEEP -> {
                    nextKept.add(item.id)
                    prefs.markKept(item.id)
                }
                SwipeDirection.LEFT_DELETE -> {
                    if (nextTrash.none { it.id == item.id }) {
                        nextTrash.add(item)
                    }
                }
            }

            recomputeDerivedState(
                current.copy(
                    keptIds = nextKept,
                    trashQueue = nextTrash,
                    history = current.history + SwipeHistoryEntry(item, direction)
                )
            )
        }
    }

    fun undoLastSwipe() {
        val last = _uiState.value.history.lastOrNull() ?: return
        _uiState.update { current ->
            val nextKept = current.keptIds.toMutableSet()
            val nextTrash = current.trashQueue.toMutableList()

            when (last.direction) {
                SwipeDirection.RIGHT_KEEP -> {
                    nextKept.remove(last.item.id)
                    prefs.unmarkKept(last.item.id)
                }
                SwipeDirection.LEFT_DELETE -> {
                    nextTrash.removeAll { it.id == last.item.id }
                }
            }

            recomputeDerivedState(
                current.copy(
                    selectedMonthKey = last.item.monthKey,
                    keptIds = nextKept,
                    trashQueue = nextTrash,
                    history = current.history.dropLast(1)
                )
            )
        }
    }

    fun restoreFromTrash(item: MediaItem) {
        _uiState.update { current ->
            val nextKept = current.keptIds.toMutableSet().apply { add(item.id) }
            prefs.markKept(item.id)
            recomputeDerivedState(
                current.copy(
                    keptIds = nextKept,
                    trashQueue = current.trashQueue.filterNot { it.id == item.id }
                )
            )
        }
    }

    fun restoreAllTrash() {
        _uiState.update { current ->
            val nextKept = current.keptIds.toMutableSet()
            current.trashQueue.forEach {
                nextKept.add(it.id)
                prefs.markKept(it.id)
            }
            recomputeDerivedState(
                current.copy(
                    keptIds = nextKept,
                    trashQueue = emptyList()
                )
            )
        }
    }

    fun resetKeptHistory() {
        prefs.clearKept()
        _uiState.update { current ->
            recomputeDerivedState(
                current.copy(
                    keptIds = emptySet(),
                    history = emptyList(),
                    statusBanner = "Riwayat keep direset"
                )
            )
        }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun buildTrashIntentSender(): IntentSender? {
        val uris = _uiState.value.trashQueue.map { it.contentUri }
        return repository.createTrashOrDeleteSender(uris)
    }

    fun executeLegacyDelete() {
        val uris = _uiState.value.trashQueue.map { it.contentUri }
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val count = repository.deleteLegacy(uris)
            onTrashCompleted(count)
        }
    }

    fun onTrashCompleted(removedCountOverride: Int? = null) {
        val removed = _uiState.value.trashQueue
        val removedIds = removed.map { it.id }.toSet()
        val freedSize = _uiState.value.formattedTrashSize
        val count = removedCountOverride ?: removed.size

        _uiState.update { current ->
            recomputeDerivedState(
                current.copy(
                    allMedia = current.allMedia.filterNot { it.id in removedIds },
                    trashQueue = emptyList(),
                    history = current.history.filterNot { it.item.id in removedIds },
                    activeTab = AppTab.SWIPE,
                    statusBanner = "$count item ($freedSize) dipindahkan ke Sampah"
                )
            )
        }
    }

    private fun recomputeDerivedState(state: SwipeCleanUiState): SwipeCleanUiState {
        val filteredAll = state.allMedia.filter { item ->
            when (state.filter) {
                MediaFilter.ALL -> true
                MediaFilter.PHOTO -> item.type == MediaType.PHOTO
                MediaFilter.VIDEO -> item.type == MediaType.VIDEO
            }
        }
        val trashIds = state.trashQueue.map { it.id }.toSet()
        val groupedByMonth = filteredAll.groupBy { it.monthKey }
        val sortedMonthKeys = groupedByMonth.keys.sortedDescending()

        val buckets = sortedMonthKeys.map { key ->
            val monthItems = groupedByMonth[key].orEmpty()
            val remaining = monthItems.filter { it.id !in state.keptIds && it.id !in trashIds }
            MonthBucket(
                monthKey = key,
                label = MediaFormatters.monthLabelFromKey(key),
                shortLabel = MediaFormatters.shortMonthLabelFromKey(key),
                totalCount = monthItems.size,
                remainingCount = remaining.size,
                remainingBytes = remaining.sumOf { it.sizeBytes },
                previewItem = remaining.firstOrNull() ?: monthItems.firstOrNull()
            )
        }

        val activeMonthKey = when {
            state.selectedMonthKey != null && state.selectedMonthKey in sortedMonthKeys -> state.selectedMonthKey
            else -> buckets.firstOrNull { it.remainingCount > 0 }?.monthKey ?: sortedMonthKeys.firstOrNull()
        }

        val deck = if (activeMonthKey != null) {
            groupedByMonth[activeMonthKey].orEmpty()
                .filter { it.id !in state.keptIds && it.id !in trashIds }
        } else {
            emptyList()
        }

        return state.copy(
            selectedMonthKey = activeMonthKey,
            monthBuckets = buckets,
            activeDeck = deck
        )
    }
}
