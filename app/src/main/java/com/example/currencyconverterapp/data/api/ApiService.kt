package com.example.currencyconverterapp.data.api

import com.example.currencyconverterapp.domain.model.CurrencyResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Defines the request for the latest exchange rates for a base currency.
 *
 * @author Stefan Bayne
 * @since 2022-10-25
 */
interface ApiService {

    @GET("latest")
    suspend fun getRates(
        @Query("base") base: String
    ): Response<CurrencyResponse>
}
