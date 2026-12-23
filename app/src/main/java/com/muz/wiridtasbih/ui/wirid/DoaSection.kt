package com.muz.wiridtasbih.ui.wirid

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.muz.wiridtasbih.data.content.DoaItem
import com.muz.wiridtasbih.data.content.DoaStanza
import com.muz.wiridtasbih.data.preferences.AppSettingsState
import com.muz.wiridtasbih.ui.theme.ArabicTypography
import com.muz.wiridtasbih.ui.theme.LocalExtendedColors

/**
 * Paparan Himpunan Doa Pilihan (Doa 01 hingga 08, Doa Ringkas Tambahan, dan Doa Penutup).
 * Menyokong senarai pilihan dan pembacaan rangkap demi rangkap yang kemas.
 */
@Composable
fun DoaSection(
    doaList: List<DoaItem>,
    selectedDoaId: String?,
    onSelectDoa: (String?) -> Unit,
    settings: AppSettingsState,
    modifier: Modifier = Modifier
) {
    val selectedIndex = doaList.indexOfFirst { it.id == selectedDoaId }
    val selectedDoa = doaList.getOrNull(selectedIndex)

    if (selectedDoa != null) {
        DoaReaderView(
            doa = selectedDoa,
            settings = settings,
            hasPrevious = selectedIndex > 0,
            hasNext = selectedIndex in 0 until doaList.lastIndex,
            onBack = { onSelectDoa(null) },
            onPrevious = {
                if (selectedIndex > 0) onSelectDoa(doaList[selectedIndex - 1].id)
            },
            onNext = {
                if (selectedIndex < doaList.lastIndex) onSelectDoa(doaList[selectedIndex + 1].id)
            },
            modifier = modifier
        )
    } else {
        DoaListView(
            doaList = doaList,
            onSelectDoa = { onSelectDoa(it.id) },
            modifier = modifier
        )
    }
}

@Composable
private fun DoaListView(
    doaList: List<DoaItem>,
    onSelectDoa: (DoaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalExtendedColors.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            ) {
                Text(
                    text = "Pilih satu doa yang sesuai dengan hajat anda. Setiap doa disusun rangkap demi rangkap supaya teks Arab, Rumi dan maksud sentiasa seiring.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        items(doaList, key = { it.id }) { doa ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectDoa(doa) },
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, extendedColors.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = doa.code,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = "${doa.stanzas.size} rangkap",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = doa.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = doa.category,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Buka doa",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun DoaReaderView(
    doa: DoaItem,
    settings: AppSettingsState,
    hasPrevious: Boolean,
    hasNext: Boolean,
    onBack: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalExtendedColors.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali ke senarai doa"
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${doa.code} • ${doa.category}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = doa.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        if (doa.sandaran.isNotBlank()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = extendedColors.subtleBadgeBg.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, extendedColors.cardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = extendedColors.subtleBadgeContent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = doa.sandaran,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        itemsIndexed(doa.stanzas) { index, stanza ->
            DoaStanzaCard(
                index = index + 1,
                total = doa.stanzas.size,
                stanza = stanza,
                settings = settings
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onPrevious,
                    enabled = hasPrevious,
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.small
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Doa Sebelum")
                }
                OutlinedButton(
                    onClick = onNext,
                    enabled = hasNext,
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.small
                ) {
                    Text("Doa Seterusnya")
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DoaStanzaCard(
    index: Int,
    total: Int,
    stanza: DoaStanza,
    settings: AppSettingsState
) {
    val extendedColors = LocalExtendedColors.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, extendedColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (total > 1) {
                Text(
                    text = "Rangkap $index / $total",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (settings.showArabic && stanza.arabic.isNotBlank()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = stanza.arabic,
                        style = ArabicTypography.arabicTextStyle(settings.arabicFontSizeSp),
                        color = extendedColors.arabicText,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (settings.showRumi && stanza.rumi.isNotBlank()) {
                RumiBlock(
                    text = stanza.rumi,
                    fontSizeSp = settings.rumiFontSizeSp
                )
            }

            if (settings.showTranslation && stanza.translation.isNotBlank()) {
                Text(
                    text = stanza.translation,
                    style = ArabicTypography.translationTextStyle(settings.translationFontSizeSp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (stanza.note.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = stanza.note,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
