package com.stefanbayne.currencyconverter.domain

/**
 * An amount field after validation against the user's number separators.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
sealed interface AmountInput {
    data class Valid(val value: Double) : AmountInput
    data object Missing : AmountInput
    data object Invalid : AmountInput
}
