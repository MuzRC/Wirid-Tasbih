package com.muz.wiridtasbih.ui.wirid

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.muz.wiridtasbih.data.content.ContentRepository
import com.muz.wiridtasbih.data.content.DoaItem
import com.muz.wiridtasbih.data.content.PanduanCollection
import com.muz.wiridtasbih.data.content.WiridCollection
import com.muz.wiridtasbih.data.preferences.AppPreferencesRepository
import com.muz.wiridtasbih.data.preferences.AppSettingsState
import com.muz.wiridtasbih.data.preferences.WiridFilterMode
import com.muz.wiridtasbih.ui.theme.LocalExtendedColors

private enum class WiridSubTab(val label: String) {
    WIRID("Wirid"),
    DOA("Doa Pilihan"),
    PANDUAN("Panduan")
}

/**
 * Skrin utama Tab Wirid yang menghimpunkan:
 * 1. Wirid Selepas Solat (01–26 dengan penapis Penuh / RINGKAS 17 bacaan)
 * 2. Himpunan Doa Pilihan (Doa 01–08 + Doa Ringkas Tambahan + Doa Penutup)
 * 3. Panduan & Rujukan (Jadual Rumi, Adab, Asal Usul, FAQ & Kredit)
 * Dilengkapi butang pantas Tetapan Bacaan (saiz teks & tunjuk/sembunyi Arab, Rumi, Terjemahan).
 */
@Composable
fun WiridTabScreen(
    settings: AppSettingsState,
    prefsRepo: AppPreferencesRepository,
    contentRepo: ContentRepository,
    onOpenTasbih: (zikirId: String, target: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LocalExtendedColors.current

    var activeSubTab by rememberSaveable { mutableStateOf(WiridSubTab.WIRID) }
    var selectedDoaId by rememberSaveable { mutableStateOf<String?>(null) }
    var showReadingSheet by rememberSaveable { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(true) }
    var wiridCollection by remember { mutableStateOf<WiridCollection?>(null) }
    var doaList by remember { mutableStateOf<List<DoaItem>>(emptyList()) }
    var panduanCollection by remember { mutableStateOf<PanduanCollection?>(null) }

    LaunchedEffect(Unit) {
        wiridCollection = contentRepo.loadWiridSelepasSolat()
        doaList = contentRepo.loadDoaPilihan()
        panduanCollection = contentRepo.loadPanduanRujukan()
        isLoading = false
    }

    val allLayersHidden = !settings.showArabic && !settings.showRumi && !settings.showTranslation

    Column(modifier = modifier.fillMaxSize()) {
        // Bar Atas Kemas dengan Butang Pantas Paparan Teks
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Wirid & Doa",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Panduan selepas solat fardu (offline)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showReadingSheet = true },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, extendedColors.cardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FormatSize,
                        contentDescription = "Tetapan Teks",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Teks",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Pemilih Sub-Tab Moden (Wirid / Doa Pilihan / Panduan)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, extendedColors.cardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                WiridSubTab.entries.forEach { tab ->
                    val selected = activeSubTab == tab
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { activeSubTab = tab },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 9.dp)
                        )
                    }
                }
            }
        }

        // Amaran ringkas jika semua 3 lapisan teks disembunyikan
        if (allLayersHidden && activeSubTab != WiridSubTab.PANDUAN) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Arab, Rumi & Terjemahan sedang disembunyikan.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    TextButton(
                        onClick = {
                            prefsRepo.setShowArabic(true)
                            prefsRepo.setShowRumi(true)
                            prefsRepo.setShowTranslation(true)
                        }
                    ) {
                        Text("Tunjuk")
                    }
                }
            }
        }

        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            when (activeSubTab) {
                WiridSubTab.WIRID -> {
                    val collection = wiridCollection
                    val filteredItems = remember(collection, settings.wiridFilterMode) {
                        val all = collection?.items.orEmpty()
                        when (settings.wiridFilterMode) {
                            WiridFilterMode.ALL -> all
                            WiridFilterMode.SHORT -> all.filter { it.isShort }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                WiridFilterMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = settings.wiridFilterMode == mode,
                                        onClick = { prefsRepo.setWiridFilterMode(mode) },
                                        label = { Text(mode.label) }
                                    )
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                Text(
                                    text = "${filteredItems.size} bacaan",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (settings.wiridFilterMode == WiridFilterMode.SHORT &&
                            !collection?.meta?.shortDescription.isNullOrBlank()
                        ) {
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.small,
                                    color = extendedColors.subtleBadgeBg.copy(alpha = 0.65f)
                                ) {
                                    Text(
                                        text = collection?.meta?.shortDescription.orEmpty(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }

                        items(filteredItems, key = { it.number }) { item ->
                            WiridCard(
                                item = item,
                                settings = settings,
                                onOpenTasbih = onOpenTasbih
                            )
                        }

                        item { Spacer(modifier = Modifier.height(16.dp)) }
                    }
                }

                WiridSubTab.DOA -> {
                    DoaSection(
                        doaList = doaList,
                        selectedDoaId = selectedDoaId,
                        onSelectDoa = { selectedDoaId = it },
                        settings = settings
                    )
                }

                WiridSubTab.PANDUAN -> {
                    val panduan = panduanCollection
                    if (panduan != null) {
                        PanduanSection(panduan = panduan)
                    }
                }
            }
        }
    }

    if (showReadingSheet) {
        ReadingSettingsSheet(
            settings = settings,
            prefsRepo = prefsRepo,
            onDismiss = { showReadingSheet = false }
        )
    }
}
