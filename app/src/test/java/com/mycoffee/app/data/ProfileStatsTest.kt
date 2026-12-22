package com.mycoffee.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProfileStatsTest {
    private val tasting = { b: Brew -> listOf(b.aroma, b.body) }

    @Test
    fun averagesSkipMissingValues() {
        val stats = listOf(
            Brew(doseG = 18.0, yieldG = 36.0, timeSec = 28, rating = 8, aroma = 4, body = 0),
            Brew(doseG = 18.0, yieldG = 45.0, timeSec = 31, rating = 0),
            Brew(rating = 7, aroma = 3, body = 2),
        ).profileStats(tasting)

        assertEquals(3, stats.shots)
        assertEquals(7.5, stats.rating!!, 1e-9)
        assertEquals(2.25, stats.ratio!!, 1e-9)
        assertEquals(29.5, stats.timeSec!!, 1e-9)
        assertEquals(listOf(3.5, 1.0), stats.tasting)
        assertNull(stats.extraction)
    }

    @Test
    fun noShots() {
        val stats = emptyList<Brew>().profileStats(tasting)
        assertEquals(0, stats.shots)
        assertNull(stats.rating)
        assertNull(stats.tasting)
    }
}
