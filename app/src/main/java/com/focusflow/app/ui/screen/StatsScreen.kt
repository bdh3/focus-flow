package com.focusflow.app.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.focusflow.app.ui.viewmodel.StatsViewModel
import java.time.LocalDate
import com.focusflow.app.model.*
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(viewModel: StatsViewModel, onClose: () -> Unit) {
    val selected by viewModel.period.collectAsState()
    val current by viewModel.report.collectAsState()
    val range = selected.period
    val report = current?.takeIf { it.period == range }
    val today = LocalDate.now()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("집중 통계") },
                actions = { TextButton(onClick = onClose) { Text("닫기") } }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(false, true).forEach { monthly ->
                        FilterChip(selected.monthly == monthly, { viewModel.monthly(monthly) },
                            label = { Text(if (monthly) "월간" else "주간") })
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = viewModel::refresh) { Text("오늘") }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { viewModel.move(-1) }) { Text("이전") }
                    Text(if (selected.monthly) range.start.toString().take(7)
                        else "${range.start} ~ ${range.end.minusDays(1)}",
                        Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                    TextButton(onClick = { viewModel.move(1) }, enabled = range.end <= today) { Text("다음") }
                }
                if (report == null) LinearProgressIndicator(Modifier.fillMaxWidth())
                else ReportCard(report, today)
            }
            if (report != null) {
                item {
                    Text("날짜별 기록", Modifier.padding(top = 20.dp, bottom = 8.dp),
                        style = MaterialTheme.typography.titleLarge)
                    if (report.total.totalMillis == 0L && report.planned == 0L)
                        Text("이 기간에 등록된 계획이나 기록이 없습니다.")
                }
                items(report.days.asReversed().filter {
                    it.planned > 0 || it.actual.totalMillis > 0 || it.actual.completedTasksCount > 0
                }, key = { it.date.toString() }) { day ->
                    StatItem(day.actual, day.planned)
                }
            }
        }
    }
}

@Composable
private fun ReportCard(report: Report, today: LocalDate) {
    val total = report.total
    val planned = report.planned
    val ratio = if (planned > 0) "${(total.focusMillis * 100.0 / planned).toInt()}%" else "계획 없음"
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.primaryContainer
    )) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("실제 집중", style = MaterialTheme.typography.titleMedium)
            Text(durationText(total.focusMillis), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text("계획 ${durationText(planned)} · 달성률 $ratio")
            Breakdown(total)
            report.days.find { it.date == today }?.let {
                HorizontalDivider()
                Text("오늘 집중 ${durationText(it.actual.focusMillis)} · 휴식 ${durationText(it.actual.restMillis)}")
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    Text("일별 집중 시간", style = MaterialTheme.typography.titleMedium)
    val peak = report.days.maxOf { maxOf(it.planned, it.actual.focusMillis) }.coerceAtLeast(1L)
    Row(Modifier.fillMaxWidth().height(130.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        report.days.forEach { day ->
            val label = "${day.date} 계획 ${durationText(day.planned)}, 실제 ${durationText(day.actual.focusMillis)}"
            Box(Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = label },
                contentAlignment = Alignment.BottomCenter) {
                Box(Modifier.fillMaxWidth().fillMaxHeight(day.planned.toFloat() / peak)
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(3.dp)))
                Box(Modifier.fillMaxWidth(0.62f).fillMaxHeight(day.actual.focusMillis.toFloat() / peak)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp)))
            }
        }
    }
    HorizontalDivider()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("${report.period.start.dayOfMonth}일")
        Text("연한 막대 계획 · 진한 막대 실제", style = MaterialTheme.typography.labelMedium)
        Text("${report.period.end.minusDays(1).dayOfMonth}일")
    }
    Text("계획은 선택 기간의 전체 일정에서 휴식을 뺀 시간입니다. 실제 시간에는 일정 없이 집중한 기록도 포함됩니다.",
        Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun StatItem(stats: DaySummary, planned: Long = 0) {
    OutlinedCard(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("${stats.date} · 집중 계획 ${durationText(planned)}", style = MaterialTheme.typography.bodySmall)
            Text("집중 ${durationText(stats.focusMillis)} · 작업 ${stats.completedTasksCount}개 완료",
                style = MaterialTheme.typography.titleMedium)
            Breakdown(stats)
        }
    }
}

@Composable
private fun Breakdown(stats: DaySummary) {
    val ratio = stats.focusPercent?.let { "$it%" } ?: "—"
    Text("휴식 ${durationText(stats.restMillis)} · 일시정지 ${durationText(stats.pauseMillis)}")
    Text("전체 ${durationText(stats.totalMillis)} · 집중 비율 $ratio")
}

private fun durationText(ms: Long): String = when {
    ms == 0L -> "0분"
    ms < 1000 -> "1초 미만"
    ms < 60000 -> "${ms / 1000}초"
    ms % 60000 < 1000 -> "${ms / 60000}분"
    else -> "${ms / 60000}분 ${ms / 1000 % 60}초"
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, widthDp = 360)
@Composable
private fun DailyRecordPreview() {
    com.focusflow.app.ui.theme.FocusFlowTheme(dynamicColor = false) {
        StatItem(DaySummary("2026-12-27", 2700000, 300000, 600000, 1, 2))
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, widthDp = 360)
@Composable
private fun WeekReportPreview() {
    val date = LocalDate.of(2026, 12, 27)
    val range = reportPeriod(date, false)
    val days = range.days.mapIndexed { i, day ->
        ReportDay(day, 3000000, DaySummary(day.toString(), (i + 1) * 540000L, 300000, 120000, 1, 2))
    }
    com.focusflow.app.ui.theme.FocusFlowTheme(dynamicColor = false) {
        Column(Modifier.padding(16.dp)) { ReportCard(Report(range, days), date) }
    }
}
