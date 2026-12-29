package com.birthdayheadsup.app.ui.screens.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.birthdayheadsup.app.data.model.EventType
import com.birthdayheadsup.app.data.model.EventWithReminders
import com.birthdayheadsup.app.domain.DateCalculator
import com.birthdayheadsup.app.ui.components.EventCard
import com.birthdayheadsup.app.ui.components.WishBottomSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val WEEK_HEADERS = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
private val MONTH_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())

private data class MonthGridData(
    val yearMonth: YearMonth,
    val startOffset: Int,
    val totalDays: Int,
    val cellCount: Int,
    val birthdayDays: BooleanArray,
    val anniversaryDays: BooleanArray
)

@Composable
fun CalendarScreen(
    events: List<EventWithReminders>,
    onEventClick: (Long) -> Unit,
    onAddForDate: (month: Int, day: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { LocalDate.now() }
    var currentMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedDate by remember { mutableStateOf(today) }
    var wishTarget by remember { mutableStateOf<EventWithReminders?>(null) }

    val gridData by produceState(
        initialValue = MonthGridData(
            currentMonth,
            if (currentMonth.atDay(1).dayOfWeek == DayOfWeek.SUNDAY) 0 else currentMonth.atDay(1).dayOfWeek.value,
            currentMonth.lengthOfMonth(),
            ((if (currentMonth.atDay(1).dayOfWeek == DayOfWeek.SUNDAY) 0 else currentMonth.atDay(1).dayOfWeek.value) + currentMonth.lengthOfMonth() + 6) / 7 * 7,
            BooleanArray(32),
            BooleanArray(32)
        ),
        key1 = events,
        key2 = currentMonth
    ) {
        value = withContext(Dispatchers.Default) {
            val birthdayDays = BooleanArray(32)
            val anniversaryDays = BooleanArray(32)
            events.forEach { item ->
                val resolved = DateCalculator.resolveDateInYear(currentMonth.year, item.event.month, item.event.day)
                if (resolved.monthValue == currentMonth.monthValue) {
                    if (item.eventType == EventType.ANNIVERSARY) {
                        anniversaryDays[resolved.dayOfMonth] = true
                    } else {
                        birthdayDays[resolved.dayOfMonth] = true
                    }
                }
            }
            val firstDay = currentMonth.atDay(1)
            val startOffset = if (firstDay.dayOfWeek == DayOfWeek.SUNDAY) 0 else firstDay.dayOfWeek.value
            val totalDays = currentMonth.lengthOfMonth()
            val cellCount = ((startOffset + totalDays + 6) / 7) * 7
            MonthGridData(currentMonth, startOffset, totalDays, cellCount, birthdayDays, anniversaryDays)
        }
    }

    val selectedDayEvents by produceState(
        initialValue = emptyList<EventWithReminders>(),
        key1 = events,
        key2 = selectedDate
    ) {
        value = withContext(Dispatchers.Default) {
            events.filter { item ->
                val resolved = DateCalculator.resolveDateInYear(selectedDate.year, item.event.month, item.event.day)
                resolved == selectedDate
            }.sortedBy { it.event.name.lowercase() }
        }
    }

    val dayListState = rememberLazyListState()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        val isWide = maxWidth >= 640.dp

        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Calendar",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = {
                    currentMonth = YearMonth.from(today)
                    selectedDate = today
                }) {
                    Text("Today")
                }
            }

            if (isWide) {
                // Tablet / foldable / landscape side-by-side split view
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 96.dp)
                    ) {
                        CalendarCard(
                            currentMonth = currentMonth,
                            gridData = gridData,
                            selectedDate = selectedDate,
                            today = today,
                            onPrevMonth = { currentMonth = currentMonth.minusMonths(1) },
                            onNextMonth = { currentMonth = currentMonth.plusMonths(1) },
                            onSelectDate = { selectedDate = it }
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight()
                    ) {
                        SelectedDayPanel(
                            selectedDate = selectedDate,
                            selectedDayEvents = selectedDayEvents,
                            today = today,
                            dayListState = dayListState,
                            onAddForDate = onAddForDate,
                            onEventClick = onEventClick,
                            onQuickWish = { wishTarget = it }
                        )
                    }
                }
            } else {
                CalendarCard(
                    currentMonth = currentMonth,
                    gridData = gridData,
                    selectedDate = selectedDate,
                    today = today,
                    onPrevMonth = { currentMonth = currentMonth.minusMonths(1) },
                    onNextMonth = { currentMonth = currentMonth.plusMonths(1) },
                    onSelectDate = { selectedDate = it }
                )
                Spacer(modifier = Modifier.height(14.dp))
                SelectedDayPanel(
                    selectedDate = selectedDate,
                    selectedDayEvents = selectedDayEvents,
                    today = today,
                    dayListState = dayListState,
                    onAddForDate = onAddForDate,
                    onEventClick = onEventClick,
                    onQuickWish = { wishTarget = it }
                )
            }
        }
    }

    wishTarget?.let { target ->
        WishBottomSheet(item = target, onDismiss = { wishTarget = null })
    }
}

