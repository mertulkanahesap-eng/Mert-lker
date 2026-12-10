package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ResearchArticle
import com.example.model.WeightUnit
import com.example.model.WorkoutSession
import com.example.model.formatMinutesTr
import com.example.model.formatWeight
import com.example.ui.components.LabSectionBadge
import com.example.ui.components.MuscleDonutChart
import com.example.ui.components.MuscleRadarChart
import com.example.ui.components.WeeklyGoalRing
import com.example.ui.components.labCardPattern
import com.example.ui.theme.AmberGold
import com.example.ui.theme.LabBlue
import com.example.ui.theme.LabViolet
import com.example.ui.theme.WarmOrange
import com.example.ui.viewmodel.AiUiState
import com.example.ui.viewmodel.DashboardStats

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    stats: DashboardStats,
    workouts: List<WorkoutSession>,
    weeklyGoal: Int,
    unit: WeightUnit,
    weeklyCommentState: AiUiState<String>,
    homeFeaturedArticle: ResearchArticle?,
    homeArticleIsNew: Boolean,
    researchLoading: Boolean,
    onChangeGoal: (Int) -> Unit,
    onStartWorkoutClick: () -> Unit,
    onOpenWeeklyReport: () -> Unit,
    onRefreshAiComment: () -> Unit,
    onOpenArticle: (ResearchArticle) -> Unit,
    onCycleOrRefreshArticle: () -> Unit,
    onNavigateToResearch: () -> Unit
) {
    var useRadarChart by remember { mutableStateOf(false) }

    val trackedMuscles = remember(stats.muscleSetCounts) {
        listOf("Göğüs", "Sırt", "Omuz", "Biceps", "Triceps", "Bacak", "Karın/Core")
            .map { it to (stats.muscleSetCounts[it] ?: 0) }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Haftalık Hedef Halkası + Seri Sayacı + Hızlı Başlat
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .labCardPattern(LabViolet, LabBlue)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        WeeklyGoalRing(completed = stats.weekCount, goal = weeklyGoal)

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(WarmOrange.copy(alpha = 0.16f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    Icons.Default.LocalFireDepartment,
                                    contentDescription = "Seri",
                                    tint = WarmOrange,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${stats.streakWeeks} Haftalık Seri",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = WarmOrange
                                )
                            }

                            Spacer(Modifier.height(6.dp))
                            Text("Haftalık İlerleme", style = MaterialTheme.typography.titleMedium)

                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "Hedef:",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.width(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Text(
                                        text = "−",
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier
                                            .clickable { onChangeGoal(-1) }
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                            .testTag("goal_minus_btn")
                                    )
                                    Text(
                                        text = "$weeklyGoal",
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                    Text(
                                        text = "+",
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier
                                            .clickable { onChangeGoal(1) }
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                            .testTag("goal_plus_btn")
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = onStartWorkoutClick,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                            modifier = Modifier.testTag("dashboard_start_workout_btn")
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "Antrenman Başlat", modifier = Modifier.size(20.dp))
                                Text("Başlat", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // 2. Haftalık & Aylık Özet Grid (+ % karşılaştırma)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        StatMetricCard(
                            title = "Haftalık Hacim",
                            value = "${formatWeight(stats.weekVolumeKg, unit)} ${unit.label}",
                            pctChange = stats.weekVolumePct,
                            modifier = Modifier.weight(1f)
                        )
                        StatMetricCard(
                            title = "Toplam Süre",
                            value = formatMinutesTr(stats.weekDurationSec),
                            pctChange = stats.weekDurationPct,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        StatMetricCard(
                            title = "Aylık Antrenman",
                            value = "${stats.monthCount} oturum",
                            pctChange = stats.monthCountPct,
                            modifier = Modifier.weight(1f)
                        )
                        StatMetricCard(
                            title = "Aylık Hacim",
                            value = "${formatWeight(stats.monthVolumeKg, unit)} ${unit.label}",
                            pctChange = stats.monthVolumePct,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 3. Çalışılan Kaslar + Haftalık Rapor Butonu
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Bu Hafta Çalışılan Kaslar",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            if (stats.weekWorkedMuscles.isEmpty()) {
                                Text("Henüz antrenman kaydı yok", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    stats.weekWorkedMuscles.forEach { muscle ->
                                        Text(
                                            text = muscle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(MaterialTheme.colorScheme.primaryContainer)
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = onOpenWeeklyReport,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("weekly_report_btn")
                        ) {
                            Icon(Icons.Default.Description, contentDescription = "Haftalık Rapor", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Rapor", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // 4. Gemini AI Haftalık Motive Edici Yorum Kartı
            item {
                val primary = MaterialTheme.colorScheme.primary
                val secondary = MaterialTheme.colorScheme.secondary
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(primary.copy(alpha = 0.16f), secondary.copy(alpha = 0.10f))
                            )
                        )
                        .labCardPattern(primary, secondary)
                        .border(1.dp, primary.copy(alpha = 0.38f), RoundedCornerShape(22.dp))
                        .padding(16.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = "Gemini AI", tint = primary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "GEMİNİ AI HAFTALIK YORUM",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = primary
                                )
                            }
                            TextButton(
                                onClick = onRefreshAiComment,
                                enabled = weeklyCommentState !is AiUiState.Loading,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("refresh_ai_comment_btn")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Yenile", modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Yenile", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        when (weeklyCommentState) {
                            is AiUiState.Idle, is AiUiState.Loading -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Text("Gemini haftalık yorumunu hazırlıyor...", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            is AiUiState.Success -> {
                                Text(
                                    text = weeklyCommentState.data,
                                    style = MaterialTheme.typography.bodyMedium,
                                    lineHeight = 20.sp
                                )
                            }
                            is AiUiState.Error -> {
                                Text(
                                    text = "AI yorumu alınamadı: ${weeklyCommentState.message}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            // 4.5. Aralıklı Güncel Fitness Makalesi Özeti Kartı
            if (homeFeaturedArticle != null || researchLoading) {
                item {
                    val secondary = MaterialTheme.colorScheme.secondary
                    val primary = MaterialTheme.colorScheme.primary
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, secondary.copy(alpha = 0.42f), RoundedCornerShape(22.dp))
                            .testTag("home_research_summary_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .labCardPattern(secondary, primary)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.Science, contentDescription = null, tint = secondary, modifier = Modifier.size(17.dp))
                                    Text(
                                        text = "GÜNCEL ARAŞTIRMA ÖZETİ",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = secondary
                                    )
                                    if (homeArticleIsNew) {
                                        LabSectionBadge(text = "YENİ", accentColor = primary)
                                    }
                                }
                                IconButton(
                                    onClick = onCycleOrRefreshArticle,
                                    enabled = !researchLoading,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        Icons.Default.Refresh,
                                        contentDescription = "Diğer Güncel Makale",
                                        tint = secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            if (homeFeaturedArticle == null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = secondary)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        "Güncel spor bilimi makalesi özeti hazırlanıyor...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = homeFeaturedArticle.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = primary,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                    Text(
                                        text = homeFeaturedArticle.evidenceLevel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = secondary,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(MaterialTheme.colorScheme.secondaryContainer)
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }

                                Text(
                                    text = homeFeaturedArticle.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )

                                Text(
                                    text = homeFeaturedArticle.summary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 20.sp
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = onNavigateToResearch,
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Text("Tüm Araştırmalar", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Button(
                                        onClick = { onOpenArticle(homeFeaturedArticle) },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = secondary,
                                            contentColor = MaterialTheme.colorScheme.onSecondary
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.testTag("home_read_article_btn")
                                    ) {
                                        Text("Makaleyi Oku", style = MaterialTheme.typography.labelMedium)
                                        Spacer(Modifier.width(4.dp))
                                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Kas Grubu Dağılımı Grafiği (Pasta / Radar)
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Kas Grubu Dağılımı", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Son 14 gün set hacmi",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(3.dp)
                            ) {
                                listOf(false to "Pasta", true to "Radar").forEach { (isRadar, label) ->
                                    val selected = useRadarChart == isRadar
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                            .clickable { useRadarChart = isRadar }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        if (useRadarChart) {
                            MuscleRadarChart(items = trackedMuscles)
                        } else {
                            MuscleDonutChart(items = trackedMuscles)
                        }

                        if (stats.neglectedMuscles.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    "İhmal Edilen Bölgeler:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AmberGold,
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                )
                                stats.neglectedMuscles.forEach { m ->
                                    Text(
                                        text = m,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberGold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(AmberGold.copy(alpha = 0.15f))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMetricCard(
    title: String,
    value: String,
    pctChange: Int,
    modifier: Modifier = Modifier
) {
    val isPositive = pctChange >= 0
    val badgeBg = if (isPositive) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
    val badgeColor = if (isPositive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = if (isPositive) "↑ %$pctChange" else "↓ %${kotlin.math.abs(pctChange)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeBg)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
        }
    }
}
