package com.example.caloriecounting.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import com.example.caloriecounting.data.WorkoutType
import com.example.caloriecounting.data.inputLabels
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

@Composable
fun WorkoutScreen(
    day: LocalDate,
    workouts: List<Workout>,
    canGoBack: Boolean,
    canGoForward: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onAdd: () -> Unit,
    onDelete: (Long) -> Unit,
    onUpdate: (Long, Int, Int, Int, Int, String) -> Unit = { _, _, _, _, _, _ -> },
    bodyKg: Double = 70.0,
    modifier: Modifier = Modifier
) {
    val total = workouts.sumOf { it.kcal }
    val seconds = workouts.sumOf { it.spentSeconds() }
    val sorted = workouts.sortedBy { it.doneAt }
    var editing by remember { mutableStateOf<Workout?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        WorkoutDaySwitcher(day, canGoBack, canGoForward, onPrevious, onNext)
        Spacer(Modifier.height(28.dp))
        Text(
            text = formatKcal(total),
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "ККАЛ СОЖЖЕНО",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = formatDuration(seconds),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(28.dp))
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (sorted.isEmpty()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Пустой день", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Добавь тренировку — она появится в этом списке.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    items(sorted, key = { it.id }) { workout ->
                        WorkoutRow(
                            workout,
                            onOpen = { editing = workout },
                            onDelete = { onDelete(workout.id) }
                        )
                    }
                }
            }
        }
        Button(
            onClick = onAdd,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 8.dp)
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface
            )
        ) {
            Text("Добавить тренировку", style = MaterialTheme.typography.bodyLarge)
        }
    }
    val opened = editing
    if (opened != null) {
        EditWorkoutDialog(
            workout = opened,
            bodyKg = bodyKg,
            onSave = { minutes, kcal, amount, sets, details ->
                onUpdate(opened.id, minutes, kcal, amount, sets, details)
                editing = null
            },
            onDismiss = { editing = null }
        )
    }
}

