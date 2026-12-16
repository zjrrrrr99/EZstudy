package com.tcnzhou.ezstudy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.tcnzhou.ezstudy.data.prefs.SettingsStore
import com.tcnzhou.ezstudy.ui.EzStudyApp
import com.tcnzhou.ezstudy.ui.theme.EZstudyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val settings = remember { SettingsStore(context) }
            var themeMode by rememberSaveable { mutableStateOf(settings.themeMode) }
            val darkTheme = when (themeMode) {
                SettingsStore.THEME_LIGHT -> false
                SettingsStore.THEME_DARK -> true
                else -> isSystemInDarkTheme()
            }
            EZstudyTheme(darkTheme = darkTheme) {
                EzStudyApp(
                    themeMode = themeMode,
                    onThemeModeChange = { mode ->
                        settings.themeMode = mode
                        themeMode = mode
                    },
                )
            }
        }
    }
}
