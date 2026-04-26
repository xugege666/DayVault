package com.dayvault.ui

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val savedTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

internal fun formatSavedTime(
    epochMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault()
): String = Instant.ofEpochMilli(epochMillis)
    .atZone(zoneId)
    .format(savedTimeFormatter)
