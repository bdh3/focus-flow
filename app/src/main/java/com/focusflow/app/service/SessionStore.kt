package com.focusflow.app.service

import android.content.Context
import android.util.AtomicFile
import android.util.Log
import com.google.gson.Gson
import java.io.File

internal object SessionCodec {
    private val gson = Gson()
    fun encode(session: Session): String = gson.toJson(session)
    fun decode(json: String): Session? = runCatching {
        gson.fromJson(json, Session::class.java).also {
            it.config.plan
            require(java.util.UUID.fromString(it.id).toString() == it.id && it.index >= 0)
        }
    }.getOrNull()
}

internal class SessionStore(context: Context) {
    private val journal = File(context.noBackupFilesDir, "pending-sessions")
    private val gson = Gson()
    private val file = AtomicFile(File(context.noBackupFilesDir, "timer-session-v1.json"))

    fun read(): Session? = try {
        SessionCodec.decode(file.readFully().decodeToString())
    } catch (_: java.io.FileNotFoundException) {
        null
    } catch (error: java.io.IOException) {
        Log.e("SessionStore", "Cannot read timer checkpoint", error)
        null
    }

    fun write(session: Session?) {
        if (session == null) return file.delete()
        save(file, SessionCodec.encode(session))
    }

    private fun entry(id: String) = AtomicFile(File(journal, "${java.util.UUID.fromString(id)}.json"))

    fun enqueue(result: SessionResult) {
        if (save(entry(result.session.id), gson.toJson(result))) file.delete()
    }

    fun acknowledge(id: String) {
        entry(id).delete()
        if (read()?.id == id) file.delete()
    }

    fun pending(): List<SessionResult> = journal.listFiles().orEmpty()
        .filter { it.extension == "json" }
        .mapNotNull { item ->
            runCatching {
                gson.fromJson(AtomicFile(item).readFully().decodeToString(), SessionResult::class.java)
                    .also { require(it.session.id == item.nameWithoutExtension) }
            }.onFailure { Log.e("SessionStore", "Cannot read pending session", it) }.getOrNull()
        }

    private fun save(file: AtomicFile, json: String): Boolean {
        return try {
            val out = file.startWrite()
            try {
                out.write(json.encodeToByteArray())
                file.finishWrite(out)
                true
            } catch (error: java.io.IOException) {
                file.failWrite(out)
                throw error
            }
        } catch (error: java.io.IOException) {
            Log.e("SessionStore", "Cannot save timer checkpoint", error)
            false
        }
    }
}
