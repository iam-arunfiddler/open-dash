package com.opendash.browser.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.opendash.browser.model.ThemeMode
import kotlinx.coroutines.delay
import java.util.Calendar

object ClockThemeSchedule {
    fun isDaytime(hour: Int, dayStartHour: Int, nightStartHour: Int): Boolean {
        val h = hour.coerceIn(0, 23)
        val day = dayStartHour.coerceIn(0, 23)
        val night = nightStartHour.coerceIn(0, 23)
        return when {
            day == night -> true
            day < night -> h in day until night
            else -> h >= day || h < night
        }
    }
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF0284C7),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = Color(0xFF4F46E5),
    onSecondary = Color.White,
    background = Color(0xFFF4F7FB),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE9EEF5),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF042235),
    primaryContainer = Color(0xFF0C3552),
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = Color(0xFF818CF8),
    onSecondary = Color(0xFF15123D),
    background = Color(0xFF060A14),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF0D1424),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF151F33),
    onSurfaceVariant = Color(0xFFA3B3C9),
    outline = Color(0xFF28354D)
)

private val AmoledColors = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF001C2B),
    primaryContainer = Color(0xFF082E47),
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = Color(0xFFA5B4FC),
    onSecondary = Color(0xFF161341),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF0A0D14),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF141923),
    onSurfaceVariant = Color(0xFFA3B1C6),
    outline = Color(0xFF242D3D)
)

@Composable
fun OpenDashTheme(
    themeMode: ThemeMode,
    dayStartHour: Int = 6,
    nightStartHour: Int = 18,
    nightThemeIsAmoled: Boolean = true,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    var currentHour by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }

    LaunchedEffect(themeMode) {
        if (themeMode == ThemeMode.AUTO_CLOCK) {
            while (true) {
                currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                delay(30_000L)
            }
        }
    }

    val colors = when (themeMode) {
        ThemeMode.LIGHT -> LightColors
        ThemeMode.DARK -> DarkColors
        ThemeMode.AMOLED -> AmoledColors
        ThemeMode.SYSTEM -> if (systemDark) DarkColors else LightColors
        ThemeMode.AUTO_CLOCK -> {
            if (ClockThemeSchedule.isDaytime(currentHour, dayStartHour, nightStartHour)) {
                LightColors
            } else if (nightThemeIsAmoled) {
                AmoledColors
            } else {
                DarkColors
            }
        }
    }

    MaterialTheme(
        colorScheme = colors,
        content = content
    )
}
