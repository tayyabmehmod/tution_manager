package com.tuition.feemanager.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// ── Light scheme ──────────────────────────────────────────────────────────────
private val LightColors = lightColorScheme(
    primary            = Color(0xFF006874),
    onPrimary          = Color(0xFFFFFFFF),
    primaryContainer   = Color(0xFF97F0FF),
    onPrimaryContainer = Color(0xFF001F24),
    secondary          = Color(0xFF4A6267),
    onSecondary        = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCE7EC),
    onSecondaryContainer = Color(0xFF051F23),
    tertiary           = Color(0xFF525E7D),
    onTertiary         = Color(0xFFFFFFFF),
    tertiaryContainer  = Color(0xFFDAE2FF),
    onTertiaryContainer = Color(0xFF0D1B37),
    error              = Color(0xFFBA1A1A),
    onError            = Color(0xFFFFFFFF),
    errorContainer     = Color(0xFFFFDAD6),
    onErrorContainer   = Color(0xFF410002),
    background         = Color(0xFFFAFDFD),
    onBackground       = Color(0xFF191C1D),
    surface            = Color(0xFFFAFDFD),
    onSurface          = Color(0xFF191C1D),
    surfaceVariant     = Color(0xFFDBE4E6),
    onSurfaceVariant   = Color(0xFF3F484A),
    outline            = Color(0xFF6F797A),
    outlineVariant     = Color(0xFFBFC8CA),
)

// ── Dark scheme ───────────────────────────────────────────────────────────────
private val DarkColors = darkColorScheme(
    primary            = Color(0xFF4FD8EB),
    onPrimary          = Color(0xFF00363D),
    primaryContainer   = Color(0xFF004F57),
    onPrimaryContainer = Color(0xFF97F0FF),
    secondary          = Color(0xFFB1CBD0),
    onSecondary        = Color(0xFF1C3438),
    secondaryContainer = Color(0xFF334B4F),
    onSecondaryContainer = Color(0xFFCCE7EC),
    tertiary           = Color(0xFFBBC6EA),
    onTertiary         = Color(0xFF24304D),
    tertiaryContainer  = Color(0xFF3B4664),
    onTertiaryContainer = Color(0xFFDAE2FF),
    error              = Color(0xFFFFB4AB),
    onError            = Color(0xFF690005),
    errorContainer     = Color(0xFF93000A),
    onErrorContainer   = Color(0xFFFFDAD6),
    background         = Color(0xFF191C1D),
    onBackground       = Color(0xFFE1E3E3),
    surface            = Color(0xFF191C1D),
    onSurface          = Color(0xFFE1E3E3),
    surfaceVariant     = Color(0xFF3F484A),
    onSurfaceVariant   = Color(0xFFBFC8CA),
    outline            = Color(0xFF899294),
    outlineVariant     = Color(0xFF3F484A),
)

@Composable
fun AppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        // Material You dynamic color (Android 12+)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else      -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
