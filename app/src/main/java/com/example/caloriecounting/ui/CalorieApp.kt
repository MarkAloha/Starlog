package com.example.caloriecounting.ui

import android.view.HapticFeedbackConstants
import android.Manifest
import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import android.content.pm.PackageManager
import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.caloriecounting.data.BarcodeFood
import com.example.caloriecounting.data.BarcodeLookup
import com.example.caloriecounting.data.CalendarEntry
import com.example.caloriecounting.data.DayDraft
import com.example.caloriecounting.data.DayPlan
import com.example.caloriecounting.data.PhaseStart
import com.example.caloriecounting.data.MorningPlan
import com.example.caloriecounting.data.RitualItem
import com.example.caloriecounting.data.DiaryBackup
import com.example.caloriecounting.data.DiaryBackupCodec
import com.example.caloriecounting.data.StarPraise
import com.example.caloriecounting.data.Favorite
import com.example.caloriecounting.data.FoodLookup
import com.example.caloriecounting.data.FoundProduct
import com.example.caloriecounting.data.GeminiAnswer
import com.example.caloriecounting.data.MonthNote
import com.example.caloriecounting.data.portionKcal
import com.example.caloriecounting.data.recordsLabel
import com.example.caloriecounting.data.WorkoutType
import com.example.caloriecounting.ui.theme.CalorieCountingTheme
import com.example.caloriecounting.ui.theme.themeIsDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import kotlin.math.roundToInt
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

private enum class AppTab(val label: String) {
    Day("День"),
    Food("Еда"),
    Diary("Календарь"),
    Workout("Активности"),
    Chart("График")
}

