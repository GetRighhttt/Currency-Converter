package com.stefanbayne.currencyconverter.presentation

import com.stefanbayne.currencyconverter.presentation.model.CurrencyOption

/**
 * Lists the currencies in the converter picker in code order.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
internal val currencyOptions = CurrencyRegion.entries
    .flatMap { region -> region.currencies.map { it.currency } }
    .sortedBy { it.code }
