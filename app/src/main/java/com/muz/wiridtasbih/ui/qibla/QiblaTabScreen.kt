package com.muz.wiridtasbih.ui.qibla

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.muz.wiridtasbih.data.preferences.AppPreferencesRepository
import com.muz.wiridtasbih.data.preferences.AppSettingsState
import com.muz.wiridtasbih.qibla.CalibrationLevel
import com.muz.wiridtasbih.qibla.MagneticFieldStatus
import com.muz.wiridtasbih.qibla.QiblaCalculator
import com.muz.wiridtasbih.qibla.QiblaLocationProvider
import com.muz.wiridtasbih.qibla.QiblaLocationSource
import com.muz.wiridtasbih.qibla.QiblaSensorEngine
import com.muz.wiridtasbih.ui.permissions.PermissionHelper
import com.muz.wiridtasbih.ui.tasbih.TasbihFeedback
import com.muz.wiridtasbih.ui.theme.LocalExtendedColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Skrin utama Tab Kompas Kiblat:
 * - Mengutamakan GPS Live dengan pembetulan deklinasi magnetik (GeomagneticField)
 * - Jika offline / di dalam bangunan, menggunakan lokasi simpanan terakhir (cache) dengan label masa jelas
 * - TIDAK PERNAH memaparkan arah kiblat menggunakan bandar lalai (default) secara senyap
 * - Semakan kalibrasi langsung & amaran gangguan magnetik (uT) + panduan animasi angka 8 (∞)
 */