@Composable
fun CalorieApp(openChart: Boolean = false) {
    val context = LocalContext.current
    val viewModel: DiaryViewModel = viewModel(factory = DiaryViewModel.factory(context))
    val entries by viewModel.entries.collectAsState(emptyList())
    val favorites by viewModel.favorites.collectAsState(emptyList())
    val workouts by viewModel.workouts.collectAsState(emptyList())
    val workoutTypes by viewModel.workoutTypes.collectAsState(emptyList())
    val weighIns by viewModel.weighIns.collectAsState(emptyList())
    val goal by viewModel.goal.collectAsState()
    val goalHistory by viewModel.goalHistory.collectAsState()
    val startWeight by viewModel.startWeight.collectAsState()
    val goalWeight by viewModel.goalWeight.collectAsState()
    val male by viewModel.male.collectAsState()
    val heightCm by viewModel.heightCm.collectAsState()
    val ageYears by viewModel.ageYears.collectAsState()
    val foodBaseKey by viewModel.foodBaseKey.collectAsState()
    val geminiKey by viewModel.geminiKey.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val starRules by viewModel.starRules.collectAsState()
    val calendarEntries by viewModel.calendarEntries.collectAsState(emptyList())
    val monthNotes by viewModel.monthNotes.collectAsState(emptyList())
    val morning by viewModel.morning.collectAsState()
    val routineDoneAt by viewModel.routineDoneAt.collectAsState()
    val daySession by viewModel.session.collectAsState()
    val dayReport by viewModel.dayReport.collectAsState()
    val redStars by viewModel.redStars.collectAsState()
    val colorfulDay by viewModel.colorful.collectAsState()
    val barcodes by viewModel.barcodes.collectAsState(emptyList())
    CalorieCountingTheme(darkTheme = themeIsDark(themeMode, isSystemInDarkTheme())) {
    CalorieScaffold(
        entries = entries,
        favorites = favorites,
        workouts = workouts,
        workoutTypes = workoutTypes,
        weighIns = weighIns,
        startWeight = startWeight,
        goalWeight = goalWeight,
        male = male,
        heightCm = heightCm,
        ageYears = ageYears,
        foodBaseKey = foodBaseKey,
        geminiKey = geminiKey,
        themeMode = themeMode,
        onTheme = viewModel::setTheme,
        starRules = starRules,
        onSaveStar = viewModel::setStarRules,
        goal = goal,
        goalHistory = goalHistory,
        openChart = openChart,
        onAdd = viewModel::add,
        onDelete = viewModel::delete,
        onUpdate = viewModel::update,
        onGoalChange = viewModel::setGoal,
        onReplace = viewModel::replaceAll,
        barcodes = barcodes,
        onSaveFavorite = viewModel::saveFavorite,
        onDeleteFavorite = viewModel::deleteFavorite,
        onAddWorkout = viewModel::addWorkout,
        onAddCustomWorkout = viewModel::addCustomWorkout,
        onCreateWorkoutType = viewModel::addWorkoutType,
        onUpdateWorkoutType = viewModel::updateWorkoutType,
        onDeleteWorkoutType = viewModel::deleteWorkoutType,
        onDeleteWorkout = viewModel::deleteWorkout,
        onUpdateWorkout = viewModel::updateWorkout,
        onLogWeight = viewModel::logWeight,
        onDeleteWeight = viewModel::deleteWeight,
        onWeightAnchors = viewModel::setWeightAnchors,
        onSaveBody = viewModel::setBody,
        onSaveFoodBaseKey = viewModel::setFoodBaseKey,
        onSaveGeminiKey = viewModel::setGeminiKey,
        onAskGemini = viewModel::askGemini,
        onFindBarcode = viewModel::findBarcode,
        onRememberBarcode = viewModel::rememberBarcode,
        calendarEntries = calendarEntries,
        monthNotes = monthNotes,
        onSaveCalendarDay = viewModel::saveCalendarDay,
        onSaveMonthNote = viewModel::saveMonthNote,
        morning = morning,
        routineDoneAt = routineDoneAt,
        onStartMorning = viewModel::beginDay,
        onFinishDay = viewModel::finishDayStage,
        onFinishSecond = viewModel::finishSecondStage,
        onRestartDay = viewModel::restartDay,
        onSyncDay = viewModel::syncDay,
        onToggleLook = viewModel::toggleLook,
        onToggleRoutine = viewModel::toggleRoutine,
        dayPhase = daySession.phase,
        colorfulDay = colorfulDay,
        onDeleteTask = viewModel::deleteTask,
        onRemoveTask = viewModel::removeTask,
        onToggleRitual = viewModel::toggleRitual,
        onSaveMorning = viewModel::saveMorning,
        onAddTask = viewModel::addTask,
        onPlaceTask = viewModel::placeTask,
        onToggleTask = viewModel::toggleTask,
        onUpdateTask = viewModel::updateTask,
        onCommentTask = viewModel::commentTask,
        dayReport = dayReport,
        onDismissReport = viewModel::dismissDayReport,
        redStars = redStars,
    )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalorieScaffold(
    entries: List<FoodEntry>,
    favorites: List<Favorite> = emptyList(),
    workouts: List<Workout> = emptyList(),
    workoutTypes: List<WorkoutType> = emptyList(),
    weighIns: List<WeighIn> = emptyList(),
    startWeight: Int = 700,
    goalWeight: Int = 700,
    male: Boolean = true,
    heightCm: Int = 170,
    ageYears: Int = 30,
    foodBaseKey: String = "",
    geminiKey: String = "",
    themeMode: String = "system",
    onTheme: (String) -> Unit = {},
    starRules: StarRules = StarRules(),
    onSaveStar: (Int, Int, Int) -> Unit = { _, _, _ -> },
    goal: Int,
    goalHistory: List<GoalMark> = emptyList(),
    openChart: Boolean,
    onAdd: (String, Int, Int, Int, LocalDate) -> Unit,
    onDelete: (Long) -> Unit,
    onUpdate: (Long, String, Int, Int, Int) -> Unit = { _, _, _, _, _ -> },
    onGoalChange: (Int) -> Unit,
    onReplace: (DiaryBackup) -> Unit = {},
    barcodes: List<BarcodeFood> = emptyList(),
    onSaveFavorite: (String, Int, Int) -> Unit = { _, _, _ -> },
    onDeleteFavorite: (Long) -> Unit = {},
    onAddWorkout: (WorkoutKind, LocalDate, Int, Int, Int, Int) -> Unit = { _, _, _, _, _, _ -> },
    onAddCustomWorkout: (Long, LocalDate, Int, Int, String) -> Unit = { _, _, _, _, _ -> },
    onCreateWorkoutType: (String, List<String>) -> Unit = { _, _ -> },
    onUpdateWorkoutType: (Long, String, List<String>) -> Unit = { _, _, _ -> },
    onDeleteWorkoutType: (Long) -> Unit = {},
    onDeleteWorkout: (Long) -> Unit = {},
    onUpdateWorkout: (Long, Int, Int, Int, Int, String) -> Unit = { _, _, _, _, _, _ -> },
    onLogWeight: (LocalDate, Int) -> Unit = { _, _ -> },
    onDeleteWeight: (Long) -> Unit = {},
    onWeightAnchors: (Int, Int) -> Unit = { _, _ -> },
    onSaveBody: (Boolean, Int, Int) -> Unit = { _, _, _ -> },
    onSaveFoodBaseKey: (String) -> Unit = {},
    onSaveGeminiKey: (String) -> Unit = {},
    onAskGemini: suspend (String) -> GeminiAnswer = { GeminiAnswer() },
    onFindBarcode: suspend (String) -> BarcodeLookup = { BarcodeLookup(null) },
    onRememberBarcode: (String, String, Int) -> Unit = { _, _, _ -> },
    calendarEntries: List<CalendarEntry> = emptyList(),
    monthNotes: List<MonthNote> = emptyList(),
    onSaveCalendarDay: (LocalDate, List<DayDraft>) -> Unit = { _, _ -> },
    onSaveMonthNote: (YearMonth, String) -> Unit = { _, _ -> },
    morning: MorningPlan = MorningPlan(),
    routineDoneAt: Map<Long, Long> = emptyMap(),
    onStartMorning: () -> Unit = {},
    onFinishDay: () -> Unit = {},
    onFinishSecond: () -> Unit = {},
    onRestartDay: () -> Unit = {},
    onSyncDay: (LocalDateTime) -> Unit = {},
    onToggleLook: () -> Unit = {},
    onToggleRoutine: () -> Unit = {},
    dayPhase: String = "start",
    colorfulDay: Boolean = false,
    onDeleteTask: (Long) -> Unit = {},
    onRemoveTask: (Long) -> Unit = {},
    onToggleRitual: (Long) -> Unit = {},
    onSaveMorning: (List<RitualItem>, Int, Int) -> Unit = { _, _, _ -> },
    onAddTask: (LocalDate, Int, String, String, TaskSport) -> Unit = { _, _, _, _, _ -> },
    onPlaceTask: (Long, LocalDate, Int) -> Unit = { _, _, _ -> },
    onToggleTask: (Long, Boolean) -> Unit = { _, _ -> },
    onUpdateTask: (CalendarEntry, String, String, TaskSport) -> Unit = { _, _, _, _ -> },
    onCommentTask: (Long, String) -> Unit = { _, _ -> },
    dayReport: Long? = null,
    onDismissReport: () -> Unit = {},
    redStars: Set<Long> = emptySet(),
) {
    var tab by remember {
        mutableStateOf(
            when {
                openChart -> AppTab.Chart
                else -> AppTab.Day
            }
        )
    }
    val openDay by DayPlan.openTicks.collectAsState()
    LaunchedEffect(openDay) {
        if (openDay > 0) tab = AppTab.Day
    }
    LaunchedEffect(dayReport) {
        if (dayReport != null) tab = AppTab.Day
    }
    var day by remember { mutableStateOf(LocalDate.now()) }
    var showAdd by remember { mutableStateOf(false) }
    var showWorkoutAdd by remember { mutableStateOf(false) }
    var chartTopic by remember { mutableStateOf(ChartTopic.Food) }
    var showRange by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showWeight by remember { mutableStateOf(false) }
    var showScanner by remember { mutableStateOf(false) }
    var scanBusy by remember { mutableStateOf(false) }
    var scanToken by remember { mutableIntStateOf(0) }
    var pickedProduct by remember { mutableStateOf<FoundProduct?>(null) }
    var pendingBarcode by remember { mutableStateOf<String?>(null) }
    var formNotice by remember { mutableStateOf<String?>(null) }
    var chartRange by remember { mutableStateOf<ChartRange>(ChartRange.AllTime) }
    var dataNotice by remember { mutableStateOf<String?>(null) }
    var pendingImport by remember { mutableStateOf<DiaryBackup?>(null) }
    var exportJson by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) scope.launch(Dispatchers.IO) { StarPraise.refresh(context) }
    }
    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return@LaunchedEffect
        val prefs = context.getSharedPreferences("calorie", Context.MODE_PRIVATE)
        if (prefs.getBoolean("notif_asked", false)) return@LaunchedEffect
        prefs.edit().putBoolean("notif_asked", true).apply()
        notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    val saveFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val json = exportJson
        if (uri == null || json == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    }
                    true
                } catch (_: Exception) {
                    false
                }
            }
            dataNotice = if (saved) "Файл сохранён" else "Не удалось сохранить файл"
        }
    }
    val openFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val backup = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?.let(DiaryBackupCodec::decode)
                } catch (_: Exception) {
                    null
                }
            }
            if (backup == null) {
                dataNotice = "Этот файл не получилось прочитать"
            } else {
                pendingImport = backup
            }
        }
    }

    fun snapshot() = DiaryBackup(
        goal = goal,
        entries = entries,
        workouts = workouts,
        workoutTypes = workoutTypes,
        favorites = favorites,
        weighIns = weighIns,
        barcodes = barcodes,
        calendar = calendarEntries,
        monthNotes = monthNotes,
        goalHistory = goalHistory,
        starRules = starRules,
        male = male,
        heightCm = heightCm,
        ageYears = ageYears,
        startWeight = startWeight,
        goalWeight = goalWeight,
        theme = themeMode,
        ritual = morning.items.map { it.text },
        morningMinute = morning.morningMinute,
        timerMinutes = morning.timerMinutes
    )

    fun shareExport() {
        val json = DiaryBackupCodec.encode(snapshot())
        scope.launch {
            val uri = withContext(Dispatchers.IO) {
                val dir = File(context.cacheDir, "export").apply { mkdirs() }
                val file = File(dir, "kalorii.json")
                file.writeText(json)
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "*/*"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Калории")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                clipData = ClipData.newRawUri("Калории", uri)
            }
            try {
                context.startActivity(Intent.createChooser(send, "Отправить"))
            } catch (_: Exception) {
                dataNotice = "Не удалось открыть отправку"
            }
        }
    }
    val cameraPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) showScanner = true else formNotice = "Нет доступа к камере"
    }

    fun requestScan() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) showScanner = true else cameraPermission.launch(Manifest.permission.CAMERA)
    }

    BackHandler(enabled = showScanner || showWeight || showSettings) {
        when {
            showScanner -> {
                scanToken += 1
                scanBusy = false
                showScanner = false
            }
            showWeight -> showWeight = false
            showSettings -> showSettings = false
        }
    }

    val today = LocalDate.now()
    val bodyKg = (weighIns.maxByOrNull { it.weighedAt }?.tenths ?: startWeight) / 10.0
    val earliest = today.minusYears(1)
    val shownDays = chartDays(chartRange, today, entries)
    val dayEarliest = (
        calendarEntries.filter { it.state != com.example.caloriecounting.data.TaskDeleted }.map { LocalDate.ofEpochDay(it.day) } +
            routineDoneAt.keys.map { LocalDate.ofEpochDay(it) }
        ).minOrNull() ?: today
    val dayDates = shownDates(chartRange, today, dayEarliest)
    val starred = remember(entries, workouts, goalHistory, starRules, goal) {
        starDates(entries, workouts, goalHistory, starRules, goal)
    }

    LaunchedEffect(chartRange) {
        if (day != today && shownDays.none { it.date == day } && shownDays.isNotEmpty()) {
            day = shownDays.last().date
        }
    }

    val screenColor = when {
        showScanner -> Color.Black
        showSettings || showWeight -> MaterialTheme.colorScheme.background
        tab == AppTab.Day && dayPhase == PhaseStart -> Color(0xFFC21862)
        tab == AppTab.Day -> Color.Black
        else -> MaterialTheme.colorScheme.background
    }
    Box(Modifier.fillMaxSize().background(screenColor)) {
    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            if (!showSettings && !showScanner && !showWeight) {
                AppBottomBar(
                    selected = tab,
                    onSelect = { tab = it }
                )
            }
        }
    ) { padding ->
        if (showScanner) {
            ScannerScreen(
                onClose = {
                    scanToken += 1
                    scanBusy = false
                    showScanner = false
                },
                busy = scanBusy,
                onBarcode = { code ->
                    if (scanBusy) return@ScannerScreen
                    scanBusy = true
                    val token = scanToken
                    scope.launch {
                        val lookup = onFindBarcode(code)
                        if (token != scanToken) return@launch
                        pickedProduct = lookup.product
                        pendingBarcode = code.filter(Char::isDigit)
                        formNotice = when {
                            lookup.product != null -> null
                            lookup.keyRejected -> "Ключ FoodBase не подошёл. Впиши название, калории на 100 г и вес."
                            else -> "По этому коду ничего не нашлось. Впиши название, калории на 100 г и вес."
                        }
                        scanBusy = false
                        showScanner = false
                        showAdd = true
                    }
                },
                modifier = Modifier.padding(padding).consumeWindowInsets(padding)
            )
        } else if (showWeight) {
            WeightScreen(
                weighIns = weighIns,
                startTenths = startWeight,
                goalTenths = goalWeight,
                onBack = { showWeight = false },
                onLog = onLogWeight,
                onDelete = onDeleteWeight,
                onAnchors = onWeightAnchors,
                modifier = Modifier.padding(padding).consumeWindowInsets(padding)
            )
        } else if (showSettings) {
            SettingsScreen(
                goal = goal,
                weightTenths = weighIns.maxByOrNull { it.weighedAt }?.tenths ?: startWeight,
                male = male,
                heightCm = heightCm,
                ageYears = ageYears,
                startWeight = startWeight,
                goalWeight = goalWeight,
                foodBaseKey = foodBaseKey,
                geminiKey = geminiKey,
                themeMode = themeMode,
                onTheme = onTheme,
                starRules = starRules,
                onSaveStar = onSaveStar,
                notice = dataNotice,
                onBack = { showSettings = false },
                onSaveBody = onSaveBody,
                onSaveFoodBaseKey = onSaveFoodBaseKey,
                onSaveGeminiKey = onSaveGeminiKey,
                onSaveWeight = { current, start, target ->
                    onWeightAnchors(start, target)
                    if (current != null) onLogWeight(LocalDate.now(), current)
                },
                onShare = { shareExport() },
                onSaveFile = {
                    exportJson = DiaryBackupCodec.encode(snapshot())
                    saveFile.launch("kalorii.json")
                },
                onImport = {
                    openFile.launch(arrayOf("application/json", "text/plain", "*/*"))
                },
                modifier = Modifier.padding(padding).consumeWindowInsets(padding)
            )
            pendingImport?.let { backup ->
                AlertDialog(
                    onDismissRequest = { pendingImport = null },
                    title = { Text("Заменить данные?") },
                    text = {
                        Text(
                            "В файле ${recordsLabel(backup.entries.size)}. Текущие данные будут заменены. Ключи нейросети останутся на телефоне."
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            onReplace(backup)
                            dataNotice = "Загружено ${recordsLabel(backup.entries.size)}"
                            pendingImport = null
                        }) { Text("Заменить") }
                    },
                    dismissButton = {
                        TextButton(onClick = { pendingImport = null }) { Text("Отмена") }
                    }
                )
            }
        } else when (tab) {
            AppTab.Food -> DiaryScreen(
                day = day,
                entries = entries.filter { it.eatenOn() == day },
                canGoBack = day.isAfter(earliest),
                canGoForward = day.isBefore(today),
                onPrevious = { day = day.minusDays(1) },
                onNext = { day = day.plusDays(1) },
                onAdd = {
                    pickedProduct = null
                    pendingBarcode = null
                    formNotice = null
                    showAdd = true
                },
                onScan = { requestScan() },
                onDelete = onDelete,
                onUpdate = onUpdate,
                favorites = favorites,
                onSaveFavorite = onSaveFavorite,
                onDeleteFavorite = onDeleteFavorite,
                goal = goal,
                workouts = workouts.filter { it.doneOn() == day },
                modifier = Modifier.padding(padding).consumeWindowInsets(padding)
            )

            AppTab.Day -> DayScreen(
                entries = calendarEntries,
                morning = morning,
                phase = dayPhase,
                onStart = onStartMorning,
                onFinishDay = onFinishDay,
                onFinishSecond = onFinishSecond,
                onRestartDay = onRestartDay,
                onSync = onSyncDay,
                onToggleRoutine = onToggleRoutine,
                onToggleRitual = onToggleRitual,
                onSaveMorning = onSaveMorning,
                onAddTask = onAddTask,
                onPlaceTask = onPlaceTask,
                onToggleTask = onToggleTask,
                onUpdateTask = onUpdateTask,
                onCommentTask = onCommentTask,
                reportDay = dayReport?.let { LocalDate.ofEpochDay(it) },
                onDismissReport = onDismissReport,
                onDeleteTask = onDeleteTask,
                onRemoveTask = onRemoveTask,
                bodyKg = bodyKg,
                workoutTypes = workoutTypes,
                modifier = Modifier.padding(padding).consumeWindowInsets(padding)
            )

            AppTab.Diary -> CalendarScreen(
                entries = calendarEntries,
                monthNotes = monthNotes,
                starred = starred,
                redStars = redStars.map { LocalDate.ofEpochDay(it) }.toSet(),
                onSaveDay = onSaveCalendarDay,
                onSaveMonth = onSaveMonthNote,
                bottomInset = padding.calculateBottomPadding(),
                workoutTypes = workoutTypes,
                modifier = Modifier.padding(padding).consumeWindowInsets(padding)
            )

            AppTab.Workout -> WorkoutScreen(
                day = day,
                workouts = workouts.filter { it.doneOn() == day },
                canGoBack = day.isAfter(earliest),
                canGoForward = day.isBefore(today),
                onPrevious = { day = day.minusDays(1) },
                onNext = { day = day.plusDays(1) },
                bodyKg = bodyKg,
                onAdd = { showWorkoutAdd = true },
                onDelete = onDeleteWorkout,
                onUpdate = onUpdateWorkout,
                modifier = Modifier.padding(padding).consumeWindowInsets(padding)
            )

            AppTab.Chart -> ChartScreen(
                days = shownDays,
                sportDays = sportDays(chartRange, today, workouts),
                topic = chartTopic,
                onTopic = { chartTopic = it },
                rangeLabel = chartRange.label(),
                selectedDay = day,
                onSelectDay = { day = it },
                onPickRange = { showRange = true },
                onOpenSettings = { showSettings = true },
                goal = goal,
                starred = starred,
                entries = entries,
                workouts = workouts,
                weighIns = weighIns,
                calendar = calendarEntries,
                routineDoneAt = routineDoneAt,
                dayDates = dayDates,
                startWeight = startWeight,
                goalWeight = goalWeight,
                onLogWeight = onLogWeight,
                onDeleteWeight = onDeleteWeight,
                onWeightAnchors = onWeightAnchors,
                workoutTypes = workoutTypes,
                modifier = Modifier.padding(padding).consumeWindowInsets(padding)
            )
        }
    }

    if (showAdd) {
        FullScreenAddSheet(
            onDismiss = {
                showAdd = false
                pickedProduct = null
                pendingBarcode = null
                formNotice = null
            }
        ) {
            AddFoodForm(
                initial = pickedProduct,
                notice = formNotice,
                barcode = pendingBarcode,
                favorites = favorites,
                foodBaseKey = foodBaseKey,
                onRememberBarcode = onRememberBarcode,
                onAskGemini = onAskGemini,
                onSave = { name, kcal, grams, per100 ->
                    onAdd(name, kcal, grams, per100, day)
                    pickedProduct = null
                    pendingBarcode = null
                    formNotice = null
                    showAdd = false
                },
                onSaveFavorite = onSaveFavorite,
                onDeleteFavorite = onDeleteFavorite,
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (showWorkoutAdd) {
        FullScreenAddSheet(onDismiss = { showWorkoutAdd = false }) {
            WorkoutForm(
                types = workoutTypes,
                bodyKg = bodyKg,
                onCreateType = onCreateWorkoutType,
                onUpdateType = onUpdateWorkoutType,
                onDeleteType = onDeleteWorkoutType,
                onSave = { kind, minutes, kcal, amount, sets ->
                    onAddWorkout(kind, day, minutes, kcal, amount, sets)
                    showWorkoutAdd = false
                },
                onSaveCustom = { typeId, minutes, kcal, details ->
                    onAddCustomWorkout(typeId, day, minutes, kcal, details)
                    showWorkoutAdd = false
                },
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (showRange) {
        ModalBottomSheet(
            onDismissRequest = { showRange = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            RangeSheet(
                range = chartRange,
                months = availableMonths(entries, today, workouts.map { it.doneOn() }),
                onLast7 = {
                    chartRange = ChartRange.Last7
                    showRange = false
                },
                onLast30 = {
                    chartRange = ChartRange.Last30
                    showRange = false
                },
                onQuarter = {
                    chartRange = ChartRange.LastQuarter
                    showRange = false
                },
                onHalfYear = {
                    chartRange = ChartRange.LastHalfYear
                    showRange = false
                },
                onYear = {
                    chartRange = ChartRange.LastYear
                    showRange = false
                },
                onAllTime = {
                    chartRange = ChartRange.AllTime
                    showRange = false
                },
                onCustom = {
                    if (chartRange !is ChartRange.Months) {
                        val months = availableMonths(entries, today, workouts.map { it.doneOn() })
                        val initial = months.lastOrNull() ?: YearMonth.from(today)
                        chartRange = ChartRange.Months(setOf(initial))
                    }
                },
                onToggleMonth = { month ->
                    val current = (chartRange as? ChartRange.Months)?.months ?: emptySet()
                    val next = if (month in current) current - month else current + month
                    if (next.isNotEmpty()) chartRange = ChartRange.Months(next)
                }
            )
        }
    }
    }
}

private val BarBlack = Color(0xFF000000)
private val BarFace = Color(0xFF2A2A2A)
private val BarInk = Color(0xFFF4F4F4)
private val BarWhite = Color(0xFFFFFFFF)
private val BarDone = Color(0xFF61FF05)
private const val BarStripePx = 2
private const val BarPressPx = 1

@Composable
private fun AppBottomBar(selected: AppTab, onSelect: (AppTab) -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val prefs = remember { context.getSharedPreferences("calorie", Context.MODE_PRIVATE) }
    var order by remember { mutableStateOf(TabOrder.decode(prefs.getString(TabOrderKey, null))) }
    var shown by remember { mutableStateOf(order) }
    var pressing by remember { mutableStateOf<AppTab?>(null) }
    var dragging by remember { mutableStateOf<AppTab?>(null) }
    var dragX by remember { mutableFloatStateOf(0f) }
    val select by rememberUpdatedState(onSelect)
    val tabs = shown.mapNotNull { name -> AppTab.entries.find { it.name == name } }
    val topPad = (8.dp - with(density) { 5.toDp() }).coerceAtLeast(0.dp)
    val barWall = with(density) { BarStripePx.toDp() }
    val barWallShape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = barWall,
        bottomEnd = barWall
    )
    Box(
        Modifier
            .fillMaxWidth()
            .background(BarFace)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(top = topPad, bottom = 4.dp)
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth().padding(bottom = barWall)) {
                val slotPx = constraints.maxWidth / tabs.size.coerceAtLeast(1).toFloat()
                Row(
                    Modifier
                        .matchParentSize()
                        .offset(y = barWall)
                        .clip(barWallShape)
                ) {
                    tabs.forEach { tab ->
                        val lit = tab == selected || tab == pressing || tab == dragging
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(if (lit) BarDone else BarWhite)
                        )
                    }
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                val current = shown.mapNotNull { name -> AppTab.entries.find { it.name == name } }
                                if (current.isEmpty()) return@awaitEachGesture
                                val slot = size.width / current.size.toFloat()
                                fun indexAt(x: Float) = (x / slot).toInt().coerceIn(0, current.lastIndex)
                                val startIndex = indexAt(down.position.x)
                                val startTab = current[startIndex]
                                pressing = startTab
                                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                val finishedBeforeHold = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull true
                                        if (change.changedToUp() || !change.pressed) {
                                            if (indexAt(change.position.x) == startIndex) select(startTab)
                                            return@withTimeoutOrNull true
                                        }
                                    }
                                    true
                                }
                                if (finishedBeforeHold == true) {
                                    pressing = null
                                    return@awaitEachGesture
                                }
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                dragging = startTab
                                dragX = down.position.x
                                var live = current.toMutableList()
                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        change.consume()
                                        dragX = change.position.x
                                        val target = indexAt(dragX)
                                        val from = live.indexOf(startTab)
                                        if (from >= 0 && target != from) {
                                            live = TabOrder.move(live.map { it.name }, from, target)
                                                .mapNotNull { name -> AppTab.entries.find { it.name == name } }
                                                .toMutableList()
                                            shown = live.map { it.name }
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        }
                                        if (change.changedToUp() || !change.pressed) break
                                    }
                                } finally {
                                    order = live.map { it.name }
                                    shown = order
                                    prefs.edit().putString(TabOrderKey, TabOrder.encode(order)).apply()
                                    dragging = null
                                    pressing = null
                                }
                            }
                        }
                ) {
                    tabs.forEachIndexed { index, tab ->
                        val shift = if (tab == dragging) dragX - (index + 0.5f) * slotPx else 0f
                        BarSlice(
                            label = tab.label,
                            held = tab == pressing || tab == dragging,
                            first = index == 0,
                            last = index == tabs.lastIndex,
                            shiftX = shift,
                            raised = tab == dragging
                        )
                    }
                }
            }
        }
    }
}

