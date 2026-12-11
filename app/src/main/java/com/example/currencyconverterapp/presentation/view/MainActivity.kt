package com.example.currencyconverterapp.presentation.view

import android.os.Bundle
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.example.currencyconverterapp.R
import com.example.currencyconverterapp.presentation.viewmodel.CurrencyViewModel
import com.example.currencyconverterapp.presentation.viewmodel.CurrencyViewModelFactory
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Hosts the navigation layout and provides the calculator ViewModel to its fragments.
 *
 * @author Stefan Bayne
 * @since 2022-10-25
 */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    lateinit var viewModel: CurrencyViewModel
        private set

    @Inject
    lateinit var currencyViewModelFactory: CurrencyViewModelFactory

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)

        viewModel = ViewModelProvider(
            this, currencyViewModelFactory
        )[CurrencyViewModel::class.java]
        setContentView(R.layout.activity_main)
    }
}
