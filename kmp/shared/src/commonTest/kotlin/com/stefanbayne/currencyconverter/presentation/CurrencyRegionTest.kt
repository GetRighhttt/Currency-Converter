package com.stefanbayne.currencyconverter.presentation

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * @author Stefan Bayne
 * @since 2026-12-10
 */
class CurrencyRegionTest {
    @Test
    fun everySupportedCurrencyAppearsInOneRegion() {
        val listed = CurrencyRegion.entries.flatMap { region -> region.currencies.map { it.currency.code } }

        assertEquals(currencyOptions.map { it.code }.sorted(), listed.sorted())
    }
}
