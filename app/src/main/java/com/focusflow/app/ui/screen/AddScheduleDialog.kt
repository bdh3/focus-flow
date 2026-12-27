package com.focusflow.app.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusflow.app.model.ScheduleBlock
import com.focusflow.app.ui.viewmodel.CalendarUiState
import com.focusflow.app.ui.viewmodel.CalendarViewModel
import java.util.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.focusflow.app.model.Recurrence
import com.focusflow.app.model.repeatAt
import com.focusflow.app.model.overlaps
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddScheduleDialog(
    viewModel: CalendarViewModel,
    uiState: CalendarUiState,
    quickTaskTitle: String,
    onNavigateToTimer: (ScheduleBlock) -> Unit,
    dismiss: () -> Unit
) {
    var taskTitle by remember { mutableStateOf(quickTaskTitle) }
    var isCycleMode by remember { mutableStateOf(uiState.storedRestMinutes > 0) }
    var repeat by remember { mutableStateOf(Recurrence.ONCE) }
    var count by remember { mutableIntStateOf(4) }
    val totalMin = uiState.selectedBlocks.size * 15

    val firstBlock = uiState.selectedBlocks.minOrNull() ?: return
    val conflict = remember(firstBlock, totalMin, repeat, count, uiState.allSchedules) {
        val items = ScheduleBlock(taskTitle = "", startTimeMillis = firstBlock, durationMinutes = totalMin)
            .repeatAt(repeat, count)
        items.firstOrNull { candidate -> uiState.allSchedules.any { it.overlaps(candidate) } }
            ?: items.zipWithNext().firstOrNull { (a, b) -> a.overlaps(b) }?.second
    }
    val divisors = remember(totalMin) {
        (1..totalMin).filter { totalMin % it == 0 }
    }

    fun getValidRest(focus: Int, currentRest: Int): Int {
        val possibleSums = divisors.filter { it > focus }
        if (possibleSums.isEmpty()) return totalMin - focus
        return possibleSums.minByOrNull { abs((it - focus) - currentRest) }?.let { it - focus } ?: (totalMin - focus)
    }

    var localInterval by remember {
        mutableIntStateOf(if (isCycleMode) uiState.storedAlarmIntervalMinutes.coerceIn(5, totalMin - 1) else uiState.storedAlarmIntervalMinutes.coerceAtMost(totalMin))
    }
    var localRestMinutes by remember {
        mutableIntStateOf(if (isCycleMode) getValidRest(localInterval, uiState.storedRestMinutes) else 0)
    }

    AlertDialog(
        onDismissRequest = { dismiss() },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // 1. 작업 요약
                Column {
                    Text("할 일 생성", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Recurrence.entries.forEach { rule ->
                        FilterChip(repeat == rule, { repeat = rule }, label = { Text(rule.label) })
                    }
                }
                if (repeat != Recurrence.ONCE) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("첫 일정 포함 ${count}회", Modifier.weight(1f))
                        TextButton(onClick = { count-- }, enabled = count > 2) { Text("−") }
                        TextButton(onClick = { count++ }, enabled = count < 52) { Text("+") }
                    }
                    Text("생성 후 각각 수정하거나 삭제할 수 있습니다.", style = MaterialTheme.typography.bodySmall)
                }

                conflict?.let {
                    Text("${formatDate(it.startTimeMillis)}에 일정이 겹칩니다. 시간이나 횟수를 조정하세요.",
                        color = MaterialTheme.colorScheme.error)
                }

                // 2. 모드 선택 (탭 스타일)
                var isCustomExpanded by remember { mutableStateOf(false) }

                Column {
                    Text("집중 방식", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(MaterialTheme.shapes.medium)
                                .background(if (!isCycleMode) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .clickable {
                                    isCycleMode = false
                                    localInterval = 15
                                    localRestMinutes = 0
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "연속",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (!isCycleMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(MaterialTheme.shapes.medium)
                                .background(if (isCycleMode) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .clickable {
                                    isCycleMode = true
                                    localInterval = 25.coerceAtMost(totalMin - 5).coerceAtLeast(5)
                                    localRestMinutes = getValidRest(localInterval, 5)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "사이클",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isCycleMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // 3. 상세 설정 영역
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        if (!isCycleMode) {
                            // 연속 집중 모드
                            Text("알람 주기", style = MaterialTheme.typography.labelMedium)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(5, 10, 15, 30, 60).forEach { interval ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                            .clip(MaterialTheme.shapes.small)
                                            .background(if (localInterval == interval) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                                            .clickable { localInterval = interval },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            if (interval >= 60) "${interval / 60}시간" else "${interval}분",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (localInterval == interval) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        } else {
                            // 인터벌 사이클 모드
                            Text("뽀모도로", style = MaterialTheme.typography.labelMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                                val is25Selected = localInterval == 25 && localRestMinutes == getValidRest(25, 5)
                                val is50Selected = localInterval == 50 && localRestMinutes == getValidRest(50, 10)

                                FilterChip(
                                    selected = is25Selected,
                                    onClick = {
                                        localInterval = 25
                                        localRestMinutes = getValidRest(25, 5)
                                    },
                                    label = { Text("25/5", style = MaterialTheme.typography.labelMedium) },
                                    enabled = totalMin >= 30,
                                    leadingIcon = { Icon(imageVector = Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                                FilterChip(
                                    selected = is50Selected,
                                    onClick = {
                                        localInterval = 50
                                        localRestMinutes = getValidRest(50, 10)
                                    },
                                    label = { Text("50/10", style = MaterialTheme.typography.labelMedium) },
                                    enabled = totalMin >= 60,
                                    leadingIcon = { Icon(imageVector = Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { isCustomExpanded = !isCustomExpanded }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("커스텀 설정", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
                                Icon(
                                    imageVector = if (isCustomExpanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.outline
                                )
                            }

                            if (isCustomExpanded) {
                                Spacer(Modifier.height(8.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("집중: ${localInterval}분", modifier = Modifier.width(80.dp), style = MaterialTheme.typography.bodyMedium)
                                        Slider(
                                            value = localInterval.toFloat(),
                                            onValueChange = {
                                                val snapped = Math.round(it / 5.0).toInt() * 5
                                                localInterval = snapped.coerceIn(5, totalMin - 1)
                                                localRestMinutes = getValidRest(localInterval, localRestMinutes)
                                            },
                                            valueRange = 5f..(totalMin - 1).coerceAtLeast(5).toFloat(),
                                            modifier = Modifier.weight(1f),
                                            steps = if (totalMin > 10) Math.round((totalMin - 1 - 5) / 5.0).toInt() else 0
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("휴식: ${localRestMinutes}분", modifier = Modifier.width(80.dp), style = MaterialTheme.typography.bodyMedium)
                                        Slider(
                                            value = localRestMinutes.toFloat(),
                                            onValueChange = {
                                                val requestedRest = Math.round(it).toInt().coerceAtLeast(1)
                                                val targetSum = divisors.filter { d -> d > localInterval }
                                                    .minByOrNull { d -> Math.abs((d - localInterval) - requestedRest) } ?: totalMin
                                                localRestMinutes = targetSum - localInterval
                                            },
                                            valueRange = 1f..(totalMin - localInterval).coerceAtLeast(1).toFloat(),
                                            modifier = Modifier.weight(1f),
                                            steps = (totalMin - localInterval - 1).coerceAtLeast(0)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. 미리보기
                Column {
                    Text(formatDuration(totalMin), style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(16.dp)
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        val rest = if (isCycleMode) localRestMinutes else 0

                        if (rest <= 0) {
                            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary))
                        } else {
                            var current = 0
                            while (current < totalMin) {
                                val fWidth = Math.min(localInterval, totalMin - current).toFloat() / totalMin
                                if (fWidth > 0) Box(Modifier.weight(fWidth).fillMaxHeight().background(MaterialTheme.colorScheme.primary))
                                current += localInterval
                                if (current < totalMin) {
                                    val rWidth = Math.min(rest, totalMin - current).toFloat() / totalMin
                                    if (rWidth > 0) Box(Modifier.weight(rWidth).fillMaxHeight().background(MaterialTheme.colorScheme.tertiary))
                                    current += rest
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val duration = totalMin
                val calendar = Calendar.getInstance().apply { timeInMillis = firstBlock }
                val finalTitle = taskTitle.ifBlank { "새 작업" }
                val finalInterval = localInterval
                val finalRest = if (isCycleMode) localRestMinutes else 0

                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    enabled = conflict == null,
                    onClick = {
                        viewModel.addSchedule(
                            taskTitle = finalTitle,
                            durationMinutes = duration,
                            startTimeHour = calendar.get(Calendar.HOUR_OF_DAY),
                            startTimeMinute = calendar.get(Calendar.MINUTE),
                            intervalMinutes = finalInterval,
                            restMinutes = finalRest, repeat = repeat, count = count
                        )
                        viewModel.clearSelectedBlocks()
                        dismiss()
                    }
                ) {
                    Text("생성")
                }
                Button(
                    modifier = Modifier.weight(1f),
                    enabled = conflict == null,
                    onClick = {
                        viewModel.addSchedule(
                            taskTitle = finalTitle,
                            durationMinutes = duration,
                            startTimeHour = calendar.get(Calendar.HOUR_OF_DAY),
                            startTimeMinute = calendar.get(Calendar.MINUTE),
                            onCreated = onNavigateToTimer,
                            intervalMinutes = finalInterval,
                            restMinutes = finalRest, repeat = repeat, count = count
                        )
                        viewModel.clearSelectedBlocks()
                        dismiss()
                    }
                ) {
                    Text("시작")
                }
            }
        },
        dismissButton = {
            TextButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = { dismiss() }
            ) {
                Text("취소")
            }
        }
    )
}
