package com.example.data

import android.content.Context
import com.example.model.ActiveWorkoutDraft
import com.example.model.BodyMeasurement
import com.example.model.Exercise
import com.example.model.SetType
import com.example.model.TemplateExercise
import com.example.model.WeightUnit
import com.example.model.WorkoutExercise
import com.example.model.WorkoutSession
import com.example.model.WorkoutSet
import com.example.model.WorkoutTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

class FitTrackRepository(
    private val context: Context,
    private val dao: FitTrackDao
) {
    private val prefs = context.getSharedPreferences("fittrack_prefs", Context.MODE_PRIVATE)

    val customExercisesFlow: Flow<List<Exercise>> = dao.observeCustomExercises().map { list ->
        list.map { Exercise(it.id, it.name, it.muscle, it.subMuscle, it.equipment, it.desc, isCustom = true) }
    }

    val favoriteIdsFlow: Flow<Set<String>> = dao.observeFavoriteIds().map { it.toSet() }

    val workoutsFlow: Flow<List<WorkoutSession>> = dao.observeWorkouts().map { list ->
        list.map { entity ->
            WorkoutSession(
                id = entity.id,
                name = entity.name,
                dateMillis = entity.dateMillis,
                durationSec = entity.durationSec,
                notes = entity.notes,
                exercises = decodeWorkoutExercises(entity.exercisesJson)
            )
        }
    }

    val templatesFlow: Flow<List<WorkoutTemplate>> = dao.observeTemplates().map { list ->
        list.map { entity ->
            WorkoutTemplate(
                id = entity.id,
                name = entity.name,
                exercises = decodeTemplateExercises(entity.exercisesJson)
            )
        }
    }

    val measurementsFlow: Flow<List<BodyMeasurement>> = dao.observeMeasurements().map { list ->
        list.map { entity ->
            BodyMeasurement(
                id = entity.id,
                dateMillis = entity.dateMillis,
                weightKg = entity.weightKg,
                waistCm = entity.waistCm,
                chestCm = entity.chestCm,
                armCm = entity.armCm,
                thighCm = entity.thighCm,
                bodyFatPct = entity.bodyFatPct
            )
        }
    }

    suspend fun loadBuiltInExercises(): List<Exercise> = withContext(Dispatchers.IO) {
        val jsonStr = context.assets.open("exercises.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(jsonStr)
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    Exercise(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        muscle = obj.getString("muscle"),
                        subMuscle = obj.optString("subMuscle", obj.getString("muscle")),
                        equipment = obj.getString("equipment"),
                        desc = obj.getString("desc"),
                        isCustom = false
                    )
                )
            }
        }
    }

    // Settings Preferences
    fun isDarkTheme(): Boolean = prefs.getBoolean("dark_theme", true)
    fun setDarkTheme(dark: Boolean) { prefs.edit().putBoolean("dark_theme", dark).apply() }

    fun getWeightUnit(): WeightUnit =
        if (prefs.getString("weight_unit", "kg") == "lb") WeightUnit.LB else WeightUnit.KG

    fun setWeightUnit(unit: WeightUnit) { prefs.edit().putString("weight_unit", unit.label).apply() }

    fun getWeeklyGoal(): Int = prefs.getInt("weekly_goal", 4).coerceIn(1, 7)
    fun setWeeklyGoal(goal: Int) { prefs.edit().putInt("weekly_goal", goal.coerceIn(1, 7)).apply() }

    // Active Workout Draft persistence so app restart doesn't lose active session
    fun loadActiveDraft(): ActiveWorkoutDraft? {
        val raw = prefs.getString("active_draft", null) ?: return null
        return try {
            val obj = JSONObject(raw)
            ActiveWorkoutDraft(
                name = obj.getString("name"),
                startedAtMillis = obj.getLong("startedAtMillis"),
                exercises = decodeWorkoutExercises(obj.getString("exercisesJson"))
            )
        } catch (_: Exception) {
            null
        }
    }

    fun saveActiveDraft(draft: ActiveWorkoutDraft?) {
        if (draft == null) {
            prefs.edit().remove("active_draft").apply()
        } else {
            val obj = JSONObject().apply {
                put("name", draft.name)
                put("startedAtMillis", draft.startedAtMillis)
                put("exercisesJson", encodeWorkoutExercises(draft.exercises))
            }
            prefs.edit().putString("active_draft", obj.toString()).apply()
        }
    }

    // Research Articles Cache (for periodic Home summaries & offline reading)
    fun getLastResearchFetchMillis(): Long = prefs.getLong("last_research_fetch_ms", 0L)

    fun saveCachedResearchArticles(articles: List<com.example.model.ResearchArticle>) {
        val arr = JSONArray()
        articles.forEach { a ->
            val srcArr = JSONArray()
            a.sources.forEach { s ->
                srcArr.put(JSONObject().apply {
                    put("title", s.title)
                    put("uri", s.uri)
                })
            }
            arr.put(JSONObject().apply {
                put("id", a.id)
                put("title", a.title)
                put("category", a.category)
                put("summary", a.summary)
                put("fullContent", a.fullContent)
                put("keyTakeaways", JSONArray(a.keyTakeaways))
                put("evidenceLevel", a.evidenceLevel)
                put("publishedInfo", a.publishedInfo)
                put("readMinutes", a.readMinutes)
                put("sources", srcArr)
                put("isCustomQuery", a.isCustomQuery)
                put("fetchedAtMillis", a.fetchedAtMillis)
                put("pmid", a.pmid)
                put("originalTitle", a.originalTitle)
                put("journal", a.journal)
                put("authors", a.authors)
                put("pubYear", a.pubYear)
                put("sourceDb", a.sourceDb)
                put("abstractOriginal", a.abstractOriginal)
                put("pubmedUrl", a.pubmedUrl)
                put("scholarUrl", a.scholarUrl)
            })
        }
        prefs.edit()
            .putString("cached_research_articles", arr.toString())
            .putLong("last_research_fetch_ms", System.currentTimeMillis())
            .apply()
    }

    fun loadCachedResearchArticles(): List<com.example.model.ResearchArticle> {
        val raw = prefs.getString("cached_research_articles", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val tkArr = o.optJSONArray("keyTakeaways") ?: JSONArray()
                val takeaways = (0 until tkArr.length()).map { tkArr.getString(it) }
                val srcArr = o.optJSONArray("sources") ?: JSONArray()
                val sources = (0 until srcArr.length()).map { idx ->
                    val so = srcArr.getJSONObject(idx)
                    com.example.model.ResearchSource(
                        title = so.optString("title", "Kaynak"),
                        uri = so.optString("uri", "")
                    )
                }.filter { it.uri.isNotBlank() }
                com.example.model.ResearchArticle(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    category = o.optString("category", "Spor Bilimi"),
                    summary = o.getString("summary"),
                    fullContent = o.getString("fullContent"),
                    keyTakeaways = takeaways,
                    evidenceLevel = o.optString("evidenceLevel", "Bilimsel Çalışma"),
                    publishedInfo = o.optString("publishedInfo", "Güncel Yayın"),
                    readMinutes = o.optInt("readMinutes", 3),
                    sources = sources,
                    isCustomQuery = o.optBoolean("isCustomQuery", false),
                    fetchedAtMillis = o.optLong("fetchedAtMillis", System.currentTimeMillis()),
                    pmid = o.optString("pmid", ""),
                    originalTitle = o.optString("originalTitle", ""),
                    journal = o.optString("journal", ""),
                    authors = o.optString("authors", ""),
                    pubYear = o.optString("pubYear", ""),
                    sourceDb = o.optString("sourceDb", "PubMed"),
                    abstractOriginal = o.optString("abstractOriginal", ""),
                    pubmedUrl = o.optString("pubmedUrl", ""),
                    scholarUrl = o.optString("scholarUrl", "")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    // CRUD Operations
    suspend fun addCustomExercise(exercise: Exercise) {
        dao.insertCustomExercise(
            CustomExerciseEntity(
                id = exercise.id,
                name = exercise.name,
                muscle = exercise.muscle,
                subMuscle = exercise.subMuscle,
                equipment = exercise.equipment,
                desc = exercise.desc
            )
        )
    }

    suspend fun toggleFavorite(exerciseId: String, currentlyFav: Boolean) {
        if (currentlyFav) dao.deleteFavorite(exerciseId)
        else dao.insertFavorite(FavoriteEntity(exerciseId))
    }

    suspend fun saveWorkout(session: WorkoutSession) {
        dao.insertWorkout(
            WorkoutEntity(
                id = session.id,
                name = session.name,
                dateMillis = session.dateMillis,
                durationSec = session.durationSec,
                notes = session.notes,
                exercisesJson = encodeWorkoutExercises(session.exercises)
            )
        )
    }

    suspend fun deleteWorkout(id: String) = dao.deleteWorkout(id)

    suspend fun saveTemplate(template: WorkoutTemplate) {
        dao.insertTemplate(
            TemplateEntity(
                id = template.id,
                name = template.name,
                exercisesJson = encodeTemplateExercises(template.exercises)
            )
        )
    }

    suspend fun deleteTemplate(id: String) = dao.deleteTemplate(id)

    suspend fun saveMeasurement(m: BodyMeasurement) {
        dao.insertMeasurement(
            MeasurementEntity(
                id = m.id,
                dateMillis = m.dateMillis,
                weightKg = m.weightKg,
                waistCm = m.waistCm,
                chestCm = m.chestCm,
                armCm = m.armCm,
                thighCm = m.thighCm,
                bodyFatPct = m.bodyFatPct
            )
        )
    }

    suspend fun deleteMeasurement(id: String) = dao.deleteMeasurement(id)

    // Initial Demo Seeding (only on very first launch)
    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (prefs.getBoolean("seeded_v1", false)) return@withContext
        seedDemoDataInternal()
        prefs.edit().putBoolean("seeded_v1", true).apply()
    }

    suspend fun resetToDemoData() = withContext(Dispatchers.IO) {
        dao.clearCustomExercises()
        dao.clearFavorites()
        dao.clearWorkouts()
        dao.clearTemplates()
        dao.clearMeasurements()
        seedDemoDataInternal()
    }

    private suspend fun seedDemoDataInternal() {
        val defaultFavs = listOf("ex-1", "ex-5", "ex-22", "ex-41", "ex-87", "ex-101")
        dao.insertFavorites(defaultFavs.map { FavoriteEntity(it) })

        val demoWorkouts = buildDemoWorkouts()
        dao.insertWorkouts(
            demoWorkouts.map { w ->
                WorkoutEntity(w.id, w.name, w.dateMillis, w.durationSec, w.notes, encodeWorkoutExercises(w.exercises))
            }
        )

        val demoTemplates = buildDemoTemplates()
        dao.insertTemplates(
            demoTemplates.mapIndexed { idx, t ->
                TemplateEntity(t.id, t.name, encodeTemplateExercises(t.exercises), System.currentTimeMillis() - idx * 1000L)
            }
        )

        val demoMeasurements = buildDemoMeasurements()
        dao.insertMeasurements(
            demoMeasurements.map { m ->
                MeasurementEntity(m.id, m.dateMillis, m.weightKg, m.waistCm, m.chestCm, m.armCm, m.thighCm, m.bodyFatPct)
            }
        )
    }

    // Full JSON Backup Export / Import
    suspend fun exportAllAsJson(): String = withContext(Dispatchers.IO) {
        val customEx = customExercisesFlow.first()
        val favs = favoriteIdsFlow.first()
        val workouts = workoutsFlow.first()
        val templates = templatesFlow.first()
        val measurements = measurementsFlow.first()

        val root = JSONObject()
        root.put("app", "FitTrack")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("unit", getWeightUnit().label)
        root.put("weeklyGoal", getWeeklyGoal())

        root.put("favorites", JSONArray(favs.toList()))

        val customArr = JSONArray()
        customEx.forEach { ex ->
            customArr.put(JSONObject().apply {
                put("id", ex.id); put("name", ex.name); put("muscle", ex.muscle)
                put("subMuscle", ex.subMuscle); put("equipment", ex.equipment); put("desc", ex.desc)
            })
        }
        root.put("customExercises", customArr)

        val wArr = JSONArray()
        workouts.forEach { w ->
            wArr.put(JSONObject().apply {
                put("id", w.id); put("name", w.name); put("dateMillis", w.dateMillis)
                put("durationSec", w.durationSec); put("notes", w.notes)
                put("exercises", JSONArray(encodeWorkoutExercises(w.exercises)))
            })
        }
        root.put("workouts", wArr)

        val tArr = JSONArray()
        templates.forEach { t ->
            tArr.put(JSONObject().apply {
                put("id", t.id); put("name", t.name)
                put("exercises", JSONArray(encodeTemplateExercises(t.exercises)))
            })
        }
        root.put("templates", tArr)

        val mArr = JSONArray()
        measurements.forEach { m ->
            mArr.put(JSONObject().apply {
                put("id", m.id); put("dateMillis", m.dateMillis)
                m.weightKg?.let { put("weightKg", it) }
                m.waistCm?.let { put("waistCm", it) }
                m.chestCm?.let { put("chestCm", it) }
                m.armCm?.let { put("armCm", it) }
                m.thighCm?.let { put("thighCm", it) }
                m.bodyFatPct?.let { put("bodyFatPct", it) }
            })
        }
        root.put("measurements", mArr)
        root.toString(2)
    }

    suspend fun importFromJson(jsonString: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject(jsonString)
            if (root.has("unit")) {
                setWeightUnit(if (root.getString("unit") == "lb") WeightUnit.LB else WeightUnit.KG)
            }
            if (root.has("weeklyGoal")) {
                setWeeklyGoal(root.getInt("weeklyGoal"))
            }

            if (root.has("favorites")) {
                val arr = root.getJSONArray("favorites")
                val items = (0 until arr.length()).map { FavoriteEntity(arr.getString(it)) }
                dao.clearFavorites()
                dao.insertFavorites(items)
            }
            if (root.has("customExercises")) {
                val arr = root.getJSONArray("customExercises")
                val items = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    CustomExerciseEntity(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        muscle = o.getString("muscle"),
                        subMuscle = o.optString("subMuscle", o.getString("muscle")),
                        equipment = o.getString("equipment"),
                        desc = o.optString("desc", "")
                    )
                }
                dao.clearCustomExercises()
                dao.insertCustomExercises(items)
            }
            if (root.has("workouts")) {
                val arr = root.getJSONArray("workouts")
                val items = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    WorkoutEntity(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        dateMillis = o.getLong("dateMillis"),
                        durationSec = o.getLong("durationSec"),
                        notes = o.optString("notes", ""),
                        exercisesJson = o.getJSONArray("exercises").toString()
                    )
                }
                dao.clearWorkouts()
                dao.insertWorkouts(items)
            }
            if (root.has("templates")) {
                val arr = root.getJSONArray("templates")
                val items = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    TemplateEntity(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        exercisesJson = o.getJSONArray("exercises").toString()
                    )
                }
                dao.clearTemplates()
                dao.insertTemplates(items)
            }
            if (root.has("measurements")) {
                val arr = root.getJSONArray("measurements")
                val items = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    MeasurementEntity(
                        id = o.getString("id"),
                        dateMillis = o.getLong("dateMillis"),
                        weightKg = if (o.has("weightKg")) o.getDouble("weightKg") else null,
                        waistCm = if (o.has("waistCm")) o.getDouble("waistCm") else null,
                        chestCm = if (o.has("chestCm")) o.getDouble("chestCm") else null,
                        armCm = if (o.has("armCm")) o.getDouble("armCm") else null,
                        thighCm = if (o.has("thighCm")) o.getDouble("thighCm") else null,
                        bodyFatPct = if (o.has("bodyFatPct")) o.getDouble("bodyFatPct") else null
                    )
                }
                dao.clearMeasurements()
                dao.insertMeasurements(items)
            }
            Result.success("Veriler başarıyla içe aktarıldı.")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // JSON Codecs
    private fun encodeWorkoutExercises(list: List<WorkoutExercise>): String {
        val arr = JSONArray()
        list.forEach { ex ->
            val setsArr = JSONArray()
            ex.sets.forEach { st ->
                setsArr.put(JSONObject().apply {
                    put("weightKg", st.weightKg)
                    put("reps", st.reps)
                    put("type", st.type.id)
                    put("completed", st.completed)
                })
            }
            arr.put(JSONObject().apply {
                put("exerciseId", ex.exerciseId)
                put("sets", setsArr)
            })
        }
        return arr.toString()
    }

    private fun decodeWorkoutExercises(json: String): List<WorkoutExercise> {
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val setsArr = obj.getJSONArray("sets")
                val sets = (0 until setsArr.length()).map { j ->
                    val s = setsArr.getJSONObject(j)
                    WorkoutSet(
                        weightKg = s.optDouble("weightKg", 0.0),
                        reps = s.optInt("reps", 0),
                        type = SetType.fromId(s.optString("type", "normal")),
                        completed = s.optBoolean("completed", true)
                    )
                }
                WorkoutExercise(obj.getString("exerciseId"), sets)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeTemplateExercises(list: List<TemplateExercise>): String {
        val arr = JSONArray()
        list.forEach { t ->
            arr.put(JSONObject().apply {
                put("exerciseId", t.exerciseId)
                put("defaultSets", t.defaultSets)
                put("targetReps", t.targetReps)
            })
        }
        return arr.toString()
    }

    private fun decodeTemplateExercises(json: String): List<TemplateExercise> {
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                TemplateExercise(
                    exerciseId = o.getString("exerciseId"),
                    defaultSets = o.optInt("defaultSets", 3),
                    targetReps = o.optInt("targetReps", 10)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    // Demo Data Builders
    private fun daysAgoMillis(daysAgo: Int, hour: Int = 18): Long {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, 15)
        cal.set(Calendar.SECOND, 0)
        return cal.timeInMillis
    }

    private fun buildDemoWorkouts(): List<WorkoutSession> = listOf(
        WorkoutSession(
            id = "w-demo-1",
            name = "Push (İtiş Günü)",
            dateMillis = daysAgoMillis(1, 18),
            durationSec = 3420,
            notes = "Bench press oldukça akıcıydı, son sette PR denedim.",
            exercises = listOf(
                WorkoutExercise("ex-1", listOf(WorkoutSet(80.0, 8, SetType.WARMUP, true), WorkoutSet(90.0, 6, SetType.NORMAL, true), WorkoutSet(92.5, 5, SetType.NORMAL, true))),
                WorkoutExercise("ex-5", listOf(WorkoutSet(30.0, 10, SetType.NORMAL, true), WorkoutSet(32.5, 8, SetType.NORMAL, true))),
                WorkoutExercise("ex-37", listOf(WorkoutSet(22.5, 10, SetType.NORMAL, true), WorkoutSet(25.0, 8, SetType.NORMAL, true))),
                WorkoutExercise("ex-41", listOf(WorkoutSet(12.5, 14, SetType.NORMAL, true), WorkoutSet(12.5, 12, SetType.DROP, true))),
                WorkoutExercise("ex-66", listOf(WorkoutSet(30.0, 12, SetType.NORMAL, true), WorkoutSet(35.0, 10, SetType.FAILURE, true)))
            )
        ),
        WorkoutSession(
            id = "w-demo-2",
            name = "Pull (Çekiş & Biceps)",
            dateMillis = daysAgoMillis(3, 19),
            durationSec = 3180,
            notes = "Sırt bağlantısı harika, lat pulldown'da ağırlık arttı.",
            exercises = listOf(
                WorkoutExercise("ex-22", listOf(WorkoutSet(65.0, 10, SetType.NORMAL, true), WorkoutSet(70.0, 8, SetType.NORMAL, true), WorkoutSet(70.0, 8, SetType.NORMAL, true))),
                WorkoutExercise("ex-19", listOf(WorkoutSet(75.0, 8, SetType.NORMAL, true), WorkoutSet(80.0, 8, SetType.NORMAL, true))),
                WorkoutExercise("ex-24", listOf(WorkoutSet(60.0, 12, SetType.NORMAL, true), WorkoutSet(65.0, 10, SetType.NORMAL, true))),
                WorkoutExercise("ex-53", listOf(WorkoutSet(35.0, 10, SetType.NORMAL, true), WorkoutSet(37.5, 8, SetType.NORMAL, true))),
                WorkoutExercise("ex-55", listOf(WorkoutSet(16.0, 12, SetType.NORMAL, true), WorkoutSet(16.0, 10, SetType.NORMAL, true)))
            )
        ),
        WorkoutSession(
            id = "w-demo-3",
            name = "Legs (Bacak & Core)",
            dateMillis = daysAgoMillis(5, 17),
            durationSec = 3600,
            notes = "Squat derinliği çok iyiydi.",
            exercises = listOf(
                WorkoutExercise("ex-87", listOf(WorkoutSet(90.0, 8, SetType.WARMUP, true), WorkoutSet(110.0, 6, SetType.NORMAL, true), WorkoutSet(115.0, 5, SetType.NORMAL, true))),
                WorkoutExercise("ex-101", listOf(WorkoutSet(90.0, 8, SetType.NORMAL, true), WorkoutSet(95.0, 8, SetType.NORMAL, true))),
                WorkoutExercise("ex-92", listOf(WorkoutSet(65.0, 12, SetType.NORMAL, true), WorkoutSet(70.0, 10, SetType.DROP, true))),
                WorkoutExercise("ex-121", listOf(WorkoutSet(80.0, 15, SetType.NORMAL, true), WorkoutSet(80.0, 15, SetType.NORMAL, true))),
                WorkoutExercise("ex-130", listOf(WorkoutSet(35.0, 15, SetType.NORMAL, true), WorkoutSet(40.0, 12, SetType.NORMAL, true)))
            )
        ),
        WorkoutSession(
            id = "w-demo-4",
            name = "Push (İtiş Günü)",
            dateMillis = daysAgoMillis(8, 18),
            durationSec = 3050,
            notes = "Geçen haftaki itiş antrenmanı.",
            exercises = listOf(
                WorkoutExercise("ex-1", listOf(WorkoutSet(80.0, 8, SetType.NORMAL, true), WorkoutSet(87.5, 6, SetType.NORMAL, true), WorkoutSet(87.5, 5, SetType.NORMAL, true))),
                WorkoutExercise("ex-5", listOf(WorkoutSet(27.5, 10, SetType.NORMAL, true), WorkoutSet(30.0, 9, SetType.NORMAL, true))),
                WorkoutExercise("ex-37", listOf(WorkoutSet(22.5, 9, SetType.NORMAL, true), WorkoutSet(22.5, 8, SetType.NORMAL, true))),
                WorkoutExercise("ex-66", listOf(WorkoutSet(30.0, 12, SetType.NORMAL, true)))
            )
        ),
        WorkoutSession(
            id = "w-demo-5",
            name = "Pull (Çekiş & Biceps)",
            dateMillis = daysAgoMillis(10, 19),
            durationSec = 2940,
            notes = "Barfiks tekrarı 1 arttı.",
            exercises = listOf(
                WorkoutExercise("ex-22", listOf(WorkoutSet(62.5, 10, SetType.NORMAL, true), WorkoutSet(67.5, 8, SetType.NORMAL, true))),
                WorkoutExercise("ex-19", listOf(WorkoutSet(72.5, 8, SetType.NORMAL, true), WorkoutSet(75.0, 8, SetType.NORMAL, true))),
                WorkoutExercise("ex-53", listOf(WorkoutSet(32.5, 10, SetType.NORMAL, true), WorkoutSet(35.0, 9, SetType.NORMAL, true)))
            )
        ),
        WorkoutSession(
            id = "w-demo-6",
            name = "Legs (Bacak)",
            dateMillis = daysAgoMillis(12, 17),
            durationSec = 3300,
            notes = "RDL sonrası hamstring çok iyi çalıştı.",
            exercises = listOf(
                WorkoutExercise("ex-87", listOf(WorkoutSet(105.0, 6, SetType.NORMAL, true), WorkoutSet(107.5, 5, SetType.NORMAL, true))),
                WorkoutExercise("ex-101", listOf(WorkoutSet(85.0, 8, SetType.NORMAL, true), WorkoutSet(90.0, 8, SetType.NORMAL, true))),
                WorkoutExercise("ex-104", listOf(WorkoutSet(50.0, 12, SetType.NORMAL, true), WorkoutSet(55.0, 10, SetType.NORMAL, true)))
            )
        ),
        WorkoutSession(
            id = "w-demo-7",
            name = "Üst Vücut Güç",
            dateMillis = daysAgoMillis(16, 18),
            durationSec = 2880,
            notes = "Temiz tekrarlar.",
            exercises = listOf(
                WorkoutExercise("ex-1", listOf(WorkoutSet(82.5, 6, SetType.NORMAL, true), WorkoutSet(85.0, 5, SetType.NORMAL, true))),
                WorkoutExercise("ex-19", listOf(WorkoutSet(70.0, 8, SetType.NORMAL, true), WorkoutSet(72.5, 8, SetType.NORMAL, true))),
                WorkoutExercise("ex-36", listOf(WorkoutSet(50.0, 8, SetType.NORMAL, true), WorkoutSet(52.5, 6, SetType.NORMAL, true)))
            )
        ),
        WorkoutSession(
            id = "w-demo-8",
            name = "Kardiyo & Core",
            dateMillis = daysAgoMillis(18, 18),
            durationSec = 2400,
            notes = "HIIT ve karın odak.",
            exercises = listOf(
                WorkoutExercise("ex-143", listOf(WorkoutSet(0.0, 20, SetType.NORMAL, true))),
                WorkoutExercise("ex-127", listOf(WorkoutSet(0.0, 60, SetType.NORMAL, true), WorkoutSet(0.0, 60, SetType.NORMAL, true))),
                WorkoutExercise("ex-131", listOf(WorkoutSet(0.0, 12, SetType.NORMAL, true), WorkoutSet(0.0, 10, SetType.NORMAL, true)))
            )
        ),
        WorkoutSession(
            id = "w-demo-9",
            name = "Full Body Başlangıç",
            dateMillis = daysAgoMillis(23, 18),
            durationSec = 3100,
            notes = "Form oturtma günü.",
            exercises = listOf(
                WorkoutExercise("ex-1", listOf(WorkoutSet(77.5, 8, SetType.NORMAL, true), WorkoutSet(80.0, 6, SetType.NORMAL, true))),
                WorkoutExercise("ex-87", listOf(WorkoutSet(95.0, 6, SetType.NORMAL, true), WorkoutSet(100.0, 6, SetType.NORMAL, true))),
                WorkoutExercise("ex-22", listOf(WorkoutSet(60.0, 10, SetType.NORMAL, true)))
            )
        )
    )

    private fun buildDemoTemplates(): List<WorkoutTemplate> = listOf(
        WorkoutTemplate(
            id = "tpl-push",
            name = "Push (Göğüs / Omuz / Triceps)",
            exercises = listOf(
                TemplateExercise("ex-1", 3, 8),
                TemplateExercise("ex-5", 3, 10),
                TemplateExercise("ex-37", 3, 10),
                TemplateExercise("ex-41", 3, 14),
                TemplateExercise("ex-66", 3, 12)
            )
        ),
        WorkoutTemplate(
            id = "tpl-pull",
            name = "Pull (Sırt / Biceps)",
            exercises = listOf(
                TemplateExercise("ex-22", 3, 10),
                TemplateExercise("ex-19", 3, 8),
                TemplateExercise("ex-24", 3, 12),
                TemplateExercise("ex-47", 3, 15),
                TemplateExercise("ex-53", 3, 10),
                TemplateExercise("ex-55", 3, 12)
            )
        ),
        WorkoutTemplate(
            id = "tpl-legs",
            name = "Legs (Bacak & Core)",
            exercises = listOf(
                TemplateExercise("ex-87", 3, 6),
                TemplateExercise("ex-101", 3, 8),
                TemplateExercise("ex-92", 3, 12),
                TemplateExercise("ex-104", 3, 12),
                TemplateExercise("ex-121", 3, 15),
                TemplateExercise("ex-130", 3, 15)
            )
        ),
        WorkoutTemplate(
            id = "tpl-fullbody",
            name = "Full Body (Tüm Vücut)",
            exercises = listOf(
                TemplateExercise("ex-87", 3, 8),
                TemplateExercise("ex-1", 3, 8),
                TemplateExercise("ex-19", 3, 8),
                TemplateExercise("ex-36", 3, 8),
                TemplateExercise("ex-127", 3, 45)
            )
        )
    )

    private fun buildDemoMeasurements(): List<BodyMeasurement> = listOf(
        BodyMeasurement("m-1", daysAgoMillis(35, 9), 80.4, 86.0, 102.0, 37.2, 58.0, 16.5),
        BodyMeasurement("m-2", daysAgoMillis(28, 9), 79.8, 85.2, 102.3, 37.4, 58.2, 16.0),
        BodyMeasurement("m-3", daysAgoMillis(21, 9), 79.3, 84.5, 102.5, 37.6, 58.5, 15.6),
        BodyMeasurement("m-4", daysAgoMillis(14, 9), 78.9, 83.8, 102.8, 37.9, 58.8, 15.2),
        BodyMeasurement("m-5", daysAgoMillis(7, 9),  78.5, 83.2, 103.1, 38.1, 59.0, 14.8),
        BodyMeasurement("m-6", daysAgoMillis(1, 9),  78.2, 82.6, 103.5, 38.4, 59.3, 14.4)
    )
}
