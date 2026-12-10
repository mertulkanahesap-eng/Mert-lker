package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiCoachRepository
import com.example.data.FitTrackDatabase
import com.example.data.FitTrackRepository
import com.example.model.ActiveWorkoutDraft
import com.example.model.AiAnalysisResult
import com.example.model.AiWeeklyProgram
import com.example.model.BodyFatCalculationResult
import com.example.model.BodyMeasurement
import com.example.model.Exercise
import com.example.model.ExercisePR
import com.example.model.Gender
import com.example.model.MAIN_MUSCLE_GROUPS
import com.example.model.ResearchArticle
import com.example.model.SetType
import com.example.model.TemplateExercise
import com.example.model.VisualFormAnalysisResult
import com.example.model.WeightUnit
import com.example.model.WorkoutExercise
import com.example.model.WorkoutSession
import com.example.model.WorkoutSet
import com.example.model.WorkoutTemplate
import com.example.model.calcEpley1RM
import com.example.model.calculateNavyBodyFat
import com.example.model.getMonthStartMillis
import com.example.model.getWeekStartMillis
import com.example.model.toDateKey
import com.example.util.TimerAlertHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private const val TAG = "FitTrackViewModel"

sealed interface AiUiState<out T> {
    data object Idle : AiUiState<Nothing>
    data object Loading : AiUiState<Nothing>
    data class Success<T>(val data: T) : AiUiState<T>
    data class Error(val message: String) : AiUiState<Nothing>
}

data class DashboardStats(
    val weekCount: Int = 0,
    val weekDurationSec: Long = 0L,
    val weekVolumeKg: Double = 0.0,
    val weekCountPct: Int = 0,
    val weekDurationPct: Int = 0,
    val weekVolumePct: Int = 0,
    val monthCount: Int = 0,
    val monthVolumeKg: Double = 0.0,
    val monthCountPct: Int = 0,
    val monthVolumePct: Int = 0,
    val weekWorkedMuscles: List<String> = emptyList(),
    val muscleSetCounts: Map<String, Int> = emptyMap(),
    val neglectedMuscles: List<String> = emptyList(),
    val streakWeeks: Int = 0
)

class FitTrackViewModel(application: Application) : AndroidViewModel(application) {

    private val db = FitTrackDatabase.getInstance(application)
    private val repo = FitTrackRepository(application, db.fitTrackDao())
    private val aiRepo = AiCoachRepository()

    private val _builtInExercises = MutableStateFlow<List<Exercise>>(emptyList())

    val exercises: StateFlow<List<Exercise>> = combine(
        _builtInExercises,
        repo.customExercisesFlow
    ) { builtIn, custom -> custom + builtIn }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteIds: StateFlow<Set<String>> = repo.favoriteIdsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val workouts: StateFlow<List<WorkoutSession>> = repo.workoutsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val templates: StateFlow<List<WorkoutTemplate>> = repo.templatesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val measurements: StateFlow<List<BodyMeasurement>> = repo.measurementsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isDark = MutableStateFlow(repo.isDarkTheme())
    val isDark: StateFlow<Boolean> = _isDark.asStateFlow()

    private val _unit = MutableStateFlow(repo.getWeightUnit())
    val unit: StateFlow<WeightUnit> = _unit.asStateFlow()

    private val _weeklyGoal = MutableStateFlow(repo.getWeeklyGoal())
    val weeklyGoal: StateFlow<Int> = _weeklyGoal.asStateFlow()

    // Active Workout & Elapsed Seconds
    private val _activeWorkout = MutableStateFlow<ActiveWorkoutDraft?>(repo.loadActiveDraft())
    val activeWorkout: StateFlow<ActiveWorkoutDraft?> = _activeWorkout.asStateFlow()

    private val _elapsedSec = MutableStateFlow(0L)
    val elapsedSec: StateFlow<Long> = _elapsedSec.asStateFlow()

    // Rest Timer
    private val _restDurationSec = MutableStateFlow(90)
    val restDurationSec: StateFlow<Int> = _restDurationSec.asStateFlow()

    private val _restLeftSec = MutableStateFlow(0)
    val restLeftSec: StateFlow<Int> = _restLeftSec.asStateFlow()

    private val _restRunning = MutableStateFlow(false)
    val restRunning: StateFlow<Boolean> = _restRunning.asStateFlow()

    private val _autoRestEnabled = MutableStateFlow(true)
    val autoRestEnabled: StateFlow<Boolean> = _autoRestEnabled.asStateFlow()

    private val _restAlertBanner = MutableStateFlow(false)
    val restAlertBanner: StateFlow<Boolean> = _restAlertBanner.asStateFlow()

