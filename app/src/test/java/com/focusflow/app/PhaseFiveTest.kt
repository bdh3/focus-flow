package com.focusflow.app

import com.focusflow.app.data.local.*
import com.focusflow.app.model.*
import org.junit.Assert.*
import org.junit.Test
import java.time.*

class PhaseFiveTest {
    private val zone = ZoneId.of("America/New_York")
    private val first = LocalDateTime.of(2026, 3, 7, 9, 0).atZone(zone)
    private val item = ScheduleBlock(taskTitle = "독서", startTimeMillis = first.toInstant().toEpochMilli(),
        durationMinutes = 60, intervalMinutes = 25, restMinutes = 5)

    @Test fun dailyKeepsLocalTimeOverClockChange() {
        val items = item.repeatAt(Recurrence.DAILY, 4, zone)
        assertEquals(4, items.map { it.id }.distinct().size)
        assertEquals(item.id, items.first().id)
        assertTrue(items.all { Instant.ofEpochMilli(it.startTimeMillis).atZone(zone).hour == 9 })
        assertEquals(23L * 3600000, items[1].startTimeMillis - items[0].startTimeMillis)
    }

    @Test fun weeklyAndAdjacentSlots() {
        assertEquals(first.plusWeeks(3).toInstant().toEpochMilli(),
            item.repeatAt(Recurrence.WEEKLY, 4, zone).last().startTimeMillis)
        assertFalse(item.overlaps(item.copy(startTimeMillis = item.startTimeMillis + 3600000)))
        assertTrue(item.overlaps(item.copy(startTimeMillis = item.startTimeMillis + 3599999)))
    }

    @Test fun calendarPeriodsCrossYearsAndLeapDays() {
        val week = reportPeriod(LocalDate.parse("2026-01-01"), false)
        assertEquals("2025-12-29", week.start.toString())
        assertEquals("2026-01-05", week.end.toString())
        assertEquals(29, reportPeriod(LocalDate.parse("2024-02-07"), true).days.size)
    }

    @Test fun plansSubtractBreaksAndSplitAtMidnight() {
        val range = reportPeriod(first.toLocalDate(), false)
        val plan = item.copy(startTimeMillis = first.withHour(23).withMinute(35).toInstant().toEpochMilli())
        val stats = DaySummary("2026-03-07", 900000, 300000, 2500, 1, 1)
        val report = buildReport(range, listOf(stats), listOf(plan), zone)
        assertEquals(50 * 60000L, report.planned)
        assertEquals(25 * 60000L, report.days[5].planned)
        assertEquals(25 * 60000L, report.days[6].planned)
        assertEquals(900000L, report.total.focusMillis)
        assertEquals(7, report.days.size)
    }

    private val data = Backup(Backup.FORMAT, listOf(TaskRecord("a", "메모 📚")),
        listOf(PlanRecord("a", 10, 60, 25, 5, 0)),
        listOf(FocusSession("s", null, "세션", 1, 300, 60, "2026-03-07", true)),
        listOf(FocusSlice("s", 0, 0, "2026-03-07", 1, 299, false, REST)),
        listOf(DailyStats("2024-02-29", 10)))

    @Test fun backupRoundTripPreservesAllTables() {
        assertEquals(data, Backup.decode(data.encode()))
    }

    @Test fun restoreTwicePreservesLocalEditsAndChildCounts() = kotlinx.coroutines.runBlocking {
        val tasks = mutableMapOf<String, TaskRecord>()
        val sessions = mutableMapOf<String, FocusSession>()
        val legacy = mutableMapOf<String, DailyStats>()
        val plans = mutableListOf<PlanRecord>()
        val slices = mutableListOf<FocusSlice>()
        val dao = object : BackupDao {
            override suspend fun tasks() = tasks.values.toList()
            override suspend fun plans() = plans.toList()
            override suspend fun sessions() = sessions.values.toList()
            override suspend fun slices() = slices.toList()
            override suspend fun legacy() = legacy.values.toList()
            override suspend fun addTasks(items: List<TaskRecord>) =
                items.map { if (tasks.putIfAbsent(it.id, it) == null) 1L else -1L }
            override suspend fun addSessions(items: List<FocusSession>) =
                items.map { if (sessions.putIfAbsent(it.id, it) == null) 1L else -1L }
            override suspend fun addLegacy(items: List<DailyStats>) =
                items.map { if (legacy.putIfAbsent(it.date, it) == null) 1L else -1L }
            override suspend fun addPlans(items: List<PlanRecord>) { plans.addAll(items) }
            override suspend fun addSlices(items: List<FocusSlice>) { slices.addAll(items) }
        }
        assertEquals(3, dao.merge(data))
        assertEquals(data, dao.snapshot())
        tasks["a"] = tasks.getValue("a").copy(title = "로컬 수정")
        assertEquals(0, dao.merge(data))
        assertEquals("로컬 수정", tasks.getValue("a").title)
        assertEquals(1, plans.size)
        assertEquals(1, slices.size)
    }

    @Test fun invalidBackupsAreRejectedBeforeMerge() {
        for (bad in listOf("{}", "{", data.copy(format = "old").encode(),
            data.copy(tasks = emptyList()).encode(), data.copy(sessions = emptyList()).encode(),
            data.copy(plans = listOf(data.plans.first().copy(intervalMinutes = 0))).encode())) {
            assertTrue(runCatching { Backup.decode(bad) }.isFailure)
        }
    }
}
