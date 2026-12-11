package com.example.currencyconverterapp.di

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Starts the application’s Hilt dependency graph.
 *
 * @author Stefan Bayne
 * @since 2022-10-25
 */
@HiltAndroidApp
class CurrencyApplicationClass : Application() {
}