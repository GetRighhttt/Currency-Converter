package com.stefanbayne.currencyconverter

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stefanbayne.currencyconverter.presentation.RateHistoryViewModel
import java.text.DecimalFormat
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.FormatStyle
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RateHistorySheet(
    viewModel: RateHistoryViewModel,
    fromCode: String,
    toCode: String,
    onClose: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val locale = LocalConfiguration.current.locales[0]
    val dateFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    val rateFormat = remember(locale) {
        NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 10 }
    }
    val percentFormat = remember(locale) {
        NumberFormat.getPercentInstance(locale).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
    }
    val points = remember(state.points) {
        state.points.mapNotNull { point ->
            try {
                HistoryChartPoint(LocalDate.parse(point.date), point.rate)
            } catch (_: DateTimeParseException) {
                null
            }
        }
    }
    val latest = points.lastOrNull()
    var selectedDate by remember(viewModel) { mutableStateOf<LocalDate?>(null) }

    DisposableEffect(viewModel) {
        viewModel.refresh()
        onDispose { viewModel.cancel() }
    }

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.background,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = ConverterLayout.pageInset, end = ConverterLayout.pageInset, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                stringResource(R.string.rate_history),
                style = typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(R.string.rate_history_pair, fromCode, toCode),
                style = typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            if (latest != null) {
                val selected = points.firstOrNull { it.date == selectedDate } ?: latest
                Surface(shape = RoundedCornerShape(ConverterLayout.cardCorner), color = colors.surface) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(ConverterLayout.cardInset),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            stringResource(R.string.currency_label, rateFormat.format(latest.rate), toCode),
                            style = typography.headlineMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            stringResource(
                                if (state.isSaved) R.string.saved_rate else R.string.rate_source,
                                latest.date.format(dateFormat),
                            ),
                            style = typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                        state.change?.let { change ->
                            val sign = if (change > 0 && percentFormat is DecimalFormat &&
                                percentFormat.positivePrefix.isEmpty()
                            ) "+" else ""
                            Text(stringResource(R.string.rate_history_change, sign + percentFormat.format(change)))
                        }
                        Text(
                            stringResource(
                                R.string.rate_history_dates,
                                points.first().date.format(dateFormat), latest.date.format(dateFormat),
                            ),
                            style = typography.bodySmall,
                        )
                        HistoryChart(
                            points = points,
                            selected = selected,
                            label = stringResource(
                                R.string.rate_history_value_on_date,
                                stringResource(R.string.currency_label, rateFormat.format(selected.rate), toCode),
                                selected.date.format(dateFormat),
                            ),
                            onSelect = { selectedDate = it.date },
                        )
                        if (selected != latest) {
                            Text(selected.date.format(dateFormat), style = typography.bodySmall)
                            Text(
                                stringResource(R.string.currency_label, rateFormat.format(selected.rate), toCode),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            } else if (!state.isLoading) {
                Text(stringResource(R.string.rate_history_empty), color = colors.onSurfaceVariant)
            }
            if (state.isLoading) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text(stringResource(R.string.rate_history_loading))
                }
            }
            if (state.refreshFailed) {
                TextButton(onClick = viewModel::refresh) { Text(stringResource(R.string.rate_history_retry)) }
            }
        }
    }
}

private data class HistoryChartPoint(val date: LocalDate, val rate: Double)

@Composable
private fun HistoryChart(
    points: List<HistoryChartPoint>,
    selected: HistoryChartPoint,
    label: String,
    onSelect: (HistoryChartPoint) -> Unit,
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
    val description = stringResource(R.string.rate_history_chart)
    val previousDate = stringResource(R.string.rate_history_previous_date)
    val nextDate = stringResource(R.string.rate_history_next_date)
    val selectedIndex = points.indexOf(selected)
    val firstDay = points.first().date.toEpochDay()
    val span = (points.last().date.toEpochDay() - firstDay).coerceAtLeast(1)
    val lowestRate = points.minOf { it.rate }
    val highestRate = points.maxOf { it.rate }
    val rateSpan = highestRate - lowestRate

    Canvas(
        modifier = Modifier.fillMaxWidth().height(200.dp)
            .pointerInput(points) {
                detectTapGestures { tap ->
                    val day = firstDay + tap.x / size.width * span
                    points.minByOrNull { abs(it.date.toEpochDay() - day) }?.let(onSelect)
                }
            }
            .semantics {
                contentDescription = description
                stateDescription = label
                customActions = buildList {
                    points.getOrNull(selectedIndex - 1)?.let { previous ->
                        add(CustomAccessibilityAction(previousDate) {
                            onSelect(previous)
                            true
                        })
                    }
                    points.getOrNull(selectedIndex + 1)?.let { next ->
                        add(CustomAccessibilityAction(nextDate) {
                            onSelect(next)
                            true
                        })
                    }
                }
            },
    ) {
        val verticalInset = 10.dp.toPx()
        val chartHeight = (size.height - 2 * verticalInset).coerceAtLeast(0f)
        fun offset(point: HistoryChartPoint): Offset {
            val x = if (points.size == 1) size.width / 2
                else (point.date.toEpochDay() - firstDay).toFloat() / span * size.width
            val y = if (rateSpan == 0.0) size.height / 2
                else verticalInset + chartHeight * ((highestRate - point.rate) / rateSpan).toFloat()
            return Offset(x, y)
        }
        for (fraction in listOf(0f, 0.5f, 1f)) {
            val y = verticalInset + fraction * chartHeight
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
        }
        if (points.size > 1) {
            val line = Path()
            val start = offset(points.first())
            line.moveTo(start.x, start.y)
            for (point in points.drop(1)) {
                val position = offset(point)
                line.lineTo(position.x, position.y)
            }
            drawPath(line, lineColor, style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round))
        }
        drawCircle(color = lineColor, radius = 4.dp.toPx(), center = offset(selected))
    }
}
