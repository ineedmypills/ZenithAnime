package com.pilldev.zenith.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

@Immutable
public data class ZenithSemanticColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
) {
    public companion object {
        public val Light: ZenithSemanticColors =
            ZenithSemanticColors(
                success = SuccessLight,
                onSuccess = OnSuccessLight,
                successContainer = SuccessContainerLight,
                onSuccessContainer = OnSuccessContainerLight,
            )

        public val Dark: ZenithSemanticColors =
            ZenithSemanticColors(
                success = SuccessDark,
                onSuccess = OnSuccessDark,
                successContainer = SuccessContainerDark,
                onSuccessContainer = OnSuccessContainerDark,
            )
    }
}

public val ColorScheme.success: Color
    @Composable
    @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) SuccessDark else SuccessLight

public val ColorScheme.onSuccess: Color
    @Composable
    @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) OnSuccessDark else OnSuccessLight

public val ColorScheme.successContainer: Color
    @Composable
    @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) SuccessContainerDark else SuccessContainerLight

public val ColorScheme.onSuccessContainer: Color
    @Composable
    @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) OnSuccessContainerDark else OnSuccessContainerLight

internal val StandardDarkColorScheme =
    darkColorScheme(
        primary = Purple80,
        onPrimary = Color(0xFF381E72),
        primaryContainer = Color(0xFF4F378B),
        onPrimaryContainer = Color(0xFFEADDFF),
        secondary = PurpleGrey80,
        onSecondary = Color(0xFF332D41),
        secondaryContainer = Color(0xFF4A4458),
        onSecondaryContainer = Color(0xFFE8DEF8),
        tertiary = Pink80,
        onTertiary = Color(0xFF492532),
        tertiaryContainer = Color(0xFF633B48),
        onTertiaryContainer = Color(0xFFFFD8E4),
        background = Color(0xFF141218),
        onBackground = Color(0xFFE6E0E9),
        surface = Color(0xFF141218),
        onSurface = Color(0xFFE6E0E9),
        surfaceVariant = Color(0xFF49454F),
        onSurfaceVariant = Color(0xFFCAC4D0),
        surfaceContainerLowest = Color(0xFF0F0D13),
        surfaceContainerLow = Color(0xFF1D1B20),
        surfaceContainer = Color(0xFF211F26),
        surfaceContainerHigh = Color(0xFF2B2930),
        surfaceContainerHighest = Color(0xFF36343B),
        surfaceDim = Color(0xFF141218),
        surfaceBright = Color(0xFF3B383E),
        outline = Color(0xFF938F99),
        outlineVariant = Color(0xFF49454F),
        error = Color(0xFFF2B8B5),
        onError = Color(0xFF601410),
        errorContainer = Color(0xFF8C1D18),
        onErrorContainer = Color(0xFFF9DEDC),
    )

internal val ZenithNeonColorScheme =
    darkColorScheme(
        primary = ZenithPrimary,
        onPrimary = Color(0xFF003A00),
        primaryContainer = Color(0xFF005300),
        onPrimaryContainer = Color(0xFF8EFF6A),
        secondary = ZenithEmerald,
        onSecondary = Color(0xFF003825),
        secondaryContainer = Color(0xFF005138),
        onSecondaryContainer = Color(0xFF6FFBCA),
        tertiary = ZenithSecondary,
        onTertiary = Color(0xFF00390A),
        tertiaryContainer = Color(0xFF12521C),
        onTertiaryContainer = Color(0xFFA7F5A7),
        background = Color(0xFF080808),
        onBackground = Color(0xFFF5F5F5),
        surface = Color(0xFF080808),
        onSurface = Color(0xFFF5F5F5),
        surfaceVariant = Color(0xFF1E1E1E),
        onSurfaceVariant = Color(0xFFC4C8C2),
        surfaceContainerLowest = Color(0xFF050505),
        surfaceContainerLow = Color(0xFF101010),
        surfaceContainer = Color(0xFF141414),
        surfaceContainerHigh = Color(0xFF1E1E1E),
        surfaceContainerHighest = Color(0xFF282828),
        surfaceDim = Color(0xFF080808),
        surfaceBright = Color(0xFF333333),
        outline = Color(0xFF8C9389),
        outlineVariant = Color(0xFF2A2A2A),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
    )

internal val ZenithLightColorScheme =
    lightColorScheme(
        primary = Color(0xFF0C8233),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFC4F7B8),
        onPrimaryContainer = Color(0xFF053314),
        secondary = Color(0xFF057A55),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFC2F3DF),
        onSecondaryContainer = Color(0xFF043324),
        tertiary = Color(0xFF2D6A4F),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFD0F0E0),
        onTertiaryContainer = Color(0xFF0A2E1E),
        background = Color(0xFFF6F6F3),
        onBackground = Color(0xFF111111),
        surface = Color(0xFFF6F6F3),
        onSurface = Color(0xFF111111),
        surfaceVariant = Color(0xFFE6E6DF),
        onSurfaceVariant = Color(0xFF4A4A45),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFFAFAF7),
        surfaceContainer = Color(0xFFECECE7),
        surfaceContainerHigh = Color(0xFFE4E4DE),
        surfaceContainerHighest = Color(0xFFDCDCD5),
        surfaceDim = Color(0xFFD8D8D0),
        surfaceBright = Color.White,
        outline = Color(0xFF75756E),
        outlineVariant = Color(0xFFD4D4CD),
        error = Color(0xFFBA1A1A),
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
    )

internal val LightColorScheme =
    lightColorScheme(
        primary = Purple40,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFEADDFF),
        onPrimaryContainer = Color(0xFF21005D),
        secondary = PurpleGrey40,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE8DEF8),
        onSecondaryContainer = Color(0xFF1D192B),
        tertiary = Pink40,
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFFD8E4),
        onTertiaryContainer = Color(0xFF31111D),
        background = Color(0xFFFEF7FF),
        onBackground = Color(0xFF1D1B20),
        surface = Color(0xFFFEF7FF),
        onSurface = Color(0xFF1D1B20),
        surfaceVariant = Color(0xFFE7E0EC),
        onSurfaceVariant = Color(0xFF49454F),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF7F2FA),
        surfaceContainer = Color(0xFFF3EDF7),
        surfaceContainerHigh = Color(0xFFECE6F0),
        surfaceContainerHighest = Color(0xFFE6E0E9),
        surfaceDim = Color(0xFFDED8E1),
        surfaceBright = Color(0xFFFEF7FF),
        outline = Color(0xFF79747E),
        outlineVariant = Color(0xFFCAC4D0),
        error = Color(0xFFB3261E),
        onError = Color.White,
        errorContainer = Color(0xFFF9DEDC),
        onErrorContainer = Color(0xFF410E0B),
    )

fun ColorScheme.toAmoled(): ColorScheme =
    copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceDim = Color.Black,
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color(0xFF0D0D0D),
        surfaceContainer = Color(0xFF141414),
        surfaceContainerHigh = Color(0xFF1E1E1E),
        surfaceContainerHighest = Color(0xFF282828),
        surfaceBright = Color(0xFF303030),
        surfaceVariant = Color(0xFF1E1E1E),
    )
