package com.focusflow.app.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.focusflow.app.model.Task
import com.focusflow.app.util.BlockType
import com.focusflow.app.ui.viewmodel.TimerViewModel
import com.focusflow.app.ui.viewmodel.StatsViewModel


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchedulerScreen(viewModel: TimerViewModel, stats: StatsViewModel, onNavigateToCalendar: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()
    var isTaskListVisible by remember { mutableStateOf(false) }

    var showStats by remember { mutableStateOf(false) }
    if (showStats) {
        Dialog(onDismissRequest = { showStats = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)) {
            StatsScreen(stats, onClose = { showStats = false })
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Focus Flow") },
                    actions = {
                        TextButton(onClick = { stats.refresh(); showStats = true }) { Text("집중 통계") }
                    }
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                item {
                    val totalSeconds = uiState.timeBlocks.sumOf { it.durationMinutes * 60L }.toInt()
                    val progress = if (totalSeconds > 0) uiState.totalRemainingSeconds.toFloat() / totalSeconds else 0f
                    val currentBlock = uiState.timeBlocks.getOrNull(uiState.currentBlockIndex)

                    TimerHeader(
                        totalRemainingSeconds = uiState.totalRemainingSeconds,
                        remainingSeconds = uiState.remainingSeconds,
                        isRunning = uiState.isRunning,
                        isTimerActive = uiState.isTimerActive,
                        progress = progress,
                        blockType = currentBlock?.type ?: BlockType.FOCUS,
                        selectedTaskTitle = uiState.selectedTaskTitle,
                        onToggleTimer = { viewModel.toggleTimer() },
                        onStopTimer = { viewModel.stopTimer() },
                        onSkip = { viewModel.skipBlock() },
                        selectedTaskId = uiState.selectedTaskId,
                        sessionTotalMinutes = uiState.sessionTotalMinutes,
                        onSelectTaskClick = { isTaskListVisible = true },
                        onCancelTask = { viewModel.selectTask(null) }
                    )
                }

                item {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(
                            text = "현재 세션 흐름",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth().height(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            uiState.timeBlocks.forEachIndexed { index, block ->
                                Box(
                                    modifier = Modifier
                                        .weight(block.durationMinutes.toFloat())
                                        .fillMaxHeight()
                                        .background(
                                            color = when {
                                                index < uiState.currentBlockIndex -> MaterialTheme.colorScheme.outlineVariant
                                                index == uiState.currentBlockIndex -> {
                                                    if (block.type == BlockType.FOCUS) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.tertiary
                                                }
                                                block.type == BlockType.FOCUS -> MaterialTheme.colorScheme.primaryContainer
                                                else -> MaterialTheme.colorScheme.tertiaryContainer
                                            },
                                            shape = MaterialTheme.shapes.extraSmall
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }

        // [v1.8.0] Task Selection Dialog (Overlay Layer)
        if (isTaskListVisible && !uiState.isRunning) {
            Dialog(
                onDismissRequest = { isTaskListVisible = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .fillMaxHeight(0.6f),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "오늘 작업 리스트",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { isTaskListVisible = false }) {
                                Icon(Icons.Default.Close, contentDescription = "닫기")
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        if (uiState.tasks.isEmpty()) {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "오늘 추가된 작업이 없습니다.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                    TextButton(onClick = {
                                        isTaskListVisible = false
                                        onNavigateToCalendar()
                                    }) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("작업 추가하기")
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(uiState.tasks, key = { it.id }) { task ->
                                    val isSelected = uiState.selectedTaskId == task.id
                                    TaskItem(
                                        task = task,
                                        isSelected = isSelected,
                                        onSelect = {
                                            viewModel.selectTask(task.id)
                                            isTaskListVisible = false
                                        },
                                        onToggle = { viewModel.toggleTaskCompletion(task) },
                                        onDelete = { viewModel.deleteTask(task) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
