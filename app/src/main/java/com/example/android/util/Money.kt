package com.example.android.util

import java.text.NumberFormat
import java.util.Locale

/**
 * Helpers for converting between the cent-based [Long] storage format used in
 * the database and human-readable Rand strings shown in the UI.
 */
object Money {

    private val zaLocale: Locale = Locale.forLanguageTag("en-ZA")

    /** "R 1 234.50" style formatting from a cent amount. */
    fun format(cents: Long): String {
        val formatter = NumberFormat.getNumberInstance(zaLocale).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        return "R " + formatter.format(cents / 100.0)
    }

    /** Cent amount as a plain rand [Float], handy for chart axes. */
    fun toRand(cents: Long): Float = cents / 100.0f
}
