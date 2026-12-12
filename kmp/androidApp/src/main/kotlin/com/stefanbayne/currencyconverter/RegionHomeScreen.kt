package com.stefanbayne.currencyconverter

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stefanbayne.currencyconverter.presentation.ConverterViewModel
import com.stefanbayne.currencyconverter.presentation.RateHistoryViewModel
import com.stefanbayne.currencyconverter.presentation.CurrencyRegion

/**
 * Keeps the world map and region list in sync while the user selects a region. Explore opens its currency map.
 *
 * @author Stefan Bayne
 * @since 2026-12-10
 */
@Composable
internal fun RegionHomeScreen(
    viewModel: ConverterViewModel,
    rateHistory: (String, String) -> RateHistoryViewModel,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var selectedRegion by rememberSaveable { mutableStateOf<CurrencyRegion?>(null) }
    var showsRegion by rememberSaveable { mutableStateOf(false) }
    var showsConverter by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = showsConverter) { showsConverter = false }
    if (showsConverter) {
        val backLabel = selectedRegion?.title ?: R.string.home
        ConverterScreen(viewModel, rateHistory, onBack = { showsConverter = false }, backLabel = backLabel)
        return
    }

    val region = selectedRegion
    if (showsRegion && region != null) {
        BackHandler { showsRegion = false }
        RegionalCurrencyScreen(
            region = region,
            viewModel = viewModel,
            onBack = { showsRegion = false },
            onSelect = { code ->
                viewModel.selectToCurrency(code)
                showsConverter = true
            },
        )
        return
    }

    val activeRegion = selectedRegion ?: CurrencyRegion.entries.firstOrNull { region ->
        region.currencies.any { it.currency.code == state.toCode }
    }
    val selectRegion: (CurrencyRegion) -> Unit = { selectedRegion = it }
    val mapInset = 4.dp
    val controlInset = ConverterLayout.pageInset - mapInset
    ConverterPage(horizontalInset = mapInset) {
        Text(
            stringResource(R.string.app_name),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Column(verticalArrangement = Arrangement.spacedBy((-16).dp)) {
            WorldMap(activeRegion = activeRegion, onSelect = selectRegion)
            RegionDrawer(activeRegion = activeRegion, onSelect = selectRegion)
        }
        Surface(
            onClick = {
                if (region != null) {
                    showsRegion = true
                } else {
                    showsConverter = true
                }
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = controlInset),
            color = ConverterColors.accent,
            contentColor = ConverterColors.onAccent,
            shape = RoundedCornerShape(ConverterLayout.controlCorner),
        ) {
            Row(
                Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier.size(36.dp)
                        .background(ConverterColors.onAccent.copy(alpha = 0.10f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(if (region == null) R.drawable.ic_swap else R.drawable.ic_map),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp).rotate(if (region == null) 90f else 0f),
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(if (region == null) R.string.continue_conversion else R.string.explore_region),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        if (region == null) stringResource(R.string.currency_pair, state.fromCode, state.toCode)
                        else stringResource(region.title),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                ForwardChevron()
            }
        }
    }
}

@Composable
private fun WorldMap(activeRegion: CurrencyRegion?, onSelect: (CurrencyRegion) -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(ConverterLayout.cardCorner))
            .background(Color(0xFF1C3035)).padding(bottom = 20.dp),
    ) {
        Text(
            stringResource(R.string.choose_region),
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 6.dp)
                .semantics { heading() },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFFFF5E7),
            textAlign = TextAlign.Center,
        )
        BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1200f / 680f).clipToBounds()) {
            val artWidth = maxWidth * 1.05f
            val artHeight = artWidth * (580f / 1200f)
            val artLeft = (maxWidth - artWidth) / 2
            val artTop = (maxHeight - artHeight) / 2
            val pulse = rememberMapPulse()
            Image(
                painterResource(R.drawable.world_map),
                contentDescription = null,
                modifier = Modifier.align(Alignment.Center).requiredSize(artWidth, artHeight),
                contentScale = ContentScale.FillBounds,
            )
            Canvas(Modifier.matchParentSize()) {
                val progress = pulse?.value
                CurrencyRegion.entries.forEachIndexed { index, region ->
                    if (region != activeRegion) {
                        val point = Offset(
                            x = (artLeft + artWidth * region.mapX.toFloat()).toPx(),
                            y = (artTop + artHeight * region.mapY.toFloat()).toPx()
                        )
                        drawUnselectedMapPin(progress, index, point, diameter = 13.dp, haloDiameter = 22.dp)
                    }
                }
            }
            CurrencyRegion.entries.forEach { region ->
                val name = stringResource(region.title)
                val isActive = region == activeRegion
                Box(
                    Modifier
                        .offset(
                            x = artLeft + artWidth * region.mapX.toFloat() - 24.dp,
                            y = artTop + artHeight * region.mapY.toFloat() - 24.dp,
                        )
                        .size(48.dp)
                        .semantics {
                            contentDescription = name
                            selected = isActive
                        }
                        .clickable(role = Role.Button, onClick = { onSelect(region) }),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isActive) {
                        Box(
                            Modifier.size(30.dp)
                                .background(ConverterColors.accent.copy(alpha = 0.34f), CircleShape)
                                .mapSelectionPulse(pulse),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier.size(13.dp)
                                    .background(ConverterColors.accent, CircleShape)
                                    .border(1.dp, Color.Black.copy(alpha = 0.55f), CircleShape)
                            )
                        }
                    }
                }
            }
            if (activeRegion != null && LocalDensity.current.fontScale < 1.35f) {
                val labelWidth = minOf(140.dp, maxWidth)
                Box(
                    modifier = Modifier.offset(
                        x = (artLeft + artWidth * activeRegion.mapX.toFloat() - labelWidth / 2)
                            .coerceIn(0.dp, maxWidth - labelWidth),
                        y = (artTop + artHeight * activeRegion.mapY.toFloat() - 39.dp).coerceAtLeast(0.dp),
                    ).width(labelWidth).clearAndSetSemantics {},
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(activeRegion.title),
                        modifier = Modifier.background(ConverterColors.accent, CircleShape)
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = ConverterColors.onAccent,
                    )
                }
            }
        }
    }
}

