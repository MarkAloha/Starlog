package com.example.caloriecounting.ui

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.caloriecounting.data.CalendarEntry
import com.example.caloriecounting.data.EveningHour
import com.example.caloriecounting.data.MorningPlan
import com.example.caloriecounting.data.PhaseDay
import com.example.caloriecounting.data.PhaseHold
import com.example.caloriecounting.data.PhaseSleep
import com.example.caloriecounting.data.RitualItem
import com.example.caloriecounting.data.TaskDay
import com.example.caloriecounting.data.TaskDeleted
import com.example.caloriecounting.data.TaskKept
import com.example.caloriecounting.data.TaskLive
import com.example.caloriecounting.data.TaskSleep
import com.example.caloriecounting.data.formatRemaining
import com.example.caloriecounting.data.routineChecks
import com.example.caloriecounting.data.routineComplete
import com.example.caloriecounting.data.WorkoutType
import com.example.caloriecounting.data.inputLabels
import com.example.caloriecounting.data.stageDay
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.delay

private val Magenta = Color(0xFFEE3A92)
private val MagentaLip = Color(0xFFC21862)
private val Black = Color(0xFF000000)
private val ButtonFace = Color(0xFF2A2A2A)
private val BlockWall = 8.dp
private val BlockPress = 6.dp
private val ButtonWall = 4.dp
private val ButtonPress = 3.dp
private val FaceShape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
private val WallShape = RoundedCornerShape(
    topStart = 18.dp,
    topEnd = 18.dp,
    bottomStart = BlockWall,
    bottomEnd = BlockWall
)
private val ButtonWallShape = RoundedCornerShape(
    topStart = 18.dp,
    topEnd = 18.dp,
    bottomStart = ButtonWall,
    bottomEnd = ButtonWall
)
private val Ink = Color(0xFFF4F4F4)
private val Muted = Color(0xFFA0A0A0)
private val DeleteRed = Color(0xFFFF3B30)
private val DoneGreen = Color(0xFF61FF05)
private val RoutineBlue = Color(0xFF3D8BFF)
private val Silver = Color(0xFFC8CCD0)
private val ArrowGray = Color(0xFF6A6A6A)
private val LipHeight = 22.dp

