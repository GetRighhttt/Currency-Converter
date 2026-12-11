package com.example.currencyconverterapp.presentation.model

import androidx.annotation.StringRes

/**
 * Holds the amount, currency pair, and conversion state rendered by the calculator.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
data class CurrencyUiState(
    val amount: String,
    val fromCurrencyCode: String,
    val toCurrencyCode: String,
    @StringRes val amountError: Int? = null,
    val result: ConversionResultUiState = ConversionResultUiState.Idle
)

sealed interface ConversionResultUiState {
    data object Idle : ConversionResultUiState
    data object Loading : ConversionResultUiState

    data class Success(
        val sourceAmount: Double,
        val sourceCurrencyCode: String,
        val convertedAmount: Double,
        val targetCurrencyCode: String
    ) : ConversionResultUiState

    data class Failure(@StringRes val message: Int) : ConversionResultUiState
}
