package com.example.currencyconverterapp.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.example.currencyconverterapp.R
import com.example.currencyconverterapp.domain.model.CurrencyResponse
import com.example.currencyconverterapp.domain.repository.Repository
import com.example.currencyconverterapp.domain.util.DispatcherProvider
import com.example.currencyconverterapp.domain.util.Resource
import com.example.currencyconverterapp.presentation.model.ConversionResultUiState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.util.Locale
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

/**
 * Checks localized amount entry and confirms that a late rate response cannot replace a newer result.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CurrencyViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val dispatchers = object : DispatcherProvider {
        override val mainCD: CoroutineDispatcher = dispatcher
        override val ioCD: CoroutineDispatcher = dispatcher
        override val defaultCD: CoroutineDispatcher = dispatcher
        override val unconfinedCD: CoroutineDispatcher = dispatcher
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun editingAmountAndChangingCurrencyClearPreviousResults() {
        val viewModel = viewModel()
        viewModel.selectToCurrency("CAD")
        viewModel.setAmount("10")
        viewModel.convert(Locale.US)

        assertEquals(
            ConversionResultUiState.Success(10.0, "CAD", 10.0, "CAD"),
            viewModel.uiState.value.result
        )

        viewModel.setAmount("100")
        assertEquals(ConversionResultUiState.Idle, viewModel.uiState.value.result)

        viewModel.convert(Locale.US)
        viewModel.selectFromCurrency("EUR")
        assertEquals(ConversionResultUiState.Idle, viewModel.uiState.value.result)
        assertEquals("EUR", viewModel.uiState.value.fromCurrencyCode)
    }

    @Test
    fun invalidAmountSetsFieldErrorAndEditingClearsIt() {
        val viewModel = viewModel()
        viewModel.convert(Locale.US)

        assertEquals(R.string.amount_required, viewModel.uiState.value.amountError)
        assertEquals(ConversionResultUiState.Idle, viewModel.uiState.value.result)

        viewModel.setAmount("-5")
        viewModel.convert(Locale.US)
        assertEquals(R.string.amount_invalid, viewModel.uiState.value.amountError)

        viewModel.setAmount("5")
        assertNull(viewModel.uiState.value.amountError)
    }

    @Test
    fun acceptsLocalizedDecimalsAndRejectsAmbiguousGrouping() {
        val viewModel = viewModel()
        viewModel.selectToCurrency("CAD")
        viewModel.setAmount("10,5")
        viewModel.convert(Locale.GERMANY)

        assertEquals(
            ConversionResultUiState.Success(10.5, "CAD", 10.5, "CAD"),
            viewModel.uiState.value.result
        )

        viewModel.setAmount("1.000")
        viewModel.convert(Locale.GERMANY)
        assertEquals(R.string.amount_invalid, viewModel.uiState.value.amountError)

        viewModel.setAmount("١٠٫٥")
        viewModel.convert(Locale.forLanguageTag("ar-EG"))
        assertEquals(
            ConversionResultUiState.Success(10.5, "CAD", 10.5, "CAD"),
            viewModel.uiState.value.result
        )
    }

    @Test
    fun lateResponseCannotOverwriteNewConversion() = runTest(dispatcher) {
        lateinit var pendingRequest: Continuation<Resource<CurrencyResponse>>
        val viewModel = viewModel {
            suspendCoroutine { pendingRequest = it }
        }
        viewModel.setAmount("10")
        viewModel.convert(Locale.US)
        runCurrent()
        assertEquals(ConversionResultUiState.Loading, viewModel.uiState.value.result)

        viewModel.setAmount("100")
        assertEquals(ConversionResultUiState.Idle, viewModel.uiState.value.result)
        viewModel.selectToCurrency("CAD")
        viewModel.convert(Locale.US)

        pendingRequest.resume(Resource.Error("Obsolete request"))
        runCurrent()
        assertEquals(
            ConversionResultUiState.Success(100.0, "CAD", 100.0, "CAD"),
            viewModel.uiState.value.result
        )
    }

    private fun viewModel(
        request: suspend () -> Resource<CurrencyResponse> = { error("No rate request expected") }
    ): CurrencyViewModel {
        val repository = object : Repository {
            override suspend fun getRates(base: String): Resource<CurrencyResponse> = request()
        }
        return CurrencyViewModel(repository, dispatchers, SavedStateHandle())
    }
}