@Composable
fun DayScreen(
    entries: List<CalendarEntry>,
    morning: MorningPlan,
    phase: String,
    onStart: () -> Unit,
    onFinishDay: () -> Unit,
    onFinishSecond: () -> Unit,
    onRestartDay: () -> Unit = {},
    onSync: (LocalDateTime) -> Unit,
    onToggleRoutine: () -> Unit,
    onToggleRitual: (Long) -> Unit = {},
    onSaveMorning: (List<RitualItem>, Int, Int) -> Unit,
    onAddTask: (LocalDate, Int, String, String, TaskSport) -> Unit,
    onPlaceTask: (Long, LocalDate, Int) -> Unit,
    onToggleTask: (Long, Boolean) -> Unit,
    onUpdateTask: (CalendarEntry, String, String, TaskSport) -> Unit,
    onCommentTask: (Long, String) -> Unit,
    reportDay: LocalDate? = null,
    onDismissReport: () -> Unit = {},
    onDeleteTask: (Long) -> Unit,
    onRemoveTask: (Long) -> Unit = {},
    bodyKg: Double = 70.0,
    workoutTypes: List<WorkoutType> = emptyList(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    var routineOpen by remember { mutableStateOf(false) }
    var planOpen by remember { mutableStateOf(false) }
    var tomorrowBlock by remember { mutableStateOf<Int?>(null) }
    var adding by remember { mutableStateOf<((String, String, TaskSport) -> Unit)?>(null) }
    val activities = remember(workoutTypes) { taskActivities(workoutTypes) }
    var addingPlace by remember { mutableStateOf<Pair<LocalDate, Int>?>(null) }
    var picking by remember { mutableStateOf(false) }
    var reading by remember { mutableStateOf<CalendarEntry?>(null) }
    var readingFromAll by remember { mutableStateOf(false) }
    var placedNow by remember { mutableStateOf<CalendarEntry?>(null) }
    var commenting by remember { mutableStateOf<CalendarEntry?>(null) }
    LaunchedEffect(Unit) {
        DayClick.load(context)
        while (true) {
            now = LocalDateTime.now()
            onSync(now)
            delay(1000)
        }
    }
    val today = stageDay(now)
    val tomorrow = today.plusDays(1)
    LaunchedEffect(entries, placedNow?.id, placedNow?.day, placedNow?.block) {
        val extra = placedNow ?: return@LaunchedEffect
        if (entries.any { it.id == extra.id && it.day == extra.day && it.block == extra.block && it.state == TaskLive }) {
            placedNow = null
        }
    }
    fun listed(day: LocalDate, block: Int): List<CalendarEntry> {
        val tasks = entries.filter { it.day == day.toEpochDay() && it.block == block && it.state == TaskLive }
        val extra = placedNow ?: return tasks
        if (extra.day != day.toEpochDay() || extra.block != block) return tasks
        if (tasks.any { it.id == extra.id }) return tasks
        return tasks + extra
    }
    Box(modifier) {
    val dayTasks = listed(today, TaskDay)
    val sleepTasks = listed(today, TaskSleep)
    val routineDay = today.toEpochDay()
    val routineChecked = routineChecks(morning.checkDay, morning.checkedIds, routineDay)
    val routineDone = routineComplete(morning.items, morning.checkDay, morning.checkedIds, routineDay)
    val routineItems = morning.items.filter { it.text.isNotBlank() }
    fun openTask(task: CalendarEntry) {
        readingFromAll = false
        reading = task
    }
    fun toggleTask(id: Long, done: Boolean) {
        val task = entries.firstOrNull { it.id == id }
        if (done && task != null && !taskSportReady(task.sport(), workoutTypes, bodyKg)) {
            openTask(task)
        } else {
            onToggleTask(id, done)
        }
    }
    when (phase) {
        PhaseSleep -> StagePage(
            action = "Завершить",
            date = today.monthDayLabel(),
            timer = stageRemaining(now, 7),
            stage = "2 этап",
            onAction = onFinishSecond,
            onRestart = onRestartDay,
            tasks = sleepTasks,
            onToggle = ::toggleTask,
            onOpen = { openTask(it) },
            onAdd = {
                adding = { title, detail, sport -> onAddTask(today, TaskSleep, title, detail, sport) }
                addingPlace = today to TaskSleep
            },
            plan = { planOpen = true },
            routineItems = routineItems,
            routineChecked = routineChecked,
            routineDone = routineDone,
            onRoutineCheck = onToggleRoutine,
            onRoutineItem = onToggleRitual,
            onRoutine = { routineOpen = true },
            workoutTypes = workoutTypes,
            modifier = Modifier.fillMaxSize()
        )
        PhaseDay -> StagePage(
            action = "Завершить",
            date = today.monthDayLabel(),
            timer = stageRemaining(now, EveningHour),
            stage = "1 этап",
            onAction = onFinishDay,
            routineItems = routineItems,
            routineChecked = routineChecked,
            routineDone = routineDone,
            onRoutineCheck = onToggleRoutine,
            onRoutineItem = onToggleRitual,
            onRoutine = { routineOpen = true },
            tasks = dayTasks,
            onToggle = ::toggleTask,
            onOpen = { openTask(it) },
            onAdd = {
                adding = { title, detail, sport -> onAddTask(today, TaskDay, title, detail, sport) }
                addingPlace = today to TaskDay
            },
            plan = { planOpen = true },
            workoutTypes = workoutTypes,
            modifier = Modifier.fillMaxSize()
        )
        PhaseHold -> HoldPage(
            timer = stageRemaining(now, 7),
            onRestart = onRestartDay,
            onAdd = {
                adding = { title, detail, sport -> onAddTask(tomorrow, TaskDay, title, detail, sport) }
                addingPlace = tomorrow to TaskDay
            },
            onPlan = { planOpen = true }
        )
        else -> StartDayButton(onStart = onStart, modifier = Modifier.fillMaxSize())
    }
    if (planOpen) {
        PlanMenu(
            day = tomorrow,
            onDismiss = { planOpen = false },
            onRoutine = { routineOpen = true },
            onDay = { tomorrowBlock = TaskDay },
            onSleep = { tomorrowBlock = TaskSleep }
        )
    }
    if (routineOpen) {
        RoutineSheet(
            morning = morning,
            bodyKg = bodyKg,
            onDismiss = { routineOpen = false },
            onSave = { items ->
                onSaveMorning(items, morning.morningMinute, morning.timerMinutes)
                routineOpen = false
            }
        )
    }
    val block = tomorrowBlock
    if (block != null) {
        val planned = listed(tomorrow, block)
        PlanTasksSheet(
            title = if (block == TaskDay) "Первый этап" else "Второй этап",
            tasks = planned,
            onDismiss = { tomorrowBlock = null },
            onAdd = {
                adding = { title, detail, sport -> onAddTask(tomorrow, block, title, detail, sport) }
                addingPlace = tomorrow to block
            },
            onToggle = ::toggleTask,
            onOpen = { openTask(it) },
            workoutTypes = workoutTypes
        )
    }
    adding?.let { save ->
        NewTaskSheet(
            onDismiss = {
                adding = null
                addingPlace = null
                picking = false
            },
            onAdd = { title, detail, sport ->
                save(title, detail, sport)
                adding = null
                addingPlace = null
                picking = false
            },
            onBacklog = addingPlace?.let { { picking = true } },
            activities = activities,
            workoutTypes = workoutTypes,
            bodyKg = bodyKg
        )
    }
    val place = addingPlace
    if (picking && place != null) {
        AllTasksSheet(
            tasks = entries,
            onDismiss = {
                picking = false
                adding = null
                addingPlace = null
            },
            currentDay = place.first.toEpochDay(),
            currentBlock = place.second,
            onPlace = { task ->
                placedNow = task.copy(
                    day = place.first.toEpochDay(),
                    block = place.second,
                    done = false,
                    state = TaskLive
                )
                onPlaceTask(task.id, place.first, place.second)
                picking = false
                adding = null
                addingPlace = null
            },
            onOpen = {
                readingFromAll = true
                reading = it
            },
            workoutTypes = workoutTypes
        )
    }
    reading?.let { task ->
        TaskEditorSheet(
            task = task,
            deleteLabel = if (readingFromAll) "Удалить" else "Удалить из списка",
            onDismiss = {
                reading = null
                readingFromAll = false
            },
            onSave = { title, detail, sport ->
                onUpdateTask(task, title, detail, sport)
                reading = null
                readingFromAll = false
            },
            onDelete = {
                if (readingFromAll) onRemoveTask(task.id) else onDeleteTask(task.id)
                reading = null
                readingFromAll = false
            },
            activities = activities,
            workoutTypes = workoutTypes,
            bodyKg = bodyKg
        )
    }
    val shownReport = reportDay
    if (shownReport != null) {
        val epoch = shownReport.toEpochDay()
        val reportTasks = entries
            .filter { it.state != TaskDeleted && (it.day == epoch || it.postponed == epoch) }
            .sortedWith(compareBy({ it.origin }, { it.id }))
        DayReport(
            day = shownReport,
            tasks = reportTasks,
            workoutTypes = workoutTypes,
            onTask = { commenting = it },
            onClose = {
                commenting = null
                onDismissReport()
            }
        )
    }
    commenting?.let { task ->
        CommentSheet(
            task = task,
            onDismiss = { commenting = null },
            onSave = { comment ->
                onCommentTask(task.id, comment)
                commenting = null
            }
        )
    }
    }
}

private fun settled(tasks: List<CalendarEntry>): List<CalendarEntry> =
    tasks.sortedWith(
        compareBy<CalendarEntry> { it.done || it.state == TaskKept }
            .thenByDescending { if (it.done || it.state == TaskKept) it.doneAt else 0L }
            .thenBy { it.id }
    )

private fun stageRemaining(now: LocalDateTime, untilHour: Int): String {
    var end = now.toLocalDate().atTime(untilHour, 0)
    if (!end.isAfter(now)) end = end.plusDays(1)
    return formatRemaining(Duration.between(now, end).toMillis())
}

@Composable
private fun StartDayButton(
    onStart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    var held by remember { mutableStateOf(false) }
    val drop by animateDpAsState(if (held) LipHeight else 0.dp, tween(70), label = "start-press")
    Box(modifier.fillMaxSize().background(MagentaLip)) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(bottom = LipHeight)
                .offset(y = drop)
                .background(Magenta)
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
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
                            if (inside) onStart()
                        })
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("Начать день", color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun HoldPage(
    timer: String,
    onRestart: () -> Unit,
    onAdd: () -> Unit,
    onPlan: () -> Unit
) {
    Column(Modifier.fillMaxSize().background(Black)) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ButtonFace)
                    .clickable(onClick = onRestart),
                contentAlignment = Alignment.Center
            ) {
                Text("+", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(timer, color = Ink, fontSize = 32.sp, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 12.dp)) {
            PressButton("Добавить", sound = false, color = ButtonFace, lip = 4.dp, lipColor = Silver, onClick = onAdd)
            Spacer(Modifier.height(12.dp))
            PressButton("Запланировать", sound = false, color = ButtonFace, lip = 4.dp, onClick = onPlan)
        }
    }
}

