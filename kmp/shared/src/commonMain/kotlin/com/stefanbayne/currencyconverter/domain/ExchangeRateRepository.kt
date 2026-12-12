package com.stefanbayne.currencyconverter.domain

/**
 * Looks up a reference rate for a currency pair and reports the date of the rate it returns.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
fun interface ExchangeRateRepository {
    suspend fun getRate(from: String, to: String): RateLookup
    fun savedRate(from: String, to: String): RateLookup.Found? = null
}
