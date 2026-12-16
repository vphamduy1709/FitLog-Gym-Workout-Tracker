package com.example.fitlog.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = FitLogBlue80,
    onPrimary = FitLogOnBlue20,
    primaryContainer = FitLogBlueContainer30,
    onPrimaryContainer = FitLogOnBlueContainer90,
    secondary = FitLogSlate80,
    onSecondary = FitLogOnSlate20,
    secondaryContainer = FitLogSlateContainer30,
    onSecondaryContainer = FitLogOnSlateContainer90,
    tertiary = FitLogGold80,
    onTertiary = FitLogOnGold20,
    tertiaryContainer = FitLogGoldContainer30,
    onTertiaryContainer = FitLogOnGoldContainer90
)

private val LightColorScheme = lightColorScheme(
    primary = FitLogBlue40,
    onPrimary = FitLogOnBlue40,
    primaryContainer = FitLogBlueContainer90,
    onPrimaryContainer = FitLogOnBlueContainer10,
    secondary = FitLogSlate40,
    onSecondary = FitLogOnSlate40,
    secondaryContainer = FitLogSlateContainer90,
    onSecondaryContainer = FitLogOnSlateContainer10,
    tertiary = FitLogGold40,
    onTertiary = FitLogOnGold40,
    tertiaryContainer = FitLogGoldContainer90,
    onTertiaryContainer = FitLogOnGoldContainer10
)

@Composable
fun FitlogTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color hỗ trợ từ Android 12+ (API 31)
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    // Đồng bộ màu chữ/icon trên thanh trạng thái và thanh điều hướng hệ thống theo Sáng / Tối
    // để không bị chìm chữ khi người dùng tự bật/tắt Dark Mode khác với cài đặt máy.
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !darkTheme
                insetsController.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
