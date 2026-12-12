package com.stefanbayne.currencyconverter.presentation

import com.stefanbayne.currencyconverter.domain.RateHistoryPoint
import com.stefanbayne.currencyconverter.domain.RateHistoryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class RateHistoryUiState(
    val points: List<RateHistoryPoint>,
    val isSaved: Boolean,
    val isLoading: Boolean = true,
    val refreshFailed: Boolean = false,
) {
    val change: Double?
        get() {
            if (points.size < 2) return null
            return (points.last().rate / points.first().rate - 1).takeIf(Double::isFinite)
        }
}

class RateHistoryViewModel(
    private val repository: RateHistoryRepository,
    private val scope: CoroutineScope,
    private val fromCode: String,
    private val toCode: String,
    private val firstDate: String,
    private val lastDate: String,
) {
    private val mutableState = MutableStateFlow(
        repository.savedHistory(fromCode, toCode).let { saved ->
            RateHistoryUiState(saved, isSaved = saved.isNotEmpty())
        },
    )
    val state = mutableState.asStateFlow()
    val currentState: RateHistoryUiState get() = state.value
    private var request: Job? = null

    fun refresh() {
        if (request?.isActive == true) return
        mutableState.value = currentState.copy(isLoading = true, refreshFailed = false)
        request = scope.launch {
            val history = repository.getHistory(fromCode, toCode, firstDate, lastDate)
            ensureActive()
            val previous = currentState
            mutableState.value = if (history.isEmpty()) {
                previous.copy(isSaved = previous.points.isNotEmpty(), isLoading = false, refreshFailed = true)
            } else {
                RateHistoryUiState(history, isSaved = false, isLoading = false)
            }
        }
    }

    fun cancel() {
        request?.cancel()
    }
}