@Composable
private fun CalendarCard(
    currentMonth: YearMonth,
    gridData: MonthGridData,
    selectedDate: LocalDate,
    today: LocalDate,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (LocalDate) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onPrevMonth) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month")
                }
                Text(
                    text = remember(currentMonth) { currentMonth.format(MONTH_FORMATTER) },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onNextMonth) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month")
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                WEEK_HEADERS.forEach { d ->
                    Text(
                        text = d,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            AnimatedContent(
                targetState = gridData,
                transitionSpec = {
                    val forward = targetState.yearMonth.isAfter(initialState.yearMonth)
                    val slideSpec = tween<androidx.compose.ui.unit.IntOffset>(200, easing = FastOutSlowInEasing)
                    val fadeSpec = tween<Float>(180, easing = FastOutSlowInEasing)
                    (slideInHorizontally(slideSpec) { if (forward) it / 4 else -it / 4 } + fadeIn(fadeSpec)) togetherWith
                        (slideOutHorizontally(slideSpec) { if (forward) -it / 4 else it / 4 } + fadeOut(fadeSpec))
                },
                label = "calendar_month"
            ) { data ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    for (rowStart in 0 until data.cellCount step 7) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (col in 0..6) {
                                val dayNum = rowStart + col - data.startOffset + 1
                                if (dayNum in 1..data.totalDays) {
                                    val hasBirthday = data.birthdayDays[dayNum]
                                    val hasAnniversary = data.anniversaryDays[dayNum]
                                    val isSelected = selectedDate.year == data.yearMonth.year &&
                                        selectedDate.monthValue == data.yearMonth.monthValue &&
                                        selectedDate.dayOfMonth == dayNum
                                    val isToday = today.year == data.yearMonth.year &&
                                        today.monthValue == data.yearMonth.monthValue &&
                                        today.dayOfMonth == dayNum

                                    CalendarDayCell(
                                        dayNum = dayNum,
                                        hasBirthday = hasBirthday,
                                        hasAnniversary = hasAnniversary,
                                        isSelected = isSelected,
                                        isToday = isToday,
                                        onClick = { onSelectDate(data.yearMonth.atDay(dayNum)) },
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text("Birthday", style = MaterialTheme.typography.labelSmall)
                Spacer(modifier = Modifier.width(16.dp))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text("Anniversary", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun SelectedDayPanel(
    selectedDate: LocalDate,
    selectedDayEvents: List<EventWithReminders>,
    today: LocalDate,
    dayListState: androidx.compose.foundation.lazy.LazyListState,
    onAddForDate: (Int, Int) -> Unit,
    onEventClick: (Long) -> Unit,
    onQuickWish: (EventWithReminders) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = remember(selectedDate) {
                DateCalculator.fullDateLabel(selectedDate.monthValue, selectedDate.dayOfMonth, null)
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = { onAddForDate(selectedDate.monthValue, selectedDate.dayOfMonth) }) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Add")
        }
    }

    if (selectedDayEvents.isEmpty()) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "No birthdays or anniversaries on this date.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(18.dp),
                textAlign = TextAlign.Center
            )
        }
    } else {
        LazyColumn(
            state = dayListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(
                items = selectedDayEvents,
                key = { it.event.id },
                contentType = { "event_card" }
            ) { item ->
                EventCard(
                    item = item,
                    today = today,
                    onClick = { onEventClick(item.event.id) },
                    onQuickWish = { onQuickWish(item) },
                    modifier = Modifier.animateItem()
                )
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    dayNum: Int,
    hasBirthday: Boolean,
    hasAnniversary: Boolean,
    isSelected: Boolean,
    isToday: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        else -> Color.Transparent
    }
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .then(
                if (isToday && !isSelected) {
                    Modifier.border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = dayNum.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected || isToday || hasBirthday || hasAnniversary) {
                    FontWeight.Bold
                } else {
                    FontWeight.Normal
                },
                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
            if (hasBirthday || hasAnniversary) {
                Spacer(modifier = Modifier.height(2.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (hasBirthday) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.primary
                                )
                        )
                    }
                    if (hasAnniversary) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.tertiaryContainer
                                    else MaterialTheme.colorScheme.secondary
                                )
                        )
                    }
                }
            }
        }
    }
}
