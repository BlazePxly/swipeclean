package com.swipeclean.app.model

import android.net.Uri
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class MediaType {
    PHOTO,
    VIDEO
}

enum class MediaFilter(val label: String) {
    ALL("Semua"),
    PHOTO("Foto"),
    VIDEO("Video")
}

data class MediaItem(
    val id: Long,
    val contentUri: Uri,
    val displayName: String,
    val type: MediaType,
    val dateAddedSeconds: Long,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val durationMs: Long,
    val bucketName: String
) {
    /** Key in yyyy-MM format for reliable chronological sorting. */
    val monthKey: String
        get() = MediaFormatters.monthKeyFromEpochSeconds(dateAddedSeconds)

    /** Full display title, e.g. "Desember 2026". */
    val monthLabel: String
        get() = MediaFormatters.monthLabelFromKey(monthKey)

    /** Compact chip label, e.g. "Des 2026". */
    val shortMonthLabel: String
        get() = MediaFormatters.shortMonthLabelFromKey(monthKey)

    /** Compact card overlay date, e.g. "18 Des". */
    val shortDateLabel: String
        get() = MediaFormatters.shortDateFromEpochSeconds(dateAddedSeconds)

    val formattedSize: String
        get() = MediaFormatters.formatSize(sizeBytes)

    val compactSize: String
        get() = MediaFormatters.compactSize(sizeBytes)

    val formattedDuration: String
        get() = MediaFormatters.formatDuration(durationMs)

    val resolutionLabel: String
        get() = if (width > 0 && height > 0) "$width × $height" else "-"
}

data class MonthBucket(
    val monthKey: String,
    val label: String,
    val shortLabel: String,
    val totalCount: Int,
    val remainingCount: Int,
    val remainingBytes: Long,
    val previewItem: MediaItem?
) {
    val formattedRemainingSize: String
        get() = MediaFormatters.formatSize(remainingBytes)

    val progressFraction: Float
        get() = if (totalCount == 0) 1f else (totalCount - remainingCount).toFloat() / totalCount.toFloat()
}

enum class SwipeDirection {
    LEFT_DELETE,
    RIGHT_KEEP
}

data class SwipeHistoryEntry(
    val item: MediaItem,
    val direction: SwipeDirection
)

object MediaFormatters {
    private val idLocale = Locale("id", "ID")
    private val monthKeyFormatter = DateTimeFormatter.ofPattern("yyyy-MM", Locale.US)
    private val shortDateFormatter = DateTimeFormatter.ofPattern("d MMM", idLocale)

    private val fullMonths = mapOf(
        "01" to "Januari",
        "02" to "Februari",
        "03" to "Maret",
        "04" to "April",
        "05" to "Mei",
        "06" to "Juni",
        "07" to "Juli",
        "08" to "Agustus",
        "09" to "September",
        "10" to "Oktober",
        "11" to "November",
        "12" to "Desember"
    )

    private val shortMonths = mapOf(
        "01" to "Jan",
        "02" to "Feb",
        "03" to "Mar",
        "04" to "Apr",
        "05" to "Mei",
        "06" to "Jun",
        "07" to "Jul",
        "08" to "Agu",
        "09" to "Sep",
        "10" to "Okt",
        "11" to "Nov",
        "12" to "Des"
    )

    fun monthKeyFromEpochSeconds(
        epochSeconds: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val safeSeconds = if (epochSeconds > 0L) epochSeconds else 0L
        return Instant.ofEpochSecond(safeSeconds).atZone(zoneId).format(monthKeyFormatter)
    }

    fun monthLabelFromKey(monthKey: String): String {
        val parts = monthKey.split("-")
        if (parts.size != 2) return monthKey
        val monthName = fullMonths[parts[1]] ?: parts[1]
        return "$monthName ${parts[0]}"
    }

    fun shortMonthLabelFromKey(monthKey: String): String {
        val parts = monthKey.split("-")
        if (parts.size != 2) return monthKey
        val monthName = shortMonths[parts[1]] ?: parts[1]
        return "$monthName ${parts[0]}"
    }

    fun shortDateFromEpochSeconds(
        epochSeconds: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val safeSeconds = if (epochSeconds > 0L) epochSeconds else 0L
        return Instant.ofEpochSecond(safeSeconds).atZone(zoneId).format(shortDateFormatter)
    }

    fun formatSize(bytes: Long): String {
        if (bytes <= 0L) return "0 MB"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            else -> String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
        }
    }

    fun compactSize(bytes: Long): String {
        if (bytes <= 0L) return "0M"
        val mb = bytes / (1024.0 * 1024.0)
        return when {
            mb >= 1024.0 -> String.format(Locale.US, "%.1fG", mb / 1024.0)
            mb >= 1.0 -> String.format(Locale.US, "%.0fM", mb)
            else -> "<1M"
        }
    }

    fun formatDuration(durationMs: Long): String {
        if (durationMs <= 0L) return "0:00"
        val totalSeconds = durationMs / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }
}
