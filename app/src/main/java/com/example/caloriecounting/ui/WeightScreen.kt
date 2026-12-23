package com.example.caloriecounting.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.caloriecounting.ui.theme.Stamp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun WeightScreen(
    weighIns: List<WeighIn>,
    startTenths: Int,
    goalTenths: Int,
    onBack: () -> Unit,
    onLog: (LocalDate, Int) -> Unit,
    onDelete: (Long) -> Unit,
    onAnchors: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    embedded: Boolean = false,
    fullPeriod: Boolean = false
) {
    val today = LocalDate.now()
    val sorted = weighIns.sortedBy { it.weighedAt }
    val latest = sorted.lastOrNull()
    var focus by remember { mutableStateOf(LocalDate.now()) }
    val firstDate = sorted.firstOrNull()?.weighedOn()
    val end = when {
        firstDate == null -> today
        focus.isAfter(today) -> today
        focus.isBefore(firstDate) -> firstDate
        else -> focus
    }
    var editing by remember { mutableStateOf<WeightFieldEdit?>(null) }
    var draft by remember { mutableStateOf("") }
    var editError by remember { mutableStateOf<String?>(null) }

    fun beginEdit(field: WeightFieldEdit, tenths: Int) {
        editing = field
        draft = formatKg(tenths)
        editError = null
    }

    Column(
        modifier = modifier
            .then(if (embedded) Modifier.fillMaxWidth() else Modifier.fillMaxSize().verticalScroll(rememberScrollState()))
            .padding(horizontal = if (embedded) 0.dp else 20.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        if (!embedded) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBack)
                        .semantics { contentDescription = "Назад" },
                    contentAlignment = Alignment.Center
                ) {
                    Text("‹", fontSize = 32.sp, color = MaterialTheme.colorScheme.onBackground)
                }
                Text(
                    text = "Текущий вес",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 4.dp),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.size(44.dp))
            }
        }
        Spacer(Modifier.height(20.dp))
        if (editing == WeightFieldEdit.Current) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.take(5); editError = null },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Текущий вес") },
                suffix = { Text("кг") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = calorieFieldColors(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            Spacer(Modifier.height(12.dp))
            ConfirmWeightButton(editError) {
                val tenths = parseKg(draft)
                if (tenths == null) {
                    editError = "Впиши вес, например 81,8"
                } else {
                    onLog(today, tenths)
                    focus = today
                    editing = null
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable {
                        beginEdit(WeightFieldEdit.Current, latest?.tenths ?: startTenths)
                    }
                    .padding(vertical = 22.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (latest == null) "— кг" else "${formatKg(latest.tenths)} кг",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = if (latest == null) "Взвешиваний пока нет" else lastWeighingLabel(latest.weighedOn(), today),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            WeightBox(
                title = "Начальный вес",
                tenths = startTenths,
                editing = editing == WeightFieldEdit.Start,
                draft = draft,
                onDraft = { draft = it.take(5); editError = null },
                onClick = { beginEdit(WeightFieldEdit.Start, startTenths) },
                modifier = Modifier.weight(1f)
            )
            WeightBox(
                title = "Желанный вес",
                tenths = goalTenths,
                editing = editing == WeightFieldEdit.Goal,
                draft = draft,
                onDraft = { draft = it.take(5); editError = null },
                onClick = { beginEdit(WeightFieldEdit.Goal, goalTenths) },
                modifier = Modifier.weight(1f)
            )
        }
        if (editing == WeightFieldEdit.Start || editing == WeightFieldEdit.Goal) {
            Spacer(Modifier.height(12.dp))
            ConfirmWeightButton(editError) {
                val tenths = parseKg(draft)
                if (tenths == null) {
                    editError = "Впиши вес, например 81,8"
                } else {
                    if (editing == WeightFieldEdit.Start) onAnchors(tenths, goalTenths)
                    else onAnchors(startTenths, tenths)
                    editing = null
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        if (latest != null) {
            val lost = startTenths - latest.tenths
            val left = latest.tenths - goalTenths
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = if (lost >= 0) "Сброшено: ${formatKg(lost)} кг" else "Набрано: ${formatKg(-lost)} кг",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (left > 0) "Осталось: ${formatKg(left)} кг" else "Цель достигнута",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        val streak = weighStreak(sorted.map { it.weighedOn() }, today)
        if (streak > 0) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Серия взвешиваний: $streak ${weeksWord(streak)}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!weighedThisWeek(sorted.map { it.weighedOn() }, today)) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "На этой неделе веса ещё нет.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        val windowStart = if (fullPeriod) {
            firstDate ?: today
        } else {
            end.minusDays(WeightWindowDays - 1)
        }
        val windowDays = ChronoUnit.DAYS.between(windowStart, end).toInt().coerceAtLeast(1) + 1
        WeightAreaChart(
            points = sorted,
            startTenths = startTenths,
            goalTenths = goalTenths,
            windowStart = windowStart,
            windowEnd = end,
            windowDays = windowDays,
            onDragDays = { days ->
                if (fullPeriod) return@WeightAreaChart
                val first = firstDate ?: return@WeightAreaChart
                val next = end.plusDays(days.toLong())
                focus = when {
                    next.isAfter(today) -> today
                    next.isBefore(first) -> first
                    else -> next
                }
            }
        )
        Spacer(Modifier.height(8.dp))
        WeightAxis(windowStart, end, Modifier.padding(start = WeightAxisWidth))
        if (sorted.isNotEmpty() && !fullPeriod) {
            Text(
                text = "Тяни график вправо — предыдущие дни.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(20.dp))
        sorted.groupBy { it.weighedOn().year }.entries.reversed().forEach { (year, items) ->
            Text(
                text = year.toString(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            items.sortedByDescending { it.weighedAt }.forEachIndexed { index, item ->
                val newerFirst = items.sortedByDescending { it.weighedAt }
                val older = newerFirst.getOrNull(index + 1)
                    ?: sorted.filter { it.weighedAt < item.weighedAt }.maxByOrNull { it.weighedAt }
                WeightHistoryRow(item, older, onDelete)
            }
            Spacer(Modifier.height(12.dp))
        }
        Spacer(Modifier.height(24.dp))
    }
}

private enum class WeightFieldEdit { Current, Start, Goal }

@Composable
private fun ConfirmWeightButton(error: String?, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface
        )
    ) {
        Text("Записать", style = MaterialTheme.typography.bodyLarge)
    }
    if (error != null) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = error,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun WeightBox(
    title: String,
    tenths: Int,
    editing: Boolean,
    draft: String,
    onDraft: (String) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier
) {
    Column(modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        if (editing) {
            OutlinedTextField(
                value = draft,
                onValueChange = onDraft,
                modifier = Modifier.fillMaxWidth(),
                suffix = { Text("кг") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = calorieFieldColors(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable(onClick = onClick)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${formatKg(tenths)} кг",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}

@Composable
private fun WeightAreaChart(
    points: List<WeighIn>,
    startTenths: Int,
    goalTenths: Int,
    windowStart: LocalDate,
    windowEnd: LocalDate,
    windowDays: Int,
    onDragDays: (Int) -> Unit
) {
    val ink = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val onDrag = rememberUpdatedState(onDragDays)
    if (points.isEmpty()) {
        Text(
            text = "Запиши вес, и здесь появится линия.",
            style = MaterialTheme.typography.bodyMedium,
            color = muted
        )
        return
    }
    val inWindow = points.filter { point ->
        val day = point.weighedOn()
        !day.isBefore(windowStart) && !day.isAfter(windowEnd)
    }
    val before = points.lastOrNull { !it.weighedOn().isAfter(windowStart) }
    val plot = buildList {
        if (before != null) add(windowStart to before.tenths)
        inWindow.filter { it.weighedOn().isAfter(windowStart) }.forEach { point ->
            add(point.weighedOn() to point.tenths)
        }
        val endWeight = points.lastOrNull { !it.weighedOn().isAfter(windowEnd) }?.tenths
        if (endWeight != null && (isEmpty() || last().first != windowEnd)) add(windowEnd to endWeight)
    }
    if (plot.isEmpty()) return
    val high = maxOf(startTenths, plot.maxOf { it.second }) + 14
    val low = minOf(goalTenths, plot.minOf { it.second }) - 14
    val ticks = weightTicks(low, high)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(WeightChartHeight)
    ) {
        ticks.forEach { tenths ->
            Text(
                text = formatKg(tenths),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .width(WeightAxisWidth)
                    .offset(y = (WeightChartHeight * yFraction(tenths, low, high) - 8.dp).coerceIn(0.dp, WeightChartHeight - 16.dp))
                    .padding(end = 6.dp),
                color = muted,
                fontSize = 12.sp,
                lineHeight = 14.sp,
                textAlign = TextAlign.End,
                maxLines = 1
            )
        }
    Canvas(
        modifier = Modifier
            .padding(start = WeightAxisWidth)
            .fillMaxSize()
            .pointerInput(windowDays) {
                var carry = 0f
                detectHorizontalDragGestures { change, amount ->
                    change.consume()
                    carry -= amount
                    val dayWidth = size.width / (windowDays - 1).coerceAtLeast(1).toFloat()
                    if (dayWidth <= 0f) return@detectHorizontalDragGestures
                    val days = (carry / dayWidth).toInt()
                    if (days != 0) {
                        carry -= days * dayWidth
                        onDrag.value(days)
                    }
                }
            }
    ) {
        val startDate = windowStart.toEpochDay().toFloat()
        val endDate = windowEnd.toEpochDay().toFloat().coerceAtLeast(startDate + 1f)
        fun xOf(date: LocalDate) =
            (date.toEpochDay() - startDate) / (endDate - startDate) * size.width
        fun yOf(tenths: Int) = size.height * yFraction(tenths, low, high)

        fun guide(tenths: Int) {
            val y = yOf(tenths)
            drawLine(
                color = muted.copy(alpha = 0.7f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
            )
        }
        guide(startTenths)
        guide(goalTenths)

        val line = Path()
        val fill = Path()
        plot.forEachIndexed { index, (date, tenths) ->
            val x = xOf(date)
            val y = yOf(tenths)
            if (index == 0) {
                line.moveTo(x, y)
                fill.moveTo(x, size.height)
                fill.lineTo(x, y)
            } else {
                line.lineTo(x, y)
                fill.lineTo(x, y)
            }
        }
        fill.lineTo(xOf(plot.last().first), size.height)
        fill.close()
        drawPath(
            fill,
            brush = Brush.verticalGradient(
                listOf(Stamp.copy(alpha = 0.85f), Stamp.copy(alpha = 0.05f))
            )
        )
        drawPath(
            line,
            color = Stamp,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        inWindow.forEach { point ->
            drawCircle(
                color = Stamp,
                radius = 5.dp.toPx(),
                center = Offset(xOf(point.weighedOn()), yOf(point.tenths))
            )
            drawCircle(
                color = ink,
                radius = 2.dp.toPx(),
                center = Offset(xOf(point.weighedOn()), yOf(point.tenths))
            )
        }
    }
    }
}

@Composable
private fun WeightAxis(start: LocalDate, end: LocalDate, modifier: Modifier = Modifier) {
    val months = generateSequence(java.time.YearMonth.from(start)) { it.plusMonths(1) }
        .takeWhile { !it.isAfter(java.time.YearMonth.from(end)) }
        .toList()
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        months.forEach { month ->
            Text(
                text = month.atDay(1).format(axisMonth),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun WeightHistoryRow(item: WeighIn, older: WeighIn?, onDelete: (Long) -> Unit) {
    val delta = older?.let { item.tenths - it.tenths }
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.weighedOn().format(historyDate),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${formatKg(item.tenths)} кг",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (delta != null && delta != 0) {
                Spacer(Modifier.size(8.dp))
                Text(
                    text = if (delta < 0) "↓" else "↑",
                    color = if (delta < 0) Stamp else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 18.sp
                )
            }
            Spacer(Modifier.size(8.dp))
            Text(
                text = "×",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 18.sp,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onDelete(item.id) }
                    .padding(4.dp)
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
    }
}

private fun lastWeighingLabel(day: LocalDate, today: LocalDate): String {
    val days = ChronoUnit.DAYS.between(day, today)
    return when (days) {
        0L -> "Последнее взвешивание — сегодня"
        1L -> "Последнее взвешивание — вчера"
        else -> "Последнее взвешивание — ${daysAgo(days)}"
    }
}

private fun daysAgo(days: Long): String {
    val mod100 = (days % 100).toInt()
    val mod10 = (days % 10).toInt()
    val word = when {
        mod100 in 11..14 -> "дней"
        mod10 == 1 -> "день"
        mod10 in 2..4 -> "дня"
        else -> "дней"
    }
    return "$days $word назад"
}

private fun weeksWord(count: Int): String {
    val mod100 = count % 100
    val mod10 = count % 10
    return when {
        mod100 in 11..14 -> "недель"
        mod10 == 1 -> "неделя"
        mod10 in 2..4 -> "недели"
        else -> "недель"
    }
}

private fun weekStart(day: LocalDate): LocalDate =
    day.with(WeekFields.of(Locale.forLanguageTag("ru")).dayOfWeek(), 1)

private fun weighedThisWeek(days: List<LocalDate>, today: LocalDate): Boolean =
    days.any { weekStart(it) == weekStart(today) }

private fun weighStreak(days: List<LocalDate>, today: LocalDate): Int {
    val weeks = days.map { weekStart(it) }.toSet()
    var week = weekStart(today)
    if (week !in weeks) week = week.minusWeeks(1)
    var count = 0
    while (week in weeks) {
        count++
        week = week.minusWeeks(1)
    }
    return count
}

private val historyDate: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd MMMM", Locale.forLanguageTag("ru"))

private val axisMonth: DateTimeFormatter =
    DateTimeFormatter.ofPattern("LLL yyyy", Locale.forLanguageTag("ru"))

private const val WeightWindowDays = 50L
private val WeightAxisWidth = 44.dp
private val WeightChartHeight = 340.dp

private fun yFraction(tenths: Int, low: Int, high: Int): Float {
    val span = (high - low).coerceAtLeast(1)
    return (1f - (tenths - low) / span.toFloat()).coerceIn(0f, 1f)
}

private fun weightTicks(low: Int, high: Int): List<Int> {
    val count = 9
    val span = (high - low).coerceAtLeast(1)
    return (0 until count).map { index ->
        (low + span * index / (count - 1f)).roundToInt()
    }.distinct().sortedDescending()
}
