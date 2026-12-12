package com.stefanbayne.currencyconverter.domain

data class RateHistoryPoint(val date: String, val rate: Double)

interface RateHistoryRepository {
    fun savedHistory(fromCode: String, toCode: String): List<RateHistoryPoint>

    suspend fun getHistory(
        fromCode: String,
        toCode: String,
        firstDate: String,
        lastDate: String,
    ): List<RateHistoryPoint>
}
