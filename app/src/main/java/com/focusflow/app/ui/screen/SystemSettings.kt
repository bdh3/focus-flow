package com.focusflow.app.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusflow.app.BuildConfig
import com.focusflow.app.ui.viewmodel.SettingsViewModel

@Composable
internal fun SystemSettings(viewModel: SettingsViewModel, darkMode: Int, fontSizeScale: Float) {
    Text("시스템 설정", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            "화면 모드",
            style = MaterialTheme.typography.bodyLarge
        )

        Row(
            modifier = Modifier
                .width(200.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(2.dp)
        ) {
            listOf("시스템", "라이트", "다크").forEachIndexed { index, label ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(if (darkMode == index) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .clickable {
                            viewModel.setDarkMode(index)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (darkMode == index) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            "글자 크기",
            style = MaterialTheme.typography.bodyLarge
        )

        Row(
            modifier = Modifier
                .width(200.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(2.dp)
        ) {
            val scales = listOf(0.85f, 1.0f, 1.25f)
            val labels = listOf("작게", "중간", "크게")
            scales.forEachIndexed { index, scale ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(if (fontSizeScale == scale) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .clickable {
                            viewModel.setFontSizeScale(scale)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        labels[index],
                        style = MaterialTheme.typography.labelMedium,
                        color = if (fontSizeScale == scale) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    val isIgnoringBattery = viewModel.isIgnoringBatteryOptimizations()

    ListItem(
        headlineContent = { Text("배터리 최적화 제외") },
        supportingContent = {
            Text(
                text = "백그라운드 실행 보장",
                style = MaterialTheme.typography.labelSmall
            )
        },
        trailingContent = {
            Button(
                onClick = { viewModel.requestIgnoreBatteryOptimizations() },
                enabled = !isIgnoringBattery,
                colors = if (isIgnoringBattery)
                    ButtonDefaults.filledTonalButtonColors()
                    else ButtonDefaults.buttonColors(),
                modifier = Modifier.height(36.dp),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Text(if (isIgnoringBattery) "완료" else "설정")
            }
        }
    )

    val canDrawOverlays = viewModel.canDrawOverlays()

    ListItem(
        headlineContent = { Text("다른 앱 위에 표시") },
        supportingContent = {
            Text(
                text = "잠금 화면 및 팝업 알림 허용",
                style = MaterialTheme.typography.labelSmall
            )
        },
        trailingContent = {
            Button(
                onClick = { viewModel.requestDrawOverlaysPermission() },
                enabled = !canDrawOverlays,
                colors = if (canDrawOverlays)
                    ButtonDefaults.filledTonalButtonColors()
                    else ButtonDefaults.buttonColors(),
                modifier = Modifier.height(36.dp),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Text(if (canDrawOverlays) "완료" else "설정")
            }
        }
    )

    BackupSection(viewModel)
    Spacer(modifier = Modifier.height(32.dp))

    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        Text(
            text = "Version ${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(bottom = 24.dp, end = 16.dp),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
        )
    }
}
