package com.focusflow.app.ui.screen

import java.text.SimpleDateFormat
import java.util.*

fun formatDuration(minutes: Int): String {
    val hours = minutes / 60
    val remainingMinutes = minutes % 60
    return if (hours > 0) {
        "${hours}시간 ${remainingMinutes}분"
    } else {
        "${remainingMinutes}분"
    }
}

internal fun isSameDay(m1: Long, m2: Long): Boolean {
    val cal1 = Calendar.getInstance().apply { timeInMillis = m1 }
    val cal2 = Calendar.getInstance().apply { timeInMillis = m2 }
    return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
           cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
}

internal fun isSameMonth(m1: Long, m2: Long): Boolean {
    val cal1 = Calendar.getInstance().apply { timeInMillis = m1 }
    val cal2 = Calendar.getInstance().apply { timeInMillis = m2 }
    return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
           cal1.get(Calendar.MONTH) == cal2.get(Calendar.MONTH)
}

internal fun getWeeksInMonth(dateMillis: Long): Int {
    val cal = Calendar.getInstance().apply {
        timeInMillis = dateMillis
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1 // 0 for Sunday
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    return Math.ceil((firstDayOfWeek + daysInMonth).toDouble() / 7).toInt()
}

internal fun isToday(m1: Long): Boolean {
    return isSameDay(m1, System.currentTimeMillis())
}

internal fun isSameTime(m1: Long, m2: Long): Boolean {
    return m1 / 60000 == m2 / 60000
}

internal fun formatDate(dateMillis: Long): String {
    val sdf = SimpleDateFormat("M월 d일 (E)", Locale.KOREAN)
    return sdf.format(Date(dateMillis))
}

internal fun formatMonth(dateMillis: Long): String {
    val sdf = SimpleDateFormat("yyyy년 M월", Locale.KOREAN)
    return sdf.format(Date(dateMillis))
}
