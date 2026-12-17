package com.nefviewer.android.importer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class ImportTimeSelectionTest {

    private val zone: ZoneId = ZoneId.of("Asia/Shanghai")

    private fun timestamp(day: Int, hour: Int, minute: Int, second: Int = 0): Long =
        LocalDateTime.of(2026, 12, day, hour, minute, second)
            .atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `按拍摄日期分组并选择整天`() {
        val timestamps = listOf(
            timestamp(15, 23, 59),
            timestamp(16, 8, 0),
            timestamp(16, 18, 30),
            null,
            timestamp(14, 9, 0),
        )

        assertEquals(
            listOf(
                ShootingDateGroup(LocalDate.of(2026, 12, 16), 2),
                ShootingDateGroup(LocalDate.of(2026, 12, 15), 1),
                ShootingDateGroup(LocalDate.of(2026, 12, 14), 1),
                ShootingDateGroup(null, 1),
            ),
            ImportTimeSelection.groups(timestamps, zone),
        )
        assertEquals(
            setOf(1, 2),
            ImportTimeSelection.matchingIndices(
                timestamps, setOf(LocalDate.of(2026, 12, 16)), false, 0, 1439, zone,
            ),
        )
    }

    @Test
    fun `时间范围包含起止分钟`() {
        val timestamps = listOf(
            timestamp(16, 9, 29, 59),
            timestamp(16, 9, 30),
            timestamp(16, 10, 30, 59),
            timestamp(16, 10, 31),
            null,
        )
        val dates = setOf(LocalDate.of(2026, 12, 16))

        assertEquals(
            setOf(1, 2, 4),
            ImportTimeSelection.matchingIndices(timestamps, dates, true, 9 * 60 + 30, 10 * 60 + 30, zone),
        )
        assertEquals(
            setOf(1, 2),
            ImportTimeSelection.matchingIndices(timestamps, dates, false, 9 * 60 + 30, 10 * 60 + 30, zone),
        )
    }

    @Test
    fun `时间解析并拒绝倒置范围`() {
        assertEquals(0, ImportTimeSelection.parseMinute("00:00"))
        assertEquals(545, ImportTimeSelection.parseMinute("9:05"))
        assertEquals(964, ImportTimeSelection.parseMinute("16：04"))
        assertEquals(1439, ImportTimeSelection.parseMinute("23:59"))
        assertNull(ImportTimeSelection.parseMinute("24:00"))
        assertNull(ImportTimeSelection.parseMinute("12:60"))

        assertEquals(
            emptySet<Int>(),
            ImportTimeSelection.matchingIndices(
                listOf(timestamp(16, 12, 0)),
                setOf(LocalDate.of(2026, 12, 16)),
                false,
                13 * 60,
                12 * 60,
                zone,
            ),
        )
    }
}