@Composable
private fun StagePage(
    action: String,
    date: String,
    timer: String,
    stage: String,
    onAction: () -> Unit,
    tasks: List<CalendarEntry>,
    onToggle: (Long, Boolean) -> Unit,
    onOpen: (CalendarEntry) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
    onRestart: (() -> Unit)? = null,
    routineItems: List<RitualItem> = emptyList(),
    routineChecked: Set<Long> = emptySet(),
    routineDone: Boolean = false,
    onRoutineCheck: () -> Unit = {},
    onRoutineItem: (Long) -> Unit = {},
    onRoutine: () -> Unit = {},
    plan: (() -> Unit)? = null,
    workoutTypes: List<WorkoutType> = emptyList()
) {
    Column(modifier.fillMaxSize().background(Black)) {
        LazyColumn(
            Modifier
                .weight(1f)
                .imePadding(),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = action,
                                modifier = Modifier.clickable(onClick = onAction),
                                color = Muted,
                                fontSize = 13.sp,
                                maxLines = 2
                            )
                            if (onRestart != null) {
                                Spacer(Modifier.size(8.dp))
                                Box(
                                    Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(ButtonFace)
                                        .clickable(onClick = onRestart),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("+", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = timer,
                            color = Ink,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stage,
                            color = Muted,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                        val routineReady = routineItems.isEmpty() || routineDone
                        val closed = routineReady && tasks.isNotEmpty() && tasks.all { it.done }
                        Text(date, color = if (closed) DoneGreen else Ink, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
            if (routineItems.isNotEmpty()) {
                item {
                    RoutineBlock(
                        items = routineItems,
                        checked = routineChecked,
                        done = routineDone,
                        onToggleItem = onRoutineItem,
                        onToggleRoutine = onRoutineCheck,
                        onOpen = onRoutine
                    )
                }
            }
            items(settled(tasks), key = { it.id }) { task ->
                Box(Modifier.animateItem()) {
                    SameRow(
                        task.text,
                        task.done,
                        { onToggle(task.id, !task.done) },
                        { onOpen(task) },
                        activity = taskActivity(task.activity, workoutTypes)
                    )
                }
            }
        }
        Column(Modifier.padding(bottom = 12.dp)) {
            if (plan != null) {
                PressButton("Добавить", sound = false, color = ButtonFace, lip = 4.dp, lipColor = Silver, onClick = onAdd)
                Spacer(Modifier.height(12.dp))
                PressButton("Запланировать", sound = false, color = ButtonFace, lip = 4.dp, onClick = plan)
            } else {
                PressButton("Добавить", sound = false, color = ButtonFace, lip = 4.dp, lipColor = Silver, onClick = onAdd)
            }
        }
    }
}

@Composable
private fun RoutineBlock(
    items: List<RitualItem>,
    checked: Set<Long>,
    done: Boolean,
    onToggleItem: (Long) -> Unit,
    onToggleRoutine: () -> Unit,
    onOpen: () -> Unit
) {
    var merged by remember { mutableStateOf(done) }
    LaunchedEffect(done) {
        if (done) {
            if (!merged) delay(320)
            merged = true
        } else {
            merged = false
        }
    }
    AnimatedVisibility(
        visible = !merged,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        Column {
            items.forEach { item ->
                SameRow(
                    title = item.text,
                    done = item.id in checked,
                    onCheck = { onToggleItem(item.id) },
                    onOpen = onOpen,
                    grayDone = false
                )
            }
        }
    }
    AnimatedVisibility(
        visible = merged,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        SameRow("Рутина", true, onToggleRoutine, onOpen, grayDone = false)
    }
}

@Composable
private fun SameRow(
    title: String,
    done: Boolean,
    onCheck: () -> Unit,
    onOpen: () -> Unit,
    badge: String? = null,
    badgeColor: Color = DeleteRed,
    note: String? = null,
    checkEnabled: Boolean = true,
    showArrow: Boolean = false,
    grayDone: Boolean = true,
    activity: TaskActivity? = null,
    tapOpens: Boolean = false
) {
    val context = LocalContext.current
    if (!showArrow) {
        val view = LocalView.current
        val check by rememberUpdatedState(onCheck)
        val open by rememberUpdatedState(onOpen)
        val enabled by rememberUpdatedState(checkEnabled)
        val opensOnTap by rememberUpdatedState(tapOpens)
        var held by remember { mutableStateOf(false) }
        val drop by animateDpAsState(if (held) BlockPress else 0.dp, tween(70), label = "task-press")
        Box(
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .padding(bottom = BlockWall)
                .pointerInput(Unit) {
                    var opened = false
                    detectTapGestures(
                        onLongPress = {
                            opened = true
                            open()
                        },
                        onPress = {
                            opened = false
                            held = true
                            try {
                                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                val inside = tryAwaitRelease()
                                if (inside && !opened && opensOnTap) {
                                    open()
                                } else if (inside && !opened && enabled) {
                                    TaskBuzz.play(context)
                                    check()
                                }
                            } finally {
                                held = false
                            }
                        }
                    )
                }
        ) {
            Box(
                Modifier
                    .matchParentSize()
                    .offset(y = BlockWall)
                    .clip(WallShape)
                    .background(if (done) DoneGreen else Silver)
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .offset(y = drop)
                    .clip(FaceShape)
                    .background(ButtonFace)
            ) {
                if (activity != null) {
                    Box(
                        Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 10.dp)
                            .size(width = 4.dp, height = 22.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(activity.color)
                    )
                }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = title,
                        color = Ink,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (badge != null) {
                        Text(
                            badge,
                            color = badgeColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                    if (!note.isNullOrBlank()) {
                        Text(
                            note,
                            color = Muted,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                        )
                    }
                }
            }
        }
        return
    }
    val press = Modifier.clickable(enabled = checkEnabled, onClick = {
        TaskBuzz.play(context)
        onCheck()
    })
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .padding(bottom = BlockWall)
    ) {
        Box(
            Modifier
                .matchParentSize()
                .offset(y = BlockWall)
                .clip(WallShape)
                .background(if (done) DoneGreen else Silver)
        )
        Box(
            Modifier
                .fillMaxWidth()
                .clip(FaceShape)
                .background(ButtonFace)
                .then(press)
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
        if (activity != null) {
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 10.dp)
                    .size(width = 4.dp, height = 22.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(activity.color)
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = if (showArrow) 48.dp else 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                color = if (done && grayDone) Muted else Ink,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            if (badge != null) {
                Text(
                    badge,
                    color = badgeColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
            if (!note.isNullOrBlank()) {
                Text(
                    note,
                    color = Muted,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                )
            }
        }
        if (showArrow) Box(
            Modifier
                .align(Alignment.CenterEnd)
                .clickable(onClick = onOpen)
                .padding(horizontal = 14.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("›", color = ArrowGray, fontSize = 22.sp, fontWeight = FontWeight.Medium)
        }
        }
    }
}

@Composable
private fun DayReport(
    day: LocalDate,
    tasks: List<CalendarEntry>,
    onTask: (CalendarEntry) -> Unit,
    onClose: () -> Unit,
    workoutTypes: List<WorkoutType> = emptyList()
) {
    val epoch = day.toEpochDay()
    val done = tasks.count { (it.postponed != epoch || it.day == epoch) && (it.done || it.state == TaskKept) }
    BackHandler(onBack = onClose)
    Column(Modifier.fillMaxSize().background(Black)) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                day.fullDateLabel(),
                modifier = Modifier.fillMaxWidth().padding(top = 28.dp, start = 20.dp, end = 20.dp),
                color = Ink,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                "Выполнили $done из ${tasks.size}",
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp, start = 20.dp, end = 20.dp),
                color = Ink,
                fontSize = 18.sp,
                textAlign = TextAlign.Center
            )
            settled(tasks).forEach { task ->
                val moved = task.postponed == epoch && task.day != epoch
                SameRow(
                    title = task.text,
                    done = !moved && (task.done || task.state == TaskKept),
                    onCheck = { onTask(task) },
                    onOpen = { onTask(task) },
                    badge = if (moved) "перенесено" else null,
                    badgeColor = Muted,
                    activity = taskActivity(task.activity, workoutTypes),
                    note = task.comment.takeIf { it.isNotBlank() },
                    showArrow = false
                )
            }
            Spacer(Modifier.height(16.dp))
        }
        Box(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
            PressButton("Готово", sound = false, color = ButtonFace, lip = 4.dp, lipColor = Silver, onClick = onClose)
        }
    }
}

@Composable
private fun CommentSheet(
    task: CalendarEntry,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var comment by remember(task.id) { mutableStateOf(task.comment) }
    val colors = darkFields()
    FullScreenAddSheet(onDismiss = onDismiss, color = Black) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Black)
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
                    "Комментарий",
                    modifier = Modifier.fillMaxWidth(),
                    color = Ink,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    task.text,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
                    color = Muted,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center
                )
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it.take(400) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Комментарий") },
                    shape = RoundedCornerShape(16.dp),
                    colors = colors
                )
            }
            Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
                ShadowButton("Сохранить") { onSave(comment) }
            }
        }
    }
}

