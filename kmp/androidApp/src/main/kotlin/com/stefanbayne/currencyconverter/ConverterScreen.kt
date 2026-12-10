package com.stefanbayne.currencyconverter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stefanbayne.currencyconverter.presentation.ConverterViewModel
import com.stefanbayne.currencyconverter.presentation.model.AmountUiError
import com.stefanbayne.currencyconverter.presentation.model.ConversionUiError
import com.stefanbayne.currencyconverter.presentation.model.ConversionUiResult
import com.stefanbayne.currencyconverter.presentation.model.ConverterUiState
import com.stefanbayne.currencyconverter.presentation.model.CurrencyOption
import java.text.NumberFormat

/**
 * Displays calculator state and sends user actions to the shared converter.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
@Composable
internal fun ConverterScreen(viewModel: ConverterViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var picker by rememberSaveable { mutableStateOf<CurrencyPicker?>(null) }
    val focus = LocalFocusManager.current
    val convert = {
        focus.clearFocus()
        viewModel.convert()
    }

    ConverterPage {
        TextButton(onClick = onBack, modifier = Modifier.align(Alignment.Start)) {
            Text(stringResource(R.string.home))
        }
        Text(
            stringResource(R.string.app_name),
            modifier = Modifier.semantics { heading() },
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        ConverterTicket(
            state = state,
            onAmountChange = viewModel::setAmount,
            onSwap = viewModel::swapCurrencies,
            onConvert = convert,
            onSelect = { side ->
                focus.clearFocus()
                picker = side
            }
        )
        QuickAmounts(viewModel.quickAmounts, state.amount) { amount ->
            focus.clearFocus()
            viewModel.setAmount(amount)
        }
        ConverterAction(
            enabled = state.result != ConversionUiResult.Loading,
            onClick = convert
        )
    }

    picker?.let { side ->
        CurrencyPickerSheet(
            side = side,
            search = viewModel::searchCurrencies,
            selectedCode = if (side == CurrencyPicker.FROM) state.fromCode else state.toCode,
            onClose = { picker = null },
            onSelect = { code ->
                when (side) {
                    CurrencyPicker.FROM -> viewModel.selectFromCurrency(code)
                    CurrencyPicker.TO -> viewModel.selectToCurrency(code)
                }
                picker = null
            }
        )
    }
}

@Composable
private fun ConverterTicket(
    state: ConverterUiState,
    onAmountChange: (String) -> Unit,
    onSwap: () -> Unit,
    onConvert: () -> Unit,
    onSelect: (CurrencyPicker) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val amountError = when (state.amountError) {
        AmountUiError.MISSING -> R.string.amount_required
        AmountUiError.INVALID -> R.string.amount_invalid
        null -> null
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = colors.surface,
        shape = RoundedCornerShape(ConverterLayout.cardCorner)
    ) {
        Column {
            Column(
                modifier = Modifier.padding(
                    start = ConverterLayout.cardInset,
                    end = ConverterLayout.cardInset,
                    top = ConverterLayout.cardInset
                )
            ) {
                TicketValues(
                    value = {
                        Column(verticalArrangement = Arrangement.spacedBy(ConverterLayout.labelGap)) {
                            Text(
                                stringResource(R.string.from_currency),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onSurfaceVariant
                            )
                            ConverterAmountField(
                                amount = state.amount,
                                error = amountError,
                                onAmountChange = onAmountChange,
                                onConvert = onConvert
                            )
                        }
                    },
                    selector = {
                        CurrencySelector(R.string.select_from, state.fromCode) { onSelect(CurrencyPicker.FROM) }
                    }
                )
            }
            ConverterSeam(state.rateRequestCount, onSwap)
            Surface(color = colors.inverseSurface, contentColor = colors.inverseOnSurface) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(
                        start = ConverterLayout.cardInset,
                        end = ConverterLayout.cardInset,
                        bottom = ConverterLayout.cardInset
                    )
                ) {
                    TicketValues(
                        value = {
                            Column(verticalArrangement = Arrangement.spacedBy(ConverterLayout.labelGap)) {
                                Text(
                                    stringResource(R.string.to_currency),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.inverseOnSurface.copy(alpha = 0.82f)
                                )
                                ResultValue(state.result)
                                ResultCaption(state.result)
                            }
                        },
                        selector = {
                            CurrencySelector(R.string.select_to, state.toCode, onResult = true) {
                                onSelect(CurrencyPicker.TO)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TicketValues(value: @Composable () -> Unit, selector: @Composable () -> Unit) {
    if (LocalDensity.current.fontScale >= 1.4f) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ConverterLayout.controlGap)
        ) {
            value()
            Box(Modifier.align(Alignment.End)) { selector() }
        }
    } else {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ConverterLayout.controlGap)
        ) {
            Box(Modifier.weight(1f)) { value() }
            selector()
        }
    }
}

@Composable
private fun ResultValue(result: ConversionUiResult) {
    val style = MaterialTheme.typography.headlineMedium
    if (result is ConversionUiResult.Success) {
        val locale = LocalConfiguration.current.locales[0]
        val formattedAmount = NumberFormat.getNumberInstance(locale).apply {
            maximumFractionDigits = 2
        }.format(result.convertedAmount)
        val spokenAmount = stringResource(R.string.currency_label, formattedAmount, result.toCode)
        Text(
            formattedAmount,
            modifier = Modifier.semantics {
                contentDescription = spokenAmount
                liveRegion = LiveRegionMode.Polite
            },
            style = style,
            fontWeight = FontWeight.SemiBold
        )
    } else {
        Text(stringResource(R.string.result_empty_mark), style = style)
    }
}

@Composable
private fun ResultCaption(result: ConversionUiResult) {
    val caption = when (result) {
        ConversionUiResult.Idle -> stringResource(R.string.result_placeholder)
        ConversionUiResult.Loading -> stringResource(R.string.rates_loading)
        is ConversionUiResult.Success -> {
            val date = result.rateDate
            when {
                date == null -> stringResource(R.string.same_currency)
                result.isSavedRate -> stringResource(R.string.saved_rate, date)
                else -> stringResource(R.string.rate_source, date)
            }
        }
        is ConversionUiResult.Failure -> stringResource(
            when (result.reason) {
                ConversionUiError.CONNECTION -> R.string.connection_error
                ConversionUiError.RATE_LIMITED -> R.string.rates_rate_limited
                ConversionUiError.UNAVAILABLE -> R.string.rates_unavailable
            }
        )
    }
    Row(
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ConverterLayout.labelGap)
    ) {
        if (result == ConversionUiResult.Loading) {
            CoinLoadingIndicator()
        }
        Text(
            caption,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.82f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CurrencyPickerSheet(
    side: CurrencyPicker,
    search: (String) -> List<CurrencyOption>,
    selectedCode: String,
    onClose: () -> Unit,
    onSelect: (String) -> Unit
) {
    var query by rememberSaveable(side) { mutableStateOf("") }
    val choices = search(query)
    val title = if (side == CurrencyPicker.FROM) R.string.select_from else R.string.select_to
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(
            topStart = ConverterLayout.cardCorner,
            topEnd = ConverterLayout.cardCorner
        )
    ) {
        Column(
            modifier = Modifier.fillMaxHeight(0.92f).fillMaxWidth()
                .padding(horizontal = ConverterLayout.pageInset),
            verticalArrangement = Arrangement.spacedBy(ConverterLayout.controlGap)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onClose) { Text(stringResource(R.string.close)) }
                Text(
                    stringResource(title),
                    modifier = Modifier.padding(start = ConverterLayout.controlGap).semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                label = { Text(stringResource(R.string.search_currencies)) },
                shape = RoundedCornerShape(ConverterLayout.fieldCorner),
                modifier = Modifier.fillMaxWidth()
            )
            if (choices.isEmpty()) {
                Text(stringResource(R.string.no_currencies))
            } else {
                LazyColumn {
                    items(choices, key = { it.code }) { currency ->
                        val isSelected = currency.code == selectedCode
                        Surface(
                            onClick = { onSelect(currency.code) },
                            modifier = Modifier.fillMaxWidth().semantics { selected = isSelected },
                            color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                            shape = RoundedCornerShape(ConverterLayout.controlCorner)
                        ) {
                            Text(
                                stringResource(R.string.currency_choice, currency.code, currency.name),
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class CurrencyPicker { FROM, TO }
