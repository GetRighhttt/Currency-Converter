package com.stefanbayne.currencyconverter.domain

/**
 * A conversion result. Same-currency results leave the reference date empty because no rate was fetched.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
sealed interface ConversionOutcome {
    data class Success(
        val amount: Double,
        val from: String,
        val convertedAmount: Double,
        val to: String,
        val rateDate: String?,
        val isSavedRate: Boolean = false,
    ) : ConversionOutcome

    data class Failure(val reason: RateFailure) : ConversionOutcome
}