@Composable
private fun ShadowButton(
    text: String,
    wall: Color = Silver,
    gap: Dp = 6.dp,
    onClick: () -> Unit
) {
    val view = LocalView.current
    val click by rememberUpdatedState(onClick)
    var held by remember { mutableStateOf(false) }
    val drop by animateDpAsState(if (held) ButtonPress else 0.dp, tween(70), label = "block-press")
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = gap)
            .padding(bottom = ButtonWall)
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    held = true
                    try {
                        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                        val inside = tryAwaitRelease()
                        if (inside) click()
                    } finally {
                        held = false
                    }
                })
            }
    ) {
        Box(
            Modifier
                .matchParentSize()
                .offset(y = ButtonWall)
                .clip(ButtonWallShape)
                .background(wall)
        )
        Box(
            Modifier
                .fillMaxWidth()
                .offset(y = drop)
                .clip(FaceShape)
                .background(ButtonFace)
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = Ink,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun TaskEditorSheet(
    task: CalendarEntry,
    deleteLabel: String,
    onDismiss: () -> Unit,
    onSave: (String, String, TaskSport) -> Unit,
    onDelete: () -> Unit,
    activities: List<TaskActivity> = emptyList(),
    workoutTypes: List<WorkoutType> = emptyList(),
    bodyKg: Double = 70.0
) {
    var title by remember(task.id) { mutableStateOf(task.text) }
    var detail by remember(task.id) { mutableStateOf(task.detail) }
    var describe by remember(task.id) { mutableStateOf(task.detail.isNotBlank()) }
    var activity by remember(task.id) { mutableStateOf(task.activity) }
    var minutes by remember(task.id) { mutableStateOf(task.activityMinutes.takeIf { it > 0 }?.toString().orEmpty()) }
    var calories by remember(task.id) { mutableStateOf(task.activityKcal.takeIf { it > 0 }?.toString().orEmpty()) }
    var amount by remember(task.id) { mutableStateOf(task.activityAmount.takeIf { it > 0 }?.toString().orEmpty()) }
    var sets by remember(task.id) { mutableStateOf(task.activitySets.takeIf { it > 0 }?.toString().orEmpty()) }
    var customValues by remember(task.id) { mutableStateOf(decodeActivityFields(task.activityFields)) }
    var sportError by remember(task.id) { mutableStateOf<String?>(null) }
    val colors = darkFields()
    FullScreenAddSheet(onDismiss = onDismiss, color = Black, instant = true) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Black)
                .imePadding()
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RectangleShape)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 16.dp)
            ) {
                Text(
                    "Задание",
                    modifier = Modifier.fillMaxWidth(),
                    color = Ink,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(400) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Заголовок") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = colors
                )
                if (describe) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = detail,
                        onValueChange = { detail = it.take(400) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Описание") },
                        shape = RoundedCornerShape(16.dp),
                        colors = colors
                    )
                }
                Spacer(Modifier.height(12.dp))
                ActivityPicker(activities, activity) { picked ->
                    activity = picked
                    sportError = null
                    customValues = emptyList()
                }
                TaskSportFields(
                    activity = activity,
                    workoutTypes = workoutTypes,
                    bodyKg = bodyKg,
                    minutes = minutes,
                    calories = calories,
                    amount = amount,
                    sets = sets,
                    customValues = customValues,
                    colors = colors,
                    onMinutes = { minutes = it; sportError = null },
                    onCalories = { calories = it; sportError = null },
                    onAmount = { amount = it; sportError = null },
                    onSets = { sets = it; sportError = null },
                    onCustom = { customValues = it; sportError = null }
                )
                if (sportError != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(sportError.orEmpty(), color = DeleteRed, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
                if (task.comment.isNotBlank()) {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "Комментарий",
                        modifier = Modifier.fillMaxWidth(),
                        color = Muted,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        task.comment,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        color = Ink,
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Black)
                    .padding(horizontal = 20.dp)
                    .padding(top = 20.dp, bottom = 12.dp)
            ) {
                if (!describe) {
                    PressButton("Добавить описание", sound = false, color = ButtonFace, lip = 4.dp) { describe = true }
                    Spacer(Modifier.height(12.dp))
                }
                PressButton("Сохранить", sound = false, color = ButtonFace, lip = 4.dp) {
                    if (title.trim().isEmpty()) return@PressButton
                    val sport = readTaskSport(activity, workoutTypes, minutes, calories, amount, sets, customValues)
                    if (!taskSportReady(sport, workoutTypes, bodyKg)) {
                        sportError = "Заполни поля"
                        return@PressButton
                    }
                    onSave(title, detail, sport)
                }
                TextButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                    Text(deleteLabel, color = DeleteRed, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SilverButton(text: String, arrow: Boolean = false, onClick: () -> Unit) {
    val view = LocalView.current
    val click by rememberUpdatedState(onClick)
    var held by remember { mutableStateOf(false) }
    val drop by animateDpAsState(if (held) ButtonPress else 0.dp, tween(70), label = "silver-press")
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .padding(bottom = ButtonWall)
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    held = true
                    try {
                        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                        val inside = tryAwaitRelease()
                        if (inside) click()
                    } finally {
                        held = false
                    }
                })
            }
    ) {
        Box(
            Modifier
                .matchParentSize()
                .offset(y = ButtonWall)
                .clip(ButtonWallShape)
                .background(Silver)
        )
        Box(
            Modifier
                .fillMaxWidth()
                .offset(y = drop)
                .clip(FaceShape)
                .background(ButtonFace)
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (arrow) 48.dp else 20.dp),
                color = Ink,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            if (arrow) {
                Text(
                    "›",
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 16.dp),
                    color = ArrowGray,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun NewTaskSheet(
    onDismiss: () -> Unit,
    onAdd: (String, String, TaskSport) -> Unit,
    onBacklog: (() -> Unit)? = null,
    activities: List<TaskActivity> = emptyList(),
    workoutTypes: List<WorkoutType> = emptyList(),
    bodyKg: Double = 70.0
) {
    var title by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf("") }
    var activity by remember { mutableStateOf("") }
    var minutes by remember { mutableStateOf("") }
    var calories by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var sets by remember { mutableStateOf("") }
    var customValues by remember { mutableStateOf(emptyList<String>()) }
    var sportError by remember { mutableStateOf<String?>(null) }
    val colors = darkFields()
    val density = LocalDensity.current
    val keyboardOpen = WindowInsets.ime.getBottom(density) > 0
    FullScreenAddSheet(onDismiss = onDismiss, color = Black) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Black)
                .imePadding()
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RectangleShape)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 16.dp)
            ) {
                Text(
                    "Новое задание",
                    modifier = Modifier.fillMaxWidth(),
                    color = Ink,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(400) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Заголовок") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = colors
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = detail,
                    onValueChange = { detail = it.take(400) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Описание") },
                    shape = RoundedCornerShape(16.dp),
                    colors = colors
                )
                Spacer(Modifier.height(12.dp))
                ActivityPicker(activities, activity) { picked ->
                    activity = picked
                    sportError = null
                    customValues = emptyList()
                }
                TaskSportFields(
                    activity = activity,
                    workoutTypes = workoutTypes,
                    bodyKg = bodyKg,
                    minutes = minutes,
                    calories = calories,
                    amount = amount,
                    sets = sets,
                    customValues = customValues,
                    colors = colors,
                    onMinutes = { minutes = it; sportError = null },
                    onCalories = { calories = it; sportError = null },
                    onAmount = { amount = it; sportError = null },
                    onSets = { sets = it; sportError = null },
                    onCustom = { customValues = it; sportError = null }
                )
                if (sportError != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(sportError.orEmpty(), color = DeleteRed, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Black)
                    .padding(horizontal = 20.dp)
                    .padding(top = 20.dp, bottom = if (keyboardOpen) 28.dp else 12.dp)
            ) {
                PressButton("Добавить", sound = false, color = ButtonFace, lip = 4.dp, lipColor = Silver) {
                    val clean = title.trim()
                    if (clean.isEmpty()) return@PressButton
                    val sport = readTaskSport(activity, workoutTypes, minutes, calories, amount, sets, customValues)
                    if (!taskSportReady(sport, workoutTypes, bodyKg)) {
                        sportError = "Заполни поля"
                        return@PressButton
                    }
                    onAdd(clean, detail.trim(), sport)
                }
                if (onBacklog != null && !keyboardOpen) {
                    Spacer(Modifier.height(12.dp))
                    ShadowButton("Все задания", onClick = onBacklog)
                }
            }
        }
    }
}

