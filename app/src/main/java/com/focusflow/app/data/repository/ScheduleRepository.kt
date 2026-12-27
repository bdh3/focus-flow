package com.focusflow.app.data.repository

import com.focusflow.app.data.local.ScheduleDao
import com.focusflow.app.model.ScheduleBlock
import kotlinx.coroutines.flow.Flow
import java.util.Calendar

class ScheduleRepository(private val scheduleDao: ScheduleDao) {

    suspend fun editSchedule(id: String, title: String, minutes: Int) =
        scheduleDao.editSchedule(id, title, minutes)

    fun between(start: Long, end: Long) = scheduleDao.getSchedulesForDay(start, end)

    fun getSchedulesForDay(dateInMillis: Long): Flow<List<ScheduleBlock>> {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = dateInMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfDay = calendar.timeInMillis
        calendar.add(Calendar.DAY_OF_YEAR, 1)
        val endOfDay = calendar.timeInMillis
        
        return scheduleDao.getSchedulesForDay(startOfDay, endOfDay)
    }

    suspend fun insertSeries(items: List<ScheduleBlock>) = scheduleDao.insertSeries(items)

    fun getAllSchedules(): Flow<List<ScheduleBlock>> {
        return scheduleDao.getAllSchedules()
    }
}
