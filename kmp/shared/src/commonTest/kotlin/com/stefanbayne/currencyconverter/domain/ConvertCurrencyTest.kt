package com.stefanbayne.currencyconverter.domain

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Covers the original converter's locale-sensitive input rules and conversion behavior.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
class ConvertCurrencyTest {
    private val offlineConverter = ConvertCurrency { _, _ -> error("Expected no rate request") }

    @Test
    fun acceptsLocalizedDigitsAndDecimalSeparators() {
        assertEquals(AmountInput.Valid(10.5), offlineConverter.parseAmount("10,5", ',', '.'))
        assertEquals(AmountInput.Valid(10.5), offlineConverter.parseAmount("١٠٫٥", '٫', '٬'))
        assertEquals(AmountInput.Valid(10.5), offlineConverter.parseAmount("10.5", '٫', '٬'))
        assertEquals(AmountInput.Valid(0.0), offlineConverter.parseAmount(" 0 ", '.', ','))
    }

    @Test
    fun distinguishesMissingInputFromUnsupportedNotation() {
        assertEquals(AmountInput.Missing, offlineConverter.parseAmount("  "))
        assertEquals(AmountInput.Invalid, offlineConverter.parseAmount("1.000", ',', '.'))
        assertEquals(AmountInput.Invalid, offlineConverter.parseAmount("-5"))
        assertEquals(AmountInput.Invalid, offlineConverter.parseAmount("1e3"))
        assertEquals(AmountInput.Invalid, offlineConverter.parseAmount("9".repeat(400)))
    }

    @Test
    fun sameCurrencyKeepsTheAmountAndSkipsTheRateLookup() = runTest {
        assertEquals(
            ConversionOutcome.Success(3.5, "CAD", 3.5, "CAD", rateDate = null),
            offlineConverter.convert(3.5, "CAD", "CAD"),
        )
    }

    @Test
    fun appliesPairRateAndKeepsItsReferenceDate() = runTest {
        val converter = ConvertCurrency { from, to ->
            assertEquals("CAD", from)
            assertEquals("USD", to)
            RateLookup.Found(0.75, "2026-12-04")
        }

        assertEquals(
            ConversionOutcome.Success(6.5, "CAD", 4.875, "USD", "2026-12-04"),
            converter.convert(6.5, "CAD", "USD"),
        )
    }

    @Test
    fun rejectsUnrepresentableConvertedAmounts() = runTest {
        val converter = ConvertCurrency { _, _ -> RateLookup.Found(2.0, "2026-12-04") }

        assertEquals(
            ConversionOutcome.Failure(RateFailure.UNAVAILABLE),
            converter.convert(Double.MAX_VALUE, "CAD", "USD"),
        )
    }
}
