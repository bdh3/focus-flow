package com.focusflow.app.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.net.toUri
import com.focusflow.app.ui.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val locked by viewModel.locked.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current

    var currentPickingType by remember { mutableStateOf("focus") }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            when (currentPickingType) {
                "focus" -> viewModel.setFocusRingtoneUri(uri?.toString())
                "rest" -> viewModel.setRestRingtoneUri(uri?.toString())
                "finish" -> viewModel.setFinishRingtoneUri(uri?.toString())
            }
        }
    }

    fun getRingtoneName(uriStr: String?): String {
        if (uriStr == null) return "시스템 기본 벨소리"
        return try {
            val uri = uriStr.toUri()
            RingtoneManager.getRingtone(context, uri)?.getTitle(context) ?: "시스템 기본 벨소리"
        } catch (e: Exception) {
            "시스템 기본 벨소리"
        }
    }

    val focusRingtoneName = remember(uiState.focusRingtoneUri) { getRingtoneName(uiState.focusRingtoneUri) }
    val restRingtoneName = remember(uiState.restRingtoneUri) { getRingtoneName(uiState.restRingtoneUri) }
    val finishRingtoneName = remember(uiState.finishRingtoneUri) { getRingtoneName(uiState.finishRingtoneUri) }

    // 화면을 벗어날 때 소리 미리보기를 중단합니다.
    DisposableEffect(Unit) {
        onDispose {
            viewModel.stopSoundPreview()
        }
    }
    val alarmIntervalState = remember { mutableIntStateOf(uiState.storedAlarmIntervalMinutes) }
    var alarmInterval by alarmIntervalState
    val restMinutesState = remember { mutableIntStateOf(uiState.storedRestMinutes) }
    var restMinutes by restMinutesState
    val defaultTotalMinutesState = remember { mutableIntStateOf(uiState.defaultTotalMinutes) }
    var defaultTotalMinutes by defaultTotalMinutesState
    var vibrationEnabled by remember { mutableStateOf(uiState.vibrationEnabled) }
    var soundEnabled by remember { mutableStateOf(uiState.soundEnabled) }
    var focusPatternId by remember { mutableStateOf(uiState.focusVibrationPatternId) }
    var restPatternId by remember { mutableStateOf(uiState.restVibrationPatternId) }
    var finishPatternId by remember { mutableStateOf(uiState.finishVibrationPatternId) }
    var focusSoundId by remember { mutableStateOf(uiState.focusSoundId) }
    var restSoundId by remember { mutableStateOf(uiState.restSoundId) }
    var finishSoundId by remember { mutableStateOf(uiState.finishSoundId) }
    var useFullScreenAlarm by remember { mutableStateOf(uiState.useFullScreenAlarm) }

    // 저장된 설정값들이 외부(DB)에서 변경되었을 때만 로컬 편집 상태를 동기화합니다.
    LaunchedEffect(uiState.storedAlarmIntervalMinutes, uiState.storedRestMinutes, uiState.defaultTotalMinutes) {
        alarmInterval = uiState.storedAlarmIntervalMinutes
        restMinutes = uiState.storedRestMinutes
        defaultTotalMinutes = uiState.defaultTotalMinutes
    }

    LaunchedEffect(uiState.vibrationEnabled, uiState.soundEnabled, uiState.focusVibrationPatternId, uiState.restVibrationPatternId, uiState.finishVibrationPatternId, uiState.focusSoundId, uiState.restSoundId, uiState.finishSoundId, uiState.useFullScreenAlarm) {
        vibrationEnabled = uiState.vibrationEnabled
        soundEnabled = uiState.soundEnabled
        focusPatternId = uiState.focusVibrationPatternId
        restPatternId = uiState.restVibrationPatternId
        finishPatternId = uiState.finishVibrationPatternId
        focusSoundId = uiState.focusSoundId
        restSoundId = uiState.restSoundId
        finishSoundId = uiState.finishSoundId
        useFullScreenAlarm = uiState.useFullScreenAlarm
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("설정") },
                actions = {
                    val draft = uiState.copy(
                    storedAlarmIntervalMinutes = alarmInterval, storedRestMinutes = restMinutes,
                    vibrationEnabled = vibrationEnabled, soundEnabled = soundEnabled,
                    focusVibrationPatternId = focusPatternId, restVibrationPatternId = restPatternId,
                    finishVibrationPatternId = finishPatternId, focusSoundId = focusSoundId,
                    restSoundId = restSoundId, finishSoundId = finishSoundId,
                    defaultTotalMinutes = defaultTotalMinutes,
                    useFullScreenAlarm = useFullScreenAlarm
                    )
                    val isModified = draft != uiState
                    val canSave = isModified && !locked

                    Button(
                        onClick = { viewModel.save(draft) },
                        modifier = Modifier.padding(end = 8.dp),
                        enabled = canSave
                    ) {
                        Text(
                            when {
                                locked -> "진행 중 수정 불가"
                                isModified -> "저장"
                                else -> "저장됨"
                            }
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            TimerDefaultsCard(alarmIntervalState, restMinutesState, defaultTotalMinutesState, locked)
            Spacer(modifier = Modifier.height(24.dp))

            Text("알림 및 시스템", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

            ListItem(
                headlineContent = { Text("소리 알림") },
                trailingContent = {
                    Switch(
                        checked = soundEnabled,
                        onCheckedChange = {
                            soundEnabled = it
                        },
                        enabled = !locked
                    )
                }
            )

            if (soundEnabled) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        SoundPatternSelector(
                            label = "집중 시작",
                            selectedId = focusSoundId,
                            ringtoneName = focusRingtoneName,
                            enabled = !locked,
                            onSelected = {
                                focusSoundId = it
                                // 벨소리가 아닐 때만 미리듣기 재생 (벨소리는 피커에서 자체 재생됨)
                                if (it != "ringtone") {
                                    viewModel.previewSound(it, "focus")
                                }
                            },
                            onRingtoneClick = {
                                currentPickingType = "focus"
                                viewModel.stopSoundPreview()
                                launchRingtonePicker(ringtonePickerLauncher, uiState.focusRingtoneUri)
                            },
                            onStopPreview = { viewModel.stopSoundPreview() }
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        SoundPatternSelector(
                            label = "휴식 시작",
                            selectedId = restSoundId,
                            ringtoneName = restRingtoneName,
                            enabled = !locked,
                            onSelected = {
                                restSoundId = it
                                // 벨소리가 아닐 때만 미리듣기 재생
                                if (it != "ringtone") {
                                    viewModel.previewSound(it, "rest")
                                }
                            },
                            onRingtoneClick = {
                                currentPickingType = "rest"
                                viewModel.stopSoundPreview()
                                launchRingtonePicker(ringtonePickerLauncher, uiState.restRingtoneUri)
                            },
                            onStopPreview = { viewModel.stopSoundPreview() }
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        SoundPatternSelector(
                            label = "전체 종료",
                            selectedId = finishSoundId,
                            ringtoneName = finishRingtoneName,
                            enabled = !locked,
                            onSelected = {
                                finishSoundId = it
                                // 벨소리가 아닐 때만 미리듣기 재생
                                if (it != "ringtone") {
                                    viewModel.previewSound(it, "finish")
                                }
                            },
                            onRingtoneClick = {
                                currentPickingType = "finish"
                                viewModel.stopSoundPreview()
                                launchRingtonePicker(ringtonePickerLauncher, uiState.finishRingtoneUri)
                            },
                            onStopPreview = { viewModel.stopSoundPreview() }
                        )
                    }
                }
            }

            ListItem(
                headlineContent = { Text("진동 알림") },
                trailingContent = {
                    Switch(
                        checked = vibrationEnabled,
                        onCheckedChange = {
                            vibrationEnabled = it
                        },
                        enabled = !locked
                    )
                }
            )

            if (vibrationEnabled) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        VibrationPatternSelector(
                            label = "집중 시작",
                            selectedId = focusPatternId,
                            enabled = !locked,
                            onSelected = {
                                focusPatternId = it
                                viewModel.previewVibration(it)
                            },
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        VibrationPatternSelector(
                            label = "휴식 시작",
                            selectedId = restPatternId,
                            enabled = !locked,
                            onSelected = {
                                restPatternId = it
                                viewModel.previewVibration(it)
                            },
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        VibrationPatternSelector(
                            label = "전체 종료",
                            selectedId = finishPatternId,
                            enabled = !locked,
                            onSelected = {
                                finishPatternId = it
                                viewModel.previewVibration(it)
                            },
                        )
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

            Text("알람 표시 방식", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                    .padding(2.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(if (useFullScreenAlarm) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable(enabled = !locked) { useFullScreenAlarm = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "전체",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (useFullScreenAlarm) MaterialTheme.colorScheme.onPrimary
                                    else if (locked) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(if (!useFullScreenAlarm) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable(enabled = !locked) { useFullScreenAlarm = false },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "팝업",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (!useFullScreenAlarm) MaterialTheme.colorScheme.onPrimary
                                    else if (locked) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = if (useFullScreenAlarm) "화면이 꺼져있어도 즉시 알람 노출" else "벨소리 설정 시 방식과 관계없이 전체 화면 노출",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

            SystemSettings(viewModel, uiState.darkMode, uiState.fontSizeScale)
        }
    }
}
