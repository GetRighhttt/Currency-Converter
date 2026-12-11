package com.stefanbayne.currencyconverter

import android.animation.ValueAnimator
import android.view.View
import android.view.animation.AnimationUtils
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.constraintlayout.motion.widget.MotionLayout
import androidx.constraintlayout.motion.widget.TransitionAdapter
import androidx.core.view.doOnPreDraw
import kotlin.math.PI
import kotlin.math.cos

internal const val coinSplashDurationMillis = 500L

/**
 * Defines motion for the intro, conversion requests, and map pins.
 * A map shares one animation progress value across its pins.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
internal suspend fun Animatable<Float, AnimationVector1D>.playSwapTurn() {
    snapTo(0f)
    animateTo(360f, tween(durationMillis = 900))
}

internal suspend fun Animatable<Float, AnimationVector1D>.playCoinHalo() {
    snapTo(1.13f)
    animateTo(1f, spring(dampingRatio = 0.55f))
}

internal fun MotionLayout.loopCoin() {
    setTransitionListener(object : TransitionAdapter() {
        override fun onTransitionCompleted(layout: MotionLayout, currentId: Int) {
            if (currentId == R.id.coin_landed) {
                layout.post {
                    if (layout.isAttachedToWindow && ValueAnimator.areAnimatorsEnabled()) {
                        layout.progress = 0f
                        layout.transitionToEnd()
                    }
                }
            }
        }
    })
    doOnPreDraw { transitionToEnd() }
}

internal fun View.startLoadingCoins() {
    if (!ValueAnimator.areAnimatorsEnabled()) return

    findViewById<View>(R.id.loading_coin_left).startAnimation(
        AnimationUtils.loadAnimation(context, R.anim.loading_coin_clockwise)
    )
    findViewById<View>(R.id.loading_coin_right).startAnimation(
        AnimationUtils.loadAnimation(context, R.anim.loading_coin_counterclockwise)
    )
}

internal fun View.stopLoadingCoins() {
    findViewById<View>(R.id.loading_coin_left).clearAnimation()
    findViewById<View>(R.id.loading_coin_right).clearAnimation()
}

@Composable
internal fun rememberMapPulse(): State<Float>? {
    if (!ValueAnimator.areAnimatorsEnabled()) return null
    val transition = rememberInfiniteTransition(label = "Map pins")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1800, easing = LinearEasing)),
        label = "Pin ring progress"
    )
}

internal fun DrawScope.drawUnselectedMapPin(
    progress: Float?,
    index: Int,
    center: Offset,
    diameter: Dp,
    haloDiameter: Dp? = null,
    peakGrowth: Double = 0.12,
) {
    if (haloDiameter != null) {
        drawCircle(Color.Black.copy(alpha = 0.32f), haloDiameter.toPx() / 2, center)
    }
    val scale = if (progress == null) 1f else {
        val phase = progress + index * 0.19
        (1 + peakGrowth * (1 - cos(2 * PI * phase)) / 2).toFloat()
    }
    val radius = diameter.toPx() * scale / 2
    drawCircle(ConverterColors.accent, radius, center)
    drawCircle(
        color = Color.Black.copy(alpha = 0.55f),
        radius = radius - 0.5.dp.toPx(),
        center = center,
        style = Stroke(width = 1.dp.toPx())
    )
}

internal fun Modifier.mapSelectionPulse(progress: State<Float>?): Modifier = drawBehind {
    drawMapSelectionPulse(progress, center)
}

internal fun DrawScope.drawMapSelectionPulse(progress: State<Float>?, center: Offset) {
    val phase = progress?.value ?: 0f
    drawCircle(
        color = ConverterColors.accent.copy(alpha = 0.65f * (1f - phase)),
        radius = 11.dp.toPx() + 10.dp.toPx() * phase,
        center = center,
        style = Stroke(width = 2.dp.toPx())
    )
}