@Composable
private fun RegionDrawer(activeRegion: CurrencyRegion?, onSelect: (CurrencyRegion) -> Unit) {
    val columns = if (LocalDensity.current.fontScale >= 1.35f) 1 else 2
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
        shape = RoundedCornerShape(ConverterLayout.cardCorner),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.24f)),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                stringResource(R.string.regions),
                modifier = Modifier.padding(horizontal = 10.dp).semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            CurrencyRegion.entries.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { region ->
                        RegionButton(
                            region = region,
                            isActive = region == activeRegion,
                            modifier = Modifier.weight(1f),
                            onClick = { onSelect(region) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RegionButton(region: CurrencyRegion, isActive: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.semantics { selected = isActive },
        shape = RoundedCornerShape(12.dp),
        color = if (isActive) colors.secondaryContainer else colors.surface,
        contentColor = colors.onSurface,
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = 54.dp).padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
        ) {
            Text(
                stringResource(region.title),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            val count = region.currencies.size
            Text(
                pluralStringResource(R.plurals.region_currency_count, count, count),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ForwardChevron() {
    Icon(
        painterResource(R.drawable.ic_chevron_down),
        contentDescription = null,
        modifier = Modifier.size(13.dp).rotate(-90f),
    )
}

internal val CurrencyRegion.title: Int
    get() = when (this) {
        CurrencyRegion.NORTH_AMERICA -> R.string.region_north_america
        CurrencyRegion.SOUTH_AMERICA -> R.string.region_south_america
        CurrencyRegion.EUROPE -> R.string.region_europe
        CurrencyRegion.AFRICA -> R.string.region_africa
        CurrencyRegion.ASIA -> R.string.region_asia
        CurrencyRegion.OCEANIA -> R.string.region_oceania
    }
