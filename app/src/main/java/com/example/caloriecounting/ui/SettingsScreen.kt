package com.example.caloriecounting.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.caloriecounting.ui.theme.ThemeDark
import com.example.caloriecounting.ui.theme.ThemeLight
import com.example.caloriecounting.ui.theme.ThemeSystem

@Composable
fun SettingsScreen(
    goal: Int,
    weightTenths: Int,
    male: Boolean,
    heightCm: Int,
    ageYears: Int,
    startWeight: Int,
    goalWeight: Int,
    foodBaseKey: String,
    geminiKey: String,
    themeMode: String,
    onTheme: (String) -> Unit,
    starRules: StarRules,
    onSaveStar: (Int, Int, Int) -> Unit,
    notice: String?,
    onBack: () -> Unit,
    onSaveBody: (Boolean, Int, Int) -> Unit,
    onSaveWeight: (Int?, Int, Int) -> Unit,
    onSaveFoodBaseKey: (String) -> Unit,
    onSaveGeminiKey: (String) -> Unit,
    onShare: () -> Unit,
    onSaveFile: () -> Unit,
    onImport: () -> Unit,
    modifier: Modifier = Modifier
) {
    var sexMale by remember(male) { mutableStateOf(male) }
    var heightText by remember(heightCm) { mutableStateOf(heightCm.toString()) }
    var ageText by remember(ageYears) { mutableStateOf(ageYears.toString()) }
    var currentWeight by remember { mutableStateOf("") }
    var startText by remember(startWeight) { mutableStateOf(formatKg(startWeight)) }
    var goalText by remember(goalWeight) { mutableStateOf(formatKg(goalWeight)) }
    var error by remember { mutableStateOf<String?>(null) }
    var weightNote by remember { mutableStateOf<String?>(null) }
    var geminiText by remember { mutableStateOf("") }
    var geminiNote by remember { mutableStateOf<String?>(null) }
    var ellipticalText by remember(starRules) { mutableStateOf(starRules.ellipticalMinutes.toString()) }
    var pagesText by remember(starRules) { mutableStateOf(starRules.pages.toString()) }
    var pushupsText by remember(starRules) { mutableStateOf(starRules.pushups.toString()) }
    var starNote by remember { mutableStateOf<String?>(null) }
    val height = heightText.toIntOrNull()
    val age = ageText.toIntOrNull()
    val basal = if (height != null && age != null) {
        basalKcal(weightTenths / 10.0, sexMale, height, age)
    } else {
        null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack)
                    .semantics { contentDescription = "Назад" },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "‹",
                    fontSize = 32.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = "Настройки",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
        Spacer(Modifier.height(20.dp))
        SettingsIsland {
        Text(
            text = "ТЕМА",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SexChip("Авто", themeMode == ThemeSystem, Modifier.weight(1f)) { onTheme(ThemeSystem) }
            SexChip("Светлая", themeMode == ThemeLight, Modifier.weight(1f)) { onTheme(ThemeLight) }
            SexChip("Тёмная", themeMode == ThemeDark, Modifier.weight(1f)) { onTheme(ThemeDark) }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Авто повторяет тему телефона.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        }
        Spacer(Modifier.height(12.dp))
        SettingsIsland {
        Text(
            text = "ЗВЁЗДНЫЙ ДЕНЬ",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Жёлтая звезда на графике, если за день набрано столько и еда не выше лимита. Минуты эллипсоида и прогулки складываются.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = ellipticalText,
            onValueChange = { ellipticalText = it.filter(Char::isDigit).take(3); starNote = null },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Эллипсоид или прогулка") },
            suffix = { Text("мин") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = calorieFieldColors(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = pagesText,
            onValueChange = { pagesText = it.filter(Char::isDigit).take(3); starNote = null },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Страницы") },
            suffix = { Text("стр") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = calorieFieldColors(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = pushupsText,
            onValueChange = { pushupsText = it.filter(Char::isDigit).take(3); starNote = null },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Отжимания") },
            suffix = { Text("раз") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = calorieFieldColors(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        if (starNote != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = starNote.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                val minutes = ellipticalText.toIntOrNull()
                val pages = pagesText.toIntOrNull()
                val pushups = pushupsText.toIntOrNull()
                if (minutes == null || minutes <= 0 || pages == null || pages <= 0 || pushups == null || pushups <= 0) {
                    starNote = "Впиши числа больше нуля"
                } else {
                    onSaveStar(minutes, pages, pushups)
                    starNote = "Сохранено"
                }
            },
            modifier = Modifier
                .fillMaxWidth()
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
        Spacer(Modifier.height(12.dp))
        SettingsIsland {
        Text(
            text = "ЦЕЛЬ НА ДЕНЬ",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = if (basal == null) "—" else "$basal ккал",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Базовый расход, когда лежишь и ничего не делаешь. Сейчас от веса ${formatKg(weightTenths)} кг. В дневнике стоит $goal ккал.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SexChip("Мужчина", sexMale, Modifier.weight(1f)) { sexMale = true; error = null }
            SexChip("Женщина", !sexMale, Modifier.weight(1f)) { sexMale = false; error = null }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = heightText,
            onValueChange = { heightText = it.filter(Char::isDigit).take(3); error = null },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Рост") },
            suffix = { Text("см") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = calorieFieldColors(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = ageText,
            onValueChange = { ageText = it.filter(Char::isDigit).take(3); error = null },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Возраст") },
            suffix = { Text("лет") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = calorieFieldColors(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = error.orEmpty(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = {
                val nextHeight = heightText.toIntOrNull()
                val nextAge = ageText.toIntOrNull()
                if (basal == null || nextHeight == null || nextAge == null) {
                    error = "Впиши рост и возраст"
                } else {
                    onSaveBody(sexMale, nextHeight, nextAge)
                    error = null
                }
            },
            modifier = Modifier
                .fillMaxWidth()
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
        Spacer(Modifier.height(12.dp))
        SettingsIsland {
        Text(
            text = "ВЕС",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(12.dp))
        WeightField("Текущий вес", currentWeight, "81,8") { currentWeight = it; weightNote = null }
        Spacer(Modifier.height(12.dp))
        WeightField("Начальный вес", startText, "83") { startText = it }
        Spacer(Modifier.height(12.dp))
        WeightField("Желанный вес", goalText, "75") { goalText = it }
        if (weightNote != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = weightNote.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                val start = parseKg(startText)
                val target = parseKg(goalText)
                val current = if (currentWeight.isBlank()) null else parseKg(currentWeight)
                if (start == null || target == null || (currentWeight.isNotBlank() && current == null)) {
                    weightNote = "Впиши вес, например 81,8"
                } else {
                    onSaveWeight(current, start, target)
                    currentWeight = ""
                    weightNote = "Вес записан"
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface
            )
        ) {
            Text("Записать вес", style = MaterialTheme.typography.bodyLarge)
        }
        }
        Spacer(Modifier.height(12.dp))
        SettingsIsland {
        Text(
            text = "ПРОДУКТЫ",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Ключ с aistudio.google.com. Если сканер не нашёл товар, можно спросить нейросеть. Ключ остаётся только на телефоне.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        val keySaved = geminiKey.isNotBlank()
        OutlinedTextField(
            value = if (keySaved) "***" else geminiText,
            onValueChange = { if (!keySaved) geminiText = it.take(200); geminiNote = null },
            readOnly = keySaved,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Ключ нейросети") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = calorieFieldColors()
        )
        if (geminiNote != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = geminiNote.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                if (keySaved) {
                    onSaveGeminiKey("")
                    geminiText = ""
                    geminiNote = "Ключ удалён"
                } else if (geminiText.isBlank()) {
                    geminiNote = "Впиши ключ"
                } else {
                    onSaveGeminiKey(geminiText.trim())
                    geminiText = ""
                    geminiNote = "Ключ сохранён"
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface
            )
        ) {
            Text(if (keySaved) "Удалить ключ" else "Сохранить ключ", style = MaterialTheme.typography.bodyLarge)
        }
        }
        Spacer(Modifier.height(12.dp))
        SettingsIsland {
        Text(
            text = "ДАННЫЕ",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Файл можно отправить в Телеграм или сохранить на телефон. В нём еда, тренировки, вес, дневник, утро, избранное и настройки. Ключи нейросети не входят. Импорт заменяет эти данные.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (notice != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = notice,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Spacer(Modifier.height(16.dp))
        SettingsButton("Отправить", onShare)
        Spacer(Modifier.height(8.dp))
        SettingsButton("Сохранить на телефон", onSaveFile)
        Spacer(Modifier.height(8.dp))
        SettingsButton("Импорт из файла", onImport)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SettingsIsland(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp))
            .padding(16.dp),
        content = content
    )
}

@Composable
private fun SexChip(title: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) MaterialTheme.colorScheme.inverseSurface else MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            color = if (selected) MaterialTheme.colorScheme.inverseOnSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun WeightField(
    label: String,
    value: String,
    placeholder: String,
    onValue: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValue(it.take(5)) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        suffix = { Text("кг") },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = calorieFieldColors(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    )
}

@Composable
private fun SettingsButton(title: String, onClick: () -> Unit) {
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
        Text(title, style = MaterialTheme.typography.bodyLarge)
    }
}
