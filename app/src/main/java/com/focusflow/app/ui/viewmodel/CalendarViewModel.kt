package com.focusflow.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.focusflow.app.FocusFlowApplication
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import com.focusflow.app.model.ScheduleBlock
import java.util.Calendar
import com.focusflow.app.model.Recurrence
import com.focusflow.app.model.repeatAt
import com.focusflow.app.model.overlaps
import kotlinx.coroutines.ExperimentalCoroutinesApi

data class CalendarUiState(
    val allSchedules: List<ScheduleBlock> = emptyList(),
    val dailySchedules: List<ScheduleBlock> = emptyList(),
    val selectedBlocks: Set<Long> = emptySet(),
    val selectionAnchor: Long? = null,
    val storedAlarmIntervalMinutes: Int = 15,
    val storedRestMinutes: Int = 0,
    val conflict: Boolean = false,
    val isCalendarMonthlyView: Boolean = false
)

class CalendarViewModel(app: Application) : AndroidViewModel(app) {
    private val owner = app as FocusFlowApplication
    private val scheduleRepository = owner.scheduleRepository
    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState = _uiState.asStateFlow()
    private val _selectedDate = MutableStateFlow(System.currentTimeMillis())
    val selectedDate = _selectedDate.asStateFlow()

    init {
        observeDailySchedules()
        scheduleRepository.getAllSchedules().onEach { items ->
            _uiState.update { it.copy(allSchedules = items) }
        }.launchIn(viewModelScope)
        owner.settingsRepository.settings.onEach { settings ->
            _uiState.update { it.copy(
                storedAlarmIntervalMinutes = settings.storedAlarmIntervalMinutes,
                storedRestMinutes = settings.storedRestMinutes
            ) }
        }.launchIn(viewModelScope)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeDailySchedules() {
        selectedDate.flatMapLatest { date ->
            scheduleRepository.getSchedulesForDay(date)
        }.onEach { daily ->
            _uiState.update { it.copy(dailySchedules = daily) }
        }.launchIn(viewModelScope)
    }

    fun selectDate(date: Long) {
        _selectedDate.value = date
    }

    fun setCalendarMonthlyView(isMonthly: Boolean) {
        _uiState.update { it.copy(isCalendarMonthlyView = isMonthly) }
    }

    fun clearSelectedBlocks() {
        _uiState.update { it.copy(selectedBlocks = emptySet(), selectionAnchor = null) }
    }

    fun toggleBlock(blockTime: Long) {
        _uiState.update { state ->
            val anchor = state.selectionAnchor
            if (anchor == null) {
                // 첫 선택: 앵커로 설정
                state.copy(
                    selectedBlocks = setOf(blockTime),
                    selectionAnchor = blockTime
                )
            } else if (anchor == blockTime) {
                // 앵커를 다시 누르면 전체 취소
                state.copy(
                    selectedBlocks = emptySet(),
                    selectionAnchor = null
                )
            } else {
                // 범위 선택: 앵커와 현재 터치 지점 사이의 블록 선택
                // [v1.8.0] 장애물(기존 일정)이 있으면 그 전까지만 선택되도록 개선
                val intervalMillis = 15 * 60 * 1000L
                val isForward = blockTime > anchor

                val newSelected = mutableSetOf<Long>()

                if (isForward) {
                    var current = anchor
                    while (current <= blockTime) {
                        val isOverlapping = state.dailySchedules.any { s ->
                            val sStart = s.startTimeMillis
                            val sEnd = sStart + s.durationMinutes * 60 * 1000L
                            current >= sStart && current < sEnd
                        }
                        if (isOverlapping && current != anchor) break // 앵커 제외 장애물 발견 시 중단
                        newSelected.add(current)
                        current += intervalMillis
                    }
                } else {
                    var current = anchor
                    while (current >= blockTime) {
                        val isOverlapping = state.dailySchedules.any { s ->
                            val sStart = s.startTimeMillis
                            val sEnd = sStart + s.durationMinutes * 60 * 1000L
                            current >= sStart && current < sEnd
                        }
                        if (isOverlapping && current != anchor) break
                        newSelected.add(current)
                        current -= intervalMillis
                    }
                }

                state.copy(
                    selectedBlocks = newSelected
                )
            }
        }
    }

    fun dismissConflict() = _uiState.update { it.copy(conflict = false) }

    fun addSchedule(
        taskTitle: String,
        durationMinutes: Int,
        startTimeHour: Int, // 기존 UI 호환성을 위해 유지하되, 내부에서는 selectedBlocks 우선 사용
        startTimeMinute: Int,
        onCreated: ((ScheduleBlock) -> Unit)? = null,
        intervalMinutes: Int = 15,
        restMinutes: Int = 0,
        repeat: Recurrence = Recurrence.ONCE,
        count: Int = 1
    ) {
        val selectedBlocks = _uiState.value.selectedBlocks
        viewModelScope.launch {
            // [v1.8.3-patch7] 날짜 계산 버그 근본 해결:
            // UI에서 선택된 블록들(selectedBlocks) 중 가장 이른 시간을 실제 시작 시간으로 사용합니다.
            // 이렇게 하면 날짜를 넘나들며 선택하더라도 첫 블록의 정확한 날짜/시간이 보존됩니다.
            val finalStartTimeMillis = if (selectedBlocks.isNotEmpty()) {
                selectedBlocks.minOrNull()!!
            } else {
                // 백업 로직: 선택된 블록이 없는 경우(직접 입력 등)에만 기존의 _selectedDate 기반 계산 수행
                val baseCal = Calendar.getInstance().apply { timeInMillis = _selectedDate.value }
                Calendar.getInstance().apply {
                    clear()
                    set(baseCal.get(Calendar.YEAR), baseCal.get(Calendar.MONTH), baseCal.get(Calendar.DAY_OF_MONTH),
                        startTimeHour, startTimeMinute, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            }

            val schedule = ScheduleBlock(
                taskTitle = taskTitle,
                startTimeMillis = finalStartTimeMillis,
                durationMinutes = durationMinutes,
                intervalMinutes = intervalMinutes,
                restMinutes = restMinutes
            )
            val series = schedule.repeatAt(repeat, count)
            if (series.zipWithNext().any { (a, b) -> a.overlaps(b) } || !scheduleRepository.insertSeries(series)) {
                _uiState.update { it.copy(conflict = true) }
                return@launch
            }

            onCreated?.invoke(schedule)
        }
    }

    fun updateSchedule(schedule: ScheduleBlock, newTitle: String, newDuration: Int) {
        viewModelScope.launch {
            scheduleRepository.editSchedule(schedule.id, newTitle, newDuration)
        }
    }

    fun deleteSchedule(schedule: ScheduleBlock) {
        viewModelScope.launch { owner.taskRepository.delete(schedule.id) }
    }
}
