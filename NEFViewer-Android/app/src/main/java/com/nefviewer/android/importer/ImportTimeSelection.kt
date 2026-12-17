package com.nefviewer.android.importer

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class ShootingDateGroup(
    val date: LocalDate?,
    val count: Int,
)

object ImportTimeSelection {

    fun groups(
        timestamps: List<Long?>,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<ShootingDateGroup> {
        val grouped = timestamps.groupBy { timestamp ->
            timestamp?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
        }
        val known = grouped.filterKeys { it != null }
            .map { ShootingDateGroup(it.key, it.value.size) }
            .sortedByDescending { it.date }
        val unknown = grouped[null]?.let { listOf(ShootingDateGroup(null, it.size)) }.orEmpty()
        return known + unknown
    }

    fun matchingIndices(
        timestamps: List<Long?>,
        dates: Set<LocalDate>,
        includeUnknown: Boolean,
        startMinute: Int,
        endMinute: Int,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Set<Int> {
        if (startMinute !in 0..1439 || endMinute !in startMinute..1439) return emptySet()
        return timestamps.mapIndexedNotNull { index, timestamp ->
            if (timestamp == null) {
                if (includeUnknown) index else null
            } else {
                val dateTime = Instant.ofEpochMilli(timestamp).atZone(zone)
                val minute = dateTime.hour * 60 + dateTime.minute
                if (dateTime.toLocalDate() in dates && minute in startMinute..endMinute) index else null
            }
        }.toSet()
    }

    fun parseMinute(text: String): Int? {
        val match = Regex("(\\d{1,2})[:：](\\d{2})").matchEntire(text.trim()) ?: return null
        val hour = match.groupValues[1].toInt()
        val minute = match.groupValues[2].toInt()
        return if (hour in 0..23 && minute in 0..59) hour * 60 + minute else null
    }
}
