package com.example.caloriecounting.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.caloriecounting.data.CalendarEntry
import com.example.caloriecounting.data.MorningPlan
import com.example.caloriecounting.data.PhaseDay
import com.example.caloriecounting.data.PhaseSleep
import com.example.caloriecounting.data.RitualItem
import com.example.caloriecounting.data.TaskDay
import com.example.caloriecounting.data.TaskSleep
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.delay

private val Magenta = Color(0xFFEE3A92)
private val MagentaLip = Color(0xFFC21862)
private val MagentaWash = Color(0xFFF8D0E4)
private val Green = Color(0xFF58CC02)
private val GreenLip = Color(0xFF46A302)
private val BlueCard = Color(0xFF1CB0F6)
private val OrangeCard = Color(0xFFFF9600)
private val PurpleCard = Color(0xFFCE82FF)
private val Cream = Color(0xFFFFF6EA)
private val CardInk = Color(0xFF1C1B19)
private val MutedInk = Color(0xFF756E66)
private val LipHeight = 22.dp
private val taskColors = listOf(BlueCard, OrangeCard, PurpleCard, Green)

@Composable
fun DayScreen(
    entries: List<CalendarEntry>,
    morning: MorningPlan,
    phase: String,
    colorful: Boolean,
    onStart: () -> Unit,
    onFinishDay: () -> Unit,
    onFinishSecond: () -> Unit,
    onSync: (LocalDateTime) -> Unit,
    onToggleLook: () -> Unit,
    onSaveMorning: (List<RitualItem>, Int, Int) -> Unit,
    onAddTask: (LocalDate, Int, String) -> Unit,
    onToggleTask: (Long, Boolean) -> Unit,
    onDeleteTask: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    var routineOpen by remember { mutableStateOf(false) }
    var sleepOpen by remember { mutableStateOf(false) }
    var planOpen by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            onSync(now)
            delay(1000)
        }
    }
    val today = now.toLocalDate()
    val tomorrow = today.plusDays(1)
    val dayTasks = entries.filter { it.day == today.toEpochDay() && it.block == TaskDay }
    val sleepTasks = entries.filter { it.day == today.toEpochDay() && it.block == TaskSleep }
    val page = if (colorful) Cream else Color.White
    when (phase) {
        PhaseSleep -> SleepStage(
            colorful = colorful,
            page = page,
            onFinish = onFinishSecond,
            onSleep = { sleepOpen = true },
            onPlan = { planOpen = true },
            onToggleLook = onToggleLook,
            modifier = modifier
        )
        PhaseDay -> DayStage(
            date = today.monthDayLabel(),
            tasks = dayTasks,
            colorful = colorful,
            page = page,
            onFinish = onFinishDay,
            onRoutine = { routineOpen = true },
            onToggle = onToggleTask,
            onAdd = { onAddTask(today, TaskDay, it) },
            onToggleLook = onToggleLook,
            modifier = modifier
        )
        else -> StartDayButton(
            colorful = colorful,
            onStart = onStart,
            onToggleLook = onToggleLook,
            modifier = modifier
        )
    }
    if (routineOpen) {
        RoutineSheet(
            morning = morning,
            colorful = colorful,
            onDismiss = { routineOpen = false },
            onSave = { items ->
                onSaveMorning(items, morning.morningMinute, morning.timerMinutes)
                routineOpen = false
            }
        )
    }
    if (sleepOpen) {
        TaskSheet(
            title = "Перед сном",
            tasks = sleepTasks,
            colorful = colorful,
            accent = if (colorful) PurpleCard else MagentaWash,
            onDismiss = { sleepOpen = false },
            onToggle = onToggleTask,
            onAdd = { onAddTask(today, TaskSleep, it) },
            onDelete = onDeleteTask
        )
    }
    if (planOpen) {
        PlanSheet(
            tomorrow = tomorrow,
            entries = entries,
            morning = morning,
            colorful = colorful,
            onDismiss = { planOpen = false },
            onSaveMorning = { items ->
                onSaveMorning(items, morning.morningMinute, morning.timerMinutes)
            },
            onAddTask = onAddTask,
            onDeleteTask = onDeleteTask
        )
    }
}

