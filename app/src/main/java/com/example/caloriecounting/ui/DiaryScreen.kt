package com.example.caloriecounting.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.caloriecounting.R
import com.example.caloriecounting.data.Favorite
import com.example.caloriecounting.data.portionKcal
import java.time.LocalDate
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DiaryScreen(
    day: LocalDate,
    entries: List<FoodEntry>,
    canGoBack: Boolean,
    canGoForward: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onAdd: () -> Unit,
    onScan: () -> Unit,
    onDelete: (Long) -> Unit,
    onUpdate: (Long, String, Int, Int, Int) -> Unit = { _, _, _, _, _ -> },
    favorites: List<Favorite> = emptyList(),
    onSaveFavorite: (String, Int, Int) -> Unit = { _, _, _ -> },
    onDeleteFavorite: (Long) -> Unit = {},
    goal: Int,
    workouts: List<Workout> = emptyList(),
    modifier: Modifier = Modifier
) {
    val total = entries.sumOf { it.kcal }
    val sport = workouts.sumOf { it.kcal }
    val sorted = entries.sortedBy { it.eatenAt }
    val scope = rememberCoroutineScope()
    var deleting by remember { mutableStateOf(setOf<Long>()) }
    val deleteJobs = remember { mutableMapOf<Long, Job>() }
    var editing by remember { mutableStateOf<FoodEntry?>(null) }

    fun requestDelete(id: Long) {
        val running = deleteJobs.remove(id)
        if (running != null) {
            running.cancel()
            deleting = deleting - id
            return
        }
        deleting = deleting + id
        deleteJobs[id] = scope.launch {
            delay(3_000)
            deleteJobs.remove(id)
            deleting = deleting - id
            onDelete(id)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        DaySwitcher(
            day = day,
            canGoBack = canGoBack,
            canGoForward = canGoForward,
            onPrevious = onPrevious,
            onNext = onNext
        )
        Spacer(Modifier.height(28.dp))
        DayTotalBlock(total = total, goal = goal, sport = sport)
        Spacer(Modifier.height(28.dp))

        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (sorted.isEmpty()) {
                EmptyDay(Modifier.align(Alignment.Center))
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    items(sorted, key = { it.id }) { entry ->
                        FoodRow(
                            entry = entry,
                            deleting = entry.id in deleting,
                            onOpen = { editing = entry },
                            onDelete = { requestDelete(entry.id) }
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onAdd,
                modifier = Modifier
                    .weight(4f)
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface
                )
            ) {
                Text("Добавить продукт", style = MaterialTheme.typography.bodyLarge)
            }
            Button(
                onClick = onScan,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface
                )
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_barcode),
                    contentDescription = "Сканировать штрихкод"
                )
            }
        }
    }
    val opened = editing
    if (opened != null) {
        EditFoodDialog(
            entry = opened,
            favorites = favorites,
            onSave = { name, kcal, grams, per100 ->
                onUpdate(opened.id, name, kcal, grams, per100)
                editing = null
            },
            onSaveFavorite = onSaveFavorite,
            onDeleteFavorite = onDeleteFavorite,
            onDismiss = { editing = null }
        )
    }
}

@Composable
private fun DaySwitcher(
    day: LocalDate,
    canGoBack: Boolean,
    canGoForward: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StepButton(label = "Предыдущий день", glyph = "‹", enabled = canGoBack, onClick = onPrevious)
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = day.weekdayLabel(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = day.monthDayLabel(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        StepButton(label = "Следующий день", glyph = "›", enabled = canGoForward, onClick = onNext)
    }
}

@Composable
private fun StepButton(label: String, glyph: String, enabled: Boolean, onClick: () -> Unit) {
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
private fun DayTotalBlock(total: Int, goal: Int, sport: Int) {
    val safeGoal = goal.coerceAtLeast(1)
    val left = safeGoal - total
    val minus = left + sport
    val progress = (total / safeGoal.toFloat()).coerceIn(0f, 1f)
    val status = if (left >= 0) {
        "осталось ${formatKcal(left)} из ${formatKcal(safeGoal)}"
    } else {
        "на ${formatKcal(-left)} выше цели"
    }
    val statusColor = if (left >= 0) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        MaterialTheme.colorScheme.primary
    }
    val balanceText = formatKcal(kotlin.math.abs(minus))
    val balanceWord = if (minus < 0) "ПЛЮС" else "МИНУС"
    val balanceColor = Color(0xFF5ED37A)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = formatKcal(total),
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = balanceText,
            style = MaterialTheme.typography.displayLarge,
            color = balanceColor,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.End
        )
    }
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "ККАЛ ЗА ДЕНЬ",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = balanceWord,
            style = MaterialTheme.typography.labelMedium,
            color = balanceColor
        )
    }
    Spacer(Modifier.height(16.dp))
    GoalTrack(progress = progress)
    Spacer(Modifier.height(10.dp))
    Text(text = status, style = MaterialTheme.typography.bodyMedium, color = statusColor)
}

