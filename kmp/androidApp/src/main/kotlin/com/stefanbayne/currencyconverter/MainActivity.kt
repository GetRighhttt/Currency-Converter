package com.stefanbayne.currencyconverter

import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewModelScope
import com.stefanbayne.currencyconverter.data.ConverterPreferences
import com.stefanbayne.currencyconverter.data.FrankfurterRateRepository
import com.stefanbayne.currencyconverter.data.createFrankfurterClient
import com.stefanbayne.currencyconverter.domain.ConvertCurrency
import com.stefanbayne.currencyconverter.presentation.ConverterViewModel
import com.stefanbayne.currencyconverter.presentation.RateHistoryViewModel
import io.ktor.client.engine.android.Android
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Hosts the converter and keeps its state and network client alive across activity recreation.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
class MainActivity : ComponentActivity() {
    private val preferences by lazy { getSharedPreferences("converter", MODE_PRIVATE) }
    private val owner by viewModels<AndroidConverterViewModel> {
        val locale = resources.configuration.locales[0]
        val symbols = DecimalFormatSymbols.getInstance(locale)
        viewModelFactory { initializer { AndroidConverterViewModel(symbols, preferences) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        setContent {
            var introSeen by remember { mutableStateOf(preferences.getBoolean(INTRO_SEEN, false)) }
            var showsSplash by rememberSaveable { mutableStateOf(introSeen) }
            ConverterTheme {
                when {
                    !introSeen -> ConverterIntro {
                        preferences.edit { putBoolean(INTRO_SEEN, true) }
                        introSeen = true
                    }
                    showsSplash -> ConverterSplash { showsSplash = false }
                    else -> RegionHomeScreen(owner.converter, owner::rateHistory)
                }
            }
        }
    }

    private companion object {
        const val INTRO_SEEN = "intro_seen"
    }
}

private class AndroidConverterViewModel(
    symbols: DecimalFormatSymbols,
    preferences: SharedPreferences,
) : ViewModel() {
    private val client = createFrankfurterClient(Android)
    private val converterPreferences = ConverterPreferences(
        read = { key -> preferences.getString(key, null) },
        write = { key, value -> preferences.edit { putString(key, value) } },
    )
    private val repository = FrankfurterRateRepository(client, converterPreferences)
    val converter = ConverterViewModel(
        converter = ConvertCurrency(repository),
        scope = viewModelScope,
        decimalSeparator = symbols.decimalSeparator.toString(),
        groupingSeparator = symbols.groupingSeparator.toString(),
        lastPair = converterPreferences.lastPair(),
        savePair = converterPreferences::savePair,
    )

    fun rateHistory(fromCode: String, toCode: String): RateHistoryViewModel {
        val today = LocalDate.now(ZoneOffset.UTC)
        return RateHistoryViewModel(
            repository = repository,
            scope = viewModelScope,
            fromCode = fromCode,
            toCode = toCode,
            firstDate = today.minusDays(29).toString(),
            lastDate = today.toString(),
        )
    }

    override fun onCleared() {
        client.close()
    }
}