    // PR Celebration state
    private val _newlyBrokenPRs = MutableStateFlow<List<ExercisePR>>(emptyList())
    val newlyBrokenPRs: StateFlow<List<ExercisePR>> = _newlyBrokenPRs.asStateFlow()

    // Status Toast / Snackbar message
    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    // AI States
    private val _weeklyCommentState = MutableStateFlow<AiUiState<String>>(AiUiState.Idle)
    val weeklyCommentState: StateFlow<AiUiState<String>> = _weeklyCommentState.asStateFlow()

    private val _analysisState = MutableStateFlow<AiUiState<AiAnalysisResult>>(AiUiState.Idle)
    val analysisState: StateFlow<AiUiState<AiAnalysisResult>> = _analysisState.asStateFlow()

    private val _programState = MutableStateFlow<AiUiState<AiWeeklyProgram>>(AiUiState.Idle)
    val programState: StateFlow<AiUiState<AiWeeklyProgram>> = _programState.asStateFlow()

    private val _bodyFatResult = MutableStateFlow<BodyFatCalculationResult?>(null)
    val bodyFatResult: StateFlow<BodyFatCalculationResult?> = _bodyFatResult.asStateFlow()

    private val _formAnalysisState = MutableStateFlow<AiUiState<VisualFormAnalysisResult>>(AiUiState.Idle)
    val formAnalysisState: StateFlow<AiUiState<VisualFormAnalysisResult>> = _formAnalysisState.asStateFlow()

    // Research Lab States
    private val _selectedResearchCategory = MutableStateFlow("Tümü")
    val selectedResearchCategory: StateFlow<String> = _selectedResearchCategory.asStateFlow()

    private val _researchArticlesState = MutableStateFlow<AiUiState<List<ResearchArticle>>>(AiUiState.Idle)
    val researchArticlesState: StateFlow<AiUiState<List<ResearchArticle>>> = _researchArticlesState.asStateFlow()

    private val _customResearchState = MutableStateFlow<AiUiState<ResearchArticle>>(AiUiState.Idle)
    val customResearchState: StateFlow<AiUiState<ResearchArticle>> = _customResearchState.asStateFlow()

    private val _customResearchHistory = MutableStateFlow<List<ResearchArticle>>(emptyList())
    val customResearchHistory: StateFlow<List<ResearchArticle>> = _customResearchHistory.asStateFlow()

    private val _homeFeaturedArticle = MutableStateFlow<ResearchArticle?>(null)
    val homeFeaturedArticle: StateFlow<ResearchArticle?> = _homeFeaturedArticle.asStateFlow()

    private val _homeArticleIsNew = MutableStateFlow(false)
    val homeArticleIsNew: StateFlow<Boolean> = _homeArticleIsNew.asStateFlow()

    private val _selectedArticleForReading = MutableStateFlow<ResearchArticle?>(null)
    val selectedArticleForReading: StateFlow<ResearchArticle?> = _selectedArticleForReading.asStateFlow()

    private var restTimerJob: Job? = null
    private var hasAutoFetchedWeeklyComment = false
    private var homeRotationIndex = 0

    val dashboardStats: StateFlow<DashboardStats> = combine(
        workouts,
        exercises,
        weeklyGoal
    ) { wList, exList, goal ->
        computeDashboardStats(wList, exList, goal)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())

    init {
        viewModelScope.launch {
            _builtInExercises.value = repo.loadBuiltInExercises()
            repo.ensureSeeded()
        }

        // Load cached research articles & auto-refresh if stale (> 4 hours) or empty
        val cachedArticles = repo.loadCachedResearchArticles()
        if (cachedArticles.isNotEmpty()) {
            _researchArticlesState.value = AiUiState.Success(cachedArticles)
            _homeFeaturedArticle.value = cachedArticles.firstOrNull()
        }
        val researchStaleMs = 4L * 3600L * 1000L
        val lastFetch = repo.getLastResearchFetchMillis()
        if (cachedArticles.isEmpty() || System.currentTimeMillis() - lastFetch > researchStaleMs) {
            refreshCurrentResearch(category = "Tümü", markAsNew = true)
        }

        // Elapsed workout ticker
        viewModelScope.launch {
            while (true) {
                val draft = _activeWorkout.value
                _elapsedSec.value = if (draft != null) {
                    ((System.currentTimeMillis() - draft.startedAtMillis) / 1000L).coerceAtLeast(0L)
                } else 0L
                delay(1000L)
            }
        }

        // Periodic Home research rotation & fresh check (every 75 seconds rotates summary; refreshes if stale)
        viewModelScope.launch {
            while (true) {
                delay(75_000L)
                val currentList = (_researchArticlesState.value as? AiUiState.Success)?.data.orEmpty()
                if (currentList.size > 1) {
                    homeRotationIndex = (homeRotationIndex + 1) % currentList.size
                    _homeFeaturedArticle.value = currentList[homeRotationIndex]
                    _homeArticleIsNew.value = true
                }
                if (System.currentTimeMillis() - repo.getLastResearchFetchMillis() > researchStaleMs &&
                    _researchArticlesState.value !is AiUiState.Loading
                ) {
                    refreshCurrentResearch(category = _selectedResearchCategory.value, markAsNew = true)
                }
            }
        }

        // Auto-fetch weekly Gemini comment once workouts & catalog are loaded
        viewModelScope.launch {
            combine(workouts, exercises) { w, e -> w.isNotEmpty() && e.isNotEmpty() }
                .collect { ready ->
                    if (ready && !hasAutoFetchedWeeklyComment) {
                        hasAutoFetchedWeeklyComment = true
                        refreshWeeklyAiComment()
                    }
                }
        }
    }

