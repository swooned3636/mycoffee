package com.mycoffee.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LabelParserTest {
    private val today = LocalDate.of(2026, 10, 9)

    private fun lines(vararg l: Pair<String, Int>) = l.map { OcrLine(it.first, it.second) }

    @Test
    fun frenchLabel() {
        val info = LabelParser.parse(
            lines(
                "LA FABRIQUE" to 40,
                "Torréfacteur artisanal · Lyon" to 14,
                "ETHIOPIE GUJI HAMBELA" to 60,
                "Région : Guji" to 14,
                "Producteur : Station de lavage Dimtu" to 14,
                "Altitude : 1 950 - 2 200 m" to 14,
                "Variété : Heirloom 74110" to 14,
                "Process : Nature" to 14,
                "Notes de dégustation :" to 14,
                "Fraise, bergamote, chocolat au lait" to 14,
                "Torréfié le 28/09/2026" to 12,
                "À consommer de préférence avant le 28/03/2027" to 10,
                "250 g" to 18,
            ),
            today,
        )
        assertEquals("Ethiopie Guji Hambela", info.name)
        assertEquals("La Fabrique", info.roaster)
        assertEquals("Éthiopie", info.country)
        assertEquals("Guji", info.region)
        assertEquals("Station de lavage Dimtu", info.producer)
        assertEquals(1950, info.altitudeM)
        assertEquals("Heirloom 74110", info.varietal)
        assertEquals("Nature", info.process)
        assertEquals("Fraise, bergamote, chocolat au lait", info.flavorNotes)
        assertEquals(LocalDate.of(2026, 9, 28), info.roastDate)
        assertEquals(250.0, info.weightG!!, 0.0)
        assertFalse(info.decaf)
    }

    @Test
    fun englishLabelWithoutKeys() {
        val info = LabelParser.parse(
            lines(
                "Kiambu AA" to 50,
                "SCARLETT COFFEE" to 30,
                "Kenya · Washed · SL28, SL34 · 1800 masl" to 14,
                "Blackcurrant, grapefruit, brown sugar" to 14,
                "Light roast — roasted 01.10.26" to 12,
                "Net weight 0.25 kg" to 12,
            ),
            today,
        )
        assertEquals("Kiambu AA", info.name)
        assertEquals("Scarlett Coffee", info.roaster)
        assertEquals("Kenya", info.country)
        assertEquals("Lavé", info.process)
        assertEquals("SL-28, SL-34", info.varietal)
        assertEquals(1800, info.altitudeM)
        assertEquals(RoastLevel.LIGHT, info.roastLevel)
        assertEquals(LocalDate.of(2026, 10, 1), info.roastDate)
        assertEquals(250.0, info.weightG!!, 0.0)
    }

    @Test
    fun noFalseCountryFromIndependent() {
        val info = LabelParser.parse(lines("Independent roasters" to 20, "Decaf Swiss Water" to 14), today)
        assertNull(info.country)
        assertTrue(info.decaf)
    }

    @Test
    fun compoundHeadersAndOcrSplitWords() {
        val info = LabelParser.parse(
            lines(
                "Gesha Village" to 40,
                "Pays · Région · Altitude" to 10,
                "Éthiopie • Bench Maji • 1900 m" to 14,
                "Producteur / ferme" to 10,
                "Gesha Village Estate" to 14,
                "Profil arom atique" to 10,
                "Jasmin, bergamote, pêche" to 14,
            ),
            today,
        )
        assertEquals("Éthiopie", info.country)
        assertEquals("Gesha Village Estate", info.producer)
        assertEquals("Jasmin, bergamote, pêche", info.flavorNotes)
        assertEquals(1900, info.altitudeM)
        assertEquals("Gesha Village", info.name)
    }

    @Test
    fun anaerobicBeatsNatural() {
        val info = LabelParser.parse(lines("Colombia El Paraiso" to 40, "Anaerobic natural · Pink Bourbon" to 14), today)
        assertEquals("Colombie", info.country)
        assertEquals("Anaérobie", info.process)
        assertEquals("Pink Bourbon", info.varietal)
    }
}
