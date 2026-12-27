package com.focusflow.app.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.util.Log
import com.focusflow.app.ui.MainActivity

internal class AlarmScheduler(private val context: Context) {
    private val manager = context.getSystemService(AlarmManager::class.java)

    companion object {
        const val ACTION = "com.focusflow.app.ALARM_ACTION"
    }

    private fun operation(flags: Int, id: String? = null): PendingIntent? {
        val intent = Intent(context, TimerAlarmReceiver::class.java)
            .setAction(ACTION).addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
            .putExtra("session", id)
        return PendingIntent.getBroadcast(context, 9999, intent, flags or PendingIntent.FLAG_IMMUTABLE)
    }

    fun cancel() {
        operation(PendingIntent.FLAG_NO_CREATE)?.let {
            manager.cancel(it)
            it.cancel()
        }
    }

    fun schedule(state: TimerState) {
        cancel()
        if (state.phase != Phase.RUNNING) return
        val alarm = operation(PendingIntent.FLAG_CANCEL_CURRENT, state.session.id) ?: return
        val show = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE)
        val trigger = System.currentTimeMillis() + (state.nextAlarm - SystemClock.elapsedRealtime()).coerceAtLeast(1)
        try {
            manager.setAlarmClock(AlarmManager.AlarmClockInfo(trigger, show), alarm)
        } catch (error: SecurityException) {
            Log.w("AlarmScheduler", "Exact alarm unavailable, using foreground clock", error)
        }
    }
}
