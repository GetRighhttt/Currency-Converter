package com.stefanbayne.currencyconverter.presentation.model

/**
 * Holds the converter inputs and output. The rate request count changes only for
 * conversions that contact the rate service, so renderers can play one turn per request.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
data class ConverterUiState(
    val amount: String = "",
    val fromCode: String = "CAD",
    val toCode: String = "USD",
    val amountError: AmountUiError? = null,
    val result: ConversionUiResult = ConversionUiResult.Idle,
    val rateRequestCount: Long = 0,
    val offlineSave: OfflineSave? = null,
)

data class OfflineSave(val localCode: String, val homeCode: String, val isSaving: Boolean)