@Composable
private fun StartDayButton(
    colorful: Boolean,
    onStart: () -> Unit,
    onToggleLook: () -> Unit,
    modifier: Modifier = Modifier
) {
    val face = if (colorful) Green else Magenta
    val lip = if (colorful) GreenLip else MagentaLip
    val view = LocalView.current
    var held by remember { mutableStateOf(false) }
    val drop by animateDpAsState(
        targetValue = if (held) LipHeight else 0.dp,
        animationSpec = tween(durationMillis = 70),
        label = "start-press"
    )
    Box(modifier.fillMaxSize().background(lip)) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(bottom = LipHeight)
                .offset(y = drop)
                .background(face)
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                held = true
                                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                try {
                                    DayClick.play()
                                } catch (_: IllegalStateException) {
                                }
                                val releasedInside = tryAwaitRelease()
                                held = false
                                if (releasedInside) onStart()
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Начать день",
                    color = Color.White,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.6).sp
                )
            }
            TextButton(onClick = onToggleLook, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Другой вид", color = Color.White.copy(alpha = 0.9f))
            }
        }
    }
}

@Composable
private fun DayStage(
    date: String,
    tasks: List<CalendarEntry>,
    colorful: Boolean,
    page: Color,
    onFinish: () -> Unit,
    onRoutine: () -> Unit,
    onToggle: (Long, Boolean) -> Unit,
    onAdd: (String) -> Unit,
    onToggleLook: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .fillMaxSize()
            .background(page)
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 16.dp)
    ) {
        TopLine(action = "Завершить день", trailing = date, onAction = onFinish)
        Spacer(Modifier.height(18.dp))
        BigRow(
            title = "Рутина",
            background = if (colorful) Green else MagentaWash,
            ink = if (colorful) Color.White else CardInk,
            onClick = onRoutine
        )
        tasks.forEachIndexed { index, task ->
            TaskRow(
                text = task.text,
                checked = task.done,
                colorful = colorful,
                color = taskColors[index % taskColors.size],
                onToggle = { onToggle(task.id, !task.done) }
            )
        }
        Spacer(Modifier.height(16.dp))
        AddField(onAdd)
        LookSwitch(onToggleLook)
    }
}

@Composable
private fun SleepStage(
    colorful: Boolean,
    page: Color,
    onFinish: () -> Unit,
    onSleep: () -> Unit,
    onPlan: () -> Unit,
    onToggleLook: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .fillMaxSize()
            .background(page)
            .padding(horizontal = 20.dp)
            .padding(bottom = 16.dp)
    ) {
        TopLine(action = "Завершить второй этап", trailing = "", onAction = onFinish)
        Spacer(Modifier.height(28.dp))
        BigRow(
            title = "Перед сном",
            background = if (colorful) PurpleCard else MagentaWash,
            ink = if (colorful) Color.White else CardInk,
            onClick = onSleep
        )
        Spacer(Modifier.weight(1f))
        PressButton(
            text = "Запланировать",
            face = if (colorful) Green else Magenta,
            lip = if (colorful) GreenLip else MagentaLip,
            onClick = onPlan
        )
        LookSwitch(onToggleLook)
    }
}

@Composable
private fun TopLine(action: String, trailing: String, onAction: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        TextButton(onClick = onAction) {
            Text(action, color = MutedInk, fontSize = 15.sp)
        }
        if (trailing.isNotEmpty()) {
            Text(trailing, style = MaterialTheme.typography.titleMedium, color = CardInk)
        }
    }
}

@Composable
private fun BigRow(title: String, background: Color, ink: Color, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(76.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(background)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = ink, fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Text("›", color = ink, fontSize = 32.sp)
    }
}

