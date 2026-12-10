package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BodyFatCalculationResult
import com.example.model.BodyMeasurement
import com.example.model.Gender
import com.example.model.VisualFormAnalysisResult
import com.example.model.WeightUnit
import com.example.model.formatWeight
import com.example.model.toKg
import com.example.ui.components.labCardPattern
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.viewmodel.AiUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BodyFormScreen(
    measurements: List<BodyMeasurement>,
    unit: WeightUnit,
    bodyFatResult: BodyFatCalculationResult?,
    formAnalysisState: AiUiState<VisualFormAnalysisResult>,
    onCalculateBodyFat: (
        gender: Gender,
        heightCm: Double,
        weightKg: Double,
        waistCm: Double,
        neckCm: Double,
        hipCm: Double?,
        bitmap: Bitmap?
    ) -> Boolean,
    onRunFormAnalysis: (Bitmap) -> Unit,
    onSaveToMeasurements: (BodyFatCalculationResult) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val latestMeasure = remember(measurements) { measurements.maxByOrNull { it.dateMillis } }

    var gender by remember { mutableStateOf(Gender.MALE) }
    var heightText by remember { mutableStateOf("178") }
    var weightText by remember { mutableStateOf("") }
    var waistText by remember { mutableStateOf("") }
    var neckText by remember { mutableStateOf("38") }
    var hipText by remember { mutableStateOf("96") }
    var validationError by remember { mutableStateOf<String?>(null) }

    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var savedMeasurementTick by remember { mutableStateOf(false) }

    // Pre-fill weight & waist from latest saved measurement if empty
    LaunchedEffect(latestMeasure, unit) {
        if (weightText.isBlank() && latestMeasure?.weightKg != null) {
            weightText = formatWeight(latestMeasure.weightKg, unit)
        }
        if (waistText.isBlank() && latestMeasure?.waistCm != null) {
            waistText = latestMeasure.waistCm.toString()
        }
    }

    // Zero-permission Android Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val bmp = decodeScaledBitmap(context, uri, maxDimension = 1024)
                if (bmp != null) {
                    selectedBitmap = bmp
                    if (bodyFatResult != null) {
                        onRunFormAnalysis(bmp)
                    }
                }
            }
        }
    }

    fun triggerCalculation() {
        val h = heightText.replace(",", ".").toDoubleOrNull()
        val wDisplay = weightText.replace(",", ".").toDoubleOrNull()
        val waist = waistText.replace(",", ".").toDoubleOrNull()
        val neck = neckText.replace(",", ".").toDoubleOrNull()
        val hip = hipText.replace(",", ".").toDoubleOrNull()

        if (h == null || wDisplay == null || waist == null || neck == null || (gender == Gender.FEMALE && hip == null)) {
            validationError = "Lütfen tüm gerekli vücut ölçülerini sayısal olarak girin."
            return
        }
        val wKg = toKg(wDisplay, unit)
        val ok = onCalculateBodyFat(gender, h, wKg, waist, neck, hip, selectedBitmap)
        if (!ok) {
            validationError = "Ölçü değerleri geçersiz (bel çevresi boyundan büyük olmalıdır)."
        } else {
            validationError = null
            savedMeasurementTick = false
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 600.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Görsel Yükleme Kartı
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Fizik & Form Görseli", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Yağ oranı sonrası yapay zeka ile duruş ve form analizi yapılır.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selectedBitmap != null) {
                                IconButton(
                                    onClick = { selectedBitmap = null },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Görseli Kaldır")
                                }
                            }
                        }

                        if (selectedBitmap == null) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                    .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                                    .clickable {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                    .testTag("pick_body_photo_box")
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
                                    Icon(
                                        Icons.Default.AddPhotoAlternate,
                                        contentDescription = "Görsel Yükle",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text("Fotoğraf Yükle", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                    Text(
                                        "Önden veya yandan net aydınlatmalı bir form fotoğrafı seçin",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .clip(RoundedCornerShape(18.dp))
                            ) {
                                Image(
                                    bitmap = selectedBitmap!!.asImageBitmap(),
                                    contentDescription = "Yüklenen Vücut Fotoğrafı",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Button(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.Black.copy(alpha = 0.7f),
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp)
                                ) {
                                    Text("Görseli Değiştir", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }

            // 2. Vücut Ölçüleri Girişi (U.S. Navy Yağ Oranı Formülü)
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Vücut Ölçüleri (U.S. Navy Yöntemi)", style = MaterialTheme.typography.titleMedium)

                        // Cinsiyet Seçimi
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(4.dp)
                        ) {
                            Gender.entries.forEach { g ->
                                val selected = gender == g
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                        .clickable { gender = g }
                                        .padding(vertical = 10.dp)
                                        .testTag("gender_${g.name.lowercase()}")
                                ) {
                                    Text(
                                        text = g.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = heightText,
                                onValueChange = { heightText = it },
                                label = { Text("Boy (cm)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).testTag("bf_height_input")
                            )
                            OutlinedTextField(
                                value = weightText,
                                onValueChange = { weightText = it },
                                label = { Text("Kilo (${unit.label})") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).testTag("bf_weight_input")
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = waistText,
                                onValueChange = { waistText = it },
                                label = { Text("Bel (cm)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).testTag("bf_waist_input")
                            )
                            OutlinedTextField(
                                value = neckText,
                                onValueChange = { neckText = it },
                                label = { Text("Boyun (cm)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).testTag("bf_neck_input")
                            )
                        }

                        if (gender == Gender.FEMALE) {
                            OutlinedTextField(
                                value = hipText,
                                onValueChange = { hipText = it },
                                label = { Text("Kalça Çevresi (cm)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("bf_hip_input")
                            )
                        }

                        validationError?.let { err ->
                            Text(err, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                        }

                        Button(
                            onClick = { triggerCalculation() },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("calculate_bodyfat_btn")
                        ) {
                            Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (selectedBitmap != null) "Yağ Oranını Hesapla & Form Analizi Yap" else "Tahmini Yağ Oranını Hesapla",
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            // 3. Hesaplanan Yağ Oranı Sonuç Kartı
            if (bodyFatResult != null) {
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                    ) {
                        Column(
                            modifier = Modifier
                                .labCardPattern(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("TAHMİNİ YAĞ ORANI", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(
                                        text = "%${bodyFatResult.bodyFatPct}",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 34.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = bodyFatResult.category,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                BodyMetricPill("Yağsız Kütle", "${formatWeight(bodyFatResult.leanMassKg, unit)} ${unit.label}", Modifier.weight(1f))
                                BodyMetricPill("Yağ Kütlesi", "${formatWeight(bodyFatResult.fatMassKg, unit)} ${unit.label}", Modifier.weight(1f))
                                BodyMetricPill("VKİ (BMI)", "${bodyFatResult.bmi}", Modifier.weight(1f))
                            }

                            Button(
                                onClick = {
                                    onSaveToMeasurements(bodyFatResult)
                                    savedMeasurementTick = true
                                },
                                enabled = !savedMeasurementTick,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.fillMaxWidth().height(44.dp)
                            ) {
                                Icon(Icons.Default.BookmarkAdded, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (savedMeasurementTick) "✓ Vücut Ölçülerine Kaydedildi" else "Bu Ölçümü İlerleme Geçmişine Kaydet",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }

                // 4. Yağ Oranı Hesaplandıktan Sonra Görsel Üzerinden Form Analizi
                item {
                    val primary = MaterialTheme.colorScheme.primary
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(ElectricCyan.copy(alpha = 0.12f), primary.copy(alpha = 0.08f))
                                )
                            )
                            .border(1.dp, ElectricCyan.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
                            .padding(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("GÖRSEL FORM ANALİZİ", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                                }
                                if (selectedBitmap != null && formAnalysisState !is AiUiState.Loading) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onRunFormAnalysis(selectedBitmap!!) }
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = "Yeniden Analiz Et", tint = ElectricCyan, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Yenile", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                                    }
                                }
                            }

                            if (selectedBitmap == null) {
                                Text(
                                    "Yağ oranın hesaplandı! Görsel üzerinden duruş, simetri ve kas formu analizi için yukarıdan bir fotoğraf yükle.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = MaterialTheme.colorScheme.onSecondary),
                                    modifier = Modifier.fillMaxWidth().height(46.dp)
                                ) {
                                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Fotoğraf Yükle ve Formu Analiz Et", fontWeight = FontWeight.Bold)
                                }
                            } else {
                                when (formAnalysisState) {
                                    is AiUiState.Idle -> {
                                        Button(
                                            onClick = { onRunFormAnalysis(selectedBitmap!!) },
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = MaterialTheme.colorScheme.onSecondary),
                                            modifier = Modifier.fillMaxWidth().height(46.dp)
                                        ) {
                                            Text("Görsel Form Analizini Başlat", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    is AiUiState.Loading -> {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = ElectricCyan)
                                            Spacer(Modifier.width(12.dp))
                                            Text(
                                                "Gemini yüklediğin görseli ve %${bodyFatResult.bodyFatPct} yağ oranı ölçülerini birlikte analiz ediyor...",
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    }
                                    is AiUiState.Error -> {
                                        Text(formAnalysisState.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                                        Button(
                                            onClick = { onRunFormAnalysis(selectedBitmap!!) },
                                            shape = RoundedCornerShape(14.dp)
                                        ) { Text("Tekrar Dene") }
                                    }
                                    is AiUiState.Success -> {
                                        val res = formAnalysisState.data
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            AnalysisSection("Görsel Yağ Oranı & Tutarlılık", res.visualBodyFatEstimate)
                                            AnalysisSection("Duruş (Postür) & Simetri", res.postureAndSymmetry)

                                            if (res.strongAreas.isNotEmpty()) {
                                                Text("Öne Çıkan Bölgeler", style = MaterialTheme.typography.labelMedium, color = primary)
                                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    res.strongAreas.forEach { area ->
                                                        Text(
                                                            text = area,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = primary,
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(50))
                                                                .background(MaterialTheme.colorScheme.primaryContainer)
                                                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            if (res.focusAreas.isNotEmpty()) {
                                                Text("Geliştirilmesi Önerilen Bölgeler", style = MaterialTheme.typography.labelMedium, color = AmberGold)
                                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    res.focusAreas.forEach { area ->
                                                        Text(
                                                            text = area,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = AmberGold,
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(50))
                                                                .background(AmberGold.copy(alpha = 0.16f))
                                                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            if (res.actionableTips.isNotEmpty()) {
                                                Text("Koçun Aksiyon Önerileri", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    res.actionableTips.forEach { tip ->
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .clip(RoundedCornerShape(12.dp))
                                                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
                                                                .padding(10.dp)
                                                        ) {
                                                            Text("• ", fontWeight = FontWeight.Bold, color = ElectricCyan)
                                                            Text(tip, style = MaterialTheme.typography.bodyMedium)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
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
private fun BodyMetricPill(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
            .padding(10.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun AnalysisSection(title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
            .padding(12.dp)
    ) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(4.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, lineHeight = 20.sp)
    }
}

private suspend fun decodeScaledBitmap(context: Context, uri: Uri, maxDimension: Int): Bitmap? =
    withContext(Dispatchers.IO) {
        try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val origW = boundsOpts.outWidth
            val origH = boundsOpts.outHeight
            if (origW <= 0 || origH <= 0) return@withContext null

            var sampleSize = 1
            while (origW / sampleSize > maxDimension * 2 || origH / sampleSize > maxDimension * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            val maxSide = max(decoded.width, decoded.height)
            if (maxSide <= maxDimension) return@withContext decoded
            val scale = maxDimension.toFloat() / maxSide.toFloat()
            val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
            val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
        } catch (_: Exception) {
            null
        }
    }
