package com.example.currencyconverterapp.presentation.view

import android.content.Intent
import android.os.Bundle
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.StringRes
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.currencyconverterapp.R
import com.example.currencyconverterapp.databinding.FragmentCurrencyBinding
import com.example.currencyconverterapp.presentation.model.ConversionResultUiState
import com.example.currencyconverterapp.presentation.model.CurrencyUiState
import com.example.currencyconverterapp.presentation.viewmodel.CurrencyViewModel
import kotlinx.coroutines.launch
import java.text.NumberFormat

/**
 * Binds the calculator fields and currency picker to the ViewModel for the view’s lifetime.
 *
 * @author Stefan Bayne
 * @since 2022-10-25
 */
class CurrencyFragment : Fragment() {

    private var _binding: FragmentCurrencyBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: CurrencyViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCurrencyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewStateRestored(savedInstanceState: Bundle?) {
        super.onViewStateRestored(savedInstanceState)
        viewModel = (activity as MainActivity).viewModel

        render(viewModel.uiState.value)
        binding.etEnterNumber.doAfterTextChanged { amount ->
            viewModel.setAmount(amount.toString())
        }
        binding.btnConvert.setOnClickListener {
            viewModel.convert(resources.configuration.locales[0])
            if (viewModel.uiState.value.amountError == null) {
                WindowCompat.getInsetsController(requireActivity().window, binding.etEnterNumber)
                    .hide(WindowInsetsCompat.Type.ime())
                binding.etEnterNumber.clearFocus()
            }
        }
        initializeCurrencySelectors()

        binding.github.setOnClickListener {
            startActivity(Intent(Intent.ACTION_VIEW, getString(R.string.github_url).toUri()))
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect(::render)
            }
        }
    }

    private fun initializeCurrencySelectors() {
        childFragmentManager.setFragmentResultListener(FROM_PICKER, viewLifecycleOwner) { _, result ->
            result.getString(CurrencyPickerDialog.RESULT_CODE)?.let(viewModel::selectFromCurrency)
        }
        childFragmentManager.setFragmentResultListener(TO_PICKER, viewLifecycleOwner) { _, result ->
            result.getString(CurrencyPickerDialog.RESULT_CODE)?.let(viewModel::selectToCurrency)
        }

        binding.btnFromCurrency.setOnClickListener {
            showCurrencyPicker(FROM_PICKER, viewModel.uiState.value.fromCurrencyCode, R.string.choose_from_currency)
        }
        binding.btnToCurrency.setOnClickListener {
            showCurrencyPicker(TO_PICKER, viewModel.uiState.value.toCurrencyCode, R.string.choose_to_currency)
        }
        binding.btnSwapCurrencies.setOnClickListener { viewModel.swapCurrencies() }
    }

    private fun showCurrencyPicker(requestKey: String, selectedCode: String, @StringRes title: Int) {
        CurrencyPickerDialog.show(childFragmentManager, requestKey, selectedCode, title)
    }

    private fun render(state: CurrencyUiState) {
        if (binding.etEnterNumber.text.toString() != state.amount) {
            binding.etEnterNumber.setText(state.amount)
        }
        val amountError = state.amountError?.let(::getString)
        if (binding.tilEt.error?.toString() != amountError) {
            binding.tilEt.error = amountError
        }
        binding.btnFromCurrency.text = state.fromCurrencyCode
        binding.btnToCurrency.text = state.toCurrencyCode
        renderResult(state.result)
    }

    private fun renderResult(result: ConversionResultUiState) {
        val success = result as? ConversionResultUiState.Success
        val locale = resources.configuration.locales[0]
        val sourceText = success?.let {
            val number = NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 340 }
            getString(R.string.source_amount_format, number.format(it.sourceAmount), it.sourceCurrencyCode)
        }
        val resultText = when (result) {
            ConversionResultUiState.Idle -> getString(R.string.result_placeholder)
            ConversionResultUiState.Loading -> ""
            is ConversionResultUiState.Failure -> getString(result.message)
            is ConversionResultUiState.Success -> {
                val number = NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 2 }
                getString(
                    R.string.converted_amount_format,
                    number.format(result.convertedAmount),
                    result.targetCurrencyCode
                )
            }
        }

        binding.progressBar.isInvisible = result != ConversionResultUiState.Loading
        binding.sourceAmount.isVisible = sourceText != null
        binding.sourceAmount.text = sourceText
        binding.tvResult.setTextSize(TypedValue.COMPLEX_UNIT_SP, if (success == null) 18f else 30f)
        if (binding.tvResult.text.toString() != resultText) {
            binding.tvResult.text = resultText
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    companion object {
        const val CURRENCY_FRAGMENT = "CURRENCY_FRAGMENT"
        private const val FROM_PICKER = "pickFromCurrency"
        private const val TO_PICKER = "pickToCurrency"
    }
}
