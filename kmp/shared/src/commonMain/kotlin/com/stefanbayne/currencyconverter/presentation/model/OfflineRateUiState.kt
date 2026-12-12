package com.stefanbayne.currencyconverter.presentation.model

data class OfflineRateUiState(
    val localCode: String,
    val homeCode: String,
    val rateDate: String?,
    val prices: List<OfflinePrice>,
    val isSaving: Boolean,
    val saveFailed: Boolean,
)

data class OfflinePrice(val localAmount: Int, val homeAmount: Double)
