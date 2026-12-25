package com.pracely.android

import android.app.UiModeManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.getSystemService
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.pracely.android.feature.settings.parsePracelyBackup
import com.pracely.android.navigation.PracelyNavHost
import com.pracely.core.datastore.ThemeMode
import com.pracely.core.datastore.UserPreferences
import com.pracely.core.datastore.UserPreferencesRepository
import com.pracely.core.ui.theme.PracelyTheme
import com.pracely.domain.repository.ShipmentWriteRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var preferencesRepository: UserPreferencesRepository

    @Inject
    lateinit var writeRepository: ShipmentWriteRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        // System splash only; no Compose brand overlay.
        val splash = installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Draw nothing until the chosen theme is known, or a dark-theme user sees a light flash.
        val savedPreferences = preferencesRepository.preferences
            .stateIn(lifecycleScope, SharingStarted.Eagerly, initialValue = null)
        val giveUpAt = SystemClock.uptimeMillis() + PREFERENCES_WAIT_MILLIS
        splash.setKeepOnScreenCondition {
            savedPreferences.value == null && SystemClock.uptimeMillis() < giveUpAt
        }

        maybeImportDebugBackup(intent)

        setContent {
            val saved by savedPreferences.collectAsStateWithLifecycle()
            val prefs = saved ?: UserPreferences()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (prefs.themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> systemDark
            }

            LaunchedEffect(saved?.themeMode) {
                saved?.let { applyNightMode(it.themeMode) }
            }

            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.Transparent.toArgb())
                    } else {
                        SystemBarStyle.light(
                            Color.Transparent.toArgb(),
                            Color.Transparent.toArgb(),
                        )
                    },
                    navigationBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.Transparent.toArgb())
                    } else {
                        SystemBarStyle.light(
                            Color.Transparent.toArgb(),
                            Color.Transparent.toArgb(),
                        )
                    },
                )
                onDispose { }
            }

            PracelyTheme(darkTheme = darkTheme, dynamicColor = prefs.dynamicColor) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    PracelyNavHost()
                }
            }
        }
    }

    private fun applyNightMode(themeMode: ThemeMode) {
        val nightMode = when (themeMode) {
            ThemeMode.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
            ThemeMode.DARK -> AppCompatDelegate.MODE_NIGHT_YES
            ThemeMode.SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
        if (AppCompatDelegate.getDefaultNightMode() != nightMode) {
            AppCompatDelegate.setDefaultNightMode(nightMode)
        }
        // Android draws the next launch's splash before our code runs, and remembers this for it.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService<UiModeManager>()?.setApplicationNightMode(
                when (themeMode) {
                    ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
                    ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
                    ThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
                },
            )
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // uiMode is listed in configChanges — Compose picks up LocalConfiguration
        // and re-evaluates isSystemInDarkTheme() without destroying the activity.
    }

    /**
     * Debug-only: import seeded shipments for screenshot / QA capture.
     *
     * - `--ez pracely_seed_screenshots true` → loads `assets/screenshot_seed_backup.json`
     * - `--es pracely_import_backup /path` → reads that file (when readable)
     */
    private fun maybeImportDebugBackup(launchIntent: android.content.Intent) {
        if (!BuildConfig.DEBUG) return
        val fromAssets = launchIntent.getBooleanExtra(EXTRA_DEBUG_SEED_SCREENSHOTS, false)
        val path = launchIntent.getStringExtra(EXTRA_DEBUG_IMPORT_BACKUP)
        if (!fromAssets && path.isNullOrBlank()) return
        lifecycleScope.launch {
            val imported = withContext(Dispatchers.IO) {
                runCatching {
                    val json = if (fromAssets) {
                        assets.open(SCREENSHOT_SEED_ASSET).bufferedReader().use { it.readText() }
                    } else {
                        File(path!!).readText()
                    }
                    val preview = parsePracelyBackup(json).getOrThrow()
                    writeRepository.importShipmentDetails(preview.details)
                    preview.shipmentCount
                }.onFailure { Timber.w(it, "Debug backup import failed") }
                    .getOrNull()
            }
            if (imported != null) {
                Timber.i("Debug backup imported %d shipment(s)", imported)
            }
        }
    }

    companion object {
        const val EXTRA_DEBUG_IMPORT_BACKUP = "pracely_import_backup"
        const val EXTRA_DEBUG_SEED_SCREENSHOTS = "pracely_seed_screenshots"

        /** Reading preferences takes milliseconds; never hold the splash for a stuck disk. */
        private const val PREFERENCES_WAIT_MILLIS = 1_000L
        private const val SCREENSHOT_SEED_ASSET = "screenshot_seed_backup.json"
    }
}
