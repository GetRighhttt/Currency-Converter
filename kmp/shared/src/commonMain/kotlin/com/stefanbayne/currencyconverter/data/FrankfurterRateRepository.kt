package com.stefanbayne.currencyconverter.data

import com.stefanbayne.currencyconverter.domain.ExchangeRateRepository
import com.stefanbayne.currencyconverter.domain.RateFailure
import com.stefanbayne.currencyconverter.domain.RateLookup
import io.ktor.client.HttpClient
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException

/**
 * Validates the provider's pair, date format, and rate before returning a domain result.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
class FrankfurterRateRepository(client: HttpClient) : ExchangeRateRepository {
    private val api = FrankfurterRateApi(client)
    private val referenceDateFormat = Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}")

    override suspend fun getRate(from: String, to: String): RateLookup {
        val response = try {
            api.getLatestRate(from, to)
        } catch (_: IOException) {
            return RateLookup.Failed(RateFailure.CONNECTION)
        } catch (_: SerializationException) {
            return RateLookup.Failed(RateFailure.UNAVAILABLE)
        }

        val record = when (response) {
            is FrankfurterRateResponse.Found -> response.record
            FrankfurterRateResponse.Throttled -> return RateLookup.Failed(RateFailure.RATE_LIMITED)
            FrankfurterRateResponse.Unavailable -> return RateLookup.Failed(RateFailure.UNAVAILABLE)
        }

        if (
            record.base != from || record.quote != to ||
            !record.rate.isFinite() || record.rate <= 0 || !referenceDateFormat.matches(record.date)
        ) {
            return RateLookup.Failed(RateFailure.UNAVAILABLE)
        }
        return RateLookup.Found(record.rate, record.date)
    }
}
