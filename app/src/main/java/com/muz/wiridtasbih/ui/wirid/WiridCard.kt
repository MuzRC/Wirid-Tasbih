package com.muz.wiridtasbih.ui.wirid

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.muz.wiridtasbih.data.content.ImamVariant
import com.muz.wiridtasbih.data.content.WiridItem
import com.muz.wiridtasbih.data.preferences.AppSettingsState
import com.muz.wiridtasbih.ui.theme.ArabicTypography
import com.muz.wiridtasbih.ui.theme.LocalExtendedColors

/**
 * Kad bacaan untuk setiap item Wirid Selepas Solat (01 hingga 26).
 * Mematuhi sepenuhnya tetapan saiz teks & suis tunjuk/sembunyi (Arab/Jawi, Rumi, Terjemahan).
 */
@Composable
fun WiridCard(
    item: WiridItem,
    settings: AppSettingsState,
    onOpenTasbih: (zikirId: String, target: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalExtendedColors.current
    val hasExtraInfo = item.virtue.isNotBlank() || item.note.isNotBlank()
    var showExtraInfo by rememberSaveable(item.number) { mutableStateOf(false) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, extendedColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Baris Tajuk & Lencana
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = item.code,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (item.subtitle.isNotBlank()) {
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (item.isShort || item.repeatLabel.isNotBlank()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.isShort) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = extendedColors.subtleBadgeBg
                        ) {
                            Text(
                                text = "RINGKAS",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = extendedColors.subtleBadgeContent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (item.repeatLabel.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = item.repeatLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // 1. Teks Arab / Jawi (RTL Sebenar)
            if (settings.showArabic && item.arabic.isNotBlank()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = item.arabic,
                        style = ArabicTypography.arabicTextStyle(settings.arabicFontSizeSp),
                        color = extendedColors.arabicText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    )
                }
            }

            // 2. Sebutan Rumi (dengan garisan aksen emas)
            if (settings.showRumi && item.rumi.isNotBlank()) {
                RumiBlock(
                    text = item.rumi,
                    fontSizeSp = settings.rumiFontSizeSp
                )
            }

            // 3. Terjemahan Bahasa Melayu
            if (settings.showTranslation && item.translation.isNotBlank()) {
                Text(
                    text = item.translation,
                    style = ArabicTypography.translationTextStyle(settings.translationFontSizeSp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Variasi Bacaan Imam (Wirid 20)
            if (item.imamVariant != null) {
                ImamVariantCard(
                    variant = item.imamVariant,
                    settings = settings
                )
            }

            // Butang Pautan Tasbih + Nota Kelebihan
            if (item.tasbihZikirId.isNotBlank() || hasExtraInfo) {
                HorizontalDivider(color = extendedColors.cardBorder.copy(alpha = 0.7f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasExtraInfo) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showExtraInfo = !showExtraInfo }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (showExtraInfo) "Tutup Nota" else "Kelebihan & Nota",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = if (showExtraInfo) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    if (item.tasbihZikirId.isNotBlank()) {
                        FilledTonalButton(
                            onClick = {
                                val target = if (item.repeatCount > 1) item.repeatCount else 33
                                onOpenTasbih(item.tasbihZikirId, target)
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TouchApp,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Kira di Tasbih",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = showExtraInfo) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (item.virtue.isNotBlank()) {
                                Text(
                                    text = "KELEBIHAN",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = item.virtue,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (item.note.isNotBlank()) {
                                if (item.virtue.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                }
                                Text(
                                    text = "CATATAN",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = item.note,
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

@Composable
fun RumiBlock(
    text: String,
    fontSizeSp: Float,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalExtendedColors.current
    Row(
        modifier = modifier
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
            text = text,
            style = ArabicTypography.rumiTextStyle(fontSizeSp),
            color = extendedColors.rumiText,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ImamVariantCard(
    variant: ImamVariant,
    settings: AppSettingsState
) {
    val extendedColors = LocalExtendedColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, extendedColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = variant.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary
            )
            if (settings.showArabic && variant.arabic.isNotBlank()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = variant.arabic,
                        style = ArabicTypography.arabicTextStyle(settings.arabicFontSizeSp),
                        color = extendedColors.arabicText,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            if (settings.showRumi && variant.rumi.isNotBlank()) {
                RumiBlock(
                    text = variant.rumi,
                    fontSizeSp = settings.rumiFontSizeSp
                )
            }
            if (settings.showTranslation && variant.translation.isNotBlank()) {
                Text(
                    text = variant.translation,
                    style = ArabicTypography.translationTextStyle(settings.translationFontSizeSp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
