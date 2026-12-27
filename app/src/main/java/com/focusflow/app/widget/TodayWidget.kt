package com.focusflow.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import androidx.room.InvalidationTracker
import com.focusflow.app.FocusFlowApplication
import com.focusflow.app.R
import com.focusflow.app.ui.MainActivity
import com.focusflow.app.ui.viewmodel.dayWindow
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

class TodayWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        refresh(context.applicationContext as FocusFlowApplication) { pending?.finish() }
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val mutex = Mutex()

        fun observe(app: FocusFlowApplication, tracker: InvalidationTracker) {
            tracker.addObserver(object : InvalidationTracker.Observer(
                "tasks", "plans", "focus_sessions", "focus_slices", "daily_stats"
            ) {
                override fun onInvalidated(tables: Set<String>) { refresh(app) }
            })
        }

        private fun refresh(app: FocusFlowApplication, finish: () -> Unit = {}) {
            scope.launch {
                try {
                    withTimeout(8500) {
                        mutex.withLock { render(app) }
                    }
                } catch (error: Exception) {
                    Log.w("TodayWidget", "Widget refresh failed", error)
                } finally {
                    finish()
                }
            }
        }

        private suspend fun render(app: FocusFlowApplication) {
            val manager = AppWidgetManager.getInstance(app)
            val ids = manager.getAppWidgetIds(ComponentName(app, TodayWidget::class.java))
            if (ids.isEmpty()) return
            val today = LocalDate.now()
            val window = dayWindow()
            val tasks = app.taskRepository.getTasksForRange(window.start, window.next).first()
            val done = tasks.count { it.isCompleted }
            val stats = app.statsRepository.summaries(today.toString(), today.plusDays(1).toString())
                .first().firstOrNull()
            val views = RemoteViews(app.packageName, R.layout.widget_today)
            views.setTextViewText(R.id.widget_focus, app.getString(R.string.widget_focus,
                (stats?.focusMillis ?: 0L) / 60000, (stats?.restMillis ?: 0L) / 60000))
            views.setTextViewText(R.id.widget_tasks, app.getString(R.string.widget_tasks, done, tasks.size))
            views.setProgressBar(R.id.widget_progress, tasks.size.coerceAtLeast(1), done, false)
            views.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(app, 510,
                Intent(app, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE))
            manager.updateAppWidget(ids, views)
        }
    }
}
