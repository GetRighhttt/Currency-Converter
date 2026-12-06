package com.stefanbayne.currencyconverter.presentation

import com.stefanbayne.currencyconverter.data.FrankfurterRateRepository
import com.stefanbayne.currencyconverter.data.createFrankfurterClient
import com.stefanbayne.currencyconverter.domain.ConvertCurrency
import com.stefanbayne.currencyconverter.presentation.model.ConverterUiState
import io.ktor.client.engine.darwin.Darwin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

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

    val viewModel = ConverterViewModel(
        converter = ConvertCurrency(FrankfurterRateRepository(client)),
        scope = scope,
        decimalSeparator = decimalSeparator,
        groupingSeparator = groupingSeparator,
    )

    fun observeState(onState: (ConverterUiState) -> Unit) {
        scope.launch { viewModel.state.collect { state -> onState(state) } }
    }

    fun close() {
        scope.cancel()
        client.close()
    }
}
