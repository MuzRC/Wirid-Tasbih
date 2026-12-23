package com.muz.wiridtasbih.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.muz.wiridtasbih.BuildConfig
import com.muz.wiridtasbih.ui.permissions.PermissionHelper
import com.muz.wiridtasbih.ui.theme.LocalExtendedColors
import com.muz.wiridtasbih.update.ApkInstaller
import com.muz.wiridtasbih.update.AppUpdateDownloadService
import com.muz.wiridtasbih.update.AppUpdateState
import com.muz.wiridtasbih.update.ReleaseManifest
import com.muz.wiridtasbih.update.UpdateChecker
import com.muz.wiridtasbih.update.UpdateStateHolder
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Kad Kemas Kini Manual dalam aplikasi (Arahan #8):
 * - Menyemak version.json daripada GitHub secara manual
 * - Memuat turun APK melalui Foreground Service berterusan walau skrin dimatikan
 * - Menyemak SHA-256 dan melancarkan pemasangan automatik tanpa membekukan UI
 */
@Composable
fun UpdateSectionCard(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val extendedColors = LocalExtendedColors.current
    val scope = rememberCoroutineScope()

    val updateState by UpdateStateHolder.state.collectAsState()
    var canInstallNow by remember { mutableStateOf(ApkInstaller.canRequestPackageInstalls(context)) }
    var pendingDownloadManifest by remember { mutableStateOf<ReleaseManifest?>(null) }
    var awaitingInstallPermPath by remember { mutableStateOf<String?>(null) }

    // Semak semula kebenaran pemasangan apabila pengguna kembali dari Tetapan Android
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val allowed = ApkInstaller.canRequestPackageInstalls(context)
                canInstallNow = allowed
                val pendingPath = awaitingInstallPermPath
                if (allowed && pendingPath != null) {
                    awaitingInstallPermPath = null
                    ApkInstaller.launchInstall(context, pendingPath)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        val manifest = pendingDownloadManifest
        pendingDownloadManifest = null
        if (manifest != null) {
            AppUpdateDownloadService.startDownload(context, manifest)
        }
    }

    fun beginBackgroundDownload(manifest: ReleaseManifest) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !PermissionHelper.hasNotificationPermission(context)
        ) {
            pendingDownloadManifest = manifest
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            AppUpdateDownloadService.startDownload(context, manifest)
        }
    }

    fun triggerSafeInstall(apkPath: String) {
        if (ApkInstaller.canRequestPackageInstalls(context)) {
            ApkInstaller.launchInstall(context, apkPath)
        } else {
            awaitingInstallPermPath = apkPath
            ApkInstaller.openUnknownSourcesSettings(context)
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kemas Kini Aplikasi",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Versi semasa: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            when (val state = updateState) {
                is AppUpdateState.Idle -> {
                    Text(
                        text = "Semak secara manual jika terdapat versi baharu. Muat turun berjalan di latar belakang walaupun skrin dimatikan dan terus dipasang selepas disahkan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { scope.launch { UpdateChecker.checkForUpdate(context) } },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Semak Kemas Kini Manual")
                    }
                }

                is AppUpdateState.Checking -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp
                        )
                        Text(
                            text = "Menyemak versi terkini daripada GitHub...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                is AppUpdateState.UpToDate -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        color = extendedColors.qiblaAligned.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = extendedColors.qiblaAligned,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Aplikasi anda sudah menggunakan versi terkini (v${state.currentVersion}).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { scope.launch { UpdateChecker.checkForUpdate(context) } },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text("Semak Semula")
                    }
                }

                is AppUpdateState.Available -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Versi baharu tersedia: v${state.manifest.latestVersion}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = state.manifest.releaseNotes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (state.isAlreadyDownloaded && state.cachedApkPath != null) {
                        Button(
                            onClick = { triggerSafeInstall(state.cachedApkPath) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.InstallMobile,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (canInstallNow) "Pasang Kemas Kini Sekarang"
                                else "Benarkan & Pasang Kemas Kini"
                            )
                        }
                    } else {
                        Button(
                            onClick = { beginBackgroundDownload(state.manifest) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Muat Turun & Pasang v${state.manifest.latestVersion}")
                        }
                    }
                }

                is AppUpdateState.Downloading -> {
                    val progressFraction = if (state.totalBytes > 0L) {
                        (state.progressPercent / 100f).coerceIn(0f, 1f)
                    } else {
                        null
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Memuat turun v${state.manifest.latestVersion}...",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (progressFraction != null) "${state.progressPercent}%" else "...",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (progressFraction != null) {
                            LinearProgressIndicator(
                                progress = { progressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp),
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp),
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }

                        val sizeInfo = formatBytesInfo(state.downloadedBytes, state.totalBytes)
                        Text(
                            text = "$sizeInfo • Muat turun tetap diteruskan walau skrin dimatikan.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedButton(
                            onClick = { AppUpdateDownloadService.cancelDownload(context) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Batal Muat Turun")
                        }
                    }
                }

                is AppUpdateState.Verifying -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Mengesahkan keselamatan fail (SHA-256)...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                        )
                    }
                }

                is AppUpdateState.ReadyToInstall -> {
                    val allowed = canInstallNow && ApkInstaller.canRequestPackageInstalls(context)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = extendedColors.qiblaAligned.copy(alpha = 0.12f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "v${state.manifest.latestVersion} siap dimuat turun & disahkan",
                                style = MaterialTheme.typography.titleMedium,
                                color = extendedColors.qiblaAligned
                            )
                            Text(
                                text = if (allowed) {
                                    "Tekan butang di bawah jika tetingkap pemasangan tidak terbuka secara automatik."
                                } else {
                                    "Sila benarkan kebenaran 'Pasang aplikasi tidak diketahui' bagi meneruskan pemasangan."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Button(
                        onClick = { triggerSafeInstall(state.apkPath) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.InstallMobile,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (allowed) "Pasang Sekarang" else "Benarkan & Pasang")
                    }
                }

                is AppUpdateState.Error -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Button(
                        onClick = {
                            val manifest = state.manifest
                            if (manifest != null) {
                                beginBackgroundDownload(manifest)
                            } else {
                                scope.launch { UpdateChecker.checkForUpdate(context) }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text("Cuba Lagi")
                    }
                }
            }
        }
    }
}

private fun formatBytesInfo(downloaded: Long, total: Long): String {
    val dlMb = downloaded / (1024.0 * 1024.0)
    return if (total > 0L) {
        val totalMb = total / (1024.0 * 1024.0)
        String.format(Locale.US, "%.1f / %.1f MB", dlMb, totalMb)
    } else {
        String.format(Locale.US, "%.1f MB", dlMb)
    }
}
