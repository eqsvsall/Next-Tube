package com.eqsvsall.nexttube

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import com.eqsvsall.nexttube.ui.AppRoot
import com.eqsvsall.nexttube.ui.theme.DarkPalette
import com.eqsvsall.nexttube.ui.theme.LightPalette
import com.eqsvsall.nexttube.ui.theme.LocalPalette

class MainActivity : ComponentActivity() {
    private val notifPerm = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Prefs.load(this)
        Sfx.init(this)
        Lib.load(this)
        Hub.init(this)
        Hub.connectService(this)
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) notifPerm.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        Store.start()
        if (savedInstanceState == null) Store.handleIntent(intent)

        setContent {
            val dark = when (Prefs.theme) {
                "light" -> false
                "system" -> isSystemInDarkTheme()
                else -> true
            }
            val palette = if (dark) DarkPalette else LightPalette

            DisposableEffect(dark) {
                this@MainActivity.enableEdgeToEdge(
                    statusBarStyle = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                    else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                    navigationBarStyle = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                    else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                )
                onDispose {}
            }

            val scheme = if (dark) {
                darkColorScheme(primary = palette.ink, onPrimary = palette.bg, background = palette.bg, surface = palette.bg, onSurface = palette.ink)
            } else {
                lightColorScheme(primary = palette.ink, onPrimary = palette.bg, background = palette.bg, surface = palette.bg, onSurface = palette.ink)
            }
            CompositionLocalProvider(LocalPalette provides palette) {
                MaterialTheme(colorScheme = scheme) { AppRoot() }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        Store.handleIntent(intent)
    }
}
