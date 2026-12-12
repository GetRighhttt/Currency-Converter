package com.stefanbayne.currencyconverter.presentation

import com.stefanbayne.currencyconverter.data.ConverterPreferences
import com.stefanbayne.currencyconverter.data.FrankfurterRateRepository
import com.stefanbayne.currencyconverter.data.createFrankfurterClient
import com.stefanbayne.currencyconverter.domain.ConvertCurrency
import com.stefanbayne.currencyconverter.domain.RateHistoryRepository
import com.stefanbayne.currencyconverter.presentation.model.ConverterUiState
import io.ktor.client.engine.darwin.Darwin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import platform.Foundation.NSUserDefaults

/**
 * Creates the iOS converter on the main dispatcher and bridges its state to SwiftUI.
 * The SwiftUI screen owner closes it when the screen goes away.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
class IosConverter(decimalSeparator: String, groupingSeparator: String) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val client = createFrankfurterClient(Darwin)
    private val defaults = NSUserDefaults.standardUserDefaults
    private val preferences = ConverterPreferences(
        read = defaults::stringForKey,
        write = { key, value -> defaults.setObject(value, forKey = key) },
    )
    private val repository = FrankfurterRateRepository(client, preferences)

    val viewModel = ConverterViewModel(
        converter = ConvertCurrency(repository),
        scope = scope,
        decimalSeparator = decimalSeparator,
        groupingSeparator = groupingSeparator,
        lastPair = preferences.lastPair(),
        savePair = preferences::savePair,
    )

    fun observeState(onState: (ConverterUiState) -> Unit) {
        scope.launch { viewModel.state.collect { state -> onState(state) } }
    }

    fun rateHistory(fromCode: String, toCode: String, firstDate: String, lastDate: String) =
        IosRateHistory(repository, fromCode, toCode, firstDate, lastDate)

    fun close() {
        scope.cancel()
        client.close()
    }
}

class IosRateHistory internal constructor(
    repository: RateHistoryRepository,
    fromCode: String,
    toCode: String,
    firstDate: String,
    lastDate: String,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val viewModel = RateHistoryViewModel(repository, scope, fromCode, toCode, firstDate, lastDate)

    fun observeState(onState: (RateHistoryUiState) -> Unit) {
        scope.launch { viewModel.state.collect { state -> onState(state) } }
    }

    fun close() {
        scope.cancel()
    }
}
