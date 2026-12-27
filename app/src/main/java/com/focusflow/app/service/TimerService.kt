package com.focusflow.app.service

import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.focusflow.app.FocusFlowApplication
import com.focusflow.app.R
import com.focusflow.app.ui.MainActivity
import com.focusflow.app.util.NotificationHelper
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.distinctUntilChangedBy

class TimerService : Service() {
    private val scope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
    private val sessions get() = (application as FocusFlowApplication).sessions
    private lateinit var lock: PowerManager.WakeLock

    override fun onCreate() {
        super.onCreate()
        lock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "FocusFlow::TimerWakeLock")
        sessions.restore()
        scope.launch {
            sessions.state.distinctUntilChangedBy {
                Triple(it?.session?.id, it?.phase, it?.block?.index)
            }.collect { state ->
                if (lock.isHeld) lock.release()
                if (state == null) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    return@collect
                }
                if (state.phase == Phase.RUNNING) lock.acquire(alarmDelay(state.remaining) + 60000)
                val config = state.session.config
                val status = when (state.phase) {
                    Phase.PAUSED -> "일시정지됨"
                    Phase.FINISHED -> "종료"
                    Phase.RUNNING -> if (config.plan.resting(state.block.index)) "휴식 중" else "집중 중"
                }
                val open = PendingIntent.getActivity(this@TimerService, 0,
                    Intent(this@TimerService, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
                val notification = NotificationCompat.Builder(this@TimerService, NotificationHelper.SILENT_SERVICE_CHANNEL_ID)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle("Focus Flow")
                    .setContentText("${config.title.ifEmpty { "집중 세션" }}: $status")
                    .setContentIntent(open)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .build()
                startForeground(NotificationHelper.SERVICE_NOTIFICATION_ID, notification)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.getBooleanExtra("stop_alarm", false) == true) {
            if (intent.getBooleanExtra("isFinished", false) && sessions.state.value?.phase == Phase.FINISHED) {
                sessions.stop()
            } else {
                NotificationHelper.getInstance(this).stopAllAlerts()
            }
        }
        if (sessions.state.value == null) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        if (lock.isHeld) lock.release()
        super.onDestroy()
    }
}
