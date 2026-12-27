package com.example.caloriecounting.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.example.caloriecounting.R
import com.example.caloriecounting.data.CalendarEntry
import com.example.caloriecounting.data.WorkoutType
import com.example.caloriecounting.data.completedTasksList
import com.example.caloriecounting.data.completedTasksOn
import com.example.caloriecounting.data.dayChartValue
import com.example.caloriecounting.data.dayTasks
import com.example.caloriecounting.data.taskFinished
import androidx.compose.ui.unit.sp
import kotlin.math.ceil
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

enum class ChartTopic { Food, Sport, Weight, Day }

internal fun chartTopicAt(page: Int): ChartTopic {
    val topics = ChartTopic.entries
    return topics[page.coerceIn(0, topics.lastIndex)]
}

@Composable
fun ChartScreen(
    days: List<DayTotal>,
    sportDays: List<SportDay>,
    topic: ChartTopic,
    onTopic: (ChartTopic) -> Unit,
    rangeLabel: String,
    selectedDay: LocalDate,
    onSelectDay: (LocalDate) -> Unit,
    onPickRange: () -> Unit,
    onOpenSettings: () -> Unit,
    goal: Int,
    starred: Set<LocalDate> = emptySet(),
    entries: List<FoodEntry> = emptyList(),
    workouts: List<Workout> = emptyList(),
    weighIns: List<WeighIn> = emptyList(),
    calendar: List<CalendarEntry> = emptyList(),
    routineDoneAt: Map<Long, Long> = emptyMap(),
    dayDates: List<LocalDate> = emptyList(),
    startWeight: Int = 700,
    goalWeight: Int = 700,
    onLogWeight: (LocalDate, Int) -> Unit = { _, _ -> },
    onDeleteWeight: (Long) -> Unit = {},
    onWeightAnchors: (Int, Int) -> Unit = { _, _ -> },
    workoutTypes: List<WorkoutType> = emptyList(),
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    var detailDay by remember { mutableStateOf<LocalDate?>(null) }
    var withSport by remember { mutableStateOf(true) }
    val sportByDate = sportDays.associate { it.date to it.kcal }
    val period = days.filter { it.date != today }
    val countedDates = period.filter { it.kcal > 0 }.map { it.date }.toSet()
    val skipped = period.size - countedDates.size
    val average = filledDayAverage(days)
    val sportAverage = sportAverageOnDates(days.map { it.date }, sportByDate)
    val selected = days.firstOrNull { it.date == selectedDay } ?: days.lastOrNull()
    val safeGoal = goal.coerceAtLeast(1)
    val maxScale = maxOf(
        safeGoal,
        days.maxOfOrNull { it.kcal.coerceAtLeast(0) } ?: 0,
        average ?: 0
    ).coerceAtLeast(1)
    val sportPeriod = sportDays.filter { it.date != today }
    val foodSpan = chartSpan(period.ifEmpty { days })
    val sportSpan = chartSpan(sportPeriod.ifEmpty { sportDays }.map { DayTotal(it.date, it.kcal) })
    val openDay = { date: LocalDate ->
        onSelectDay(date)
        detailDay = date
    }
    val topics = ChartTopic.entries
    val currentTopic = rememberUpdatedState(topic)
    val changeTopic = rememberUpdatedState(onTopic)
    val pagerState = rememberPagerState(
        initialPage = topics.indexOf(topic).coerceAtLeast(0),
        pageCount = { topics.size }
    )
    LaunchedEffect(topic) {
        val index = topics.indexOf(topic)
        if (index >= 0 && pagerState.settledPage != index) {
            pagerState.animateScrollToPage(index)
        }
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { page ->
            val next = chartTopicAt(page)
            if (next != currentTopic.value) changeTopic.value(next)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Spacer(Modifier.height(12.dp))
        Box(Modifier.padding(horizontal = 20.dp)) {
            TopicSwitch(topic = chartTopicAt(pagerState.currentPage), onTopic = onTopic)
        }
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            beyondViewportPageCount = 1,
            verticalAlignment = Alignment.Top
        ) { page ->
            ChartTopicPage(
                topic = chartTopicAt(page),
                days = days,
                sportDays = sportDays,
                rangeLabel = rangeLabel,
                selectedDay = selectedDay,
                selectedDate = selected?.date,
                onPickRange = onPickRange,
                onOpenSettings = onOpenSettings,
                starred = starred,
                weighIns = weighIns,
                calendar = calendar,
                routineDoneAt = routineDoneAt,
                dayDates = dayDates,
                startWeight = startWeight,
                goalWeight = goalWeight,
                onLogWeight = onLogWeight,
                onDeleteWeight = onDeleteWeight,
                onWeightAnchors = onWeightAnchors,
                withSport = withSport,
                onWithSport = { withSport = it },
                foodSpan = foodSpan,
                sportSpan = sportSpan,
                sportByDate = sportByDate,
                maxScale = maxScale,
                safeGoal = safeGoal,
                average = average,
                sportAverage = sportAverage,
                skipped = skipped,
                periodDays = period.size,
                onSelectDay = openDay
            )
        }
    }
    val opened = detailDay
    if (opened != null && topic == ChartTopic.Day) {
        DayTasksDialog(
            date = opened,
            calendar = calendar,
            routineAt = routineDoneAt[opened.toEpochDay()],
            workoutTypes = workoutTypes,
            onDismiss = { detailDay = null }
        )
    } else if (opened != null) {
        DayDetailDialog(
            date = opened,
            topic = topic,
            entries = entries.filter { it.eatenOn() == opened }.sortedBy { it.eatenAt },
            workouts = workouts.filter { it.doneOn() == opened }.sortedBy { it.doneAt },
            onDismiss = { detailDay = null }
        )
    }
}