private const val TabOrderKey = "tab_order"

@Composable
private fun RowScope.BarSlice(
    label: String,
    held: Boolean,
    first: Boolean,
    last: Boolean,
    shiftX: Float,
    raised: Boolean
) {
    val density = LocalDensity.current
    val press = with(density) { BarPressPx.toDp() }
    val drop by animateDpAsState(if (held) press else 0.dp, tween(160), label = "tab-press")
    val shape = RoundedCornerShape(
        topStart = if (first) 18.dp else 0.dp,
        topEnd = if (last) 18.dp else 0.dp
    )
    Box(
        Modifier
            .weight(1f)
            .zIndex(if (raised) 1f else 0f)
            .offset { IntOffset(shiftX.roundToInt(), 0) }
            .offset(y = drop)
            .clip(shape)
            .background(BarFace)
            .padding(start = 2.dp, top = 4.dp, end = 2.dp, bottom = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = BarInk,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullScreenAddSheet(
    onDismiss: () -> Unit,
    fromTop: Boolean = false,
    color: Color? = null,
    instant: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val screenPx = with(density) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
    val hidden = if (fromTop) -screenPx else screenPx
    val offsetY = remember { Animatable(if (instant || fromTop) 0f else hidden) }
    val drags = remember { Channel<Float>(Channel.UNLIMITED) }
    var closing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!fromTop && !instant) offsetY.animateTo(0f, tween(280))
    }
    LaunchedEffect(drags) {
        for (delta in drags) {
            if (closing) continue
            val next = offsetY.value + delta
            offsetY.snapTo(if (fromTop) next.coerceAtMost(0f) else next.coerceAtLeast(0f))
        }
    }

    fun close() {
        if (closing) return
        closing = true
        scope.launch {
            if (!instant) offsetY.animateTo(hidden, tween(180))
            onDismiss()
        }
    }

    BackHandler(onBack = ::close)

    Box(Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .offset {
                    val raw = offsetY.value.roundToInt()
                    val y = if (fromTop) raw.coerceAtMost(0) else raw.coerceAtLeast(0)
                    IntOffset(0, y)
                },
            color = color ?: MaterialTheme.colorScheme.background,
            contentColor = if (color == null) MaterialTheme.colorScheme.onBackground else Color.White
        ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            if (!fromTop) SheetHandle(fromTop = false, closing = closing, offsetY = offsetY, drags = drags, onClose = ::close)
            content()
            if (fromTop) SheetHandle(fromTop = true, closing = closing, offsetY = offsetY, drags = drags, onClose = ::close)
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColumnScope.SheetHandle(
    fromTop: Boolean,
    closing: Boolean,
    offsetY: Animatable<Float, *>,
    drags: Channel<Float>,
    onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (fromTop) Modifier.navigationBarsPadding() else Modifier)
            .height(28.dp)
            .pointerInput(closing, fromTop) {
                detectVerticalDragGestures(
                    onDragCancel = {
                        scope.launch {
                            if (!closing) offsetY.animateTo(0f, tween(180))
                        }
                    },
                    onDragEnd = {
                        val edge = with(density) { 72.dp.toPx() }
                        val past = if (fromTop) offsetY.value < -edge else offsetY.value > edge
                        if (past) onClose() else scope.launch {
                            if (!closing) offsetY.animateTo(0f, tween(180))
                        }
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        if (!closing) drags.trySend(dragAmount)
                    }
                )
            },
        contentAlignment = if (fromTop) Alignment.BottomCenter else Alignment.TopCenter
    ) {
        Box(
            Modifier
                .padding(top = if (fromTop) 0.dp else 6.dp, bottom = if (fromTop) 6.dp else 0.dp)
                .width(40.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0xFF8A8A8A))
        )
    }
}

