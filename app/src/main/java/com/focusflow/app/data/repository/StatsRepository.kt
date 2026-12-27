package com.focusflow.app.data.repository

import com.focusflow.app.data.local.*
import com.focusflow.app.model.DaySummary
import kotlinx.coroutines.flow.Flow

class StatsRepository(private val dao: StatsDao) {
    fun summaries(start: String, end: String): Flow<List<DaySummary>> = dao.summaries(start, end)

    suspend fun record(session: FocusSession, slices: List<FocusSlice>) =
        dao.record(session, slices)
}