@Composable
private fun TaskRow(
    text: String,
    checked: Boolean,
    colorful: Boolean,
    color: Color,
    onToggle: () -> Unit
) {
    val background = if (colorful) color else Color.Transparent
    val ink = if (colorful) Color.White else CardInk
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(background)
            .clickable(onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(28.dp)
                .border(2.dp, if (colorful) Color.White else Color(0xFFD9D3CB), CircleShape)
                .background(if (checked && !colorful) Magenta else Color.Transparent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (checked) Text("✓", color = if (colorful) Color.White else Color.White, fontSize = 14.sp)
        }
        Spacer(Modifier.size(12.dp))
        Text(
            text = text,
            color = if (checked && !colorful) MutedInk else ink,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None
        )
    }
}

@Composable
private fun AddField(onAdd: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    val colors = calorieFieldColors()
    OutlinedTextField(
        value = text,
        onValueChange = { text = it.take(400) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Задание") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = {
            val clean = text.trim()
            if (clean.isEmpty()) return@KeyboardActions
            onAdd(clean)
            text = ""
        }),
        shape = RoundedCornerShape(16.dp),
        colors = colors
    )
    TextButton(
        onClick = {
            val clean = text.trim()
            if (clean.isEmpty()) return@TextButton
            onAdd(clean)
            text = ""
        },
        enabled = text.isNotBlank()
    ) { Text("Добавить") }
}

@Composable
private fun LookSwitch(onToggleLook: () -> Unit) {
    TextButton(onClick = onToggleLook, modifier = Modifier.fillMaxWidth()) {
        Text("Другой вид", color = MutedInk, textAlign = TextAlign.Center)
    }
}

