package com.example.caloriecounting.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.withTimeoutOrNull
import com.example.caloriecounting.data.CalendarEntry
import com.example.caloriecounting.data.WorkoutType
import com.example.caloriecounting.data.DayDraft
import com.example.caloriecounting.data.MonthNote
import com.example.caloriecounting.data.TaskDay
import com.example.caloriecounting.data.TaskLive
import com.example.caloriecounting.data.TaskSleep
import com.example.caloriecounting.data.formatMinute
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val weekdayLabels = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
private val monthHeading = DateTimeFormatter.ofPattern("LLLL", Locale("ru"))

val DiaryPalette = listOf(
    Color(0xFFC8362C),
    Color(0xFF5ED37A),
    Color(0xFF3A7BD5),
    Color(0xFFE39B2B),
    Color(0xFF8E6CDB),
    Color(0xFF2AA89A),
    Color(0xFFD45D8C),
    Color(0xFFE6C229),
    Color(0xFF8D6A4A),
    Color(0xFF3E6B8A)
)

@Composable
fun CalendarScreen(
    entries: List<CalendarEntry>,
    monthNotes: List<MonthNote>,
    starred: Set<LocalDate> = emptySet(),
    redStars: Set<LocalDate> = emptySet(),
    onSaveDay: (LocalDate, List<DayDraft>) -> Unit,
    onSaveMonth: (YearMonth, String) -> Unit,
    bottomInset: Dp = 0.dp,
    workoutTypes: List<WorkoutType> = emptyList(),
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now()
) {
    val lines = remember(today) { calendarLines(today) }
    val byDay = remember(entries) { entries.filter { it.state == TaskLive }.groupBy { it.day } }
    val notesByMonth = remember(monthNotes) { monthNotes.associateBy { it.month } }
    val starsByMonth = remember(starred, redStars) { monthStars(starred, redStars) }
    var dayOpen by remember { mutableStateOf<LocalDate?>(null) }
    var monthsOpen by remember { mutableStateOf(false) }
    var monthOpen by remember { mutableStateOf<YearMonth?>(null) }
    val gate = remember { PullGate() }
    val density = LocalDensity.current
    gate.threshold = with(density) { 160.dp.toPx() }
    gate.open = { monthsOpen = true }
    val connection = remember { pullConnection(gate) }
    val progress = (gate.drag / gate.threshold).coerceIn(0f, 1f)

    Column(
        modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth()) {
            weekdayLabels.forEach { label ->
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Column(Modifier.fillMaxSize()) {
                Spacer(Modifier.height(64.dp * progress))
                LazyColumn(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .nestedScroll(connection)
                        .drawWithContent {
                            drawContent()
                            if (progress > 0f) {
                                drawRect(Color.Black.copy(alpha = 0.42f * progress))
                            }
                        }
                ) {
                    items(lines, key = { it.key }) { line ->
                        when (line) {
                            is CalendarLine.Month -> MonthHeading(
                                title = line.title,
                                marked = notesByMonth[line.month.toString()]?.text?.isNotBlank() == true,
                                onClick = { monthOpen = line.month }
                            )
                            is CalendarLine.Week -> WeekRow(
                                days = line.days,
                                today = today,
                                byDay = byDay,
                                starred = starred,
                                redStars = redStars,
                                onDay = { dayOpen = it }
                            )
                        }
                    }
                    item { Spacer(Modifier.height(12.dp)) }
                }
            }
            if (progress > 0f) {
                val gap = 64.dp * progress
                val diameter = 18.dp + 14.dp * progress
                val ring = MaterialTheme.colorScheme.primary
                Canvas(
                    Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = ((gap - diameter) / 2).coerceAtLeast(0.dp))
                        .requiredSize(diameter)
                ) {
                    val stroke = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(
                        color = ring.copy(alpha = 0.28f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = stroke
                    )
                    drawArc(
                        color = ring,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = stroke
                    )
                }
            }
        }
    }

    dayOpen?.let { day ->
        DaySheet(
            day = day,
            entries = byDay[day.toEpochDay()].orEmpty(),
            bottomInset = bottomInset,
            workoutTypes = workoutTypes,
            onSave = {
                onSaveDay(day, it)
                dayOpen = null
            }
        )
    }
    if (monthsOpen && monthOpen == null) {
        MonthListSheet(
            months = pastMonths(today, entries, monthNotes, starsByMonth.keys),
            notes = notesByMonth,
            stars = starsByMonth,
            onMonth = { monthOpen = it },
            onDismiss = { monthsOpen = false }
        )
    }
    monthOpen?.let { month ->
        MonthNoteSheet(
            month = month,
            initial = notesByMonth[month.toString()]?.text.orEmpty(),
            starDays = starsByMonth[month].orEmpty(),
            onSave = {
                onSaveMonth(month, it)
                monthOpen = null
            },
            onDismiss = { monthOpen = null }
        )
    }
}

