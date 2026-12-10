package io.github.mossener.dailyhexagram.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.mossener.dailyhexagram.ui.theme.XuanColors

/**
 * Vermilion seal mark echoing the prototype's Li trigram stamp (`#9B442E` badge with cream bars).
 */
@Composable
fun BrandSealIcon(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
) {
    val colors = XuanColors
    val shape = RoundedCornerShape(5.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(colors.brandSealBg)
            .border(1.dp, Color(0x1A000000), shape)
            .padding(size * 0.18f),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val barColor = colors.brandSealBar
            val barHeight = h * (3f / 16f)

            // Top solid bar (M3 4h18v3H3z mapped to 18x16 inner box)
            drawRect(
                color = barColor,
                topLeft = Offset(0f, 0f),
                size = Size(w, barHeight),
            )
            // Middle split bar (yin)
            val midY = (h - barHeight) / 2f
            val segWidth = w * (7f / 18f)
            drawRect(
                color = barColor,
                topLeft = Offset(0f, midY),
                size = Size(segWidth, barHeight),
            )
            drawRect(
                color = barColor,
                topLeft = Offset(w - segWidth, midY),
                size = Size(segWidth, barHeight),
            )
            // Bottom solid bar
            drawRect(
                color = barColor,
                topLeft = Offset(0f, h - barHeight),
                size = Size(w, barHeight),
            )
        }
    }
}
