package com.focusflow.app.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusflow.app.model.ScheduleBlock
import com.focusflow.app.ui.viewmodel.CalendarUiState
import com.focusflow.app.ui.viewmodel.CalendarViewModel
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditScheduleDialog(
    viewModel: CalendarViewModel,
    uiState: CalendarUiState,
    editingSchedule: ScheduleBlock,
    onDeleted: (String) -> Unit,
    onNavigateToTimer: (ScheduleBlock) -> Unit,
    dismiss: () -> Unit
) {
    var taskTitle by remember(editingSchedule) { mutableStateOf(editingSchedule.taskTitle) }
    var durationMinutes by remember(editingSchedule) { mutableIntStateOf(editingSchedule.durationMinutes) }
    val interval = editingSchedule.intervalMinutes
    val rest = editingSchedule.restMinutes
    val isCycle = rest > 0

    AlertDialog(
        onDismissRequest = { dismiss() },
        title = { Text("세션 관리") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // 1. 작업명 수정
                OutlinedTextField(
                    value = taskTitle,
                    onValueChange = { taskTitle = it },
                    label = { Text("작업명") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium
                )

                // 2. 시간 수정
                Column {
                    val currentStart = editingSchedule.startTimeMillis
                    val nextSchedule = uiState.dailySchedules
                        .filter { s -> s.startTimeMillis > currentStart && s.id != editingSchedule.id }
                        .minByOrNull { s -> s.startTimeMillis }

                    val maxDurationPossible = if (nextSchedule != null) {
                        ((nextSchedule.startTimeMillis - currentStart) / (60 * 1000)).toInt()
                    } else {
                        480 // 최대 8시간 (480분)
                    }

                    val sliderMax = (maxDurationPossible / 15 * 15).coerceAtMost(480).toFloat().coerceAtLeast(15f)

                    Text("작업 시간: ${formatDuration(durationMinutes)}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Slider(
                        value = durationMinutes.toFloat(),
                        onValueChange = {
                            val snapped = Math.round(it / 15.0).toInt() * 15
                            durationMinutes = snapped.coerceIn(15, sliderMax.toInt())
                        },
                        valueRange = 15f..sliderMax,
                        steps = if (sliderMax > 15f) Math.round((sliderMax - 15) / 15.0).toInt() - 1 else 0
                    )
                    if (maxDurationPossible < 480) {
                        Text(
                            "다음 일정 때문에 최대 ${maxDurationPossible}분까지 설정 가능합니다.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                // 3. 집중 방식 정보 (읽기 전용)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = if (isCycle) "🔄 사이클 모드 (${interval}분 집중 / ${rest}분 휴식)"
                                   else "⚡ 연속 집중 모드 (${interval}분 알람)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(Modifier.height(8.dp))

                        // 미니 미리보기
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(MaterialTheme.shapes.extraSmall)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            if (rest <= 0) {
                                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary))
                            } else {
                                var current = 0
                                while (current < durationMinutes) {
                                    val fWidth = Math.min(interval, durationMinutes - current).toFloat() / durationMinutes
                                    if (fWidth > 0) Box(Modifier.weight(fWidth).fillMaxHeight().background(MaterialTheme.colorScheme.primary))
                                    current += interval
                                    if (current < durationMinutes) {
                                        val rWidth = Math.min(rest, durationMinutes - current).toFloat() / durationMinutes
                                        if (rWidth > 0) Box(Modifier.weight(rWidth).fillMaxHeight().background(MaterialTheme.colorScheme.tertiary))
                                        current += rest
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(onClick = {
                        editingSchedule.let {
                            viewModel.updateSchedule(
                                it,
                                taskTitle,
                                durationMinutes
                            )
                        }
                        dismiss()
                    }) {
                        Text("수정")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        editingSchedule.let {
                            // 변경사항 저장 후 실행
                            viewModel.updateSchedule(it, taskTitle, durationMinutes)
                            onNavigateToTimer(it.copy(taskTitle = taskTitle, durationMinutes = durationMinutes))
                        }
                        dismiss()
                    }) {
                        Text("수행")
                    }
                }

                // 2열: 좌측 끝에 삭제, 우측 끝에 취소
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            editingSchedule.let {
                                viewModel.deleteSchedule(it)
                                onDeleted(it.id)
                            }
                            dismiss()
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("삭제")
                    }

                    TextButton(onClick = { dismiss() }) {
                        Text("취소")
                    }
                }
            }
        },
        dismissButton = null
    )
}
