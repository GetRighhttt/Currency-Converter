package com.stefanbayne.currencyconverter.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngineConfig
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.plugins.HttpTimeout

/**
 * Creates the rate transport with a bounded request timeout. Closing the client also closes its engine.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
fun <T : HttpClientEngineConfig> createFrankfurterClient(engineFactory: HttpClientEngineFactory<T>): HttpClient =
    HttpClient(engineFactory) {
        followRedirects = false
        install(HttpTimeout) {
            requestTimeoutMillis = 10_000L
        }
    }
