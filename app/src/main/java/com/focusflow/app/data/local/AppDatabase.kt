package com.focusflow.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.focusflow.app.model.DailyStats

@Database(
    entities = [TaskRecord::class, PlanRecord::class, DailyStats::class, FocusSession::class, FocusSlice::class],
    version = 6, exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun backupDao(): BackupDao
    abstract fun taskDao(): TaskDao
    abstract fun statsDao(): StatsDao
    abstract fun scheduleDao(): ScheduleDao
}
