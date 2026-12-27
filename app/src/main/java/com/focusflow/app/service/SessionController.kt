package com.focusflow.app.service

import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import com.focusflow.app.FocusFlowApplication
import com.focusflow.app.util.BlockType
import com.focusflow.app.util.NotificationHelper
import com.focusflow.app.util.VibrationPattern
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

// All commands, including broadcast delivery, are serialized on the application main thread.
internal class SessionController(private val app: FocusFlowApplication) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val store = SessionStore(app)
    private val alarms = AlarmScheduler(app)
    private val alerts = NotificationHelper.getInstance(app)
    private val boot = Settings.Global.getInt(app.contentResolver, Settings.Global.BOOT_COUNT, -1)
    private val current = MutableStateFlow<TimerState?>(null)
    val state = current.asStateFlow()
    private var timer: Job? = null
    private var cleanup: Job? = null
    private var initialized = false

    private fun now() = ClockSample(SystemClock.elapsedRealtime(), System.currentTimeMillis(), boot)

    fun restore() {
        if (initialized) return
        initialized = true
        val pending = store.pending()
        pending.forEach { record(it, retry = true) }
        val saved = store.read() ?: return
        if (pending.any { it.session.id == saved.id }) return
        val sample = now()
        val session = TimerEngine.restore(saved, sample)
        val expired = if (saved.boot == boot) sample.elapsed - saved.deadline else sample.wall - saved.wallDeadline
        publish(session, sample, command = true, silentFinish = expired >= NotificationHelper.ALARM_TIMEOUT_MS)
    }

    fun start(config: TimerConfig) {
        initialized = true
        cleanup?.cancel()
        alerts.stopAllAlerts()
        val sample = now()
        publish(TimerEngine.start(config, sample).capture(sample), sample, command = true)
    }

    fun pause() = change(Phase.RUNNING, TimerEngine::pause)
    fun resume() = change(Phase.PAUSED, TimerEngine::resume)
    fun skip() = change(Phase.RUNNING, Session::skipRecorded, true)

    private fun change(expected: Phase, action: (Session, ClockSample) -> Session, manual: Boolean = false) {
        val old = current.value ?: return
        if (old.phase != expected) return
        val sample = now()
        publish(action(old.session.capture(sample), sample), sample, command = true, manual = manual)
    }

    fun alarm(id: String) {
        restore()
        val active = current.value ?: return
        if (active.phase != Phase.RUNNING || active.session.id != id) return
        publish(active.session, now())
        // AlarmClock uses wall time. Re-arm if a clock change delivered it early.
        current.value?.let { latest ->
            if (latest.phase == Phase.RUNNING && latest.block.index == active.block.index) alarms.schedule(latest)
        }
    }

    private fun publish(
        session: Session, sample: ClockSample, command: Boolean = false,
        manual: Boolean = false, silentFinish: Boolean = false
    ) {
        val next = TimerEngine.state(session, sample.elapsed)
        val changed = next.block.index != session.index
        val done = next.phase == Phase.FINISHED
        current.value = next
        if (!command && !changed && !done) return
        timer?.cancel()
        if (!done) store.write(next.session)
        alarms.schedule(next)
        if (next.phase == Phase.RUNNING) {
            timer = scope.launch(start = CoroutineStart.LAZY) {
                while (isActive) {
                    val millis = session.deadline - SystemClock.elapsedRealtime()
                    if (millis > 0) delay((millis - 1).mod(1000L) + 1)
                    publish(next.session, now())
                }
            }
            timer?.start()
        }
        if ((done && !silentFinish) || (changed && next.phase == Phase.RUNNING)) notifyTransition(next, manual)
        if (done) {
            record(session.result(sample, completed = true))
            if (silentFinish) {
                current.value = null
                return
            }
            cleanup = scope.launch {
                delay(NotificationHelper.ALARM_TIMEOUT_MS + 2000)
                if (current.value?.session?.id == session.id) stop()
            }
        }
    }

    private fun record(result: SessionResult, retry: Boolean = false) {
        if (!retry) store.enqueue(result)
        scope.launch {
            try {
                app.statsRepository.record(result.session, result.slices)
                store.acknowledge(result.session.id)
            } catch (error: Exception) {
                Log.e("SessionController", "Could not save focus session", error)
            }
        }
    }

    fun stop() {
        timer?.cancel()
        cleanup?.cancel()
        alarms.cancel()
        val active = current.value
        if (active != null && active.phase != Phase.FINISHED) {
            val result = active.session.result(now(), completed = false)
            record(result)
        }
        current.value = null
        alerts.stopAllAlerts()
    }

    private fun notifyTransition(state: TimerState, manual: Boolean) {
        val c = state.session.config
        val finished = state.phase == Phase.FINISHED
        val rest = !finished && c.plan.resting(state.block.index)
        val label = when {
            finished -> "종료"
            rest -> "휴식 시작"
            c.restMinutes == 0 -> "집중"
            else -> "집중 시작"
        }
        alerts.showBlockTransitionNotification(
            taskTitle = "${c.title.ifEmpty { "집중 세션" }}: $label",
            elapsedMinutes = (c.totalSecondsAtStart - state.remaining) / 60,
            isFinished = finished,
            currentBlockType = if (rest) BlockType.REST else BlockType.FOCUS,
            focusVibrationPattern = VibrationPattern.fromId(c.focusPatternId).pattern,
            restVibrationPattern = VibrationPattern.fromId(c.restPatternId).pattern,
            finishVibrationPattern = VibrationPattern.fromId(c.finishPatternId).pattern,
            focusSoundId = c.focusSound, restSoundId = c.restSound, finishSoundId = c.finishSound,
            vibrationEnabled = c.vibrate, soundEnabled = c.sound, useFullScreen = c.useFullScreen,
            ringtoneUri = when {
                finished -> c.finishRingtoneUri
                rest -> c.restRingtoneUri
                else -> c.focusRingtoneUri
            },
            isManualSkip = manual
        )
    }
}
