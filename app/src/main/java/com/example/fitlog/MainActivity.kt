package com.example.fitlog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.fitlog.data.model.ThemeMode
import com.example.fitlog.ui.FitLogApp
import com.example.fitlog.ui.theme.FitlogTheme

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val userPreferencesRepository =
            (application as FitLogApplication).container.userPreferencesRepository

        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            val themeMode by userPreferencesRepository.themeMode.collectAsStateWithLifecycle(
                initialValue = ThemeMode.SYSTEM
            )
            val dynamicColor by userPreferencesRepository.dynamicColor.collectAsStateWithLifecycle(
                initialValue = true
            )
            val systemDark = isSystemInDarkTheme()
            val useDarkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            FitlogTheme(
                darkTheme = useDarkTheme,
                dynamicColor = dynamicColor
            ) {
                FitLogApp(windowSize = windowSizeClass.widthSizeClass)
            }
        }
    }
}
