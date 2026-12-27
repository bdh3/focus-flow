package com.focusflow.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.focusflow.app.FocusFlowApplication
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import android.content.Intent
import com.focusflow.app.data.prefs.AppSettings
import com.focusflow.app.model.*
import com.focusflow.app.service.*
import com.focusflow.app.util.BlockType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay

data class TimerUiState(
    val tasks: List<Task> = emptyList(),
    val isTimerActive: Boolean = false,
    val isRunning: Boolean = false,
    val remainingSeconds: Int = 0,
    val totalRemainingSeconds: Int = 0,
    val currentBlockIndex: Int = 0,
    val timeBlocks: List<TimeBlock> = emptyList(),
    val selectedTaskId: String? = null,
    val selectedTaskTitle: String? = "작업을 선택하세요",
    val currentScheduleId: String? = null,
    val sessionTotalMinutes: Int = 60,
    val alarmIntervalMinutes: Int = 15,
    val restMinutes: Int = 0
)

class TimerViewModel(private val app: Application) : AndroidViewModel(app) {
    private val owner = app as FocusFlowApplication
    private val repository = owner.taskRepository
    private val sessions = owner.sessions
    private var defaults = AppSettings()
    private val _uiState = MutableStateFlow(TimerUiState())
    val uiState = _uiState.asStateFlow()
    private val today = MutableStateFlow(dayWindow())

    init {
        sessions.restore()
        observeSession()
        owner.settingsRepository.settings.onEach { settings ->
            defaults = settings
            if (!uiState.value.isTimerActive && uiState.value.selectedTaskId == null) resetSelection()
        }.launchIn(viewModelScope)
        observeTodayTasks() // 오늘 작업 구독 추가
    }

