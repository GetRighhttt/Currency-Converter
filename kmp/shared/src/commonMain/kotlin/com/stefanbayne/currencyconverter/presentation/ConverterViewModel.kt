package com.stefanbayne.currencyconverter.presentation

import com.stefanbayne.currencyconverter.domain.AmountInput
import com.stefanbayne.currencyconverter.domain.ConversionOutcome
import com.stefanbayne.currencyconverter.domain.ConvertCurrency
import com.stefanbayne.currencyconverter.domain.PriceTagAmounts
import com.stefanbayne.currencyconverter.domain.RateFailure
import com.stefanbayne.currencyconverter.presentation.model.AmountUiError
import com.stefanbayne.currencyconverter.presentation.model.ConversionUiError
import com.stefanbayne.currencyconverter.presentation.model.ConversionUiResult
import com.stefanbayne.currencyconverter.presentation.model.ConverterUiState
import com.stefanbayne.currencyconverter.presentation.model.CurrencyOption
import com.stefanbayne.currencyconverter.presentation.model.OfflinePrice
import com.stefanbayne.currencyconverter.presentation.model.OfflineRateUiState
import com.stefanbayne.currencyconverter.presentation.model.OfflineSave
import com.stefanbayne.currencyconverter.presentation.model.ScannedPrice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

