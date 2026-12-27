package com.focusflow.app.model

import java.time.LocalDate
import java.time.ZoneId

data class Period(val start: LocalDate, val end: LocalDate) {
    val days get() = generateSequence(start) { it.plusDays(1) }.takeWhile { it < end }.toList()
    fun millis(date: LocalDate, zone: ZoneId) = date.atStartOfDay(zone).toInstant().toEpochMilli()
}

fun reportPeriod(anchor: LocalDate, monthly: Boolean): Period {
    val first = if (monthly) anchor.withDayOfMonth(1) else anchor.minusDays(anchor.dayOfWeek.value - 1L)
    return Period(first, if (monthly) first.plusMonths(1) else first.plusWeeks(1))
}

data class ReportDay(val date: LocalDate, val planned: Long, val actual: DaySummary)
data class Report(val period: Period, val days: List<ReportDay>) {
    val planned = days.sumOf { it.planned }
    val total = DaySummary(period.start.toString(), days.sumOf { it.actual.focusMillis },
        days.sumOf { it.actual.restMillis }, days.sumOf { it.actual.pauseMillis },
        days.sumOf { it.actual.completedTasksCount }, days.sumOf { it.actual.completedBlocksCount })
}

// Integrate the focus portion of each cycle up to a wall-clock boundary.
internal fun ScheduleBlock.focusBefore(time: Long): Long {
    val elapsed = (time - startTimeMillis).coerceIn(0, durationMinutes * 60000L)
    val focus = intervalMinutes * 60000L
    val cycle = focus + restMinutes * 60000L
    return elapsed / cycle * focus + minOf(elapsed % cycle, focus)
}

fun buildReport(period: Period, stats: List<DaySummary>, plans: List<ScheduleBlock>, zone: ZoneId): Report {
    val actual = stats.associateBy { it.date }
    return Report(period, period.days.map { day ->
        val start = period.millis(day, zone)
        val end = period.millis(day.plusDays(1), zone)
        ReportDay(day, plans.sumOf { it.focusBefore(end) - it.focusBefore(start) },
            actual[day.toString()] ?: DaySummary(day.toString(), 0, 0, 0, 0, 0))
    })
}
