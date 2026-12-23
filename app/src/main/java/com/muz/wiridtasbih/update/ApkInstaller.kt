package com.muz.wiridtasbih.update

import android.app.PendingIntent
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File

/**
 * Menguruskan laluan fail APK kemas kini dalam cache/updates/ dan pelancaran pemasang
 * sistem Android secara selamat tanpa menyebabkan UI beku (freeze).
 */
object ApkInstaller {

    private const val UPDATES_SUBDIR = "updates"
    private const val APK_MIME_TYPE = "application/vnd.android.package-archive"

    fun getUpdatesDir(context: Context): File {
        val dir = File(context.applicationContext.cacheDir, UPDATES_SUBDIR)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    /**
     * Memastikan fail berada strictly dalam cache/updates/ (elak path traversal).
     */
    fun isSafeUpdateFile(context: Context, file: File): Boolean {
        return try {
            val baseCanonical = getUpdatesDir(context).canonicalPath
            val fileCanonical = file.canonicalPath
            fileCanonical.startsWith(baseCanonical + File.separator) &&
                file.exists() &&
                file.isFile &&
                file.length() > 0L
        } catch (_: Exception) {
            false
        }
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.applicationContext.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openUnknownSourcesSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun buildInstallIntent(context: Context, apkFile: File): Intent? {
        if (!isSafeUpdateFile(context, apkFile)) return null
        val appContext = context.applicationContext
        val authority = "${appContext.packageName}.fileprovider"
        val apkUri = FileProvider.getUriForFile(appContext, authority, apkFile)

        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, APK_MIME_TYPE)
            clipData = ClipData.newRawUri("APK Kemas Kini", apkUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
    }

    fun buildInstallPendingIntent(context: Context, apkFile: File): PendingIntent? {
        val installIntent = buildInstallIntent(context, apkFile) ?: return null
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getActivity(
            context.applicationContext,
            INSTALL_PENDING_REQ_CODE,
            installIntent,
            flags
        )
    }

    /**
     * Melancarkan pemasang APK tanpa menyekat thread utama.
     * Mengembalikan true jika intent pemasangan berjaya dihantar ke sistem.
     */
    fun launchInstall(context: Context, apkPath: String): Boolean {
        val apkFile = File(apkPath)
        val intent = buildInstallIntent(context, apkFile) ?: return false
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun cleanupOldApks(context: Context, keepFileName: String? = null) {
        val dir = getUpdatesDir(context)
        dir.listFiles()?.forEach { file ->
            if (file.isFile && file.name != keepFileName) {
                runCatching { file.delete() }
            }
        }
    }

    private const val INSTALL_PENDING_REQ_CODE = 4202
}