/**
 * Validates inputs, cancels obsolete requests and publishes the converter screen state.
 * Platform owners call its actions on the main thread and supply their own lifecycle scope.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
class ConverterViewModel(
    private val converter: ConvertCurrency,
    private val scope: CoroutineScope,
    private val decimalSeparator: String = ".",
    private val groupingSeparator: String = ",",
    lastPair: Pair<String, String>? = null,
    private val savePair: (String, String) -> Unit = { _, _ -> },
) {
    private val mutableState = MutableStateFlow(initialState(lastPair))
    val state: StateFlow<ConverterUiState> = mutableState.asStateFlow()
    val currentState: ConverterUiState get() = mutableState.value

    val currencies: List<CurrencyOption> get() = currencyOptions
    private val presetAmounts = listOf(5, 10, 20, 50, 100)
    val quickAmounts: List<String> = presetAmounts.map(Int::toString)
    private var request: Job? = null
    private var offlineRequest: Job? = null

    fun offlineRate(localCode: String): OfflineRateUiState? {
        val state = currentState
        val homeCode = state.fromCode
        if (localCode == homeCode || currencies.none { it.code == localCode }) return null
        val saved = converter.savedRate(localCode, homeCode)
        val save = state.offlineSave?.takeIf { it.localCode == localCode && it.homeCode == homeCode }
        return OfflineRateUiState(
            localCode = localCode,
            homeCode = homeCode,
            rateDate = saved?.date,
            prices = saved?.let { quote ->
                presetAmounts.mapNotNull { amount ->
                    val converted = amount * quote.rate
                    if (converted.isFinite()) OfflinePrice(amount, converted) else null
                }
            }.orEmpty(),
            isSaving = save?.isSaving == true,
            saveFailed = save?.isSaving == false && saved == null,
        )
    }

    fun saveForOffline(localCode: String) {
        val rate = offlineRate(localCode) ?: return
        if (rate.isSaving || rate.rateDate != null) return
        offlineRequest?.cancel()
        val saving = OfflineSave(localCode, rate.homeCode, isSaving = true)
        mutableState.value = currentState.copy(offlineSave = saving)
        offlineRequest = scope.launch {
            val saved = converter.downloadRate(localCode, rate.homeCode)
            ensureActive()
            mutableState.value = currentState.copy(
                offlineSave = if (saved == null) saving.copy(isSaving = false) else null,
            )
        }
    }

    private fun initialState(lastPair: Pair<String, String>?): ConverterUiState {
        if (lastPair != null && currencies.any { it.code == lastPair.first } &&
            currencies.any { it.code == lastPair.second }
        ) {
            return ConverterUiState(fromCode = lastPair.first, toCode = lastPair.second)
        }
        return ConverterUiState()
    }

    fun searchCurrencies(query: String): List<CurrencyOption> {
        val term = query.trim()
        return currencies.filter {
            it.code.contains(term, ignoreCase = true) || it.name.contains(term, ignoreCase = true)
        }
    }

    fun scannedPrices(lines: List<String>): List<ScannedPrice> =
        PriceTagAmounts.find(lines, currencies.map { it.code }.toSet()).map { candidate ->
            ScannedPrice(candidate.amount.replace(".", decimalSeparator), candidate.original, candidate.currencyCode)
        }

    fun canUseScannedPrice(amount: String): Boolean = parseAmount(amount) is AmountInput.Valid

    fun useScannedPrice(amount: String, fromCode: String, toCode: String): Boolean {
        if (!canUseScannedPrice(amount) ||
            currencies.none { it.code == fromCode } || currencies.none { it.code == toCode }
        ) return false
        val previous = currentState
        if (previous.fromCode != fromCode || previous.toCode != toCode) savePair(fromCode, toCode)
        updateInputs(previous.copy(amount = amount.trim(), fromCode = fromCode, toCode = toCode, amountError = null))
        return true
    }

    fun setAmount(amount: String) {
        val previous = currentState
        if (previous.amount == amount) return
        updateInputs(previous.copy(amount = amount, amountError = null))
    }

    fun selectFromCurrency(code: String) {
        val previous = currentState
        if (currencies.any { it.code == code }) selectCurrencies(code, previous.toCode)
    }

    fun selectToCurrency(code: String) {
        val previous = currentState
        if (currencies.any { it.code == code }) selectCurrencies(previous.fromCode, code)
    }

    fun swapCurrencies() {
        val previous = currentState
        selectCurrencies(previous.toCode, previous.fromCode)
    }

    private fun selectCurrencies(from: String, to: String) {
        val previous = currentState
        if (previous.fromCode == from && previous.toCode == to) return
        savePair(from, to)
        updateInputs(previous.copy(fromCode = from, toCode = to))
    }

    private fun updateInputs(next: ConverterUiState) {
        request?.cancel()
        mutableState.value = next.copy(result = ConversionUiResult.Idle)
    }

    fun convert() {
        request?.cancel()
        val previous = currentState
        when (val parsed = parseAmount(previous.amount)) {
            AmountInput.Missing -> showAmountError(previous, AmountUiError.MISSING)
            AmountInput.Invalid -> showAmountError(previous, AmountUiError.INVALID)
            is AmountInput.Valid -> convert(previous, parsed.value)
        }
    }

    private fun parseAmount(amount: String): AmountInput =
        converter.parseAmount(
            input = amount,
            decimalSeparator = decimalSeparator.singleOrNull() ?: '.',
            groupingSeparator = groupingSeparator.singleOrNull(),
        )

    private fun showAmountError(previous: ConverterUiState, error: AmountUiError) {
        mutableState.value = previous.copy(amountError = error, result = ConversionUiResult.Idle)
    }

    private fun convert(previous: ConverterUiState, amount: Double) {
        val needsRate = previous.fromCode != previous.toCode
        val pending = previous.copy(
            amountError = null,
            result = if (needsRate) ConversionUiResult.Loading else ConversionUiResult.Idle,
            rateRequestCount = previous.rateRequestCount + if (needsRate) 1 else 0,
        )
        mutableState.value = pending
        request = scope.launch {
            val minimumLoading = if (needsRate) {
                launch(start = CoroutineStart.UNDISPATCHED) { delay(1.seconds) }
            } else {
                null
            }
            val outcome = converter.convert(amount, pending.fromCode, pending.toCode)
            minimumLoading?.join()
            ensureActive()
            mutableState.value = currentState.copy(result = outcome.toUiResult())
        }
    }

    private fun ConversionOutcome.toUiResult(): ConversionUiResult = when (this) {
        is ConversionOutcome.Success -> ConversionUiResult.Success(
            amount = amount,
            fromCode = from,
            convertedAmount = convertedAmount,
            toCode = to,
            rateDate = rateDate,
            isSavedRate = isSavedRate,
        )
        is ConversionOutcome.Failure -> ConversionUiResult.Failure(
            when (reason) {
                RateFailure.CONNECTION -> ConversionUiError.CONNECTION
                RateFailure.RATE_LIMITED -> ConversionUiError.RATE_LIMITED
                RateFailure.UNAVAILABLE -> ConversionUiError.UNAVAILABLE
            },
        )
    }
}
