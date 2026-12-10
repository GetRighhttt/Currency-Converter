package com.stefanbayne.currencyconverter.domain

/**
 * The usable reference rate for a pair, or the reason the lookup failed.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
sealed interface RateLookup {
    data class Found(val rate: Double, val date: String, val isSavedRate: Boolean = false) : RateLookup
    data class Failed(val reason: RateFailure) : RateLookup
}
