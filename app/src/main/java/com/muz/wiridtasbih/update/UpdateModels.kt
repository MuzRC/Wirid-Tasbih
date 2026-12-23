package com.muz.wiridtasbih.update

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Data manifest kemas kini yang dibaca daripada version.json di GitHub.
 */
data class ReleaseManifest(
    val latestVersion: String,
    val versionCode: Int,
    val releaseNotes: String,
    val downloadUrl: String,
    val apkName: String,
    val sha256: String,
    val updatedAt: String
)

/**
 * Keadaan kitaran hayat semakan, muat turun latar belakang, dan pemasangan APK.
 */
sealed interface AppUpdateState {
    data object Idle : AppUpdateState
    data object Checking : AppUpdateState
    data class UpToDate(val currentVersion: String) : AppUpdateState
    data class Available(
        val manifest: ReleaseManifest,
        val isAlreadyDownloaded: Boolean = false,
        val cachedApkPath: String? = null
    ) : AppUpdateState
    data class Downloading(
        val manifest: ReleaseManifest,
        val progressPercent: Int,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : AppUpdateState
    data class Verifying(val manifest: ReleaseManifest) : AppUpdateState
    data class ReadyToInstall(
        val manifest: ReleaseManifest,
        val apkPath: String,
        val needsInstallPermission: Boolean = false
    ) : AppUpdateState
    data class Error(
        val message: String,
        val manifest: ReleaseManifest? = null
    ) : AppUpdateState
}

/**
 * Pemegang keadaan reaktif (singleton) yang menghubungkan AppUpdateDownloadService
 * dengan antaramuka Compose tanpa kebocoran konteks Activity.
 */
object UpdateStateHolder {

    private val _state = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    val state: StateFlow<AppUpdateState> = _state.asStateFlow()

    private val appInForeground = AtomicBoolean(false)

    fun setState(newState: AppUpdateState) {
        _state.value = newState
    }

    fun setAppForeground(inForeground: Boolean) {
        appInForeground.set(inForeground)
    }

    fun isAppForeground(): Boolean = appInForeground.get()

    fun resetIfTerminal() {
        val current = _state.value
        if (current is AppUpdateState.UpToDate || current is AppUpdateState.Error) {
            _state.value = AppUpdateState.Idle
        }
    }
}
