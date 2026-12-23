package com.muz.wiridtasbih.update

import android.content.Context
import com.muz.wiridtasbih.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

/**
 * Menyemak version.json daripada GitHub secara selamat (HTTPS sahaja + pengesahan hos)
 * dan membandingkan kod versi dengan binaan semasa aplikasi.
 */
object UpdateChecker {

    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 20_000
    private const val MAX_MANIFEST_BYTES = 128 * 1024

    private val ALLOWED_DOWNLOAD_HOSTS = setOf(
        "github.com",
        "raw.githubusercontent.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "github-releases.githubusercontent.com"
    )

    fun isTrustedHttpsUrl(urlString: String): Boolean {
        return try {
            val uri = URI(urlString.trim())
            val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
            val host = uri.host?.lowercase(Locale.US) ?: return false
            if (scheme != "https") return false
            host in ALLOWED_DOWNLOAD_HOSTS || host.endsWith(".githubusercontent.com")
        } catch (_: Exception) {
            false
        }
    }

    fun sanitizeApkFileName(rawName: String, version: String): String {
        val fallback = "Wirid-Tasbih-v${version.replace(Regex("[^0-9A-Za-z._-]"), "")}-signed.apk"
        val clean = rawName.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[^0-9A-Za-z._-]"), "")
        return if (clean.isNotBlank() && clean.endsWith(".apk", ignoreCase = true)) {
            clean.take(120)
        } else {
            fallback
        }
    }

    suspend fun checkForUpdate(context: Context): AppUpdateState = withContext(Dispatchers.IO) {
        val manifestUrl = BuildConfig.UPDATE_MANIFEST_URL
        if (!isTrustedHttpsUrl(manifestUrl)) {
            val err = AppUpdateState.Error("URL manifest kemas kini tidak sah.")
            UpdateStateHolder.setState(err)
            return@withContext err
        }

        UpdateStateHolder.setState(AppUpdateState.Checking)

        var conn: HttpURLConnection? = null
        try {
            val cacheBuster = if (manifestUrl.contains("?")) "&t=" else "?t="
            val url = URL("$manifestUrl$cacheBuster${System.currentTimeMillis()}")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                useCaches = false
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("User-Agent", "WiridTasbih/${BuildConfig.VERSION_NAME}")
            }

            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                val upToDate = AppUpdateState.UpToDate(BuildConfig.VERSION_NAME)
                UpdateStateHolder.setState(upToDate)
                return@withContext upToDate
            }
            if (code !in 200..299) {
                val err = AppUpdateState.Error("Gagal menyemak kemas kini (HTTP $code).")
                UpdateStateHolder.setState(err)
                return@withContext err
            }

            val body = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                val sb = StringBuilder()
                val buf = CharArray(2048)
                var total = 0
                while (true) {
                    val read = reader.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_MANIFEST_BYTES) {
                        throw IllegalStateException("Saiz manifest terlalu besar.")
                    }
                    sb.append(buf, 0, read)
                }
                sb.toString()
            }

            val json = JSONObject(body)
            val latestVersion = json.optString("latestVersion").trim()
            val versionCode = json.optInt("versionCode", 0)
            val releaseNotes = json.optString("releaseNotes").trim()
            val downloadUrl = json.optString("downloadUrl").trim()
            val apkName = sanitizeApkFileName(json.optString("apkName"), latestVersion)
            val sha256 = json.optString("sha256").trim().lowercase(Locale.US)
            val updatedAt = json.optString("updatedAt").trim()

            if (latestVersion.isEmpty() || versionCode <= 0 || !isTrustedHttpsUrl(downloadUrl)) {
                val err = AppUpdateState.Error("Format maklumat kemas kini tidak sah.")
                UpdateStateHolder.setState(err)
                return@withContext err
            }

            if (versionCode <= BuildConfig.VERSION_CODE) {
                val upToDate = AppUpdateState.UpToDate(BuildConfig.VERSION_NAME)
                UpdateStateHolder.setState(upToDate)
                return@withContext upToDate
            }

            val manifest = ReleaseManifest(
                latestVersion = latestVersion,
                versionCode = versionCode,
                releaseNotes = releaseNotes.ifEmpty {
                    "- Penambahbaikan prestasi dan kestabilan aplikasi Wirid-Tasbih."
                },
                downloadUrl = downloadUrl,
                apkName = apkName,
                sha256 = sha256,
                updatedAt = updatedAt
            )

            // Semak sama ada fail APK versi ini sudah siap dimuat turun & sah SHA-256
            val cachedFile = File(ApkInstaller.getUpdatesDir(context), apkName)
            val alreadyValid = cachedFile.exists() && cachedFile.length() > 0L && (
                sha256.isBlank() || computeSha256(cachedFile).equals(sha256, ignoreCase = true)
            )

            val result = AppUpdateState.Available(
                manifest = manifest,
                isAlreadyDownloaded = alreadyValid,
                cachedApkPath = if (alreadyValid) cachedFile.absolutePath else null
            )
            UpdateStateHolder.setState(result)
            result
        } catch (e: Exception) {
            val msg = when {
                e is java.net.UnknownHostException -> "Tiada sambungan internet. Sila semak rangkaian anda."
                e is java.net.SocketTimeoutException -> "Sambungan ke pelayan tamat masa. Cuba lagi sebentar lagi."
                else -> "Ralat menyemak kemas kini: ${e.message ?: "Tidak diketahui"}"
            }
            val err = AppUpdateState.Error(msg)
            UpdateStateHolder.setState(err)
            err
        } finally {
            conn?.disconnect()
        }
    }

    fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { fis ->
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val read = fis.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
