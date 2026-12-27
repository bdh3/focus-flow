package com.focusflow.app.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Intent
import android.media.RingtoneManager
import androidx.core.net.toUri
import com.focusflow.app.util.VibrationPattern

@Composable
fun SoundPatternSelector(
    label: String,
    selectedId: String,
    ringtoneName: String,
    enabled: Boolean = true,
    onSelected: (String) -> Unit,
    onRingtoneClick: () -> Unit,
    onStopPreview: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val patterns = com.focusflow.app.util.SoundPattern.getAllPatterns()
    val currentPattern = patterns.find { it.id == selectedId } ?: patterns.first()

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled) { expanded = true }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (selectedId == "ringtone") ringtoneName else currentPattern.displayName,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                color = if (!enabled) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        else if (selectedId == "ringtone") MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface
            )
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.38f)
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            patterns.forEach { pattern ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (pattern.id == "ringtone") "벨소리: $ringtoneName" else pattern.displayName,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    onClick = {
                        if (pattern.id == "ringtone") {
                            // 벨소리를 선택했거나, 이미 벨소리인 상태에서 다시 누른 경우
                            // 미리듣기를 재생하지 않고(중복 방지) 바로 피커만 띄움
                            onRingtoneClick()
                            onSelected(pattern.id)
                        } else {
                            // 일반 효과음을 선택한 경우 기존 소리 중단 후 선택 및 미리듣기 재생
                            onStopPreview()
                            onSelected(pattern.id)
                        }
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun VibrationPatternSelector(
    label: String,
    selectedId: String,
    enabled: Boolean = true,
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val patterns = VibrationPattern.getAllPatterns()
    val currentPattern = patterns.find { it.id == selectedId } ?: patterns.first()

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled) { expanded = true }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = currentPattern.displayName,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                color = if (!enabled) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f) else MaterialTheme.colorScheme.onSurface
            )
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.38f)
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            patterns.forEach { pattern ->
                DropdownMenuItem(
                    text = { Text(pattern.displayName, style = MaterialTheme.typography.bodyMedium) },
                    onClick = {
                        onSelected(pattern.id)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun RingtonePickerButton(
    label: String,
    ringtoneName: String,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("$label: $ringtoneName", style = MaterialTheme.typography.bodyMedium)
    }
}

fun launchRingtonePicker(launcher: androidx.activity.result.ActivityResultLauncher<Intent>, existingUri: String?) {
    val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_RINGTONE)
        putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "벨소리 선택")
        putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existingUri?.toUri())
        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
    }
    launcher.launch(intent)
}
