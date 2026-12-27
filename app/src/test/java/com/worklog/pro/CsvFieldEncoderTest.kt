package com.worklog.pro

import org.junit.Assert.assertEquals
import org.junit.Test

class CsvFieldEncoderTest {
    @Test
    fun quotesOrdinaryValuesAndEscapesQuotes() {
        assertEquals("\\\"normal\\\"", CsvFieldEncoder.encode("normal"))
        assertEquals("\\\"say \\\"\\\"hello\\\"\\\"\\\"", CsvFieldEncoder.encode("say \\\"hello\\\""))
    }

    @Test
    fun neutralizesSpreadsheetFormulaPrefixes() {
        listOf("=1+1", "+SUM(A1:A2)", "-2+3", "@SUM(A1)", "\\t=1+1", "\\n=1+1", "  =1+1").forEach {
            assertEquals("\\\"'" + it + "\\\"", CsvFieldEncoder.encode(it))
        }
    }

    @Test
    fun preservesSafeValuesAndOriginalContent() {
        assertEquals("\\\"2026-12-27\\\"", CsvFieldEncoder.encode("2026-12-27"))
        assertEquals("\\\"\\\"", CsvFieldEncoder.encode(""))
        assertEquals("\\\"  ordinary text\\\"", CsvFieldEncoder.encode("  ordinary text"))
    }
}