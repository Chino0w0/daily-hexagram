package io.github.mossener.dailyhexagram.ui.detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mossener.dailyhexagram.core.Hexagram
import io.github.mossener.dailyhexagram.core.HexagramEngine
import io.github.mossener.dailyhexagram.core.RelationKind
import io.github.mossener.dailyhexagram.ui.components.ContourBackdrop
import io.github.mossener.dailyhexagram.ui.components.GradeTag
import io.github.mossener.dailyhexagram.ui.components.HexagramDiagram
import io.github.mossener.dailyhexagram.ui.components.YiIcons
import io.github.mossener.dailyhexagram.ui.components.chineseOrdinal
import io.github.mossener.dailyhexagram.ui.components.openHttpsUrl
import io.github.mossener.dailyhexagram.ui.navigation.ActiveDetailState
import io.github.mossener.dailyhexagram.ui.navigation.ReadingMethod
import io.github.mossener.dailyhexagram.ui.navigation.TrailNode
import io.github.mossener.dailyhexagram.ui.theme.ClassicQuoteStyle
import io.github.mossener.dailyhexagram.ui.theme.XuanPaperPalette
import kotlin.math.roundToInt

@Composable
fun HexagramDetailScreen(
    detail: ActiveDetailState,
    scrollToYaociTrigger: Int,
    scrollToTopTrigger: Int,
    onDrawToday: () -> Unit,
    onGoToJournalToday: () -> Unit,
    onReturnToToday: () -> Unit,
    onPopBack: () -> Unit,
    onFlipLine: (Int) -> Unit,
    onSelectMethod: (ReadingMethod) -> Unit,
    onToggleYaoci: () -> Unit,
    onExpandYaociAndScroll: () -> Unit,
    onOpenRelation: (RelationKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    var yaociTopY by remember { mutableIntStateOf(0) }
    var handledTopTrigger by remember { mutableIntStateOf(scrollToTopTrigger) }
    var handledYaociTrigger by remember { mutableIntStateOf(scrollToYaociTrigger) }

    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > handledTopTrigger) {
            handledTopTrigger = scrollToTopTrigger
            scrollState.scrollTo(0)
        }
    }

    LaunchedEffect(scrollToYaociTrigger) {
        if (scrollToYaociTrigger > handledYaociTrigger) {
            handledYaociTrigger = scrollToYaociTrigger
            scrollState.animateScrollTo(yaociTopY)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 14.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DetailLeadHeader(
            detail = detail,
            onDrawToday = onDrawToday,
            onGoToJournalToday = onGoToJournalToday,
            onReturnToToday = onReturnToToday,
        )

        SourcePathBanner(
            detail = detail,
            onPopBack = onPopBack,
        )

        HeroHexagramCard(
            detail = detail,
            onFlipLine = onFlipLine,
            onExpandYaociAndScroll = onExpandYaociAndScroll,
        )

        FourReadingsCard(
            detail = detail,
            onSelectMethod = onSelectMethod,
        )

        Box(
            modifier = Modifier.onGloballyPositioned { coordinates ->
                yaociTopY = coordinates.positionInParent().y.roundToInt()
            },
        ) {
            YaociCard(
                detail = detail,
                onToggle = onToggleYaoci,
            )
        }

        RelatedHexagramsCard(
            hexagram = detail.hexagram,
            onOpenRelation = onOpenRelation,
        )

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun DetailLeadHeader(
    detail: ActiveDetailState,
    onDrawToday: () -> Unit,
    onGoToJournalToday: () -> Unit,
    onReturnToToday: () -> Unit,
) {
    val title = if (detail.isNormalTodayView) "今日一卦" else "卦象详解"
    val note = when {
        detail.isNormalTodayView && detail.activeNode is TrailNode.Sample ->
            "下方是同人示例。每日可起一卦，存入日历。"

        detail.isNormalTodayView && detail.activeNode is TrailNode.Daily ->
            "今天的本卦已存入日历，随时可以回来续写。"

        else -> "读此卦的原文、六爻与关联卦。"
    }

    val largeFont = LocalDensity.current.fontScale >= 1.35f

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val stackVertically = largeFont && maxWidth < 400.dp
        val leadInfo: @Composable (Modifier) -> Unit = { colModifier ->
            Column(
                modifier = colModifier,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = YiIcons.Calendar,
                        contentDescription = null,
                        tint = XuanPaperPalette.Seal,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = detail.contextDateLabel,
                        color = XuanPaperPalette.Seal,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    text = title,
                    color = XuanPaperPalette.Ink,
                    style = MaterialTheme.typography.displaySmall,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = note,
                    color = XuanPaperPalette.Slate,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        val leadAction: @Composable () -> Unit = {
            when {
                detail.isNormalTodayView && detail.activeNode is TrailNode.Sample -> {
                    Button(
                        onClick = onDrawToday,
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = XuanPaperPalette.Seal,
                            contentColor = Color(0xFFFFFAF1),
                        ),
                    ) {
                        Icon(
                            imageVector = YiIcons.Draw,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("起今日卦", fontSize = 13.sp, maxLines = 1)
                    }
                }

                detail.isNormalTodayView && detail.activeNode is TrailNode.Daily -> {
                    Button(
                        onClick = onGoToJournalToday,
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = XuanPaperPalette.Seal,
                            contentColor = Color(0xFFFFFAF1),
                        ),
                    ) {
                        Icon(
                            imageVector = YiIcons.Pen,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("写今日手记", fontSize = 13.sp, maxLines = 1)
                    }
                }

                else -> {
                    OutlinedButton(
                        onClick = onReturnToToday,
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.heightIn(min = 48.dp),
                        border = BorderStroke(1.dp, XuanPaperPalette.Line),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = XuanPaperPalette.Surface,
                            contentColor = XuanPaperPalette.Ink,
                        ),
                    ) {
                        Icon(
                            imageVector = YiIcons.Today,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("回到今日", fontSize = 13.sp, maxLines = 1)
                    }
                }
            }
        }

        if (stackVertically) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                leadInfo(Modifier.fillMaxWidth())
                leadAction()
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                leadInfo(
                    Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                )
                leadAction()
            }
        }
    }
}

@Composable
private fun SourcePathBanner(
    detail: ActiveDetailState,
    onPopBack: () -> Unit,
) {
    val active = detail.activeNode
    val showBanner = detail.trailSize > 1 || active is TrailNode.Catalog || active is TrailNode.Record
    if (!showBanner) return

    val prev = detail.previousHexagram
    val (title, desc, backLabel) = when {
        detail.trailSize > 1 && prev != null && active is TrailNode.Flip -> {
            val posName = HexagramEngine.linePositionName(active.lineIndex)
            val fromPol = HexagramEngine.polarityName(prev.bits[active.lineIndex])
            val toPol = HexagramEngine.polarityName(detail.hexagram.bits[active.lineIndex])
            Triple(
                "${prev.title} → 翻$posName → ${detail.hexagram.title}",
                "只把${posName}由${fromPol}变${toPol}，其余五爻保持原样。",
                "返回${prev.name}",
            )
        }

        detail.trailSize > 1 && prev != null && active is TrailNode.Relation -> {
            val how = relationHow(active.kind)
            val suffix = if (detail.hexagram.id == prev.id) {
                "此卦变换后卦象相同。"
            } else {
                "所得为上${detail.hexagram.upper.chineseName}、下${detail.hexagram.lower.chineseName}。"
            }
            Triple(
                "${prev.title} → ${active.kind.displayName} → ${detail.hexagram.title}",
                "$how$suffix",
                "返回${prev.name}",
            )
        }

        active is TrailNode.Catalog -> Triple(
            "来自六十四卦",
            "自由查阅，不计入日历。",
            "返回卦库",
        )

        active is TrailNode.Record -> Triple(
            "${active.localDate} 的本卦",
            "查阅历史卦象和解读。",
            "返回日历",
        )

        else -> return
    }

    val largeFont = LocalDensity.current.fontScale >= 1.35f

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("source_path_banner"),
        shape = RoundedCornerShape(7.dp),
        color = XuanPaperPalette.SourceBannerBg,
        border = BorderStroke(1.dp, XuanPaperPalette.SourceBannerBorder),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            val stackBanner = largeFont && maxWidth < 380.dp
            val bannerText: @Composable (Modifier) -> Unit = { colModifier ->
                Column(
                    modifier = colModifier.semantics(mergeDescendants = true) {
                        liveRegion = LiveRegionMode.Polite
                    },
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = title,
                        color = XuanPaperPalette.SourceBannerText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    )
                    Text(
                        text = desc,
                        color = XuanPaperPalette.SourceBannerText,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    )
                }
            }
            val bannerBack: @Composable () -> Unit = {
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .widthIn(min = 48.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(role = Role.Button, onClick = onPopBack)
                        .semantics { contentDescription = backLabel }
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = YiIcons.Back,
                        contentDescription = null,
                        tint = XuanPaperPalette.Seal,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = backLabel,
                        color = XuanPaperPalette.Seal,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 1,
                    )
                }
            }

            if (stackBanner) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    bannerText(Modifier.fillMaxWidth())
                    bannerBack()
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    bannerText(
                        Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                    )
                    bannerBack()
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroHexagramCard(
    detail: ActiveDetailState,
    onFlipLine: (Int) -> Unit,
    onExpandYaociAndScroll: () -> Unit,
) {
    val hex = detail.hexagram
    val stateLabel = when (val active = detail.activeNode) {
        is TrailNode.Sample -> "同人示例"
        is TrailNode.Daily -> "今日本卦"
        is TrailNode.Catalog -> "卦库查阅"
        is TrailNode.Record -> "手记本卦"
        is TrailNode.Flip -> "翻爻所得"
        is TrailNode.Relation -> "${active.kind.displayName}查阅"
    }
    val summaryText = detail.reading.summary.ifBlank {
        detail.reading.guaNote.ifBlank { "此卦的白话总结待补。" }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(XuanPaperPalette.Pine),
    ) {
        ContourBackdrop(
            modifier = Modifier
                .matchParentSize(),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val largeFont = LocalDensity.current.fontScale >= 1.35f
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val stackVertically = maxWidth < 250.dp || (largeFont && maxWidth < 360.dp)
                if (stackVertically) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        HeroIntroSection(
                            stateLabel = stateLabel,
                            hexagram = hex,
                            shownDayGrade = detail.shownDayGrade,
                            onExpandYaociAndScroll = onExpandYaociAndScroll,
                        )
                        HexagramDiagram(
                            bits = hex.bits,
                            onFlipLine = onFlipLine,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else {
                    val diagramWidth = (maxWidth * 0.44f).coerceIn(134.dp, 200.dp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HeroIntroSection(
                            stateLabel = stateLabel,
                            hexagram = hex,
                            shownDayGrade = detail.shownDayGrade,
                            onExpandYaociAndScroll = onExpandYaociAndScroll,
                            modifier = Modifier.weight(1f),
                        )
                        HexagramDiagram(
                            bits = hex.bits,
                            onFlipLine = onFlipLine,
                            modifier = Modifier.width(diagramWidth),
                        )
                    }
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = XuanPaperPalette.HeroSummaryDivider,
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = YiIcons.Read,
                        contentDescription = null,
                        tint = XuanPaperPalette.HeroSummaryTitle,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = "白话总结",
                        color = XuanPaperPalette.HeroSummaryTitle,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                    )
                }
                Text(
                    text = summaryText,
                    color = XuanPaperPalette.HeroSummaryBody,
                    fontSize = 14.sp,
                    lineHeight = 23.sp,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroIntroSection(
    stateLabel: String,
    hexagram: Hexagram,
    shownDayGrade: String?,
    onExpandYaociAndScroll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            val liveAnnouncement = buildString {
                append(stateLabel)
                append("，")
                append(hexagram.title)
                if (!shownDayGrade.isNullOrBlank()) {
                    append("，日签 · ")
                    append(shownDayGrade)
                }
            }
            Row(
                modifier = Modifier
                    .border(
                        width = 1.dp,
                        color = XuanPaperPalette.HeroStateBorder,
                        shape = RoundedCornerShape(4.dp),
                    )
                    .semantics(mergeDescendants = true) {
                        liveRegion = LiveRegionMode.Polite
                        contentDescription = liveAnnouncement
                    }
                    .padding(horizontal = 7.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(XuanPaperPalette.HeroStateDot),
                )
                Text(
                    text = stateLabel,
                    color = XuanPaperPalette.HeroText,
                    fontSize = 11.sp,
                )
            }

            Text(
                text = "第${chineseOrdinal(hexagram.id)}卦",
                color = XuanPaperPalette.HeroMeta,
                fontSize = 12.sp,
            )

            if (!shownDayGrade.isNullOrBlank()) {
                GradeTag(text = "日签 · $shownDayGrade")
            }
        }

        Text(
            text = hexagram.title,
            color = XuanPaperPalette.HeroText,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp,
            lineHeight = 40.sp,
            modifier = Modifier
                .semantics { heading() }
                .testTag("hero_hexagram_title"),
        )

        Text(
            text = "上卦 · ${hexagram.upper.chineseName} / 下卦 · ${hexagram.lower.chineseName}",
            color = XuanPaperPalette.HeroTrigrams,
            fontSize = 13.sp,
        )

        val underlineColor = XuanPaperPalette.HeroYaoLink.copy(alpha = 0.5f)
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(4.dp))
                .clickable(role = Role.Button, onClick = onExpandYaociAndScroll)
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                modifier = Modifier
                    .padding(vertical = 4.dp)
                    .drawBehind {
                        val y = size.height - 2.dp.toPx()
                        drawLine(
                            color = underlineColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx(),
                        )
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "读六爻爻辞",
                    color = XuanPaperPalette.HeroYaoLink,
                    fontSize = 13.sp,
                )
                Icon(
                    imageVector = YiIcons.Down,
                    contentDescription = null,
                    tint = XuanPaperPalette.HeroYaoLink,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

@Composable
private fun FourReadingsCard(
    detail: ActiveDetailState,
    onSelectMethod: (ReadingMethod) -> Unit,
) {
    var sourcesExpanded by rememberSaveable { mutableStateOf(false) }
    val reading = detail.reading
    val hex = detail.hexagram
    val context = LocalContext.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = XuanPaperPalette.Surface,
        border = BorderStroke(1.dp, XuanPaperPalette.Line),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = YiIcons.Book,
                    contentDescription = null,
                    tint = XuanPaperPalette.Seal,
                    modifier = Modifier.size(19.dp),
                )
                Text(
                    text = "四种解读",
                    color = XuanPaperPalette.Ink,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
            }

            val largeFont = LocalDensity.current.fontScale >= 1.35f
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val twoRows = largeFont && maxWidth < 380.dp
                val tabRows = if (twoRows) ReadingMethod.entries.chunked(2) else listOf(ReadingMethod.entries)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(XuanPaperPalette.TabTrackBg)
                        .padding(3.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    tabRows.forEach { rowMethods ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            rowMethods.forEach { method ->
                                val isSelected = detail.selectedMethod == method
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (isSelected) XuanPaperPalette.Surface else Color.Transparent)
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(
                                                    1.dp,
                                                    XuanPaperPalette.TabSelectedBorder,
                                                    RoundedCornerShape(4.dp),
                                                )
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .clickable { onSelectMethod(method) }
                                        .semantics {
                                            selected = isSelected
                                            role = Role.Tab
                                        }
                                        .padding(horizontal = 4.dp, vertical = 4.dp)
                                        .testTag("reading_tab_${method.name}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = method.label,
                                        color = if (isSelected) XuanPaperPalette.Seal else XuanPaperPalette.Slate,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (detail.selectedMethod) {
                    ReadingMethod.GUA -> {
                        Text(
                            text = "卦辞 · 原文",
                            color = XuanPaperPalette.Muted,
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Text(
                            text = reading.gua.ifBlank { "此处暂缺。" },
                            color = XuanPaperPalette.Ink,
                            style = ClassicQuoteStyle,
                        )
                        if (reading.guaNote.isNotBlank()) {
                            HorizontalDivider(color = XuanPaperPalette.SubtleDivider)
                            Text(
                                text = "白话",
                                color = XuanPaperPalette.Muted,
                                style = MaterialTheme.typography.labelMedium,
                            )
                            Text(
                                text = reading.guaNote,
                                color = XuanPaperPalette.Slate,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }

                    ReadingMethod.TUAN -> {
                        Text(
                            text = "彖传 · 原文",
                            color = XuanPaperPalette.Muted,
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Text(
                            text = reading.tuan.ifBlank { "此处暂缺。" },
                            color = XuanPaperPalette.Ink,
                            style = ClassicQuoteStyle,
                        )
                    }

                    ReadingMethod.XIANG -> {
                        Text(
                            text = "大象传 · 原文",
                            color = XuanPaperPalette.Muted,
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Text(
                            text = reading.xiang.ifBlank { "此处暂缺。" },
                            color = XuanPaperPalette.Ink,
                            style = ClassicQuoteStyle,
                        )
                        if (reading.xiangNote.isNotBlank()) {
                            HorizontalDivider(color = XuanPaperPalette.SubtleDivider)
                            Text(
                                text = "白话",
                                color = XuanPaperPalette.Muted,
                                style = MaterialTheme.typography.labelMedium,
                            )
                            Text(
                                text = reading.xiangNote,
                                color = XuanPaperPalette.Slate,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }

                    ReadingMethod.HELOU -> {
                        val isSample = hex.id == TrailNode.DEFAULT_SAMPLE_HEX_ID
                        val sourceLabel = if (isSample) {
                            "同人示例 · 河洛理数"
                        } else {
                            reading.heluoSource.ifBlank { "邵雍解 · 编辑转述" }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = sourceLabel,
                                color = XuanPaperPalette.Muted,
                                style = MaterialTheme.typography.labelMedium,
                            )
                            GradeTag(grade = reading.heluoTag)
                        }
                        Text(
                            text = reading.heluoText.ifBlank { "此卦的河洛资料尚待校核。" },
                            color = if (isSample) XuanPaperPalette.Ink else XuanPaperPalette.Slate,
                            style = if (isSample) ClassicQuoteStyle else MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }

            HorizontalDivider(color = XuanPaperPalette.DashedDivider)

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(role = Role.Button) { sourcesExpanded = !sourcesExpanded }
                        .semantics {
                            stateDescription = if (sourcesExpanded) "已展开" else "已收起"
                        }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "内容出处与评级",
                        color = XuanPaperPalette.Slate,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Icon(
                        imageVector = YiIcons.Down,
                        contentDescription = if (sourcesExpanded) "收起出处" else "展开出处",
                        tint = XuanPaperPalette.Muted,
                        modifier = Modifier
                            .size(14.dp)
                            .rotate(if (sourcesExpanded) 180f else 0f),
                    )
                }

                AnimatedVisibility(visible = sourcesExpanded) {
                    val linkStyle = TextLinkStyles(
                        style = SpanStyle(
                            color = XuanPaperPalette.Seal,
                            textDecoration = TextDecoration.Underline,
                        ),
                    )
                    val licenseUrl = detail.license.url
                    val wikisourceUrl = reading.sourceUrl.ifBlank { detail.license.sourceUrl }

                    val attributionText: AnnotatedString = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = XuanPaperPalette.Slate)) {
                            append("经传原文：")
                        }
                        withLink(
                            LinkAnnotation.Clickable(
                                tag = "wikisource",
                                styles = linkStyle,
                                linkInteractionListener = { openHttpsUrl(context, wikisourceUrl) },
                            ),
                        ) {
                            append("《周易》本卦原文")
                        }
                        append("由中文维基文库贡献者录校，本页据简体本整理。数字转录、标点及相应整理按 ")
                        withLink(
                            LinkAnnotation.Clickable(
                                tag = "license",
                                styles = linkStyle,
                                linkInteractionListener = { openHttpsUrl(context, licenseUrl) },
                            ),
                        ) {
                            append(detail.license.name)
                        }
                        append(" 分享。\n\n")

                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = XuanPaperPalette.Slate)) {
                            append("解读：")
                        }
                        if (hex.id == TrailNode.DEFAULT_SAMPLE_HEX_ID) {
                            append("同人的白话与河洛说明采用需求给定的范例；交互参考")
                            withLink(
                                LinkAnnotation.Clickable(
                                    tag = "reference",
                                    styles = linkStyle,
                                    linkInteractionListener = {
                                        openHttpsUrl(context, "https://nayi.net/hans/daily-hexagram")
                                    },
                                ),
                            ) {
                                append("每日一卦参考页")
                            }
                            append("。")
                        } else {
                            append("第四栏据")
                            if (reading.heluoUrl.isNotBlank()) {
                                withLink(
                                    LinkAnnotation.Clickable(
                                        tag = "heluo",
                                        styles = linkStyle,
                                        linkInteractionListener = { openHttpsUrl(context, reading.heluoUrl) },
                                    ),
                                ) {
                                    append("分卦资料")
                                }
                            } else {
                                append("分卦资料")
                            }
                            append("作现代转述。")
                            if (reading.heluoGradeUrl.isNotBlank()) {
                                append("可查")
                                withLink(
                                    LinkAnnotation.Clickable(
                                        tag = "heluo_grade",
                                        styles = linkStyle,
                                        linkInteractionListener = { openHttpsUrl(context, reading.heluoGradeUrl) },
                                    ),
                                ) {
                                    append("卦评资料")
                                }
                                append("。")
                            }
                        }
                        append("白话总结由本项目编写。\n\n")

                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = XuanPaperPalette.Slate)) {
                            append("日签：")
                        }
                        append("吉、小吉、凶为本项目的日历分档；个人自评由记录者自行填写。")
                    }

                    Text(
                        text = attributionText,
                        color = XuanPaperPalette.Muted,
                        fontSize = 12.sp,
                        lineHeight = 19.sp,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun YaociCard(
    detail: ActiveDetailState,
    onToggle: () -> Unit,
) {
    val hex = detail.hexagram
    val reading = detail.reading
    val extraLabel = when (hex.id) {
        1 -> "用九"
        2 -> "用六"
        else -> null
    }
    val extraText = reading.yong?.takeIf { it.isNotBlank() }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("yaoci_card"),
        shape = RoundedCornerShape(8.dp),
        color = XuanPaperPalette.Surface,
        border = BorderStroke(1.dp, XuanPaperPalette.Line),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClick = onToggle)
                    .semantics {
                        stateDescription = if (detail.yaociExpanded) "已展开" else "已收起"
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FlowRow(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = YiIcons.Lines,
                            contentDescription = null,
                            tint = XuanPaperPalette.Seal,
                            modifier = Modifier.size(19.dp),
                        )
                        Text(
                            text = "六爻爻辞",
                            color = XuanPaperPalette.Ink,
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.semantics { heading() },
                        )
                    }
                    Text(
                        text = "初爻至上爻",
                        color = XuanPaperPalette.Muted,
                        fontSize = 12.sp,
                    )
                }
                Icon(
                    imageVector = YiIcons.Down,
                    contentDescription = if (detail.yaociExpanded) "收起六爻爻辞" else "展开六爻爻辞",
                    tint = XuanPaperPalette.Muted,
                    modifier = Modifier
                        .size(15.dp)
                        .rotate(if (detail.yaociExpanded) 180f else 0f),
                )
            }

            AnimatedVisibility(visible = detail.yaociExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                ) {
                    for (index in 0..5) {
                        val label = HexagramEngine.lineLabel(hex.bits, index)
                        val rawLine = reading.yaoci.getOrNull(index)?.text.orEmpty()
                        val text = HexagramEngine.stripLinePrefix(rawLine, label)
                            .ifBlank { "此爻原文待补。" }

                        HorizontalDivider(color = XuanPaperPalette.SubtleDivider)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 9.dp)
                                .testTag("yaoci_row_$index"),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Text(
                                text = label,
                                color = XuanPaperPalette.Seal,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier
                                    .widthIn(min = 38.dp)
                                    .padding(top = 3.dp),
                            )
                            Text(
                                text = text,
                                color = XuanPaperPalette.Ink,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Medium,
                                fontSize = 16.sp,
                                lineHeight = 26.sp,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    if (extraLabel != null && extraText != null) {
                        HorizontalDivider(color = XuanPaperPalette.SubtleDivider)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 9.dp)
                                .testTag("yaoci_yong_row"),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Text(
                                text = extraLabel,
                                color = XuanPaperPalette.Seal,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier
                                    .widthIn(min = 38.dp)
                                    .padding(top = 3.dp),
                            )
                            Text(
                                text = HexagramEngine.stripLinePrefix(extraText, extraLabel),
                                color = XuanPaperPalette.Ink,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Medium,
                                fontSize = 16.sp,
                                lineHeight = 26.sp,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RelatedHexagramsCard(
    hexagram: Hexagram,
    onOpenRelation: (RelationKind) -> Unit,
) {
    val links = remember(hexagram.id) { HexagramEngine.related(hexagram.id) } ?: return
    val items = listOf(
        Triple(RelationKind.HU, "从内爻看事态的发展。", links.hu),
        Triple(RelationKind.ZONG, "倒转卦象，换个立场看。", links.zong),
        Triple(RelationKind.CUO, "阴阳对照，看看另一面。", links.cuo),
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = XuanPaperPalette.Surface,
        border = BorderStroke(1.dp, XuanPaperPalette.Line),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 4.dp),
            ) {
                Icon(
                    imageVector = YiIcons.Branch,
                    contentDescription = null,
                    tint = XuanPaperPalette.Seal,
                    modifier = Modifier.size(19.dp),
                )
                Text(
                    text = "关联卦",
                    color = XuanPaperPalette.Ink,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
            }

            items.forEachIndexed { idx, (kind, brief, target) ->
                if (idx > 0) {
                    HorizontalDivider(color = XuanPaperPalette.SubtleDivider)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(role = Role.Button) { onOpenRelation(kind) }
                        .semantics(mergeDescendants = true) {}
                        .padding(vertical = 8.dp)
                        .testTag("related_${kind.name}"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = kind.displayName,
                            color = XuanPaperPalette.Ink,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                        )
                        Text(
                            text = brief,
                            color = XuanPaperPalette.Muted,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = target.name,
                            color = XuanPaperPalette.Ink,
                            fontSize = 14.sp,
                        )
                        Icon(
                            imageVector = YiIcons.Right,
                            contentDescription = "查看${kind.displayName}：${target.title}",
                            tint = XuanPaperPalette.Slate,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun relationHow(kind: RelationKind): String = when (kind) {
    RelationKind.HU -> "取原卦第二、三、四爻作下卦，第三、四、五爻作上卦。"
    RelationKind.ZONG -> "把六爻的排列上下倒置：初爻与上爻、二爻与五爻、三爻与四爻对调。"
    RelationKind.CUO -> "保持六个爻位不动，逐爻把阴换成阳、阳换成阴。"
}
