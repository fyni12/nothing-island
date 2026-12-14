package com.fyno.nothing_island.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomColorUtilsTest {

    @Test
    fun parsesAndFormatsHexColors() {
        assertEquals(0xFF0EA5E9.toInt(), CustomColorUtils.parseHexColor("#0EA5E9"))
        assertEquals(0xFF0EA5E9.toInt(), CustomColorUtils.parseHexColor("0ea5e9"))
        assertEquals("#0EA5E9", CustomColorUtils.argbToHex(0xFF0EA5E9.toInt()))
        assertNull(CustomColorUtils.parseHexColor("#123"))
        assertNull(CustomColorUtils.parseHexColor("#GGGGGG"))
    }

    @Test
    fun roundTripsHsvAndArgbAccurately() {
        val samples = listOf(
            0xFFD71921.toInt(),
            0xFF0EA5E9.toInt(),
            0xFF22C55E.toInt(),
            0xFF000000.toInt(),
            0xFFFFFFFF.toInt()
        )
        samples.forEach { original ->
            val (h, s, v) = CustomColorUtils.argbToHsv(original)
            val reconstructed = CustomColorUtils.hsvToArgb(h, s, v)
            assertEquals(original, reconstructed)
        }
    }

    @Test
    fun detectsLightAndDarkBackgroundsForAccessibleContrast() {
        assertFalse(CustomColorUtils.isLightColor(0xFF000000.toInt()))
        assertFalse(CustomColorUtils.isLightColor(0xFF0B1020.toInt()))
        assertTrue(CustomColorUtils.isLightColor(0xFFFFFFFF.toInt()))
        assertTrue(CustomColorUtils.isLightColor(0xFFF4F1EA.toInt()))

        assertEquals(0xFFF5F5F7.toInt(), CustomColorUtils.deriveOnColorArgb(0xFF000000.toInt()))
        assertEquals(0xFF0E0E10.toInt(), CustomColorUtils.deriveOnColorArgb(0xFFFFFFFF.toInt()))
    }
}
