package com.mycoffee.app.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

class ShotStatsTest {
    private fun shot(date: String, dose: Double?) =
        Brew(dateTime = LocalDate.parse(date).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(), doseG = dose)

    @Test
    fun monthlyUsageFillsGapsAndDropsOldShots() {
        val usage = listOf(shot("2026-09-30", 18.0), shot("2026-10-01", 18.0), shot("2026-12-31", 17.0), shot("2026-12-01", 18.0), shot("2026-12-02", null))
            .monthlyUsage(months = 3, now = YearMonth.of(2026, 12), zone = ZoneOffset.UTC)
        assertEquals(listOf(18.0, 0.0, 35.0), usage.map { it.second })
        assertEquals(YearMonth.of(2026, 10), usage.first().first)
    }

    @Test
    fun grindVsRatingKeepsNumericRatedShots() {
        val points = listOf(
            Brew(grindSetting = "12,5", rating = 8),
            Brew(grindSetting = "fin", rating = 7),
            Brew(grindSetting = "12", rating = 0),
        ).grindVsRating()
        assertEquals(listOf(12.5 to 8), points)
    }
}
