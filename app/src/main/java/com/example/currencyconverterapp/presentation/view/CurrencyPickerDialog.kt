package com.example.currencyconverterapp.presentation.view

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.BaseAdapter
import androidx.annotation.StringRes
import androidx.core.os.bundleOf
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.setFragmentResult
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.currencyconverterapp.R
import com.example.currencyconverterapp.databinding.DialogCurrencyPickerBinding
import com.example.currencyconverterapp.databinding.ItemCurrencyBinding
import com.example.currencyconverterapp.presentation.model.CurrencyPickerItem
import com.example.currencyconverterapp.presentation.viewmodel.CurrencyPickerViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

/**
 * Displays matching currencies and returns the chosen code to the screen that opened it.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
class CurrencyPickerDialog : DialogFragment() {

    private val viewModel: CurrencyPickerViewModel by viewModels()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val arguments = requireArguments()
        val builder = MaterialAlertDialogBuilder(requireContext())
        val inflater = LayoutInflater.from(builder.context)
        val binding = DialogCurrencyPickerBinding.inflate(inflater)
        val adapter = CurrencyPickerAdapter(inflater, arguments.getString(ARG_SELECTED_CODE))
        viewModel.setCurrencies(resources.getStringArray(R.array.currency_codes), resources.configuration.locales[0])

        binding.currencyList.adapter = adapter
        binding.currencyList.emptyView = binding.emptyCurrencies
        binding.currencyList.setOnItemClickListener { _, _, position, _ ->
            val requestKey = requireNotNull(arguments.getString(ARG_REQUEST_KEY))
            setFragmentResult(requestKey, bundleOf(RESULT_CODE to adapter.getItem(position).code))
            dismiss()
        }

        binding.currencySearch.setText(viewModel.uiState.value.query)
        binding.currencySearch.doAfterTextChanged { query -> viewModel.updateQuery(query.toString()) }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state -> adapter.submitList(state.items) }
            }
        }

        return builder
            .setTitle(arguments.getInt(ARG_TITLE))
            .setView(binding.root)
            .setNegativeButton(android.R.string.cancel, null)
            .create()
            .also { dialog ->
                dialog.window?.setSoftInputMode(
                    WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN or
                        WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                )
            }
    }

    companion object {
        const val RESULT_CODE = "pickedCurrency"
        private const val ARG_TITLE = "title"
        private const val ARG_SELECTED_CODE = "selectedCode"
        private const val ARG_REQUEST_KEY = "requestKey"
        private const val TAG = "currencyPicker"

        fun show(manager: FragmentManager, requestKey: String, selectedCode: String, @StringRes title: Int) {
            if (manager.isStateSaved || manager.findFragmentByTag(TAG) != null) return

            CurrencyPickerDialog().apply {
                arguments = bundleOf(
                    ARG_REQUEST_KEY to requestKey,
                    ARG_SELECTED_CODE to selectedCode,
                    ARG_TITLE to title
                )
            }.showNow(manager, TAG)
        }
    }
}

private class CurrencyPickerAdapter(
    private val inflater: LayoutInflater,
    private val selectedCode: String?
) : BaseAdapter() {

    private var items: List<CurrencyPickerItem> = emptyList()

    fun submitList(items: List<CurrencyPickerItem>) {
        if (this.items == items) return
        this.items = items
        notifyDataSetChanged()
    }

    override fun getCount(): Int = items.size

    override fun getItem(position: Int): CurrencyPickerItem = items[position]

    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val binding = if (convertView == null) {
            ItemCurrencyBinding.inflate(inflater, parent, false)
        } else {
            ItemCurrencyBinding.bind(convertView)
        }
        val item = getItem(position)
        binding.root.text = parent.resources.getString(R.string.currency_picker_item, item.code, item.name)
        binding.root.isChecked = selectedCode == item.code
        return binding.root
    }
}
