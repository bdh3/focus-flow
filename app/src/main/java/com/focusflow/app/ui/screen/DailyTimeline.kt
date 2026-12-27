package com.focusflow.app.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusflow.app.model.ScheduleBlock
import com.focusflow.app.ui.viewmodel.CalendarUiState
import java.util.*

@Composable
fun DailyTimelineView(
    uiState: CalendarUiState,
    selectedDate: Long,
    onLoadSchedule: (ScheduleBlock) -> Unit,
    onToggleBlock: (Long) -> Unit
) {
    val listState = rememberLazyListState()

    // 현재 시간으로 스크롤 (오늘인 경우)
    LaunchedEffect(key1 = selectedDate) {
        if (isToday(selectedDate)) {
            val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            listState.scrollToItem(currentHour)
        }
    }

    // 블록 선택 시 하단이 가려지지 않도록 22시 이후 선택 시 자동 스크롤
    LaunchedEffect(uiState.selectedBlocks.size) {
        if (uiState.selectedBlocks.isNotEmpty()) {
            val lastSelectedBlock = uiState.selectedBlocks.maxOrNull() ?: 0L
            val cal = Calendar.getInstance().apply { timeInMillis = lastSelectedBlock }
            if (cal.get(Calendar.HOUR_OF_DAY) >= 22) {
                listState.animateScrollToItem(23)
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = 16.dp,
            start = 16.dp,
            end = 16.dp,
            bottom = 16.dp // 이제 Column 레이아웃이 영역을 확보해주므로 기본 패딩만 사용
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(24) { hour ->
            HourRow(
                hour = hour,
                selectedDate = selectedDate,
                uiState = uiState,
                onToggleBlock = onToggleBlock,
                onLoadSchedule = onLoadSchedule
            )
        }
    }
}

@Composable
fun HourRow(
    hour: Int,
    selectedDate: Long,
    uiState: CalendarUiState,
    onToggleBlock: (Long) -> Unit,
    onLoadSchedule: (ScheduleBlock) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = String.format(Locale.getDefault(), "%02d:00", hour),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.width(45.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            (0..3).forEach { quarter ->
                val blockStartTime = Calendar.getInstance().apply {
                    timeInMillis = selectedDate
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, quarter * 15)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis

                val schedule = uiState.dailySchedules.firstOrNull { s ->
                    val sStart = s.startTimeMillis
                    val sEnd = sStart + s.durationMinutes * 60 * 1000L
                    blockStartTime >= sStart && blockStartTime < sEnd
                }

                val isSelected = uiState.selectedBlocks.contains(blockStartTime)

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(45.dp)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(
                            when {
                                schedule != null -> if (schedule.isCompleted) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                                   else MaterialTheme.colorScheme.secondaryContainer
                                isSelected -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = when {
                                schedule != null -> if (schedule.isCompleted) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                                   else MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)
                                isSelected -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.1f)
                            },
                            shape = MaterialTheme.shapes.extraSmall
                        )
                        .clickable {
                            if (schedule != null) onLoadSchedule(schedule)
                            else onToggleBlock(blockStartTime)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (schedule != null && isSameTime(blockStartTime, schedule.startTimeMillis)) {
                        Text(
                            text = schedule.taskTitle,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (schedule.isCompleted) FontWeight.Normal else FontWeight.Bold,
                                color = if (schedule.isCompleted) MaterialTheme.colorScheme.outline
                                        else MaterialTheme.colorScheme.onSecondaryContainer,
                                textDecoration = if (schedule.isCompleted) TextDecoration.LineThrough else null
                            ),
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                    } else if (isSelected) {
                        Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(14.dp), tint = Color.White)
                    }
                }
            }
        }
    }
}
