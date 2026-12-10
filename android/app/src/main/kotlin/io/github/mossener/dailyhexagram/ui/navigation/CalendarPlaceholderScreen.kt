package io.github.mossener.dailyhexagram.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mossener.dailyhexagram.core.Hexagram
import io.github.mossener.dailyhexagram.ui.components.GradeTag
import io.github.mossener.dailyhexagram.ui.components.YiIcons
import io.github.mossener.dailyhexagram.ui.components.formatDateLabel
import io.github.mossener.dailyhexagram.ui.theme.XuanPaperPalette
import java.time.LocalDate

/**
 * Lightweight P2 placeholder for the Calendar & Journal tab while P3 implements Room persistence.
 */
@Composable
fun CalendarPlaceholderScreen(
    todayDate: LocalDate,
    todayRecord: DayRecordSnapshot?,
    todayHexagram: Hexagram?,
    onDrawToday: () -> Unit,
    onOpenTodayDetail: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "易经手记",
                color = XuanPaperPalette.Seal,
                style = MaterialTheme.typography.labelMedium,
            )
            Text(
                text = "日历手记",
                color = XuanPaperPalette.Ink,
                style = MaterialTheme.typography.displaySmall,
            )
            Text(
                text = "对照每日卦象，记下亲身经历和心情。",
                color = XuanPaperPalette.Slate,
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = XuanPaperPalette.Surface,
            border = BorderStroke(1.dp, XuanPaperPalette.Line),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "今日状态",
                            color = XuanPaperPalette.Seal,
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Text(
                            text = formatDateLabel(todayDate),
                            color = XuanPaperPalette.Ink,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                        )
                    }
                    Icon(
                        imageVector = YiIcons.Calendar,
                        contentDescription = null,
                        tint = XuanPaperPalette.Seal,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp),
                    color = XuanPaperPalette.SourceBannerBg,
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (todayHexagram != null && todayRecord?.originalHexId != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "当日本卦",
                                    color = XuanPaperPalette.Muted,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                                todayRecord.gradeAtCast?.let { grade ->
                                    GradeTag(text = "日签 · $grade")
                                }
                            }
                            Text(
                                text = todayHexagram.title,
                                color = XuanPaperPalette.Ink,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 20.sp,
                            )
                            OutlinedButton(
                                onClick = onOpenTodayDetail,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, XuanPaperPalette.Line),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = XuanPaperPalette.Surface,
                                    contentColor = XuanPaperPalette.Ink,
                                ),
                            ) {
                                Text("回到今日本卦")
                            }
                        } else {
                            Text(
                                text = "今天还没有起卦",
                                color = XuanPaperPalette.Ink,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                            )
                            Text(
                                text = "起卦后即可保存今日本卦，并在完整日历中记下感受。",
                                color = XuanPaperPalette.Slate,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Button(
                                onClick = onDrawToday,
                                shape = RoundedCornerShape(6.dp),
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
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("起今日卦")
                            }
                        }
                    }
                }

                Text(
                    text = "月历视图、历史手记与本地 Room 持久化将在下一阶段（P3）接入。",
                    color = XuanPaperPalette.Muted,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
