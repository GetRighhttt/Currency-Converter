package com.stefanbayne.currencyconverter.presentation.model

/**
 * Gives each renderer the information needed to present a conversion request.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
sealed interface ConversionUiResult {
    data object Idle : ConversionUiResult
    data object Loading : ConversionUiResult
    data class Success(
        val amount: Double,
        val fromCode: String,
        val convertedAmount: Double,
        val toCode: String,
        val rateDate: String?,
        val isSavedRate: Boolean = false,
    ) : ConversionUiResult
    data class Failure(val reason: ConversionUiError) : ConversionUiResult
}
