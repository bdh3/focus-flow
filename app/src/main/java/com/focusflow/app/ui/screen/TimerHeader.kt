package com.focusflow.app.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusflow.app.model.Task
import com.focusflow.app.util.BlockType
import java.util.Locale

@Composable
fun TimerHeader(
    totalRemainingSeconds: Int,
    remainingSeconds: Int,
    isRunning: Boolean,
    isTimerActive: Boolean,
    progress: Float,
    blockType: BlockType,
    selectedTaskTitle: String?,
    onToggleTimer: () -> Unit,
    onStopTimer: () -> Unit,
    onSkip: () -> Unit,
    selectedTaskId: String?,
    sessionTotalMinutes: Int,
    onSelectTaskClick: () -> Unit,
    onCancelTask: () -> Unit
) {
    val totalMin = totalRemainingSeconds / 60
    val totalSec = totalRemainingSeconds % 60

    val hours = totalMin / 60
    val mins = totalMin % 60
    val timeText = if (hours > 0) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", hours, mins, totalSec)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d", mins, totalSec)
    }

    val blockTotalMin = remainingSeconds / 60
    val blockSec = remainingSeconds % 60
    val blockHours = blockTotalMin / 60
    val blockMins = blockTotalMin % 60
    val blockTimeText = if (blockHours > 0) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", blockHours, blockMins, blockSec)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d", blockMins, blockSec)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // [v1.8.0] Minimalist Task Selection
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .wrapContentSize()
                .clip(MaterialTheme.shapes.small)
                .clickable(enabled = !isRunning) { onSelectTaskClick() }
                .padding(vertical = 4.dp, horizontal = 12.dp)
        ) {
            Text(
                text = selectedTaskTitle ?: "작업을 선택하세요",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = if (selectedTaskId == null) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface
            )

            if (selectedTaskId != null && !isRunning) {
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    onClick = onCancelTask,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(18.dp)
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "선택 취소",
                        modifier = Modifier.padding(3.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (!isRunning) {
                Icon(
                    Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.outline
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Main Timer Circle
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.size(240.dp),
                strokeWidth = 8.dp,
                color = if (blockType == BlockType.FOCUS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                strokeCap = StrokeCap.Round
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = blockTimeText,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-2).sp
                    ),
                    maxLines = 1
                )
                Text(
                    text = if (blockType == BlockType.FOCUS) "FOCUS" else "REST",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (blockType == BlockType.FOCUS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Session Total Remaining (Subtle)
        Text(
            text = if (isRunning || totalRemainingSeconds > 0) "Total $timeText left" else "Ready",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Modern Control Buttons
        Row(
            modifier = Modifier.fillMaxWidth(0.8f),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isTimerActive) {
                IconButton(
                    onClick = onStopTimer,
                    modifier = Modifier
                        .size(48.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Stop", tint = MaterialTheme.colorScheme.error)
                }
                Spacer(modifier = Modifier.width(24.dp))
            }

            FloatingActionButton(
                onClick = onToggleTimer,
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp),
                modifier = Modifier.size(72.dp)
            ) {
                Icon(
                    if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(36.dp)
                )
            }

            if (isRunning) {
                Spacer(modifier = Modifier.width(24.dp))
                IconButton(
                    onClick = onSkip,
                    modifier = Modifier
                        .size(48.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                ) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Skip")
                }
            } else if (isTimerActive) {
                // Placeholder to keep play button centered
                Spacer(modifier = Modifier.width(72.dp))
            }
        }
    }
}
