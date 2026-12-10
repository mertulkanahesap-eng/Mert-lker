package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.BodyMeasurement
import com.example.model.Exercise
import com.example.model.ExercisePR
import com.example.model.WeightUnit
import com.example.model.WorkoutSession
import com.example.model.calcEpley1RM
import com.example.model.formatMinutesTr
import com.example.model.formatTurkishFullDate
import com.example.model.formatTurkishShortDate
import com.example.model.formatWeight
import com.example.model.toDateKey
import com.example.model.toDisplayWeight
import com.example.model.toKg
import com.example.ui.components.LineChartPoint
import com.example.ui.components.MetricLineChart
import com.example.ui.components.labCardPattern
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LabBlue
import com.example.ui.theme.LabIndigo
import com.example.ui.theme.LabViolet
import com.example.ui.theme.WarmOrange
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressScreen(
    workouts: List<WorkoutSession>,
    exercises: List<Exercise>,
    measurements: List<BodyMeasurement>,
    allPRs: List<ExercisePR>,
    unit: WeightUnit,
    onAddMeasurement: (BodyMeasurement) -> Unit,
    onDeleteMeasurement: (String) -> Unit,
    onSelectCalendarDay: (String, List<WorkoutSession>) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) } // 0: Hareketler, 1: Takvim, 2: Rekorlar, 3: Ölçüler
    var metricMode by remember { mutableStateOf("1rm") } // 1rm, maxWeight, volume
    var showAddMeasureDialog by remember { mutableStateOf(false) }

    val exMap = remember(exercises) { exercises.associateBy { it.id } }
    val loggedExercises = remember(workouts, exMap) {
        val ids = linkedSetOf<String>()
        workouts.forEach { w -> w.exercises.forEach { ids.add(it.exerciseId) } }
        ids.mapNotNull { exMap[it] }
    }

    var selectedExId by remember { mutableStateOf(loggedExercises.firstOrNull()?.id ?: "ex-1") }
    var exMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(loggedExercises) {
        if (loggedExercises.isNotEmpty() && loggedExercises.none { it.id == selectedExId }) {
            selectedExId = loggedExercises.first().id
        }
    }

    val historyPoints = remember(workouts, selectedExId, metricMode, unit) {
        val chrono = workouts.sortedBy { it.dateMillis }
        chrono.mapNotNull { w ->
            val found = w.exercises.find { it.exerciseId == selectedExId } ?: return@mapNotNull null
            if (found.sets.isEmpty()) return@mapNotNull null
            val maxW = found.sets.maxOf { it.weightKg }
            val vol = found.sets.sumOf { it.weightKg * it.reps }
            val best1RM = found.sets.maxOf { calcEpley1RM(it.weightKg, it.reps) }
            val value = when (metricMode) {
                "maxWeight" -> toDisplayWeight(maxW, unit)
                "volume" -> toDisplayWeight(vol, unit)
                else -> toDisplayWeight(best1RM, unit)
            }
            LineChartPoint(label = formatTurkishShortDate(w.dateMillis), value = value)
        }
    }

    val bestMaxW = remember(workouts, selectedExId, unit) {
        val raw = workouts.flatMap { it.exercises }.filter { it.exerciseId == selectedExId }
            .flatMap { it.sets }.maxOfOrNull { it.weightKg } ?: 0.0
        formatWeight(raw, unit)
    }
    val best1RM = remember(workouts, selectedExId, unit) {
        val raw = workouts.flatMap { it.exercises }.filter { it.exerciseId == selectedExId }
            .flatMap { it.sets }.maxOfOrNull { calcEpley1RM(it.weightKg, it.reps) } ?: 0.0
        formatWeight(raw, unit)
    }
    val bestVol = remember(workouts, selectedExId, unit) {
        val raw = workouts.mapNotNull { w ->
            w.exercises.find { it.exerciseId == selectedExId }?.sets?.sumOf { it.weightKg * it.reps }
        }.maxOrNull() ?: 0.0
        formatWeight(raw, unit)
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 600.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Alt Sekme Seçici
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                        .padding(4.dp)
                ) {
                    listOf("Hareketler", "Takvim", "Rekorlar", "Ölçüler").forEachIndexed { idx, title ->
                        val active = subTab == idx
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .clickable { subTab = idx }
                                .padding(vertical = 10.dp)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (subTab == 0) {
                // Hareket Seçici
                item {
                    val selectedName = exMap[selectedExId]?.let { "${it.name} (${it.muscle})" } ?: "Hareket Seç"
                    ExposedDropdownMenuBox(
                        expanded = exMenuExpanded,
                        onExpandedChange = { exMenuExpanded = !exMenuExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Takip Edilen Hareket") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = exMenuExpanded) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = exMenuExpanded,
                            onDismissRequest = { exMenuExpanded = false }
                        ) {
                            loggedExercises.forEach { ex ->
                                DropdownMenuItem(
                                    text = { Text("${ex.name} (${ex.muscle})") },
                                    onClick = { selectedExId = ex.id; exMenuExpanded = false }
                                )
                            }
                        }
                    }
                }

                // Özet 3 Metrik Kartı
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        MiniHighlightCard("Maks Ağırlık", "$bestMaxW ${unit.label}", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                        MiniHighlightCard("Tahmini 1RM", "$best1RM ${unit.label}", ElectricCyan, Modifier.weight(1f))
                        MiniHighlightCard("En İyi Hacim", "$bestVol ${unit.label}", AmberGold, Modifier.weight(1f))
                    }
                }

                // Çizgi Grafik Kartı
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
                                Text("Gelişim Grafiği", style = MaterialTheme.typography.titleMedium)
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(3.dp)
                                ) {
                                    listOf("1rm" to "1RM", "maxWeight" to "Maks", "volume" to "Hacim").forEach { (key, lbl) ->
                                        val active = metricMode == key
                                        Text(
                                            text = lbl,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (active) MaterialTheme.colorScheme.primary else Color.Transparent)
                                                .clickable { metricMode = key }
                                                .padding(horizontal = 8.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            MetricLineChart(
                                points = historyPoints,
                                lineColor = MaterialTheme.colorScheme.primary,
                                unitSuffix = unit.label
                            )
                        }
                    }
                }
            } else if (subTab == 1) {
                // Antrenman Takvimi (Ana Sayfadan buraya taşındı)
                item {
                    WorkoutCalendarSection(
                        workouts = workouts,
                        unit = unit,
                        onSelectCalendarDay = onSelectCalendarDay
                    )
                }
            } else if (subTab == 2) {
                // Kişisel Rekorlar (PR)
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = AmberGold.copy(alpha = 0.14f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, AmberGold.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = "Rekorlar", tint = AmberGold, modifier = Modifier.size(32.dp))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Kişisel Rekorlar (PR)", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Epley 1RM formülü ile otomatik hesaplanan en yüksek derecelerin.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                items(allPRs, key = { it.exerciseId }) { pr ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pr.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${pr.muscle} • ${formatTurkishShortDate(pr.dateMillis)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "${formatWeight(pr.weightKg, unit)} ${unit.label} × ${pr.reps}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AmberGold
                                )
                                Text(
                                    "1RM: ${formatWeight(pr.estimated1RMKg, unit)} ${unit.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                // Vücut Ölçüleri Takibi
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Vücut Ölçüleri Grafikleri", style = MaterialTheme.typography.titleMedium)
                        Button(
                            onClick = { showAddMeasureDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Ölçü Ekle", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                val sortedM = measurements.sortedBy { it.dateMillis }
                val chartConfigs = listOf(
                    Triple("Vücut Ağırlığı (${unit.label})", LabViolet) { m: BodyMeasurement -> m.weightKg?.let { toDisplayWeight(it, unit) } },
                    Triple("Bel Çevresi (cm)", LabBlue) { m: BodyMeasurement -> m.waistCm },
                    Triple("Göğüs Çevresi (cm)", WarmOrange) { m: BodyMeasurement -> m.chestCm },
                    Triple("Kol Çevresi (cm)", LabIndigo) { m: BodyMeasurement -> m.armCm }
                )

                items(chartConfigs) { (title, color, extractor) ->
                    val pts = sortedM.mapNotNull { m ->
                        extractor(m)?.let { LineChartPoint(formatTurkishShortDate(m.dateMillis), it) }
                    }
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(title, style = MaterialTheme.typography.titleMedium)
                                pts.lastOrNull()?.let {
                                    Text("Son: ${it.value}", style = MaterialTheme.typography.labelMedium, color = color)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            MetricLineChart(points = pts, lineColor = color)
                        }
                    }
                }

                item {
                    Text("Ölçü Geçmişi", style = MaterialTheme.typography.titleMedium)
                }

                items(sortedM.reversed(), key = { it.id }) { m ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(formatTurkishFullDate(m.dateMillis), style = MaterialTheme.typography.titleMedium)
                                val summary = buildList {
                                    m.weightKg?.let { add("${formatWeight(it, unit)} ${unit.label}") }
                                    m.waistCm?.let { add("Bel: ${it}cm") }
                                    m.chestCm?.let { add("Göğüs: ${it}cm") }
                                    m.armCm?.let { add("Kol: ${it}cm") }
                                    m.bodyFatPct?.let { add("Yağ: %$it") }
                                }.joinToString(" • ")
                                Text(summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteMeasurement(m.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                Icon(Icons.Default.Delete, contentDescription = "Ölçüyü Sil", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddMeasureDialog) {
        AddMeasurementDialog(
            unit = unit,
            onDismiss = { showAddMeasureDialog = false },
            onSave = { m ->
                onAddMeasurement(m)
                showAddMeasureDialog = false
            }
        )
    }
}

@Composable
private fun MiniHighlightCard(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = color)
        }
    }
}

@Composable
private fun AddMeasurementDialog(
    unit: WeightUnit,
    onDismiss: () -> Unit,
    onSave: (BodyMeasurement) -> Unit
) {
    var weight by remember { mutableStateOf("") }
    var waist by remember { mutableStateOf("") }
    var chest by remember { mutableStateOf("") }
    var arm by remember { mutableStateOf("") }
    var thigh by remember { mutableStateOf("") }
    var bodyFat by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Yeni Vücut Ölçüsü Ekle", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = weight, onValueChange = { weight = it },
                        label = { Text("Kilo (${unit.label})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = waist, onValueChange = { waist = it },
                        label = { Text("Bel (cm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = chest, onValueChange = { chest = it },
                        label = { Text("Göğüs (cm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = arm, onValueChange = { arm = it },
                        label = { Text("Kol (cm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = thigh, onValueChange = { thigh = it },
                        label = { Text("Bacak (cm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = bodyFat, onValueChange = { bodyFat = it },
                        label = { Text("Yağ (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.weight(1f)
                    ) { Text("İptal") }
                    Button(
                        onClick = {
                            val wKg = weight.replace(",", ".").toDoubleOrNull()?.let { toKg(it, unit) }
                            val m = BodyMeasurement(
                                id = "m-${System.currentTimeMillis()}",
                                dateMillis = System.currentTimeMillis(),
                                weightKg = wKg,
                                waistCm = waist.replace(",", ".").toDoubleOrNull(),
                                chestCm = chest.replace(",", ".").toDoubleOrNull(),
                                armCm = arm.replace(",", ".").toDoubleOrNull(),
                                thighCm = thigh.replace(",", ".").toDoubleOrNull(),
                                bodyFatPct = bodyFat.replace(",", ".").toDoubleOrNull()
                            )
                            onSave(m)
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Kaydet") }
                }
            }
        }
    }
}

@Composable
private fun WorkoutCalendarSection(
    workouts: List<WorkoutSession>,
    unit: WeightUnit,
    onSelectCalendarDay: (String, List<WorkoutSession>) -> Unit
) {
    var monthOffset by remember { mutableIntStateOf(0) }

    val workoutsByDate = remember(workouts) {
        workouts.groupBy { toDateKey(it.dateMillis) }
    }

    val cal = remember(monthOffset) {
        Calendar.getInstance().apply {
            add(Calendar.MONTH, monthOffset)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH)
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
    val leadingBlanks = if (firstDayOfWeek == Calendar.SUNDAY) 6 else firstDayOfWeek - Calendar.MONDAY
    val monthTitle = remember(year, month) {
        SimpleDateFormat("MMMM yyyy", Locale("tr", "TR")).format(cal.time)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale("tr", "TR")) else it.toString() }
    }
    val todayKey = remember { toDateKey(System.currentTimeMillis()) }

    val monthWorkouts = remember(workouts, year, month) {
        val c = Calendar.getInstance()
        workouts.filter { w ->
            c.timeInMillis = w.dateMillis
            c.get(Calendar.YEAR) == year && c.get(Calendar.MONTH) == month
        }
    }
    val monthVolumeKg = remember(monthWorkouts) { monthWorkouts.sumOf { it.totalVolumeKg() } }
    val monthDurationSec = remember(monthWorkouts) { monthWorkouts.sumOf { it.durationSec } }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Aylık Özet Şeridi
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            MiniHighlightCard(
                title = "Bu Ay",
                value = "${monthWorkouts.size} Antrenman",
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            MiniHighlightCard(
                title = "Aylık Hacim",
                value = "${formatWeight(monthVolumeKg, unit)} ${unit.label}",
                color = ElectricCyan,
                modifier = Modifier.weight(1f)
            )
            MiniHighlightCard(
                title = "Toplam Süre",
                value = formatMinutesTr(monthDurationSec),
                color = AmberGold,
                modifier = Modifier.weight(1f)
            )
        }

        // İnteraktif Takvim Kartı
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier
                    .labCardPattern(LabViolet, LabBlue)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Antrenman Takvimi", style = MaterialTheme.typography.titleMedium)
                            Text(
                                monthTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { monthOffset -= 1 },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Önceki Ay")
                        }
                        IconButton(
                            onClick = { monthOffset += 1 },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Sonraki Ay")
                        }
                    }
                }

                // Gün Başlıkları
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz").forEach { d ->
                        Text(
                            text = d,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Takvim Hücreleri
                val totalCells = leadingBlanks + daysInMonth
                val rows = (totalCells + 6) / 7
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (r in 0 until rows) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (c in 0 until 7) {
                                val cellIndex = r * 7 + c
                                val dayNum = cellIndex - leadingBlanks + 1
                                if (dayNum in 1..daysInMonth) {
                                    val dayKey = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayNum)
                                    val dayList = workoutsByDate[dayKey].orEmpty()
                                    val hasWorkout = dayList.isNotEmpty()
                                    val isToday = dayKey == todayKey
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                when {
                                                    hasWorkout -> MaterialTheme.colorScheme.primaryContainer
                                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                                }
                                            )
                                            .border(
                                                width = if (isToday || hasWorkout) 1.5.dp else 0.dp,
                                                color = when {
                                                    isToday -> MaterialTheme.colorScheme.secondary
                                                    hasWorkout -> MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                                    else -> Color.Transparent
                                                },
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable(enabled = hasWorkout) {
                                                onSelectCalendarDay(dayKey, dayList)
                                            }
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "$dayNum",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (hasWorkout || isToday) FontWeight.ExtraBold else FontWeight.Medium,
                                                color = if (hasWorkout) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                            if (hasWorkout) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(RoundedCornerShape(50))
                                                        .background(MaterialTheme.colorScheme.secondary)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "Antrenman yapılan işaretli günlere dokunarak seans detaylarını görüntüleyebilirsin.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