@Composable
private fun PressButton(text: String, face: Color, lip: Color, onClick: () -> Unit) {
    val view = LocalView.current
    var held by remember { mutableStateOf(false) }
    val drop by animateDpAsState(if (held) 6.dp else 0.dp, tween(70), label = "plan-press")
    Box(
        Modifier
            .fillMaxWidth()
            .height(68.dp)
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    held = true
                    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    try {
                        DayClick.play()
                    } catch (_: IllegalStateException) {
                    }
                    val inside = tryAwaitRelease()
                    held = false
                    if (inside) onClick()
                })
            }
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(60.dp)
                .align(Alignment.BottomCenter)
                .clip(RoundedCornerShape(18.dp))
                .background(lip)
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(60.dp)
                .offset(y = drop)
                .clip(RoundedCornerShape(18.dp))
                .background(face),
            contentAlignment = Alignment.Center
        ) {
            Text(text, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun RoutineSheet(
    morning: MorningPlan,
    colorful: Boolean,
    onDismiss: () -> Unit,
    onSave: (List<RitualItem>) -> Unit
) {
    var rows by remember { mutableStateOf(morning.items.ifEmpty { listOf(RitualItem(0, "")) }) }
    FullScreenAddSheet(onDismiss = onDismiss) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
        ) {
            Text("Рутина", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = if (colorful) Green else CardInk)
            Spacer(Modifier.height(8.dp))
            Text(
                "Один список на каждый день.",
                color = MutedInk,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(16.dp))
            rows.forEachIndexed { index, item ->
                EditorRow(
                    value = item.text,
                    colorful = colorful,
                    accent = if (colorful) Green else Color.White,
                    onChange = { typed ->
                        rows = rows.mapIndexed { row, current ->
                            if (row == index) current.copy(text = typed.take(200)) else current
                        }
                    },
                    onDelete = { rows = rows.filterIndexed { row, _ -> row != index } }
                )
            }
            TextButton(onClick = { rows = rows + RitualItem(0, "") }) { Text("Добавить") }
            Spacer(Modifier.height(12.dp))
            PressButton(
                text = "Сохранить",
                face = if (colorful) Green else Magenta,
                lip = if (colorful) GreenLip else MagentaLip,
                onClick = { onSave(rows) }
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun TaskSheet(
    title: String,
    tasks: List<CalendarEntry>,
    colorful: Boolean,
    accent: Color,
    onDismiss: () -> Unit,
    onToggle: (Long, Boolean) -> Unit,
    onAdd: (String) -> Unit,
    onDelete: (Long) -> Unit
) {
    FullScreenAddSheet(onDismiss = onDismiss) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
        ) {
            Text(title, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = if (colorful) accent else CardInk)
            Spacer(Modifier.height(12.dp))
            tasks.forEachIndexed { index, task ->
                TaskRow(
                    text = task.text,
                    checked = task.done,
                    colorful = colorful,
                    color = if (colorful) accent else taskColors[index % taskColors.size],
                    onToggle = { onToggle(task.id, !task.done) }
                )
            }
            Spacer(Modifier.height(12.dp))
            AddField(onAdd)
            tasks.forEach { task ->
                TextButton(onClick = { onDelete(task.id) }) { Text("Удалить «${task.text}»", color = MutedInk) }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun PlanSheet(
    tomorrow: LocalDate,
    entries: List<CalendarEntry>,
    morning: MorningPlan,
    colorful: Boolean,
    onDismiss: () -> Unit,
    onSaveMorning: (List<RitualItem>) -> Unit,
    onAddTask: (LocalDate, Int, String) -> Unit,
    onDeleteTask: (Long) -> Unit
) {
    val dayTasks = entries.filter { it.day == tomorrow.toEpochDay() && it.block == TaskDay }
    val sleepTasks = entries.filter { it.day == tomorrow.toEpochDay() && it.block == TaskSleep }
    var routine by remember { mutableStateOf(morning.items.ifEmpty { listOf(RitualItem(0, "")) }) }
    FullScreenAddSheet(onDismiss = {
        onSaveMorning(routine)
        onDismiss()
    }) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
        ) {
            Text("Завтра", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = CardInk)
            Text(tomorrow.monthDayLabel(), color = MutedInk, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(16.dp))
            SectionTitle("День", if (colorful) BlueCard else CardInk)
            dayTasks.forEach { task ->
                PlanTask(task.text, colorful, BlueCard, { onDeleteTask(task.id) })
            }
            AddField { onAddTask(tomorrow, TaskDay, it) }
            Spacer(Modifier.height(12.dp))
            SectionTitle("Перед сном", if (colorful) PurpleCard else CardInk)
            sleepTasks.forEach { task ->
                PlanTask(task.text, colorful, PurpleCard, { onDeleteTask(task.id) })
            }
            AddField { onAddTask(tomorrow, TaskSleep, it) }
            Spacer(Modifier.height(12.dp))
            SectionTitle("Рутина", if (colorful) Green else CardInk)
            routine.forEachIndexed { index, item ->
                EditorRow(
                    value = item.text,
                    colorful = colorful,
                    accent = if (colorful) Green else Color.White,
                    onChange = { typed ->
                        routine = routine.mapIndexed { row, current ->
                            if (row == index) current.copy(text = typed.take(200)) else current
                        }
                    },
                    onDelete = { routine = routine.filterIndexed { row, _ -> row != index } }
                )
            }
            TextButton(onClick = { routine = routine + RitualItem(0, "") }) { Text("Добавить пункт рутины") }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String, color: Color) {
    Text(text, color = color, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun PlanTask(text: String, colorful: Boolean, color: Color, onDelete: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (colorful) color else MagentaWash)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text,
            modifier = Modifier.weight(1f),
            color = if (colorful) Color.White else CardInk,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium
        )
        Text("×", color = if (colorful) Color.White else MutedInk, fontSize = 22.sp, modifier = Modifier.clickable(onClick = onDelete))
    }
}

@Composable
private fun EditorRow(
    value: String,
    colorful: Boolean,
    accent: Color,
    onChange: (String) -> Unit,
    onDelete: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.weight(1f),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = calorieFieldColors()
        )
        TextButton(onClick = onDelete) { Text("×", color = if (colorful) accent else MutedInk, fontSize = 22.sp) }
    }
}
