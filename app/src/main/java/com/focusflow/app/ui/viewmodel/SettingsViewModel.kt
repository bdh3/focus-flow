package com.focusflow.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.focusflow.app.FocusFlowApplication
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import android.content.Intent
import com.focusflow.app.data.local.Backup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import android.net.Uri
import android.provider.Settings
import com.focusflow.app.data.prefs.AppSettings
import com.focusflow.app.service.Phase
import com.focusflow.app.util.NotificationHelper

class SettingsViewModel(private val app: Application) : AndroidViewModel(app) {
    private val owner = app as FocusFlowApplication
    private val settingsRepository = owner.settingsRepository
    private val notificationHelper = NotificationHelper.getInstance(app)
    val uiState = settingsRepository.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())
    val locked = owner.sessions.state.map {
        it?.phase == Phase.RUNNING || it?.phase == Phase.PAUSED
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val busy = MutableStateFlow(false)
    val pending = MutableStateFlow<Backup?>(null)
    val backupStatus = MutableStateFlow<String?>(null)

    private fun transfer(action: suspend () -> String) {
        if (!busy.compareAndSet(false, true)) return
        backupStatus.value = null
        viewModelScope.launch {
            try {
                backupStatus.value = withContext(Dispatchers.IO) { action() }
            } catch (error: Exception) {
                backupStatus.value = "처리하지 못했습니다. 파일 형식, 크기(최대 16MB), 저장 권한을 확인해 주세요."
            } finally {
                busy.value = false
            }
        }
    }

    fun export(uri: Uri) = transfer {
        val bytes = owner.backups.snapshot().encode().encodeToByteArray()
        require(bytes.size <= 16 * 1024 * 1024)
        requireNotNull(app.contentResolver.openOutputStream(uri, "wt")).use { it.write(bytes) }
        "백업을 저장했습니다."
    }

    fun inspect(uri: Uri) = transfer {
        val out = ByteArrayOutputStream()
        requireNotNull(app.contentResolver.openInputStream(uri)).use { stream ->
            val buffer = ByteArray(8192)
            while (true) {
                val n = stream.read(buffer)
                if (n < 0) break
                require(out.size() + n <= 16 * 1024 * 1024)
                out.write(buffer, 0, n)
            }
        }
        pending.value = Backup.decode(out.toString("UTF-8"))
        "백업 파일을 확인했습니다."
    }

    fun cancelImport() { pending.value = null }

    fun merge() {
        val data = pending.value ?: return
        if (locked.value || busy.value) return
        cancelImport()
        transfer {
            val count = owner.backups.merge(data)
            "작업·세션·이전 통계 중 ${count}건을 추가했습니다."
        }
    }

    fun save(value: AppSettings) {
        if (!locked.value) viewModelScope.launch { settingsRepository.save(value) }
    }

    fun stopSoundPreview() {
        notificationHelper.stopSound()
    }

    fun setDarkMode(mode: Int) {
        viewModelScope.launch {
            settingsRepository.setDarkMode(mode)
        }
    }

    fun setFontSizeScale(scale: Float) {
        viewModelScope.launch {
            settingsRepository.setFontSizeScale(scale)
        }
    }

    fun setFocusRingtoneUri(uri: String?) {
        viewModelScope.launch {
            settingsRepository.setFocusRingtoneUri(uri)
        }
    }

    fun setRestRingtoneUri(uri: String?) {
        viewModelScope.launch {
            settingsRepository.setRestRingtoneUri(uri)
        }
    }

    fun setFinishRingtoneUri(uri: String?) {
        viewModelScope.launch {
            settingsRepository.setFinishRingtoneUri(uri)
        }
    }

    fun previewSound(soundId: String, type: String) {
        val state = uiState.value
        val uri = when (type) {
            "focus" -> state.focusRingtoneUri
            "rest" -> state.restRingtoneUri
            else -> state.finishRingtoneUri
        }
        notificationHelper.playSound(soundId, uri, isLooping = false)
    }

    fun previewVibration(patternId: String) {
        notificationHelper.vibratePreview(patternId)
    }

    fun isIgnoringBatteryOptimizations(): Boolean {
        val pm = app.getSystemService(android.content.Context.POWER_SERVICE) as android.os.PowerManager
        return pm.isIgnoringBatteryOptimizations(app.packageName)
    }

    fun requestIgnoreBatteryOptimizations() {
        val intent = Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${app.packageName}")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        app.startActivity(intent)
    }

    fun canDrawOverlays(): Boolean {
        return Settings.canDrawOverlays(app)
    }

    fun requestDrawOverlaysPermission() {
        val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
            data = Uri.parse("package:${app.packageName}")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        app.startActivity(intent)
    }

}
