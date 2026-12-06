package com.stefanbayne.currencyconverter.presentation.model

/**
 * Identifies the recovery message for a failed conversion request.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
enum class ConversionUiError {
    CONNECTION,
    RATE_LIMITED,
    UNAVAILABLE,
}