@Composable
private fun AddFoodForm(
    initial: FoundProduct?,
    notice: String?,
    barcode: String?,
    favorites: List<Favorite>,
    foodBaseKey: String,
    onRememberBarcode: (String, String, Int) -> Unit,
    onAskGemini: suspend (String) -> GeminiAnswer,
    onSave: (String, Int, Int, Int) -> Unit,
    onSaveFavorite: (String, Int, Int) -> Unit,
    onDeleteFavorite: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var selected by remember(initial) { mutableStateOf(initial) }
    var pickedFavorite by remember { mutableStateOf<Favorite?>(null) }
    var showFavorites by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<FoundProduct>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var gramsText by remember { mutableStateOf("") }
    var per100Text by remember(initial) {
        mutableStateOf(initial?.kcalPer100g?.takeIf { it > 0 }?.toString().orEmpty())
    }
    var kcalText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var savedNote by remember { mutableStateOf<String?>(null) }
    var finishedQuery by remember { mutableStateOf("") }
    var onlineFailed by remember { mutableStateOf(false) }
    var keyRejected by remember { mutableStateOf(false) }
    var attribution by remember { mutableStateOf<String?>(null) }
    var askingGemini by remember { mutableStateOf(false) }
    var geminiNote by remember { mutableStateOf<String?>(null) }
    val geminiScope = rememberCoroutineScope()
    val fieldColors = calorieFieldColors()

    fun runSearch() {
        val query = name.trim()
        if (selected != null || pickedFavorite != null || query.length < 2) return
        geminiScope.launch {
            searching = true
            val found = FoodLookup.search(query, foodBaseKey)
            results = found.items
            onlineFailed = found.onlineFailed
            keyRejected = found.keyRejected
            attribution = found.attribution
            finishedQuery = query
            searching = false
        }
    }

    fun portionReady(): Triple<String, Int, Int>? {
        val grams = gramsText.toIntOrNull()
        val product = selected
        val favorite = pickedFavorite
        return when {
            product != null && grams != null && grams > 0 -> {
                val per100 = per100Text.toIntOrNull()
                if (per100 == null || per100 <= 0) return null
                Triple(product.name, grams, portionKcal(per100, grams))
            }
            favorite != null && grams != null && grams > 0 -> {
                val per100 = per100Text.toIntOrNull()
                val kcal = if (per100 != null && per100 > 0) {
                    portionKcal(per100, grams)
                } else {
                    favoritePortion(favorite, grams)
                }
                Triple(favorite.name, grams, kcal)
            }
            else -> null
        }
    }

    fun storedPer100(grams: Int, kcal: Int): Int {
        val typed = per100Text.toIntOrNull()
        if (typed != null && typed > 0) return typed
        if (grams <= 0 || kcal <= 0) return 0
        return (kcal * 100.0 / grams).roundToInt().coerceAtLeast(1)
    }

    fun manualPortion(): Triple<String, Int, Int>? {
        val clean = name.trim()
        val per100 = per100Text.toIntOrNull()
        val grams = gramsText.toIntOrNull()
        if (clean.isEmpty() || per100 == null || per100 <= 0 || grams == null || grams <= 0) return null
        return Triple(clean, grams, portionKcal(per100, grams))
    }

    fun submit() {
        val ready = portionReady()
        if (selected != null || pickedFavorite != null) {
            if (ready == null) {
                error = if (gramsText.toIntOrNull()?.let { it > 0 } == true) {
                    "Впиши калории на 100 г"
                } else {
                    "Впиши граммы"
                }
            } else {
                val per100 = per100Text.toIntOrNull()
                val code = barcode?.takeIf { it.isNotBlank() } ?: selected?.code
                if (selected != null && !code.isNullOrBlank() && per100 != null && per100 > 0) {
                    onRememberBarcode(code, name.trim().ifBlank { ready.first }, per100)
                }
                onSave(ready.first, ready.third, ready.second, storedPer100(ready.second, ready.third))
            }
            return
        }
        val fromPackage = manualPortion()
        val kcal = kcalText.toIntOrNull()
        when {
            name.isBlank() -> error = "Впиши название"
            fromPackage != null -> {
                val per100 = per100Text.toIntOrNull() ?: 0
                if (!barcode.isNullOrBlank() && per100 > 0) {
                    onRememberBarcode(barcode, fromPackage.first, per100)
                }
                onSave(
                    fromPackage.first,
                    fromPackage.third,
                    fromPackage.second,
                    storedPer100(fromPackage.second, fromPackage.third)
                )
            }
            kcal != null && kcal > 0 -> onSave(name.trim(), kcal, 0, 0)
            else -> error = "Впиши калории на 100 г и вес или сразу калории"
        }
    }

    if (showFavorites) {
        FavoritesPane(
            favorites = favorites,
            onBack = { showFavorites = false },
            onPick = { favorite ->
                pickedFavorite = favorite
                selected = null
                name = favorite.name
                if (favorite.grams > 0) {
                    gramsText = favorite.grams.toString()
                    per100Text = favoritePer100(favorite).toString()
                    kcalText = ""
                } else {
                    pickedFavorite = null
                    gramsText = ""
                    per100Text = ""
                    kcalText = favorite.kcal.toString()
                }
                savedNote = null
                error = null
                showFavorites = false
            },
            onDelete = onDeleteFavorite,
            modifier = modifier
        )
        return
    }

    val query = name.trim()
    val searchDone = !searching && selected == null && query.length >= 2 && finishedQuery == query
    val nothingFound = searchDone && results.isEmpty() && !onlineFailed
    val baseDown = searchDone && results.isEmpty() && onlineFailed
    val partialBase = searchDone && results.isNotEmpty() && onlineFailed
    val ready = portionReady() ?: manualPortion()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .imePadding()
    ) {
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 12.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        if (notice != null) {
            Text(
                text = notice,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
        }
        if (!barcode.isNullOrBlank() && initial == null) {
            Button(
                onClick = {
                    if (askingGemini) return@Button
                    askingGemini = true
                    geminiNote = null
                    geminiScope.launch {
                        val answer = onAskGemini(barcode)
                        askingGemini = false
                        val product = answer.product
                        geminiNote = when {
                            answer.keyMissing -> "Добавь ключ нейросети в настройках."
                            answer.keyRejected -> "Ключ нейросети не подошёл. Проверь его в настройках."
                            answer.failed -> "Нейросеть не ответила."
                            product != null -> {
                                name = product.name
                                per100Text = product.kcalPer100g.toString()
                                selected = null
                                pickedFavorite = null
                                error = null
                                "Нейросеть предлагает ${formatKcal(product.kcalPer100g)} ккал на 100 г. Сверь с упаковкой."
                            }
                            else -> "Нейросеть не уверена в этом коде."
                        }
                    }
                },
                enabled = !askingGemini,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface
                )
            ) {
                Text(
                    text = if (askingGemini) "Спрашиваю…" else "Спросить нейросеть",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            if (geminiNote != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = geminiNote.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(12.dp))
        }
        Button(
            onClick = { showFavorites = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface
            )
        ) {
            Text("Избранное", style = MaterialTheme.typography.bodyLarge)
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = name,
            onValueChange = {
                name = it.take(60)
                if (selected != null && it != selected?.name) selected = null
                if (pickedFavorite != null && it != pickedFavorite?.name) pickedFavorite = null
                results = emptyList()
                finishedQuery = ""
                searching = false
                savedNote = null
                error = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Название") },
            placeholder = { Text("Например, помидор") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = fieldColors,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { runSearch() })
        )
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { runSearch() },
            enabled = !searching,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface
            )
        ) {
            Text(if (searching) "Ищу…" else "Найти", style = MaterialTheme.typography.bodyLarge)
        }
        if (searching) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Ищу…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (nothingFound) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Ничего не нашлось. Впиши калории на 100 г и вес или сразу калории.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (baseDown) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "База продуктов не ответила. Впиши калории на 100 г и вес или сразу калории.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (keyRejected) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Ключ FoodBase не подошёл. Проверь его в настройках.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (!attribution.isNullOrBlank() && results.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = attribution.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (partialBase) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "База упаковок не ответила. Ниже обычные продукты.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        results.forEach { product ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        selected = product
                        pickedFavorite = null
                        name = product.name
                        gramsText = ""
                        per100Text = product.kcalPer100g.toString()
                        savedNote = null
                        results = emptyList()
                        error = null
                    }
                    .padding(vertical = 10.dp)
            ) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1
                )
                Text(
                    text = "${formatKcal(product.kcalPer100g)} ккал / 100 г",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        if (selected != null || pickedFavorite != null) {
            val favorite = pickedFavorite
            if (favorite != null) {
                if (ready != null) {
                    Text(
                        text = "${favorite.name} ${formatKcal(ready.third)} ккал",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${ready.second} г",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                }
                OutlinedTextField(
                    value = per100Text,
                    onValueChange = {
                        per100Text = it.filter(Char::isDigit).take(5)
                        error = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("На 100 г") },
                    suffix = { Text("ккал") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            } else if (selected != null) {
                OutlinedTextField(
                    value = per100Text,
                    onValueChange = {
                        per100Text = it.filter(Char::isDigit).take(5)
                        error = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("На 100 г") },
                    suffix = { Text("ккал") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = gramsText,
                onValueChange = {
                    gramsText = it.filter(Char::isDigit).take(4)
                    savedNote = null
                    error = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Граммы") },
                placeholder = { Text("150") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { submit() })
            )
            if (selected != null && ready != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${selected?.name.orEmpty()} ${formatKcal(ready.third)} ккал",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        } else {
            OutlinedTextField(
                value = per100Text,
                onValueChange = {
                    per100Text = it.filter(Char::isDigit).take(5)
                    error = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("На 100 г") },
                placeholder = { Text("250") },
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
                    savedNote = null
                    error = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Вес") },
                placeholder = { Text("150") },
                suffix = { Text("г") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            val fromPackage = manualPortion()
            if (fromPackage != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${formatKcal(fromPackage.third)} ккал",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = kcalText,
                onValueChange = {
                    kcalText = it.filter(Char::isDigit).take(5)
                    error = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Или сразу калории") },
                placeholder = { Text("180") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { submit() })
            )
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
        if (savedNote != null) {
            Text(
                text = savedNote.orEmpty(),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 16.dp)
                .navigationBarsPadding()
        ) {
            if (ready != null) {
                Button(
                    onClick = {
                        onSaveFavorite(ready.first, ready.second, ready.third)
                        savedNote = "Сохранено в избранном"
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
                    Text("В избранное", style = MaterialTheme.typography.bodyLarge)
                }
                Spacer(Modifier.height(8.dp))
            }
            Button(
                onClick = { submit() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface
                )
            ) {
                Text("Добавить", style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun FavoritesPane(
    favorites: List<Favorite>,
    onBack: () -> Unit,
    onPick: (Favorite) -> Unit,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    Column(modifier.fillMaxHeight()) {
        Row(
            modifier = Modifier.padding(start = 8.dp, end = 20.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "‹", fontSize = 32.sp, color = MaterialTheme.colorScheme.onBackground)
            }
            Text(
                text = "Избранное",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
        ) {
            if (favorites.isEmpty()) {
                Spacer(Modifier.height(24.dp))
                Text(
                    text = "Пока пусто. Добавь продукт звёздочкой или кнопкой «В избранное».",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            favorites.forEach { favorite ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPick(favorite) }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "${favorite.name} ${formatKcal(favorite.kcal)} ккал",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (favorite.grams > 0) {
                            Text(
                                text = "${favorite.grams} г",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = "убрать",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onDelete(favorite.id) }
                            .padding(8.dp)
                    )
                }
            }
        }
    }
}

private fun favoritePer100(favorite: Favorite): Int {
    if (favorite.grams <= 0) return 0
    return (favorite.kcal * 100.0 / favorite.grams).roundToInt().coerceAtLeast(1)
}

private fun favoritePortion(favorite: Favorite, grams: Int): Int {
    if (grams == favorite.grams) return favorite.kcal
    return (favorite.kcal * grams / favorite.grams.toDouble()).roundToInt().coerceAtLeast(1)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RangeSheet(
    range: ChartRange,
    months: List<YearMonth>,
    onLast7: () -> Unit,
    onLast30: () -> Unit,
    onQuarter: () -> Unit,
    onHalfYear: () -> Unit,
    onYear: () -> Unit,
    onAllTime: () -> Unit,
    onCustom: () -> Unit,
    onToggleMonth: (YearMonth) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
            .navigationBarsPadding()
    ) {
        Text("Период", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        RangeOption("Последние 7 дней", range is ChartRange.Last7, onLast7)
        RangeOption("Последний месяц", range is ChartRange.Last30, onLast30)
        RangeOption("Последний квартал", range is ChartRange.LastQuarter, onQuarter)
        RangeOption("Полгода", range is ChartRange.LastHalfYear, onHalfYear)
        RangeOption("Год", range is ChartRange.LastYear, onYear)
        RangeOption("Всё время", range is ChartRange.AllTime, onAllTime)
        RangeOption("Выбранный период", range is ChartRange.Months, onCustom)
        if (range is ChartRange.Months) {
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                months.forEach { month ->
                    val selected = month in range.months
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.inverseSurface
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable { onToggleMonth(month) }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = month.standaloneName(),
                            color = if (selected) {
                                MaterialTheme.colorScheme.inverseOnSurface
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Можно отметить несколько месяцев.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RangeOption(title: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline
                )
        )
        Spacer(Modifier.width(12.dp))
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
    }
}

@Preview(name = "Еда", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun DiaryPreview() {
    CalorieCountingTheme {
        CalorieScaffold(
            entries = sampleEntries(),
            goal = DefaultDailyGoal,
            openChart = false,
            onAdd = { _, _, _, _, _ -> },
            onDelete = {},
            onGoalChange = {}
        )
    }
}

@Preview(name = "График", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun ChartPreview() {
    CalorieCountingTheme {
        CalorieScaffold(
            entries = sampleEntries(),
            goal = DefaultDailyGoal,
            openChart = true,
            onAdd = { _, _, _, _, _ -> },
            onDelete = {},
            onGoalChange = {}
        )
    }
}

@Preview(
    name = "Тёмная тема",
    showBackground = true,
    widthDp = 390,
    heightDp = 844,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun DarkPreview() {
    CalorieCountingTheme {
        CalorieScaffold(
            entries = sampleEntries(),
            goal = DefaultDailyGoal,
            openChart = false,
            onAdd = { _, _, _, _, _ -> },
            onDelete = {},
            onGoalChange = {}
        )
    }
}
