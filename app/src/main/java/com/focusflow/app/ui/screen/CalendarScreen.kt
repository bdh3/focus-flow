package com.focusflow.app.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusflow.app.model.ScheduleBlock
import com.focusflow.app.ui.viewmodel.CalendarViewModel
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel,
    onDeleted: (String) -> Unit,
    onNavigateToTimer: (ScheduleBlock) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    var showAddTaskDialog by remember { mutableStateOf(false) }
    var editingSchedule by remember { mutableStateOf<ScheduleBlock?>(null) }

    // 세션 생성을 위한 빠른 제목 입력 상태
    var quickTaskTitle by remember { mutableStateOf("") }

    val isMonthlyView = uiState.isCalendarMonthlyView

    // 주간/월간 드래그 확장을 위한 상태
    var calendarHeight by remember { mutableStateOf(100.dp) }
    val density = LocalDensity.current

    // [v1.8.2] 주차 수에 따른 가변 높이 계산
    val weeksInMonth = remember(selectedDate) { getWeeksInMonth(selectedDate) }
    val maxCalendarHeight = when(weeksInMonth) {
        4 -> 300.dp
        5 -> 360.dp
        else -> 420.dp
    }
    val minCalendarHeight = 100.dp

    // 높이 제한 보정
    LaunchedEffect(maxCalendarHeight) {
        if (calendarHeight > maxCalendarHeight) {
            calendarHeight = maxCalendarHeight
        }
    }

    var showYearMonthPicker by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    // [v1.8.2] 연/월 전용 선택기 도입
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable {
                            showYearMonthPicker = true
                        }
                    ) {
                        Text(
                            text = if (calendarHeight > 200.dp) formatMonth(selectedDate) else formatDate(selectedDate),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "날짜 선택",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        viewModel.selectDate(System.currentTimeMillis())
                    }) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "오늘")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            // 접이식 캘린더 (한 줄 주간 <-> 월간)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(calendarHeight)
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (calendarHeight > 180.dp) {
                        MonthlyCalendarView(
                            selectedDate = selectedDate,
                            allSchedules = uiState.allSchedules,
                            onDateSelected = { viewModel.selectDate(it) },
                            onMonthChange = { viewModel.selectDate(it) }
                        )
                    } else {
                        WeeklyCalendarStrip(
                            selectedDate = selectedDate,
                            allSchedules = uiState.allSchedules,
                            onDateSelected = { viewModel.selectDate(it) }
                        )
                    }
                }

                // 드래그 핸들
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp)
                        .draggable(
                            orientation = Orientation.Vertical,
                            state = rememberDraggableState { delta ->
                                val deltaDp = with(density) { delta.toDp() }
                                calendarHeight = (calendarHeight + deltaDp).coerceIn(minCalendarHeight, maxCalendarHeight)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier.size(32.dp, 4.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.outlineVariant
                    ) {}
                }
            }

            // 타임라인 영역
            Box(modifier = Modifier.weight(1f)) {
                DailyTimelineView(
                    uiState = uiState,
                    selectedDate = selectedDate,
                    onLoadSchedule = { schedule ->
                        editingSchedule = schedule
                    },
                    onToggleBlock = { blockTime ->
                        viewModel.toggleBlock(blockTime)
                    }
                )
            }

            // 하단 퀵 세션 바: 동선을 줄이기 위해 텍스트 필드를 바로 노출
            if (!isMonthlyView && uiState.selectedBlocks.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                    shadowElevation = 12.dp
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${formatDuration(uiState.selectedBlocks.size * 15)} 선택됨",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(
                                onClick = {
                                    viewModel.clearSelectedBlocks()
                                    quickTaskTitle = ""
                                },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.height(24.dp)
                            ) {
                                Text("취소", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = quickTaskTitle,
                                onValueChange = { quickTaskTitle = it },
                                placeholder = { Text("예: 업무, 독서, 명상", style = MaterialTheme.typography.bodyMedium) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = MaterialTheme.shapes.medium,
                                textStyle = MaterialTheme.typography.bodyMedium,
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary
                                )
                            )

                            IconButton(
                                onClick = { showAddTaskDialog = true },
                                modifier = Modifier.size(48.dp).background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium)
                            ) {
                                Icon(Icons.Default.Settings, contentDescription = "상세 설정", tint = MaterialTheme.colorScheme.primary)
                            }

                            Button(
                                onClick = {
                                    val totalMin = uiState.selectedBlocks.size * 15
                                    val firstBlock = uiState.selectedBlocks.minOrNull() ?: System.currentTimeMillis()
                                    val calendar = Calendar.getInstance().apply { timeInMillis = firstBlock }

                                    // 설정에 저장된 기본 인터벌과 휴식 시간을 사용
                                    viewModel.addSchedule(
                                        taskTitle = quickTaskTitle.ifBlank { "새 작업" },
                                        durationMinutes = totalMin,
                                        startTimeHour = calendar.get(Calendar.HOUR_OF_DAY),
                                        startTimeMinute = calendar.get(Calendar.MINUTE),
                                        intervalMinutes = uiState.storedAlarmIntervalMinutes,
                                        restMinutes = uiState.storedRestMinutes // 설정된 휴식 시간을 사용 (v1.8.3-patch17)
                                    )
                                    viewModel.clearSelectedBlocks()
                                    quickTaskTitle = ""
                                },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.height(48.dp),
                                contentPadding = PaddingValues(horizontal = 20.dp)
                            ) {
                                Text("확인", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showYearMonthPicker) {
        YearMonthPickerDialog(
            initialDate = selectedDate,
            onDismiss = { showYearMonthPicker = false },
            onDateSelected = { y, m ->
                val newCal = Calendar.getInstance().apply {
                    timeInMillis = selectedDate
                    set(Calendar.YEAR, y)
                    set(Calendar.MONTH, m)
                }
                viewModel.selectDate(newCal.timeInMillis)
            }
        )
    }

    if (uiState.conflict) {
        AlertDialog(onDismissRequest = viewModel::dismissConflict,
            title = { Text("일정이 겹칩니다") },
            text = { Text("선택한 시간에 겹치는 일정이 있어 저장하지 않았습니다. 시간이나 반복 횟수를 바꿔 주세요.") },
            confirmButton = { TextButton(onClick = viewModel::dismissConflict) { Text("확인") } })
    }
    if (showAddTaskDialog && uiState.selectedBlocks.isNotEmpty()) {
        AddScheduleDialog(viewModel, uiState, quickTaskTitle, onNavigateToTimer) { showAddTaskDialog = false }
    }
    editingSchedule?.let {
        EditScheduleDialog(viewModel, uiState, it, onDeleted, onNavigateToTimer) { editingSchedule = null }
    }
}
