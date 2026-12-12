package com.stefanbayne.currencyconverter

import android.content.ClipData
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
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
import com.stefanbayne.currencyconverter.presentation.RateHistoryViewModel
import com.stefanbayne.currencyconverter.presentation.model.AmountUiError
import com.stefanbayne.currencyconverter.presentation.model.ConversionUiError
import com.stefanbayne.currencyconverter.presentation.model.ConversionUiResult
import com.stefanbayne.currencyconverter.presentation.model.ConverterUiState
import com.stefanbayne.currencyconverter.presentation.model.CurrencyOption
import java.text.NumberFormat
import kotlinx.coroutines.launch

/**
 * Renders calculator state and opens the currency picker or system share sheet.
 * The shared ViewModel owns conversion requests.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
@Composable
internal fun ConverterScreen(
    viewModel: ConverterViewModel,
    rateHistory: (String, String) -> RateHistoryViewModel,
    onBack: () -> Unit,
    @StringRes backLabel: Int = R.string.home,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var picker by rememberSaveable { mutableStateOf<CurrencyPicker?>(null) }
    var showsHistory by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val convert = {
        focus.clearFocus()
        viewModel.convert()
    }

    ConverterPage {
        TextButton(onClick = onBack, modifier = Modifier.align(Alignment.Start)) {
            Text(stringResource(backLabel))
        }
        Text(
            stringResource(R.string.app_name),
            modifier = Modifier.semantics { heading() },
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        val success = state.result as? ConversionUiResult.Success
        val locale = LocalConfiguration.current.locales[0]
        val formattedAmount = success?.let {
            NumberFormat.getNumberInstance(locale).apply {
                maximumFractionDigits = 2
            }.format(it.convertedAmount)
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ConverterLayout.resultCaptionGap)
        ) {
            ConverterTicket(
                state = state,
                formattedAmount = formattedAmount,
                onAmountChange = viewModel::setAmount,
                onSwap = viewModel::swapCurrencies,
                onConvert = convert,
                onSelect = { side ->
                    focus.clearFocus()
                    picker = side
                }
            )
            Column(
                modifier = Modifier.padding(horizontal = ConverterLayout.cardInset),
                verticalArrangement = Arrangement.spacedBy(ConverterLayout.resultActionGap)
            ) {
                ResultCaption(state.result)
                if (state.fromCode != state.toCode) {
                    TextButton(onClick = {
                        focus.clearFocus()
                        showsHistory = true
                    }) {
                        Text(stringResource(R.string.rate_history))
                    }
                }
                if (success != null && formattedAmount != null) {
                    ResultActions(success, state.amount.trim(), formattedAmount)
                }
            }
        }
        QuickAmounts(viewModel.quickAmounts, state.amount) { amount ->
            focus.clearFocus()
            viewModel.setAmount(amount)
        }
        ConverterAction(
            enabled = state.result != ConversionUiResult.Loading,
            onClick = convert
        )
    }

    if (showsHistory && state.fromCode != state.toCode) {
        val history = remember(state.fromCode, state.toCode) { rateHistory(state.fromCode, state.toCode) }
        RateHistorySheet(
            viewModel = history,
            fromCode = state.fromCode,
            toCode = state.toCode,
            onClose = { showsHistory = false },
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
    formattedAmount: String?,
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
                                ResultValue(formattedAmount, state.toCode)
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
private fun ResultValue(formattedAmount: String?, targetCode: String) {
    val style = MaterialTheme.typography.headlineMedium
    if (formattedAmount != null) {
        val spokenAmount = stringResource(R.string.currency_label, formattedAmount, targetCode)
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
private fun ResultActions(
    result: ConversionUiResult.Success,
    sourceAmount: String,
    targetAmount: String,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val copyLabel = stringResource(R.string.copy_result)
    val target = stringResource(R.string.currency_label, targetAmount, result.toCode)
    val source = stringResource(R.string.currency_label, sourceAmount, result.fromCode)
    val conversion = stringResource(R.string.share_conversion, source, target)
    val shareText = result.rateDate?.let { date ->
        val caption = if (result.isSavedRate) R.string.saved_rate else R.string.rate_source
        "$conversion\n${stringResource(caption, date)}"
    } ?: conversion
    FlowRow(horizontalArrangement = Arrangement.spacedBy(ConverterLayout.controlGap)) {
        ResultAction(copyLabel, R.drawable.ic_copy) {
            scope.launch {
                clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(copyLabel, target)))
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    Toast.makeText(context, R.string.result_copied, Toast.LENGTH_SHORT).show()
                }
            }
        }
        ResultAction(stringResource(R.string.share_result), R.drawable.ic_share) {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
            context.startActivity(Intent.createChooser(sendIntent, null))
        }
    }
}

@Composable
private fun ResultAction(label: String, icon: Int, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        color = colors.secondaryContainer,
        contentColor = colors.onSecondaryContainer,
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.heightIn(min = ConverterLayout.actionHeight)
                .padding(horizontal = 13.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun ResultCaption(result: ConversionUiResult) {
    val colors = MaterialTheme.colorScheme
    val isError = result is ConversionUiResult.Failure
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
    val background = if (isError) {
        Modifier.fillMaxWidth().background(colors.errorContainer, RoundedCornerShape(12.dp)).padding(10.dp)
    } else {
        Modifier
    }
    Row(
        modifier = background.semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ConverterLayout.labelGap)
    ) {
        if (result == ConversionUiResult.Loading) {
            CoinLoadingIndicator()
        }
        Text(
            caption,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = if (isError) colors.onErrorContainer else colors.onBackground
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
