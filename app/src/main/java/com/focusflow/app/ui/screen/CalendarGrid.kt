package com.focusflow.app.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusflow.app.model.ScheduleBlock
import java.util.*

@Composable
fun WeeklyCalendarStrip(
    selectedDate: Long,
    allSchedules: List<ScheduleBlock>,
    onDateSelected: (Long) -> Unit
) {
    val calendar = Calendar.getInstance().apply {
        timeInMillis = selectedDate
        set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }

    val weekDates = remember(selectedDate) {
        (0..6).map {
            val date = calendar.timeInMillis
            calendar.add(Calendar.DAY_OF_YEAR, 1)
            date
        }
    }

    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        weekDates.forEach { date ->
            val isSelected = isSameDay(date, selectedDate)
            val cal = Calendar.getInstance().apply { timeInMillis = date }
            val dayName = when(cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.SUNDAY -> "일"; Calendar.MONDAY -> "월"; Calendar.TUESDAY -> "화"
                Calendar.WEDNESDAY -> "수"; Calendar.THURSDAY -> "목"; Calendar.FRIDAY -> "금"
                else -> "토"
            }
            val hasTask = allSchedules.any { isSameDay(it.startTimeMillis, date) }
            val dayColor = when(cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.SUNDAY -> Color.Red
                Calendar.SATURDAY -> Color(0xFF2196F3)
                else -> if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(MaterialTheme.shapes.medium)
                    .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    .clickable { onDateSelected(date) }
                    .padding(8.dp)
            ) {
                Text(
                    text = dayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = dayColor
                )
                Text(
                    text = cal.get(Calendar.DAY_OF_MONTH).toString(),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else dayColor.copy(alpha = 0.8f)
                )
                if (hasTask) {
                    Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                } else {
                    Spacer(modifier = Modifier.size(4.dp))
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun MonthlyCalendarView(
    selectedDate: Long,
    allSchedules: List<ScheduleBlock>,
    onDateSelected: (Long) -> Unit,
    onMonthChange: (Long) -> Unit
) {
    // [v1.8.3] 기준점을 앱 실행 시점의 '오늘'로 고정하여 오프셋 누적 방지
    val baseDate = remember {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    // 500번 페이지가 baseDate(현재 월)가 됨
    val pagerState = rememberPagerState(initialPage = 500) { 1000 }

    // [v1.8.3] 페이저 스크롤이 완전히 끝났을 때만 ViewModel 날짜 업데이트 (핀트 어긋남 방지)
    LaunchedEffect(pagerState) {
        snapshotFlow {
            if (pagerState.isScrollInProgress) -1 else pagerState.currentPage
        }.collect { page ->
            if (page != -1) {
                val monthOffset = page - 500
                val targetCal = Calendar.getInstance().apply {
                    timeInMillis = baseDate
                    add(Calendar.MONTH, monthOffset)
                }

                // 현재 선택된 날짜와 월이 다른 경우에만 업데이트
                if (!isSameMonth(targetCal.timeInMillis, selectedDate)) {
                    val currentCal = Calendar.getInstance().apply { timeInMillis = selectedDate }
                    val newCal = targetCal.apply {
                        val day = currentCal.get(Calendar.DAY_OF_MONTH).coerceAtMost(getActualMaximum(Calendar.DAY_OF_MONTH))
                        set(Calendar.DAY_OF_MONTH, day)
                    }
                    onMonthChange(newCal.timeInMillis)
                }
            }
        }
    }

    // 외부에서 selectedDate(오늘 버튼 등) 변경 시 페이저를 해당 월로 이동
    LaunchedEffect(selectedDate) {
        val selCal = Calendar.getInstance().apply { timeInMillis = selectedDate }
        val baseCal = Calendar.getInstance().apply { timeInMillis = baseDate }

        val monthDiff = (selCal.get(Calendar.YEAR) - baseCal.get(Calendar.YEAR)) * 12 +
                (selCal.get(Calendar.MONTH) - baseCal.get(Calendar.MONTH))
        val targetPage = 500 + monthDiff

        if (pagerState.currentPage != targetPage) {
            // 애니메이션 없이 즉시 이동하여 중간 월(June 등)에 의한 오작동 방지
            pagerState.scrollToPage(targetPage)
        }
    }

    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.Top
    ) { page ->
        val monthOffset = page - 500
        val displayMonthCal = Calendar.getInstance().apply {
            timeInMillis = baseDate
            add(Calendar.MONTH, monthOffset)
        }

        MonthPageContent(
            displayMonth = displayMonthCal.timeInMillis,
            selectedDate = selectedDate,
            allSchedules = allSchedules,
            onDateSelected = onDateSelected
        )
    }
}

@Composable
fun MonthPageContent(
    displayMonth: Long,
    selectedDate: Long,
    allSchedules: List<ScheduleBlock>,
    onDateSelected: (Long) -> Unit
) {
    val calendar = Calendar.getInstance().apply {
        timeInMillis = displayMonth
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) - 1

    val days = remember(displayMonth) {
        val list = mutableListOf<Long?>()
        repeat(firstDayOfWeek) { list.add(null) }
        val tempCal = calendar.clone() as Calendar
        for (d in 1..daysInMonth) {
            list.add(tempCal.timeInMillis)
            tempCal.add(Calendar.DAY_OF_MONTH, 1)
        }
        // 6주(42일)를 꽉 채움
        while (list.size < 42) {
            list.add(null)
        }
        list
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // 요일 헤더
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceAround) {
            listOf("일", "월", "화", "수", "목", "금", "토").forEachIndexed { index, day ->
                val color = when(index) {
                    0 -> Color.Red
                    6 -> Color(0xFF2196F3)
                    else -> MaterialTheme.colorScheme.outline
                }
                Text(day, style = MaterialTheme.typography.labelSmall, color = color)
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            modifier = Modifier.fillMaxSize(),
            userScrollEnabled = false,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(days) { dateMillis ->
                if (dateMillis == null) {
                    Box(modifier = Modifier.aspectRatio(1.2f))
                } else {
                    val isSelected = isSameDay(dateMillis, selectedDate)
                    val cal = Calendar.getInstance().apply { timeInMillis = dateMillis }
                    val daySchedules = allSchedules.filter { isSameDay(it.startTimeMillis, dateMillis) }
                    val hasTask = daySchedules.isNotEmpty()

                    val dayColor = when(cal.get(Calendar.DAY_OF_WEEK)) {
                        Calendar.SUNDAY -> Color.Red
                        Calendar.SATURDAY -> Color(0xFF2196F3)
                        else -> if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                    }

                    Box(
                        modifier = Modifier
                            .aspectRatio(1.2f)
                            .clip(MaterialTheme.shapes.small)
                            .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .clickable { onDateSelected(dateMillis) },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = cal.get(Calendar.DAY_OF_MONTH).toString(),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = dayColor
                            )
                            if (hasTask) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.tertiary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = daySchedules.size.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black,
                                            color = MaterialTheme.colorScheme.onTertiary
                                        ),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun YearMonthPickerDialog(
    initialDate: Long,
    onDismiss: () -> Unit,
    onDateSelected: (year: Int, month: Int) -> Unit
) {
    val cal = Calendar.getInstance().apply { timeInMillis = initialDate }
    var selectedYear by remember { mutableIntStateOf(cal.get(Calendar.YEAR)) }
    var selectedMonth by remember { mutableIntStateOf(cal.get(Calendar.MONTH)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("연/월 선택") },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth().height(240.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                YearMonthPickerColumn(
                    items = (2000..2100).toList(),
                    selectedItem = selectedYear,
                    onItemSelected = { selectedYear = it },
                    label = { "${it}년" },
                    modifier = Modifier.weight(1f)
                )
                YearMonthPickerColumn(
                    items = (0..11).toList(),
                    selectedItem = selectedMonth,
                    onItemSelected = { selectedMonth = it },
                    label = { "${it + 1}월" },
                    modifier = Modifier.weight(1f)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onDateSelected(selectedYear, selectedMonth)
                onDismiss()
            }) {
                Text("확인")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("취소")
            }
        }
    )
}

@Composable
fun <T> YearMonthPickerColumn(
    items: List<T>,
    selectedItem: T,
    onItemSelected: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier
) {
    val initialIndex = items.indexOf(selectedItem).coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (initialIndex - 2).coerceAtLeast(0))

    LazyColumn(
        state = listState,
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(vertical = 80.dp) // 중앙 정렬 효과를 위한 패딩
    ) {
        items(items.size) { index ->
            val item = items[index]
            val isSelected = item == selectedItem
            Text(
                text = label(item),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onItemSelected(item) }
                    .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else Color.Transparent)
                    .padding(vertical = 12.dp),
                textAlign = TextAlign.Center,
                style = if (isSelected) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        else MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
        }
    }
}
