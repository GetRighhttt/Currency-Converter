package com.stefanbayne.currencyconverter.data

import io.ktor.client.HttpClient
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.url
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.appendPathSegments
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json

/**
 * Fetches a single Frankfurter reference rate over HTTPS and decodes the response record.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
internal class FrankfurterRateApi(private val client: HttpClient) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun getLatestRate(base: String, quote: String): FrankfurterRateResponse {
        val response = client.get("https://api.frankfurter.dev/v2/rate") {
            url { appendPathSegments(base, quote, encodeSlash = true) }
            accept(ContentType.Application.Json)
        }
        return when {
            response.status == HttpStatusCode.TooManyRequests -> FrankfurterRateResponse.Throttled
            response.status.isSuccess() -> FrankfurterRateResponse.Found(
                json.decodeFromString<FrankfurterRateRecord>(response.bodyAsText())
            )
            else -> FrankfurterRateResponse.Unavailable
        }
    }

    suspend fun getHistory(base: String, quote: String, firstDate: String, lastDate: String): List<FrankfurterRateRecord> {
        val response = client.get("https://api.frankfurter.dev/v2/rates") {
            parameter("base", base)
            parameter("quotes", quote)
            parameter("from", firstDate)
            parameter("to", lastDate)
            accept(ContentType.Application.Json)
        }
        if (!response.status.isSuccess()) return emptyList()
        return json.decodeFromString<List<FrankfurterRateRecord>>(response.bodyAsText())
    }
}
