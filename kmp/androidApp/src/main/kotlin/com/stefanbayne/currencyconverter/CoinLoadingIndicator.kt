package com.stefanbayne.currencyconverter

import android.view.LayoutInflater
import android.widget.FrameLayout
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Spins and bobs the decorative coins while the rate request is visible.
 * The adjacent status text announces loading to accessibility services.
 *
 * @author Stefan Bayne
 * @since 2026-12-06
 */
@Composable
internal fun CoinLoadingIndicator() {
    AndroidView(
        modifier = Modifier.size(width = 31.dp, height = 22.dp),
        factory = { context ->
            FrameLayout(context).apply {
                LayoutInflater.from(context).inflate(R.layout.loading_coins, this)
                startLoadingCoins()
            }
        },
        onRelease = { it.stopLoadingCoins() }
    )
}
