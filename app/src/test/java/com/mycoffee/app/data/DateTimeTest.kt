package com.mycoffee.app.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class DateTimeTest {
    private val shot = LocalDateTime.of(2026, 12, 28, 8, 5).toEpochMillis()

    @Test
    fun changingTheDateKeepsTheTime() {
        val moved = shot.toLocalDateTime().with(LocalDate.of(2026, 7, 14)).toEpochMillis()
        assertEquals("14 juil. 2026 · 08:05", moved.formatDateTime())
    }

    @Test
    fun changingTheTimeKeepsTheDate() {
        val moved = shot.toLocalDateTime().with(LocalTime.of(23, 59)).toEpochMillis()
        assertEquals("28 déc. 2026 · 23:59", moved.formatDateTime())
    }
}
