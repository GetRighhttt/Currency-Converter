package com.stefanbayne.currencyconverter.data

import com.stefanbayne.currencyconverter.domain.RateLookup
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * Stores the last selected pair and the most recent reference rate fetched for each pair.
 * Both platforms supply their app's preferences.
 *
 * @author Stefan Bayne
 * @since 2026-12-10
 */
class ConverterPreferences(
    private val read: (String) -> String?,
    private val write: (String, String) -> Unit,
) {
    fun lastPair(): Pair<String, String>? {
        val parts = read("last_pair")?.split('|') ?: return null
        if (parts.size != 2) return null
        return parts[0] to parts[1]
    }

    fun savePair(from: String, to: String) {
        write("last_pair", "$from|$to")
    }

    internal fun savedRate(from: String, to: String): RateLookup.Found? {
        val parts = read(rateKey(from, to))?.split('|') ?: return null
        if (parts.size != 2) return null
        val date = parts[0]
        val rate = parts[1].toDoubleOrNull() ?: return null
        if (!isValidReferenceRate(rate, date)) return null
        return RateLookup.Found(rate, date, isSavedRate = true)
    }

    internal fun saveRate(from: String, to: String, quote: RateLookup.Found) {
        val saved = savedRate(from, to)
        if (saved == null || quote.date >= saved.date) {
            write(rateKey(from, to), "${quote.date}|${quote.rate}")
        }
    }

    internal fun savedHistory(from: String, to: String): List<FrankfurterRateRecord> {
        val encoded = read(historyKey(from, to)) ?: return emptyList()
        return try {
            Json.decodeFromString<List<FrankfurterRateRecord>>(encoded)
        } catch (_: SerializationException) {
            emptyList()
        }
    }

    internal fun saveHistory(from: String, to: String, records: List<FrankfurterRateRecord>) {
        write(historyKey(from, to), Json.encodeToString(records))
    }

    private fun rateKey(from: String, to: String): String = "rate_${from}_$to"
    private fun historyKey(from: String, to: String): String = "history_${from}_$to"
}

private val referenceDateFormat = Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}")

internal fun isValidReferenceRate(rate: Double, date: String): Boolean =
    rate.isFinite() && rate > 0 && referenceDateFormat.matches(date)