@Composable
private fun PressButton(
    text: String,
    sound: Boolean = true,
    color: Color = Color.White,
    lip: Dp = ButtonWall,
    lipColor: Color = Silver,
    onClick: () -> Unit
) {
    val view = LocalView.current
    var held by remember { mutableStateOf(false) }
    val wall = if (lip < ButtonWall) ButtonWall else lip
    val drop by animateDpAsState(if (held) ButtonPress else 0.dp, tween(70), label = "press")
    Box(
        Modifier
            .fillMaxWidth()
            .padding(bottom = wall)
            .pointerInput(sound) {
                detectTapGestures(onPress = {
                    held = true
                    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    if (sound) {
                        try {
                            DayClick.play()
                        } catch (_: IllegalStateException) {
                        }
                    }
                    val inside = tryAwaitRelease()
                    held = false
                    if (inside) onClick()
                })
            }
    ) {
        Box(
            Modifier
                .matchParentSize()
                .offset(y = wall)
                .clip(ButtonWallShape)
                .background(lipColor)
        )
        Box(
            Modifier
                .fillMaxWidth()
                .offset(y = drop)
                .clip(FaceShape)
                .background(color)
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text,
                color = if (color == Color.White) Black else Ink,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PlusButton(onClick: () -> Unit) {
    val view = LocalView.current
    val click by rememberUpdatedState(onClick)
    Box(
        Modifier
            .size(60.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(ButtonFace)
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    val inside = tryAwaitRelease()
                    if (inside) click()
                })
            },
        contentAlignment = Alignment.Center
    ) {
        Text("+", color = RoutineBlue, fontSize = 32.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun RoutineSheet(
    morning: MorningPlan,
    bodyKg: Double,
    onDismiss: () -> Unit,
    onSave: (List<RitualItem>) -> Unit
) {
    var rows by remember { mutableStateOf(morning.items) }
    var editing by remember { mutableStateOf<Int?>(null) }
    FullScreenAddSheet(onDismiss = onDismiss, color = Black) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Black)
                .imePadding()
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
            Text(
                "Рутина",
                modifier = Modifier.fillMaxWidth(),
                color = Ink,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Один список на каждый день. Укажите активность, выбрав задание.",
                modifier = Modifier.fillMaxWidth(),
                color = Muted,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            rows.forEachIndexed { index, item ->
                val picked = item.workout.isNotBlank()
                ShadowButton(
                    text = item.text.ifBlank { "Без названия" },
                    wall = if (picked) RoutineBlue else Silver,
                    gap = 8.dp
                ) { editing = index }
            }
            Spacer(Modifier.height(12.dp))
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 12.dp)
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                PlusButton {
                    val next = rows + RitualItem(0, "")
                    rows = next
                    editing = next.lastIndex
                }
            }
            Spacer(Modifier.height(12.dp))
            PressButton("Сохранить", sound = false, color = ButtonFace, lip = 4.dp) {
                onSave(rows.filter { it.text.isNotBlank() })
            }
        }
        }
    }
    val index = editing
    if (index != null && index in rows.indices) {
        RitualEditor(
            item = rows[index],
            bodyKg = bodyKg,
            onDismiss = {
                if (rows.getOrNull(index)?.text.isNullOrBlank()) {
                    rows = rows.filterIndexed { row, _ -> row != index }
                }
                editing = null
            },
            onChange = { next -> rows = rows.mapIndexed { row, current -> if (row == index) next else current } },
            onDelete = {
                rows = rows.filterIndexed { row, _ -> row != index }
                editing = null
            }
        )
    }
}

