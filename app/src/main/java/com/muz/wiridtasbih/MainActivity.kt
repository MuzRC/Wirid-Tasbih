package com.muz.wiridtasbih

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.muz.wiridtasbih.data.content.ContentRepository
import com.muz.wiridtasbih.data.preferences.AppPreferencesRepository
import com.muz.wiridtasbih.ui.navigation.MainAppShell
import com.muz.wiridtasbih.ui.permissions.PermissionOnboardingScreen
import com.muz.wiridtasbih.ui.theme.WiridTasbihTheme
import com.muz.wiridtasbih.update.UpdateStateHolder

/**
 * Titik masuk utama aplikasi Wirid-Tasbih (com.muz.wiridtasbih).
 * Mengurus tema langsung (Sistem/Cerah/Gelap/AMOLED + pilihan palet warna),
 * skrin kebenaran awal (Lokasi & Notifikasi), penjejak foreground untuk auto-install selamat,
 * dan rangka navigasi 4 tab utama.
 */
class MainActivity : ComponentActivity() {

    private lateinit var prefsRepo: AppPreferencesRepository
    private lateinit var contentRepo: ContentRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        prefsRepo = AppPreferencesRepository(applicationContext)
        contentRepo = ContentRepository(applicationContext)

        setContent {
            val settings by prefsRepo.state.collectAsState()

            WiridTasbihTheme(
                themeMode = settings.themeMode,
                accentPalette = settings.accentPalette
            ) {
                if (!settings.onboardingCompleted) {
                    PermissionOnboardingScreen(
                        onFinished = {
                            prefsRepo.setOnboardingCompleted(true)
                        }
                    )
                } else {
                    MainAppShell(
                        settings = settings,
                        prefsRepo = prefsRepo,
                        contentRepo = contentRepo
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        UpdateStateHolder.setAppForeground(true)
    }

    override fun onStop() {
        UpdateStateHolder.setAppForeground(false)
        super.onStop()
    }
}
