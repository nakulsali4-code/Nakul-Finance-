package com.example

import com.example.util.FinanceDateUtils
import com.example.util.IndianCurrencyFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun indianCurrencyFormatting_usesLakhsCroresGrouping() {
        assertEquals("₹0", IndianCurrencyFormatter.formatPaise(0L))
        assertEquals("₹500", IndianCurrencyFormatter.formatPaise(50_000L))
        assertEquals("₹1,000", IndianCurrencyFormatter.formatPaise(100_000L))
        assertEquals("₹1,00,000", IndianCurrencyFormatter.formatPaise(10_000_000L))
        assertEquals("₹12,34,567.50", IndianCurrencyFormatter.formatPaise(123_456_750L))
        assertEquals("-₹1,00,000", IndianCurrencyFormatter.formatPaise(-10_000_000L))
    }

    @Test
    fun parseRupeesInput_convertsCorrectly() {
        assertEquals(10_000_000L, IndianCurrencyFormatter.parseRupeesInputToPaise("1,00,000"))
        assertEquals(25050L, IndianCurrencyFormatter.parseRupeesInputToPaise("250.50"))
        assertEquals(null, IndianCurrencyFormatter.parseRupeesInputToPaise("0"))
    }

    @Test
    fun previousMonth_wrapsYearCorrectly() {
        assertEquals(2025 to 12, FinanceDateUtils.previousMonth(2026, 1))
        assertEquals(2026 to 11, FinanceDateUtils.previousMonth(2026, 12))
    }
}
