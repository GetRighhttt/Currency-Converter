package com.stefanbayne.currencyconverter.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class PriceTagAmountsTest {
    private val codes = setOf("USD", "EUR", "CAD", "JPY")

    @Test
    fun readsExplicitCurrencyCodesAndNormalizesCommonPriceFormats() {
        val prices = PriceTagAmounts.find(
            listOf("USD 1,234.56", "€1.234,57", "€1\u202f234,58", "١٢,٩٩ EUR", "only ¥300"),
            codes,
        )

        assertEquals(
            listOf("1234.56" to "USD", "1234.57" to "EUR", "1234.58" to "EUR", "12.99" to "EUR", "300" to null),
            prices.map { it.amount to it.currencyCode },
        )
    }

    @Test
    fun keepsSaleAndRegularPricesAndOffersBothReadingsOfAnAmbiguousSeparator() {
        val prices = PriceTagAmounts.find(listOf("Was $12.99", "Now $8.49", "€1.234", "10.50% off", "SKU105"), codes)

        assertEquals(listOf("12.99", "8.49", "1.234", "1234"), prices.map { it.amount })
        assertEquals(listOf(null, null, "EUR", "EUR"), prices.map { it.currencyCode })
        assertEquals(listOf("Was $12.99", "Now $8.49"), prices.take(2).map { it.original })
    }
}
