package com.dayvault.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class SavedTimeFormatterTest {
    @Test
    fun formatsEpochMillisAsYearMonthDayAndMinute() {
        val timestamp = Instant.parse("2026-04-26T03:37:00Z").toEpochMilli()

        val formatted = formatSavedTime(timestamp, ZoneId.of("Asia/Shanghai"))

        assertEquals("2026-04-26 11:37", formatted)
    }
}
