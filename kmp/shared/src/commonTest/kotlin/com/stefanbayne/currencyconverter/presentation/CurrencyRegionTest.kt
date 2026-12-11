package com.stefanbayne.currencyconverter.presentation

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Checks that the region lists cover the entire picker catalog.
 *
 * @author Stefan Bayne
 * @since 2026-12-10
 */
class CurrencyRegionTest {
    @Test
    fun everySupportedCurrencyAppearsInOneRegion() {
        val listed = CurrencyRegion.entries.flatMap { region -> region.currencies.map { it.currency.code } }

        assertEquals(listed.distinct().sorted(), currencyOptions.map { it.code })
    }
}