    private fun computeDashboardStats(
        wList: List<WorkoutSession>,
        exList: List<Exercise>,
        goal: Int
    ): DashboardStats {
        val now = System.currentTimeMillis()
        val curWeekStart = getWeekStartMillis(now)
        val prevWeekStart = curWeekStart - 7L * 24L * 3600L * 1000L

        val curMonthStart = getMonthStartMillis(now, 0)
        val prevMonthStart = getMonthStartMillis(now, -1)

        val curWeek = wList.filter { it.dateMillis >= curWeekStart }
        val prevWeek = wList.filter { it.dateMillis in prevWeekStart until curWeekStart }
        val curMonth = wList.filter { it.dateMillis >= curMonthStart }
        val prevMonth = wList.filter { it.dateMillis in prevMonthStart until curMonthStart }

        val cwDur = curWeek.sumOf { it.durationSec }
        val pwDur = prevWeek.sumOf { it.durationSec }
        val cwVol = curWeek.sumOf { it.totalVolumeKg() }
        val pwVol = prevWeek.sumOf { it.totalVolumeKg() }

        val cmVol = curMonth.sumOf { it.totalVolumeKg() }
        val pmVol = prevMonth.sumOf { it.totalVolumeKg() }

        fun pct(cur: Double, prev: Double): Int {
            if (prev <= 0.0) return if (cur > 0.0) 100 else 0
            return (((cur - prev) / prev) * 100.0).roundToInt()
        }

        val exMap = exList.associateBy { it.id }
        val weekMuscles = linkedSetOf<String>()
        curWeek.forEach { w ->
            w.exercises.forEach { we ->
                exMap[we.exerciseId]?.let { weekMuscles.add(it.muscle) }
            }
        }

        val muscleCounts = MAIN_MUSCLE_GROUPS.associateWith { 0 }.toMutableMap()
        val twoWeeksAgo = now - 14L * 24L * 3600L * 1000L
        wList.filter { it.dateMillis >= twoWeeksAgo }.forEach { w ->
            w.exercises.forEach { we ->
                val ex = exMap[we.exerciseId]
                if (ex != null && muscleCounts.containsKey(ex.muscle)) {
                    muscleCounts[ex.muscle] = (muscleCounts[ex.muscle] ?: 0) + we.sets.size.coerceAtLeast(1)
                }
            }
        }

        val coreTracked = listOf("Göğüs", "Sırt", "Omuz", "Biceps", "Triceps", "Bacak", "Karın/Core")
        val neglected = coreTracked.filter { (muscleCounts[it] ?: 0) < 2 }

        // Streak (consecutive weeks reaching weeklyGoal)
        var streak = 0
        var checkStart = curWeekStart
        if (curWeek.size < goal) {
            checkStart -= 7L * 24L * 3600L * 1000L
        }
        for (i in 0 until 52) {
            val wEnd = checkStart + 7L * 24L * 3600L * 1000L
            val cnt = wList.count { it.dateMillis in checkStart until wEnd }
            if (cnt >= goal) {
                streak++
                checkStart -= 7L * 24L * 3600L * 1000L
            } else {
                break
            }
        }

        return DashboardStats(
            weekCount = curWeek.size,
            weekDurationSec = cwDur,
            weekVolumeKg = cwVol,
            weekCountPct = pct(curWeek.size.toDouble(), prevWeek.size.toDouble()),
            weekDurationPct = pct(cwDur.toDouble(), pwDur.toDouble()),
            weekVolumePct = pct(cwVol, pwVol),
            monthCount = curMonth.size,
            monthVolumeKg = cmVol,
            monthCountPct = pct(curMonth.size.toDouble(), prevMonth.size.toDouble()),
            monthVolumePct = pct(cmVol, pmVol),
            weekWorkedMuscles = weekMuscles.toList(),
            muscleSetCounts = muscleCounts,
            neglectedMuscles = neglected,
            streakWeeks = streak
        )
    }

