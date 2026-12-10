package com.example.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class WeightUnit(val label: String) {
    KG("kg"),
    LB("lb")
}

enum class SetType(val id: String, val shortLabel: String, val displayName: String) {
    NORMAL("normal", "N", "Normal"),
    WARMUP("warmup", "I", "Isınma"),
    DROP("drop", "D", "Drop Set"),
    FAILURE("failure", "F", "Failure");

    fun next(): SetType {
        val entries = entries
        return entries[(entries.indexOf(this) + 1) % entries.size]
    }

    companion object {
        fun fromId(id: String): SetType = entries.find { it.id == id } ?: NORMAL
    }
}

data class Exercise(
    val id: String,
    val name: String,
    val muscle: String,
    val subMuscle: String,
    val equipment: String,
    val desc: String,
    val isCustom: Boolean = false
)

data class WorkoutSet(
    val weightKg: Double,
    val reps: Int,
    val type: SetType = SetType.NORMAL,
    val completed: Boolean = false
)

data class WorkoutExercise(
    val exerciseId: String,
    val sets: List<WorkoutSet>
)

data class WorkoutSession(
    val id: String,
    val name: String,
    val dateMillis: Long,
    val durationSec: Long,
    val notes: String,
    val exercises: List<WorkoutExercise>
) {
    fun totalVolumeKg(): Double = exercises.sumOf { ex ->
        ex.sets.filter { it.completed }.sumOf { it.weightKg * it.reps }
    }
}

data class ActiveWorkoutDraft(
    val name: String,
    val startedAtMillis: Long,
    val exercises: List<WorkoutExercise>
)

data class TemplateExercise(
    val exerciseId: String,
    val defaultSets: Int = 3,
    val targetReps: Int = 10
)

data class WorkoutTemplate(
    val id: String,
    val name: String,
    val exercises: List<TemplateExercise>
)

data class BodyMeasurement(
    val id: String,
    val dateMillis: Long,
    val weightKg: Double? = null,
    val waistCm: Double? = null,
    val chestCm: Double? = null,
    val armCm: Double? = null,
    val thighCm: Double? = null,
    val bodyFatPct: Double? = null
)

data class ExercisePR(
    val exerciseId: String,
    val name: String,
    val muscle: String,
    val weightKg: Double,
    val reps: Int,
    val estimated1RMKg: Double,
    val dateMillis: Long
)

// AI Coach Structured Models
data class OverloadTip(
    val exercise: String,
    val current: String,
    val nextTarget: String,
    val reason: String
)

data class AiAnalysisResult(
    val summary: String,
    val neglectedMuscles: List<String>,
    val overloadTips: List<OverloadTip>
)

data class AiProgramDay(
    val dayName: String,
    val exercises: List<TemplateExercise>
)

data class AiWeeklyProgram(
    val programTitle: String,
    val rationale: String,
    val days: List<AiProgramDay>
)

enum class Gender(val label: String) {
    MALE("Erkek"),
    FEMALE("Kadın")
}

data class BodyFatCalculationResult(
    val gender: Gender,
    val heightCm: Double,
    val weightKg: Double,
    val waistCm: Double,
    val neckCm: Double,
    val hipCm: Double?,
    val bodyFatPct: Double,
    val fatMassKg: Double,
    val leanMassKg: Double,
    val bmi: Double,
    val category: String
)

data class VisualFormAnalysisResult(
    val visualBodyFatEstimate: String,
    val postureAndSymmetry: String,
    val strongAreas: List<String>,
    val focusAreas: List<String>,
    val actionableTips: List<String>
)

data class ResearchSource(
    val title: String,
    val uri: String
)

data class ResearchArticle(
    val id: String,
    val title: String,
    val category: String,
    val summary: String,
    val fullContent: String,
    val keyTakeaways: List<String>,
    val evidenceLevel: String,
    val publishedInfo: String,
    val readMinutes: Int,
    val sources: List<ResearchSource> = emptyList(),
    val isCustomQuery: Boolean = false,
    val fetchedAtMillis: Long = System.currentTimeMillis(),
    val pmid: String = "",
    val originalTitle: String = "",
    val journal: String = "",
    val authors: String = "",
    val pubYear: String = "",
    val sourceDb: String = "PubMed",
    val abstractOriginal: String = "",
    val pubmedUrl: String = "",
    val scholarUrl: String = ""
)

val RESEARCH_CATEGORIES = listOf(
    "Tümü", "Hipertrofi", "Güç & Kuvvet", "Beslenme", "Toparlanma", "Kardiyo & Metabolizma"
)

