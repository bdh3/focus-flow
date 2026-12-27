package com.focusflow.app.data.local

import androidx.room.*
import com.focusflow.app.model.DailyStats
import com.google.gson.Gson
import java.time.LocalDate

data class Backup(
    val format: String,
    val tasks: List<TaskRecord>,
    val plans: List<PlanRecord>,
    val sessions: List<FocusSession>,
    val slices: List<FocusSlice>,
    val legacy: List<DailyStats>
) {
    fun encode(): String = Gson().toJson(this)

    companion object {
        const val FORMAT = "focus-flow/1"
        fun decode(json: String): Backup {
            val data = Gson().fromJson(json, Backup::class.java)
            with(data) {
                require(format == FORMAT)
                val taskIds = tasks.map { it.id }.toSet()
                val sessionIds = sessions.map { it.id }.toSet()
                require(taskIds.size == tasks.size && sessionIds.size == sessions.size)
                require(tasks.all { it.id.isNotBlank() && it.title.isNotBlank() && it.description.length <= 100000 })
                require(plans.distinctBy { it.id }.size == plans.size)
                require(plans.all {
                    it.id in taskIds && it.durationMinutes in 1..10080 &&
                        it.intervalMinutes in 1..10080 && it.restMinutes in 0..10080 &&
                        it.startTimeMillis in 0..253402300799999L
                })
                sessions.forEach {
                    require(it.id.isNotBlank() && it.title.length <= 100000 && it.plannedSeconds > 0)
                    LocalDate.parse(it.finishedDay)
                }
                require(slices.distinctBy { it.sessionId to it.sequence }.size == slices.size)
                slices.forEach {
                    require(it.sessionId in sessionIds && it.kind in FOCUS..PAUSE &&
                        it.durationMillis in 1..90000000 && it.sequence >= 0)
                    LocalDate.parse(it.day)
                }
                legacy.forEach { LocalDate.parse(it.date) }
            }
            return data
        }
    }
}

@Dao
interface BackupDao {
    @Query("SELECT * FROM tasks") suspend fun tasks(): List<TaskRecord>
    @Query("SELECT * FROM plans") suspend fun plans(): List<PlanRecord>
    @Query("SELECT * FROM focus_sessions") suspend fun sessions(): List<FocusSession>
    @Query("SELECT * FROM focus_slices") suspend fun slices(): List<FocusSlice>
    @Query("SELECT * FROM daily_stats") suspend fun legacy(): List<DailyStats>

    @Transaction
    suspend fun snapshot() = Backup(Backup.FORMAT, tasks(), plans(), sessions(), slices(), legacy())

    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun addTasks(items: List<TaskRecord>): List<Long>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun addSessions(items: List<FocusSession>): List<Long>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun addLegacy(items: List<DailyStats>): List<Long>
    @Insert suspend fun addPlans(items: List<PlanRecord>)
    @Insert suspend fun addSlices(items: List<FocusSlice>)

    @Transaction
    suspend fun merge(data: Backup): Int {
        val tasks = addTasks(data.tasks).mapIndexedNotNull { i, row ->
            if (row == -1L) null else data.tasks[i].id
        }.toSet()
        val sessions = addSessions(data.sessions).mapIndexedNotNull { i, row ->
            if (row == -1L) null else data.sessions[i].id
        }.toSet()
        addPlans(data.plans.filter { it.id in tasks })
        addSlices(data.slices.filter { it.sessionId in sessions })
        return tasks.size + sessions.size + addLegacy(data.legacy).count { it != -1L }
    }
}
