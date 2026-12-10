package io.github.mossener.dailyhexagram.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.time.DayOfWeek
import java.time.LocalDate

private const val CN_DIGITS = "零一二三四五六七八九"

fun chineseOrdinal(n: Int): String = when {
    n < 10 -> CN_DIGITS[n].toString()
    else -> {
        val tens = if (n < 20) "" else CN_DIGITS[n / 10].toString()
        val ones = if (n % 10 != 0) CN_DIGITS[n % 10].toString() else ""
        "${tens}十$ones"
    }
}

fun formatDateLabel(date: LocalDate): String {
    val weekday = when (date.dayOfWeek) {
        DayOfWeek.SUNDAY -> "日"
        DayOfWeek.MONDAY -> "一"
        DayOfWeek.TUESDAY -> "二"
        DayOfWeek.WEDNESDAY -> "三"
        DayOfWeek.THURSDAY -> "四"
        DayOfWeek.FRIDAY -> "五"
        DayOfWeek.SATURDAY -> "六"
    }
    return "${date.year}年${date.monthValue}月${date.dayOfMonth}日 · 星期$weekday"
}

/**
 * Launches external browser strictly for valid `https://` URIs.
 */
fun openHttpsUrl(context: Context, url: String): Boolean {
    val uri = try {
        Uri.parse(url.trim())
    } catch (_: Exception) {
        return false
    }
    val scheme = uri.scheme?.lowercase() ?: return false
    if (scheme != "https" || uri.host.isNullOrBlank()) {
        return false
    }
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