@Composable
private fun RitualEditor(
    item: RitualItem,
    bodyKg: Double,
    onDismiss: () -> Unit,
    onChange: (RitualItem) -> Unit,
    onDelete: () -> Unit
) {
    var title by remember(item) { mutableStateOf(item.text) }
    var detail by remember(item) { mutableStateOf(item.detail) }
    var draft by remember(item) { mutableStateOf(item) }
    var picking by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val colors = darkFields()
    val kind = WorkoutKind.entries.firstOrNull { it.key == draft.workout }
    FullScreenAddSheet(onDismiss = onDismiss, color = Black, instant = true) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Black)
                .imePadding()
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                Text(
                    "Задание",
                    modifier = Modifier.fillMaxWidth(),
                    color = Ink,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(200); error = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Заголовок") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = colors
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = detail,
                    onValueChange = { detail = it.take(400) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Описание") },
                    minLines = 2,
                    shape = RoundedCornerShape(16.dp),
                    colors = colors
                )
                Spacer(Modifier.height(16.dp))
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 12.dp)
            ) {
                if (error != null) {
                    Text(error.orEmpty(), color = DeleteRed)
                    Spacer(Modifier.height(8.dp))
                }
                SilverButton(kind?.title ?: "Выбрать активность") { picking = true }
                Spacer(Modifier.height(12.dp))
                PressButton("Сохранить", sound = false, color = ButtonFace, lip = 4.dp) {
                    if (title.isBlank()) {
                        error = "Впиши заголовок"
                    } else {
                        onChange(draft.copy(text = title.trim(), detail = detail.trim()))
                        onDismiss()
                    }
                }
                TextButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                    Text("Удалить", color = DeleteRed, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    if (picking) {
        RoutineWorkoutPicker(
            item = draft,
            bodyKg = bodyKg,
            onDismiss = { picking = false },
            onPick = { next ->
                draft = next
                picking = false
            }
        )
    }
}

@Composable
private fun RoutineWorkoutPicker(
    item: RitualItem,
    bodyKg: Double,
    onDismiss: () -> Unit,
    onPick: (RitualItem) -> Unit
) {
    var kind by remember(item) {
        mutableStateOf(
            WorkoutKind.entries.firstOrNull { it.key == item.workout } ?: WorkoutKind.entries.first()
        )
    }
    var minutes by remember(item) { mutableStateOf(item.minutes.takeIf { it > 0 }?.toString().orEmpty()) }
    var calories by remember(item) { mutableStateOf(item.kcal.takeIf { it > 0 }?.toString().orEmpty()) }
    var amount by remember(item) { mutableStateOf(item.amount.takeIf { it > 0 }?.toString().orEmpty()) }
    var sets by remember(item) { mutableStateOf(item.sets.takeIf { it > 0 }?.toString().orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }
    val colors = darkFields()
    val chosen = kind
    val preview = chosen?.let {
        measureWorkout(
            it,
            minutes.toIntOrNull() ?: 0,
            calories.toIntOrNull() ?: 0,
            amount.toIntOrNull() ?: 0,
            sets.toIntOrNull() ?: 0,
            bodyKg
        )
    }
    FullScreenAddSheet(onDismiss = onDismiss, color = Black) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Black)
                .imePadding()
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                Text(
                    "Активность",
                    modifier = Modifier.fillMaxWidth(),
                    color = Ink,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                WorkoutKind.entries.forEach { entry ->
                    ShadowButton(
                        text = entry.title,
                        wall = if (entry == kind) RoutineBlue else Silver
                    ) {
                        kind = entry
                        error = null
                    }
                }
                Spacer(Modifier.height(12.dp))
                when (chosen) {
                    null -> Unit
                    WorkoutKind.Elliptical -> {
                        RoutineNumber("Минуты", minutes, colors) { minutes = it; error = null }
                        Spacer(Modifier.height(12.dp))
                        RoutineNumber("Калории", calories, colors) { calories = it; error = null }
                    }
                    WorkoutKind.Walk -> RoutineNumber("Минуты", minutes, colors) { minutes = it; error = null }
                    WorkoutKind.Pushups, WorkoutKind.Pullups -> {
                        RoutineNumber("Сколько раз", amount, colors) { amount = it; error = null }
                    }
                    WorkoutKind.Dumbbell -> {
                        RoutineNumber("Подходы", sets, colors) { sets = it; error = null }
                        Spacer(Modifier.height(12.dp))
                        RoutineNumber("Повторы", amount, colors) { amount = it; error = null }
                    }
                    WorkoutKind.Reading -> RoutineNumber("Страницы", amount, colors) { amount = it; error = null }
                }
                if (preview != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "${preview.kcal} ккал",
                        modifier = Modifier.fillMaxWidth(),
                        color = Ink,
                        textAlign = TextAlign.Center,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (error != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(error.orEmpty(), color = DeleteRed, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
                Spacer(Modifier.height(12.dp))
                PressButton("Готово") {
                    val picked = kind
                    if (picked == null) {
                        error = "Выбери активность"
                        return@PressButton
                    }
                    val built = measureWorkout(
                        picked,
                        minutes.toIntOrNull() ?: 0,
                        calories.toIntOrNull() ?: 0,
                        amount.toIntOrNull() ?: 0,
                        sets.toIntOrNull() ?: 0,
                        bodyKg
                    )
                    if (built == null) {
                        error = "Заполни поля"
                    } else {
                        onPick(
                            item.copy(
                                workout = picked.key,
                                minutes = if (picked == WorkoutKind.Elliptical || picked == WorkoutKind.Walk) minutes.toIntOrNull() ?: 0 else 0,
                                kcal = if (picked == WorkoutKind.Elliptical) calories.toIntOrNull() ?: 0 else 0,
                                amount = built.amount,
                                sets = built.sets
                            )
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun RoutineNumber(
    label: String,
    value: String,
    colors: androidx.compose.material3.TextFieldColors,
    onValue: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValue(it.filter(Char::isDigit).take(5)) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = colors,
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
            keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
        )
    )
}

@Composable
private fun PlanMenu(
    day: LocalDate,
    onDismiss: () -> Unit,
    onRoutine: () -> Unit,
    onDay: () -> Unit,
    onSleep: () -> Unit
) {
    FullScreenAddSheet(onDismiss = onDismiss, color = Black) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Black)
        ) {
            Text(
                text = day.fullDateLabel(),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                color = Ink,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.weight(1f))
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 12.dp)
            ) {
                SilverButton("Рутина", arrow = true, onClick = onRoutine)
                SilverButton("Первый этап", arrow = true, onClick = onDay)
                SilverButton("Второй этап", arrow = true, onClick = onSleep)
            }
        }
    }
}

@Composable
private fun PlanTasksSheet(
    title: String,
    tasks: List<CalendarEntry>,
    onDismiss: () -> Unit,
    onAdd: () -> Unit,
    onToggle: (Long, Boolean) -> Unit,
    onOpen: (CalendarEntry) -> Unit,
    workoutTypes: List<WorkoutType> = emptyList()
) {
    FullScreenAddSheet(onDismiss = onDismiss, color = Black) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Black)
        ) {
            Text(
                text = title,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                color = Ink,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            LazyColumn(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                items(settled(tasks), key = { it.id }) { task ->
                    Box(Modifier.animateItem()) {
                        SameRow(
                            task.text,
                            task.done,
                            { onToggle(task.id, !task.done) },
                            { onOpen(task) },
                            activity = taskActivity(task.activity, workoutTypes),
                            tapOpens = true
                        )
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 16.dp)
            ) {
                ShadowButton("Добавить", onClick = onAdd)
            }
        }
    }
}

@Composable
private fun AllTasksSheet(
    tasks: List<CalendarEntry>,
    onDismiss: () -> Unit,
    onOpen: (CalendarEntry) -> Unit,
    onToggle: ((Long, Boolean) -> Unit)? = null,
    onPlace: ((CalendarEntry) -> Unit)? = null,
    currentDay: Long? = null,
    currentBlock: Int? = null,
    workoutTypes: List<WorkoutType> = emptyList()
) {
    var doneTab by remember { mutableStateOf(false) }
    val unfinished = tasks.filter { task ->
        task.state == TaskLive && !task.done &&
            !(currentDay != null && task.day == currentDay && task.block == currentBlock)
    }
        .sortedWith(compareBy({ it.day }, { it.id }))
    val finished = tasks.filter { it.state == TaskDeleted || it.state == TaskKept || (it.state == TaskLive && it.done) }
        .sortedWith(compareByDescending<CalendarEntry> { it.day }.thenByDescending { it.id })
    val shown = if (doneTab) finished else unfinished
    FullScreenAddSheet(onDismiss = onDismiss, color = Black) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Black)
        ) {
            Text(
                "Все задания",
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                color = Ink,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
                TaskTab("Все невыполненные", !doneTab, Modifier.weight(1f)) { doneTab = false }
                Spacer(Modifier.size(8.dp))
                TaskTab("Все выполненные", doneTab, Modifier.weight(1f)) { doneTab = true }
            }
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                if (shown.isEmpty()) {
                    Text(
                        if (doneTab) "Выполненных нет." else "Невыполненных нет.",
                        color = Muted
                    )
                }
                var lastDay = Long.MIN_VALUE
                shown.forEach { task ->
                    val date = LocalDate.ofEpochDay(task.day).monthDayLabel()
                    val showDate = task.day != lastDay
                    lastDay = task.day
                    val place = if (!doneTab && onPlace != null) ({ onPlace(task) }) else null
                    val badge = if (task.state == TaskDeleted) "удалено" else null
                    AllTaskRow(
                        title = task.text,
                        date = date,
                        showDate = showDate,
                        badge = badge,
                        onOpen = { onOpen(task) },
                        onPlace = place,
                        activity = taskActivity(task.activity, workoutTypes)
                    )
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun TaskTab(text: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Text(
        text = text,
        modifier = modifier
            .clip(shape)
            .background(if (selected) Ink else Black)
            .border(1.dp, if (selected) Ink else Muted, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 8.dp),
        color = if (selected) Black else Ink,
        fontSize = 14.sp,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        textAlign = TextAlign.Center,
        lineHeight = 18.sp
    )
}

@Composable
private fun AllTaskRow(
    title: String,
    date: String,
    showDate: Boolean,
    badge: String?,
    onOpen: () -> Unit,
    onPlace: (() -> Unit)?,
    activity: TaskActivity? = null
) {
    val open by rememberUpdatedState(onOpen)
    Column(Modifier.fillMaxWidth()) {
        if (showDate) {
            Text(
                text = date,
                color = Muted,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 14.dp, bottom = 2.dp)
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { open() },
                        onLongPress = { open() }
                    )
                }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .padding(end = 10.dp)
                    .size(width = if (activity != null) 4.dp else 2.dp, height = 18.dp)
                    .background(activity?.color ?: Ink)
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = Ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
                if (badge != null) {
                    Text(text = badge, color = Muted, fontSize = 12.sp)
                }
            }
            if (onPlace != null) {
                Text(
                    text = "Добавить",
                    modifier = Modifier
                        .clickable(onClick = onPlace)
                        .padding(start = 8.dp, top = 4.dp, bottom = 4.dp),
                    color = Ink,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

private fun readTaskSport(
    activity: String,
    workoutTypes: List<WorkoutType>,
    minutes: String,
    calories: String,
    amount: String,
    sets: String,
    customValues: List<String>
): TaskSport {
    val labels = workoutTypes.firstOrNull { "custom:${it.id}" == activity }?.inputLabels().orEmpty()
    val values = if (labels.isEmpty()) customValues else List(labels.size) { index -> customValues.getOrElse(index) { "" } }
    return TaskSport(
        activity = activity,
        minutes = minutes.toIntOrNull() ?: 0,
        kcal = calories.toIntOrNull() ?: 0,
        amount = amount.toIntOrNull() ?: 0,
        sets = sets.toIntOrNull() ?: 0,
        fields = if (activity.startsWith("custom:")) encodeActivityFields(values) else ""
    )
}

@Composable
private fun TaskSportFields(
    activity: String,
    workoutTypes: List<WorkoutType>,
    bodyKg: Double,
    minutes: String,
    calories: String,
    amount: String,
    sets: String,
    customValues: List<String>,
    colors: androidx.compose.material3.TextFieldColors,
    onMinutes: (String) -> Unit,
    onCalories: (String) -> Unit,
    onAmount: (String) -> Unit,
    onSets: (String) -> Unit,
    onCustom: (List<String>) -> Unit
) {
    if (activity.isBlank()) return
    val kind = WorkoutKind.entries.firstOrNull { it.key == activity }
    val custom = workoutTypes.firstOrNull { "custom:${it.id}" == activity }
    Spacer(Modifier.height(12.dp))
    when (kind) {
        WorkoutKind.Elliptical -> {
            RoutineNumber("Минуты", minutes, colors, onMinutes)
            Spacer(Modifier.height(12.dp))
            RoutineNumber("Калории", calories, colors, onCalories)
        }
        WorkoutKind.Walk -> RoutineNumber("Минуты", minutes, colors, onMinutes)
        WorkoutKind.Pushups, WorkoutKind.Pullups -> RoutineNumber("Сколько раз", amount, colors, onAmount)
        WorkoutKind.Dumbbell -> {
            RoutineNumber("Подходы", sets, colors, onSets)
            Spacer(Modifier.height(12.dp))
            RoutineNumber("Повторы", amount, colors, onAmount)
        }
        WorkoutKind.Reading -> RoutineNumber("Страницы", amount, colors, onAmount)
        null -> {
            val labels = custom?.inputLabels().orEmpty()
            labels.forEachIndexed { index, label ->
                if (index > 0) Spacer(Modifier.height(12.dp))
                RoutineNumber(label, customValues.getOrElse(index) { "" }, colors) { typed ->
                    onCustom(List(labels.size) { item -> if (item == index) typed else customValues.getOrElse(item) { "" } })
                }
            }
        }
    }
    val preview = taskWorkout(readTaskSport(activity, workoutTypes, minutes, calories, amount, sets, customValues), workoutTypes, bodyKg)
    if (preview != null && preview.kcal > 0 && kind != WorkoutKind.Elliptical) {
        Spacer(Modifier.height(8.dp))
        Text(
            "${preview.kcal} ккал",
            modifier = Modifier.fillMaxWidth(),
            color = Ink,
            textAlign = TextAlign.Center,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ActivityPicker(
    activities: List<TaskActivity>,
    selected: String,
    onPick: (String) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    val chosen = activities.firstOrNull { it.key == selected }
    val label = chosen?.title ?: "Категория"
    val wall = chosen?.color ?: Silver
    ShadowButton(label, wall = wall) { open = !open }
    AnimatedVisibility(
        visible = open,
        enter = expandVertically(
            animationSpec = tween(340, easing = FastOutSlowInEasing),
            expandFrom = Alignment.Top
        ) + fadeIn(tween(280, easing = FastOutSlowInEasing)),
        exit = shrinkVertically(
            animationSpec = tween(280, easing = FastOutSlowInEasing),
            shrinkTowards = Alignment.Top
        ) + fadeOut(tween(200, easing = FastOutSlowInEasing))
    ) {
        Column(Modifier.fillMaxWidth()) {
            ShadowButton("Без категории", wall = if (selected.isBlank()) Ink else Silver) {
                onPick("")
                open = false
            }
            activities.forEach { item ->
                ShadowButton(item.title, wall = if (selected == item.key) item.color else Silver) {
                    onPick(item.key)
                    open = false
                }
            }
        }
    }
}

@Composable
private fun darkFields() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Ink,
    unfocusedTextColor = Ink,
    cursorColor = Color.White,
    focusedBorderColor = Color.White,
    unfocusedBorderColor = Color(0xFF3A3A3A),
    focusedLabelColor = Color.White,
    unfocusedLabelColor = Muted,
    focusedContainerColor = Black,
    unfocusedContainerColor = Black
)
