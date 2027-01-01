package com.mycoffee.app.ui

import com.mycoffee.app.data.Equipment
import com.mycoffee.app.data.EquipmentType
import com.mycoffee.app.data.RoastLevel
import com.mycoffee.app.ui.beans.BeanDraft
import com.mycoffee.app.ui.brews.BrewDraft
import com.mycoffee.app.ui.equipment.EquipmentDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class DraftTest {
    @Test
    fun brewDraftRoundTrip() {
        val original = BrewDraft(
            dateTime = 1_767_225_600_000L,
            beanId = 3L,
            grinderId = 1L,
            brewerId = 2L,
            basketId = 4L,
            waterId = 5L,
            grindSetting = "2.4",
            dose = "18,5",
            beverage = "38",
            temp = "93",
            pressure = "9",
            time = "28",
            preinfusion = "6",
            pressureProfile = "Flat 9 bar",
            tds = "8.92",
            aroma = 4,
            sweetness = 4,
            acidity = 3,
            bitterness = 2,
            body = 4,
            crema = 5,
            rating = 8,
            notes = "Très équilibré, finale chocolat",
            photos = listOf("a.jpg", "b.jpg"),
        )
        val encoded = encodeDraft(BrewDraft.serializer(), original)
        val decoded = decodeDraft(BrewDraft.serializer(), encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun beanDraftRoundTripWithLocalDate() {
        val original = BeanDraft(
            name = "Worka Chelbesa",
            roaster = "Belleville",
            country = "Éthiopie",
            region = "Gedeb",
            producer = "Station Worka",
            altitude = "2100",
            varietal = "Heirloom",
            process = "Lavé",
            roastLevel = RoastLevel.LIGHT,
            roastDate = LocalDate.of(2026, 12, 15),
            weight = "250",
            price = "16.50",
            decaf = false,
            flavorNotes = "Bergamote, pêche",
            notes = "À ouvrir à J+10",
            wishlist = true,
            photos = listOf("bag.jpg"),
            targetDose = "18",
            targetYield = "42",
            targetTimeMin = "26",
            targetTimeMax = "32",
            targetTemp = "94",
        )
        val encoded = encodeDraft(BeanDraft.serializer(), original)
        val decoded = decodeDraft(BeanDraft.serializer(), encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun equipmentDraftRoundTrip() {
        val original = EquipmentDraft(
            equipment = Equipment(
                id = 7L,
                type = EquipmentType.ESPRESSO_MACHINE,
                name = "Linea Micra",
                brand = "La Marzocco",
                notes = "Réglée à 93 °C",
                isDefault = true,
            ),
            temp = "93",
            pressure = "9",
        )
        val encoded = encodeDraft(EquipmentDraft.serializer(), original)
        val decoded = decodeDraft(EquipmentDraft.serializer(), encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun decodeIgnoresUnknownFieldsAndHandlesCorruptInput() {
        val decoded = decodeDraft(BeanDraft.serializer(), """{"name":"Test","oldField":123}""")
        assertEquals(BeanDraft(name = "Test"), decoded)
        assertNull(decodeDraft(BeanDraft.serializer(), "{invalid"))
        assertNull(decodeDraft(BeanDraft.serializer(), null))
    }

    @Test
    fun revertedDraftMatchesBaseline() {
        val baseline = BrewDraft(dateTime = 1_000L, dose = "18")
        val edited = baseline.copy(dose = "18.5")
        val reverted = edited.copy(dose = "18")
        assertNotEquals(baseline, edited)
        assertEquals(baseline, reverted)
    }
}
