package io.github.mossener.dailyhexagram.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import io.github.mossener.dailyhexagram.MainActivity
import io.github.mossener.dailyhexagram.core.CalendarGrade
import io.github.mossener.dailyhexagram.data.content.ReadingRepository
import io.github.mossener.dailyhexagram.data.local.DailyHexagramDatabase
import io.github.mossener.dailyhexagram.ui.theme.XuanPaperPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

class DailyHexagramWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(COMPACT_SIZE, WIDE_SIZE),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = withContext(Dispatchers.IO) {
            val today = LocalDate.now()
            val dao = DailyHexagramDatabase.getInstance(context.applicationContext).dayEntryDao()
            val entry = dao.getByDate(today.toString())
            val readingRepo = ReadingRepository(context.applicationContext)
            WidgetStateMapper.map(today, entry, readingRepo)
        }

        provideContent {
            GlanceTheme {
                DailyHexagramWidgetContent(state = state)
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_DESTINATION = "open_destination"
        const val DESTINATION_TODAY = "today"
        const val DESTINATION_CALENDAR = "calendar"

        private val COMPACT_SIZE = DpSize(130.dp, 110.dp)
        private val WIDE_SIZE = DpSize(240.dp, 110.dp)
    }
}

private object WidgetColors {
    val CardBg = ColorProvider(day = XuanPaperPalette.Surface, night = Color(0xFF1C2320))
    val InnerBg = ColorProvider(day = XuanPaperPalette.FigureBg, night = Color(0xFF232B27))
    val Ink = ColorProvider(day = XuanPaperPalette.Ink, night = Color(0xFFEBE7DC))
    val Muted = ColorProvider(day = XuanPaperPalette.Slate, night = Color(0xFFA6B0A8))
    val PineBg = ColorProvider(day = XuanPaperPalette.Pine, night = Color(0xFF162B24))
    val PineText = ColorProvider(day = XuanPaperPalette.HeroText, night = Color(0xFFFFF9E8))
    val SealBg = ColorProvider(day = XuanPaperPalette.Seal, night = Color(0xFFD67259))
    val SealBar = ColorProvider(day = Color(0xFFFFF8E8), night = Color(0xFFFFF8E8))
    val DiagramInk = ColorProvider(day = XuanPaperPalette.FigureInkLine, night = Color(0xFFEBE7DC))
    val QuickPillBg = ColorProvider(day = XuanPaperPalette.LightPine, night = Color(0xFF28342E))
    val QuickPillInk = ColorProvider(day = XuanPaperPalette.Pine, night = Color(0xFFD9E3D1))

    val TagGoodBg = ColorProvider(day = XuanPaperPalette.TagGoodBg, night = Color(0xFF21382A))
    val TagGoodText = ColorProvider(day = XuanPaperPalette.TagGoodText, night = Color(0xFFA7D3B0))
    val TagSmallBg = ColorProvider(day = XuanPaperPalette.TagSmallBg, night = Color(0xFF3A311D))
    val TagSmallText = ColorProvider(day = XuanPaperPalette.TagSmallText, night = Color(0xFFEBD29A))
    val TagBadBg = ColorProvider(day = XuanPaperPalette.TagBadBg, night = Color(0xFF3C231F))
    val TagBadText = ColorProvider(day = XuanPaperPalette.TagBadText, night = Color(0xFFF0B2A5))
}

private fun openDestinationIntent(context: Context, destination: String): Intent =
    Intent(context, MainActivity::class.java).apply {
        action = "io.github.mossener.dailyhexagram.action.OPEN_${destination.uppercase()}"
        putExtra(DailyHexagramWidget.EXTRA_OPEN_DESTINATION, destination)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP
    }

@Composable
private fun DailyHexagramWidgetContent(state: DailyHexagramWidgetState) {
    when (state) {
        is DailyHexagramWidgetState.Uncast -> UncastWidgetContent(state)
        is DailyHexagramWidgetState.Cast -> CastWidgetContent(state)
    }
}