    // Settings
    fun toggleTheme() {
        val next = !_isDark.value
        _isDark.value = next
        repo.setDarkTheme(next)
    }

    fun setWeightUnit(newUnit: WeightUnit) {
        _unit.value = newUnit
        repo.setWeightUnit(newUnit)
    }

    fun updateWeeklyGoal(delta: Int) {
        val next = (_weeklyGoal.value + delta).coerceIn(1, 7)
        _weeklyGoal.value = next
        repo.setWeeklyGoal(next)
    }

    fun clearStatusMessage() { _statusMessage.value = null }

    // Exercise Library Actions
    fun toggleFavorite(exerciseId: String) {
        val currentlyFav = exerciseId in favoriteIds.value
        viewModelScope.launch { repo.toggleFavorite(exerciseId, currentlyFav) }
    }

    fun addCustomExercise(name: String, muscle: String, subMuscle: String, equipment: String, desc: String) {
        if (name.isBlank()) return
        val ex = Exercise(
            id = "custom-${System.currentTimeMillis()}",
            name = name.trim(),
            muscle = muscle,
            subMuscle = subMuscle.ifBlank { muscle },
            equipment = equipment,
            desc = desc.ifBlank { "Kullanıcı tarafından eklenen özel hareket." },
            isCustom = true
        )
        viewModelScope.launch {
            repo.addCustomExercise(ex)
            _statusMessage.value = "${ex.name} kütüphaneye eklendi."
        }
    }

    // Workout Session Management
    fun startEmptyWorkout() {
        val dayName = SimpleDateFormat("EEEE", Locale("tr", "TR")).format(Date())
            .replaceFirstChar { it.uppercase() }
        val draft = ActiveWorkoutDraft(
            name = "$dayName Antrenmanı",
            startedAtMillis = System.currentTimeMillis(),
            exercises = emptyList()
        )
        _activeWorkout.value = draft
        repo.saveActiveDraft(draft)
    }

    fun startFromTemplate(template: WorkoutTemplate) {
        val currentWorkouts = workouts.value
        val prefilled = template.exercises.map { item ->
            val prevSets = currentWorkouts.firstNotNullOfOrNull { w ->
                w.exercises.find { it.exerciseId == item.exerciseId }?.sets?.takeIf { it.isNotEmpty() }
            }
            val sets = List(item.defaultSets.coerceAtLeast(1)) { idx ->
                val ref = prevSets?.getOrNull(idx) ?: prevSets?.firstOrNull()
                WorkoutSet(
                    weightKg = ref?.weightKg ?: 0.0,
                    reps = ref?.reps ?: item.targetReps,
                    type = SetType.NORMAL,
                    completed = false
                )
            }
            WorkoutExercise(item.exerciseId, sets)
        }
        val draft = ActiveWorkoutDraft(
            name = template.name,
            startedAtMillis = System.currentTimeMillis(),
            exercises = prefilled
        )
        _activeWorkout.value = draft
        repo.saveActiveDraft(draft)
    }

    private fun updateDraft(transform: (ActiveWorkoutDraft) -> ActiveWorkoutDraft) {
        val cur = _activeWorkout.value ?: return
        val updated = transform(cur)
        _activeWorkout.value = updated
        repo.saveActiveDraft(updated)
    }

    fun updateActiveWorkoutName(name: String) {
        updateDraft { it.copy(name = name) }
    }

    fun addExerciseToActiveWorkout(exercise: Exercise) {
        val prevSets = workouts.value.firstNotNullOfOrNull { w ->
            w.exercises.find { it.exerciseId == exercise.id }?.sets?.takeIf { it.isNotEmpty() }
        }
        val initialSet = WorkoutSet(
            weightKg = prevSets?.firstOrNull()?.weightKg ?: 0.0,
            reps = prevSets?.firstOrNull()?.reps ?: 10,
            type = SetType.NORMAL,
            completed = false
        )
        updateDraft { draft ->
            draft.copy(exercises = draft.exercises + WorkoutExercise(exercise.id, listOf(initialSet)))
        }
    }

    fun removeExerciseFromActiveWorkout(exIdx: Int) {
        updateDraft { draft ->
            draft.copy(exercises = draft.exercises.filterIndexed { i, _ -> i != exIdx })
        }
    }

