package com.stefanbayne.currencyconverter.data

import com.stefanbayne.currencyconverter.domain.ExchangeRateRepository
import com.stefanbayne.currencyconverter.domain.RateFailure
import com.stefanbayne.currencyconverter.domain.RateLookup
import io.ktor.client.HttpClient
import kotlinx.coroutines.ensureActive
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import kotlin.coroutines.coroutineContext

/**
 * Validates the provider's pair, date format, and rate before returning a domain result.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
class FrankfurterRateRepository(
    client: HttpClient,
    private val preferences: ConverterPreferences? = null,
) : ExchangeRateRepository {
    private val api = FrankfurterRateApi(client)

    override suspend fun getRate(from: String, to: String): RateLookup {
        val response = try {
            api.getLatestRate(from, to)
        } catch (_: IOException) {
            coroutineContext.ensureActive()
            return preferences?.savedRate(from, to) ?: RateLookup.Failed(RateFailure.CONNECTION)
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
            !isValidReferenceRate(record.rate, record.date)
        ) {
            return RateLookup.Failed(RateFailure.UNAVAILABLE)
        }
        coroutineContext.ensureActive()
        val quote = RateLookup.Found(record.rate, record.date)
        preferences?.saveRate(from, to, quote)
        return quote
    }
}