@Composable
fun WorkoutForm(
    types: List<WorkoutType>,
    onCreateType: (String, List<String>) -> Unit,
    onUpdateType: (Long, String, List<String>) -> Unit,
    onDeleteType: (Long) -> Unit,
    onSave: (WorkoutKind, Int, Int, Int, Int) -> Unit,
    onSaveCustom: (Long, Int, Int, String) -> Unit,
    bodyKg: Double = 70.0,
    modifier: Modifier = Modifier
) {
    var kind by remember { mutableStateOf<WorkoutKind?>(WorkoutKind.Elliptical) }
    var customId by remember { mutableStateOf<Long?>(null) }
    var making by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<Long?>(null) }
    var typeName by remember { mutableStateOf("") }
    var labels by remember { mutableStateOf(listOf("")) }
    var pendingName by remember { mutableStateOf<String?>(null) }
    var minutesText by remember { mutableStateOf("") }
    var kcalText by remember { mutableStateOf("") }
    var repsText by remember { mutableStateOf("") }
    var setsText by remember { mutableStateOf("") }
    var pagesText by remember { mutableStateOf("") }
    var customValues by remember { mutableStateOf(listOf<String>()) }
    var error by remember { mutableStateOf<String?>(null) }
    val fieldColors = calorieFieldColors()
    BackHandler(enabled = making) { making = false }
    val selectedType = types.firstOrNull { it.id == customId }
    val selectedLabels = selectedType?.inputLabels().orEmpty()

    LaunchedEffect(customId, selectedType?.fields) {
        val count = selectedType?.inputLabels()?.size ?: 0
        if (customId != null && customValues.size != count) {
            customValues = List(count) { index -> customValues.getOrElse(index) { "" } }
        }
    }

    LaunchedEffect(types, pendingName) {
        val name = pendingName ?: return@LaunchedEffect
        val created = types.lastOrNull { it.name == name }
        if (created != null) {
            kind = null
            customId = created.id
            customValues = List(created.inputLabels().size) { "" }
            making = false
            pendingName = null
        }
    }

    fun selectBuiltIn(item: WorkoutKind) {
        kind = item
        customId = null
        making = false
        error = null
    }

    fun selectCustom(type: WorkoutType) {
        kind = null
        customId = type.id
        customValues = List(type.inputLabels().size) { "" }
        making = false
        error = null
    }

    fun openMaker(type: WorkoutType? = null) {
        editingId = type?.id
        typeName = type?.name.orEmpty()
        labels = type?.inputLabels()?.ifEmpty { listOf("") } ?: listOf("")
        making = true
        error = null
    }

    fun saveType() {
        val name = typeName.trim()
        val named = labels.map { it.trim() }.filter { it.isNotBlank() }
        if (name.isBlank() || named.isEmpty()) {
            error = "Напиши название и хотя бы одно поле"
            return
        }
        val id = editingId
        if (id == null) {
            pendingName = name
            onCreateType(name, named)
        } else {
            onUpdateType(id, name, named)
            making = false
        }
    }

    fun save() {
        val builtKind = kind
        if (making) {
            saveType()
            return
        }
        if (builtKind != null) {
            val built = builtWorkout(builtKind, minutesText, kcalText, repsText, setsText, pagesText, bodyKg)
            if (built == null) {
                error = "Заполни поля"
            } else {
                onSave(builtKind, built.minutes, built.kcal, built.amount, built.sets)
            }
            return
        }
        val type = selectedType
        if (type == null || selectedLabels.isEmpty()) {
            error = "Выбери тренировку"
            return
        }
        if (customValues.size != selectedLabels.size || customValues.any { it.toIntOrNull()?.let { value -> value > 0 } != true }) {
            error = "Заполни поля"
            return
        }
        val fields = selectedLabels.mapIndexed { index, label -> CustomField(label, customValues[index]) }
        onSaveCustom(
            type.id,
            fields.sessionMinutes(),
            fields.sessionKcal(),
            workoutSession(type.name, fields)
        )
    }

    val preview = kind?.let { builtWorkout(it, minutesText, kcalText, repsText, setsText, pagesText, bodyKg) }
    val customKcal = if (kind == null && !making && customValues.size == selectedLabels.size) {
        selectedLabels.mapIndexed { index, label -> CustomField(label, customValues.getOrElse(index) { "" }) }.sessionKcal()
    } else {
        0
    }

    Column(modifier.fillMaxWidth().imePadding()) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            if (making) {
                Text(
                    text = if (editingId == null) "Новая тренировка" else "Поля тренировки",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = typeName,
                    onValueChange = { typeName = it.take(40); error = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Название") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors
                )
                Spacer(Modifier.height(16.dp))
                labels.forEachIndexed { index, label ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = label,
                            onValueChange = { typed ->
                                labels = labels.toMutableList().also { it[index] = typed.take(24) }
                                error = null
                            },
                            modifier = Modifier.weight(1f),
                            label = { Text("Поле ${index + 1}") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors
                        )
                        if (labels.size > 1) {
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable { labels = labels.filterIndexed { item, _ -> item != index } }
                                    .semantics { contentDescription = "Убрать поле" },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("×", fontSize = 22.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                if (labels.size < 8) {
                    TextButton(onClick = { labels = labels + "" }) {
                        Text("Ещё поле")
                    }
                }
                Text(
                    text = "Если назвать поле «Минуты» или «Калории», эти числа попадут в график.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                WorkoutKind.entries.forEach { item ->
                    KindRow(
                        title = item.title,
                        color = item.color,
                        selected = item == kind,
                        onClick = { selectBuiltIn(item) }
                    )
                }
                types.forEach { type ->
                    KindRow(
                        title = type.name,
                        color = customColorsFor(type.name),
                        selected = type.id == customId,
                        trailing = "изменить",
                        onTrailing = { openMaker(type) },
                        onDelete = { onDeleteType(type.id) },
                        onClick = { selectCustom(type) }
                    )
                }
                Spacer(Modifier.height(8.dp))
                val built = kind
                if (built != null) {
                    when (built) {
                        WorkoutKind.Elliptical -> {
                            NumberField("Минуты", minutesText, fieldColors, { minutesText = it; error = null })
                            Spacer(Modifier.height(12.dp))
                            NumberField("Калории", kcalText, fieldColors, { kcalText = it; error = null }, onDone = { save() })
                        }
                        WorkoutKind.Walk -> {
                            NumberField("Минуты", minutesText, fieldColors, { minutesText = it; error = null }, onDone = { save() })
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Считаю при 5 км/ч",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        WorkoutKind.Pushups -> {
                            NumberField("Сколько раз", repsText, fieldColors, { repsText = it; error = null }, onDone = { save() })
                        }
                        WorkoutKind.Pullups -> {
                            NumberField("Сколько раз", repsText, fieldColors, { repsText = it; error = null }, onDone = { save() })
                        }
                        WorkoutKind.Dumbbell -> {
                            Text(
                                text = "Бицепс, обе руки",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                            NumberField("Подходы", setsText, fieldColors, { setsText = it; error = null })
                            Spacer(Modifier.height(12.dp))
                            NumberField("Повторы", repsText, fieldColors, { repsText = it; error = null }, onDone = { save() })
                        }
                        WorkoutKind.Reading -> {
                            NumberField("Страницы", pagesText, fieldColors, { pagesText = it; error = null }, onDone = { save() })
                        }
                    }
                } else {
                    selectedLabels.forEachIndexed { index, label ->
                        NumberField(
                            label = label,
                            value = customValues.getOrElse(index) { "" },
                            colors = fieldColors,
                            onValue = { typed ->
                                customValues = List(selectedLabels.size) { item ->
                                    if (item == index) typed else customValues.getOrElse(item) { "" }
                                }
                                error = null
                            },
                            onDone = { if (index == selectedLabels.lastIndex) save() }
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                }
                if (preview != null && kind != WorkoutKind.Elliptical) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "${formatKcal(preview.kcal)} ккал",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                if (customKcal > 0) {
                    Text(
                        text = "${formatKcal(customKcal)} ккал",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
            if (error != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = error.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        if (!making) {
            TextButton(
                onClick = { openMaker() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(48.dp)
            ) {
                Text("Своя тренировка", style = MaterialTheme.typography.bodyLarge)
            }
        }
        Button(
            onClick = { save() },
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
            Text(
                text = if (making) "Сохранить" else "Добавить",
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
private fun KindRow(
    title: String,
    color: androidx.compose.ui.graphics.Color,
    selected: Boolean,
    trailing: String? = null,
    onTrailing: () -> Unit = {},
    onDelete: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.inverseSurface
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = if (selected) {
                MaterialTheme.colorScheme.inverseOnSurface
            } else {
                MaterialTheme.colorScheme.onBackground
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (trailing != null) {
            Text(
                text = trailing,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onTrailing)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) {
                    MaterialTheme.colorScheme.inverseOnSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
        if (onDelete != null) {
            Text(
                text = "убрать",
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onDelete)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) {
                    MaterialTheme.colorScheme.inverseOnSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
    Spacer(Modifier.height(8.dp))
}

private fun customColorsFor(name: String): androidx.compose.ui.graphics.Color {
    val sample = Workout(kind = "custom:1", minutes = 0, kcal = 0, amount = 0, sets = 0, doneAt = 0L, details = "")
    return if (name.isBlank()) sample.displayColor() else {
        Workout(
            kind = "custom:1",
            minutes = 0,
            kcal = 0,
            amount = 0,
            sets = 0,
            doneAt = 0L,
            details = workoutSession(name, emptyList())
        ).displayColor()
    }
}

private data class BuiltWorkout(val minutes: Int, val kcal: Int, val amount: Int, val sets: Int)

private fun builtWorkout(
    kind: WorkoutKind,
    minutesText: String,
    kcalText: String,
    repsText: String,
    setsText: String,
    pagesText: String,
    bodyKg: Double
): BuiltWorkout? {
    fun number(text: String) = text.toIntOrNull()?.takeIf { it > 0 }
    return when (kind) {
        WorkoutKind.Elliptical -> {
            val minutes = number(minutesText) ?: return null
            val kcal = number(kcalText) ?: return null
            BuiltWorkout(minutes, kcal, 0, 0)
        }
        WorkoutKind.Walk -> {
            val minutes = number(minutesText) ?: return null
            BuiltWorkout(minutes, WorkoutMath.walkKcal(minutes, bodyKg), 0, 0)
        }
        WorkoutKind.Pushups -> {
            val reps = number(repsText) ?: return null
            BuiltWorkout(WorkoutMath.pushupMinutes(reps), WorkoutMath.pushupKcal(reps, bodyKg), reps, 0)
        }
        WorkoutKind.Pullups -> {
            val reps = number(repsText) ?: return null
            BuiltWorkout(WorkoutMath.pullupMinutes(reps), WorkoutMath.pullupKcal(reps, bodyKg), reps, 0)
        }
        WorkoutKind.Dumbbell -> {
            val sets = number(setsText) ?: return null
            val reps = number(repsText) ?: return null
            BuiltWorkout(WorkoutMath.curlMinutes(sets, reps), WorkoutMath.curlKcal(sets, reps, bodyKg), reps, sets)
        }
        WorkoutKind.Reading -> {
            val pages = number(pagesText) ?: return null
            BuiltWorkout(WorkoutMath.readingMinutes(pages), WorkoutMath.readingKcal(pages, bodyKg), pages, 0)
        }
    }
}

@Composable
private fun NumberField(
    label: String,
    value: String,
    colors: androidx.compose.material3.TextFieldColors,
    onValue: (String) -> Unit,
    onDone: () -> Unit = {}
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValue(it.filter(Char::isDigit).take(5)) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = colors,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() })
    )
}

@Composable
private fun WorkoutRow(workout: Workout, onOpen: () -> Unit, onDelete: () -> Unit) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
                .padding(vertical = 14.dp),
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
                Text(
                    text = workout.detail(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = formatKcal(workout.kcal),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDelete)
                    .semantics { contentDescription = "Удалить ${workout.displayTitle()}" },
                contentAlignment = Alignment.Center
            ) {
                Text(text = "×", fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
    }
}

@Composable
private fun WorkoutDaySwitcher(
    day: LocalDate,
    canGoBack: Boolean,
    canGoForward: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        DayStep("Предыдущий день", "‹", canGoBack, onPrevious)
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(day.weekdayLabel(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
            Text(day.monthDayLabel(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DayStep("Следующий день", "›", canGoForward, onNext)
    }
}

@Composable
private fun DayStep(label: String, glyph: String, enabled: Boolean, onClick: () -> Unit) {
    val color = if (enabled) {
        MaterialTheme.colorScheme.onBackground
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
    }
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Text(text = glyph, color = color, fontSize = 32.sp)
    }
}

@Composable
private fun EditWorkoutDialog(
    workout: Workout,
    bodyKg: Double,
    onSave: (Int, Int, Int, Int, String) -> Unit,
    onDismiss: () -> Unit
) {
    val session = workout.customSession()
    val labels = workoutEditLabels(workout, session)
    var nameText by remember(workout.id) { mutableStateOf(session?.name ?: workout.displayTitle()) }
    var values by remember(workout.id) { mutableStateOf(workoutEditValues(workout, session)) }
    var note by remember(workout.id) { mutableStateOf<String?>(null) }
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
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                Text(
                    text = workout.displayTitle(),
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(Modifier.height(16.dp))
                if (workout.isCustom()) {
                    OutlinedTextField(
                        value = nameText,
                        onValueChange = { nameText = it.take(40); note = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Название") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = fieldColors
                    )
                    Spacer(Modifier.height(12.dp))
                }
                labels.forEachIndexed { index, label ->
                    OutlinedTextField(
                        value = values.getOrElse(index) { "" },
                        onValueChange = { typed ->
                            values = List(labels.size) { item ->
                                if (item == index) typed.filter(Char::isDigit).take(5) else values.getOrElse(item) { "" }
                            }
                            note = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(label) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = fieldColors,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    if (index != labels.lastIndex) Spacer(Modifier.height(12.dp))
                }
                if (note != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = note.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Button(
                onClick = {
                    val saved = editedWorkout(workout, nameText, labels, values, bodyKg)
                    if (saved == null) {
                        note = "Заполни поля"
                    } else {
                        onSave(saved.minutes, saved.kcal, saved.amount, saved.sets, saved.details)
                    }
                },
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

private data class EditedWorkout(
    val minutes: Int,
    val kcal: Int,
    val amount: Int,
    val sets: Int,
    val details: String
)

private fun workoutEditLabels(workout: Workout, session: CustomSession?): List<String> {
    if (workout.isCustom()) {
        val labels = session?.fields?.map { it.label }.orEmpty()
        return labels.ifEmpty { listOf("Минуты", "Калории") }
    }
    return when (workout.kindOf()) {
        WorkoutKind.Elliptical -> listOf("Минуты", "Калории")
        WorkoutKind.Walk -> listOf("Минуты")
        WorkoutKind.Pushups, WorkoutKind.Pullups -> listOf("Сколько раз")
        WorkoutKind.Dumbbell -> listOf("Подходы", "Повторы")
        WorkoutKind.Reading -> listOf("Страницы")
    }
}

private fun workoutEditValues(workout: Workout, session: CustomSession?): List<String> {
    if (workout.isCustom()) {
        val values = session?.fields?.map { it.value }.orEmpty()
        return values.ifEmpty { listOf(workout.minutes.toString(), workout.kcal.toString()) }
    }
    return when (workout.kindOf()) {
        WorkoutKind.Elliptical -> listOf(workout.minutes.toString(), workout.kcal.toString())
        WorkoutKind.Walk -> listOf(workout.minutes.toString())
        WorkoutKind.Pushups, WorkoutKind.Pullups -> listOf(workout.amount.toString())
        WorkoutKind.Dumbbell -> listOf(workout.sets.toString(), workout.amount.toString())
        WorkoutKind.Reading -> listOf(workout.amount.toString())
    }
}

private fun editedWorkout(
    workout: Workout,
    name: String,
    labels: List<String>,
    values: List<String>,
    bodyKg: Double
): EditedWorkout? {
    if (workout.isCustom()) {
        if (values.size != labels.size || values.any { it.toIntOrNull()?.let { number -> number > 0 } != true }) return null
        val fields = labels.mapIndexed { index, label -> CustomField(label, values[index]) }
        val title = name.trim().ifBlank { workout.displayTitle() }
        return EditedWorkout(
            minutes = fields.sessionMinutes(),
            kcal = fields.sessionKcal(),
            amount = 0,
            sets = 0,
            details = workoutSession(title, fields)
        )
    }
    val kind = workout.kindOf()
    val built = when (kind) {
        WorkoutKind.Elliptical -> builtWorkout(kind, values.getOrElse(0) { "" }, values.getOrElse(1) { "" }, "", "", "", bodyKg)
        WorkoutKind.Walk -> builtWorkout(kind, values.getOrElse(0) { "" }, "", "", "", "", bodyKg)
        WorkoutKind.Pushups, WorkoutKind.Pullups -> builtWorkout(kind, "", "", values.getOrElse(0) { "" }, "", "", bodyKg)
        WorkoutKind.Dumbbell -> builtWorkout(kind, "", "", values.getOrElse(1) { "" }, values.getOrElse(0) { "" }, "", bodyKg)
        WorkoutKind.Reading -> builtWorkout(kind, "", "", "", "", values.getOrElse(0) { "" }, bodyKg)
    } ?: return null
    return EditedWorkout(built.minutes, built.kcal, built.amount, built.sets, "")
}
