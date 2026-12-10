package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.model.ActiveWorkoutDraft
import com.example.model.Exercise
import com.example.model.SetType
import com.example.model.WeightUnit
import com.example.model.WorkoutSession
import com.example.model.WorkoutSet
import com.example.model.WorkoutTemplate
import com.example.model.formatDurationTimer
import com.example.model.formatMinutesTr
import com.example.model.formatTurkishShortDate
import com.example.model.formatWeight
import com.example.model.toDisplayWeight
import com.example.model.toKg
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.SoftPurple

@Composable
fun WorkoutScreen(
    activeWorkout: ActiveWorkoutDraft?,
    elapsedSec: Long,
    workouts: List<WorkoutSession>,
    exercises: List<Exercise>,
    templates: List<WorkoutTemplate>,
    unit: WeightUnit,
    restDurationSec: Int,
    restLeftSec: Int,
    restRunning: Boolean,
    autoRestEnabled: Boolean,
    restAlertBanner: Boolean,
    getPreviousExerciseSets: (String) -> List<WorkoutSet>?,
    onStartEmpty: () -> Unit,
    onStartFromTemplate: (WorkoutTemplate) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onCreateTemplate: (String, List<String>) -> Unit,
    onUpdateWorkoutName: (String) -> Unit,
    onOpenExercisePicker: () -> Unit,
    onRemoveExercise: (Int) -> Unit,
    onAddSet: (Int) -> Unit,
    onRemoveLastSet: (Int) -> Unit,
    onUpdateSet: (exIdx: Int, setIdx: Int, weightKg: Double?, reps: Int?, toggleComplete: Boolean, cycleType: Boolean) -> Unit,
    onStartRest: (Int) -> Unit,
    onStopRest: () -> Unit,
    onToggleAutoRest: () -> Unit,
    onOpenFinishModal: () -> Unit,
    onCancelWorkout: () -> Unit
) {
    val exMap = remember(exercises) { exercises.associateBy { it.id } }
    var showCreateTemplateDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        if (activeWorkout == null) {
            // --- BAŞLAT & ŞABLONLAR EKRANI ---
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 600.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_workout_hero_1796906046197),
                            contentDescription = "Antrenman Arkaplanı",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Black.copy(alpha = 0.35f), Color.Black.copy(alpha = 0.88f))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier.fillMaxSize().padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    "YENİ OTURUM",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Antrenmana Hazır mısın?",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White
                                )
                                Text(
                                    "Boş bir seans başlat veya şablonlardan tek tıkla başla.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }
                            Button(
                                onClick = onStartEmpty,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("start_empty_workout_btn")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Antrenman Başlat", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Antrenman Şablonları", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "+ Yeni Şablon",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showCreateTemplateDialog = true }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("new_template_btn")
                        )
                    }
                }

                items(templates, key = { it.id }) { tpl ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tpl.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(4.dp))
                                val preview = tpl.exercises.mapNotNull { exMap[it.exerciseId]?.name }.joinToString(" • ")
                                Text(
                                    text = preview,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onDeleteTemplate(tpl.id) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Şablonu Sil", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(
                                onClick = { onStartFromTemplate(tpl) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("start_template_${tpl.id}")
                            ) {
                                Text("Başlat", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(4.dp))
                    Text("Son Antrenmanlar", style = MaterialTheme.typography.titleMedium)
                }

                items(workouts.take(5), key = { it.id }) { w ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(w.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${formatTurkishShortDate(w.dateMillis)} • ${formatMinutesTr(w.durationSec)} • ${w.exercises.size} hareket",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "${formatWeight(w.totalVolumeKg(), unit)} ${unit.label}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text("Hacim", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        } else {
            // --- AKTİF ANTRENMAN KAYIT EKRANI ---
            val completedSets = activeWorkout.exercises.sumOf { ex -> ex.sets.count { it.completed } }

            Column(modifier = Modifier.fillMaxSize().widthIn(max = 600.dp)) {
                // Sabit Üst Süre & Dinlenme Zamanlayıcısı Paneli
                Card(
                    shape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                BasicTextField(
                                    value = activeWorkout.name,
                                    onValueChange = onUpdateWorkoutName,
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = formatDurationTimer(elapsedSec),
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "  •  $completedSets set tamam",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Button(
                                onClick = onCancelWorkout,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RoseAlert.copy(alpha = 0.16f),
                                    contentColor = RoseAlert
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("cancel_workout_btn")
                            ) {
                                Text("İptal", style = MaterialTheme.typography.labelMedium)
                            }

                            Button(
                                onClick = onOpenFinishModal,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("finish_workout_btn")
                            ) {
                                Text("Bitir", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // Dinlenme Zamanlayıcısı
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Timer, contentDescription = "Dinlenme", tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                if (restRunning || restLeftSec > 0) {
                                    Text(
                                        text = formatDurationTimer(restLeftSec.toLong()),
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = ElectricCyan,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(ElectricCyan.copy(alpha = 0.16f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                    Text(
                                        text = "Durdur",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RoseAlert,
                                        modifier = Modifier.clickable { onStopRest() }.padding(horizontal = 6.dp, vertical = 4.dp)
                                    )
                                } else {
                                    Text("Dinlenme: ${restDurationSec}s", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                listOf(60, 90, 120).forEach { sec ->
                                    val active = restDurationSec == sec
                                    Text(
                                        text = "${sec}s",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                            .clickable { onStartRest(sec) }
                                            .padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                                Text(
                                    text = "Oto",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (autoRestEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(1.dp, if (autoRestEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                                        .clickable { onToggleAutoRest() }
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }

                        AnimatedVisibility(visible = restAlertBanner) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 8.dp)
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Dinlenme bitti! Sıradaki sete geçebilirsin.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }

                // Hareket Kartları Listesi
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (activeWorkout.exercises.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                                    .padding(28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Henüz hareket eklenmedi. Aşağıdaki butondan kütüphaneden hareket ekleyin.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    itemsIndexed(activeWorkout.exercises) { exIdx, exItem ->
                        val exInfo = exMap[exItem.exerciseId]
                        val prevSets = getPreviousExerciseSets(exItem.exerciseId)

                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = exInfo?.name ?: exItem.exerciseId,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "${exInfo?.muscle ?: ""} • ${exInfo?.equipment ?: ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { onRemoveExercise(exIdx) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Hareketi Kaldır", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }

                                Spacer(Modifier.height(8.dp))

                                // Tablo Başlıkları
                                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                                    Text("SET", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.weight(1.2f))
                                    Text("ÖNCEKİ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.weight(2f))
                                    Text(unit.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.weight(2f))
                                    Text("TEKRAR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.weight(1.8f))
                                    Text("ONAY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.weight(1.3f))
                                }

                                Spacer(Modifier.height(6.dp))

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    exItem.sets.forEachIndexed { setIdx, st ->
                                        val prevRef = prevSets?.getOrNull(setIdx) ?: prevSets?.lastOrNull()
                                        val typeColor = when (st.type) {
                                            SetType.NORMAL -> MaterialTheme.colorScheme.onSurfaceVariant
                                            SetType.WARMUP -> AmberGold
                                            SetType.DROP -> SoftPurple
                                            SetType.FAILURE -> RoseAlert
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(
                                                    if (st.completed) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                                )
                                                .padding(horizontal = 6.dp, vertical = 6.dp)
                                        ) {
                                            // Set No & Tip (N/I/D/F)
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .weight(1.2f)
                                                    .height(44.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(typeColor.copy(alpha = 0.15f))
                                                    .clickable { onUpdateSet(exIdx, setIdx, null, null, false, true) }
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text("${setIdx + 1}", style = MaterialTheme.typography.labelMedium, color = typeColor)
                                                    Text(st.type.shortLabel, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = typeColor)
                                                }
                                            }

                                            // Önceki Antrenman Referansı (Gri)
                                            Text(
                                                text = if (prevRef != null) "${formatWeight(prevRef.weightKg, unit)}×${prevRef.reps}" else "—",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.weight(2f)
                                            )

                                            // Ağırlık Girişi
                                            var weightText by remember(exIdx, setIdx, unit, st.weightKg) {
                                                mutableStateOf(if (st.weightKg <= 0.0) "" else formatWeight(st.weightKg, unit))
                                            }
                                            CompactNumericBox(
                                                value = weightText,
                                                placeholder = prevRef?.let { formatWeight(it.weightKg, unit) } ?: "0",
                                                isDecimal = true,
                                                onValueChange = { str ->
                                                    weightText = str
                                                    val parsed = str.replace(",", ".").toDoubleOrNull() ?: 0.0
                                                    onUpdateSet(exIdx, setIdx, toKg(parsed, unit), null, false, false)
                                                },
                                                modifier = Modifier.weight(2f)
                                            )

                                            // Tekrar Girişi
                                            var repsText by remember(exIdx, setIdx, st.reps) {
                                                mutableStateOf(if (st.reps <= 0) "" else st.reps.toString())
                                            }
                                            CompactNumericBox(
                                                value = repsText,
                                                placeholder = prevRef?.reps?.toString() ?: "10",
                                                isDecimal = false,
                                                onValueChange = { str ->
                                                    repsText = str
                                                    val parsed = str.toIntOrNull() ?: 0
                                                    onUpdateSet(exIdx, setIdx, null, parsed, false, false)
                                                },
                                                modifier = Modifier.weight(1.8f)
                                            )

                                            // Onay Butonu (Minimum 48dp dokunma hedefi)
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .weight(1.3f)
                                                    .height(44.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(
                                                        if (st.completed) MaterialTheme.colorScheme.primary
                                                        else MaterialTheme.colorScheme.surfaceVariant
                                                    )
                                                    .clickable { onUpdateSet(exIdx, setIdx, null, null, true, false) }
                                            ) {
                                                Icon(
                                                    Icons.Default.Check,
                                                    contentDescription = "Seti Tamamla",
                                                    tint = if (st.completed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = { onAddSet(exIdx) },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurface
                                        ),
                                        modifier = Modifier.weight(1f).height(44.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Set Ekle", style = MaterialTheme.typography.labelMedium)
                                    }
                                    if (exItem.sets.size > 1) {
                                        Button(
                                            onClick = { onRemoveLastSet(exIdx) },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = RoseAlert.copy(alpha = 0.14f),
                                                contentColor = RoseAlert
                                            ),
                                            modifier = Modifier.height(44.dp)
                                        ) {
                                            Text("− Son Set", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Button(
                            onClick = onOpenExercisePicker,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("add_exercise_to_workout_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Hareket Ekle", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }

    if (showCreateTemplateDialog) {
        CreateTemplateDialog(
            exercises = exercises,
            onDismiss = { showCreateTemplateDialog = false },
            onSave = { name, ids ->
                onCreateTemplate(name, ids)
                showCreateTemplateDialog = false
            }
        )
    }
}

@Composable
private fun CompactNumericBox(
    value: String,
    placeholder: String,
    isDecimal: Boolean,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.background)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = TextStyle(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                    textAlign = TextAlign.Center
                )
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (isDecimal) KeyboardType.Decimal else KeyboardType.Number
            ),
            textStyle = TextStyle(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
        )
    }
}

@Composable
private fun CreateTemplateDialog(
    exercises: List<Exercise>,
    onDismiss: () -> Unit,
    onSave: (String, List<String>) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }
    val selectedIds = remember { mutableStateListOf<String>() }

    val filtered = remember(exercises, search) {
        val q = search.trim().lowercase()
        exercises.filter { q.isEmpty() || it.name.lowercase().contains(q) || it.muscle.lowercase().contains(q) }.take(40)
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Yeni Şablon Oluştur", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Şablon Adı (örn. Üst Vücut)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Hareket ara...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                LazyColumn(modifier = Modifier.height(220.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filtered, key = { it.id }) { ex ->
                        val checked = ex.id in selectedIds
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .clickable { if (checked) selectedIds.remove(ex.id) else selectedIds.add(ex.id) }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text("${ex.name} (${ex.muscle})", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            if (checked) Icon(Icons.Default.Check, contentDescription = "Seçili", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.weight(1f)
                    ) { Text("İptal") }
                    Button(
                        onClick = { onSave(name, selectedIds.toList()) },
                        enabled = name.isNotBlank() && selectedIds.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) { Text("Kaydet (${selectedIds.size})") }
                }
            }
        }
    }
}
