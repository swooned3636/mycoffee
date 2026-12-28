package com.mycoffee.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DialInTest {
    private val bean = Bean(name = "Test", targetDoseG = 18.0, targetYieldG = 36.0, targetTimeMinSec = 25, targetTimeMaxSec = 30)
    private val onTarget = Brew(doseG = 18.0, yieldG = 36.0, timeSec = 28)

    private fun advice(shot: Brew, bean: Bean? = this.bean) = shot.dialInAdvice(bean).orEmpty()

    @Test
    fun recipeComesBeforeGrind() {
        assertTrue(advice(onTarget.copy(doseG = 19.0, timeSec = 40)).startsWith("Dose"))
        assertTrue(advice(onTarget.copy(yieldG = 45.0, timeSec = 40)).startsWith("Rendement"))
    }

    @Test
    fun timeDrivesGrind() {
        assertTrue("plus fin" in advice(onTarget.copy(timeSec = 20)))
        assertTrue("plus gros" in advice(onTarget.copy(timeSec = 35)))
    }

    @Test
    fun tasteOnTargetTimeKeepsGrind() {
        assertTrue("allonge" in advice(onTarget.copy(acidity = 5, bitterness = 1)))
        assertTrue("raccourcis" in advice(onTarget.copy(acidity = 1, bitterness = 5)))
        assertTrue("plus fin" in advice(Brew(acidity = 5, bitterness = 1), bean = null))
    }

    @Test
    fun nothingToSay() {
        assertNull(onTarget.dialInAdvice(bean))
        assertNull(Brew().dialInAdvice(null))
        assertNull(Brew(waterG = 250.0, acidity = 5).dialInAdvice(null))
        assertEquals("Très bon shot : garde ces réglages.", onTarget.copy(rating = 9, timeSec = 20).dialInAdvice(bean))
    }
}
