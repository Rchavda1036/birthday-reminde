package com.birthdayheadsup.app

import com.birthdayheadsup.app.data.model.AccentColor
import com.birthdayheadsup.app.ui.theme.AccentPalettes
import com.birthdayheadsup.app.ui.theme.darkColorsFor
import com.birthdayheadsup.app.ui.theme.lightColorsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccentColorTest {

    @Test
    fun `all accent colors have light and dark palettes and schemes`() {
        assertTrue(AccentColor.entries.size >= 6)
        AccentColor.entries.forEach { accent ->
            assertTrue(AccentPalettes.containsKey(accent))
            val light = lightColorsFor(accent)
            val dark = darkColorsFor(accent)
            assertEquals(AccentPalettes.getValue(accent).lightPrimary, light.primary)
            assertEquals(AccentPalettes.getValue(accent).darkPrimary, dark.primary)
        }
    }

    @Test
    fun `fromStorage falls back to default Ocean accent`() {
        assertEquals(AccentColor.OCEAN, AccentColor.fromStorage(null))
        assertEquals(AccentColor.OCEAN, AccentColor.fromStorage("UNKNOWN"))
        assertEquals(AccentColor.TEAL, AccentColor.fromStorage("teal"))
        assertEquals(AccentColor.ROSE, AccentColor.fromStorage("ROSE"))
    }
}
