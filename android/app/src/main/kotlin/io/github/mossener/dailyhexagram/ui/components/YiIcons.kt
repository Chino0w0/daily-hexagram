package io.github.mossener.dailyhexagram.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object YiIcons {
    private val strokeBrush = SolidColor(Color.Black)

    val Today: ImageVector by lazy {
        strokeIcon("YiToday") {
            moveTo(3f, 17f); horizontalLineToRelative(18f)
            moveTo(6f, 20f); horizontalLineToRelative(12f)
            moveTo(5.5f, 14f)
            arcTo(6.5f, 6.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 18.5f, 14f)
            moveTo(12f, 2f); verticalLineToRelative(3f)
            moveTo(3.3f, 7.8f); lineToRelative(2f, 1.3f)
            moveTo(20.7f, 7.8f); lineToRelative(-2f, 1.3f)
        }
    }

    val Book: ImageVector by lazy {
        strokeIcon("YiBook") {
            moveTo(12f, 6.5f)
            curveToRelative(-2.5f, -2.2f, -6.2f, -2.7f, -9f, -2f)
            verticalLineToRelative(14f)
            curveToRelative(3.3f, -0.8f, 6.5f, -0.2f, 9f, 2f)
            curveToRelative(2.5f, -2.2f, 5.7f, -2.8f, 9f, -2f)
            verticalLineToRelative(-14f)
            curveToRelative(-2.8f, -0.7f, -6.5f, -0.2f, -9f, 2f)
            close()
            moveTo(12f, 6.5f); verticalLineToRelative(14f)
        }
    }

    val Calendar: ImageVector by lazy {
        strokeIcon("YiCalendar") {
            moveTo(5f, 5f)
            horizontalLineTo(19f)
            arcTo(2f, 2f, 0f, false, true, 21f, 7f)
            verticalLineTo(19f)
            arcTo(2f, 2f, 0f, false, true, 19f, 21f)
            horizontalLineTo(5f)
            arcTo(2f, 2f, 0f, false, true, 3f, 19f)
            verticalLineTo(7f)
            arcTo(2f, 2f, 0f, false, true, 5f, 5f)
            close()
            moveTo(7f, 3f); verticalLineToRelative(4f)
            moveTo(17f, 3f); verticalLineToRelative(4f)
            moveTo(3f, 10f); horizontalLineToRelative(18f)
            moveTo(8f, 14f); horizontalLineToRelative(2f)
            moveTo(13f, 14f); horizontalLineToRelative(2f)
        }
    }

    val Draw: ImageVector by lazy {
        strokeIcon("YiDraw") {
            moveTo(20.8f, 12f)
            arcTo(8.8f, 8.8f, 0f, true, true, 3.2f, 12f)
            arcTo(8.8f, 8.8f, 0f, true, true, 20.8f, 12f)
            close()
            moveTo(12f, 8f)
            lineToRelative(4f, 4f)
            lineToRelative(-4f, 4f)
            lineToRelative(-4f, -4f)
            close()
        }
    }

    val Pen: ImageVector by lazy {
        strokeIcon("YiPen") {
            moveTo(4.2f, 16.1f)
            lineToRelative(-1f, 4.6f)
            lineToRelative(4.7f, -1f)
            lineToRelative(12f, -12f)
            arcTo(2.6f, 2.6f, 0f, false, false, 16.3f, 4.1f)
            close()
            moveTo(14f, 6.3f); lineToRelative(3.6f, 3.6f)
        }
    }

    val Branch: ImageVector by lazy {
        strokeIcon("YiBranch") {
            moveTo(8f, 5f); arcTo(2f, 2f, 0f, true, true, 4f, 5f); arcTo(2f, 2f, 0f, true, true, 8f, 5f); close()
            moveTo(8f, 19f); arcTo(2f, 2f, 0f, true, true, 4f, 19f); arcTo(2f, 2f, 0f, true, true, 8f, 19f); close()
            moveTo(20f, 6f); arcTo(2f, 2f, 0f, true, true, 16f, 6f); arcTo(2f, 2f, 0f, true, true, 20f, 6f); close()
            moveTo(6f, 7f); verticalLineToRelative(10f)
            moveTo(6f, 14f); horizontalLineToRelative(2f)
            curveToRelative(4.5f, 0f, 8f, -2f, 9.4f, -6f)
        }
    }

    val Lines: ImageVector by lazy {
        strokeIcon("YiLines") {
            moveTo(3f, 5f); horizontalLineToRelative(18f)
            moveTo(3f, 10f); horizontalLineToRelative(6f)
            moveTo(15f, 10f); horizontalLineToRelative(6f)
            moveTo(3f, 15f); horizontalLineToRelative(18f)
            moveTo(3f, 20f); horizontalLineToRelative(6f)
            moveTo(15f, 20f); horizontalLineToRelative(6f)
        }
    }

    val Read: ImageVector by lazy {
        strokeIcon("YiRead") {
            moveTo(4f, 5f); horizontalLineToRelative(8f)
            moveTo(4f, 9f); horizontalLineToRelative(6f)
            moveTo(15f, 5f); horizontalLineToRelative(5f)
            moveTo(4f, 15f); horizontalLineToRelative(16f)
            moveTo(4f, 19f); horizontalLineToRelative(12f)
            moveTo(16f, 7f); lineToRelative(4f, 2f); lineToRelative(-4f, 2f)
        }
    }

    val Right: ImageVector by lazy {
        strokeIcon("YiRight") {
            moveTo(9.5f, 5.5f); lineToRelative(6.5f, 6.5f); lineToRelative(-6.5f, 6.5f)
        }
    }

    val Down: ImageVector by lazy {
        strokeIcon("YiDown") {
            moveTo(5.5f, 9.5f); lineToRelative(6.5f, 6.5f); lineToRelative(6.5f, -6.5f)
        }
    }

    val Search: ImageVector by lazy {
        strokeIcon("YiSearch") {
            moveTo(17f, 10.5f)
            arcTo(6.5f, 6.5f, 0f, true, true, 4f, 10.5f)
            arcTo(6.5f, 6.5f, 0f, true, true, 17f, 10.5f)
            close()
            moveTo(15.5f, 15.5f); lineToRelative(5f, 5f)
        }
    }

    val Back: ImageVector by lazy {
        strokeIcon("YiBack") {
            moveTo(9f, 5f); lineToRelative(-6f, 6f); lineToRelative(6f, 6f)
            moveTo(4f, 11f); horizontalLineToRelative(9f)
            curveToRelative(4.2f, 0f, 7f, 2.5f, 7f, 7f)
        }
    }

    val Close: ImageVector by lazy {
        strokeIcon("YiClose") {
            moveTo(6f, 6f); lineTo(18f, 18f)
            moveTo(18f, 6f); lineTo(6f, 18f)
        }
    }

    val Settings: ImageVector by lazy {
        strokeIcon("YiSettings") {
            moveTo(15.2f, 12f)
            arcTo(3.2f, 3.2f, 0f, true, true, 8.8f, 12f)
            arcTo(3.2f, 3.2f, 0f, true, true, 15.2f, 12f)
            close()
            moveTo(12f, 3f); verticalLineToRelative(2.2f)
            moveTo(12f, 18.8f); verticalLineToRelative(2.2f)
            moveTo(3f, 12f); horizontalLineToRelative(2.2f)
            moveTo(18.8f, 12f); horizontalLineToRelative(2.2f)
            moveTo(5.6f, 5.6f); lineToRelative(1.6f, 1.6f)
            moveTo(16.8f, 16.8f); lineToRelative(1.6f, 1.6f)
            moveTo(18.4f, 5.6f); lineToRelative(-1.6f, 1.6f)
            moveTo(7.2f, 16.8f); lineToRelative(-1.6f, 1.6f)
        }
    }

    private inline fun strokeIcon(
        name: String,
        crossinline block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = null,
            stroke = strokeBrush,
            strokeLineWidth = 1.7f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block,
        )
    }.build()
}
