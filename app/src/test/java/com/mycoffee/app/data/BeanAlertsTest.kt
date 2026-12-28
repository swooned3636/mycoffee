package com.mycoffee.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BeanAlertsTest {
    private val today = LocalDate.of(2026, 12, 28)
    private val bean = Bean(name = "Test", weightG = 250.0, roastDate = today.minusDays(20))

    @Test
    fun freshness() {
        assertEquals(emptyList<String>(), bean.alerts(0.0, today))
        assertEquals(emptyList<String>(), bean.copy(roastDate = today.minusDays(7)).alerts(0.0, today))
        assertTrue(bean.copy(roastDate = today.minusDays(6)).alerts(0.0, today).single().startsWith("Trop frais"))
        assertEquals(emptyList<String>(), bean.copy(roastDate = today.minusDays(45)).alerts(0.0, today))
        assertTrue(bean.copy(roastDate = today.minusDays(46)).alerts(0.0, today).single().startsWith("À finir"))
    }

    @Test
    fun stock() {
        assertEquals(listOf("Stock bas : 50 g"), bean.alerts(200.0, today))
        assertEquals(emptyList<String>(), bean.copy(targetDoseG = 15.0).alerts(200.0, today))
        assertEquals(listOf("Sac vide : à archiver"), bean.alerts(260.0, today))
        assertEquals(emptyList<String>(), bean.copy(weightG = null).alerts(200.0, today))
    }

    @Test
    fun closedBagsStaySilent() {
        assertEquals(emptyList<String>(), bean.copy(archived = true).alerts(260.0, today))
        assertEquals(emptyList<String>(), bean.copy(wishlist = true).alerts(260.0, today))
    }
}
