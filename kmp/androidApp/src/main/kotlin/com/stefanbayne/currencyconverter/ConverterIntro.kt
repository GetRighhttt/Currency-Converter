package com.stefanbayne.currencyconverter

import android.animation.ValueAnimator
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.viewinterop.AndroidView
import androidx.constraintlayout.motion.widget.MotionLayout
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Presents the first-launch intro and hosts the coin's XML MotionLayout scene.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
@Composable
internal fun ConverterIntro(onStart: () -> Unit) {
    var canStart by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!canStart) {
            delay(1_500)
            canStart = true
        }
    }
    ConverterPage {
        CoinStage()
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(ConverterLayout.controlGap)
        ) {
            Text(
                stringResource(R.string.intro_title),
                modifier = Modifier.semantics { heading() },
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Text(
                stringResource(R.string.intro_copy),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        ConverterAction(label = R.string.intro_start, enabled = canStart, onClick = onStart)
    }
}

@Composable
internal fun ConverterSplash(onFinish: () -> Unit) {
    ConverterPage {
        CoinStage(isInteractive = false)
    }
    LaunchedEffect(Unit) {
        delay(coinSplashDurationMillis)
        onFinish()
    }
}

@Composable
private fun CoinStage(isInteractive: Boolean = true) {
    val accent = ConverterColors.accent
    val scope = rememberCoroutineScope()
    val halo = remember { Animatable(1f) }
    val motionEnabled = ValueAnimator.areAnimatorsEnabled()
    val coinLabel = stringResource(R.string.pulse_coin)
    Box(Modifier.size(ConverterLayout.coinStage)) {
        Box(
            Modifier.align(Alignment.Center).size(ConverterLayout.coinHalo)
                .graphicsLayer {
                    scaleX = halo.value
                    scaleY = halo.value
                }
                .background(accent.copy(alpha = 0.16f), CircleShape)
        )
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                FrameLayout(context).apply {
                    val scene = LayoutInflater.from(context)
                        .inflate(R.layout.intro_coin, this, false) as MotionLayout
                    addView(scene)
                    scene.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                    if (motionEnabled) scene.loopCoin()
                }
            }
        )
        if (isInteractive && motionEnabled) {
            Box(
                Modifier.align(Alignment.Center).size(ConverterLayout.coinTapArea)
                    .clickable(role = Role.Button) {
                        scope.launch {
                            halo.playCoinHalo()
                        }
                    }
                    .semantics { contentDescription = coinLabel }
            )
        }
    }
}
