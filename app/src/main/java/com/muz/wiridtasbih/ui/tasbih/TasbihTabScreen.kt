package com.muz.wiridtasbih.ui.tasbih

import android.app.Activity
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.muz.wiridtasbih.data.preferences.AppPreferencesRepository
import com.muz.wiridtasbih.data.preferences.AppSettingsState
import com.muz.wiridtasbih.data.preferences.CustomZikirItem
import com.muz.wiridtasbih.ui.theme.ArabicTypography
import com.muz.wiridtasbih.ui.theme.LocalExtendedColors
import java.util.UUID

/**
 * Skrin utama Tab Tasbih Digital:
 * - Butang tasbih moden dengan progress ring dan gelombang cahaya
 * - Pilihan sasaran (33, 99, 100, Bebas) & rekod jumlah harian
 * - Kawalan getaran (haptic), bunyi klik, dan skrin kekal hidup (Keep Screen On)
 * - Pilihan zikir bawaan & pengurusan zikir tersuai offline
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TasbihTabScreen(
    settings: AppSettingsState,
    prefsRepo: AppPreferencesRepository,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extendedColors = LocalExtendedColors.current
    val feedback = remember(context) { TasbihFeedback(context) }

    var showZikirSheet by rememberSaveable { mutableStateOf(false) }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var showResetDialog by rememberSaveable { mutableStateOf(false) }

    val allZikir = remember(settings.customZikirList) {
        TasbihPresets.allOptions(settings.customZikirList)
    }
    val activeZikir = remember(settings.tasbihActiveZikirId, settings.customZikirList) {
        TasbihPresets.findById(settings.tasbihActiveZikirId, settings.customZikirList)
    }

    // Kekalkan skrin menyala hanya semasa pengguna berada di tab Tasbih dan suis diaktifkan
    DisposableEffect(context, settings.keepScreenOnTasbih) {
        val window = (context as? Activity)?.window
        if (window != null && settings.keepScreenOnTasbih) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val nextAfterSolatId = TasbihPresets.nextAfterSolatZikirId(activeZikir.id)
    val showNextShortcut = nextAfterSolatId != null &&
        settings.tasbihTarget > 0 &&
        settings.tasbihCount >= settings.tasbihTarget

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Bar Atas: Tajuk & Jumlah Harian
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Tasbih Digital",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Jumlah hari ini: ${settings.tasbihDailyTotal}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, extendedColors.cardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { prefsRepo.setHapticEnabled(!settings.hapticEnabled) }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Vibration,
                            contentDescription = "Getaran",
                            tint = if (settings.hapticEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            }
                        )
                    }
                    IconButton(
                        onClick = { prefsRepo.setSoundClickEnabled(!settings.soundClickEnabled) }
                    ) {
                        Icon(
                            imageVector = if (settings.soundClickEnabled) {
                                Icons.Rounded.VolumeUp
                            } else {
                                Icons.Rounded.VolumeOff
                            },
                            contentDescription = "Bunyi klik",
                            tint = if (settings.soundClickEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            }
                        )
                    }
                    IconButton(
                        onClick = { prefsRepo.setKeepScreenOnTasbih(!settings.keepScreenOnTasbih) }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LightMode,
                            contentDescription = "Kekalkan skrin menyala",
                            tint = if (settings.keepScreenOnTasbih) {
                                extendedColors.accentLine
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            }
                        )
                    }
                }
            }
        }

        // Kad Zikir Aktif (boleh diketik untuk tukar zikir)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showZikirSheet = true },
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, extendedColors.cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = activeZikir.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Tukar",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                if (activeZikir.arabic.isNotBlank()) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = activeZikir.arabic,
                            style = ArabicTypography.arabicTextStyle(
                                fontSizeSp = settings.arabicFontSizeSp.coerceIn(22f, 32f),
                                textAlign = TextAlign.Center
                            ),
                            color = extendedColors.arabicText,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (activeZikir.rumi.isNotBlank()) {
                    Text(
                        text = activeZikir.rumi,
                        style = ArabicTypography.rumiTextStyle(settings.rumiFontSizeSp.coerceIn(13f, 18f)),
                        color = extendedColors.rumiText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Pemilih Sasaran Pantas (33 / 99 / 100 / Bebas)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TasbihPresets.targetOptions.forEach { (value, label) ->
                FilterChip(
                    selected = settings.tasbihTarget == value,
                    onClick = { prefsRepo.setTasbihTarget(value) },
                    label = {
                        Text(
                            text = if (value == 0) label else "$label×",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                )
            }
        }

        // Butang Tasbih Utama Berasaskan Canvas
        Spacer(modifier = Modifier.height(2.dp))
        TasbihRingButton(
            count = settings.tasbihCount,
            target = settings.tasbihTarget,
            onTap = {
                val newCount = prefsRepo.incrementTasbih()
                val hitTarget = settings.tasbihTarget > 0 && newCount % settings.tasbihTarget == 0
                feedback.triggerTap(
                    hapticEnabled = settings.hapticEnabled,
                    soundEnabled = settings.soundClickEnabled,
                    reachedTarget = hitTarget
                )
            }
        )

        // Pintasan pantas ke zikir seterusnya (Subhanallah -> Alhamdulillah -> Allahu Akbar)
        AnimatedVisibility(visible = showNextShortcut) {
            val nextOption = remember(nextAfterSolatId, settings.customZikirList) {
                nextAfterSolatId?.let { TasbihPresets.findById(it, settings.customZikirList) }
            }
            if (nextOption != null) {
                FilledTonalButton(
                    onClick = {
                        prefsRepo.selectTasbihZikir(
                            zikirId = nextOption.id,
                            target = nextOption.defaultTarget,
                            resetCount = true
                        )
                    },
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text("Sambung ke ${nextOption.title}")
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Bar Tindakan Bawah (Set Semula & Tambah Zikir Tersuai)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    if (settings.tasbihCount > 0) {
                        showResetDialog = true
                    }
                },
                enabled = settings.tasbihCount > 0,
                modifier = Modifier.weight(1f),
                shape = MaterialTheme.shapes.small
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Set Semula")
            }

            OutlinedButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.weight(1f),
                shape = MaterialTheme.shapes.small
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Zikir Sendiri")
            }
        }
    }

    // Pengesahan Set Semula
    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Set Semula Kiraan?") },
            text = {
                Text("Kiraan semasa (${settings.tasbihCount}) akan diset semula kepada 0. Jumlah harian anda kekal disimpan.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        prefsRepo.resetTasbihCount()
                        showResetDialog = false
                    }
                ) {
                    Text("Ya, Set Semula")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    // Helaian Pemilih Zikir
    if (showZikirSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showZikirSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Pilih Zikir",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(
                        onClick = {
                            showZikirSheet = false
                            showAddDialog = true
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tambah")
                    }
                }

                allZikir.forEach { option ->
                    val isSelected = option.id == activeZikir.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .clickable {
                                prefsRepo.selectTasbihZikir(
                                    zikirId = option.id,
                                    target = option.defaultTarget,
                                    resetCount = true
                                )
                                showZikirSheet = false
                            },
                        shape = MaterialTheme.shapes.small,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.background
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else extendedColors.cardBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = option.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (option.arabic.isNotBlank()) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text(
                                            text = option.arabic,
                                            style = ArabicTypography.arabicTextStyle(20f),
                                            color = extendedColors.arabicText,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                                Text(
                                    text = if (option.defaultTarget > 0) "Sasaran: ${option.defaultTarget}×" else "Mod Bebas",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (option.isCustom) {
                                IconButton(
                                    onClick = { prefsRepo.removeCustomZikir(option.id) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Padam zikir tersuai",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            } else if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Dipilih",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog Tambah Zikir Tersuai Offline
    if (showAddDialog) {
        AddCustomZikirDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, arabic, rumi, target ->
                val newId = "custom_${UUID.randomUUID().toString().take(8)}"
                prefsRepo.addCustomZikir(
                    CustomZikirItem(
                        id = newId,
                        title = title,
                        arabic = arabic,
                        rumi = rumi,
                        defaultTarget = target
                    )
                )
                prefsRepo.selectTasbihZikir(
                    zikirId = newId,
                    target = target,
                    resetCount = true
                )
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddCustomZikirDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, arabic: String, rumi: String, target: Int) -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    var arabic by rememberSaveable { mutableStateOf("") }
    var rumi by rememberSaveable { mutableStateOf("") }
    var targetText by rememberSaveable { mutableStateOf("33") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Zikir Tersuai") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 80) title = it },
                    label = { Text("Nama Zikir (Wajib)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = arabic,
                    onValueChange = { if (it.length <= 240) arabic = it },
                    label = { Text("Teks Arab / Jawi (Pilihan)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rumi,
                    onValueChange = { if (it.length <= 240) rumi = it },
                    label = { Text("Sebutan Rumi (Pilihan)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { input ->
                        if (input.length <= 5 && input.all { it.isDigit() }) {
                            targetText = input
                        }
                    },
                    label = { Text("Sasaran (0 = Bebas)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider()
                Text(
                    text = "Zikir tersuai disimpan sepenuhnya secara offline di telefon anda.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isNotEmpty()) {
                        val safeTarget = targetText.toIntOrNull()?.coerceIn(0, 10000) ?: 33
                        onSave(cleanTitle, arabic.trim(), rumi.trim(), safeTarget)
                    }
                },
                enabled = title.trim().isNotEmpty()
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
