package com.example.currencyconverterapp.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.currencyconverterapp.R
import com.example.currencyconverterapp.domain.model.Rates
import com.example.currencyconverterapp.domain.repository.Repository
import com.example.currencyconverterapp.domain.util.DispatcherProvider
import com.example.currencyconverterapp.domain.util.Resource
import com.example.currencyconverterapp.presentation.model.ConversionResultUiState
import com.example.currencyconverterapp.presentation.model.CurrencyUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.DecimalFormatSymbols
import java.util.Locale
import javax.inject.Inject

/**
 * Owns calculator inputs and rate requests. Editing the inputs cancels the active request.
 *
 * @author Stefan Bayne
 * @since 2022-10-26
 */
@HiltViewModel
class CurrencyViewModel @Inject constructor(
    private val repository: Repository,
    private val dispatchers: DispatcherProvider,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CurrencyUiState(
            amount = savedStateHandle[AMOUNT_KEY] ?: "",
            fromCurrencyCode = savedStateHandle[FROM_CURRENCY_KEY] ?: "CAD",
            toCurrencyCode = savedStateHandle[TO_CURRENCY_KEY] ?: "USD"
        )
    )
    val uiState = _uiState.asStateFlow()

    private var conversionJob: Job? = null

    fun setAmount(amount: String) {
        val state = _uiState.value
        if (amount == state.amount) return

        savedStateHandle[AMOUNT_KEY] = amount
        updateInputs(state.copy(amount = amount, amountError = null))
    }

    fun selectFromCurrency(code: String) {
        val state = _uiState.value
        selectCurrencies(code, state.toCurrencyCode)
    }

    fun selectToCurrency(code: String) {
        val state = _uiState.value
        selectCurrencies(state.fromCurrencyCode, code)
    }

    fun swapCurrencies() {
        val state = _uiState.value
        selectCurrencies(state.toCurrencyCode, state.fromCurrencyCode)
    }

    private fun selectCurrencies(from: String, to: String) {
        val state = _uiState.value
        if (from == state.fromCurrencyCode && to == state.toCurrencyCode) return

        savedStateHandle[FROM_CURRENCY_KEY] = from
        savedStateHandle[TO_CURRENCY_KEY] = to
        updateInputs(state.copy(fromCurrencyCode = from, toCurrencyCode = to))
    }

    private fun updateInputs(state: CurrencyUiState) {
        conversionJob?.cancel()
        _uiState.value = state.copy(result = ConversionResultUiState.Idle)
    }

    fun convert(locale: Locale) {
        conversionJob?.cancel()

        val state = _uiState.value
        val amount = parseAmount(state.amount, locale)
        if (amount == null) {
            val amountError = if (state.amount.isBlank()) {
                R.string.amount_required
            } else {
                R.string.amount_invalid
            }
            _uiState.value = state.copy(
                amountError = amountError,
                result = ConversionResultUiState.Idle
            )
            return
        }

        val from = state.fromCurrencyCode
        val to = state.toCurrencyCode
        if (from == to) {
            val result = ConversionResultUiState.Success(amount, from, amount, to)
            _uiState.value = state.copy(amountError = null, result = result)
            return
        }

        _uiState.value = state.copy(amountError = null, result = ConversionResultUiState.Loading)
        conversionJob = viewModelScope.launch(dispatchers.mainCD) {
            val result = try {
                requestConversion(amount, from, to)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                ConversionResultUiState.Failure(R.string.exchange_rates_unavailable)
            }

            currentCoroutineContext().ensureActive()
            _uiState.update { it.copy(result = result) }
        }
    }

    private fun parseAmount(input: String, locale: Locale): Double? {
        val symbols = DecimalFormatSymbols.getInstance(locale)
        val normalizedAmount = buildString {
            for (character in input.trim()) {
                val digit = Character.digit(character, 10)
                when {
                    digit >= 0 -> append(digit)
                    character == symbols.decimalSeparator -> append('.')
                    character == '.' && symbols.groupingSeparator != '.' -> append('.')
                    else -> return null
                }
            }
        }
        return normalizedAmount.toDoubleOrNull()?.takeIf(Double::isFinite)
    }

    private suspend fun requestConversion(
        amount: Double,
        from: String,
        to: String
    ): ConversionResultUiState {
        return when (val response = repository.getRates(from)) {
            is Resource.Error -> {
                val message = if (response.isConnectionFailure) {
                    R.string.exchange_connection_error
                } else {
                    R.string.exchange_rates_unavailable
                }
                ConversionResultUiState.Failure(message)
            }

            is Resource.Success -> {
                val rate = response.data?.rates?.let { getRateForCurrency(to, it)?.toDoubleOrNull() }
                val converted = rate?.let { amount * it }
                if (rate == null || rate < 0 || converted == null || !converted.isFinite()) {
                    ConversionResultUiState.Failure(R.string.exchange_rates_unavailable)
                } else {
                    ConversionResultUiState.Success(amount, from, converted, to)
                }
            }

            is Resource.Loading -> ConversionResultUiState.Failure(R.string.exchange_rates_unavailable)
        }
    }

    companion object {
        private const val AMOUNT_KEY = "amount"
        private const val FROM_CURRENCY_KEY = "fromCurrency"
        private const val TO_CURRENCY_KEY = "toCurrency"

        private fun getRateForCurrency(currency: String, rates: Rates) =
            when (currency) {
                "CAD" -> rates.cAD
                "HKD" -> rates.hKD
                "ISK" -> rates.iSK
                "EUR" -> rates.eUR
                "PHP" -> rates.pHP
                "DKK" -> rates.dKK
                "HUF" -> rates.hUF
                "CZK" -> rates.cZK
                "AUD" -> rates.aUD
                "RON" -> rates.rON
                "SEK" -> rates.sEK
                "IDR" -> rates.iDR
                "INR" -> rates.iNR
                "BRL" -> rates.bRL
                "RUB" -> rates.rUB
                "HRK" -> rates.hRK
                "JPY" -> rates.jPY
                "THB" -> rates.tHB
                "CHF" -> rates.cHF
                "SGD" -> rates.sGD
                "PLN" -> rates.pLN
                "BGN" -> rates.bGN
                "CNY" -> rates.cNY
                "NOK" -> rates.nOK
                "NZD" -> rates.nZD
                "ZAR" -> rates.zAR
                "USD" -> rates.uSD
                "MXN" -> rates.mXN
                "ILS" -> rates.iLS
                "GBP" -> rates.gBP
                "KRW" -> rates.kRW
                "MYR" -> rates.mYR
                "TRY" -> rates.tRY
                else -> null
            }
    }
}
