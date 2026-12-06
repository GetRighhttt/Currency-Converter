package com.stefanbayne.currencyconverter.data

/**
 * Records the provider response before the repository maps it to a domain result.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
internal sealed interface FrankfurterRateResponse {
    data class Found(val record: FrankfurterRateRecord) : FrankfurterRateResponse
    data object Throttled : FrankfurterRateResponse
    data object Unavailable : FrankfurterRateResponse
}
