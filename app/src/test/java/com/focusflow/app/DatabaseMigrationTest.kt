package com.focusflow.app

import com.focusflow.app.data.local.*
import com.google.gson.JsonParser
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.sql.DriverManager
import java.sql.Statement

class DatabaseMigrationTest {
    private fun Statement.install(version: Int) {
        val file = File("schemas/com.focusflow.app.data.local.AppDatabase/$version.json")
        val db = JsonParser.parseString(file.readText()).asJsonObject["database"].asJsonObject
        for (entry in db["entities"].asJsonArray) {
            val entity = entry.asJsonObject
            val table = entity["tableName"].asString
            fun create(sql: String) = execute(sql.replace("\${TABLE_NAME}", table))
            create(entity["createSql"].asString)
            entity["indices"]?.asJsonArray?.forEach { create(it.asJsonObject["createSql"].asString) }
        }
    }

    private fun Statement.rows(sql: String) = executeQuery(sql).use { rs ->
        buildList {
            while (rs.next()) add((1..rs.metaData.columnCount).joinToString("|") { rs.getString(it) ?: "NULL" })
        }
    }

    private fun Statement.structure(): List<String> = buildList {
        for (table in rows("SELECT name FROM sqlite_master WHERE type='table' ORDER BY name")) {
            add(table)
            addAll(rows("PRAGMA table_info($table)"))
            addAll(rows("PRAGMA foreign_key_list($table)"))
            for (index in rows("SELECT name FROM sqlite_master WHERE type='index' AND tbl_name='$table' ORDER BY name")) {
                add(index)
                addAll(rows("PRAGMA index_info($index)"))
            }
        }
    }

    private fun database(version: Int, block: Statement.() -> Unit) {
        DriverManager.getConnection("jdbc:sqlite::memory:").use { db ->
            db.createStatement().use {
                it.execute("PRAGMA foreign_keys=ON")
                it.install(version)
                it.block()
            }
        }
    }

    @Test fun versionSixMatchesUpgrade() {
        database(6) {
            val expected = structure()
            database(5) {
                execute(migration5Sql)
                assertEquals(expected, structure())
            }
        }
    }

    @Test fun migratedStructureMatchesFreshRoomSchema() {
        database(5) {
            val expected = structure()
            database(4) {
                migration4Sql.forEach { execute(it) }
                assertEquals(expected, structure())
            }
        }
    }

    @Test fun mergedRowsKeepCompletionFutureStandaloneAndStats() = database(4) {
        execute("INSERT INTO tasks VALUES ('a','old','memo',0,123,10,100,30), ('b','plain','',1,22,0,0,0)")
        execute("INSERT INTO schedule_blocks VALUES ('a','edited',100,45,1,7,25,5),('c','future',200,30,0,0,15,0)")
        execute("INSERT INTO daily_stats VALUES ('2026-01-01',4,2,1)")
        migration4Sql.forEach { execute(it) }
        assertEquals(listOf("edited|memo|1|123"), rows("SELECT title,description,isCompleted,createdAt FROM tasks WHERE id='a'"))
        assertEquals(listOf("a", "b"), rows(TODAY_SQL.replace(":start","100").replace(":end","200")).map { it.substringBefore('|') })
        assertEquals(listOf("c|future"), rows("SELECT id,taskTitle FROM ($PLAN_SQL) WHERE id='c'"))
        execute(migration5Sql)
        assertEquals(listOf("2026-01-01|240000|0|0|2|1"), rows(STATS_SQL))
        execute("DELETE FROM tasks WHERE id='a'")
        assertTrue(rows("SELECT id FROM plans WHERE id='a'").isEmpty())
        assertTrue(rows("PRAGMA foreign_key_check").isEmpty())
    }

    @Test fun historySurvivesDeletionAndRoundsOnlyAfterSumming() = database(5) {
        execute("INSERT INTO tasks VALUES ('a','x','',0,1,0)")
        for (id in 1..2) {
            execute("INSERT INTO focus_sessions VALUES ('$id','a','x',0,35000,60,'2026-01-01',1)")
            execute("INSERT INTO focus_slices VALUES ('$id',0,0,'2026-01-01',0,35000,0)")
        }
        execute(migration5Sql)
        execute("INSERT INTO focus_slices VALUES ('1',1,1,'2026-01-01',35000,5000,0,1)")
        execute("INSERT INTO focus_slices VALUES ('1',2,1,'2026-01-01',40000,10000,0,2)")
        execute("DELETE FROM tasks")
        assertEquals(listOf("2026-01-01|70000|5000|10000|1|0"), rows(STATS_SQL))
    }
}