@Composable
fun QiblaTabScreen(
    settings: AppSettingsState,
    prefsRepo: AppPreferencesRepository,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extendedColors = LocalExtendedColors.current

    val sensorEngine = remember(context) { QiblaSensorEngine(context) }
    val locationProvider = remember(context, prefsRepo) { QiblaLocationProvider(context, prefsRepo) }
    val feedback = remember(context) { TasbihFeedback(context) }

    val sensorReading by sensorEngine.reading.collectAsState()
    val locationState by locationProvider.state.collectAsState()

    var hasLocationPerm by remember { mutableStateOf(PermissionHelper.hasAnyLocation(context)) }
    var showCalibrationDialog by rememberSaveable { mutableStateOf(false) }
    var wasAligned by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasLocationPerm = PermissionHelper.hasAnyLocation(context)
        if (hasLocationPerm) {
            locationProvider.requestLiveLocation()
        }
    }

    // Mula & henti sensor + kemas kini lokasi mengikut kitaran hayat skrin tab Kiblat
    DisposableEffect(sensorEngine, locationProvider) {
        sensorEngine.start()
        if (PermissionHelper.hasAnyLocation(context)) {
            locationProvider.requestLiveLocation()
        }
        onDispose {
            sensorEngine.stop()
            locationProvider.release()
        }
    }

    val activeLoc = locationState.location
    val qiblaBearing = remember(activeLoc) {
        activeLoc?.let { QiblaCalculator.calculateQiblaBearing(it.latitude, it.longitude) }
    }
    val distanceKm = remember(activeLoc) {
        activeLoc?.let { QiblaCalculator.calculateDistanceToKaabaKm(it.latitude, it.longitude) }
    }
    val declination = remember(activeLoc) {
        activeLoc?.let {
            QiblaCalculator.getMagneticDeclination(it.latitude, it.longitude, it.altitude)
        } ?: 0f
    }

    val trueHeading = QiblaCalculator.normalizeDegrees(sensorReading.magneticAzimuthDeg + declination)
    val deltaToQibla = qiblaBearing?.let { QiblaCalculator.shortestAngleDelta(trueHeading, it) }
    val isAligned = deltaToQibla != null &&
        abs(deltaToQibla) <= QiblaCalculator.ALIGNMENT_TOLERANCE_DEG &&
        !sensorReading.needsCalibration &&
        sensorReading.hasValidHeading

    // Getaran halus sekali apabila jarum masuk zon tepat ±2° (dengan hysteresis supaya tidak bergetar bertalu-talu)
    LaunchedEffect(isAligned, deltaToQibla) {
        if (isAligned && !wasAligned) {
            wasAligned = true
            feedback.triggerTap(
                hapticEnabled = settings.hapticEnabled,
                soundEnabled = false,
                reachedTarget = true
            )
        } else if (deltaToQibla == null || abs(deltaToQibla) > 5.0f) {
            wasAligned = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Bar Atas
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Kompas Kiblat",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Semakan kalibrasi & pembetulan deklinasi",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = { showCalibrationDialog = true }) {
                    Icon(
                        imageVector = Icons.Rounded.ScreenRotation,
                        contentDescription = "Panduan Kalibrasi",
                        tint = if (sensorReading.needsCalibration) {
                            extendedColors.calibrationError
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                }
                IconButton(
                    onClick = {
                        hasLocationPerm = PermissionHelper.hasAnyLocation(context)
                        if (hasLocationPerm) {
                            locationProvider.requestLiveLocation()
                        } else {
                            permLauncher.launch(PermissionHelper.locationPermissions())
                        }
                    }
                ) {
                    if (locationState.isSearchingLive) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Kemas Kini GPS",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Lencana Status Lokasi (GPS Langsung / Cache Berlabel / Tiada Lokasi)
        LocationStatusBanner(
            source = locationState.source,
            location = activeLoc,
            isSearching = locationState.isSearchingLive,
            isServiceEnabled = locationState.isLocationServiceEnabled,
            hasPermission = hasLocationPerm,
            onRequestPermission = { permLauncher.launch(PermissionHelper.locationPermissions()) },
            onOpenLocationSettings = {
                runCatching {
                    context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                }
            },
            onRefresh = { locationProvider.requestLiveLocation() },
            onClearCache = { locationProvider.clearCachedLocation() }
        )

        // JANGAN tunjuk kompas kiblat jika lokasi langsung & cache kedua-duanya tiada
        if (activeLoc == null || qiblaBearing == null) {
            NoLocationSafeCard(
                hasPermission = hasLocationPerm,
                isLocationEnabled = locationState.isLocationServiceEnabled,
                isSearching = locationState.isSearchingLive,
                statusMessage = locationState.statusMessage,
                onRequestPermission = { permLauncher.launch(PermissionHelper.locationPermissions()) },
                onOpenLocationSettings = {
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                    }
                },
                onRetry = { locationProvider.requestLiveLocation() }
            )
        } else {
            // Amaran Gangguan Magnet / Kalibrasi Rendah
            if (sensorReading.needsCalibration || sensorReading.magneticFieldStatus == MagneticFieldStatus.WARNING) {
                CalibrationWarningCard(
                    calibrationLevel = sensorReading.calibrationLevel,
                    magneticStatus = sensorReading.magneticFieldStatus,
                    microTesla = sensorReading.magneticFieldMicroTesla,
                    onOpenGuide = { showCalibrationDialog = true }
                )
            }

            // Paparan Kompas atau Nota Tiada Sensor Magnet
            if (!sensorReading.hasCompassSensor) {
                NoCompassHardwareCard(
                    qiblaBearing = qiblaBearing,
                    distanceKm = distanceKm ?: 0.0
                )
            } else {
                Spacer(modifier = Modifier.height(2.dp))
                QiblaCompassCanvas(
                    trueHeadingDeg = trueHeading,
                    qiblaBearingDeg = qiblaBearing,
                    isAligned = isAligned,
                    calibrationLevel = sensorReading.calibrationLevel,
                    magneticStatus = sensorReading.magneticFieldStatus
                )

                // Petunjuk Arah Pusingan Langsung
                val instructionText = when {
                    !sensorReading.hasValidHeading -> "Menstabilkan bacaan sensor kompas..."
                    sensorReading.needsCalibration -> "Kalibrasi kompas dahulu (gerak bentuk angka 8) untuk bacaan tepat."
                    isAligned -> "Tepat menghadap arah Kiblat"
                    deltaToQibla != null && deltaToQibla > 0f ->
                        "Pusing telefon ke kanan ${deltaToQibla.roundToInt()}°"
                    deltaToQibla != null ->
                        "Pusing telefon ke kiri ${abs(deltaToQibla).roundToInt()}°"
                    else -> ""
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = when {
                        isAligned -> extendedColors.qiblaAligned.copy(alpha = 0.16f)
                        sensorReading.needsCalibration -> extendedColors.calibrationError.copy(alpha = 0.14f)
                        else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = when {
                                isAligned -> Icons.Rounded.CheckCircle
                                sensorReading.needsCalibration -> Icons.Rounded.Warning
                                else -> Icons.Rounded.Explore
                            },
                            contentDescription = null,
                            tint = when {
                                isAligned -> extendedColors.qiblaAligned
                                sensorReading.needsCalibration -> extendedColors.calibrationError
                                else -> MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = instructionText,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (sensorReading.tiltDegrees > 35f) {
                    Text(
                        text = "Tip: Letakkan telefon secara mendatar dan jauh daripada objek besi untuk bacaan paling stabil.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Kad Metrik Terperinci (Sudut Kiblat, Jarak, Kalibrasi, Medan Magnet uT)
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MetricItem(
                            label = "Arah Kiblat",
                            value = String.format(Locale.US, "%.1f° (%s)", qiblaBearing, QiblaCalculator.cardinalLabel(qiblaBearing)),
                            modifier = Modifier.weight(1f)
                        )
                        MetricItem(
                            label = "Jarak ke Kaabah",
                            value = String.format(Locale.US, "%,.0f km", distanceKm ?: 0.0),
                            modifier = Modifier.weight(1f),
                            alignEnd = true
                        )
                    }

                    HorizontalDivider(color = extendedColors.cardBorder.copy(alpha = 0.7f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MetricItem(
                            label = "Status Kalibrasi",
                            value = sensorReading.calibrationLevel.label,
                            valueColor = when (sensorReading.calibrationLevel) {
                                CalibrationLevel.HIGH -> extendedColors.qiblaAligned
                                CalibrationLevel.MEDIUM -> MaterialTheme.colorScheme.primary
                                CalibrationLevel.LOW -> extendedColors.calibrationWarn
                                CalibrationLevel.UNRELIABLE -> extendedColors.calibrationError
                            },
                            modifier = Modifier.weight(1f)
                        )
                        MetricItem(
                            label = "Medan Magnet",
                            value = if (sensorReading.magneticFieldMicroTesla > 0f) {
                                String.format(Locale.US, "%.1f µT", sensorReading.magneticFieldMicroTesla)
                            } else {
                                "—"
                            },
                            valueColor = when (sensorReading.magneticFieldStatus) {
                                MagneticFieldStatus.NORMAL -> extendedColors.qiblaAligned
                                MagneticFieldStatus.WARNING -> extendedColors.calibrationWarn
                                MagneticFieldStatus.INTERFERENCE -> extendedColors.calibrationError
                            },
                            modifier = Modifier.weight(1f),
                            alignEnd = true
                        )
                    }

                    HorizontalDivider(color = extendedColors.cardBorder.copy(alpha = 0.7f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MetricItem(
                            label = "Arah Semasa",
                            value = String.format(Locale.US, "%.0f° (%s)", trueHeading, QiblaCalculator.cardinalLabel(trueHeading)),
                            modifier = Modifier.weight(1f)
                        )
                        MetricItem(
                            label = "Deklinasi Magnetik",
                            value = String.format(Locale.US, "%+.1f°", declination),
                            modifier = Modifier.weight(1f),
                            alignEnd = true
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }

    if (showCalibrationDialog) {
        CalibrationGuideDialog(
            calibrationLevel = sensorReading.calibrationLevel,
            microTesla = sensorReading.magneticFieldMicroTesla,
            onDismiss = { showCalibrationDialog = false }
        )
    }
}

@Composable
private fun LocationStatusBanner(
    source: QiblaLocationSource,
    location: com.muz.wiridtasbih.data.preferences.CachedLocation?,
    isSearching: Boolean,
    isServiceEnabled: Boolean,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onRefresh: () -> Unit,
    onClearCache: () -> Unit
) {
    val extendedColors = LocalExtendedColors.current
    val timeText = remember(location?.updatedAtMillis) {
        val ts = location?.updatedAtMillis ?: 0L
        if (ts > 0L) {
            SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(ts))
        } else {
            ""
        }
    }

    val containerColor = when (source) {
        QiblaLocationSource.LIVE_GPS -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        QiblaLocationSource.CACHED_LAST -> extendedColors.subtleBadgeBg.copy(alpha = 0.75f)
        QiblaLocationSource.UNAVAILABLE -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(1.dp, extendedColors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = when (source) {
                    QiblaLocationSource.LIVE_GPS -> Icons.Rounded.GpsFixed
                    QiblaLocationSource.CACHED_LAST -> Icons.Rounded.LocationOn
                    QiblaLocationSource.UNAVAILABLE -> Icons.Rounded.GpsOff
                },
                contentDescription = null,
                tint = when (source) {
                    QiblaLocationSource.LIVE_GPS -> extendedColors.qiblaAligned
                    QiblaLocationSource.CACHED_LAST -> extendedColors.calibrationWarn
                    QiblaLocationSource.UNAVAILABLE -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(22.dp)
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when (source) {
                        QiblaLocationSource.LIVE_GPS -> "Lokasi GPS Langsung"
                        QiblaLocationSource.CACHED_LAST -> "Guna Lokasi Simpanan Terakhir"
                        QiblaLocationSource.UNAVAILABLE -> if (isSearching) "Mencari GPS..." else "Lokasi Belum Dikesan"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (location != null) {
                    val locDetail = buildString {
                        if (location.label.isNotBlank()) {
                            append(location.label)
                            append(" • ")
                        }
                        append(String.format(Locale.US, "%.4f, %.4f", location.latitude, location.longitude))
                        if (location.accuracyMeters > 0f && source == QiblaLocationSource.LIVE_GPS) {
                            append(" (±${location.accuracyMeters.roundToInt()}m)")
                        }
                    }
                    Text(
                        text = locDetail,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (source == QiblaLocationSource.CACHED_LAST && timeText.isNotBlank()) {
                        Text(
                            text = "Dikemas kini: $timeText",
                            style = MaterialTheme.typography.labelMedium,
                            color = extendedColors.subtleBadgeContent
                        )
                    }
                }
            }

            if (source == QiblaLocationSource.CACHED_LAST) {
                IconButton(onClick = onClearCache) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Padam cache lokasi",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (!hasPermission) {
                TextButton(onClick = onRequestPermission) { Text("Benarkan") }
            } else if (!isServiceEnabled) {
                TextButton(onClick = onOpenLocationSettings) { Text("Hidupkan") }
            } else if (source == QiblaLocationSource.UNAVAILABLE && !isSearching) {
                TextButton(onClick = onRefresh) { Text("Cuba") }
            }
        }
    }
}

@Composable
private fun NoLocationSafeCard(
    hasPermission: Boolean,
    isLocationEnabled: Boolean,
    isSearching: Boolean,
    statusMessage: String,
    onRequestPermission: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onRetry: () -> Unit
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
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.MyLocation,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = "Lokasi Diperlukan untuk Arah Kiblat Tepat",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (statusMessage.isNotBlank()) {
                    statusMessage
                } else {
                    "Bagi mengelakkan arah kiblat yang salah, aplikasi ini tidak menggunakan bandar lalai secara senyap. Sila benarkan lokasi dan hidupkan GPS."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            when {
                !hasPermission -> {
                    Button(onClick = onRequestPermission, shape = MaterialTheme.shapes.small) {
                        Text("Benarkan Akses Lokasi")
                    }
                }
                !isLocationEnabled -> {
                    Button(onClick = onOpenLocationSettings, shape = MaterialTheme.shapes.small) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Buka Tetapan Lokasi (GPS)")
                    }
                }
                isSearching -> {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                }
                else -> {
                    Button(onClick = onRetry, shape = MaterialTheme.shapes.small) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kesan Lokasi GPS Sekarang")
                    }
                }
            }
        }
    }
}

@Composable
private fun CalibrationWarningCard(
    calibrationLevel: CalibrationLevel,
    magneticStatus: MagneticFieldStatus,
    microTesla: Float,
    onOpenGuide: () -> Unit
) {
    val extendedColors = LocalExtendedColors.current
    val isSevere = magneticStatus == MagneticFieldStatus.INTERFERENCE ||
        calibrationLevel == CalibrationLevel.UNRELIABLE
    val accentColor = if (isSevere) extendedColors.calibrationError else extendedColors.calibrationWarn

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = accentColor.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (magneticStatus == MagneticFieldStatus.INTERFERENCE) {
                        "Gangguan Magnetik Dikesan (${String.format(Locale.US, "%.0f", microTesla)} µT)"
                    } else {
                        "Kalibrasi Kompas ${calibrationLevel.label}"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Jauhkan daripada besi, pembesar suara, atau casing bermagnet dan gerak bentuk angka 8.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilledTonalButton(
                onClick = onOpenGuide,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Kalibrasi")
            }
        }
    }
}

@Composable
private fun NoCompassHardwareCard(
    qiblaBearing: Float,
    distanceKm: Double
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
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = extendedColors.calibrationWarn,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = "Peranti Tiada Sensor Magnetometer",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Telefon ini tidak mempunyai sensor kompas fizikal, namun sudut kiblat dari lokasi anda ialah ${String.format(Locale.US, "%.1f°", qiblaBearing)} (${QiblaCalculator.cardinalLabel(qiblaBearing)}) dengan jarak ${String.format(Locale.US, "%,.0f km", distanceKm)} ke Kaabah.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun MetricItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    alignEnd: Boolean = false
) {
    Column(
        modifier = modifier,
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
    }
}

@Composable
private fun CalibrationGuideDialog(
    calibrationLevel: CalibrationLevel,
    microTesla: Float,
    onDismiss: () -> Unit
) {
    val extendedColors = LocalExtendedColors.current
    val primary = MaterialTheme.colorScheme.primary
    val accent = extendedColors.accentLine

    val infiniteTransition = rememberInfiniteTransition(label = "figure8")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "figure8Phase"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Panduan Kalibrasi Kompas") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Animasi lintasan angka 8 (∞)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val rx = size.width * 0.36f
                        val ry = size.height * 0.36f

                        val path = Path()
                        val steps = 80
                        for (i in 0..steps) {
                            val t = (i.toFloat() / steps) * (2.0 * PI).toFloat()
                            val x = cx + rx * sin(t)
                            val y = cy + ry * sin(t) * cos(t) * 1.85f
                            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(
                            path = path,
                            color = primary.copy(alpha = 0.28f),
                            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                        )

                        val dotX = cx + rx * sin(phase)
                        val dotY = cy + ry * sin(phase) * cos(phase) * 1.85f
                        drawCircle(
                            color = accent,
                            radius = 10.dp.toPx(),
                            center = Offset(dotX, dotY)
                        )
                        drawCircle(
                            color = primary,
                            radius = 5.dp.toPx(),
                            center = Offset(dotX, dotY)
                        )
                    }
                }

                Text(
                    text = buildString {
                        appendLine("1. Pegang telefon dan gerakkan perlahan-lahan membentuk angka 8 (∞) sebanyak 3 hingga 4 kali sambil memutar pergelangan tangan.")
                        appendLine("2. Tanggalkan sarung telefon bermagnet atau jauhkan daripada besi, pembesar suara, dan kabel elektrik.")
                        append("3. Julat medan magnet normal Bumi ialah 25–65 µT.")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Status: ${calibrationLevel.label}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (microTesla > 0f) String.format(Locale.US, "%.1f µT", microTesla) else "—",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}
