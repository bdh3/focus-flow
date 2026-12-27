package com.focusflow.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.focusflow.app.FocusFlowApplication
import com.focusflow.app.model.*
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*

data class ReportSelection(val anchor: LocalDate, val monthly: Boolean = false) {
    val period get() = reportPeriod(anchor, monthly)
}

@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModel(app: Application) : AndroidViewModel(app) {
    private val owner = app as FocusFlowApplication
    private val selection = MutableStateFlow(ReportSelection(LocalDate.now()))
    val period = selection.asStateFlow()
    val report = selection.flatMapLatest { selected ->
        val zone = ZoneId.systemDefault()
        val range = selected.period
        combine(
            owner.statsRepository.summaries(range.start.toString(), range.end.toString()),
            owner.scheduleRepository.between(range.millis(range.start, zone), range.millis(range.end, zone))
        ) { stats, plans -> buildReport(range, stats, plans, zone) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun monthly(value: Boolean) = selection.update { it.copy(monthly = value) }
    fun move(amount: Long) = selection.update {
        val next = if (it.monthly) it.anchor.plusMonths(amount) else it.anchor.plusWeeks(amount)
        it.copy(anchor = minOf(next, LocalDate.now()))
    }
    fun refresh() = selection.update { it.copy(anchor = LocalDate.now()) }
}
