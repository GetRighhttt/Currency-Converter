package com.stefanbayne.currencyconverter.data

import com.stefanbayne.currencyconverter.domain.ExchangeRateRepository
import com.stefanbayne.currencyconverter.domain.RateFailure
import com.stefanbayne.currencyconverter.domain.RateHistoryPoint
import com.stefanbayne.currencyconverter.domain.RateHistoryRepository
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
) : ExchangeRateRepository, RateHistoryRepository {
    private val api = FrankfurterRateApi(client)

    override fun savedRate(from: String, to: String): RateLookup.Found? =
        preferences?.savedRate(from, to)

    override suspend fun getRate(from: String, to: String): RateLookup {
        val response = try {
            api.getLatestRate(from, to)
        } catch (_: IOException) {
            coroutineContext.ensureActive()
            return savedRate(from, to) ?: RateLookup.Failed(RateFailure.CONNECTION)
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

    override fun savedHistory(fromCode: String, toCode: String): List<RateHistoryPoint> =
        preferences?.savedHistory(fromCode, toCode).orEmpty().validHistory(fromCode, toCode).toPoints()

    override suspend fun getHistory(
        fromCode: String,
        toCode: String,
        firstDate: String,
        lastDate: String,
    ): List<RateHistoryPoint> {
        val response = try {
            api.getHistory(fromCode, toCode, firstDate, lastDate)
        } catch (_: IOException) {
            return emptyList()
        } catch (_: SerializationException) {
            return emptyList()
        }
        val history = response.validHistory(fromCode, toCode).filter { it.date in firstDate..lastDate }
        val latest = history.lastOrNull() ?: return emptyList()
        coroutineContext.ensureActive()
        val saved = savedHistory(fromCode, toCode)
        if (saved.lastOrNull()?.date?.let { it > latest.date } == true) return emptyList()

        preferences?.saveHistory(fromCode, toCode, history)
        return history.toPoints()
    }

    private fun List<FrankfurterRateRecord>.validHistory(from: String, to: String): List<FrankfurterRateRecord> =
        filter { it.base == from && it.quote == to && isValidReferenceRate(it.rate, it.date) }
            .distinctBy { it.date }
            .sortedBy { it.date }

    private fun List<FrankfurterRateRecord>.toPoints(): List<RateHistoryPoint> =
        map { RateHistoryPoint(it.date, it.rate) }
}