@Composable
private fun GoalTrack(progress: Float) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(3.dp)
            .clip(RoundedCornerShape(99.dp))
            .background(MaterialTheme.colorScheme.outline)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress)
                .height(3.dp)
                .background(MaterialTheme.colorScheme.primary)
        )
    }
}

@Composable
private fun FoodRow(entry: FoodEntry, deleting: Boolean, onOpen: () -> Unit, onDelete: () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(deleting) {
        if (deleting) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(durationMillis = 3_000, easing = LinearEasing))
        } else {
            progress.snapTo(0f)
        }
    }
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = entry.clock(),
                modifier = Modifier.width(52.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = entry.name,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = formatKcal(entry.kcal),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDelete)
                    .semantics {
                        contentDescription = if (deleting) "Отменить удаление ${entry.name}" else "Удалить ${entry.name}"
                    },
                contentAlignment = Alignment.Center
            ) {
                if (deleting) {
                    CircularProgressIndicator(
                        progress = { progress.value },
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "×",
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
    }
}

@Composable
private fun EmptyDay(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Пустой день",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Добавь продукт — он появится в этом списке.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun EditFoodDialog(
    entry: FoodEntry,
    favorites: List<Favorite>,
    onSave: (String, Int, Int, Int) -> Unit,
    onSaveFavorite: (String, Int, Int) -> Unit,
    onDeleteFavorite: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var nameText by remember(entry.id) { mutableStateOf(entry.name) }
    var kcalText by remember(entry.id) { mutableStateOf(entry.kcal.toString()) }
    var per100Text by remember(entry.id) {
        mutableStateOf(entry.kcalPer100g.takeIf { it > 0 }?.toString().orEmpty())
    }
    var gramsText by remember(entry.id) {
        mutableStateOf(entry.grams.takeIf { it > 0 }?.toString().orEmpty())
    }
    var note by remember(entry.id) { mutableStateOf<String?>(null) }
    val fieldColors = calorieFieldColors()
    val title = nameText.trim()
    val grams = gramsText.toIntOrNull()
    val saved = favorites.filter { it.name.equals(title, ignoreCase = true) }
    val starred = saved.isNotEmpty()

    fun applyPortion(per100: String, weight: String) {
        val per = per100.toIntOrNull()
        val portion = weight.toIntOrNull()
        if (per != null && per > 0 && portion != null && portion > 0) {
            kcalText = portionKcal(per, portion).toString()
        }
    }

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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Продукт",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable {
                                val kcal = kcalText.toIntOrNull()
                                if (title.isEmpty() || kcal == null || kcal <= 0) {
                                    note = "Впиши название и калории"
                                    return@clickable
                                }
                                if (starred) {
                                    saved.forEach { onDeleteFavorite(it.id) }
                                    note = "Убрано из избранного"
                                    return@clickable
                                }
                                onSaveFavorite(title, grams?.takeIf { it > 0 } ?: 0, kcal)
                                note = "В избранном"
                            }
                            .semantics { contentDescription = if (starred) "Убрать из избранного" else "В избранное" },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (starred) "★" else "☆",
                            fontSize = 26.sp,
                            color = if (starred) Color(0xFF5ED37A) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = nameText,
                    onValueChange = { nameText = it.take(60); note = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Название") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = per100Text,
                    onValueChange = {
                        per100Text = it.filter(Char::isDigit).take(5)
                        applyPortion(per100Text, gramsText)
                        note = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("На 100 г") },
                    suffix = { Text("ккал") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = gramsText,
                    onValueChange = {
                        gramsText = it.filter(Char::isDigit).take(4)
                        applyPortion(per100Text, gramsText)
                        note = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Вес") },
                    suffix = { Text("г") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = kcalText,
                    onValueChange = { kcalText = it.filter(Char::isDigit).take(5); note = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Калории") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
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
                    val kcal = kcalText.toIntOrNull()
                    if (title.isEmpty()) {
                        note = "Впиши название"
                    } else if (kcal == null || kcal <= 0) {
                        note = "Впиши калории"
                    } else {
                        onSave(
                            title,
                            kcal,
                            grams?.takeIf { it > 0 } ?: 0,
                            per100Text.toIntOrNull()?.takeIf { it > 0 } ?: 0
                        )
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
