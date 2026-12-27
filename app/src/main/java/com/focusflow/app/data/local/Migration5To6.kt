package com.focusflow.app.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

internal const val migration5Sql = "ALTER TABLE focus_slices ADD COLUMN kind INTEGER NOT NULL DEFAULT 0"

internal val migration5To6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) = db.execSQL(migration5Sql)
}
