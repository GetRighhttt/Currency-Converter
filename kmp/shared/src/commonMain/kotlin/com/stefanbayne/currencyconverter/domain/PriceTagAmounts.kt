package com.stefanbayne.currencyconverter.domain

/**
 * Retains a normalized price interpretation, its original OCR line, and any unambiguous currency.
 *
 * @author Stefan Bayne
 * @since 2026-12-11
 */
internal data class PriceTagAmount(val amount: String, val original: String, val currencyCode: String?)

/** Reads price candidates while preserving ambiguous decimal and grouping interpretations. */
internal object PriceTagAmounts {
    private val numbers = Regex(
        """(?<![\p{L}\p{N}.,−-])\p{Nd}+(?:(?:[.,]\p{Nd}+)|(?:[ \u00a0\u202f'’]\p{Nd}{3}(?!\p{Nd})))*(?![\p{L}\p{N}]|[.,]\p{Nd}|\s*[%％])"""
    )
    private val leftCurrency = Regex("""(?<!\p{L})([A-Z]{3}|€)\s*$""")
    private val rightCurrency = Regex("""^\s*([A-Z]{3}|€)(?!\p{L})""")
    private val signedCurrency = Regex("""[-−]\s*(?:[$€¥￥£]|[A-Z]{3})\s*$""")

    fun find(lines: List<String>, supportedCodes: Set<String>): List<PriceTagAmount> = lines.asSequence()
        .flatMap { pricesIn(it, supportedCodes) }
        .distinct()
        .take(20)
        .toList()

    private fun pricesIn(line: String, supportedCodes: Set<String>): Sequence<PriceTagAmount> =
        numbers.findAll(line).flatMap { match ->
            val left = line.substring(0, match.range.first)
            if (signedCurrency.containsMatchIn(left)) return@flatMap emptySequence()
            val right = line.substring(match.range.last + 1)
            val currency = adjacentCurrency(left, right, supportedCodes)
            interpretations(match.value).asSequence().map { amount ->
                PriceTagAmount(amount, line.trim(), currency)
            }
        }

    private fun adjacentCurrency(left: String, right: String, supportedCodes: Set<String>): String? {
        val beforeCode = leftCurrency.find(left)?.groupValues?.get(1)?.currencyCode(supportedCodes)
        val afterCode = rightCurrency.find(right)?.groupValues?.get(1)?.currencyCode(supportedCodes)
        return listOfNotNull(beforeCode, afterCode).distinct().singleOrNull()
    }

    private fun String.currencyCode(supportedCodes: Set<String>): String? =
        (if (this == "€") "EUR" else this).takeIf(supportedCodes::contains)

    private fun interpretations(token: String): List<String> {
        val value = normalizedNumber(token)
        val lastSeparator = value.indexOfLast { it == '.' || it == ',' }
        if (lastSeparator < 0) return listOf(value)

        val separator = value[lastSeparator]
        val whole = value.substring(0, lastSeparator)
        val fraction = value.substring(lastSeparator + 1)
        val grouped = value.split(separator)
        val canGroup = hasValidGrouping(grouped)
        if (whole.contains(separator)) return if (canGroup) listOf(grouped.joinToString("")) else emptyList()

        val wholeGroups = whole.split(if (separator == '.') ',' else '.')
        if (wholeGroups.size > 1 && !hasValidGrouping(wholeGroups)) return emptyList()

        val decimal = "${wholeGroups.joinToString("")}.$fraction"
        return if (canGroup) listOf(decimal, grouped.joinToString("")) else listOf(decimal)
    }

    private fun normalizedNumber(token: String): String = buildString(token.length) {
        for (character in token) {
            val digit = character.digitToIntOrNull()
            if (digit != null) append(digit) else if (character == '.' || character == ',') append(character)
        }
    }

    private fun hasValidGrouping(groups: List<String>): Boolean =
        groups.size > 1 && groups.first().length in 1..3 && groups.first().all(Char::isDigit) &&
            groups.drop(1).all { it.length == 3 && it.all(Char::isDigit) }
}
