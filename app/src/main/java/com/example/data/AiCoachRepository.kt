package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.model.AiAnalysisResult
import com.example.model.AiProgramDay
import com.example.model.AiWeeklyProgram
import com.example.model.BodyFatCalculationResult
import com.example.model.Exercise
import com.example.model.OverloadTip
import com.example.model.ResearchArticle
import com.example.model.ResearchSource
import com.example.model.TemplateExercise
import com.example.model.VisualFormAnalysisResult
import com.example.model.WeightUnit
import com.example.model.WorkoutSession
import com.example.model.formatMinutesTr
import com.example.model.formatWeight
import com.example.model.toDateKey
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GroundingMetadata
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "AiCoachRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class AiCoachRepository(
    private val pubMedRepo: PubMedRepository = PubMedRepository()
) {

    private val analysisSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "2-3 cümle Türkçe genel antrenman değerlendirmesi ve gelişim önerisi"),
            "neglectedMuscles" to Schema.array(
                items = Schema.string(),
                description = "İhmal edilen veya az çalışılan kas grupları listesi"
            ),
            "overloadTips" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "exercise" to Schema.string(description = "Hareket adı"),
                        "current" to Schema.string(description = "Mevcut ağırlık ve tekrar örn. 92.5 kg x 5"),
                        "nextTarget" to Schema.string(description = "Bir sonraki antrenman hedefi örn. 95 kg x 5"),
                        "reason" to Schema.string(description = "Kısa gerekçe")
                    )
                ),
                description = "Bir sonraki antrenman için ağırlık/tekrar artış önerileri"
            )
        )
    )

    private val programSchema = Schema.obj(
        properties = mapOf(
            "programTitle" to Schema.string(description = "Türkçe program başlığı"),
            "rationale" to Schema.string(description = "Bu programın neden uygun olduğunu açıklayan 2 cümlelik Türkçe özet"),
            "days" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "dayName" to Schema.string(description = "Antrenman günü başlığı örn. 1. Gün: İtiş (Göğüs & Omuz)"),
                        "exercises" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "exerciseId" to Schema.string(description = "Verilen listedeki tam hareket ID'si örn. ex-1"),
                                    "sets" to Schema.integer(description = "Set sayısı"),
                                    "reps" to Schema.integer(description = "Hedef tekrar sayısı")
                                )
                            )
                        )
                    )
                )
            )
        )
    )

    // Lazy models with explicit thinkingConfig & split failover
    private val primaryCommentModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackCommentModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    private fun analysisConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = analysisSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryAnalysisModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL, generationConfig = analysisConfig(ThinkingLevel.LOW))
    }
    private val fallbackAnalysisModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL, generationConfig = analysisConfig(ThinkingLevel.MINIMAL))
    }

    private fun programConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = programSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryProgramModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL, generationConfig = programConfig(ThinkingLevel.LOW))
    }
    private val fallbackProgramModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL, generationConfig = programConfig(ThinkingLevel.MINIMAL))
    }

    private val formAnalysisSchema = Schema.obj(
        properties = mapOf(
            "visualBodyFatEstimate" to Schema.string(description = "Görseldeki vücut yağ oranı gözlemi ve ölçülen % değerle tutarlılık yorumu (2 cümle)"),
            "postureAndSymmetry" to Schema.string(description = "Duruş (postür), omuz-bel oranı ve kas simetrisi analizi (2-3 cümle)"),
            "strongAreas" to Schema.array(
                items = Schema.string(),
                description = "Görselde gelişmiş veya öne çıkan kas grupları"
            ),
            "focusAreas" to Schema.array(
                items = Schema.string(),
                description = "Geliştirilmesi önerilen kas grupları veya form noktaları"
            ),
            "actionableTips" to Schema.array(
                items = Schema.string(),
                description = "Antrenman, kardiyo ve beslenme için 3-4 somut Türkçe öneri"
            )
        )
    )

    private fun formAnalysisConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = formAnalysisSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryFormModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL, generationConfig = formAnalysisConfig(ThinkingLevel.LOW))
    }
    private val fallbackFormModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL, generationConfig = formAnalysisConfig(ThinkingLevel.MINIMAL))
    }

    // Google Search Grounded Research Models (no responseSchema so Tool.googleSearch() runs natively)
    private fun researchConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryResearchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = researchConfig(ThinkingLevel.LOW),
            tools = listOf(Tool.googleSearch())
        )
    }
    private val fallbackResearchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = researchConfig(ThinkingLevel.MINIMAL),
            tools = listOf(Tool.googleSearch())
        )
    }

    private val primaryPlainTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = researchConfig(ThinkingLevel.LOW)
        )
    }
    private val fallbackPlainTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = researchConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateWeeklyComment(
        weekCount: Int,
        weeklyGoal: Int,
        weekDurationSec: Long,
        weekVolumeKg: Double,
        workedMuscles: List<String>,
        neglectedMuscles: List<String>,
        streakWeeks: Int,
        unit: WeightUnit
    ): String {
        val prompt = """
            Sen FitTrack uygulamasının deneyimli Türkçe fitness koçusun.
            Kullanıcıya haftalık özeti için 2-3 cümlelik kısa, samimi, motive edici ve somut bir değerlendirme yaz.
            Veriler:
            - Bu hafta tamamlanan antrenman: $weekCount / $weeklyGoal
            - Toplam süre: ${formatMinutesTr(weekDurationSec)}
            - Toplam kaldırılan hacim: ${formatWeight(weekVolumeKg, unit)} ${unit.label}
            - Çalışılan kas grupları: ${workedMuscles.joinToString(", ").ifEmpty { "Henüz yok" }}
            - Az çalışılan / ihmal edilen kaslar: ${neglectedMuscles.joinToString(", ").ifEmpty { "Yok (dengeli)" }}
            - Üst üste hedef serisi: $streakWeeks hafta
        """.trimIndent()

        return runWithFallback(primaryCommentModel, fallbackCommentModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString().trim().ifEmpty {
                throw IllegalStateException("Gemini boş yanıt döndürdü.")
            }
        }
    }

    suspend fun analyzeWorkouts(
        recentWorkouts: List<WorkoutSession>,
        exerciseMap: Map<String, Exercise>,
        neglectedMuscles: List<String>,
        unit: WeightUnit
    ): AiAnalysisResult {
        val logsJson = JSONArray()
        recentWorkouts.take(7).forEach { w ->
            val exArr = JSONArray()
            w.exercises.forEach { we ->
                val ex = exerciseMap[we.exerciseId]
                val setsDesc = we.sets.joinToString(", ") { "${formatWeight(it.weightKg, unit)}${unit.label}x${it.reps}" }
                exArr.put(JSONObject().apply {
                    put("hareket", ex?.name ?: we.exerciseId)
                    put("kas", ex?.muscle ?: "")
                    put("setler", setsDesc)
                })
            }
            logsJson.put(JSONObject().apply {
                put("tarih", toDateKey(w.dateMillis))
                put("ad", w.name)
                put("hareketler", exArr)
            })
        }

        val prompt = """
            Sen FitTrack uygulamasının profesyonel Türkçe fitness koçusun.
            Kullanıcının son antrenman verilerini analiz et:
            1) Genel gelişim ve toparlanma değerlendirmesi yap.
            2) Eksik / ihmal edilen kas gruplarını belirt (hesaplanan eksik bölgeler: ${neglectedMuscles.joinToString(", ").ifEmpty { "yok" }}).
            3) En önemli bileşik ve ana hareketler için bir sonraki antrenmanda hedeflenmesi gereken ağırlık/tekrar artış önerilerini sun (birim: ${unit.label}).
            Antrenman verileri: $logsJson
        """.trimIndent()

        val jsonStr = runWithFallback(primaryAnalysisModel, fallbackAnalysisModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        if (jsonStr.isBlank()) throw IllegalStateException("Model boş JSON döndürdü.")

        val obj = JSONObject(jsonStr)
        val neglectedArr = obj.optJSONArray("neglectedMuscles") ?: JSONArray()
        val neglected = (0 until neglectedArr.length()).map { neglectedArr.getString(it) }

        val tipsArr = obj.optJSONArray("overloadTips") ?: JSONArray()
        val tips = (0 until tipsArr.length()).map { i ->
            val t = tipsArr.getJSONObject(i)
            OverloadTip(
                exercise = t.getString("exercise"),
                current = t.getString("current"),
                nextTarget = t.getString("nextTarget"),
                reason = t.getString("reason")
            )
        }
        return AiAnalysisResult(
            summary = obj.getString("summary"),
            neglectedMuscles = neglected,
            overloadTips = tips
        )
    }

    suspend fun generateWeeklyProgram(
        goalText: String,
        daysPerWeek: Int,
        equipmentPref: String,
        catalog: List<Exercise>
    ): AiWeeklyProgram {
        val allowedCatalog = catalog.filter { ex ->
            when (equipmentPref) {
                "Vücut Ağırlığı" -> ex.equipment == "Vücut Ağırlığı"
                "Evde Sadece Dumbbell" -> ex.equipment in listOf("Dumbbell", "Vücut Ağırlığı")
                else -> true
            }
        }
        val catalogIdsStr = allowedCatalog.take(110).joinToString(", ") { "${it.id}:${it.name}(${it.muscle}/${it.equipment})" }

        val prompt = """
            Sen FitTrack uygulamasının uzman Türkçe antrenman programcısısın.
            Kullanıcı Hedefi: "$goalText"
            Haftalık Gün Sayısı: $daysPerWeek gün
            Ekipman Durumu: "$equipmentPref"

            Sadece aşağıdaki FitTrack hareket listesindeki geçerli `exerciseId` değerlerini kullanarak $daysPerWeek günlük dengeli bir haftalık program oluştur. Her gün için 4 ila 6 hareket seç.
            Hareket Listesi: $catalogIdsStr
        """.trimIndent()

        val jsonStr = runWithFallback(primaryProgramModel, fallbackProgramModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        if (jsonStr.isBlank()) throw IllegalStateException("Model boş JSON döndürdü.")

        val obj = JSONObject(jsonStr)
        val daysArr = obj.getJSONArray("days")
        val validIds = catalog.map { it.id }.toSet()

        val days = (0 until daysArr.length()).map { i ->
            val dObj = daysArr.getJSONObject(i)
            val exArr = dObj.getJSONArray("exercises")
            val exList = (0 until exArr.length()).mapNotNull { j ->
                val eObj = exArr.getJSONObject(j)
                val id = eObj.getString("exerciseId")
                if (id in validIds) {
                    TemplateExercise(
                        exerciseId = id,
                        defaultSets = eObj.optInt("sets", 3).coerceIn(1, 6),
                        targetReps = eObj.optInt("reps", 10).coerceIn(1, 60)
                    )
                } else null
            }
            AiProgramDay(dayName = dObj.getString("dayName"), exercises = exList)
        }

        return AiWeeklyProgram(
            programTitle = obj.getString("programTitle"),
            rationale = obj.getString("rationale"),
            days = days
        )
    }

    suspend fun analyzeBodyFormWithImage(
        bitmap: Bitmap,
        calcResult: BodyFatCalculationResult,
        unit: WeightUnit
    ): VisualFormAnalysisResult {
        val promptText = """
            Sen FitTrack uygulamasının uzman Türkçe fitness koçu ve fizik/form analistisin.
            Kullanıcı vücut ölçülerini girdi ve U.S. Navy formülü ile tahmini yağ oranı hesaplandı. Şimdi yüklediği fotoğrafı bu ölçülerle birlikte değerlendirerek detaylı ve yapıcı bir form analizi yap.

            Kullanıcı Ölçüm Özeti:
            - Cinsiyet: ${calcResult.gender.label}
            - Boy: ${calcResult.heightCm} cm
            - Kilo: ${formatWeight(calcResult.weightKg, unit)} ${unit.label}
            - Bel: ${calcResult.waistCm} cm, Boyun: ${calcResult.neckCm} cm${calcResult.hipCm?.let { ", Kalça: $it cm" } ?: ""}
            - Hesaplanan Tahmini Yağ Oranı: %${calcResult.bodyFatPct} (${calcResult.category})
            - Yağsız Kütle: ${formatWeight(calcResult.leanMassKg, unit)} ${unit.label}, VKİ: ${calcResult.bmi}

            Kurallar:
            - Eğer görsel net bir vücut/fitness fotoğrafı değilse veya duruş kısmen görünüyorsa bunu nazikçe belirt ama mevcut görselden yapabileceğin en faydalı duruş/simetri/fitness gözlemlerini sun.
            - Tıbbi teşhis koyma, yapıcı ve motive edici spor koçluğu dili kullan.
        """.trimIndent()

        val inputContent = content {
            image(bitmap)
            text(promptText)
        }

        val jsonStr = runWithFallback(primaryFormModel, fallbackFormModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(inputContent).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        if (jsonStr.isBlank()) throw IllegalStateException("Model boş form analizi döndürdü.")

        val obj = JSONObject(jsonStr)
        fun readStrList(key: String): List<String> {
            val arr = obj.optJSONArray(key) ?: return emptyList()
            return (0 until arr.length()).map { arr.getString(it) }
        }
        return VisualFormAnalysisResult(
            visualBodyFatEstimate = obj.getString("visualBodyFatEstimate"),
            postureAndSymmetry = obj.getString("postureAndSymmetry"),
            strongAreas = readStrList("strongAreas"),
            focusAreas = readStrList("focusAreas"),
            actionableTips = readStrList("actionableTips")
        )
    }

    suspend fun fetchCurrentFitnessArticles(categoryFilter: String = "Tümü"): List<ResearchArticle> {
        val pubMedQuery = when (categoryFilter) {
            "Hipertrofi" -> "(muscle hypertrophy[Title/Abstract] AND resistance training[Title/Abstract]) AND hasabstract[text]"
            "Güç & Kuvvet" -> "(strength training[Title/Abstract] OR maximal strength[Title/Abstract]) AND athletes AND hasabstract[text]"
            "Beslenme" -> "(sports nutrition[Title/Abstract] OR protein supplementation[Title/Abstract] OR creatine[Title/Abstract]) AND hasabstract[text]"
            "Toparlanma" -> "(exercise recovery[Title/Abstract] OR sleep[Title/Abstract]) AND resistance training AND hasabstract[text]"
            "Kardiyo & Metabolizma" -> "(high-intensity interval training[Title/Abstract] OR aerobic exercise[Title/Abstract]) AND metabolism AND hasabstract[text]"
            else -> "(resistance training hypertrophy OR sports nutrition protein OR exercise recovery) AND hasabstract[text]"
        }

        val papers = pubMedRepo.searchPapers(pubMedQuery, limit = 5)
            .filter { it.abstractText.isNotBlank() }
            .take(4)

        if (papers.isNotEmpty()) {
            return summarizePubMedPapers(papers, categoryFilter)
        }

        // Fallback to Google Search Grounding if PubMed/EuropePMC returned no hits
        return fetchWithGoogleSearchFallback(categoryFilter)
    }

    private suspend fun summarizePubMedPapers(
        papers: List<RawPubMedPaper>,
        categoryHint: String
    ): List<ResearchArticle> {
        val papersBlock = papers.mapIndexed { i, p ->
            """
            [PAPER_${i + 1}]
            PMID: ${p.pmid}
            JOURNAL: ${p.journal} (${p.pubYear})
            AUTHORS: ${p.authors}
            TITLE: ${p.title}
            ABSTRACT: ${p.abstractText.take(1600)}
            """.trimIndent()
        }.joinToString("\n\n")

        val prompt = """
            Sen FitTrack Spor Bilimleri Laboratuvarı'nın Türkçe baş araştırmacısısın.
            Aşağıda PubMed veritabanından canlı çekilmiş ${papers.size} gerçek hakemli makale yer alıyor. Her makale için Türkçe özet, bilimsel bulgular ve pratik uygulama analizi üret.
            Kategori ipucu: $categoryHint

            Makaleler:
            $papersBlock

            Yanıtını KESİNLİKLE aşağıdaki etiket formatında, girdi sırasıyla her makale için bir <ARTICLE> bloğu olacak şekilde ver:

            <ARTICLE>
            <PMID>İlgili makalenin PMID numarası</PMID>
            <TITLE>Makalenin anlaşılır ve bilimsel Türkçe başlığı</TITLE>
            <CATEGORY>Hipertrofi | Güç & Kuvvet | Beslenme | Toparlanma | Kardiyo & Metabolizma seçeneklerinden biri</CATEGORY>
            <EVIDENCE>Meta-Analiz | Sistematik Derleme | Klinik Çalışma | PubMed Araştırması</EVIDENCE>
            <READ_MIN>3</READ_MIN>
            <SUMMARY>Ana sayfada gösterilecek 2-3 cümlelik net Türkçe özet.</SUMMARY>
            <TAKEAWAY>Pratik bilimsel çıkarım 1</TAKEAWAY>
            <TAKEAWAY>Pratik bilimsel çıkarım 2</TAKEAWAY>
            <TAKEAWAY>Pratik bilimsel çıkarım 3</TAKEAWAY>
            <CONTENT>Çalışmanın amacı, örneklem/yöntem, temel sonuçları ve sporcuların antrenman/beslenmesinde nasıl kullanabileceğini anlatan 2-3 paragraflık Türkçe analiz.</CONTENT>
            </ARTICLE>
        """.trimIndent()

        val rawText = runWithFallback(primaryPlainTextModel, fallbackPlainTextModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }

        val parsed = parseTaggedArticles(rawText, sources = emptyList(), isCustomQuery = false)
        val paperByPmid = papers.associateBy { it.pmid }
        val now = System.currentTimeMillis()

        return if (parsed.isNotEmpty()) {
            parsed.mapIndexed { idx, art ->
                val raw = paperByPmid[art.pmid] ?: papers.getOrNull(idx)
                if (raw != null) {
                    val combinedSources = listOf(
                        ResearchSource("${raw.sourceDb} • PMID ${raw.pmid}", raw.pubmedUrl),
                        ResearchSource("Google Akademik'te Ara", raw.scholarUrl)
                    )
                    art.copy(
                        id = "pm-${raw.pmid}-$now",
                        publishedInfo = "${raw.journal} • ${raw.pubYear}",
                        pmid = raw.pmid,
                        originalTitle = raw.title,
                        journal = raw.journal,
                        authors = raw.authors,
                        pubYear = raw.pubYear,
                        sourceDb = raw.sourceDb,
                        abstractOriginal = raw.abstractText,
                        pubmedUrl = raw.pubmedUrl,
                        scholarUrl = raw.scholarUrl,
                        sources = combinedSources
                    )
                } else art
            }
        } else {
            // Minimal fallback mapping directly from PubMed metadata
            papers.map { raw ->
                ResearchArticle(
                    id = "pm-${raw.pmid}-$now",
                    title = raw.title,
                    category = categoryHint.takeIf { it != "Tümü" } ?: "Spor Bilimi",
                    summary = raw.abstractText.take(240) + if (raw.abstractText.length > 240) "..." else "",
                    fullContent = raw.abstractText,
                    keyTakeaways = emptyList(),
                    evidenceLevel = "PubMed Araştırması",
                    publishedInfo = "${raw.journal} • ${raw.pubYear}",
                    readMinutes = 3,
                    sources = listOf(
                        ResearchSource("${raw.sourceDb} • PMID ${raw.pmid}", raw.pubmedUrl),
                        ResearchSource("Google Akademik'te Ara", raw.scholarUrl)
                    ),
                    pmid = raw.pmid,
                    originalTitle = raw.title,
                    journal = raw.journal,
                    authors = raw.authors,
                    pubYear = raw.pubYear,
                    sourceDb = raw.sourceDb,
                    abstractOriginal = raw.abstractText,
                    pubmedUrl = raw.pubmedUrl,
                    scholarUrl = raw.scholarUrl
                )
            }
        }
    }

    private suspend fun fetchWithGoogleSearchFallback(categoryFilter: String): List<ResearchArticle> {
        val focusClause = if (categoryFilter == "Tümü") {
            "hipertrofi, kuvvet antrenmanı, spor beslenmesi, toparlanma/uyku ve kardiyo metabolizması"
        } else {
            categoryFilter
        }
        val prompt = """
            Sen FitTrack Spor Bilimleri Laboratuvarı'nın Türkçe baş araştırmacısısın.
            Google Arama aracını kullanarak 2025-2026 dönemine ait PubMed / Google Scholar üzerinde yayımlanmış ($focusClause odaklı) 4 güncel fitness araştırması bul ve Türkçe özetle.

            Yanıtını KESİNLİKLE aşağıdaki etiket formatında ver:
            <ARTICLE>
            <TITLE>Makalenin Türkçe başlığı</TITLE>
            <CATEGORY>$categoryFilter</CATEGORY>
            <EVIDENCE>Meta-Analiz | Sistematik Derleme | Klinik Çalışma</EVIDENCE>
            <PUBLISHED>2026 • PubMed / Spor Bilimleri</PUBLISHED>
            <READ_MIN>3</READ_MIN>
            <SUMMARY>2-3 cümlelik net Türkçe özet.</SUMMARY>
            <TAKEAWAY>Pratik çıkarım 1</TAKEAWAY>
            <TAKEAWAY>Pratik çıkarım 2</TAKEAWAY>
            <TAKEAWAY>Pratik çıkarım 3</TAKEAWAY>
            <CONTENT>3 paragraflık detaylı Türkçe araştırma incelemesi.</CONTENT>
            </ARTICLE>
        """.trimIndent()

        val (rawText, sources) = runWithFallback(primaryResearchModel, fallbackResearchModel) { model ->
            val sb = StringBuilder()
            var groundingMeta: GroundingMetadata? = null
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
                chunk.candidates.firstOrNull()?.groundingMetadata?.let { groundingMeta = it }
            }
            sb.toString() to extractWebSources(groundingMeta)
        }
        if (rawText.isBlank()) throw IllegalStateException("Güncel makaleler alınamadı.")
        return parseTaggedArticles(rawText, sources, isCustomQuery = false)
            .ifEmpty { throw IllegalStateException("Makale verisi çözümlenemedi.") }
    }

    suspend fun researchCustomTopic(topic: String): ResearchArticle {
        val cleanTopic = topic.trim()

        // 1. Convert Turkish/mixed topic to concise English PubMed query keywords
        val englishQuery = runCatching {
            val qPrompt = """
                Convert the following fitness/sports science topic into a concise 2 to 5 word English PubMed search query (no quotes, no boolean clutter, just key scientific terms).
                Topic: "$cleanTopic"
                Output ONLY the English query words.
            """.trimIndent()
            runWithFallback(primaryCommentModel, fallbackCommentModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(qPrompt).collect { sb.append(it.text.orEmpty()) }
                sb.toString().trim().replace("\"", "").lines().firstOrNull().orEmpty()
            }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: cleanTopic

        // 2. Search live PubMed / Europe PMC
        val pubMedHits = pubMedRepo.searchPapers(englishQuery, limit = 3)
            .filter { it.abstractText.isNotBlank() }

        val encodedTopic = java.net.URLEncoder.encode(cleanTopic, "UTF-8")
        val encodedEng = java.net.URLEncoder.encode(englishQuery, "UTF-8")
        val scholarSearchUrl = "https://scholar.google.com/scholar?q=$encodedEng"
        val pubMedSearchUrl = "https://pubmed.ncbi.nlm.nih.gov/?term=$encodedEng"

        if (pubMedHits.isNotEmpty()) {
            val topPaper = pubMedHits.first()
            val papersDigest = pubMedHits.mapIndexed { idx, p ->
                """
                [KAYNAK ${idx + 1}]
                PMID: ${p.pmid}
                Başlık: ${p.title}
                Dergi/Yıl: ${p.journal} (${p.pubYear})
                Özet: ${p.abstractText.take(1500)}
                """.trimIndent()
            }.joinToString("\n\n")

            val synthPrompt = """
                Sen FitTrack Spor Bilimleri Laboratuvarı'nın Türkçe baş araştırmacısısın.
                Kullanıcı şu konuda araştırma istedi: "$cleanTopic"

                PubMed'den çekilen gerçek hakemli çalışmalar aşağıdadır. Bu çalışmalara dayanarak kullanıcının sorusunu/başlığını bilimsel olarak yanıtlayan kapsamlı Türkçe araştırma özeti hazırla:

                $papersDigest

                Yanıtını KESİNLİKLE aşağıdaki etiket formatında ver:
                <ARTICLE>
                <TITLE>Araştırma başlığını yansıtan bilimsel Türkçe başlık</TITLE>
                <CATEGORY>Hipertrofi | Güç & Kuvvet | Beslenme | Toparlanma | Kardiyo & Metabolizma seçeneklerinden en uygunu</CATEGORY>
                <EVIDENCE>PubMed • Meta-Analiz / Klinik Sentez</EVIDENCE>
                <READ_MIN>4</READ_MIN>
                <SUMMARY>Konunun bilimsel cevabını veren 2-3 cümlelik net özet.</SUMMARY>
                <TAKEAWAY>Kanıta dayalı pratik çıkarım 1</TAKEAWAY>
                <TAKEAWAY>Kanıta dayalı pratik çıkarım 2</TAKEAWAY>
                <TAKEAWAY>Kanıta dayalı pratik çıkarım 3</TAKEAWAY>
                <TAKEAWAY>Kanıta dayalı pratik çıkarım 4</TAKEAWAY>
                <CONTENT>Fizyolojik mekanizmayı, çekilen PubMed çalışmalarının somut bulgularını ve antrenman/beslenme pratiğine nasıl uygulanacağını anlatan 3-4 paragraflık Türkçe inceleme.</CONTENT>
                </ARTICLE>
            """.trimIndent()

            val rawText = runWithFallback(primaryPlainTextModel, fallbackPlainTextModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(synthPrompt).collect { sb.append(it.text.orEmpty()) }
                sb.toString()
            }

            val allSources = buildList {
                pubMedHits.forEach { p ->
                    add(ResearchSource("PubMed PMID ${p.pmid}: ${p.journal}", p.pubmedUrl))
                }
                add(ResearchSource("Google Akademik: $englishQuery", scholarSearchUrl))
                add(ResearchSource("PubMed Arama: $englishQuery", pubMedSearchUrl))
            }.distinctBy { it.uri }

            val parsed = parseTaggedArticles(rawText, allSources, isCustomQuery = true).firstOrNull()
            if (parsed != null) {
                return parsed.copy(
                    publishedInfo = "${topPaper.journal} • ${topPaper.pubYear} (+${pubMedHits.size} PubMed çalışması)",
                    pmid = topPaper.pmid,
                    originalTitle = topPaper.title,
                    journal = topPaper.journal,
                    authors = topPaper.authors,
                    pubYear = topPaper.pubYear,
                    sourceDb = topPaper.sourceDb,
                    abstractOriginal = topPaper.abstractText,
                    pubmedUrl = topPaper.pubmedUrl,
                    scholarUrl = topPaper.scholarUrl
                )
            }
        }

        // Fallback to Google Search Grounding if PubMed yielded zero abstracts
        val fallbackPrompt = """
            Sen FitTrack Spor Bilimleri Laboratuvarı'nın Türkçe baş araştırmacısısın.
            Kullanıcı şu başlık/konu hakkında bilimsel araştırma istedi: "$cleanTopic"
            Google Arama aracını kullanarak Google Scholar / PubMed literatürünü tara ve Türkçe araştırma makalesi hazırla.

            Yanıtını KESİNLİKLE aşağıdaki etiket formatında ver:
            <ARTICLE>
            <TITLE>Araştırma konusunu yansıtan bilimsel Türkçe başlık</TITLE>
            <CATEGORY>Hipertrofi | Güç & Kuvvet | Beslenme | Toparlanma | Kardiyo & Metabolizma</CATEGORY>
            <EVIDENCE>Kanıta Dayalı Derleme</EVIDENCE>
            <PUBLISHED>Google Akademik / PubMed Taraması</PUBLISHED>
            <READ_MIN>4</READ_MIN>
            <SUMMARY>2-3 cümlelik net özet.</SUMMARY>
            <TAKEAWAY>Bilimsel bulgu 1</TAKEAWAY>
            <TAKEAWAY>Bilimsel bulgu 2</TAKEAWAY>
            <TAKEAWAY>Bilimsel bulgu 3</TAKEAWAY>
            <CONTENT>3-4 paragraflık detaylı Türkçe araştırma makalesi.</CONTENT>
            </ARTICLE>
        """.trimIndent()

        val (rawText, groundingSources) = runWithFallback(primaryResearchModel, fallbackResearchModel) { model ->
            val sb = StringBuilder()
            var groundingMeta: GroundingMetadata? = null
            model.generateContentStream(fallbackPrompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
                chunk.candidates.firstOrNull()?.groundingMetadata?.let { groundingMeta = it }
            }
            sb.toString() to extractWebSources(groundingMeta)
        }

        if (rawText.isBlank()) throw IllegalStateException("Araştırma sonucu boş döndü.")
        val combinedSources = (groundingSources + listOf(
            ResearchSource("Google Akademik'te Ara", "https://scholar.google.com/scholar?q=$encodedTopic"),
            ResearchSource("PubMed'de Ara", "https://pubmed.ncbi.nlm.nih.gov/?term=$encodedEng")
        )).distinctBy { it.uri }

        val parsed = parseTaggedArticles(rawText, combinedSources, isCustomQuery = true)
        return (parsed.firstOrNull() ?: ResearchArticle(
            id = "res-custom-${System.currentTimeMillis()}",
            title = cleanTopic,
            category = "Spor Bilimi",
            summary = rawText.lineSequence().firstOrNull { it.isNotBlank() }?.take(220) ?: cleanTopic,
            fullContent = rawText.trim(),
            keyTakeaways = emptyList(),
            evidenceLevel = "Bilimsel Araştırma",
            publishedInfo = "Google Akademik & PubMed",
            readMinutes = 3,
            sources = combinedSources,
            isCustomQuery = true
        )).copy(
            pubmedUrl = pubMedSearchUrl,
            scholarUrl = "https://scholar.google.com/scholar?q=$encodedTopic"
        )
    }

    private fun extractWebSources(meta: GroundingMetadata?): List<ResearchSource> {
        return meta?.groundingChunks
            ?.mapNotNull { chunk ->
                val web = chunk.web
                val uri = web?.uri
                if (!uri.isNullOrBlank()) {
                    ResearchSource(
                        title = web.title?.takeIf { it.isNotBlank() } ?: "Bilimsel Kaynak",
                        uri = uri
                    )
                } else null
            }
            ?.distinctBy { it.uri }
            .orEmpty()
    }

    private fun parseTaggedArticles(
        rawText: String,
        sources: List<ResearchSource>,
        isCustomQuery: Boolean
    ): List<ResearchArticle> {
        val articleRegex = Regex("<ARTICLE>(.*?)</ARTICLE>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val blocks = articleRegex.findAll(rawText).map { it.groupValues[1] }.toList()
        val effectiveBlocks = blocks.ifEmpty { listOf(rawText) }
        val now = System.currentTimeMillis()

        fun extractTag(block: String, tag: String): String {
            val r = Regex("<$tag>(.*?)</$tag>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
            return r.find(block)?.groupValues?.getOrNull(1)?.trim().orEmpty()
        }

        fun extractAllTags(block: String, tag: String): List<String> {
            val r = Regex("<$tag>(.*?)</$tag>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
            return r.findAll(block).mapNotNull { it.groupValues.getOrNull(1)?.trim()?.takeIf { s -> s.isNotEmpty() } }.toList()
        }

        return effectiveBlocks.mapIndexedNotNull { idx, block ->
            val pmid = extractTag(block, "PMID")
            val title = extractTag(block, "TITLE")
            val summary = extractTag(block, "SUMMARY")
            val content = extractTag(block, "CONTENT")
            if (title.isBlank() && content.isBlank()) return@mapIndexedNotNull null

            val category = extractTag(block, "CATEGORY").ifBlank { "Spor Bilimi" }
            val evidence = extractTag(block, "EVIDENCE").ifBlank { "Bilimsel Çalışma" }
            val published = extractTag(block, "PUBLISHED").ifBlank { "PubMed Güncel" }
            val readMin = extractTag(block, "READ_MIN").toIntOrNull()?.coerceIn(1, 15) ?: 3
            val takeaways = extractAllTags(block, "TAKEAWAY")

            ResearchArticle(
                id = "res-${now}-$idx",
                title = title.ifBlank { "Güncel Fitness Araştırması" },
                category = category,
                summary = summary.ifBlank { content.take(200) },
                fullContent = content.ifBlank { summary },
                keyTakeaways = takeaways,
                evidenceLevel = evidence,
                publishedInfo = published,
                readMinutes = readMin,
                sources = sources,
                isCustomQuery = isCustomQuery,
                fetchedAtMillis = now,
                pmid = pmid
            )
        }
    }
}
