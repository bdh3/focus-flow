package com.focusflow.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.util.Log
import com.focusflow.app.FocusFlowApplication

class TimerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AlarmScheduler.ACTION) return
        val id = intent.getStringExtra("session") ?: return
        context.getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "FocusFlow:ReceiverWakeLock").acquire(5000L)
        val sessions = (context.applicationContext as FocusFlowApplication).sessions
        sessions.alarm(id)
        if (sessions.state.value?.session?.id != id) return
        try {
            context.startForegroundService(Intent(context, TimerService::class.java))
        } catch (error: IllegalStateException) {
            Log.w("TimerAlarmReceiver", "Background service start unavailable", error)
        }
    }
}
