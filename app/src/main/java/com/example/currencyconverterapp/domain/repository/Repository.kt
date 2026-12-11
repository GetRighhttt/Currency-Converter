package com.example.currencyconverterapp.domain.repository

import com.example.currencyconverterapp.domain.model.CurrencyResponse
import com.example.currencyconverterapp.domain.util.Resource

/**
 * Looks up the latest rates for a base currency and returns the request outcome.
 *
 * @author Stefan Bayne
 * @since 2022-10-26
 */
interface Repository {
    suspend fun getRates(base: String) : Resource<CurrencyResponse>
}