@Composable
private fun ChartTopicPage(
    topic: ChartTopic,
    days: List<DayTotal>,
    sportDays: List<SportDay>,
    rangeLabel: String,
    selectedDay: LocalDate,
    selectedDate: LocalDate?,
    onPickRange: () -> Unit,
    onOpenSettings: () -> Unit,
    starred: Set<LocalDate>,
    weighIns: List<WeighIn>,
    calendar: List<CalendarEntry>,
    routineDoneAt: Map<Long, Long>,
    dayDates: List<LocalDate>,
    startWeight: Int,
    goalWeight: Int,
    onLogWeight: (LocalDate, Int) -> Unit,
    onDeleteWeight: (Long) -> Unit,
    onWeightAnchors: (Int, Int) -> Unit,
    withSport: Boolean,
    onWithSport: (Boolean) -> Unit,
    foodSpan: String,
    sportSpan: String,
    sportByDate: Map<LocalDate, Int>,
    maxScale: Int,
    safeGoal: Int,
    average: Int?,
    sportAverage: Int?,
    skipped: Int,
    periodDays: Int,
    onSelectDay: (LocalDate) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .then(
                        if (topic == ChartTopic.Weight) Modifier
                        else Modifier.clickable(onClick = onPickRange)
                    )
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (topic == ChartTopic.Weight) "Весь период" else rangeLabel,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (topic != ChartTopic.Weight) {
                    Text(
                        text = "  ▾",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenSettings)
                    .semantics { contentDescription = "Настройки" },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_settings),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }
        if (topic == ChartTopic.Weight) {
            Spacer(Modifier.height(8.dp))
            WeightScreen(
                weighIns = weighIns,
                startTenths = startWeight,
                goalTenths = goalWeight,
                onBack = {},
                onLog = onLogWeight,
                onDelete = onDeleteWeight,
                onAnchors = onWeightAnchors,
                embedded = true,
                fullPeriod = true
            )
            return@Column
        }
        if (topic == ChartTopic.Sport) {
            SportChart(
                days = sportDays,
                selectedDay = selectedDay,
                starred = starred,
                span = sportSpan,
                onSelectDay = onSelectDay
            )
            Spacer(Modifier.height(16.dp))
            return@Column
        }
        if (topic == ChartTopic.Day) {
            DayChart(
                dates = dayDates.ifEmpty { days.map { it.date } },
                calendar = calendar,
                routineDoneAt = routineDoneAt,
                selectedDay = selectedDay,
                starred = starred,
                onSelectDay = onSelectDay
            )
            Spacer(Modifier.height(16.dp))
            return@Column
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = withSport,
                onCheckedChange = onWithSport
            )
            Text(
                text = "со спортом",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = foodSpan,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End
        )
        Spacer(Modifier.height(8.dp))
        Bars(
            days = days,
            sportByDate = if (withSport) sportByDate else emptyMap(),
            selectedDay = selectedDate,
            maxScale = maxScale,
            goal = safeGoal,
            average = average,
            sportAverage = if (withSport) sportAverage else null,
            starred = starred,
            onSelectDay = onSelectDay
        )
        Spacer(Modifier.height(16.dp))
        ChartLegend(
            goal = safeGoal,
            average = average,
            sportAverage = if (withSport) sportAverage else null,
            skipped = skipped,
            totalDays = periodDays
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun TopicSwitch(topic: ChartTopic, onTopic: (ChartTopic) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(4.dp)
    ) {
        TopicChip("Еда", topic == ChartTopic.Food) { onTopic(ChartTopic.Food) }
        TopicChip("Спорт", topic == ChartTopic.Sport) { onTopic(ChartTopic.Sport) }
        TopicChip("Вес", topic == ChartTopic.Weight) { onTopic(ChartTopic.Weight) }
        TopicChip("День", topic == ChartTopic.Day) { onTopic(ChartTopic.Day) }
    }
}

