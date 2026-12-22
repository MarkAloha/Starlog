package com.example.caloriecounting.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.example.caloriecounting.R
import androidx.compose.ui.unit.sp
import kotlin.math.ceil
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class ChartTopic { Food, Sport }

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
    onOpenWeight: () -> Unit,
    goal: Int,
    starred: Set<LocalDate> = emptySet(),
    entries: List<FoodEntry> = emptyList(),
    workouts: List<Workout> = emptyList(),
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    var detailDay by remember { mutableStateOf<LocalDate?>(null) }
    var withSport by remember { mutableStateOf(true) }
    val sportByDate = sportDays.associate { it.date to it.kcal }
    val plotted = if (topic == ChartTopic.Food && withSport) {
        days.map { day -> DayTotal(day.date, day.kcal - (sportByDate[day.date] ?: 0)) }
    } else {
        days
    }
    val period = days.filter { it.date != today }
    val countedDates = period.filter { it.kcal > 0 }.map { it.date }.toSet()
    val counted = plotted.filter { it.date != today && it.date in countedDates }
    val skipped = period.size - countedDates.size
    val average = filledDayAverage(days)
    val selected = plotted.firstOrNull { it.date == selectedDay } ?: plotted.lastOrNull()
    val safeGoal = goal.coerceAtLeast(1)
    val maxScale = maxOf(
        safeGoal,
        plotted.maxOfOrNull { it.kcal.coerceAtLeast(0) } ?: 0,
        average ?: 0
    ).coerceAtLeast(1)
    val countedSum = counted.sumOf { it.kcal }
    val balance = countedSum - safeGoal * counted.size
    val sportPeriod = sportDays.filter { it.date != today }
    val sportKcal = sportPeriod.sumOf { it.kcal }
    val sportSeconds = sportPeriod.sumOf { it.seconds }
    val span = if (topic == ChartTopic.Food) {
        chartSpan(period.ifEmpty { days })
    } else {
        val sportCounted = sportPeriod.ifEmpty { sportDays }.map { DayTotal(it.date, it.kcal) }
        chartSpan(sportCounted)
    }
    val openDay = { date: LocalDate ->
        onSelectDay(date)
        detailDay = date
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        TopicSwitch(topic = topic, onTopic = onTopic)
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onPickRange)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = rangeLabel,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "  ▾",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "Вес",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenWeight)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )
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
        Spacer(Modifier.height(6.dp))
        Text(
            text = span,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (topic == ChartTopic.Sport) {
            SportChart(
                days = sportDays,
                selectedDay = selectedDay,
                starred = starred,
                onSelectDay = openDay
            )
            Spacer(Modifier.height(16.dp))
            return@Column
        }
        if (average != null) {
            Text(
                text = "в среднем ${formatKcal(average)} ккал",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = "дней не учтено $skipped",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = withSport,
                onCheckedChange = { withSport = it }
            )
            Text(
                text = "со спортом",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Spacer(Modifier.height(16.dp))
        Bars(
            days = plotted,
            selectedDay = selected?.date,
            maxScale = maxScale,
            goal = safeGoal,
            average = average,
            starred = starred,
            onSelectDay = openDay
        )
        Spacer(Modifier.height(28.dp))
        if (selected != null) {
            Text(
                text = selected.date.monthDayLabel(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = formatKcal(selected.kcal),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "ККАЛ",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(8.dp))
            val delta = selected.kcal - safeGoal
            val note = if (delta <= 0) {
                "в пределах цели ${formatKcal(safeGoal)}"
            } else {
                "на ${formatKcal(delta)} выше цели"
            }
            Text(
                text = note,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(28.dp))
        if (counted.isEmpty()) {
            Text(
                text = "нет дней с записями",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Text(
                text = "всего ${formatKcal(countedSum)} ккал",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = periodBalance(balance),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "спортом ${formatKcal(sportKcal)} ккал",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "на спорт ${formatDuration(sportSeconds)}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "общее ${periodBalance(if (withSport) balance else balance - sportKcal)}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "1 кг ≈ 7 700 ккал",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (counted.isEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "спортом ${formatKcal(sportKcal)} ккал",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "на спорт ${formatDuration(sportSeconds)}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Spacer(Modifier.height(16.dp))
    }
    val opened = detailDay
    if (opened != null) {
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
private fun SportChart(
    days: List<SportDay>,
    selectedDay: LocalDate,
    starred: Set<LocalDate>,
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
            Triple(slices.first(), slices.sumOf { it.kcal }, slices.sumOf { it.seconds })
        }
        .filter { it.second > 0 || it.third > 0 }
        .sortedBy { it.first.title }

    if (average != null) {
        Text(
            text = "в среднем ${formatKcal(average)} ккал",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    Text(
        text = "дней без спорта ${period.size - active.size}",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(28.dp))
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
                    text = "${slice.title} ${formatKcal(slice.kcal)} ккал · ${formatDuration(slice.seconds)}",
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
    totals.forEach { (slice, kcal, seconds) ->
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
            Box(
                Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(slice.color)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${slice.title} ${formatKcal(kcal)} ккал · ${formatDuration(seconds)}",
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(chartHeight),
                horizontalArrangement = Arrangement.spacedBy(fit.gap),
                verticalAlignment = Alignment.Bottom
            ) {
                days.forEach { day ->
                    val fraction = if (day.kcal <= 0) 0f else (day.kcal / maxScale.toFloat()).coerceIn(0.04f, 1f)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(fit.corner))
                            .clickable { onSelectDay(day.date) },
                        verticalArrangement = Arrangement.Bottom,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val painted = day.slices.filter { it.kcal > 0 }
                        if (painted.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(chartHeight * fraction)
                                    .clip(RoundedCornerShape(topStart = fit.barCorner, topEnd = fit.barCorner))
                            ) {
                                painted.forEach { slice ->
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .weight(slice.kcal.coerceAtLeast(1).toFloat())
                                            .background(slice.color)
                                    )
                                }
                            }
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

private fun periodBalance(delta: Int): String {
    if (delta == 0) return "ровно по цели"
    val word = if (delta > 0) "профицит" else "дефицит"
    val kcal = formatKcal(abs(delta))
    val kg = String.format(Locale.forLanguageTag("ru"), "%.1f", abs(delta) / KcalPerKg)
    return "$word $kcal ккал · $kg кг"
}

private const val KcalPerKg = 7700.0

@Composable
private fun Bars(
    days: List<DayTotal>,
    selectedDay: LocalDate?,
    maxScale: Int,
    goal: Int,
    average: Int?,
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
        val fit = chartFit(days.size, maxWidth)
        Column(Modifier.fillMaxWidth()) {
            StarRow(days.map { it.date }, starred, fit)
            Spacer(Modifier.height(2.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(chartHeight)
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
                    }
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(fit.gap),
                    verticalAlignment = Alignment.Bottom
                ) {
                    days.forEach { day ->
                        val fraction = if (day.kcal <= 0) {
                            0f
                        } else {
                            (day.kcal / maxScale.toFloat()).coerceIn(0.04f, 1f)
                        }
                        val selected = day.date == selectedDay
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(fit.corner))
                                .clickable { onSelectDay(day.date) },
                            verticalArrangement = Arrangement.Bottom,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(chartHeight * fraction)
                                    .clip(RoundedCornerShape(topStart = fit.barCorner, topEnd = fit.barCorner))
                                    .background(if (selected) active else idle)
                            )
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
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(fit.gap)
    ) {
        days.forEach { date ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(16.dp),
                contentAlignment = Alignment.Center
            ) {
                if (date in starred && fit.barWidth >= 6.dp) {
                    Text(
                        text = "★",
                        color = StarYellow,
                        fontSize = fit.starSize,
                        lineHeight = fit.starSize,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { contentDescription = "Звезда за день" }
                    )
                }
            }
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
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(fit.gap)
    ) {
        dates.forEachIndexed { index, date ->
            val selected = date == selectedDay
            val compact = fit.barWidth < 8.dp
            val text = when {
                compact && index == dates.lastIndex -> date.dayOfMonth.toString()
                compact && (index == 0 || date.dayOfMonth == 1) -> date.monthShort()
                compact -> ""
                fit.labelStep == 1 ||
                    selected ||
                    index == 0 ||
                    index == dates.lastIndex ||
                    index % fit.labelStep == 0 -> date.dayOfMonth.toString()
                else -> ""
            }
            Text(
                text = text,
                modifier = Modifier
                    .weight(1f)
                    .then(if (compact) Modifier else Modifier.clipToBounds()),
                fontSize = if (fit.barWidth >= 14.dp) 10.sp else 8.sp,
                lineHeight = 12.sp,
                color = when {
                    selected -> MaterialTheme.colorScheme.primary
                    date == today -> MaterialTheme.colorScheme.onBackground
                    else -> idle
                },
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = if (compact) TextOverflow.Visible else TextOverflow.Clip,
                softWrap = false
            )
        }
    }
}

private val chartLocale: Locale = Locale.forLanguageTag("ru")
private val monthShortFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("LLL", chartLocale)

private fun LocalDate.monthShort(): String =
    format(monthShortFormat).replace(".", "").take(3)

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
