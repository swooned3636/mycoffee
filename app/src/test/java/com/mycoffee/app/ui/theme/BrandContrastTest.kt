package com.mycoffee.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** Text must keep the WCAG AA contrast (4.5:1) on the surfaces it is drawn on, in both themes. */
class BrandContrastTest {
    private fun contrast(a: Color, b: Color): Float {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }

    @Test
    fun textIsReadableInBothThemes() {
        for ((theme, c) in mapOf("light" to LightBrand, "dark" to DarkBrand)) {
            val pairs = mapOf(
                "text on card" to (c.text to c.card),
                "text on background" to (c.text to c.background),
                "label on card" to (c.label to c.card),
                "label on background" to (c.label to c.background),
                "terracotta on card" to (c.terracotta to c.card),
                "terracotta on pill" to (c.terracotta to c.pill),
                "button text" to (c.onTerracotta to c.terracotta),
                "white on header" to (Color.White to c.header),
                "unselected tab on header" to (c.tabUnselected to c.header),
                "danger on card" to (c.danger to c.card),
            )
            pairs.forEach { (name, pair) ->
                val ratio = contrast(pair.first, pair.second)
                assertTrue("$theme: $name is $ratio", ratio >= 4.5f)
            }
        }
    }
}
