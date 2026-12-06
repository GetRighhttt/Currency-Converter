package com.stefanbayne.currencyconverter.domain

/**
 * Distinguishes network failures, throttling, and unusable rates.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
enum class RateFailure {
    CONNECTION,
    RATE_LIMITED,
    UNAVAILABLE,
}
