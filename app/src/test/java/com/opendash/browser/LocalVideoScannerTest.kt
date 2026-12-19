package com.opendash.browser

import com.opendash.browser.media.LocalVideoScanner
import org.junit.Assert.assertEquals
import org.junit.Test

class LocalVideoScannerTest {
    @Test
    fun formatsMinutesAndSeconds() {
        assertEquals("0:45", LocalVideoScanner.formatDuration(45_000L))
        assertEquals("12:03", LocalVideoScanner.formatDuration((12 * 60 + 3) * 1000L))
    }

    @Test
    fun formatsHoursMinutesAndSeconds() {
        assertEquals("1:05:09", LocalVideoScanner.formatDuration((3600 + 5 * 60 + 9) * 1000L))
    }

    @Test
    fun formatsMegabytesAndGigabytes() {
        assertEquals("128 MB", LocalVideoScanner.formatSize(128L * 1024 * 1024))
        assertEquals("1.5 GB", LocalVideoScanner.formatSize((1.5 * 1024 * 1024 * 1024).toLong()))
        assertEquals("", LocalVideoScanner.formatSize(0L))
    }
}