    fun addSetToActiveExercise(exIdx: Int) {
        updateDraft { draft ->
            val list = draft.exercises.toMutableList()
            val item = list.getOrNull(exIdx) ?: return@updateDraft draft
            val last = item.sets.lastOrNull() ?: WorkoutSet(0.0, 10)
            list[exIdx] = item.copy(sets = item.sets + last.copy(completed = false))
            draft.copy(exercises = list)
        }
    }

    fun removeLastSetFromActiveExercise(exIdx: Int) {
        updateDraft { draft ->
            val list = draft.exercises.toMutableList()
            val item = list.getOrNull(exIdx) ?: return@updateDraft draft
            if (item.sets.size <= 1) return@updateDraft draft
            list[exIdx] = item.copy(sets = item.sets.dropLast(1))
            draft.copy(exercises = list)
        }
    }

    fun updateSet(exIdx: Int, setIdx: Int, weightKg: Double? = null, reps: Int? = null, toggleComplete: Boolean = false, cycleType: Boolean = false) {
        var justCompleted = false
        updateDraft { draft ->
            val exList = draft.exercises.toMutableList()
            val exItem = exList.getOrNull(exIdx) ?: return@updateDraft draft
            val sets = exItem.sets.toMutableList()
            val st = sets.getOrNull(setIdx) ?: return@updateDraft draft
            val newCompleted = if (toggleComplete) !st.completed else st.completed
            if (toggleComplete && newCompleted) justCompleted = true
            sets[setIdx] = st.copy(
                weightKg = weightKg ?: st.weightKg,
                reps = reps ?: st.reps,
                type = if (cycleType) st.type.next() else st.type,
                completed = newCompleted
            )
            exList[exIdx] = exItem.copy(sets = sets)
            draft.copy(exercises = exList)
        }
        if (justCompleted && _autoRestEnabled.value) {
            startRestTimer(_restDurationSec.value)
        }
    }

    fun cancelActiveWorkout() {
        stopRestTimer()
        _activeWorkout.value = null
        repo.saveActiveDraft(null)
    }

    fun finishAndSaveWorkout(notes: String, saveAsTemplate: Boolean) {
        val draft = _activeWorkout.value ?: return
        val durationSec = ((System.currentTimeMillis() - draft.startedAtMillis) / 1000L).coerceAtLeast(60L)
        val cleanedExercises = draft.exercises.filter { it.sets.isNotEmpty() }
        val exMap = exercises.value.associateBy { it.id }

        // Detect Personal Records (PR) vs past workouts
        val prevBest1RM = mutableMapOf<String, Double>()
        workouts.value.forEach { w ->
            w.exercises.forEach { we ->
                we.sets.forEach { s ->
                    val est = calcEpley1RM(s.weightKg, s.reps)
                    if (est > (prevBest1RM[we.exerciseId] ?: 0.0)) {
                        prevBest1RM[we.exerciseId] = est
                    }
                }
            }
        }

        val brokenPRs = mutableListOf<ExercisePR>()
        val now = System.currentTimeMillis()
        cleanedExercises.forEach { we ->
            var bestSet: WorkoutSet? = null
            var best1RM = 0.0
            we.sets.filter { it.completed && it.weightKg > 0.0 && it.reps > 0 }.forEach { s ->
                val est = calcEpley1RM(s.weightKg, s.reps)
                if (est > best1RM) {
                    best1RM = est
                    bestSet = s
                }
            }
            val oldBest = prevBest1RM[we.exerciseId] ?: 0.0
            if (bestSet != null && oldBest > 0.0 && best1RM > oldBest) {
                val ex = exMap[we.exerciseId]
                brokenPRs.add(
                    ExercisePR(
                        exerciseId = we.exerciseId,
                        name = ex?.name ?: we.exerciseId,
                        muscle = ex?.muscle ?: "",
                        weightKg = bestSet!!.weightKg,
                        reps = bestSet!!.reps,
                        estimated1RMKg = best1RM,
                        dateMillis = now
                    )
                )
            }
        }

        val newSession = WorkoutSession(
            id = "w-$now",
            name = draft.name.trim().ifEmpty { "Antrenman" },
            dateMillis = now,
            durationSec = durationSec,
            notes = notes.trim(),
            exercises = cleanedExercises
        )

        viewModelScope.launch {
            repo.saveWorkout(newSession)
            if (saveAsTemplate && cleanedExercises.isNotEmpty()) {
                repo.saveTemplate(
                    WorkoutTemplate(
                        id = "tpl-$now",
                        name = newSession.name,
                        exercises = cleanedExercises.map {
                            TemplateExercise(it.exerciseId, it.sets.size, it.sets.firstOrNull()?.reps ?: 10)
                        }
                    )
                )
            }
            stopRestTimer()
            _activeWorkout.value = null
            repo.saveActiveDraft(null)
            if (brokenPRs.isNotEmpty()) {
                _newlyBrokenPRs.value = brokenPRs
            } else {
                _statusMessage.value = "Antrenman kaydedildi!"
            }
            // Refresh AI weekly summary after new workout
            refreshWeeklyAiComment()
        }
    }

