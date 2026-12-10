package io.github.mossener.dailyhexagram.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mossener.dailyhexagram.core.HexagramEngine
import io.github.mossener.dailyhexagram.ui.theme.XuanPaperPalette

/**
 * Shared hexagram line bar primitive: solid for Yang ('1'), 42%/16%/42% split for Yin ('0').
 */
@Composable
fun HexagramLineBar(
    isYang: Boolean,
    color: Color,
    barHeight: Dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.height(barHeight)) {
        val w = size.width
        val h = size.height
        val radius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
        if (isYang) {
            drawRoundRect(
                color = color,
                topLeft = Offset.Zero,
                size = Size(w, h),
                cornerRadius = radius,
            )
        } else {
            val segWidth = w * 0.42f
            drawRoundRect(
                color = color,
                topLeft = Offset.Zero,
                size = Size(segWidth, h),
                cornerRadius = radius,
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(w - segWidth, 0f),
                size = Size(segWidth, h),
                cornerRadius = radius,
            )
        }
    }
}

/**
 * Interactive 6-line hexagram diagram rendered strictly top-to-bottom (`5 downTo 0`, 上爻 down to 初爻).
 * Each line row is at least 48dp tall for reliable touch accessibility.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HexagramDiagram(
    bits: String,
    onFlipLine: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    require(bits.length == 6 && bits.all { it == '0' || it == '1' }) {
        "HexagramDiagram requires 6-bit string, got: $bits"
    }
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(XuanPaperPalette.FigureBg)
            .border(1.dp, XuanPaperPalette.FigureBorder, shape)
            .padding(horizontal = 7.dp, vertical = 7.dp),
    ) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 3.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "卦画",
                color = XuanPaperPalette.FigureTitle,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = "点爻翻转",
                color = XuanPaperPalette.FigureCaption,
                fontFamily = FontFamily.SansSerif,
                fontSize = 10.sp,
            )
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            for (index in 5 downTo 0) {
                val isYang = bits[index] == '1'
                val label = HexagramEngine.lineLabel(bits, index)
                val positionName = HexagramEngine.linePositionName(index)
                val polarity = HexagramEngine.polarityName(bits[index])
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val rowBg = if (isPressed) XuanPaperPalette.FigurePressedBg else Color.Transparent
                val barColor = if (isPressed) XuanPaperPalette.Seal else XuanPaperPalette.FigureInkLine

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(rowBg)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Button,
                            onClick = { onFlipLine(index) },
                        )
                        .semantics {
                            contentDescription = "翻转${positionName}，${label}，${polarity}爻"
                        }
                        .testTag("hexagram_line_$index")
                        .padding(horizontal = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = label,
                        color = XuanPaperPalette.FigureLineName,
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 11.sp,
                        modifier = Modifier.widthIn(min = 25.dp),
                    )
                    HexagramLineBar(
                        isYang = isYang,
                        color = barColor,
                        barHeight = 7.dp,
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(min = 24.dp),
                    )
                    Text(
                        text = polarity,
                        color = XuanPaperPalette.FigureLineName,
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 10.sp,
                        textAlign = TextAlign.End,
                        modifier = Modifier.widthIn(min = 14.dp),
                    )
                }
            }
        }
    }
}

/**
 * Compact non-interactive thumbnail rendered top-to-bottom (`5 downTo 0`) for the 64-hexagram grid.
 */
@Composable
fun MiniHexagram(
    bits: String,
    modifier: Modifier = Modifier,
) {
    require(bits.length == 6 && bits.all { it == '0' || it == '1' }) {
        "MiniHexagram requires 6-bit string, got: $bits"
    }
    Column(
        modifier = modifier
            .width(32.dp)
            .clearAndSetSemantics {},
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        for (index in 5 downTo 0) {
            HexagramLineBar(
                isYang = bits[index] == '1',
                color = XuanPaperPalette.FigureInkLine,
                barHeight = 3.dp,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
