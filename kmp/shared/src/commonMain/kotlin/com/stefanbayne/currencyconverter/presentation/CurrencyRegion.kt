package com.stefanbayne.currencyconverter.presentation

import com.stefanbayne.currencyconverter.presentation.model.CurrencyOption

data class RegionalCurrency(val destination: String, val currency: CurrencyOption)

/**
 * Groups the supported currencies into regions for the home map.
 *
 * @author Stefan Bayne
 * @since 2026-12-10
 */
enum class CurrencyRegion(longitude: Double, latitude: Double, vararg destinations: Pair<String, String>) {
    NORTH_AMERICA(-101.0, 43.0, "CAD" to "Canada", "MXN" to "Mexico", "USD" to "United States"),
    SOUTH_AMERICA(-58.0, -15.0, "BRL" to "Brazil"),
    EUROPE(
        19.0, 54.0,
        "CZK" to "Czechia", "DKK" to "Denmark", "EUR" to "Euro area", "HUF" to "Hungary",
        "ISK" to "Iceland", "NOK" to "Norway", "PLN" to "Poland", "RON" to "Romania",
        "RUB" to "Russia", "SEK" to "Sweden", "CHF" to "Switzerland", "GBP" to "United Kingdom",
    ),
    AFRICA(17.0, 1.0, "ZAR" to "South Africa"),
    ASIA(
        92.0, 40.0,
        "CNY" to "China", "HKD" to "Hong Kong", "INR" to "India", "IDR" to "Indonesia",
        "ILS" to "Israel", "JPY" to "Japan", "MYR" to "Malaysia", "PHP" to "Philippines",
        "SGD" to "Singapore", "KRW" to "South Korea", "THB" to "Thailand", "TRY" to "Türkiye",
    ),
    OCEANIA(142.0, -25.0, "AUD" to "Australia", "NZD" to "New Zealand");

    val mapX = 0.035 + 0.93 * (longitude + 180) / 360
    val mapY = 0.04 + 0.90 * (85 - latitude) / 145

    val currencies = destinations.map { (code, destination) ->
        RegionalCurrency(destination, currencyOptions.first { it.code == code })
    }
}
