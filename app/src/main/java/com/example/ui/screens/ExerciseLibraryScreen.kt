package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.model.EQUIPMENT_FILTER_CHIPS
import com.example.model.Exercise
import com.example.model.MAIN_MUSCLE_GROUPS
import com.example.model.MUSCLE_FILTER_CHIPS
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricCyan

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseLibraryScreen(
    exercises: List<Exercise>,
    favoriteIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onAddCustomExercise: (name: String, muscle: String, subMuscle: String, equipment: String, desc: String) -> Unit,
    pickerMode: Boolean = false,
    onPickExercise: ((Exercise) -> Unit)? = null,
    onClosePicker: (() -> Unit)? = null
) {
    if (pickerMode && onClosePicker != null) {
        BackHandler { onClosePicker() }
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedMuscle by remember { mutableStateOf("Tümü") }
    var selectedEquipment by remember { mutableStateOf("Tümü") }
    var expandedId by remember { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filteredExercises = remember(exercises, favoriteIds, searchQuery, selectedMuscle, selectedEquipment) {
        val q = searchQuery.trim().lowercase()
        exercises.filter { ex ->
            val matchSearch = q.isEmpty() ||
                ex.name.lowercase().contains(q) ||
                ex.muscle.lowercase().contains(q) ||
                ex.subMuscle.lowercase().contains(q) ||
                ex.equipment.lowercase().contains(q)

            val matchMuscle = when (selectedMuscle) {
                "Tümü" -> true
                "Favoriler" -> ex.id in favoriteIds
                else -> ex.muscle == selectedMuscle || ex.subMuscle == selectedMuscle
            }

            val matchEquip = selectedEquipment == "Tümü" || ex.equipment == selectedEquipment
            matchSearch && matchMuscle && matchEquip
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Başlık
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (pickerMode) "Hareket Seç" else "Hareket Kütüphanesi",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${filteredExercises.size} / ${exercises.size} hareket",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (pickerMode && onClosePicker != null) {
                    IconButton(onClick = onClosePicker, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Default.Close, contentDescription = "Kapat")
                    }
                } else {
                    Button(
                        onClick = { showAddDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("add_custom_exercise_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Özel Ekle", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Arama Çubuğu
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Hareket, kas grubu veya ekipman ara...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Ara") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Temizle")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("exercise_search_input")
            )

            Spacer(Modifier.height(10.dp))

            // Kas Grubu Filtreleri
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MUSCLE_FILTER_CHIPS) { muscle ->
                    val selected = selectedMuscle == muscle
                    val label = if (muscle == "Favoriler") "★ Favoriler (${favoriteIds.size})" else muscle
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                            .border(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
                            .clickable { selectedMuscle = muscle }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Ekipman Filtreleri
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(EQUIPMENT_FILTER_CHIPS) { equip ->
                    val selected = selectedEquipment == equip
                    Text(
                        text = equip,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) ElectricCyan.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            .border(1.dp, if (selected) ElectricCyan.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                            .clickable { selectedEquipment = equip }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Hareket Listesi
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredExercises, key = { it.id }) { ex ->
                    val isFav = ex.id in favoriteIds
                    val isExpanded = expandedId == ex.id

                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                            .clickable {
                                if (pickerMode && onPickExercise != null) onPickExercise(ex)
                                else expandedId = if (isExpanded) null else ex.id
                            }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ex.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = if (ex.subMuscle != ex.muscle) "${ex.muscle} • ${ex.subMuscle}" else ex.muscle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(MaterialTheme.colorScheme.primaryContainer)
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                        Text(
                                            text = ex.equipment,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { onToggleFavorite(ex.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                        contentDescription = if (isFav) "Favoriden Çıkar" else "Favoriye Ekle",
                                        tint = if (isFav) AmberGold else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (pickerMode && onPickExercise != null) {
                                    Button(
                                        onClick = { onPickExercise(ex) },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text("Ekle", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }

                            AnimatedVisibility(visible = isExpanded && !pickerMode) {
                                Column {
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = ex.desc,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddCustomExerciseDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, muscle, sub, equip, desc ->
                onAddCustomExercise(name, muscle, sub, equip, desc)
                showAddDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddCustomExerciseDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var muscle by remember { mutableStateOf("Göğüs") }
    var subMuscle by remember { mutableStateOf("") }
    var equipment by remember { mutableStateOf("Dumbbell") }
    var desc by remember { mutableStateOf("") }
    var muscleMenuExpanded by remember { mutableStateOf(false) }
    var equipMenuExpanded by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Özel Hareket Ekle", style = MaterialTheme.typography.titleLarge)

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Hareket Adı") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                ExposedDropdownMenuBox(
                    expanded = muscleMenuExpanded,
                    onExpandedChange = { muscleMenuExpanded = !muscleMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = muscle,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kas Grubu") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = muscleMenuExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = muscleMenuExpanded,
                        onDismissRequest = { muscleMenuExpanded = false }
                    ) {
                        MAIN_MUSCLE_GROUPS.forEach { m ->
                            DropdownMenuItem(text = { Text(m) }, onClick = { muscle = m; muscleMenuExpanded = false })
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = equipMenuExpanded,
                    onExpandedChange = { equipMenuExpanded = !equipMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = equipment,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Ekipman") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = equipMenuExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = equipMenuExpanded,
                        onDismissRequest = { equipMenuExpanded = false }
                    ) {
                        EQUIPMENT_FILTER_CHIPS.filter { it != "Tümü" }.forEach { eq ->
                            DropdownMenuItem(text = { Text(eq) }, onClick = { equipment = eq; equipMenuExpanded = false })
                        }
                    }
                }

                OutlinedTextField(
                    value = subMuscle,
                    onValueChange = { subMuscle = it },
                    label = { Text("Alt Kas Bölgesi (opsiyonel)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Yapılış Açıklaması") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.weight(1f)
                    ) { Text("İptal") }
                    Button(
                        onClick = { if (name.isNotBlank()) onSave(name, muscle, subMuscle, equipment, desc) },
                        enabled = name.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) { Text("Kaydet") }
                }
            }
        }
    }
}
