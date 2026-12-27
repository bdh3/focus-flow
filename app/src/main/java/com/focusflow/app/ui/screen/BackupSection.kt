package com.focusflow.app.ui.screen

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.focusflow.app.ui.viewmodel.SettingsViewModel
import java.time.LocalDate

@Composable
internal fun BackupSection(viewModel: SettingsViewModel) {
    val status by viewModel.backupStatus.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val locked by viewModel.locked.collectAsState()
    val pending by viewModel.pending.collectAsState()
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        it?.let(viewModel::export)
    }
    val choose = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        it?.let(viewModel::inspect)
    }
    HorizontalDivider(Modifier.padding(vertical = 16.dp))
    Text("데이터 백업", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    Text("작업·일정과 종료된 기록을 JSON 파일로 저장합니다. 제목과 메모가 포함되므로 개인 저장소에 보관하세요. 설정과 진행 중인 세션은 제외됩니다.",
        style = MaterialTheme.typography.bodySmall)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton({ export.launch("FocusFlow-${LocalDate.now()}.json") }, enabled = !busy) { Text("백업 저장") }
        OutlinedButton({ choose.launch(arrayOf("application/json", "text/plain")) }, enabled = !busy && !locked) {
            Text("복원")
        }
    }
    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    status?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
    pending?.let { data ->
        AlertDialog(
            onDismissRequest = viewModel::cancelImport,
            title = { Text("백업을 가져올까요?") },
            text = { Text("작업 ${data.tasks.size}개 · 일정 ${data.plans.size}개 · 세션 ${data.sessions.size}개\n같은 ID는 현재 기록을 유지합니다. 다른 ID의 일정은 시간이 겹쳐도 추가됩니다.") },
            confirmButton = { TextButton(viewModel::merge, enabled = !locked && !busy) { Text("가져오기") } },
            dismissButton = { TextButton(viewModel::cancelImport) { Text("취소") } }
        )
    }
}
