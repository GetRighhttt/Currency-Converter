package com.stefanbayne.currencyconverter.domain

/**
 * Returns the latest published reference rate for a pair of currency codes.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
fun interface ExchangeRateRepository {
    suspend fun getRate(from: String, to: String): RateLookup
}
