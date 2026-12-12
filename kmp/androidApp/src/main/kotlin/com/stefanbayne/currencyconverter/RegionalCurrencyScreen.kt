package com.stefanbayne.currencyconverter

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stefanbayne.currencyconverter.presentation.ConverterViewModel
import com.stefanbayne.currencyconverter.presentation.CurrencyRegion
import com.stefanbayne.currencyconverter.presentation.RegionalCurrency
import com.stefanbayne.currencyconverter.presentation.model.OfflineRateUiState
import java.text.NumberFormat
import kotlinx.coroutines.launch

/**
 * Shows a region’s offline map and currency list. Tapping a pin previews its currency.
 *
 * @author Stefan Bayne
 * @since 2026-12-10
 */
@Composable
internal fun RegionalCurrencyScreen(
    region: CurrencyRegion,
    viewModel: ConverterViewModel,
    onBack: () -> Unit,
    onSelect: (String) -> Unit,
) {
    val state = viewModel.state.collectAsStateWithLifecycle().value
    var previewCode by rememberSaveable(region) { mutableStateOf<String?>(null) }
    val activeCode = previewCode ?: state.toCode
    val preview = region.currencies.firstOrNull { it.currency.code == previewCode }
    val offlineRate = preview?.let { viewModel.offlineRate(it.currency.code) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val selectCurrency: (String) -> Unit = { code ->
        previewCode = null
        onSelect(code)
    }
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier.fillMaxSize().background(colors.background).safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = ConverterLayout.maxContentWidth).fillMaxSize()) {
            Box(Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) {
                    Icon(
                        painterResource(R.drawable.ic_chevron_down),
                        contentDescription = stringResource(R.string.home),
                        tint = colors.onBackground,
                        modifier = Modifier.size(18.dp).rotate(90f),
                    )
                }
                Text(
                    stringResource(region.title),
                    modifier = Modifier.align(Alignment.Center).padding(horizontal = 52.dp)
                        .semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onBackground,
                )
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = ConverterLayout.pageInset),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                item {
                    RegionalMap(region, activeCode) { previewCode = it?.currency?.code }
                }
                if (preview != null) {
                    item {
                        RegionalCurrencyRow(preview, isSelected = true, onSelect = selectCurrency)
                    }
                }
                if (offlineRate != null) {
                    item(key = "offline_${offlineRate.localCode}_${offlineRate.homeCode}") {
                        OfflineRateRow(offlineRate) { viewModel.saveForOffline(offlineRate.localCode) }
                    }
                }
                item {
                    val count = region.currencies.size
                    Text(
                        pluralStringResource(R.plurals.region_currency_count, count, count),
                        modifier = Modifier.padding(start = 10.dp, top = 12.dp).semantics { heading() },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                items(region.currencies, key = { it.currency.code }) { choice ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RegionalCurrencyRow(
                            choice,
                            choice.currency.code == activeCode,
                            selectCurrency,
                            modifier = Modifier.weight(1f),
                        )
                        if (choice.currency.code != state.fromCode) {
                            IconButton(onClick = {
                                previewCode = choice.currency.code
                                scope.launch { listState.scrollToItem(0) }
                            }) {
                                Icon(
                                    painterResource(R.drawable.ic_offline),
                                    contentDescription = stringResource(
                                        R.string.offline_prices_destination, choice.destination
                                    ),
                                    tint = colors.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflineRateRow(rate: OfflineRateUiState, onSave: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val rateDate = rate.rateDate
    var expanded by rememberSaveable { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = colors.surface,
        contentColor = colors.onSurface,
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            Text(
                stringResource(R.string.currency_pair, rate.localCode, rate.homeCode),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                fontFamily = FontFamily.Monospace,
            )
            if (rateDate != null) {
                Text(
                    stringResource(R.string.saved_rate, rateDate),
                    modifier = Modifier.padding(top = 6.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
                TextButton(onClick = { expanded = !expanded }) {
                    Text(stringResource(R.string.offline_prices))
                    Icon(
                        painterResource(R.drawable.ic_chevron_down),
                        contentDescription = null,
                        modifier = Modifier.padding(start = 6.dp).size(14.dp)
                            .rotate(if (expanded) 180f else 0f),
                    )
                }
                if (expanded) {
                    val locale = LocalConfiguration.current.locales[0]
                    val format = remember(locale) {
                        NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 2 }
                    }
                    for (price in rate.prices) {
                        Text(
                            stringResource(
                                R.string.share_conversion,
                                stringResource(R.string.currency_label, format.format(price.localAmount), rate.localCode),
                                stringResource(R.string.currency_label, format.format(price.homeAmount), rate.homeCode),
                            ),
                            modifier = Modifier.padding(bottom = 6.dp),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            } else {
                TextButton(onClick = onSave, enabled = !rate.isSaving) {
                    Icon(
                        painterResource(R.drawable.ic_offline),
                        contentDescription = null,
                        modifier = Modifier.padding(end = 6.dp).size(24.dp),
                    )
                    Text(stringResource(if (rate.isSaving) R.string.saving_offline_rate else R.string.save_for_offline))
                }
                if (rate.saveFailed) {
                    Text(
                        stringResource(R.string.offline_save_failed),
                        color = colors.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun RegionalMap(
    region: CurrencyRegion,
    activeCode: String,
    onPreview: (RegionalCurrency?) -> Unit,
) {
    val title = stringResource(region.title)
    val active = region.currencies.firstOrNull { it.currency.code == activeCode }
    val pulse = rememberMapPulse()
    Box(
        Modifier.fillMaxWidth().aspectRatio(1.5f)
            .clip(RoundedCornerShape(ConverterLayout.cardCorner))
            .pointerInput(region) {
                detectTapGestures { tap ->
                    fun distanceTo(choice: RegionalCurrency): Float =
                        (choice.mapPoint(size.width.toFloat(), size.height.toFloat()) - tap).getDistance()
                    val nearest = region.currencies.minByOrNull(::distanceTo)
                    onPreview(nearest?.takeIf { distanceTo(it) <= 24.dp.toPx() })
                }
            },
    ) {
        Image(
            painterResource(region.mapResource),
            contentDescription = title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds,
        )
        Canvas(Modifier.fillMaxSize()) {
            val progress = pulse?.value
            for ((index, choice) in region.currencies.withIndex()) {
                if (choice == active) continue
                val point = choice.mapPoint(size.width, size.height)
                drawUnselectedMapPin(progress, index, point, diameter = 8.dp, peakGrowth = 0.20)
            }
            if (active != null) {
                val point = active.mapPoint(size.width, size.height)
                drawMapSelectionPulse(pulse, point)
                drawCircle(Color.Black.copy(alpha = 0.55f), 8.dp.toPx(), point)
                drawCircle(ConverterColors.accent, 7.dp.toPx(), point)
            }
        }
    }
}

private fun RegionalCurrency.mapPoint(width: Float, height: Float): Offset =
    Offset(mapX.toFloat() * width, mapY.toFloat() * height)

@Composable
private fun RegionalCurrencyRow(
    choice: RegionalCurrency,
    isSelected: Boolean,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = { onSelect(choice.currency.code) },
        modifier = modifier.fillMaxWidth().semantics { selected = isSelected },
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) colors.secondaryContainer else colors.surface,
        contentColor = colors.onSurface,
    ) {
        Row(
            Modifier.heightIn(min = 52.dp).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(choice.destination, fontWeight = FontWeight.SemiBold)
                Text(
                    choice.currency.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            Text(
                choice.currency.code,
                modifier = Modifier.background(colors.secondaryContainer, RoundedCornerShape(7.dp))
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                color = colors.onSecondaryContainer,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace,
            )
            Icon(
                painterResource(R.drawable.ic_chevron_down),
                contentDescription = null,
                modifier = Modifier.size(13.dp).rotate(-90f),
            )
        }
    }
}

private val CurrencyRegion.mapResource: Int
    get() = when (this) {
        CurrencyRegion.NORTH_AMERICA -> R.drawable.region_north_america
        CurrencyRegion.SOUTH_AMERICA -> R.drawable.region_south_america
        CurrencyRegion.EUROPE -> R.drawable.region_europe
        CurrencyRegion.AFRICA -> R.drawable.region_africa
        CurrencyRegion.ASIA -> R.drawable.region_asia
        CurrencyRegion.OCEANIA -> R.drawable.region_oceania
    }
