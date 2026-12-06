package com.stefanbayne.currencyconverter

import android.animation.ValueAnimator
import android.view.View
import android.view.animation.AnimationUtils
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.constraintlayout.motion.widget.MotionLayout
import androidx.constraintlayout.motion.widget.TransitionAdapter
import androidx.core.view.doOnPreDraw

/**
 * Defines the converter's turns, pulses and coin loops. The views decide when each
 * animation starts and stop the loading animation when its host is released.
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