@Composable
private fun MonthHeading(title: String, marked: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(start = 8.dp, top = 16.dp, end = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        if (marked) {
            Spacer(Modifier.size(8.dp))
            Box(
                Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}

@Composable
private fun WeekRow(
    days: List<LocalDate?>,
    today: LocalDate,
    byDay: Map<Long, List<CalendarEntry>>,
    starred: Set<LocalDate>,
    redStars: Set<LocalDate>,
    onDay: (LocalDate) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        days.forEach { day ->
            if (day == null) {
                Box(
                    Modifier
                        .weight(1f)
                        .height(48.dp)
                )
            } else {
                val shown = day
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clickable { onDay(shown) },
                    contentAlignment = Alignment.Center
                ) {
                    DayMark(
                        number = shown.dayOfMonth.toString(),
                        today = shown == today,
                        past = shown.isBefore(today),
                        starred = shown in starred,
                        red = shown in redStars,
                        colors = byDay[shown.toEpochDay()].orEmpty().map {
                            DiaryPalette[it.color.coerceIn(0, DiaryPalette.lastIndex)]
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DayMark(
    number: String,
    today: Boolean,
    past: Boolean,
    starred: Boolean,
    red: Boolean,
    colors: List<Color>
) {
    val numberColor = if (past) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        MaterialTheme.colorScheme.onBackground
    }
    Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
        when {
            colors.isNotEmpty() -> {
                Canvas(Modifier.fillMaxSize()) {
                    if (colors.size == 1) {
                        drawCircle(colors.first())
                    } else {
                        val sweep = 360f / colors.size
                        colors.forEachIndexed { index, color ->
                            drawArc(
                                color = color,
                                startAngle = -90f + sweep * index,
                                sweepAngle = sweep,
                                useCenter = true
                            )
                        }
                    }
                }
                Box(
                    Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.background)
                )
                Text(
                    text = number,
                    style = MaterialTheme.typography.bodyMedium,
                    color = numberColor
                )
            }
            today -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Text(
                    text = number,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
            else -> Text(
                text = number,
                style = MaterialTheme.typography.bodyLarge,
                color = numberColor
            )
        }
        if (red || starred) {
            Canvas(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 1.dp, end = 1.dp)
                    .size(13.dp)
                    .semantics { contentDescription = if (red) "Красная звезда" else "Звёздный день" }
            ) {
                drawPath(starPath(size.width, size.height), if (red) StarRed else StarYellow)
            }
        }
    }
}

@Composable
private fun DaySheet(
    day: LocalDate,
    entries: List<CalendarEntry>,
    bottomInset: Dp,
    onSave: (List<DayDraft>) -> Unit,
    workoutTypes: List<WorkoutType> = emptyList()
) {
    val context = LocalContext.current
    var drafts by remember(day) {
        mutableStateOf(
            entries.map {
                DayDraft(it.id, it.text, it.color, it.notify, it.minute, it.block, it.done, it.detail)
            }.ifEmpty { listOf(DayDraft()) }
        )
    }
    var pendingNotify by remember(day) { mutableStateOf<Int?>(null) }
    var timeIndex by remember(day) { mutableStateOf<Int?>(null) }
    var note by remember(day) { mutableStateOf<String?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val index = pendingNotify
        pendingNotify = null
        if (index != null && granted) {
            drafts = drafts.mapIndexed { item, draft ->
                if (item == index) draft.copy(notify = true) else draft
            }
        } else if (index != null) {
            note = "Нет разрешения на уведомления"
        }
    }
    val fieldColors = calorieFieldColors()
    val keyboardOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val aboveBar = if (keyboardOpen) 0.dp else bottomInset
    val focus = LocalFocusManager.current
    val outsideTap = remember { MutableInteractionSource() }
    var wiggling by remember(day) { mutableStateOf(false) }
    var committed by remember(day) { mutableStateOf(false) }
    fun commit() {
        if (committed) return
        committed = true
        onSave(drafts)
    }
    FullScreenAddSheet(onDismiss = { commit() }) {
        BackHandler(enabled = wiggling) { wiggling = false }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .imePadding()
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                Text(
                    text = "${day.weekdayLabel()}, ${day.monthDayLabel()}",
                    modifier = Modifier.clickable(
                        enabled = wiggling,
                        interactionSource = outsideTap,
                        indication = null,
                        onClick = { wiggling = false }
                    ),
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(Modifier.height(16.dp))
                drafts.forEachIndexed { index, draft ->
                    key(index) {
                    if (index > 0) Spacer(Modifier.height(12.dp))
                    val angle = if (wiggling) wiggleDegrees(index) else 0f
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .graphicsLayer { rotationZ = angle }
                            .jigglePress {
                                focus.clearFocus()
                                wiggling = true
                            }
                    ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant,
                                RoundedCornerShape(20.dp)
                            )
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            OutlinedTextField(
                                value = draft.text,
                                onValueChange = { typed ->
                                    drafts = drafts.mapIndexed { item, current ->
                                        if (item == index) current.copy(text = typed.take(400)) else current
                                    }
                                    note = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Запись") },
                                minLines = 2,
                                shape = RoundedCornerShape(16.dp),
                                colors = fieldColors
                            )
                            val marked = entries.firstOrNull { it.id == draft.id }?.let { taskActivity(it.activity, workoutTypes) }
                            if (marked != null) {
                                Row(
                                    Modifier.padding(top = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        Modifier
                                            .padding(end = 8.dp)
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(marked.color)
                                    )
                                    Text(marked.title, color = marked.color, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = draft.detail,
                                onValueChange = { typed ->
                                    drafts = drafts.mapIndexed { item, current ->
                                        if (item == index) current.copy(detail = typed.take(400)) else current
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Описание") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = fieldColors
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DiaryPalette.forEachIndexed { colorIndex, color ->
                                    val selected = draft.color == colorIndex
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .border(
                                                width = 2.dp,
                                                color = if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                                shape = CircleShape
                                            )
                                            .padding(4.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                            .clickable {
                                                drafts = drafts.mapIndexed { item, current ->
                                                    if (item == index) current.copy(color = colorIndex) else current
                                                }
                                            }
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(TaskDay to "День", TaskSleep to "Перед сном").forEach { (block, label) ->
                                    val selected = draft.block == block
                                    Text(
                                        text = label,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.inverseSurface
                                                else Color.Transparent
                                            )
                                            .clickable {
                                                drafts = drafts.mapIndexed { item, current ->
                                                    if (item == index) current.copy(block = block) else current
                                                }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.inverseOnSurface
                                        } else {
                                            MaterialTheme.colorScheme.onBackground
                                        },
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Уведомление",
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                if (draft.notify) {
                                    TextButton(onClick = { timeIndex = index }) {
                                        Text(formatMinute(draft.minute))
                                    }
                                }
                                Switch(
                                    checked = draft.notify,
                                    onCheckedChange = { checked ->
                                        if (!checked) {
                                            drafts = drafts.mapIndexed { item, current ->
                                                if (item == index) current.copy(notify = false) else current
                                            }
                                        } else {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.POST_NOTIFICATIONS
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) {
                                                drafts = drafts.mapIndexed { item, current ->
                                                    if (item == index) current.copy(notify = true) else current
                                                }
                                            } else {
                                                pendingNotify = index
                                                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                        }
                                    },
                                    colors = SwitchDefaults.colors(
                                        uncheckedThumbColor = Color.Black,
                                        uncheckedTrackColor = Color.White,
                                        uncheckedBorderColor = Color.Black
                                    )
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Сделано",
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Switch(
                                    checked = draft.done,
                                    onCheckedChange = { checked ->
                                        drafts = drafts.mapIndexed { item, current ->
                                            if (item == index) current.copy(done = checked) else current
                                        }
                                    },
                                    colors = SwitchDefaults.colors(
                                        uncheckedThumbColor = Color.Black,
                                        uncheckedTrackColor = Color.White,
                                        uncheckedBorderColor = Color.Black
                                    )
                                )
                            }
                        }
                    }
                    if (wiggling) {
                        Box(
                            Modifier
                                .matchParentSize()
                                .padding(top = 8.dp)
                                .clickable(
                                    interactionSource = remember(index) { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {}
                                )
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-8).dp)
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onBackground)
                                .clickable {
                                    val next = drafts.filterIndexed { item, _ -> item != index }
                                    drafts = next
                                    if (next.isEmpty()) wiggling = false
                                }
                                .semantics { contentDescription = "Удалить запись" },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "×",
                                color = MaterialTheme.colorScheme.background,
                                fontSize = 18.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                    }
                    }
                }
                TextButton(onClick = { drafts = drafts + DayDraft() }) { Text("Ещё запись") }
                if (note != null) {
                    Text(
                        text = note.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Button(
                onClick = { commit() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 8.dp, bottom = 16.dp + aboveBar)
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface
                )
            ) {
                Text("Сохранить", style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
    val editing = timeIndex
    if (editing != null && editing in drafts.indices) {
        MinuteDialog(
            minute = drafts[editing].minute,
            title = "Время уведомления",
            onDismiss = { timeIndex = null },
            onPick = { picked ->
                drafts = drafts.mapIndexed { item, current ->
                    if (item == editing) current.copy(minute = picked) else current
                }
                timeIndex = null
            }
        )
    }
}

@Composable
private fun MonthListSheet(
    months: List<YearMonth>,
    notes: Map<String, MonthNote>,
    stars: Map<YearMonth, List<DayStar>>,
    onMonth: (YearMonth) -> Unit,
    onDismiss: () -> Unit
) {
    FullScreenAddSheet(onDismiss = onDismiss, fromTop = true) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Text("Прошлые месяцы", modifier = Modifier.padding(top = 56.dp), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            LazyColumn(Modifier.fillMaxSize()) {
                items(months, key = { it.toString() }) { month ->
                    val preview = notes[month.toString()]?.text.orEmpty()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onMonth(month) }
                            .padding(vertical = 12.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(month.written(), style = MaterialTheme.typography.bodyLarge)
                            MonthStarRow(stars[month].orEmpty())
                        }
                        if (preview.isNotBlank()) {
                            Text(
                                text = preview,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthNoteSheet(
    month: YearMonth,
    initial: String,
    starDays: List<DayStar>,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember(month) { mutableStateOf(initial) }
    val fieldColors = calorieFieldColors()
    FullScreenAddSheet(onDismiss = onDismiss) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .imePadding()
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(month.written(), style = MaterialTheme.typography.titleLarge)
                    MonthStarRow(starDays)
                }
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(2000) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Заметка") },
                    minLines = 6,
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors
                )
            }
            Button(
                onClick = { onSave(text) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 8.dp, bottom = 16.dp)
                    .navigationBarsPadding()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface
                )
            ) {
                Text("Сохранить", style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

private class PullGate {
    var drag by mutableFloatStateOf(0f)
    var threshold = 1f
    var open: () -> Unit = {}
}

private fun pullConnection(gate: PullGate) = object : NestedScrollConnection {
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || available.y >= 0f || gate.drag <= 0f) return Offset.Zero
        val next = gate.drag + available.y
        return if (next > 0f) {
            gate.drag = next
            Offset(0f, available.y)
        } else {
            val consumed = -gate.drag
            gate.drag = 0f
            Offset(0f, consumed)
        }
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
        gate.drag = (gate.drag + available.y).coerceAtMost(gate.threshold)
        return Offset(0f, available.y)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (gate.drag <= 0f) return Velocity.Zero
        val filled = gate.drag >= gate.threshold - 0.5f
        if (filled) {
            gate.drag = 0f
            gate.open()
            return Velocity.Zero
        }
        val start = gate.drag
        val duration = 180_000_000L
        var frame = withFrameNanos { it }
        val started = frame
        while (frame - started < duration) {
            val t = (frame - started).toFloat() / duration
            gate.drag = start * (1f - t)
            frame = withFrameNanos { it }
        }
        gate.drag = 0f
        return Velocity.Zero
    }
}

private sealed class CalendarLine {
    abstract val key: String

    data class Month(val title: String, val month: YearMonth) : CalendarLine() {
        override val key: String = "month-$month"
    }

    data class Week(val days: List<LocalDate?>) : CalendarLine() {
        override val key: String = "week-${days.firstOrNull { it != null } ?: days.hashCode()}"
    }
}

private fun calendarLines(today: LocalDate): List<CalendarLine> {
    val currentMonth = YearMonth.from(today)
    val start = currentMonth.atDay(1).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val end = today.plusYears(1)
    val lines = mutableListOf<CalendarLine>()
    var monday = start
    var labeled: YearMonth? = null
    while (!monday.isAfter(end)) {
        val days = (0L..6L).map { offset ->
            val day = monday.plusDays(offset)
            if (day.isAfter(end)) null else day
        }
        val anchor = days.firstOrNull { it != null && !YearMonth.from(it).isBefore(currentMonth) }
        if (anchor != null) {
            val month = YearMonth.from(anchor)
            if (month != labeled) {
                lines += CalendarLine.Month(month.heading(today), month)
                labeled = month
            }
            lines += CalendarLine.Week(days)
        }
        monday = monday.plusWeeks(1)
    }
    return lines
}

private val StarYellow = Color(0xFFF5C518)
private val StarRed = Color(0xFFFF3B30)

private data class DayStar(val day: Int, val red: Boolean)

private fun monthStars(yellow: Set<LocalDate>, red: Set<LocalDate>): Map<YearMonth, List<DayStar>> =
    (yellow + red).groupBy { YearMonth.from(it) }.mapValues { (month, dates) ->
        dates.map { it.dayOfMonth }.distinct().sorted().map { day ->
            DayStar(day, month.atDay(day) in red)
        }
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RowScope.MonthStarRow(days: List<DayStar>) {
    if (days.isEmpty()) return
    Spacer(Modifier.size(8.dp))
    FlowRow(
        modifier = Modifier.weight(1f),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        days.forEach { day -> NumberedStar(day.day, day.red) }
    }
}

@Composable
private fun NumberedStar(day: Int, red: Boolean) {
    Box(
        Modifier
            .size(26.dp)
            .semantics { contentDescription = "Звёздный день $day" },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawPath(starPath(size.width, size.height), if (red) StarRed else StarYellow)
        }
        Text(
            text = day.toString(),
            color = Color(0xFF1C1B19),
            fontSize = if (day > 9) 8.sp else 10.sp,
            lineHeight = 10.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

private fun starPath(width: Float, height: Float): Path {
    val path = Path()
    val cx = width / 2f
    val cy = height / 2f
    val outer = min(width, height) / 2f
    val inner = outer * 0.46f
    for (i in 0 until 10) {
        val radius = if (i % 2 == 0) outer else inner
        val angle = (-90.0 + i * 36.0) * PI / 180.0
        val x = cx + (radius * cos(angle)).toFloat()
        val y = cy + (radius * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun pastMonths(
    today: LocalDate,
    entries: List<CalendarEntry>,
    notes: List<MonthNote>,
    starMonths: Set<YearMonth>
): List<YearMonth> {
    val current = YearMonth.from(today)
    var oldest = current.minusMonths(12)
    entries.forEach { entry ->
        val month = YearMonth.from(LocalDate.ofEpochDay(entry.day))
        if (month.isBefore(oldest)) oldest = month
    }
    notes.forEach { note ->
        if (note.text.isBlank()) return@forEach
        val month = runCatching { YearMonth.parse(note.month) }.getOrNull() ?: return@forEach
        if (month.isBefore(oldest)) oldest = month
    }
    starMonths.forEach { month ->
        if (month.isBefore(current) && month.isBefore(oldest)) oldest = month
    }
    val months = mutableListOf<YearMonth>()
    var cursor = current
    while (!cursor.isBefore(oldest)) {
        months += cursor
        cursor = cursor.minusMonths(1)
    }
    return months
}

private fun YearMonth.heading(today: LocalDate): String {
    val name = atDay(1).format(monthHeading).uppercase(Locale("ru"))
    return if (year == today.year) name else "$name $year"
}

private fun YearMonth.written(today: LocalDate = LocalDate.now()): String {
    val name = atDay(1).format(monthHeading).replaceFirstChar { it.titlecase(Locale("ru")) }
    return if (year == today.year) name else "$name $year"
}

@Composable
private fun wiggleDegrees(index: Int): Float {
    val transition = rememberInfiniteTransition()
    val angle by transition.animateFloat(
        initialValue = -1.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 90, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset((index % 4) * 40)
        ),
        label = "wiggle"
    )
    return angle
}

private fun Modifier.jigglePress(onLongPress: () -> Unit): Modifier = pointerInput(Unit) {
    val timeout = viewConfiguration.longPressTimeoutMillis
    val slop = viewConfiguration.touchSlop
    awaitEachGesture {
        val down = awaitFirstDown(pass = PointerEventPass.Initial, requireUnconsumed = false)
        val origin = down.position
        val released = withTimeoutOrNull(timeout) {
            var gone = false
            while (!gone) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id }
                if (change == null || !change.pressed) {
                    gone = true
                } else {
                    val delta = change.position - origin
                    if (delta.x * delta.x + delta.y * delta.y > slop * slop) gone = true
                }
            }
            true
        }
        if (released == null) {
            onLongPress()
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach { it.consume() }
                if (event.changes.none { it.pressed }) break
            }
        }
    }
}
