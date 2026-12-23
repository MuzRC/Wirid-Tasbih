package com.muz.wiridtasbih.ui.wirid

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.muz.wiridtasbih.data.preferences.AppPreferencesRepository
import com.muz.wiridtasbih.data.preferences.AppSettingsState
import com.muz.wiridtasbih.data.preferences.TextSizePreset
import com.muz.wiridtasbih.ui.theme.ArabicTypography
import com.muz.wiridtasbih.ui.theme.LocalExtendedColors
import kotlin.math.roundToInt

/**
 * Helaian bawah (Bottom Sheet) kawalan paparan bacaan secara langsung:
 * - Tunjuk / sembunyi berasingan untuk Teks Arab/Jawi, Sebutan Rumi, dan Terjemahan Melayu
 * - Preset saiz teks pantas & pelaras saiz berasingan (slider)
 * - Pratonton langsung bagi setiap perubahan
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReadingSettingsSheet(
    settings: AppSettingsState,
    prefsRepo: AppPreferencesRepository,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val extendedColors = LocalExtendedColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tetapan Paparan Bacaan",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(
                    onClick = {
                        prefsRepo.applyTextSizePreset(TextSizePreset.MEDIUM)
                        prefsRepo.setShowArabic(true)
                        prefsRepo.setShowRumi(true)
                        prefsRepo.setShowTranslation(true)
                    }
                ) {
                    Text("Set Semula")
                }
            }

            // Pratonton Langsung
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, extendedColors.cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "PRATONTON",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (!settings.showArabic && !settings.showRumi && !settings.showTranslation) {
                        Text(
                            text = "Semua lapisan teks disembunyikan. Aktifkan sekurang-kurangnya satu lapisan di bawah.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        if (settings.showArabic) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
                                    style = ArabicTypography.arabicTextStyle(settings.arabicFontSizeSp),
                                    color = extendedColors.arabicText,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        if (settings.showRumi) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .fillMaxHeight()
                                        .background(
                                            color = extendedColors.accentLine,
                                            shape = RoundedCornerShape(2.dp)
                                        )
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Subḥānallāhi wa biḥamdih.",
                                    style = ArabicTypography.rumiTextStyle(settings.rumiFontSizeSp),
                                    color = extendedColors.rumiText,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        if (settings.showTranslation) {
                            Text(
                                text = "Maha Suci Allah dan segala puji bagi-Nya.",
                                style = ArabicTypography.translationTextStyle(settings.translationFontSizeSp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Kawalan Tunjuk / Sembunyi Lapisan
            Text(
                text = "Lapisan Teks Dipaparkan",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            VisibilitySwitchRow(
                title = "Teks Arab / Jawi",
                subtitle = "Paparan huruf Arab berbaris (RTL)",
                checked = settings.showArabic,
                onCheckedChange = { prefsRepo.setShowArabic(it) }
            )
            VisibilitySwitchRow(
                title = "Sebutan Rumi",
                subtitle = "Panduan sebutan bantuan dengan garis aksen",
                checked = settings.showRumi,
                onCheckedChange = { prefsRepo.setShowRumi(it) }
            )
            VisibilitySwitchRow(
                title = "Terjemahan Melayu",
                subtitle = "Maksud bacaan wirid dan doa",
                checked = settings.showTranslation,
                onCheckedChange = { prefsRepo.setShowTranslation(it) }
            )

            HorizontalDivider(color = extendedColors.cardBorder)

            // Preset Saiz Teks Pantas
            Text(
                text = "Preset Saiz Teks",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TextSizePreset.entries.forEach { preset ->
                    val isSelected =
                        settings.arabicFontSizeSp.roundToInt() == preset.arabicSp.roundToInt() &&
                            settings.rumiFontSizeSp.roundToInt() == preset.rumiSp.roundToInt() &&
                            settings.translationFontSizeSp.roundToInt() == preset.translationSp.roundToInt()
                    FilterChip(
                        selected = isSelected,
                        onClick = { prefsRepo.applyTextSizePreset(preset) },
                        label = { Text(preset.label) }
                    )
                }
            }

            // Slider Pelarasan Halus
            FontSizeSliderRow(
                label = "Saiz Arab / Jawi",
                value = settings.arabicFontSizeSp,
                valueRange = 18f..44f,
                onValueChange = { prefsRepo.setArabicFontSize(it) }
            )
            FontSizeSliderRow(
                label = "Saiz Rumi",
                value = settings.rumiFontSizeSp,
                valueRange = 12f..26f,
                onValueChange = { prefsRepo.setRumiFontSize(it) }
            )
            FontSizeSliderRow(
                label = "Saiz Terjemahan",
                value = settings.translationFontSizeSp,
                valueRange = 12f..24f,
                onValueChange = { prefsRepo.setTranslationFontSize(it) }
            )
        }
    }
}

@Composable
private fun VisibilitySwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun FontSizeSliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${value.roundToInt()} sp",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange
        )
    }
}