@Composable
private fun UncastWidgetContent(state: DailyHexagramWidgetState.Uncast) {
    val context = LocalContext.current
    val openToday = actionStartActivity(openDestinationIntent(context, DailyHexagramWidget.DESTINATION_TODAY))

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetColors.CardBg)
            .cornerRadius(16.dp)
            .padding(12.dp)
            .clickable(openToday),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            WidgetBrandSeal()
            Spacer(modifier = GlanceModifier.width(8.dp))
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "今日一卦",
                    style = TextStyle(
                        color = WidgetColors.Ink,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
                Text(
                    text = state.dateLabel,
                    style = TextStyle(
                        color = WidgetColors.Muted,
                        fontSize = 11.sp,
                    ),
                    maxLines = 1,
                )
            }
        }

        Spacer(modifier = GlanceModifier.defaultWeight())

        Box(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(WidgetColors.PineBg)
                .cornerRadius(10.dp)
                .padding(horizontal = 12.dp, vertical = 9.dp)
                .clickable(openToday),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "点击起今日卦",
                style = TextStyle(
                    color = WidgetColors.PineText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun CastWidgetContent(state: DailyHexagramWidgetState.Cast) {
    val context = LocalContext.current
    val isWide = LocalSize.current.width >= 210.dp
    val openToday = actionStartActivity(openDestinationIntent(context, DailyHexagramWidget.DESTINATION_TODAY))
    val openCalendar = actionStartActivity(openDestinationIntent(context, DailyHexagramWidget.DESTINATION_CALENDAR))

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetColors.CardBg)
            .cornerRadius(16.dp)
            .padding(12.dp)
            .clickable(openToday),
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            Text(
                text = state.dateLabel,
                style = TextStyle(
                    color = WidgetColors.Muted,
                    fontSize = 11.sp,
                ),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight(),
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            Box(
                modifier = GlanceModifier
                    .background(WidgetColors.QuickPillBg)
                    .cornerRadius(6.dp)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
                    .clickable(openCalendar),
            ) {
                Text(
                    text = "手记",
                    style = TextStyle(
                        color = WidgetColors.QuickPillInk,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(6.dp))

        Row(
            modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            WidgetHexagramDiagram(
                linesTopToBottom = state.linesTopToBottom,
                widthDp = if (isWide) 40 else 32,
            )
            Spacer(modifier = GlanceModifier.width(10.dp))
            Column(modifier = GlanceModifier.defaultWeight()) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Vertical.CenterVertically,
                ) {
                    Text(
                        text = state.hexTitle,
                        style = TextStyle(
                            color = WidgetColors.Ink,
                            fontSize = if (isWide) 17.sp else 15.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight(),
                    )
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    WidgetGradeTag(grade = state.calendarGrade)
                }
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = state.summary,
                    style = TextStyle(
                        color = WidgetColors.Muted,
                        fontSize = 11.sp,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun WidgetBrandSeal() {
    Column(
        modifier = GlanceModifier
            .size(30.dp)
            .background(WidgetColors.SealBg)
            .cornerRadius(5.dp)
            .padding(5.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        WidgetLineBar(isYang = true, barHeightDp = 3, barColor = WidgetColors.SealBar)
        Spacer(modifier = GlanceModifier.height(4.dp))
        WidgetLineBar(isYang = false, barHeightDp = 3, barColor = WidgetColors.SealBar)
        Spacer(modifier = GlanceModifier.height(4.dp))
        WidgetLineBar(isYang = true, barHeightDp = 3, barColor = WidgetColors.SealBar)
    }
}

@Composable
private fun WidgetHexagramDiagram(
    linesTopToBottom: List<Boolean>,
    widthDp: Int,
) {
    Column(
        modifier = GlanceModifier
            .background(WidgetColors.InnerBg)
            .cornerRadius(8.dp)
            .padding(horizontal = 7.dp, vertical = 6.dp)
            .width(widthDp.dp),
    ) {
        linesTopToBottom.forEachIndexed { idx, isYang ->
            WidgetLineBar(
                isYang = isYang,
                barHeightDp = 3,
                barColor = WidgetColors.DiagramInk,
            )
            if (idx < linesTopToBottom.lastIndex) {
                Spacer(modifier = GlanceModifier.height(3.dp))
            }
        }
    }
}

@Composable
private fun WidgetLineBar(
    isYang: Boolean,
    barHeightDp: Int,
    barColor: androidx.glance.unit.ColorProvider,
) {
    if (isYang) {
        Box(
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(barHeightDp.dp)
                .background(barColor)
                .cornerRadius(1.dp),
        ) {}
    } else {
        Row(
            modifier = GlanceModifier.fillMaxWidth().height(barHeightDp.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            Box(
                modifier = GlanceModifier
                    .defaultWeight()
                    .height(barHeightDp.dp)
                    .background(barColor)
                    .cornerRadius(1.dp),
            ) {}
            Spacer(modifier = GlanceModifier.width(4.dp))
            Box(
                modifier = GlanceModifier
                    .defaultWeight()
                    .height(barHeightDp.dp)
                    .background(barColor)
                    .cornerRadius(1.dp),
            ) {}
        }
    }
}

@Composable
private fun WidgetGradeTag(grade: CalendarGrade) {
    val (bg, fg) = when (grade) {
        CalendarGrade.GOOD -> WidgetColors.TagGoodBg to WidgetColors.TagGoodText
        CalendarGrade.SMALL_GOOD -> WidgetColors.TagSmallBg to WidgetColors.TagSmallText
        CalendarGrade.BAD -> WidgetColors.TagBadBg to WidgetColors.TagBadText
    }
    Box(
        modifier = GlanceModifier
            .background(bg)
            .cornerRadius(4.dp)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = grade.label,
            style = TextStyle(
                color = fg,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
        )
    }
}
