package com.focusflow.app.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

@Composable
internal fun TimerDefaultsCard(
    interval: MutableIntState, rest: MutableIntState, total: MutableIntState, locked: Boolean
) {
    var alarmInterval by interval
    var restMinutes by rest
    var defaultTotalMinutes by total

    val divisorsOf60 = listOf(1, 2, 3, 4, 5, 6, 10, 12, 15, 20, 30, 60)

    fun getValidRestFor60(focus: Int, currentRest: Int): Int {
        val possibleSums = divisorsOf60.filter { it > focus }
        if (possibleSums.isEmpty()) return 60 - focus
        return possibleSums.minByOrNull { abs((it - focus) - currentRest) }?.let { it - focus } ?: (60 - focus)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "🎯 집중 기본값",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 2. 모드 선택 (탭 스타일)
            val isCycleMode = restMinutes > 0
            var isCustomExpanded by remember { mutableStateOf(false) }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("집중 방식", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier
                        .width(200.dp)
                        .height(36.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(MaterialTheme.shapes.medium)
                            .background(if (!isCycleMode) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable(enabled = !locked) {
                                alarmInterval = 15
                                restMinutes = 0
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "연속",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (!isCycleMode) MaterialTheme.colorScheme.onPrimary
                                    else if (locked) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(MaterialTheme.shapes.medium)
                            .background(if (isCycleMode) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable(enabled = !locked) {
                                if (restMinutes == 0) {
                                    alarmInterval = 25
                                    restMinutes = 5
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "사이클",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isCycleMode) MaterialTheme.colorScheme.onPrimary
                                    else if (locked) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 3. 상세 설정 영역
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    if (!isCycleMode) {
                        // 연속 집중 모드
                        Text("알람 주기 (일정 시간마다 리마인드)", style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(5, 10, 15, 30, 60).forEach { interval ->
                                val isSelected = alarmInterval == interval
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clickable(enabled = !locked) { alarmInterval = interval },
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            if (interval >= 60) "${interval / 60}시간" else "${interval}분",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                    else if (locked) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                                    else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // 인터벌 사이클 모드
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        ) {
                            listOf(25 to 5, 50 to 10).forEach { (f, r) ->
                                val isSelected = alarmInterval == f && restMinutes == r
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clickable(enabled = !locked) {
                                            alarmInterval = f
                                            restMinutes = r
                                        },
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (f == 25) Icons.Default.Timer else Icons.Default.Star,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                    else if (locked) MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)
                                                    else MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            "${f}/${r}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                    else if (locked) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                                    else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isCustomExpanded = !isCustomExpanded }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("커스텀 설정", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
                            Icon(
                                imageVector = if (isCustomExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.outline
                            )
                        }

                        if (isCustomExpanded) {
                            Spacer(Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("집중: ${alarmInterval}분", modifier = Modifier.width(80.dp), style = MaterialTheme.typography.bodyMedium)
                                    Slider(
                                        value = alarmInterval.toFloat(),
                                        onValueChange = {
                                            alarmInterval = (it.toInt() / 5) * 5
                                            restMinutes = getValidRestFor60(alarmInterval, restMinutes)
                                        },
                                        enabled = !locked,
                                        valueRange = 5f..55f,
                                        modifier = Modifier.weight(1f),
                                        steps = 9 // 5, 10, 15, ..., 55
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("휴식: ${restMinutes}분", modifier = Modifier.width(80.dp), style = MaterialTheme.typography.bodyMedium)
                                    Slider(
                                        value = restMinutes.toFloat(),
                                        onValueChange = {
                                            val requestedRest = it.toInt().coerceAtLeast(1)
                                            val targetSum = divisorsOf60.filter { d -> d > alarmInterval }
                                                .minByOrNull { d -> abs((d - alarmInterval) - requestedRest) } ?: 60
                                            restMinutes = targetSum - alarmInterval
                                        },
                                        enabled = !locked,
                                        valueRange = 1f..(60 - alarmInterval).toFloat(),
                                        modifier = Modifier.weight(1f),
                                        steps = (60 - alarmInterval - 1).coerceAtLeast(0)
                                    )
                                }
                            }
                        }
                    }

                    // [v1.8.3-patch15] 전체 집중 시간 설정은 모드와 관계없이 항상 노출되어야 함
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                    Text("전체 집중 시간", style = MaterialTheme.typography.labelMedium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val hours = defaultTotalMinutes / 60
                        val mins = defaultTotalMinutes % 60
                        val timeText = if (hours > 0) "${hours}시간 ${mins}분" else "${mins}분"

                        Text(timeText, modifier = Modifier.width(80.dp), style = MaterialTheme.typography.bodyMedium)
                        Slider(
                            value = defaultTotalMinutes.toFloat(),
                            onValueChange = {
                                defaultTotalMinutes = (it.toInt() / 30) * 30
                            },
                            enabled = !locked,
                            valueRange = 30f..480f,
                            modifier = Modifier.weight(1f),
                            steps = 14
                        )
                    }
                }
            }
        }
    }
}
