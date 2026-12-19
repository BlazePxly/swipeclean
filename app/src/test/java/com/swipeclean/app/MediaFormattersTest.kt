package com.swipeclean.app

import com.swipeclean.app.model.MediaFormatters
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneOffset
import java.time.ZonedDateTime

class MediaFormattersTest {

    @Test
    fun monthKeyAndLabels_formatInIndonesian() {
        val decEpoch = ZonedDateTime.of(2026, 12, 18, 10, 0, 0, 0, ZoneOffset.UTC).toEpochSecond()
        val key = MediaFormatters.monthKeyFromEpochSeconds(decEpoch, ZoneOffset.UTC)

        assertEquals("2026-12", key)
        assertEquals("Desember 2026", MediaFormatters.monthLabelFromKey(key))
        assertEquals("Des 2026", MediaFormatters.shortMonthLabelFromKey(key))
    }

    @Test
    fun formatSize_handlesKbMbAndGb() {
        assertEquals("0 MB", MediaFormatters.formatSize(0L))
        assertEquals("512 KB", MediaFormatters.formatSize(512L * 1024L))
        assertEquals("4.5 MB", MediaFormatters.formatSize((4.5 * 1024 * 1024).toLong()))
        assertEquals("1.25 GB", MediaFormatters.formatSize((1.25 * 1024 * 1024 * 1024).toLong()))
    }

    @Test
    fun formatDuration_formatsMinutesAndHours() {
        assertEquals("0:28", MediaFormatters.formatDuration(28_000L))
        assertEquals("1:05", MediaFormatters.formatDuration(65_000L))
        assertEquals("1:02:03", MediaFormatters.formatDuration(3723_000L))
    }
}