fun calculateNavyBodyFat(
    gender: Gender,
    heightCm: Double,
    weightKg: Double,
    waistCm: Double,
    neckCm: Double,
    hipCm: Double?
): BodyFatCalculationResult? {
    if (heightCm <= 50.0 || weightKg <= 20.0 || waistCm <= neckCm + 2.0 || neckCm <= 15.0) return null
    val rawPct = if (gender == Gender.MALE) {
        495.0 / (1.0324 - 0.19077 * kotlin.math.log10(waistCm - neckCm) + 0.15456 * kotlin.math.log10(heightCm)) - 450.0
    } else {
        val hip = hipCm ?: return null
        if (waistCm + hip <= neckCm + 2.0) return null
        495.0 / (1.29579 - 0.35004 * kotlin.math.log10(waistCm + hip - neckCm) + 0.22100 * kotlin.math.log10(heightCm)) - 450.0
    }
    val pct = (rawPct.coerceIn(3.0, 55.0) * 10.0).roundToInt() / 10.0
    val fatMass = ((weightKg * (pct / 100.0)) * 10.0).roundToInt() / 10.0
    val leanMass = ((weightKg - fatMass) * 10.0).roundToInt() / 10.0
    val hMeters = heightCm / 100.0
    val bmi = ((weightKg / (hMeters * hMeters)) * 10.0).roundToInt() / 10.0
    val category = if (gender == Gender.MALE) {
        when {
            pct < 6.0 -> "Yarışma / Çok Düşük"
            pct < 14.0 -> "Atletik"
            pct < 18.0 -> "Fit"
            pct < 25.0 -> "Ortalama"
            else -> "Yüksek"
        }
    } else {
        when {
            pct < 14.0 -> "Yarışma / Çok Düşük"
            pct < 21.0 -> "Atletik"
            pct < 25.0 -> "Fit"
            pct < 32.0 -> "Ortalama"
            else -> "Yüksek"
        }
    }
    return BodyFatCalculationResult(
        gender = gender,
        heightCm = heightCm,
        weightKg = weightKg,
        waistCm = waistCm,
        neckCm = neckCm,
        hipCm = hipCm,
        bodyFatPct = pct,
        fatMassKg = fatMass,
        leanMassKg = leanMass,
        bmi = bmi,
        category = category
    )
}

// Helper Constants
val MUSCLE_FILTER_CHIPS = listOf(
    "Tümü", "Favoriler", "Göğüs", "Sırt", "Omuz", "Biceps", "Triceps", "Ön Kol",
    "Bacak", "Quadriceps", "Hamstring", "Kalça", "Baldır", "Karın/Core", "Kardiyo", "Tüm Vücut"
)

val MAIN_MUSCLE_GROUPS = listOf(
    "Göğüs", "Sırt", "Omuz", "Biceps", "Triceps", "Ön Kol", "Bacak", "Karın/Core", "Kardiyo", "Tüm Vücut"
)

val EQUIPMENT_FILTER_CHIPS = listOf(
    "Tümü", "Barbell", "Dumbbell", "Makine", "Kablo", "Vücut Ağırlığı", "Kettlebell", "Direnç Bandı"
)

// Formula & Conversion Utilities
private const val KG_TO_LB = 2.20462

fun toDisplayWeight(kg: Double, unit: WeightUnit): Double {
    val raw = if (unit == WeightUnit.LB) kg * KG_TO_LB else kg
    return (raw * 10.0).roundToInt() / 10.0
}

fun formatWeight(kg: Double, unit: WeightUnit): String {
    val valNum = toDisplayWeight(kg, unit)
    return if (valNum % 1.0 == 0.0) valNum.toInt().toString() else valNum.toString()
}

fun toKg(displayVal: Double, unit: WeightUnit): Double {
    return if (unit == WeightUnit.LB) ((displayVal / KG_TO_LB) * 100.0).roundToInt() / 100.0 else displayVal
}

/** Epley 1RM Formula: w * (1 + r / 30) */
fun calcEpley1RM(weightKg: Double, reps: Int): Double {
    if (weightKg <= 0.0 || reps <= 0) return 0.0
    if (reps == 1) return (weightKg * 10.0).roundToInt() / 10.0
    val est = weightKg * (1.0 + reps / 30.0)
    return (est * 10.0).roundToInt() / 10.0
}

fun formatDurationTimer(totalSeconds: Long): String {
    val s = totalSeconds.coerceAtLeast(0L)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", h, m, sec)
    } else {
        String.format(Locale.US, "%02d:%02d", m, sec)
    }
}

fun formatMinutesTr(totalSeconds: Long): String = "${(totalSeconds / 60.0).roundToInt()} dk"

fun toDateKey(millis: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return sdf.format(Date(millis))
}

fun formatTurkishShortDate(millis: Long): String {
    val sdf = SimpleDateFormat("d MMM", Locale("tr", "TR"))
    return sdf.format(Date(millis))
}

fun formatTurkishFullDate(millis: Long): String {
    val sdf = SimpleDateFormat("d MMMM yyyy", Locale("tr", "TR"))
    return sdf.format(Date(millis))
}

fun getWeekStartMillis(referenceMillis: Long = System.currentTimeMillis()): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = referenceMillis
    cal.firstDayOfWeek = Calendar.MONDAY
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
    val diff = if (dayOfWeek == Calendar.SUNDAY) -6 else Calendar.MONDAY - dayOfWeek
    cal.add(Calendar.DAY_OF_MONTH, diff)
    return cal.timeInMillis
}

fun getMonthStartMillis(referenceMillis: Long = System.currentTimeMillis(), monthOffset: Int = 0): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = referenceMillis
    cal.add(Calendar.MONTH, monthOffset)
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}
