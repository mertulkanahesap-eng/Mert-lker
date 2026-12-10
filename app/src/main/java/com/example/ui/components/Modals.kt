package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.model.ActiveWorkoutDraft
import com.example.model.Exercise
import com.example.model.ExercisePR
import com.example.model.WeightUnit
import com.example.model.WorkoutSession
import com.example.model.formatDurationTimer
import com.example.model.formatMinutesTr
import com.example.model.formatWeight
import com.example.model.getWeekStartMillis
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralPink
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LabViolet
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.WarmOrange

@Composable
fun PRCelebrationDialog(
    prs: List<ExercisePR>,
    unit: WeightUnit,
    onDismiss: () -> Unit
) {
    if (prs.isEmpty()) return

    val infiniteTransition = rememberInfiniteTransition(label = "confetti")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "confetti_fall"
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, AmberGold.copy(alpha = 0.6f), RoundedCornerShape(28.dp))
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Konfeti parçacıkları animasyonu
                Canvas(modifier = Modifier.matchParentSize()) {
                    val colors = listOf(LabViolet, AmberGold, ElectricCyan, WarmOrange, CoralPink)
                    for (i in 0 until 18) {
                        val x = ((i * 37) % 100) / 100f * size.width
                        val y = ((progress + i * 0.13f) % 1f) * size.height
                        drawCircle(colors[i % colors.size], radius = 4.dp.toPx(), center = Offset(x, y))
                    }
                }

                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(AmberGold.copy(alpha = 0.2f))
                    ) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = "Rekor", tint = AmberGold, modifier = Modifier.size(38.dp))
                    }
                    Text("YENİ KİŞİSEL REKOR!", style = MaterialTheme.typography.titleLarge, color = AmberGold, textAlign = TextAlign.Center)
                    Text(
                        "Tebrikler! Bu antrenmanda önceki en iyi performansını geçtin:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    prs.forEach { pr ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(pr.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text(
                                "${formatWeight(pr.weightKg, unit)} ${unit.label} × ${pr.reps}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Button(onClick = onDismiss, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("Harika!", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
fun FinishWorkoutDialog(
    draft: ActiveWorkoutDraft,
    elapsedSec: Long,
    unit: WeightUnit,
    onDismiss: () -> Unit,
    onConfirm: (notes: String, saveAsTemplate: Boolean) -> Unit
) {
    var notes by remember { mutableStateOf("") }
    var saveAsTemplate by remember { mutableStateOf(false) }

    val totalVol = remember(draft) {
        draft.exercises.sumOf { ex -> ex.sets.filter { it.completed }.sumOf { it.weightKg * it.reps } }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Antrenmanı Tamamla", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Default.Close, contentDescription = "Kapat")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(12.dp)
                    ) {
                        Text("Süre", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatDurationTimer(elapsedSec), style = MaterialTheme.typography.titleMedium)
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(12.dp)
                    ) {
                        Text("Toplam Hacim", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${formatWeight(totalVol, unit)} ${unit.label}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Antrenman notu (opsiyonel)") },
                    minLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { saveAsTemplate = !saveAsTemplate }
                ) {
                    Checkbox(checked = saveAsTemplate, onCheckedChange = { saveAsTemplate = it })
                    Text("Bu antrenmanı şablon olarak kaydet", style = MaterialTheme.typography.bodyMedium)
                }

                Button(
                    onClick = { onConfirm(notes, saveAsTemplate) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Antrenmanı Kaydet", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
fun WeeklyReportDialog(
    workouts: List<WorkoutSession>,
    exercises: List<Exercise>,
    unit: WeightUnit,
    weeklyGoal: Int,
    onDismiss: () -> Unit
) {
    val weekStart = getWeekStartMillis()
    val weekWorkouts = remember(workouts) { workouts.filter { it.dateMillis >= weekStart } }
    val totalVol = remember(weekWorkouts) { weekWorkouts.sumOf { it.totalVolumeKg() } }
    val totalDur = remember(weekWorkouts) { weekWorkouts.sumOf { it.durationSec } }
    val exMap = remember(exercises) { exercises.associateBy { it.id } }

    var topLiftName = "-"
    var topLiftWeight = 0.0
    val muscleCounts = mutableMapOf<String, Int>()
    weekWorkouts.forEach { w ->
        w.exercises.forEach { we ->
            val ex = exMap[we.exerciseId]
            if (ex != null) muscleCounts[ex.muscle] = (muscleCounts[ex.muscle] ?: 0) + we.sets.size
            we.sets.forEach { s ->
                if (s.weightKg > topLiftWeight) {
                    topLiftWeight = s.weightKg
                    topLiftName = ex?.name ?: "-"
                }
            }
        }
    }
    val topMuscle = muscleCounts.maxByOrNull { it.value }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("HAFTALIK ÖZET KARTI", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text("Haftalık Performans Raporu", style = MaterialTheme.typography.titleLarge)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Default.Close, contentDescription = "Kapat")
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReportRow("Tamamlanan Antrenman", "${weekWorkouts.size} / $weeklyGoal")
                    ReportRow("Toplam Süre", formatMinutesTr(totalDur))
                    ReportRow("Kaldırılan Hacim", "${formatWeight(totalVol, unit)} ${unit.label}")
                    ReportRow("En Çok Çalışılan Kas", topMuscle?.let { "${it.key} (${it.value} set)" } ?: "-")
                    ReportRow("Haftanın En Ağır Kaldırışı", if (topLiftWeight > 0) "$topLiftName (${formatWeight(topLiftWeight, unit)} ${unit.label})" else "-")
                }

                Text(
                    text = if (weekWorkouts.size >= weeklyGoal)
                        "Bu hafta hedeflediğin antrenman sayısını tamamlayarak güçlü bir disiplin sergiledin!"
                    else
                        "Haftalık hedefine ${ (weeklyGoal - weekWorkouts.size).coerceAtLeast(1) } antrenman kaldı. Kısa bir odak seansıyla serini koruyabilirsin.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(onClick = onDismiss, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(46.dp)) {
                    Text("Kapat", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ReportRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
fun CalendarDayDetailDialog(
    dateTitle: String,
    dayWorkouts: List<WorkoutSession>,
    exercises: List<Exercise>,
    unit: WeightUnit,
    onDismiss: () -> Unit
) {
    val exMap = remember(exercises) { exercises.associateBy { it.id } }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(dateTitle, style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Default.Close, contentDescription = "Kapat")
                    }
                }

                LazyColumn(modifier = Modifier.height(300.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(dayWorkouts, key = { it.id }) { w ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(w.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                Text("${formatMinutesTr(w.durationSec)} • ${formatWeight(w.totalVolumeKg(), unit)} ${unit.label}", style = MaterialTheme.typography.labelSmall)
                            }
                            if (w.notes.isNotBlank()) {
                                Text("\"${w.notes}\"", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            w.exercises.forEach { we ->
                                val exName = exMap[we.exerciseId]?.name ?: we.exerciseId
                                val setsText = we.sets.joinToString(", ") { "${formatWeight(it.weightKg, unit)}${unit.label}×${it.reps}" }
                                Text("$exName: $setsText", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsDialog(
    isDark: Boolean,
    unit: WeightUnit,
    onToggleTheme: () -> Unit,
    onSelectUnit: (WeightUnit) -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onResetDemo: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Ayarlar & Veri Yönetimi", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Default.Close, contentDescription = "Kapat")
                    }
                }

                // Tema
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Koyu Tema (Dark Mode)", style = MaterialTheme.typography.titleMedium)
                    Switch(checked = isDark, onCheckedChange = { onToggleTheme() })
                }

                // Birim (kg / lb)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Ağırlık Birimi", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.background)
                            .padding(3.dp)
                    ) {
                        WeightUnit.entries.forEach { u ->
                            val selected = unit == u
                            Text(
                                text = u.label.uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                    .clickable { onSelectUnit(u) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // JSON Dışa Aktar / İçe Aktar
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onExportJson,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Dışa Aktar", style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = onImportJson,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.Upload, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("İçe Aktar", style = MaterialTheme.typography.labelMedium)
                    }
                }

                Button(
                    onClick = { onResetDemo(); onDismiss() },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RoseAlert.copy(alpha = 0.14f), contentColor = RoseAlert),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text("Demo Verilerine Sıfırla", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