@Composable
private fun RowScope.TopicChip(title: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.inverseSurface
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = if (selected) {
                MaterialTheme.colorScheme.inverseOnSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}

@Composable
private fun DayChart(
    dates: List<LocalDate>,
    calendar: List<CalendarEntry>,
    routineDoneAt: Map<Long, Long>,
    selectedDay: LocalDate,
    starred: Set<LocalDate>,
    onSelectDay: (LocalDate) -> Unit
) {
    val today = LocalDate.now()
    val bars = dates.map { date ->
        val tasks = completedTasksOn(calendar, date.toEpochDay())
        DayBar(date, tasks, date.toEpochDay() in routineDoneAt)
    }
    val period = bars.filter { it.date != today }
    val doneDays = period.count { it.tasks > 0 }
    val average = if (doneDays == 0) null else period.filter { it.tasks > 0 }.map { it.tasks }.average().roundToInt()
    val routineDays = period.count { it.routine }
    val selected = dates.firstOrNull { it == selectedDay } ?: dates.lastOrNull() ?: today
    val selectedCount = completedTasksOn(calendar, selected.toEpochDay())
    val routineAt = routineDoneAt[selected.toEpochDay()]
    val maxScale = (bars.maxOfOrNull { it.total } ?: 0).coerceAtLeast(1)
    val span = chartSpan(bars.map { DayTotal(it.date, it.total) })

    Spacer(Modifier.height(8.dp))
    DayBars(
        bars = bars,
        selectedDay = selected,
        maxScale = maxScale,
        starred = starred,
        onSelectDay = onSelectDay
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = span,
        modifier = Modifier.fillMaxWidth(),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.End
    )
    Spacer(Modifier.height(12.dp))
    Text(
        text = selected.monthDayLabel(),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground
    )
    Text(
        text = "выполнено заданий: $selectedCount",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onBackground
    )
    Text(
        text = if (routineAt == null) "рутина не выполнена" else "рутина выполнена в ${routineClock(routineAt)}",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(Modifier.height(12.dp))
    if (average != null) {
        Text(
            text = "в среднем $average ${taskWord(average)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    Text(
        text = "дней с заданиями $doneDays из ${period.size}",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Text(
        text = "рутина выполнена в $routineDays из ${period.size}",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

private data class DayBar(
    val date: LocalDate,
    val tasks: Int,
    val routine: Boolean
) {
    val total: Int = dayChartValue(tasks, routine)
}

@Composable
private fun DayBars(
    bars: List<DayBar>,
    selectedDay: LocalDate,
    maxScale: Int,
    starred: Set<LocalDate>,
    onSelectDay: (LocalDate) -> Unit
) {
    val chartHeight = 180.dp
    val label = MaterialTheme.colorScheme.onSurfaceVariant
    val today = LocalDate.now()
    val taskColor = MaterialTheme.colorScheme.primary

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val fit = chartFit(bars.size, maxWidth)
        Column(Modifier.fillMaxWidth()) {
            StarRow(bars.map { it.date }, starred, fit)
            Spacer(Modifier.height(2.dp))
            val dates = bars.map { it.date }
            ChartTapCanvas(
                dates = dates,
                fit = fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(chartHeight),
                onSelectDay = onSelectDay
            ) {
                val gapPx = fit.gap.toPx()
                val radius = fit.barCorner.toPx()
                bars.forEachIndexed { index, day ->
                    if (day.total <= 0) return@forEachIndexed
                    val fraction = (day.total / maxScale.toFloat()).coerceIn(0.04f, 1f)
                    val slot = chartSlot(index, bars.size, size.width, gapPx)
                    val barHeight = size.height * fraction
                    val top = size.height - barHeight
                    clipPath(topRoundBarPath(slot.first, top, slot.second, barHeight, radius)) {
                        var y = size.height
                        if (day.routine) {
                            val greenHeight = barHeight / day.total
                            y -= greenHeight
                            drawRect(
                                color = SportBurn,
                                topLeft = Offset(slot.first, y),
                                size = Size(slot.second, greenHeight)
                            )
                        }
                        if (day.tasks > 0) {
                            drawRect(
                                color = taskColor,
                                topLeft = Offset(slot.first, top),
                                size = Size(slot.second, y - top)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            DayLabelRow(
                dates = bars.map { it.date },
                selectedDay = selectedDay,
                today = today,
                fit = fit,
                idle = label
            )
        }
    }
}

private fun routineClock(at: Long): String {
    val time = java.time.Instant.ofEpochMilli(at).atZone(java.time.ZoneId.systemDefault()).toLocalTime()
    return "%02d:%02d".format(time.hour, time.minute)
}

private fun taskWord(count: Int): String {
    val tail = count % 100
    val last = count % 10
    return when {
        tail in 11..14 -> "заданий"
        last == 1 -> "задание"
        last in 2..4 -> "задания"
        else -> "заданий"
    }
}

@Composable
private fun SportChart(
    days: List<SportDay>,
    selectedDay: LocalDate,
    starred: Set<LocalDate>,
    span: String,
    onSelectDay: (LocalDate) -> Unit
) {
    val today = LocalDate.now()
    val period = days.filter { it.date != today }
    val active = period.filter { it.kcal > 0 }
    val average = active.map { it.kcal }.average().takeUnless { active.isEmpty() }?.roundToInt()
    val selected = days.firstOrNull { it.date == selectedDay } ?: days.lastOrNull()
    val maxScale = (days.maxOfOrNull { it.kcal } ?: 0).coerceAtLeast(1)
    val totals = period.flatMap { it.slices }
        .groupBy { it.title }
        .map { (_, slices) ->
            val sample = slices.first()
            sample.copy(
                kcal = slices.sumOf { it.kcal },
                seconds = slices.sumOf { it.seconds },
                amount = slices.sumOf { it.amount },
                sets = slices.sumOf { it.sets },
                customDetail = slices.map { it.customDetail }.filter { it.isNotBlank() }.distinct().joinToString(" · ")
            )
        }
        .filter { it.kcal > 0 || it.seconds > 0 }
        .sortedBy { it.title }

    if (average != null) {
        Text(
            text = "в среднем ${formatKcal(average)} ккал",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    Text(
        text = "дней без спорта ${period.size - active.size} из ${period.size}",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = span,
        modifier = Modifier.fillMaxWidth(),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.End
    )
    Spacer(Modifier.height(8.dp))
    SportBars(
        days = days,
        selectedDay = selected?.date,
        maxScale = maxScale,
        starred = starred,
        onSelectDay = onSelectDay
    )
    Spacer(Modifier.height(28.dp))
    if (selected != null && selected.kcal > 0) {
        Text(
            text = selected.date.monthDayLabel(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "${formatKcal(selected.kcal)} ккал · ${formatDuration(selected.seconds)}",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(8.dp))
        selected.slices.forEach { slice ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(slice.color)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = sportSliceLine(slice),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    } else if (selected != null) {
        Text(
            text = selected.date.monthDayLabel(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "без тренировок",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    Spacer(Modifier.height(28.dp))
    Text(
        text = "всего ${formatKcal(period.sumOf { it.kcal })} ккал",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground
    )
    Text(
        text = formatDuration(period.sumOf { it.seconds }),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(Modifier.height(12.dp))
    totals.forEach { slice ->
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
            Box(
                Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(slice.color)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = sportSliceLine(slice),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

@Composable
private fun SportBars(
    days: List<SportDay>,
    selectedDay: LocalDate?,
    maxScale: Int,
    starred: Set<LocalDate>,
    onSelectDay: (LocalDate) -> Unit
) {
    val chartHeight = 180.dp
    val label = MaterialTheme.colorScheme.onSurfaceVariant
    val today = LocalDate.now()

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val fit = chartFit(days.size, maxWidth)
        Column(Modifier.fillMaxWidth()) {
            StarRow(days.map { it.date }, starred, fit)
            Spacer(Modifier.height(2.dp))
            ChartTapCanvas(
                dates = days.map { it.date },
                fit = fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(chartHeight),
                onSelectDay = onSelectDay
            ) {
                val gapPx = fit.gap.toPx()
                val radius = fit.barCorner.toPx()
                days.forEachIndexed { index, day ->
                    val painted = day.slices.filter { it.kcal > 0 }
                    if (painted.isEmpty()) return@forEachIndexed
                    val fraction = (day.kcal / maxScale.toFloat()).coerceIn(0.04f, 1f)
                    val slot = chartSlot(index, days.size, size.width, gapPx)
                    val barHeight = size.height * fraction
                    val top = size.height - barHeight
                    val weight = painted.sumOf { it.kcal.coerceAtLeast(1) }.toFloat()
                    clipPath(topRoundBarPath(slot.first, top, slot.second, barHeight, radius)) {
                        var y = top
                        painted.forEach { slice ->
                            val sliceHeight = barHeight * slice.kcal.coerceAtLeast(1) / weight
                            drawRect(
                                color = slice.color,
                                topLeft = Offset(slot.first, y),
                                size = Size(slot.second, sliceHeight)
                            )
                            y += sliceHeight
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            DayLabelRow(
                dates = days.map { it.date },
                selectedDay = selectedDay,
                today = today,
                fit = fit,
                idle = label
            )
        }
    }
}

@Composable
private fun DayTasksDialog(
    date: LocalDate,
    calendar: List<CalendarEntry>,
    routineAt: Long?,
    onDismiss: () -> Unit,
    workoutTypes: List<WorkoutType> = emptyList()
) {
    val day = date.toEpochDay()
    val done = completedTasksList(calendar, day)
    val open = dayTasks(calendar, day).filter { !taskFinished(it) }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Закрыть")
            }
        },
        title = {
            Column {
                Text(date.weekdayLabel())
                Text(
                    text = date.monthDayLabel(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = if (routineAt == null) "рутина не выполнена" else "рутина выполнена в ${routineClock(routineAt)}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (routineAt == null) MaterialTheme.colorScheme.onSurfaceVariant else SportBurn
                )
                Spacer(Modifier.height(8.dp))
                if (done.isEmpty() && open.isEmpty()) {
                    Text(
                        text = "В этот день заданий нет",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    done.forEach { task ->
                        ChartTaskLine(task, workoutTypes, MaterialTheme.colorScheme.onBackground)
                    }
                    open.forEach { task ->
                        ChartTaskLine(task, workoutTypes, MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    )
}

@Composable
private fun ChartTaskLine(task: CalendarEntry, workoutTypes: List<WorkoutType>, color: Color) {
    val activity = taskActivity(task.activity, workoutTypes)
    Row(
        Modifier.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (activity != null) {
            Box(
                Modifier
                    .padding(end = 8.dp)
                    .size(width = 4.dp, height = 18.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(activity.color)
            )
        }
        Text(
            text = task.text,
            style = MaterialTheme.typography.bodyLarge,
            color = color
        )
    }
}

@Composable
private fun DayDetailDialog(
    date: LocalDate,
    topic: ChartTopic,
    entries: List<FoodEntry>,
    workouts: List<Workout>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Закрыть")
            }
        },
        title = {
            Column {
                Text(date.weekdayLabel())
                Text(
                    text = date.monthDayLabel(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (topic == ChartTopic.Food) {
                    if (entries.isEmpty()) {
                        Text(
                            text = "В этот день ничего не записано",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        entries.forEach { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = entry.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = entry.clock(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = formatKcal(entry.kcal),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                        Text(
                            text = "всего ${formatKcal(entries.sumOf { it.kcal })} ккал",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                } else if (workouts.isEmpty()) {
                    Text(
                        text = "В этот день тренировок нет",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    workouts.forEach { workout ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(workout.displayColor())
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = workout.displayTitle(),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val detail = workout.detail()
                                if (detail.isNotBlank()) {
                                    Text(
                                        text = detail,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = formatKcal(workout.kcal),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                    Text(
                        text = "всего ${formatKcal(workouts.sumOf { it.kcal })} ккал · ${formatDuration(workouts.sumOf { it.spentSeconds() })}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }
    )
}

private val SportBurn = Color(0xFF61FF05)
private val ChartAxisWidth = 48.dp

@Composable
private fun Bars(
    days: List<DayTotal>,
    sportByDate: Map<LocalDate, Int>,
    selectedDay: LocalDate?,
    maxScale: Int,
    goal: Int,
    average: Int?,
    sportAverage: Int?,
    starred: Set<LocalDate>,
    onSelectDay: (LocalDate) -> Unit
) {
    val chartHeight = 180.dp
    val goalColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
    val averageColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
    val idle = MaterialTheme.colorScheme.surfaceVariant
    val active = MaterialTheme.colorScheme.primary
    val label = MaterialTheme.colorScheme.onSurfaceVariant
    val today = LocalDate.now()

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val fit = chartFit(days.size, maxWidth - ChartAxisWidth)
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth()) {
                Spacer(Modifier.width(ChartAxisWidth))
                StarRow(days.map { it.date }, starred, fit)
            }
            Spacer(Modifier.height(2.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(chartHeight)
            ) {
                ChartAxis(
                    maxScale = maxScale,
                    average = average,
                    chartHeight = chartHeight
                )
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .drawWithContent {
                            drawContent()
                            drawChartLine(maxScale = maxScale, value = goal, color = goalColor)
                            if (average != null) {
                                drawChartLine(
                                    maxScale = maxScale,
                                    value = average,
                                    color = averageColor,
                                    dash = floatArrayOf(4f, 8f)
                                )
                            }
                            if (sportAverage != null) {
                                drawChartLine(
                                    maxScale = maxScale,
                                    value = sportAverage,
                                    color = SportBurn,
                                    dash = floatArrayOf(4f, 8f)
                                )
                            }
                        }
                ) {
                    ChartTapCanvas(
                        dates = days.map { it.date },
                        fit = fit,
                        modifier = Modifier.fillMaxSize(),
                        onSelectDay = onSelectDay
                    ) {
                        val gapPx = fit.gap.toPx()
                        val radius = fit.barCorner.toPx()
                        days.forEachIndexed { index, day ->
                            if (day.kcal <= 0) return@forEachIndexed
                            val fraction = (day.kcal / maxScale.toFloat()).coerceIn(0.04f, 1f)
                            val burn = (sportByDate[day.date] ?: 0).coerceIn(0, day.kcal)
                            val burnFraction = burn / day.kcal.toFloat()
                            val slot = chartSlot(index, days.size, size.width, gapPx)
                            val barHeight = size.height * fraction
                            val top = size.height - barHeight
                            val path = topRoundBarPath(slot.first, top, slot.second, barHeight, radius)
                            clipPath(path) {
                                drawRect(
                                    color = if (day.date == selectedDay) active else idle,
                                    topLeft = Offset(slot.first, top),
                                    size = Size(slot.second, barHeight)
                                )
                                if (burn > 0) {
                                    drawRect(
                                        color = SportBurn,
                                        topLeft = Offset(slot.first, top),
                                        size = Size(slot.second, barHeight * burnFraction)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth()) {
                Spacer(Modifier.width(ChartAxisWidth))
                DayLabelRow(
                    dates = days.map { it.date },
                    selectedDay = selectedDay,
                    today = today,
                    fit = fit,
                    idle = label
                )
            }
        }
    }
}

@Composable
private fun ChartAxis(maxScale: Int, average: Int?, chartHeight: Dp) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        Modifier
            .width(ChartAxisWidth)
            .height(chartHeight)
    ) {
        Text(
            text = formatKcal(maxScale),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 6.dp),
            color = muted,
            fontSize = 11.sp,
            lineHeight = 12.sp,
            maxLines = 1
        )
        if (average != null) {
            val rawTop = chartHeight * (1f - average / maxScale.toFloat()).coerceIn(0f, 1f) - 6.dp
            val top = if (rawTop < 16.dp) 16.dp else rawTop
            Text(
                text = formatKcal(average),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 6.dp, top = top.coerceIn(16.dp, chartHeight - 14.dp)),
                color = muted,
                fontSize = 11.sp,
                lineHeight = 12.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ChartLegend(
    goal: Int,
    average: Int?,
    sportAverage: Int?,
    skipped: Int,
    totalDays: Int
) {
    val goalColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
    val averageColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
    LegendRow(
        color = goalColor,
        dash = floatArrayOf(10f, 10f),
        value = formatKcal(goal),
        text = "калорий за день при текущем весе без физической нагрузки и деятельности"
    )
    if (average != null) {
        Spacer(Modifier.height(8.dp))
        LegendRow(
            color = averageColor,
            dash = floatArrayOf(4f, 8f),
            value = formatKcal(average),
            text = "среднее количество по дням, пустые дни без данных не учитываются"
        )
    }
    if (sportAverage != null) {
        Spacer(Modifier.height(8.dp))
        LegendRow(
            color = SportBurn,
            dash = floatArrayOf(4f, 8f),
            value = formatKcal(sportAverage),
            text = "в среднем сжигаем спортом, учитываются все дни"
        )
    }
    Spacer(Modifier.height(8.dp))
    Text(
        text = "дней не учтено $skipped из $totalDays",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun LegendRow(color: Color, dash: FloatArray, value: String, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            Modifier
                .padding(top = 4.dp)
                .width(28.dp)
                .height(12.dp)
                .drawBehind {
                    drawLine(
                        color = color,
                        start = Offset(0f, size.height / 2f),
                        end = Offset(size.width, size.height / 2f),
                        strokeWidth = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(dash)
                    )
                }
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            modifier = Modifier.width(52.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private val StarYellow = Color(0xFFF5C518)

private data class ChartFit(
    val gap: Dp,
    val barWidth: Dp,
    val corner: Dp,
    val barCorner: Dp,
    val starSize: TextUnit,
    val labelStep: Int
)

private fun chartFit(count: Int, width: Dp): ChartFit {
    val n = count.coerceAtLeast(1)
    val gap = when {
        n <= 10 -> 4.dp
        n <= 20 -> 3.dp
        n <= 40 -> 2.dp
        n <= 80 -> 1.dp
        else -> 0.5.dp
    }
    val barWidth = ((width - gap * (n - 1)) / n).coerceAtLeast(0.5.dp)
    val labelStep = if (barWidth >= 14.dp) {
        1
    } else {
        ceil(16f / (barWidth + gap).value.coerceAtLeast(0.5f)).toInt().coerceAtLeast(1)
    }
    return ChartFit(
        gap = gap,
        barWidth = barWidth,
        corner = minOf(8.dp, barWidth / 2),
        barCorner = minOf(6.dp, barWidth / 2),
        starSize = if (barWidth >= 12.dp) 14.sp else 9.sp,
        labelStep = labelStep
    )
}

@Composable
private fun StarRow(days: List<LocalDate>, starred: Set<LocalDate>, fit: ChartFit) {
    val measurer = rememberTextMeasurer()
    val showStars = fit.barWidth >= 6.dp && days.any { it in starred }
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(16.dp)
            .semantics { if (showStars) contentDescription = "Звёзды за дни" }
    ) {
        if (!showStars) return@Canvas
        val gapPx = fit.gap.toPx()
        val style = TextStyle(color = StarYellow, fontSize = fit.starSize, lineHeight = fit.starSize)
        val star = measurer.measure("★", style)
        days.forEachIndexed { index, date ->
            if (date !in starred) return@forEachIndexed
            val slot = chartSlot(index, days.size, size.width, gapPx)
            drawText(
                star,
                topLeft = Offset(
                    slot.first + (slot.second - star.size.width) / 2f,
                    (size.height - star.size.height) / 2f
                )
            )
        }
    }
}

@Composable
private fun DayLabelRow(
    dates: List<LocalDate>,
    selectedDay: LocalDate?,
    today: LocalDate,
    fit: ChartFit,
    idle: Color
) {
    val measurer = rememberTextMeasurer()
    val selectedColor = MaterialTheme.colorScheme.primary
    val todayColor = MaterialTheme.colorScheme.onBackground
    val fontSize = if (fit.barWidth >= 14.dp) 10.sp else 8.sp
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(16.dp)
    ) {
        val gapPx = fit.gap.toPx()
        val compact = fit.barWidth < 8.dp
        dates.forEachIndexed { index, date ->
            val selected = date == selectedDay
            val text = chartDayLabel(dates, index, selected, fit.labelStep, compact)
            if (text.isEmpty()) return@forEachIndexed
            val color = when {
                selected -> selectedColor
                date == today -> todayColor
                else -> idle
            }
            val layout = measurer.measure(
                text,
                TextStyle(color = color, fontSize = fontSize, lineHeight = 12.sp),
                maxLines = 1,
                softWrap = false,
                overflow = if (compact) TextOverflow.Visible else TextOverflow.Clip
            )
            val slot = chartSlot(index, dates.size, size.width, gapPx)
            val x = slot.first + (slot.second - layout.size.width) / 2f
            val labelX = if (compact) {
                x.coerceIn(0f, (size.width - layout.size.width).coerceAtLeast(0f))
            } else {
                x
            }
            val labelTop = Offset(labelX, (size.height - layout.size.height) / 2f)
            if (!compact) {
                clipPath(Path().apply {
                    addRect(Rect(slot.first, 0f, slot.first + slot.second, size.height))
                }) {
                    drawText(layout, topLeft = labelTop)
                }
            } else {
                drawText(layout, topLeft = labelTop)
            }
        }
    }
}

private val chartLocale: Locale = Locale.forLanguageTag("ru")
private val monthShortFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("LLL", chartLocale)

private fun LocalDate.monthShort(): String =
    format(monthShortFormat).replace(".", "").take(3)

@Composable
private fun ChartTapCanvas(
    dates: List<LocalDate>,
    fit: ChartFit,
    modifier: Modifier,
    onSelectDay: (LocalDate) -> Unit,
    draw: DrawScope.() -> Unit
) {
    val onSelect = rememberUpdatedState(onSelectDay)
    val currentDates = rememberUpdatedState(dates)
    Canvas(
        modifier.pointerInput(dates.size, fit.gap) {
            detectTapGestures { offset ->
                val list = currentDates.value
                if (list.isEmpty()) return@detectTapGestures
                val index = chartSlotIndex(
                    x = offset.x,
                    width = size.width.toFloat(),
                    count = list.size,
                    gapPx = fit.gap.toPx()
                )
                onSelect.value(list[index])
            }
        },
        onDraw = draw
    )
}

internal fun chartSlotIndex(x: Float, width: Float, count: Int, gapPx: Float): Int {
    if (count <= 1 || width <= 0f) return 0
    val bar = chartSlot(0, count, width, gapPx).second
    val stride = bar + gapPx.coerceAtLeast(0f)
    if (stride <= 0f) return 0
    return (x / stride).toInt().coerceIn(0, count - 1)
}

private fun chartSlot(index: Int, count: Int, width: Float, gapPx: Float): Pair<Float, Float> {
    val n = count.coerceAtLeast(1)
    val gap = if (n <= 1) 0f else gapPx.coerceAtLeast(0f)
    val bar = ((width - gap * (n - 1)) / n).coerceAtLeast(0f)
    return (index.coerceIn(0, n - 1) * (bar + gap)) to bar
}

private fun chartDayLabel(
    dates: List<LocalDate>,
    index: Int,
    selected: Boolean,
    labelStep: Int,
    compact: Boolean
): String {
    val date = dates[index]
    return when {
        compact && index == dates.lastIndex -> date.dayOfMonth.toString()
        compact && (index == 0 || date.dayOfMonth == 1) -> date.monthShort()
        compact -> ""
        labelStep == 1 ||
            selected ||
            index == 0 ||
            index == dates.lastIndex ||
            index % labelStep == 0 -> date.dayOfMonth.toString()
        else -> ""
    }
}

private fun topRoundBarPath(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    radius: Float
): Path {
    val r = minOf(radius, width / 2f, height / 2f).coerceAtLeast(0f)
    return Path().apply {
        moveTo(left, top + height)
        lineTo(left, top + r)
        quadraticTo(left, top, left + r, top)
        lineTo(left + width - r, top)
        quadraticTo(left + width, top, left + width, top + r)
        lineTo(left + width, top + height)
        close()
    }
}

private fun DrawScope.drawTopRoundBar(
    color: Color,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    radius: Float
) {
    drawPath(topRoundBarPath(left, top, width, height, radius), color)
}

private fun DrawScope.drawChartLine(
    maxScale: Int,
    value: Int,
    color: Color,
    dash: FloatArray = floatArrayOf(10f, 10f)
) {
    val y = size.height * (1f - value / maxScale.toFloat()).coerceIn(0f, 1f)
    drawLine(
        color = color,
        start = Offset(0f, y),
        end = Offset(size.width, y),
        strokeWidth = 1.5.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(dash)
    )
}