    fun dismissPRModal() { _newlyBrokenPRs.value = emptyList() }

    // Rest Timer Controls
    fun setRestDuration(seconds: Int) {
        _restDurationSec.value = seconds.coerceIn(15, 300)
    }

    fun toggleAutoRest() { _autoRestEnabled.value = !_autoRestEnabled.value }

    fun startRestTimer(seconds: Int = _restDurationSec.value) {
        restTimerJob?.cancel()
        _restDurationSec.value = seconds
        _restLeftSec.value = seconds
        _restRunning.value = true
        _restAlertBanner.value = false
        restTimerJob = viewModelScope.launch {
            while (_restLeftSec.value > 0) {
                delay(1000L)
                _restLeftSec.value = (_restLeftSec.value - 1).coerceAtLeast(0)
            }
            _restRunning.value = false
            _restAlertBanner.value = true
            TimerAlertHelper.triggerRestCompleteAlert(getApplication())
            delay(4500L)
            _restAlertBanner.value = false
        }
    }

    fun stopRestTimer() {
        restTimerJob?.cancel()
        _restRunning.value = false
        _restLeftSec.value = 0
        _restAlertBanner.value = false
    }

    // Templates & Measurements
    fun createTemplate(name: String, exerciseIds: List<String>) {
        if (name.isBlank() || exerciseIds.isEmpty()) return
        val tpl = WorkoutTemplate(
            id = "tpl-${System.currentTimeMillis()}",
            name = name.trim(),
            exercises = exerciseIds.map { TemplateExercise(it, 3, 10) }
        )
        viewModelScope.launch { repo.saveTemplate(tpl) }
    }

    fun deleteTemplate(id: String) {
        viewModelScope.launch { repo.deleteTemplate(id) }
    }

    fun addMeasurement(m: BodyMeasurement) {
        viewModelScope.launch { repo.saveMeasurement(m) }
    }

    fun deleteMeasurement(id: String) {
        viewModelScope.launch { repo.deleteMeasurement(id) }
    }

    // Helper for previous reference sets in active workout
    fun getPreviousExerciseSets(exerciseId: String): List<WorkoutSet>? {
        return workouts.value.firstNotNullOfOrNull { w ->
            w.exercises.find { it.exerciseId == exerciseId }?.sets?.takeIf { it.isNotEmpty() }
        }
    }

    // Compute All PRs
    fun computeAllPRs(): List<ExercisePR> {
        val exMap = exercises.value.associateBy { it.id }
        val prMap = mutableMapOf<String, ExercisePR>()
        workouts.value.forEach { w ->
            w.exercises.forEach { we ->
                we.sets.forEach { s ->
                    if (s.weightKg > 0.0 && s.reps > 0) {
                        val est = calcEpley1RM(s.weightKg, s.reps)
                        val cur = prMap[we.exerciseId]
                        if (cur == null || est > cur.estimated1RMKg) {
                            val ex = exMap[we.exerciseId]
                            prMap[we.exerciseId] = ExercisePR(
                                exerciseId = we.exerciseId,
                                name = ex?.name ?: we.exerciseId,
                                muscle = ex?.muscle ?: "",
                                weightKg = s.weightKg,
                                reps = s.reps,
                                estimated1RMKg = est,
                                dateMillis = w.dateMillis
                            )
                        }
                    }
                }
            }
        }
        return prMap.values.sortedByDescending { it.estimated1RMKg }
    }

    // AI Features (Firebase AI Logic)
    fun refreshWeeklyAiComment() {
        viewModelScope.launch {
            _weeklyCommentState.value = AiUiState.Loading
            try {
                val st = computeDashboardStats(workouts.value, exercises.value, _weeklyGoal.value)
                val text = aiRepo.generateWeeklyComment(
                    weekCount = st.weekCount,
                    weeklyGoal = _weeklyGoal.value,
                    weekDurationSec = st.weekDurationSec,
                    weekVolumeKg = st.weekVolumeKg,
                    workedMuscles = st.weekWorkedMuscles,
                    neglectedMuscles = st.neglectedMuscles,
                    streakWeeks = st.streakWeeks,
                    unit = _unit.value
                )
                _weeklyCommentState.value = AiUiState.Success(text)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Weekly AI comment timed out", e)
                _weeklyCommentState.value = AiUiState.Error("Gemini yanıt süresi aşıldı. Lütfen tekrar deneyin.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Weekly AI comment failed", e)
                _weeklyCommentState.value = AiUiState.Error(e.localizedMessage ?: "AI yorumu alınamadı.")
            }
        }
    }

