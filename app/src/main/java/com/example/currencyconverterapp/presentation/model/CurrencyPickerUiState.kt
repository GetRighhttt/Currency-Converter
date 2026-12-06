package com.example.currencyconverterapp.presentation.model

internal data class CurrencyPickerItem(
    val code: String,
    val name: String
)

internal data class CurrencyPickerUiState(
    val query: String,
    val items: List<CurrencyPickerItem>
)
