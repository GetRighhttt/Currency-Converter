package com.stefanbayne.currencyconverter.data

import com.stefanbayne.currencyconverter.domain.RateFailure
import com.stefanbayne.currencyconverter.domain.RateLookup
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * Verifies the Frankfurter request contract and how provider failures reach the converter.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
class FrankfurterRateRepositoryTest {
    @Test
    fun requestsTheSelectedPairWithoutSendingAnAmount() = runTest {
        val engine = MockEngine { request ->
            assertEquals("https://api.frankfurter.dev/v2/rate/CAD/USD", request.url.toString())
            respond("""{"date":"2026-12-04","base":"CAD","quote":"USD","rate":0.75,"extra":true}""")
        }

        assertEquals(RateLookup.Found(0.75, "2026-12-04"), lookup(engine))
    }

    @Test
    fun rejectsAResponseForADifferentPair() = runTest {
        val engine = MockEngine {
            respond("""{"date":"2026-12-04","base":"USD","quote":"CAD","rate":0.75}""")
        }

        assertEquals(RateLookup.Failed(RateFailure.UNAVAILABLE), lookup(engine))
    }

    @Test
    fun separatesUnavailableRatesFromConnectionFailures() = runTest {
        val unavailable = MockEngine { respond("{}", status = HttpStatusCode.ServiceUnavailable) }
        val malformed = MockEngine { respond("{}") }
        val connectionFailure = MockEngine { throw IOException("Connection failed") }

        assertEquals(RateLookup.Failed(RateFailure.UNAVAILABLE), lookup(unavailable))
        assertEquals(RateLookup.Failed(RateFailure.UNAVAILABLE), lookup(malformed))
        assertEquals(RateLookup.Failed(RateFailure.CONNECTION), lookup(connectionFailure))
    }

    @Test
    fun recognizesHttp429BeforeDecodingTheBody() = runTest {
        val throttled = MockEngine { respond("Slow down", status = HttpStatusCode.TooManyRequests) }

        assertEquals(RateLookup.Failed(RateFailure.RATE_LIMITED), lookup(throttled))
    }

    @Test
    fun letsCancellationPropagateToTheCaller() = runTest {
        val engine = MockEngine { throw CancellationException("Request was replaced") }

        assertFailsWith<CancellationException> { lookup(engine) }
    }

    private suspend fun lookup(engine: MockEngine): RateLookup {
        val client = io.ktor.client.HttpClient(engine)
        try {
            return FrankfurterRateRepository(client).getRate("CAD", "USD")
        } finally {
            client.close()
            engine.close()
        }
    }
}
