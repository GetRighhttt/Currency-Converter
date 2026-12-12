package com.stefanbayne.currencyconverter.data

import com.stefanbayne.currencyconverter.domain.RateHistoryPoint
import com.stefanbayne.currencyconverter.presentation.RateHistoryViewModel
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FrankfurterRateHistoryTest {
    @Test
    fun savesOnlyTheRequestedPairAndRestoresItsHistoryAfterAnOfflineRestart() = runTest {
        val storage = mutableMapOf<String, String>()
        val preferences = ConverterPreferences(storage::get) { key, value -> storage[key] = value }
        val client = HttpClient(MockEngine { request ->
            assertEquals("/v2/rates", request.url.encodedPath)
            assertEquals("EUR", request.url.parameters["base"])
            assertEquals("CAD", request.url.parameters["quotes"])
            assertEquals("2026-11-11", request.url.parameters["from"])
            assertEquals("2026-12-10", request.url.parameters["to"])
            respond(
                """
                [
                  {"date":"2026-12-10","base":"EUR","quote":"CAD","rate":1.65},
                  {"date":"2026-12-09","base":"CAD","quote":"EUR","rate":0.7},
                  {"date":"2026-12-08","base":"EUR","quote":"CAD","rate":1.50},
                  {"date":"2026-12-07","base":"EUR","quote":"CAD","rate":0},
                  {"date":"2026-11-10","base":"EUR","quote":"CAD","rate":1.55},
                  {"date":"2026-12-08","base":"EUR","quote":"CAD","rate":1.60}
                ]
                """.trimIndent()
            )
        })
        val points = listOf(RateHistoryPoint("2026-12-08", 1.50), RateHistoryPoint("2026-12-10", 1.65))
        client.use {
            val repository = FrankfurterRateRepository(it, preferences)
            assertEquals(points, repository.getHistory("EUR", "CAD", "2026-11-11", "2026-12-10"))
            assertTrue(repository.savedHistory("CAD", "EUR").isEmpty())
        }

        HttpClient(MockEngine { throw IOException("Offline") }).use { offlineClient ->
            val reopened = ConverterPreferences(storage::get) { key, value -> storage[key] = value }
            val repository = FrankfurterRateRepository(offlineClient, reopened)
            val screen = RateHistoryViewModel(repository, this, "EUR", "CAD", "2026-11-11", "2026-12-10")

            assertEquals(points, screen.currentState.points)
            screen.refresh()
            val settled = screen.state.first { !it.isLoading }

            assertEquals(points, settled.points)
            assertEquals(0.10, checkNotNull(settled.change), 0.00001)
            assertTrue(settled.isSaved)
            assertTrue(settled.refreshFailed)
            assertFalse(settled.isLoading)
        }
    }
}
