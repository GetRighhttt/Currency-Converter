package com.stefanbayne.currencyconverter.domain

/**
 * Validates nonnegative decimal amounts and applies the latest available exchange rate.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
class ConvertCurrency(private val repository: ExchangeRateRepository) {
    fun savedRate(from: String, to: String): RateLookup.Found? = repository.savedRate(from, to)

    suspend fun downloadRate(from: String, to: String): RateLookup.Found? {
        repository.getRate(from, to)
        return savedRate(from, to)
    }

    fun parseAmount(
        input: String,
        decimalSeparator: Char = '.',
        groupingSeparator: Char? = null,
    ): AmountInput {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return AmountInput.Missing

        val normalized = buildString(trimmed.length) {
            for (character in trimmed) {
                val digit = character.digitToIntOrNull()
                when {
                    digit != null -> append(digit)
                    character == decimalSeparator -> append('.')
                    character == '.' && groupingSeparator != '.' -> append('.')
                    else -> return AmountInput.Invalid
                }
            }
        }

        val amount = normalized.toDoubleOrNull()?.takeIf(Double::isFinite)
        return if (amount == null) AmountInput.Invalid else AmountInput.Valid(amount)
    }

    suspend fun convert(amount: Double, from: String, to: String): ConversionOutcome {
        if (!amount.isFinite() || amount < 0) return ConversionOutcome.Failure(RateFailure.UNAVAILABLE)
        if (from == to) return ConversionOutcome.Success(amount, from, amount, to, rateDate = null)

        return when (val lookup = repository.getRate(from, to)) {
            is RateLookup.Failed -> ConversionOutcome.Failure(lookup.reason)
            is RateLookup.Found -> {
                val converted = amount * lookup.rate
                if (lookup.rate > 0 && converted.isFinite()) {
                    ConversionOutcome.Success(amount, from, converted, to, lookup.date, lookup.isSavedRate)
                } else {
                    ConversionOutcome.Failure(RateFailure.UNAVAILABLE)
                }
            }
        }
    }
}