    fun refreshToday() {
        today.value = dayWindow()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeTodayTasks() {
        viewModelScope.launch {
            today.collectLatest { day ->
                while (day == today.value) {
                    delay((day.next - System.currentTimeMillis()).coerceIn(1L, 60_000L))
                    refreshToday()
                }
            }
        }
        today.flatMapLatest { day -> repository.getTasksForRange(day.start, day.next) }
            .onEach { tasks -> _uiState.update { it.copy(tasks = tasks) } }
            .launchIn(viewModelScope)
    }

    fun ensureTimerService() {
        if (sessions.state.value != null) app.startForegroundService(Intent(app, TimerService::class.java))
    }

    private fun observeSession() {
        var lastSession: String? = null
        sessions.state.onEach { timer ->
            if (timer == null || timer.phase == Phase.FINISHED) {
                if (lastSession != null) resetSelection()
                lastSession = null
                return@onEach
            }
            val c = timer.session.config
            val fresh = timer.session.id != lastSession
            lastSession = timer.session.id
            _uiState.update { state ->
                state.copy(
                    selectedTaskId = c.taskId, currentScheduleId = c.scheduleId,
                    selectedTaskTitle = c.title, alarmIntervalMinutes = c.intervalMinutes,
                    restMinutes = c.restMinutes, sessionTotalMinutes = c.totalSecondsAtStart / 60,
                    timeBlocks = if (fresh) generateBlocks(c.intervalMinutes, c.restMinutes, c.totalSecondsAtStart)
                        else state.timeBlocks,
                    remainingSeconds = timer.block.secondsLeft,
                    totalRemainingSeconds = timer.remaining,
                    currentBlockIndex = timer.block.index,
                    isRunning = timer.phase == Phase.RUNNING,
                    isTimerActive = true
                )
            }
        }.launchIn(viewModelScope)
    }

    private fun generateBlocks(intervalMinutes: Int, restMinutes: Int, totalSeconds: Int, startTime: Long? = null): List<TimeBlock> {
        if (totalSeconds <= 0 || intervalMinutes <= 0 || restMinutes < 0) return emptyList()
        val plan = SessionPlan(totalSeconds, intervalMinutes * 60, restMinutes * 60)
        var time = startTime ?: System.currentTimeMillis()
        return plan.blocks().map { block ->
            val type = if (plan.resting(block.index)) BlockType.REST else BlockType.FOCUS
            TimeBlock(startTime = time, durationMinutes = (block.secondsLeft + 59) / 60, type = type)
                .also { time += block.secondsLeft * 1000L }
        }.toList()
    }

    private fun startSession(taskId: String?, title: String?, scheduleId: String?) {
        val state = _uiState.value
        if (state.sessionTotalMinutes <= 0 || state.alarmIntervalMinutes <= 0 || state.restMinutes < 0) return
        sessions.start(TimerConfig(
            intervalMinutes = state.alarmIntervalMinutes, restMinutes = state.restMinutes,
            totalSecondsAtStart = state.sessionTotalMinutes * 60, title = title ?: "",
            taskId = taskId, scheduleId = scheduleId,
            vibrate = defaults.vibrationEnabled, sound = defaults.soundEnabled,
            useFullScreen = defaults.useFullScreenAlarm,
            focusPatternId = defaults.focusVibrationPatternId,
            restPatternId = defaults.restVibrationPatternId,
            finishPatternId = defaults.finishVibrationPatternId,
            focusSound = defaults.focusSoundId, restSound = defaults.restSoundId,
            finishSound = defaults.finishSoundId,
            focusRingtoneUri = defaults.focusRingtoneUri, restRingtoneUri = defaults.restRingtoneUri,
            finishRingtoneUri = defaults.finishRingtoneUri
        ))
        ensureTimerService()
    }

    fun skipBlock() = sessions.skip()

    fun loadScheduledSession(schedule: ScheduleBlock) {
        // 타이머 동작 중에는 세션 로드 차단 (데이터 박제)
        if (_uiState.value.isTimerActive) return

        val newBlocks = generateBlocks(schedule.intervalMinutes, schedule.restMinutes, schedule.durationMinutes * 60)

        _uiState.update { it.copy(
            selectedTaskId = schedule.id, // [v1.7.6-patch] 스케줄 ID를 taskId로 활용하여 추적성 확보
            selectedTaskTitle = schedule.taskTitle,
            currentScheduleId = schedule.id,
            sessionTotalMinutes = schedule.durationMinutes,
            alarmIntervalMinutes = schedule.intervalMinutes,
            restMinutes = schedule.restMinutes,
            isTimerActive = false,
            // [v1.8.3-patch13] 로드된 작업의 설정에 맞춰 UI 즉시 동기화
            timeBlocks = newBlocks,
            remainingSeconds = if (newBlocks.isNotEmpty()) newBlocks.first().durationMinutes * 60 else schedule.durationMinutes * 60,
            totalRemainingSeconds = schedule.durationMinutes * 60,
            currentBlockIndex = 0
        ) }
    }

    fun stopTimer() {
        sessions.stop()
        resetSelection()
    }

    private fun resetSelection() {
        _uiState.update { state ->
            val defTotalMin = defaults.defaultTotalMinutes
            val defIntervalMin = defaults.storedAlarmIntervalMinutes
            val defRestMin = defaults.storedRestMinutes
            val defTotalSec = defTotalMin * 60
            val defIntervalSec = defIntervalMin * 60

            state.copy(
                isRunning = false,
                isTimerActive = false,
                selectedTaskId = null,
                selectedTaskTitle = "작업을 선택하세요",
                currentScheduleId = null,
                sessionTotalMinutes = defTotalMin,
                alarmIntervalMinutes = defIntervalMin,
                restMinutes = defRestMin,
                totalRemainingSeconds = defTotalSec,
                remainingSeconds = minOf(defIntervalSec, defTotalSec),
                currentBlockIndex = 0,
                timeBlocks = generateBlocks(defIntervalMin, defRestMin, defTotalSec)
            )
        }
    }

    fun toggleTimer() {
        val state = _uiState.value
        when (sessions.state.value?.phase) {
            Phase.RUNNING -> sessions.pause()
            Phase.PAUSED -> sessions.resume()
            else -> {
                val title = state.selectedTaskTitle?.takeUnless { it == "작업을 선택하세요" }
                    ?: state.tasks.find { it.id == state.selectedTaskId }?.title ?: "집중 세션"
                startSession(state.selectedTaskId, title, state.currentScheduleId)
            }
        }
    }

    fun selectTask(taskId: String?) {
        val state = uiState.value
        if (state.isTimerActive) return
        if (taskId == null || state.selectedTaskId == taskId) return resetSelection()
        val task = state.tasks.find { it.id == taskId } ?: return
        if (task.intervalMinutes != null) {
            loadScheduledSession(ScheduleBlock(
                id = task.id, taskTitle = task.title, startTimeMillis = task.startTimeMillis,
                durationMinutes = task.durationMinutes, intervalMinutes = task.intervalMinutes,
                restMinutes = task.restMinutes ?: 0
            ))
        } else {
            resetSelection()
            _uiState.update { it.copy(selectedTaskId = task.id, selectedTaskTitle = task.title) }
        }
    }

    fun clearIfSelected(id: String) {
        if (uiState.value.selectedTaskId == id) selectTask(null)
    }

    fun toggleTaskCompletion(task: Task) {
        viewModelScope.launch { repository.toggle(task.id) }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            repository.delete(task.id)
            clearIfSelected(task.id)
        }
    }
}
