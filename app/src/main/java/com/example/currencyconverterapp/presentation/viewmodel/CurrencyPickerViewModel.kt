package com.example.currencyconverterapp.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.currencyconverterapp.presentation.model.CurrencyPickerItem
import com.example.currencyconverterapp.presentation.model.CurrencyPickerUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.Collator
import java.text.Normalizer
import java.util.Currency
import java.util.Locale

/**
 * Keeps the picker query in saved state and filters currencies using localized names and codes.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
internal class CurrencyPickerViewModel(private val savedState: SavedStateHandle) : ViewModel() {

    private var currencies = emptyList<CurrencyPickerItem>()
    private val _uiState = MutableStateFlow(CurrencyPickerUiState(savedState[QUERY_KEY] ?: "", emptyList()))
    val uiState = _uiState.asStateFlow()

    fun setCurrencies(codes: Array<String>, locale: Locale) {
        val collator = Collator.getInstance(locale)
        currencies = codes.map { code ->
            CurrencyPickerItem(code, Currency.getInstance(code).getDisplayName(locale))
        }.sortedWith { first, second ->
            collator.compare(first.name, second.name)
        }
        updateQuery(_uiState.value.query)
    }

    fun updateQuery(query: String) {
        savedState[QUERY_KEY] = query
        val search = query.trim().normalized()
        val results = currencies.filter { item ->
            item.code.normalized().contains(search) || item.name.normalized().contains(search)
        }
        _uiState.value = CurrencyPickerUiState(query, results)
    }

    private fun String.normalized(): String =
        Normalizer.normalize(lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(DIACRITICS, "")

    private companion object {
        const val QUERY_KEY = "query"
        val DIACRITICS = Regex("\\p{M}+")
    }
}
