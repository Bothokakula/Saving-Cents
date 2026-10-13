package com.example.android.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyTest {

    @Test
    fun toRand_convertsCentsToRand() {
        assertEquals(1234.5f, Money.toRand(123_450), 0.001f)
        assertEquals(0f, Money.toRand(0), 0f)
    }

    @Test
    fun format_prefixesRandSymbolAndKeepsTwoDecimals() {
        val formatted = Money.format(123_450)
        assertTrue(formatted.startsWith("R "))
        // Separators depend on the device locale data, so compare digits only.
        assertEquals("123450", formatted.filter { it.isDigit() })
    }

    @Test
    fun format_showsZeroCentsExplicitly() {
        assertEquals("000", Money.format(0).filter { it.isDigit() })
    }
}
