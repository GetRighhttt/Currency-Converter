package com.example.currencyconverterapp.domain.util

import kotlinx.coroutines.CoroutineDispatcher

/**
 * Lets the converter use injected coroutine dispatchers in the app and in tests.
 *
 * @author Stefan Bayne
 * @since 2022-10-26
 */
interface DispatcherProvider {
    val mainCD: CoroutineDispatcher
    val ioCD: CoroutineDispatcher
    val defaultCD: CoroutineDispatcher
    val unconfinedCD: CoroutineDispatcher
}