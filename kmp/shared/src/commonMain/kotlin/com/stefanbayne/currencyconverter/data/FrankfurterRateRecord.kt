package com.stefanbayne.currencyconverter.data

import kotlinx.serialization.Serializable

/**
 * The JSON record returned by Frankfurter's single-pair endpoint.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
@Serializable
internal data class FrankfurterRateRecord(
    val date: String,
    val base: String,
    val quote: String,
    val rate: Double,
)
