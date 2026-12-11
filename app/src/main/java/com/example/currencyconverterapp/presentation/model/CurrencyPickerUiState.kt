package com.example.currencyconverterapp.presentation.model

/**
 * Holds the search query and the currency choices shown by the picker.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
internal data class CurrencyPickerItem(
    val code: String,
    val name: String
)

internal data class CurrencyPickerUiState(
    val query: String,
    val items: List<CurrencyPickerItem>
)
