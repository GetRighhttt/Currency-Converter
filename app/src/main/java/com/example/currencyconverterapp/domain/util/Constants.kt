package com.example.currencyconverterapp.domain.util

import com.example.currencyconverterapp.BuildConfig

/**
 * Reads the rate service URL and API key from the generated build configuration.
 *
 * @author Stefan Bayne
 * @since 2024-03-27
 */
object Constants {
    val API_KEY: String
        get() = BuildConfig.API_KEY

    val BASE_URL: String
        get() = BuildConfig.BASE_URL
}
