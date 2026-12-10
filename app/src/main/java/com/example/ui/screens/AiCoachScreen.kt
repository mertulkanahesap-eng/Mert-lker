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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AiAnalysisResult
import com.example.model.AiWeeklyProgram
import com.example.model.Exercise
import com.example.ui.components.labCardPattern
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.viewmodel.AiUiState

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AiCoachScreen(
    exercises: List<Exercise>,
    analysisState: AiUiState<AiAnalysisResult>,
    programState: AiUiState<AiWeeklyProgram>,
    onAnalyzeWorkouts: () -> Unit,
    onGenerateProgram: (goalText: String, daysPerWeek: Int, equipmentPref: String) -> Unit,
    onSaveProgramAsTemplates: (AiWeeklyProgram) -> Unit
) {
    val exMap = remember(exercises) { exercises.associateBy { it.id } }

    var goalPreset by remember { mutableStateOf("Kas Kazanımı (Hipertrofi)") }
    var customGoal by remember { mutableStateOf("") }
    var daysPerWeek by remember { mutableIntStateOf(4) }
    var equipmentPref by remember { mutableStateOf("Tam Donanımlı Salon") }
    var daysMenuOpen by remember { mutableStateOf(false) }
    var equipMenuOpen by remember { mutableStateOf(false) }
    var programSaved by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 600.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Firebase AI Logic Durum Kartı
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .labCardPattern(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Column {
                            Text("Gemini AI Koç Aktif", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Firebase AI Logic üzerinden gerçek zamanlı antrenman analizi ve program oluşturma.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 1. Antrenman Analizi & Ağırlık Artış Önerileri
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("Antrenman & Ağırlık Analizi", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Son antrenmanlarını inceler, eksik kasları ve bir sonraki ağırlık hedeflerini önerir.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Button(
                            onClick = onAnalyzeWorkouts,
                            enabled = analysisState !is AiUiState.Loading,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ai_analyze_workouts_btn")
                        ) {
                            if (analysisState is AiUiState.Loading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                Spacer(Modifier.width(8.dp))
                                Text("Analiz Ediliyor...")
                            } else {
                                Text("Son Antrenmanları Analiz Et", fontWeight = FontWeight.ExtraBold)
                            }
                        }

                        when (analysisState) {
                            is AiUiState.Error -> {
                                Text(analysisState.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                            }
                            is AiUiState.Success -> {
                                val res = analysisState.data
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 4.dp)) {
                                    Text(res.summary, style = MaterialTheme.typography.bodyMedium, lineHeight = 20.sp)

                                    if (res.neglectedMuscles.isNotEmpty()) {
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text("Odaklanılacak Bölgeler:", style = MaterialTheme.typography.labelMedium, color = AmberGold)
                                            res.neglectedMuscles.forEach { m ->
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

                                    if (res.overloadTips.isNotEmpty()) {
                                        Text("Ağırlık Artış Önerileri:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                        res.overloadTips.forEach { tip ->
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                                                    .padding(12.dp)
                                            ) {
                                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                    Text(tip.exercise, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                                    Text("${tip.current} → ${tip.nextTarget}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                                }
                                                Spacer(Modifier.height(4.dp))
                                                Text(tip.reason, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                            else -> Unit
                        }
                    }
                }
            }

            // 2. Hedefe Özel Haftalık Program Oluşturucu
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Hedefe Özel Program Oluştur", style = MaterialTheme.typography.titleMedium)
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Kas Kazanımı (Hipertrofi)", "Yağ Yakımı & Kondisyon", "Güç Artışı (Strength)").forEach { preset ->
                                val selected = goalPreset == preset && customGoal.isBlank()
                                Text(
                                    text = preset,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { goalPreset = preset; customGoal = "" }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = customGoal,
                            onValueChange = { customGoal = it },
                            placeholder = { Text("Veya kendi hedefini yaz (örn. Sırt genişliği ve atletizm)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ExposedDropdownMenuBox(
                                expanded = daysMenuOpen,
                                onExpandedChange = { daysMenuOpen = !daysMenuOpen },
                                modifier = Modifier.weight(1f)
                            ) {
                                OutlinedTextField(
                                    value = "Haftada $daysPerWeek Gün",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Gün") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = daysMenuOpen) },
                                    modifier = Modifier.menuAnchor().fillMaxWidth()
                                )
                                ExposedDropdownMenu(expanded = daysMenuOpen, onDismissRequest = { daysMenuOpen = false }) {
                                    listOf(3, 4, 5, 6).forEach { d ->
                                        DropdownMenuItem(text = { Text("Haftada $d Gün") }, onClick = { daysPerWeek = d; daysMenuOpen = false })
                                    }
                                }
                            }

                            ExposedDropdownMenuBox(
                                expanded = equipMenuOpen,
                                onExpandedChange = { equipMenuOpen = !equipMenuOpen },
                                modifier = Modifier.weight(1.3f)
                            ) {
                                OutlinedTextField(
                                    value = equipmentPref,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Ekipman") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = equipMenuOpen) },
                                    modifier = Modifier.menuAnchor().fillMaxWidth()
                                )
                                ExposedDropdownMenu(expanded = equipMenuOpen, onDismissRequest = { equipMenuOpen = false }) {
                                    listOf("Tam Donanımlı Salon", "Evde Sadece Dumbbell", "Vücut Ağırlığı").forEach { eq ->
                                        DropdownMenuItem(text = { Text(eq) }, onClick = { equipmentPref = eq; equipMenuOpen = false })
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                programSaved = false
                                onGenerateProgram(customGoal.trim().ifEmpty { goalPreset }, daysPerWeek, equipmentPref)
                            },
                            enabled = programState !is AiUiState.Loading,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = MaterialTheme.colorScheme.onSecondary),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ai_generate_program_btn")
                        ) {
                            if (programState is AiUiState.Loading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onSecondary)
                                Spacer(Modifier.width(8.dp))
                                Text("Program Hazırlanıyor...")
                            } else {
                                Text("Haftalık Program Öner", fontWeight = FontWeight.ExtraBold)
                            }
                        }

                        when (programState) {
                            is AiUiState.Error -> {
                                Text(programState.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                            }
                            is AiUiState.Success -> {
                                val prog = programState.data
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 4.dp)) {
                                    Text(prog.programTitle, style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                                    Text(prog.rationale, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                                    prog.days.forEach { day ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(day.dayName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                            day.exercises.forEach { te ->
                                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                    Text(exMap[te.exerciseId]?.name ?: te.exerciseId, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                                    Text("${te.defaultSets} × ${te.targetReps}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            onSaveProgramAsTemplates(prog)
                                            programSaved = true
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.primary
                                        ),
                                        modifier = Modifier.fillMaxWidth().height(46.dp)
                                    ) {
                                        if (programSaved) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Şablonlara Kaydedildi", fontWeight = FontWeight.Bold)
                                        } else {
                                            Text("Tüm Günleri Antrenman Şablonlarına Kaydet", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                            else -> Unit
                        }
                    }
                }
            }
        }
    }
}
