package com.stefanbayne.currencyconverter

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.text.NumberFormat

/**
 * Defines the amount field, currency selectors, swap control and primary action.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
@Composable
internal fun ConverterAction(enabled: Boolean, onClick: () -> Unit, label: Int = R.string.convert) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = ConverterColors.accent,
            contentColor = ConverterColors.onAccent
        ),
        shape = CircleShape,
        modifier = Modifier.fillMaxWidth().heightIn(min = ConverterLayout.actionHeight)
    ) {
        Text(stringResource(label))
    }
}

@Composable
internal fun ConverterSeam(rateRequestCount: Long, onSwap: () -> Unit) {
    val turn = remember { Animatable(0f) }
    var lastTurn by remember { mutableLongStateOf(rateRequestCount) }
    LaunchedEffect(rateRequestCount) {
        if (rateRequestCount != lastTurn) {
            lastTurn = rateRequestCount
            turn.playSwapTurn()
        }
    }
    val colors = MaterialTheme.colorScheme
    val swapInset = ConverterLayout.cardInset + (ConverterLayout.selectorWidth - ConverterLayout.actionHeight) / 2
    Box(Modifier.fillMaxWidth().height(ConverterLayout.actionHeight)) {
        Column(Modifier.matchParentSize()) {
            Box(Modifier.fillMaxWidth().weight(1f).background(colors.surface))
            Box(Modifier.fillMaxWidth().weight(1f).background(colors.inverseSurface))
        }
        FilledIconButton(
            onClick = onSwap,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = ConverterColors.accent,
                contentColor = ConverterColors.onAccent
            ),
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = swapInset).size(ConverterLayout.actionHeight)
        ) {
            Icon(
                painterResource(R.drawable.ic_swap),
                contentDescription = stringResource(R.string.swap_currencies),
                modifier = Modifier.graphicsLayer { rotationZ = turn.value }
            )
        }
    }
}

@Composable
internal fun CurrencySelector(
    label: Int,
    code: String,
    onResult: Boolean = false,
    onClick: () -> Unit
) {
    val description = stringResource(label)
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier.widthIn(min = ConverterLayout.selectorWidth)
            .heightIn(min = ConverterLayout.selectorHeight)
            .semantics { contentDescription = description },
        shape = RoundedCornerShape(ConverterLayout.controlCorner),
        color = if (onResult) ConverterColors.resultSelection else colors.secondaryContainer,
        contentColor = if (onResult) colors.inverseOnSurface else colors.onSecondaryContainer
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(code, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Icon(painterResource(R.drawable.ic_chevron_down), contentDescription = null)
        }
    }
}

@Composable
internal fun ConverterAmountField(
    amount: String,
    error: Int?,
    onAmountChange: (String) -> Unit,
    onConvert: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val amountLabel = stringResource(R.string.amount)
    var focused by remember { mutableStateOf(false) }
    val locale = LocalConfiguration.current.locales[0]
    val placeholder = NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = 2
    }.format(0)
    val type = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold)
    val line = when {
        error != null -> colors.error
        focused -> colors.primary
        else -> colors.outline
    }
    Column(verticalArrangement = Arrangement.spacedBy(ConverterLayout.labelGap)) {
        BasicTextField(
            value = amount,
            onValueChange = onAmountChange,
            modifier = Modifier.fillMaxWidth()
                .onFocusChanged { focused = it.isFocused }
                .semantics { contentDescription = amountLabel },
            textStyle = type.copy(color = colors.onSurface),
            singleLine = true,
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onConvert() }),
            decorationBox = { input ->
                Column {
                    Box(
                        modifier = Modifier.fillMaxWidth().heightIn(min = ConverterLayout.selectorHeight)
                            .padding(bottom = ConverterLayout.labelGap),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        if (amount.isEmpty()) {
                            Text(placeholder, style = type, color = colors.onSurfaceVariant)
                        }
                        input()
                    }
                    HorizontalDivider(thickness = if (focused) 2.dp else 1.dp, color = line)
                }
            }
        )
        error?.let {
            Text(stringResource(it), color = colors.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun QuickAmounts(values: List<String>, amount: String, onSelect: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.padding(top = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ConverterLayout.labelGap)
    ) {
        Text(
            stringResource(R.string.quick_amounts),
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ConverterLayout.controlGap, Alignment.CenterHorizontally)
        ) {
            values.forEach { value ->
                val chosen = value == amount
                Surface(
                    onClick = { onSelect(value) },
                    modifier = Modifier.semantics { selected = chosen },
                    shape = CircleShape,
                    color = if (chosen) ConverterColors.accent else colors.secondaryContainer,
                    contentColor = if (chosen) ConverterColors.onAccent else colors.onSecondaryContainer
                ) {
                    Box(
                        Modifier.heightIn(min = ConverterLayout.actionHeight).widthIn(min = ConverterLayout.quickAmountWidth)
                            .padding(horizontal = ConverterLayout.controlGap),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(value, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
