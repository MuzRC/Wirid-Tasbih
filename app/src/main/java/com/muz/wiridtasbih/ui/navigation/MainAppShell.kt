package com.muz.wiridtasbih.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.muz.wiridtasbih.data.content.ContentRepository
import com.muz.wiridtasbih.data.preferences.AppPreferencesRepository
import com.muz.wiridtasbih.data.preferences.AppSettingsState
import com.muz.wiridtasbih.ui.qibla.QiblaTabScreen
import com.muz.wiridtasbih.ui.settings.SettingsTabScreen
import com.muz.wiridtasbih.ui.tasbih.TasbihTabScreen
import com.muz.wiridtasbih.ui.theme.LocalExtendedColors
import com.muz.wiridtasbih.ui.wirid.WiridTabScreen
import com.muz.wiridtasbih.update.ApkInstaller
import com.muz.wiridtasbih.update.AppUpdateState
import com.muz.wiridtasbih.update.UpdateStateHolder

enum class MainTab(
    val label: String,
    val icon: ImageVector
) {
    WIRID("Wirid", Icons.Rounded.AutoStories),
    TASBIH("Tasbih", Icons.Rounded.TouchApp),
    KIBLAT("Kiblat", Icons.Rounded.Explore),
    TETAPAN("Tetapan", Icons.Rounded.Settings)
}

/**
 * Rangka navigasi utama 4 tab (Wirid, Tasbih, Kiblat, Tetapan)
 * bersama bar makluman pantas apabila muat turun kemas kini aktif atau sedia dipasang.
 */
@Composable
fun MainAppShell(
    settings: AppSettingsState,
    prefsRepo: AppPreferencesRepository,
    contentRepo: ContentRepository
) {
    val context = LocalContext.current
    val extendedColors = LocalExtendedColors.current
    var activeTab by rememberSaveable { mutableStateOf(MainTab.WIRID) }
    val updateState by UpdateStateHolder.state.collectAsState()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                MainTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        icon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label
                            )
                        },
                        label = {
                            Text(
                                text = tab.label,
                                fontWeight = if (activeTab == tab) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            // Bar pantas kemajuan / pemasangan kemas kini jika pengguna berada di tab lain
            if (activeTab != MainTab.TETAPAN) {
                when (val uState = updateState) {
                    is AppUpdateState.Downloading -> {
                        UpdateMiniBanner(
                            icon = Icons.Rounded.Download,
                            text = "Memuat turun kemas kini v${uState.manifest.latestVersion} (${uState.progressPercent}%)...",
                            actionText = "Lihat",
                            onClick = { activeTab = MainTab.TETAPAN },
                            borderColor = extendedColors.cardBorder
                        )
                    }
                    is AppUpdateState.ReadyToInstall -> {
                        UpdateMiniBanner(
                            icon = Icons.Rounded.InstallMobile,
                            text = "Kemas kini v${uState.manifest.latestVersion} sedia dipasang",
                            actionText = "Pasang",
                            onClick = {
                                if (ApkInstaller.canRequestPackageInstalls(context)) {
                                    ApkInstaller.launchInstall(context, uState.apkPath)
                                } else {
                                    activeTab = MainTab.TETAPAN
                                }
                            },
                            borderColor = extendedColors.qiblaAligned
                        )
                    }
                    else -> Unit
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (activeTab) {
                    MainTab.WIRID -> WiridTabScreen(
                        settings = settings,
                        prefsRepo = prefsRepo,
                        contentRepo = contentRepo,
                        onOpenTasbih = { zikirId, target ->
                            prefsRepo.selectTasbihZikir(
                                zikirId = zikirId,
                                target = target,
                                resetCount = true
                            )
                            activeTab = MainTab.TASBIH
                        }
                    )
                    MainTab.TASBIH -> TasbihTabScreen(
                        settings = settings,
                        prefsRepo = prefsRepo
                    )
                    MainTab.KIBLAT -> QiblaTabScreen(
                        settings = settings,
                        prefsRepo = prefsRepo
                    )
                    MainTab.TETAPAN -> SettingsTabScreen(
                        settings = settings,
                        prefsRepo = prefsRepo
                    )
                }
            }
        }
    }
}

@Composable
private fun UpdateMiniBanner(
    icon: ImageVector,
    text: String,
    actionText: String,
    onClick: () -> Unit,
    borderColor: androidx.compose.ui.graphics.Color
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
