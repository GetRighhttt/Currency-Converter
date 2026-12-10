package com.stefanbayne.currencyconverter.presentation

import com.stefanbayne.currencyconverter.domain.ConvertCurrency
import com.stefanbayne.currencyconverter.domain.ExchangeRateRepository
import com.stefanbayne.currencyconverter.domain.RateLookup
import com.stefanbayne.currencyconverter.presentation.model.ConversionUiResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * Verifies request timing, cancellation, and state changes when the converter inputs change.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ConverterViewModelTest {
    @Test
    fun restoresThePairAndIdentifiesAConversionUsingASavedRate() = runTest {
        var lastPair: Pair<String, String>? = null
        val converter = ConvertCurrency { from, to ->
            assertEquals("EUR", from)
            assertEquals("CAD", to)
            RateLookup.Found(1.5, "2026-12-04", isSavedRate = true)
        }
        val firstLaunch = ConverterViewModel(converter, this, savePair = { from, to -> lastPair = Pair(from, to) })
        firstLaunch.selectToCurrency("EUR")
        firstLaunch.swapCurrencies()
        firstLaunch.setAmount("200")

        val reopened = ConverterViewModel(converter, this, lastPair = lastPair)
        assertEquals("EUR", reopened.currentState.fromCode)
        assertEquals("CAD", reopened.currentState.toCode)
        assertEquals("", reopened.currentState.amount)
        reopened.setAmount("10")
        reopened.convert()
        advanceUntilIdle()

        val result = assertIs<ConversionUiResult.Success>(reopened.currentState.result)
        assertEquals(15.0, result.convertedAmount)
        assertEquals("2026-12-04", result.rateDate)
        assertTrue(result.isSavedRate)
    }

    @Test
    fun editingAmountCancelsTheActiveRequest() = runTest {
        var requestCancelled = false
        val converter = ConvertCurrency(
            ExchangeRateRepository { _, _ ->
                try {
                    awaitCancellation()
                } finally {
                    requestCancelled = true
                }
            },
        )
        val viewModel = ConverterViewModel(converter, this)

        viewModel.setAmount("100")
        viewModel.convert()
        runCurrent()
        assertIs<ConversionUiResult.Loading>(viewModel.currentState.result)

        viewModel.setAmount("200")
        runCurrent()

        assertTrue(requestCancelled)
        assertEquals("200", viewModel.currentState.amount)
        assertIs<ConversionUiResult.Idle>(viewModel.currentState.result)
    }

    @Test
    fun searchesByNameOrCodeAndSwappingClearsACompletedResult() = runTest {
        val converter = ConvertCurrency(ExchangeRateRepository { _, _ -> RateLookup.Found(1.25, "2026-12-04") })
        val viewModel = ConverterViewModel(converter, this)

        assertEquals(listOf("CAD"), viewModel.searchCurrencies(" canadian ").map { it.code })
        assertEquals(listOf("USD"), viewModel.searchCurrencies("uSd").map { it.code })
        assertTrue(viewModel.searchCurrencies("unknown").isEmpty())

        viewModel.selectFromCurrency("EUR")
        viewModel.setAmount("10")
        viewModel.convert()
        advanceUntilIdle()
        assertIs<ConversionUiResult.Success>(viewModel.currentState.result)

        viewModel.swapCurrencies()

        assertEquals("USD", viewModel.currentState.fromCode)
        assertEquals("EUR", viewModel.currentState.toCode)
        assertEquals("10", viewModel.currentState.amount)
        assertIs<ConversionUiResult.Idle>(viewModel.currentState.result)
    }

    @Test
    fun onlyNetworkConversionsShowAtLeastOneSecondOfLoading() = runTest {
        var rateLookups = 0
        val converter = ConvertCurrency(
            ExchangeRateRepository { _, _ ->
                rateLookups++
                if (rateLookups == 2) delay(1_500)
                RateLookup.Found(1.25, "2026-12-04")
            }
        )
        val viewModel = ConverterViewModel(converter, this)

        viewModel.convert()
        assertEquals(0L, viewModel.currentState.rateRequestCount)

        viewModel.setAmount("10")
        viewModel.selectToCurrency("CAD")
        viewModel.convert()
        runCurrent()

        assertIs<ConversionUiResult.Success>(viewModel.currentState.result)
        assertEquals(0L, viewModel.currentState.rateRequestCount)
        assertEquals(0, rateLookups)

        viewModel.selectToCurrency("USD")
        viewModel.convert()
        runCurrent()
        assertEquals(1L, viewModel.currentState.rateRequestCount)
        assertEquals(1, rateLookups)

        advanceTimeBy(999)
        assertIs<ConversionUiResult.Loading>(viewModel.currentState.result)

        advanceTimeBy(1)
        runCurrent()
        assertIs<ConversionUiResult.Success>(viewModel.currentState.result)
        assertEquals(1L, viewModel.currentState.rateRequestCount)

        viewModel.convert()
        advanceTimeBy(1_499)
        assertIs<ConversionUiResult.Loading>(viewModel.currentState.result)
        assertEquals(2L, viewModel.currentState.rateRequestCount)

        advanceTimeBy(1)
        runCurrent()
        assertIs<ConversionUiResult.Success>(viewModel.currentState.result)
    }
}
