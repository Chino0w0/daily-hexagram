package io.github.mossener.dailyhexagram.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import io.github.mossener.dailyhexagram.ui.theme.XuanPaperPalette

/**
 * Subtle layered ink-wash mountain contour lines behind the deep-pine hero card.
 */
@Composable
fun ContourBackdrop(
    modifier: Modifier = Modifier,
    color: Color = XuanPaperPalette.HeroContour.copy(alpha = 0.17f),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.dp.toPx())
        val path = Path()
        for (layer in 0 until 6) {
            val offset = layer * 0.045f
            val baseY = h * (0.72f + offset)
            path.reset()
            path.moveTo(-w * 0.05f, baseY)
            path.quadraticTo(
                w * 0.18f,
                baseY - h * 0.06f,
                w * 0.28f,
                baseY - h * 0.16f,
            )
            path.quadraticTo(
                w * 0.38f,
                baseY - h * 0.24f,
                w * 0.46f,
                baseY - h * 0.17f,
            )
            path.quadraticTo(
                w * 0.56f,
                baseY - h * 0.10f,
                w * 0.66f,
                baseY - h * 0.26f,
            )
            path.quadraticTo(
                w * 0.78f,
                baseY - h * 0.38f,
                w * 0.88f,
                baseY - h * 0.31f,
            )
            path.quadraticTo(
                w * 0.96f,
                baseY - h * 0.27f,
                w * 1.06f,
                baseY - h * 0.40f,
            )
            drawPath(path = path, color = color, style = stroke)
        }
    }
}
