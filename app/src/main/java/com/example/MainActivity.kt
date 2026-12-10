package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.WorkoutSession
import com.example.model.formatDurationTimer
import com.example.model.formatTurkishFullDate
import com.example.model.toDateKey
import com.example.ui.components.CalendarDayDetailDialog
import com.example.ui.components.FinishWorkoutDialog
import com.example.ui.components.PRCelebrationDialog
import com.example.ui.components.SettingsDialog
import com.example.ui.components.WeeklyReportDialog
import com.example.ui.components.labGridBackground
import com.example.ui.screens.AiCoachScreen
import com.example.ui.screens.ArticleReaderDialog
import com.example.ui.screens.BodyFormScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExerciseLibraryScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.ResearchScreen
import com.example.ui.screens.WorkoutScreen
import com.example.ui.theme.FitTrackTheme
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.viewmodel.AiUiState
import com.example.ui.viewmodel.FitTrackViewModel
import com.example.util.configureAppCheck
import kotlinx.coroutines.launch

enum class FitTrackTab(val label: String) {
    DASHBOARD("Ana Sayfa"),
    WORKOUT("Antrenman"),
    EXERCISES("Hareketler"),
    PROGRESS("İlerleme"),
    BODY_SCAN("Yağ & Form"),
    RESEARCH("Araştırmalar"),
    AI_COACH("AI Koç")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val viewModel: FitTrackViewModel = viewModel()
            FitTrackApp(viewModel = viewModel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FitTrackApp(viewModel: FitTrackViewModel) {
    val isDark by viewModel.isDark.collectAsStateWithLifecycle()
    val unit by viewModel.unit.collectAsStateWithLifecycle()
    val weeklyGoal by viewModel.weeklyGoal.collectAsStateWithLifecycle()
    val exercises by viewModel.exercises.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val workouts by viewModel.workouts.collectAsStateWithLifecycle()
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val measurements by viewModel.measurements.collectAsStateWithLifecycle()
    val activeWorkout by viewModel.activeWorkout.collectAsStateWithLifecycle()
    val elapsedSec by viewModel.elapsedSec.collectAsStateWithLifecycle()
    val restDurationSec by viewModel.restDurationSec.collectAsStateWithLifecycle()
    val restLeftSec by viewModel.restLeftSec.collectAsStateWithLifecycle()
    val restRunning by viewModel.restRunning.collectAsStateWithLifecycle()
    val autoRestEnabled by viewModel.autoRestEnabled.collectAsStateWithLifecycle()
    val restAlertBanner by viewModel.restAlertBanner.collectAsStateWithLifecycle()
    val dashboardStats by viewModel.dashboardStats.collectAsStateWithLifecycle()
    val weeklyCommentState by viewModel.weeklyCommentState.collectAsStateWithLifecycle()
    val analysisState by viewModel.analysisState.collectAsStateWithLifecycle()
    val programState by viewModel.programState.collectAsStateWithLifecycle()
    val bodyFatResult by viewModel.bodyFatResult.collectAsStateWithLifecycle()
    val formAnalysisState by viewModel.formAnalysisState.collectAsStateWithLifecycle()
    val selectedResearchCategory by viewModel.selectedResearchCategory.collectAsStateWithLifecycle()
    val researchArticlesState by viewModel.researchArticlesState.collectAsStateWithLifecycle()
    val customResearchState by viewModel.customResearchState.collectAsStateWithLifecycle()
    val customResearchHistory by viewModel.customResearchHistory.collectAsStateWithLifecycle()
    val homeFeaturedArticle by viewModel.homeFeaturedArticle.collectAsStateWithLifecycle()
    val homeArticleIsNew by viewModel.homeArticleIsNew.collectAsStateWithLifecycle()
    val selectedArticleForReading by viewModel.selectedArticleForReading.collectAsStateWithLifecycle()
    val newlyBrokenPRs by viewModel.newlyBrokenPRs.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(FitTrackTab.DASHBOARD) }
    var showExercisePicker by remember { mutableStateOf(false) }
    var showFinishDialog by remember { mutableStateOf(false) }
    var showWeeklyReport by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var selectedDayDetail by remember { mutableStateOf<Pair<String, List<WorkoutSession>>?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    // SAF JSON Export / Import Launchers (zero storage permissions needed)
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.exportBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { os ->
                    os.write(json.toByteArray(Charsets.UTF_8))
                }
                snackbarHostState.showSnackbar("JSON yedeği başarıyla dışa aktarıldı.")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!content.isNullOrBlank()) {
                    viewModel.importBackupJson(content)
                }
            }
        }
    }

    FitTrackTheme(darkTheme = isDark) {
        if (showExercisePicker && activeWorkout != null) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .labGridBackground(isDark)
                        .padding(top = 36.dp, bottom = 16.dp)
                ) {
                    ExerciseLibraryScreen(
                        exercises = exercises,
                        favoriteIds = favoriteIds,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onAddCustomExercise = viewModel::addCustomExercise,
                        pickerMode = true,
                        onPickExercise = { ex ->
                            viewModel.addExerciseToActiveWorkout(ex)
                            showExercisePicker = false
                        },
                        onClosePicker = { showExercisePicker = false }
                    )
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavigationRail = maxWidth >= 700.dp

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.92f),
                                titleContentColor = MaterialTheme.colorScheme.onBackground
                            ),
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(
                                                        MaterialTheme.colorScheme.primary,
                                                        MaterialTheme.colorScheme.secondary
                                                    )
                                                )
                                            )
                                    ) {
                                        Icon(
                                            Icons.Default.Bolt,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text("Fit", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                                    Text("Track", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "LAB",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(MaterialTheme.colorScheme.secondaryContainer)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            },
                            actions = {
                                if (activeWorkout != null && currentTab != FitTrackTab.WORKOUT) {
                                    Text(
                                        text = "● ${formatDurationTimer(elapsedSec)}",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                            .clickable { currentTab = FitTrackTab.WORKOUT }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                IconButton(onClick = viewModel::toggleTheme, modifier = Modifier.minimumInteractiveComponentSize()) {
                                    Icon(
                                        imageVector = if (isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                                        contentDescription = "Tema Değiştir"
                                    )
                                }
                                IconButton(onClick = { showSettings = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                    Icon(Icons.Default.Settings, contentDescription = "Ayarlar")
                                }
                            }
                        )
                    },
                    bottomBar = {
                        if (!useNavigationRail) {
                            FitTrackBottomBar(
                                currentTab = currentTab,
                                onSelectTab = { currentTab = it }
                            )
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .labGridBackground(isDark)
                            .padding(innerPadding)
                    ) {
                        if (useNavigationRail) {
                            FitTrackNavRail(
                                currentTab = currentTab,
                                onSelectTab = { currentTab = it }
                            )
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            when (currentTab) {
                                FitTrackTab.DASHBOARD -> DashboardScreen(
                                    stats = dashboardStats,
                                    workouts = workouts,
                                    weeklyGoal = weeklyGoal,
                                    unit = unit,
                                    weeklyCommentState = weeklyCommentState,
                                    homeFeaturedArticle = homeFeaturedArticle,
                                    homeArticleIsNew = homeArticleIsNew,
                                    researchLoading = researchArticlesState is AiUiState.Loading,
                                    onChangeGoal = viewModel::updateWeeklyGoal,
                                    onStartWorkoutClick = { currentTab = FitTrackTab.WORKOUT },
                                    onOpenWeeklyReport = { showWeeklyReport = true },
                                    onRefreshAiComment = viewModel::refreshWeeklyAiComment,
                                    onOpenArticle = viewModel::openArticleReader,
                                    onCycleOrRefreshArticle = viewModel::cycleHomeFeaturedArticle,
                                    onNavigateToResearch = { currentTab = FitTrackTab.RESEARCH }
                                )

                                FitTrackTab.WORKOUT -> WorkoutScreen(
                                    activeWorkout = activeWorkout,
                                    elapsedSec = elapsedSec,
                                    workouts = workouts,
                                    exercises = exercises,
                                    templates = templates,
                                    unit = unit,
                                    restDurationSec = restDurationSec,
                                    restLeftSec = restLeftSec,
                                    restRunning = restRunning,
                                    autoRestEnabled = autoRestEnabled,
                                    restAlertBanner = restAlertBanner,
                                    getPreviousExerciseSets = viewModel::getPreviousExerciseSets,
                                    onStartEmpty = viewModel::startEmptyWorkout,
                                    onStartFromTemplate = viewModel::startFromTemplate,
                                    onDeleteTemplate = viewModel::deleteTemplate,
                                    onCreateTemplate = viewModel::createTemplate,
                                    onUpdateWorkoutName = viewModel::updateActiveWorkoutName,
                                    onOpenExercisePicker = { showExercisePicker = true },
                                    onRemoveExercise = viewModel::removeExerciseFromActiveWorkout,
                                    onAddSet = viewModel::addSetToActiveExercise,
                                    onRemoveLastSet = viewModel::removeLastSetFromActiveExercise,
                                    onUpdateSet = viewModel::updateSet,
                                    onStartRest = viewModel::startRestTimer,
                                    onStopRest = viewModel::stopRestTimer,
                                    onToggleAutoRest = viewModel::toggleAutoRest,
                                    onOpenFinishModal = { showFinishDialog = true },
                                    onCancelWorkout = viewModel::cancelActiveWorkout
                                )

                                FitTrackTab.EXERCISES -> ExerciseLibraryScreen(
                                    exercises = exercises,
                                    favoriteIds = favoriteIds,
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onAddCustomExercise = viewModel::addCustomExercise
                                )

                                FitTrackTab.PROGRESS -> ProgressScreen(
                                    workouts = workouts,
                                    exercises = exercises,
                                    measurements = measurements,
                                    allPRs = remember(workouts, exercises) { viewModel.computeAllPRs() },
                                    unit = unit,
                                    onAddMeasurement = viewModel::addMeasurement,
                                    onDeleteMeasurement = viewModel::deleteMeasurement,
                                    onSelectCalendarDay = { key, dayList -> selectedDayDetail = key to dayList }
                                )

                                FitTrackTab.BODY_SCAN -> BodyFormScreen(
                                    measurements = measurements,
                                    unit = unit,
                                    bodyFatResult = bodyFatResult,
                                    formAnalysisState = formAnalysisState,
                                    onCalculateBodyFat = viewModel::calculateBodyFatAndOptionallyAnalyze,
                                    onRunFormAnalysis = { bmp -> viewModel.analyzeBodyFormWithImage(bmp) },
                                    onSaveToMeasurements = viewModel::saveBodyFatToMeasurements
                                )

                                FitTrackTab.RESEARCH -> ResearchScreen(
                                    selectedCategory = selectedResearchCategory,
                                    articlesState = researchArticlesState,
                                    customResearchState = customResearchState,
                                    customHistory = customResearchHistory,
                                    onSelectCategory = viewModel::selectResearchCategory,
                                    onRefreshArticles = { viewModel.refreshCurrentResearch() },
                                    onResearchTopic = viewModel::researchCustomTopic,
                                    onOpenArticle = viewModel::openArticleReader
                                )

                                FitTrackTab.AI_COACH -> AiCoachScreen(
                                    exercises = exercises,
                                    analysisState = analysisState,
                                    programState = programState,
                                    onAnalyzeWorkouts = viewModel::analyzeWorkoutsWithAi,
                                    onGenerateProgram = viewModel::generateWeeklyProgramWithAi,
                                    onSaveProgramAsTemplates = viewModel::saveAiProgramAsTemplates
                                )
                            }
                        }
                    }
                }
            }
        }

        // Modals
        selectedArticleForReading?.let { article ->
            ArticleReaderDialog(
                article = article,
                onDismiss = viewModel::closeArticleReader
            )
        }

        activeWorkout?.let { draft ->
            if (showFinishDialog) {
                FinishWorkoutDialog(
                    draft = draft,
                    elapsedSec = elapsedSec,
                    unit = unit,
                    onDismiss = { showFinishDialog = false },
                    onConfirm = { notes, saveAsTpl ->
                        viewModel.finishAndSaveWorkout(notes, saveAsTpl)
                        showFinishDialog = false
                        currentTab = FitTrackTab.DASHBOARD
                    }
                )
            }
        }

        if (newlyBrokenPRs.isNotEmpty()) {
            PRCelebrationDialog(
                prs = newlyBrokenPRs,
                unit = unit,
                onDismiss = viewModel::dismissPRModal
            )
        }

        if (showWeeklyReport) {
            WeeklyReportDialog(
                workouts = workouts,
                exercises = exercises,
                unit = unit,
                weeklyGoal = weeklyGoal,
                onDismiss = { showWeeklyReport = false }
            )
        }

        selectedDayDetail?.let { (_, dayList) ->
            val title = dayList.firstOrNull()?.let { formatTurkishFullDate(it.dateMillis) } ?: ""
            CalendarDayDetailDialog(
                dateTitle = title,
                dayWorkouts = dayList,
                exercises = exercises,
                unit = unit,
                onDismiss = { selectedDayDetail = null }
            )
        }

        if (showSettings) {
            SettingsDialog(
                isDark = isDark,
                unit = unit,
                onToggleTheme = viewModel::toggleTheme,
                onSelectUnit = viewModel::setWeightUnit,
                onExportJson = { exportLauncher.launch("fittrack-yedek-${toDateKey(System.currentTimeMillis())}.json") },
                onImportJson = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                onResetDemo = viewModel::resetToDemo,
                onDismiss = { showSettings = false }
            )
        }
    }
}

private fun tabIcon(tab: FitTrackTab, selected: Boolean): ImageVector = when (tab) {
    FitTrackTab.DASHBOARD -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
    FitTrackTab.WORKOUT -> if (selected) Icons.Filled.FitnessCenter else Icons.Outlined.FitnessCenter
    FitTrackTab.EXERCISES -> if (selected) Icons.Filled.MenuBook else Icons.Outlined.MenuBook
    FitTrackTab.PROGRESS -> if (selected) Icons.Filled.ShowChart else Icons.Outlined.ShowChart
    FitTrackTab.BODY_SCAN -> if (selected) Icons.Filled.AccessibilityNew else Icons.Outlined.AccessibilityNew
    FitTrackTab.RESEARCH -> if (selected) Icons.Filled.Science else Icons.Outlined.Science
    FitTrackTab.AI_COACH -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
}

@Composable
private fun FitTrackBottomBar(
    currentTab: FitTrackTab,
    onSelectTab: (FitTrackTab) -> Unit
) {
    val tabs = remember { FitTrackTab.entries }
    val listState = rememberLazyListState()
    val selectedIndex = tabs.indexOf(currentTab)

    LaunchedEffect(selectedIndex) {
        if (selectedIndex >= 0) {
            val visibleIndices = listState.layoutInfo.visibleItemsInfo.map { it.index }
            if (selectedIndex !in visibleIndices) {
                listState.animateScrollToItem((selectedIndex - 1).coerceAtLeast(0))
            }
        }
    }

    val scrollProgress by remember {
        derivedStateOf {
            val maxIndex = (tabs.size - 4).coerceAtLeast(1)
            val itemPx = (listState.layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: 240).coerceAtLeast(1).toFloat()
            val offsetFraction = listState.firstVisibleItemIndex +
                (listState.firstVisibleItemScrollOffset / itemPx).coerceIn(0f, 1f)
            (offsetFraction / maxIndex.toFloat()).coerceIn(0f, 1f)
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(width = 1.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            val containerWidth = maxWidth
            // Aynı anda tam 4 sekme ekrana sığar; diğer sekmeler yana kaydırılarak açılır
            val tabWidth = containerWidth / 4f

            Column(modifier = Modifier.fillMaxWidth()) {
                LazyRow(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 4.dp)
                        .testTag("bottom_nav_scroll_row"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsIndexed(tabs, key = { _, tab -> tab.name }) { _, tab ->
                        val selected = currentTab == tab
                        val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .width(tabWidth)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectTab(tab) }
                                .padding(vertical = 4.dp, horizontal = 2.dp)
                                .testTag("nav_tab_${tab.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .width(48.dp)
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                        else Color.Transparent
                                    )
                            ) {
                                Icon(
                                    imageVector = tabIcon(tab, selected),
                                    contentDescription = tab.label,
                                    tint = tint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = tab.label,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = tint
                            )
                        }
                    }
                }

                // Yana kaydırılabilir 4/7 sekme penceresi göstergesi
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp)
                        .padding(bottom = 5.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    val thumbWidthFraction = 4f / tabs.size.toFloat()
                    val availableBarWidth = (containerWidth - 64.dp).coerceAtLeast(48.dp)
                    val thumbOffset = availableBarWidth * (1f - thumbWidthFraction) * scrollProgress
                    Box(
                        modifier = Modifier
                            .padding(start = thumbOffset)
                            .fillMaxWidth(thumbWidthFraction)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.secondary
                                    )
                                )
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun FitTrackNavRail(
    currentTab: FitTrackTab,
    onSelectTab: (FitTrackTab) -> Unit
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
    ) {
        FitTrackTab.entries.forEach { tab ->
            val selected = currentTab == tab
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = { Icon(tabIcon(tab, selected), contentDescription = tab.label) },
                label = {
                    Text(
                        text = tab.label,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 10.sp
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                )
            )
        }
    }
}
