package com.focusflow.app.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

internal val migration4Sql = listOf(
    "ALTER TABLE tasks RENAME TO legacy_tasks",
    """CREATE TABLE tasks (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL,
        description TEXT NOT NULL, isCompleted INTEGER NOT NULL, createdAt INTEGER NOT NULL,
        scheduledDateMillis INTEGER NOT NULL)""",
    """INSERT INTO tasks
        SELECT t.id, COALESCE(s.taskTitle, t.title), t.description,
            MAX(t.isCompleted, COALESCE(s.isCompleted, 0)), t.createdAt, t.scheduledDateMillis
        FROM legacy_tasks t LEFT JOIN schedule_blocks s ON t.id = s.id""",
    """INSERT INTO tasks
        SELECT id, taskTitle, '', isCompleted, startTimeMillis, 0
        FROM schedule_blocks WHERE id NOT IN (SELECT id FROM tasks)""",
    """CREATE TABLE plans (id TEXT NOT NULL PRIMARY KEY, startTimeMillis INTEGER NOT NULL,
        durationMinutes INTEGER NOT NULL, intervalMinutes INTEGER NOT NULL,
        restMinutes INTEGER NOT NULL, color INTEGER NOT NULL,
        FOREIGN KEY(id) REFERENCES tasks(id) ON DELETE CASCADE)""",
    "CREATE INDEX index_plans_startTimeMillis ON plans(startTimeMillis)",
    """INSERT INTO plans SELECT id, startTimeMillis, MAX(1, durationMinutes),
        MAX(1, intervalMinutes), MAX(0, restMinutes), color FROM schedule_blocks""",
    """INSERT INTO plans SELECT id, startTimeMillis, durationMinutes, 15, 0, 0
        FROM legacy_tasks WHERE startTimeMillis > 0 AND durationMinutes > 0
        AND id NOT IN (SELECT id FROM plans)""",
    "DROP TABLE schedule_blocks",
    "DROP TABLE legacy_tasks",
    """CREATE TABLE focus_sessions (id TEXT NOT NULL PRIMARY KEY, taskId TEXT, title TEXT NOT NULL,
        startedAt INTEGER NOT NULL, endedAt INTEGER NOT NULL, plannedSeconds INTEGER NOT NULL,
        finishedDay TEXT NOT NULL, completed INTEGER NOT NULL)""",
    "CREATE INDEX index_focus_sessions_finishedDay ON focus_sessions(finishedDay)",
    """CREATE TABLE focus_slices (sessionId TEXT NOT NULL, sequence INTEGER NOT NULL,
        blockIndex INTEGER NOT NULL, day TEXT NOT NULL, startMillis INTEGER NOT NULL,
        durationMillis INTEGER NOT NULL, completedBlock INTEGER NOT NULL,
        PRIMARY KEY(sessionId, sequence), FOREIGN KEY(sessionId) REFERENCES focus_sessions(id) ON DELETE CASCADE)""",
    "CREATE INDEX index_focus_slices_day ON focus_slices(day)"
)

internal val migration4To5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        migration4Sql.forEach { db.execSQL(it) }
    }
}