    fun analyzeWorkoutsWithAi() {
        val currentWorkouts = workouts.value
        if (currentWorkouts.isEmpty()) {
            _analysisState.value = AiUiState.Error("Analiz için en az 1 kayıtlı antrenman gereklidir.")
            return
        }
        viewModelScope.launch {
            _analysisState.value = AiUiState.Loading
            try {
                val exMap = exercises.value.associateBy { it.id }
                val st = computeDashboardStats(currentWorkouts, exercises.value, _weeklyGoal.value)
                val result = aiRepo.analyzeWorkouts(
                    recentWorkouts = currentWorkouts,
                    exerciseMap = exMap,
                    neglectedMuscles = st.neglectedMuscles,
                    unit = _unit.value
                )
                _analysisState.value = AiUiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Workout AI analysis timed out", e)
                _analysisState.value = AiUiState.Error("Analiz zaman aşımına uğradı. Lütfen tekrar deneyin.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Workout AI analysis failed", e)
                _analysisState.value = AiUiState.Error(e.localizedMessage ?: "Analiz sırasında bir hata oluştu.")
            }
        }
    }

    fun generateWeeklyProgramWithAi(goalText: String, daysPerWeek: Int, equipmentPref: String) {
        viewModelScope.launch {
            _programState.value = AiUiState.Loading
            try {
                val program = aiRepo.generateWeeklyProgram(
                    goalText = goalText,
                    daysPerWeek = daysPerWeek,
                    equipmentPref = equipmentPref,
                    catalog = exercises.value
                )
                _programState.value = AiUiState.Success(program)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI program generation timed out", e)
                _programState.value = AiUiState.Error("Program oluşturma zaman aşımına uğradı. Tekrar deneyin.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI program generation failed", e)
                _programState.value = AiUiState.Error(e.localizedMessage ?: "Program oluşturulamadı.")
            }
        }
    }

