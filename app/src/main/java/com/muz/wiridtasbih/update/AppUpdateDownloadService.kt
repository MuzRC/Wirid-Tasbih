package com.muz.wiridtasbih.update

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.muz.wiridtasbih.BuildConfig
import com.muz.wiridtasbih.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Servis latar depan (Foreground Service) untuk memuat turun kemas kini APK secara berterusan
 * walaupun skrin telefon dimatikan (PARTIAL_WAKE_LOCK + foregroundServiceType=dataSync),
 * menyemak integriti SHA-256, dan melancarkan auto-pasang tanpa membekukan UI (Arahan #8).
 */
class AppUpdateDownloadService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var downloadJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL -> {
                downloadJob?.cancel()
                UpdateStateHolder.setState(AppUpdateState.Idle)
                stopServiceCleanly()
                return START_NOT_STICKY
            }
            ACTION_START_DOWNLOAD -> {
                val manifest = extractManifest(intent)
                if (manifest == null || !UpdateChecker.isTrustedHttpsUrl(manifest.downloadUrl)) {
                    UpdateStateHolder.setState(AppUpdateState.Error("Pautan muat turun kemas kini tidak sah."))
                    stopSelf()
                    return START_NOT_STICKY
                }

                // Wajib panggil startForeground serta-merta bagi mematuhi Android 14/15 (API 35)
                val initialNotification = buildProgressNotification(
                    version = manifest.latestVersion,
                    percent = 0,
                    indeterminate = true,
                    statusText = "Menyambung ke pelayan..."
                )
                startForegroundCompat(initialNotification)

                if (downloadJob?.isActive == true) {
                    return START_NOT_STICKY
                }

                startDownloadJob(manifest)
            }
            else -> {
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundCompat(notification: Notification) {
        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIF_ID_PROGRESS, notification, serviceType)
    }

    private fun startDownloadJob(manifest: ReleaseManifest) {
        acquireWakeLock()
        downloadJob = serviceScope.launch {
            val updatesDir = ApkInstaller.getUpdatesDir(applicationContext)
            val safeName = UpdateChecker.sanitizeApkFileName(manifest.apkName, manifest.latestVersion)
            val finalFile = File(updatesDir, safeName)
            val partFile = File(updatesDir, "$safeName.part")

            var conn: HttpURLConnection? = null
            try {
                UpdateStateHolder.setState(
                    AppUpdateState.Downloading(
                        manifest = manifest,
                        progressPercent = 0,
                        downloadedBytes = 0L,
                        totalBytes = -1L
                    )
                )

                // Jika fail akhir sudah wujud & padan SHA-256, terus ke pemasangan
                if (finalFile.exists() && finalFile.length() > 0L &&
                    (manifest.sha256.isBlank() ||
                        UpdateChecker.computeSha256(finalFile).equals(manifest.sha256, ignoreCase = true))
                ) {
                    onDownloadVerified(manifest, finalFile)
                    return@launch
                }

                if (partFile.exists()) {
                    partFile.delete()
                }

                conn = openValidatedConnection(manifest.downloadUrl)
                val totalBytes = conn.contentLengthLong
                var downloaded = 0L
                var lastNotifTime = 0L
                var lastNotifPercent = -1

                BufferedInputStream(conn.inputStream, BUFFER_SIZE).use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(BUFFER_SIZE)
                        while (isActive) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read

                            val percent = if (totalBytes > 0L) {
                                ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            } else {
                                -1
                            }

                            val now = System.currentTimeMillis()
                            val shouldUpdateUi = (now - lastNotifTime >= 350L) ||
                                (percent >= 0 && percent - lastNotifPercent >= 2) ||
                                (percent == 100)

                            if (shouldUpdateUi) {
                                lastNotifTime = now
                                if (percent >= 0) lastNotifPercent = percent

                                UpdateStateHolder.setState(
                                    AppUpdateState.Downloading(
                                        manifest = manifest,
                                        progressPercent = percent.coerceAtLeast(0),
                                        downloadedBytes = downloaded,
                                        totalBytes = totalBytes
                                    )
                                )
                                updateNotification(
                                    NOTIF_ID_PROGRESS,
                                    buildProgressNotification(
                                        version = manifest.latestVersion,
                                        percent = percent.coerceAtLeast(0),
                                        indeterminate = percent < 0,
                                        statusText = formatDownloadProgress(downloaded, totalBytes)
                                    )
                                )
                            }
                        }
                        output.flush()
                    }
                }

                if (!isActive) {
                    partFile.delete()
                    return@launch
                }

                // Semak SHA-256 sebelum menggantikan fail akhir
                UpdateStateHolder.setState(AppUpdateState.Verifying(manifest))
                updateNotification(
                    NOTIF_ID_PROGRESS,
                    buildProgressNotification(
                        version = manifest.latestVersion,
                        percent = 100,
                        indeterminate = true,
                        statusText = "Mengesahkan integriti fail..."
                    )
                )

                if (manifest.sha256.isNotBlank()) {
                    val actualHash = UpdateChecker.computeSha256(partFile)
                    if (!actualHash.equals(manifest.sha256, ignoreCase = true)) {
                        partFile.delete()
                        throw SecurityException("Semakan keselamatan SHA-256 gagal. Fail mungkin rosak.")
                    }
                }

                if (finalFile.exists()) {
                    finalFile.delete()
                }
                if (!partFile.renameTo(finalFile)) {
                    partFile.copyTo(finalFile, overwrite = true)
                    partFile.delete()
                }

                ApkInstaller.cleanupOldApks(applicationContext, keepFileName = finalFile.name)
                onDownloadVerified(manifest, finalFile)
            } catch (ce: CancellationException) {
                partFile.delete()
                UpdateStateHolder.setState(AppUpdateState.Idle)
            } catch (e: Exception) {
                partFile.delete()
                val msg = e.message ?: "Muat turun kemas kini gagal."
                UpdateStateHolder.setState(AppUpdateState.Error(msg, manifest))
                postCompletionNotification(
                    title = "Kemas kini gagal",
                    text = msg,
                    pendingIntent = null
                )
            } finally {
                conn?.disconnect()
                releaseWakeLock()
                stopServiceCleanly()
            }
        }
    }

    /**
     * Ikuti redirect GitHub Releases secara manual sambil menyemak setiap hop ialah HTTPS
     * ke hos GitHub yang dipercayai (elak downgrade HTTP atau redirect tidak sah).
     */
    private fun openValidatedConnection(initialUrl: String): HttpURLConnection {
        var currentUrl = initialUrl
        var redirects = 0
        while (redirects <= MAX_REDIRECTS) {
            if (!UpdateChecker.isTrustedHttpsUrl(currentUrl)) {
                throw SecurityException("Hos muat turun tidak dipercayai.")
            }
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "GET"
                connectTimeout = 20_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "WiridTasbih/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IllegalStateException("Redirect tanpa destinasi.")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
                redirects++
                continue
            }
            if (code !in 200..299) {
                conn.disconnect()
                throw IllegalStateException("Pelayan memulangkan ralat HTTP $code.")
            }
            return conn
        }
        throw IllegalStateException("Terlalu banyak lencongan rangkaian.")
    }

    private fun onDownloadVerified(manifest: ReleaseManifest, apkFile: File) {
        val canInstall = ApkInstaller.canRequestPackageInstalls(applicationContext)
        UpdateStateHolder.setState(
            AppUpdateState.ReadyToInstall(
                manifest = manifest,
                apkPath = apkFile.absolutePath,
                needsInstallPermission = !canInstall
            )
        )

        val installPendingIntent = ApkInstaller.buildInstallPendingIntent(applicationContext, apkFile)
        postCompletionNotification(
            title = "Wirid-Tasbih v${manifest.latestVersion} sedia dipasang",
            text = if (canInstall) {
                "Ketik untuk memasang kemas kini sekarang."
            } else {
                "Benarkan pemasangan aplikasi untuk meneruskan."
            },
            pendingIntent = installPendingIntent
        )

        // Elak freeze: lancarkan auto-install melalui MainHandler selepas jeda singkat
        // dan hanya jika kebenaran pasang sedia ada & app aktif di hadapan.
        // Jika skrin off / di latar belakang, notifikasi boleh diketik & kad ReadyToInstall sedia dalam app.
        if (canInstall && UpdateStateHolder.isAppForeground()) {
            val pathCopy = apkFile.absolutePath
            mainHandler.postDelayed({
                ApkInstaller.launchInstall(applicationContext, pathCopy)
            }, 300L)
        }
    }

    private fun acquireWakeLock() {
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            if (wakeLock == null) {
                wakeLock = pm.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "WiridTasbih:UpdateDownloadWakeLock"
                ).apply {
                    setReferenceCounted(false)
                }
            }
            wakeLock?.acquire(WAKE_LOCK_TIMEOUT_MS)
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
    }

    private fun stopServiceCleanly() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val progressChannel = NotificationChannel(
                CHANNEL_PROGRESS_ID,
                getString(R.string.update_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.update_channel_desc)
                setShowBadge(false)
            }
            val readyChannel = NotificationChannel(
                CHANNEL_READY_ID,
                "Kemas Kini Sedia",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Makluman apabila fail kemas kini siap dipasang."
            }
            manager.createNotificationChannel(progressChannel)
            manager.createNotificationChannel(readyChannel)
        }
    }

    private fun buildProgressNotification(
        version: String,
        percent: Int,
        indeterminate: Boolean,
        statusText: String
    ): Notification {
        val cancelIntent = Intent(this, AppUpdateDownloadService::class.java).apply {
            action = ACTION_CANCEL
        }
        val cancelPending = PendingIntent.getService(
            this,
            CANCEL_REQ_CODE,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_PROGRESS_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("Memuat turun Wirid-Tasbih v$version")
            .setContentText(statusText)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setProgress(100, percent, indeterminate)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Batal", cancelPending)
            .build()
    }

    private fun postCompletionNotification(
        title: String,
        text: String,
        pendingIntent: PendingIntent?
    ) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val builder = NotificationCompat.Builder(this, CHANNEL_READY_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
        if (pendingIntent != null) {
            builder.setContentIntent(pendingIntent)
        }
        manager.notify(NOTIF_ID_READY, builder.build())
    }

    private fun updateNotification(id: Int, notification: Notification) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(id, notification)
    }

    private fun formatDownloadProgress(downloaded: Long, total: Long): String {
        val dlMb = downloaded / (1024.0 * 1024.0)
        return if (total > 0L) {
            val totalMb = total / (1024.0 * 1024.0)
            val pct = ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
            String.format("%.1f / %.1f MB (%d%%)", dlMb, totalMb, pct)
        } else {
            String.format("%.1f MB dimuat turun...", dlMb)
        }
    }

    private fun extractManifest(intent: Intent): ReleaseManifest? {
        val version = intent.getStringExtra(EXTRA_VERSION)?.trim().orEmpty()
        val versionCode = intent.getIntExtra(EXTRA_VERSION_CODE, 0)
        val notes = intent.getStringExtra(EXTRA_NOTES).orEmpty()
        val url = intent.getStringExtra(EXTRA_URL)?.trim().orEmpty()
        val apkName = intent.getStringExtra(EXTRA_APK_NAME)?.trim().orEmpty()
        val sha256 = intent.getStringExtra(EXTRA_SHA256)?.trim().orEmpty()
        val updatedAt = intent.getStringExtra(EXTRA_UPDATED_AT).orEmpty()
        if (version.isEmpty() || url.isEmpty()) return null
        return ReleaseManifest(
            latestVersion = version,
            versionCode = versionCode,
            releaseNotes = notes,
            downloadUrl = url,
            apkName = apkName,
            sha256 = sha256,
            updatedAt = updatedAt
        )
    }

    override fun onDestroy() {
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val ACTION_START_DOWNLOAD = "com.muz.wiridtasbih.action.START_UPDATE_DOWNLOAD"
        private const val ACTION_CANCEL = "com.muz.wiridtasbih.action.CANCEL_UPDATE_DOWNLOAD"

        private const val EXTRA_VERSION = "extra_version"
        private const val EXTRA_VERSION_CODE = "extra_version_code"
        private const val EXTRA_NOTES = "extra_notes"
        private const val EXTRA_URL = "extra_url"
        private const val EXTRA_APK_NAME = "extra_apk_name"
        private const val EXTRA_SHA256 = "extra_sha256"
        private const val EXTRA_UPDATED_AT = "extra_updated_at"

        private const val CHANNEL_PROGRESS_ID = "wirid_tasbih_update_progress"
        private const val CHANNEL_READY_ID = "wirid_tasbih_update_ready"
        private const val NOTIF_ID_PROGRESS = 4201
        private const val NOTIF_ID_READY = 4203
        private const val CANCEL_REQ_CODE = 4204

        private const val BUFFER_SIZE = 16 * 1024
        private const val MAX_REDIRECTS = 5
        private const val WAKE_LOCK_TIMEOUT_MS = 15 * 60 * 1000L

        fun startDownload(context: Context, manifest: ReleaseManifest) {
            val intent = Intent(context.applicationContext, AppUpdateDownloadService::class.java).apply {
                action = ACTION_START_DOWNLOAD
                putExtra(EXTRA_VERSION, manifest.latestVersion)
                putExtra(EXTRA_VERSION_CODE, manifest.versionCode)
                putExtra(EXTRA_NOTES, manifest.releaseNotes)
                putExtra(EXTRA_URL, manifest.downloadUrl)
                putExtra(EXTRA_APK_NAME, manifest.apkName)
                putExtra(EXTRA_SHA256, manifest.sha256)
                putExtra(EXTRA_UPDATED_AT, manifest.updatedAt)
            }
            ContextCompat.startForegroundService(context.applicationContext, intent)
        }

        fun cancelDownload(context: Context) {
            val intent = Intent(context.applicationContext, AppUpdateDownloadService::class.java).apply {
                action = ACTION_CANCEL
            }
            runCatching { context.applicationContext.startService(intent) }
        }
    }
}
