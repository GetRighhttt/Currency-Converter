package com.example.currencyconverterapp.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.currencyconverterapp.domain.repository.Repository
import com.example.currencyconverterapp.domain.util.DispatcherProvider

class CurrencyViewModelFactory(
    private val repository: Repository,
    private val dispatchers: DispatcherProvider
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        require(modelClass == CurrencyViewModel::class.java)
        @Suppress("UNCHECKED_CAST")
        return CurrencyViewModel(repository, dispatchers, extras.createSavedStateHandle()) as T
    }
}