    fun saveAiProgramAsTemplates(program: AiWeeklyProgram) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            program.days.forEachIndexed { idx, day ->
                if (day.exercises.isNotEmpty()) {
                    repo.saveTemplate(
                        WorkoutTemplate(
                            id = "tpl-ai-$now-$idx",
                            name = day.dayName,
                            exercises = day.exercises
                        )
                    )
                }
            }
            _statusMessage.value = "${program.days.size} gün antrenman şablonlarına kaydedildi!"
        }
    }

    fun calculateBodyFatAndOptionallyAnalyze(
        gender: Gender,
        heightCm: Double,
        weightKg: Double,
        waistCm: Double,
        neckCm: Double,
        hipCm: Double?,
        selectedBitmap: Bitmap?
    ): Boolean {
        val result = calculateNavyBodyFat(
            gender = gender,
            heightCm = heightCm,
            weightKg = weightKg,
            waistCm = waistCm,
            neckCm = neckCm,
            hipCm = hipCm
        ) ?: return false

        _bodyFatResult.value = result
        if (selectedBitmap != null) {
            analyzeBodyFormWithImage(selectedBitmap, result)
        } else {
            _formAnalysisState.value = AiUiState.Idle
        }
        return true
    }

    fun analyzeBodyFormWithImage(bitmap: Bitmap, calcResult: BodyFatCalculationResult? = _bodyFatResult.value) {
        val result = calcResult ?: return
        viewModelScope.launch {
            _formAnalysisState.value = AiUiState.Loading
            try {
                val analysis = aiRepo.analyzeBodyFormWithImage(
                    bitmap = bitmap,
                    calcResult = result,
                    unit = _unit.value
                )
                _formAnalysisState.value = AiUiState.Success(analysis)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Visual form analysis timed out", e)
                _formAnalysisState.value = AiUiState.Error("Görsel analizi zaman aşımına uğradı. Lütfen tekrar deneyin.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Visual form analysis failed", e)
                _formAnalysisState.value = AiUiState.Error(e.localizedMessage ?: "Görsel form analizi yapılamadı.")
            }
        }
    }

    fun saveBodyFatToMeasurements(result: BodyFatCalculationResult) {
        viewModelScope.launch {
            repo.saveMeasurement(
                BodyMeasurement(
                    id = "m-bf-${System.currentTimeMillis()}",
                    dateMillis = System.currentTimeMillis(),
                    weightKg = result.weightKg,
                    waistCm = result.waistCm,
                    bodyFatPct = result.bodyFatPct
                )
            )
            _statusMessage.value = "Yağ oranı (%${result.bodyFatPct}) ve ölçüler kaydedildi!"
        }
    }

    // Research Lab Actions
    fun selectResearchCategory(category: String) {
        if (_selectedResearchCategory.value == category) return
        _selectedResearchCategory.value = category
        refreshCurrentResearch(category = category, markAsNew = false)
    }

    fun refreshCurrentResearch(category: String = _selectedResearchCategory.value, markAsNew: Boolean = true) {
        viewModelScope.launch {
            val previousList = (_researchArticlesState.value as? AiUiState.Success)?.data
            _researchArticlesState.value = AiUiState.Loading
            try {
                val articles = aiRepo.fetchCurrentFitnessArticles(category)
                _researchArticlesState.value = AiUiState.Success(articles)
                if (articles.isNotEmpty()) {
                    repo.saveCachedResearchArticles(articles)
                    homeRotationIndex = 0
                    _homeFeaturedArticle.value = articles.first()
                    if (markAsNew) _homeArticleIsNew.value = true
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Fetching research articles timed out", e)
                if (!previousList.isNullOrEmpty()) {
                    _researchArticlesState.value = AiUiState.Success(previousList)
                    _statusMessage.value = "Güncel makaleler yenilenirken zaman aşımı oldu."
                } else {
                    _researchArticlesState.value = AiUiState.Error("Güncel makaleler alınırken zaman aşımı oldu. Tekrar deneyin.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Fetching research articles failed", e)
                if (!previousList.isNullOrEmpty()) {
                    _researchArticlesState.value = AiUiState.Success(previousList)
                    _statusMessage.value = e.localizedMessage ?: "Makaleler yenilenemedi."
                } else {
                    _researchArticlesState.value = AiUiState.Error(e.localizedMessage ?: "Güncel makaleler alınamadı.")
                }
            }
        }
    }

    fun researchCustomTopic(topic: String) {
        val clean = topic.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _customResearchState.value = AiUiState.Loading
            try {
                val article = aiRepo.researchCustomTopic(clean)
                _customResearchState.value = AiUiState.Success(article)
                _customResearchHistory.value = listOf(article) + _customResearchHistory.value.take(7)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Custom topic research timed out", e)
                _customResearchState.value = AiUiState.Error("Araştırma zaman aşımına uğradı. Lütfen tekrar deneyin.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Custom topic research failed", e)
                _customResearchState.value = AiUiState.Error(e.localizedMessage ?: "Araştırma yapılamadı.")
            }
        }
    }

    fun cycleHomeFeaturedArticle() {
        val currentList = (_researchArticlesState.value as? AiUiState.Success)?.data.orEmpty()
        if (currentList.size > 1) {
            homeRotationIndex = (homeRotationIndex + 1) % currentList.size
            _homeFeaturedArticle.value = currentList[homeRotationIndex]
            _homeArticleIsNew.value = false
        } else {
            refreshCurrentResearch(category = "Tümü", markAsNew = true)
        }
    }

    fun openArticleReader(article: ResearchArticle) {
        _homeArticleIsNew.value = false
        _selectedArticleForReading.value = article
    }

    fun closeArticleReader() {
        _selectedArticleForReading.value = null
    }

    // JSON Backup & Restore
    suspend fun exportBackupJson(): String = repo.exportAllAsJson()

    fun importBackupJson(json: String) {
        viewModelScope.launch {
            val res = repo.importFromJson(json)
            if (res.isSuccess) {
                _unit.value = repo.getWeightUnit()
                _weeklyGoal.value = repo.getWeeklyGoal()
                _statusMessage.value = res.getOrNull() ?: "Yedek yüklendi."
            } else {
                _statusMessage.value = "Yedek dosyası okunamadı: ${res.exceptionOrNull()?.localizedMessage}"
            }
        }
    }

    fun resetToDemo() {
        viewModelScope.launch {
            repo.resetToDemoData()
            _activeWorkout.value = null
            repo.saveActiveDraft(null)
            _statusMessage.value = "Demo verileri yeniden yüklendi."
            refreshWeeklyAiComment()
        }
    }

    fun workoutsOnDateKey(dateKey: String): List<WorkoutSession> =
        workouts.value.filter { toDateKey(it.dateMillis) == dateKey }
}
