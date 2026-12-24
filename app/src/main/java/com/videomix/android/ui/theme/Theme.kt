package com.videomix.android.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.videomix.android.R
import com.videomix.android.ui.designsystem.DarkVmColors
import com.videomix.android.ui.designsystem.LightVmColors
import com.videomix.android.ui.designsystem.LocalVmColors
import com.videomix.android.ui.designsystem.VmExtendedColors
import com.videomix.android.ui.designsystem.VmRadius
import com.videomix.android.ui.designsystem.VmSizes
import com.videomix.android.ui.designsystem.VmSpacing

val TajawalFontFamily = FontFamily(
    Font(R.font.tajawal_regular, FontWeight.Normal),
    Font(R.font.tajawal_medium, FontWeight.Medium),
    Font(R.font.tajawal_bold, FontWeight.Bold),
    Font(R.font.tajawal_extrabold, FontWeight.ExtraBold)
)

val CairoFontFamily = FontFamily(
    Font(R.font.cairo_regular, FontWeight.Normal),
    Font(R.font.cairo_regular, FontWeight.Bold)
)

val AmiriFontFamily = FontFamily(
    Font(R.font.amiri_regular, FontWeight.Normal),
    Font(R.font.amiri_bold, FontWeight.Bold)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF4F46E5),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE6E4FF),
    onPrimaryContainer = Color(0xFF171264),
    secondary = Color(0xFF0D9488),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCF2EC),
    onSecondaryContainer = Color(0xFF003831),
    tertiary = Color(0xFFC2720A),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE8CA),
    onTertiaryContainer = Color(0xFF422400),
    background = Color(0xFFF5F6FA),
    onBackground = Color(0xFF141726),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF141726),
    surfaceVariant = Color(0xFFECEEF6),
    onSurfaceVariant = Color(0xFF565C70),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF0F2F8),
    surfaceContainer = Color(0xFFEBEEF5),
    surfaceContainerHigh = Color(0xFFE5E8F2),
    surfaceContainerHighest = Color(0xFFDFE3EE),
    outline = Color(0xFFC5CADA),
    outlineVariant = Color(0xFFE3E6F0),
    error = Color(0xFFBE2F4A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDCE2),
    onErrorContainer = Color(0xFF410012)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFAFA9FF),
    onPrimary = Color(0xFF1F1675),
    primaryContainer = Color(0xFF312A8E),
    onPrimaryContainer = Color(0xFFE8E6FF),
    secondary = Color(0xFF5EEAD4),
    onSecondary = Color(0xFF003730),
    secondaryContainer = Color(0xFF0E473F),
    onSecondaryContainer = Color(0xFFC5F5EC),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF3E2600),
    tertiaryContainer = Color(0xFF523304),
    onTertiaryContainer = Color(0xFFFFE5B4),
    background = Color(0xFF0D0F17),
    onBackground = Color(0xFFECEEF6),
    surface = Color(0xFF161925),
    onSurface = Color(0xFFECEEF6),
    surfaceVariant = Color(0xFF212536),
    onSurfaceVariant = Color(0xFFAEB4C8),
    surfaceContainerLowest = Color(0xFF0B0D14),
    surfaceContainerLow = Color(0xFF121420),
    surfaceContainer = Color(0xFF181B28),
    surfaceContainerHigh = Color(0xFF1E2232),
    surfaceContainerHighest = Color(0xFF25293C),
    outline = Color(0xFF42475E),
    outlineVariant = Color(0x24FFFFFF),
    error = Color(0xFFFF8899),
    onError = Color(0xFF500016),
    errorContainer = Color(0xFF5E1929),
    onErrorContainer = Color(0xFFFFDAE0)
)

private val VideoMixTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = TajawalFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = TajawalFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp,
        lineHeight = 33.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = TajawalFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 27.sp
    ),
    titleLarge = TextStyle(
        fontFamily = TajawalFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = TajawalFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    titleSmall = TextStyle(
        fontFamily = TajawalFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = TajawalFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 23.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = TajawalFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = TajawalFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = TajawalFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 19.sp
    ),
    labelMedium = TextStyle(
        fontFamily = TajawalFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = TajawalFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp
    )
)

private val VideoMixShapes = Shapes(
    extraSmall = RoundedCornerShape(VmRadius.xs),
    small = RoundedCornerShape(VmRadius.sm),
    medium = RoundedCornerShape(VmRadius.md),
    large = RoundedCornerShape(VmRadius.lg),
    extraLarge = RoundedCornerShape(VmRadius.xl)
)

/**
 * Convenience accessor for VideoMix design system tokens inside Composables.
 */
object VideoMixTheme {
    val colors: VmExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalVmColors.current

    val spacing: VmSpacing = VmSpacing
    val radius: VmRadius = VmRadius
    val sizes: VmSizes = VmSizes
}

private val EditorDarkColorScheme = DarkColorScheme.copy(
    primary = Color(0xFFAFA9FF),
    onPrimary = Color(0xFF1F1675),
    primaryContainer = Color(0xFF312A8E),
    onPrimaryContainer = Color(0xFFE8E6FF),
    secondary = Color(0xFF5EEAD4),
    onSecondary = Color(0xFF003730),
    secondaryContainer = Color(0xFF0E473F),
    onSecondaryContainer = Color(0xFFC5F5EC),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF3E2600),
    tertiaryContainer = Color(0xFF523304),
    onTertiaryContainer = Color(0xFFFFE5B4),
    background = Color(0xFF0D0F17),
    onBackground = Color(0xFFECEEF6),
    surface = Color(0xFF161925),
    onSurface = Color(0xFFECEEF6),
    surfaceVariant = Color(0xFF212536),
    onSurfaceVariant = Color(0xFFAEB4C8),
    surfaceContainerLowest = Color(0xFF0B0D14),
    surfaceContainerLow = Color(0xFF121420),
    surfaceContainer = Color(0xFF181B28),
    surfaceContainerHigh = Color(0xFF1E2232),
    surfaceContainerHighest = Color(0xFF25293C),
    outline = Color(0xFF42475E),
    outlineVariant = Color(0x24FFFFFF),
    error = Color(0xFFFB7185),
    onError = Color(0xFF4C0519),
    errorContainer = Color(0xFF5E1929),
    onErrorContainer = Color(0xFFFFE4E6)
)

private val EditorDarkVmColors = DarkVmColors.copy(
    studioCanvas = Color(0xFF090B12),
    studioCanvasBorder = Color(0xFF262A3C),
    studioFramePlaceholder = Color(0xFF151826),
    accentPrimary = Color(0xFFA5A0FF),
    accentTeal = Color(0xFF5EEAD4),
    accentAmber = Color(0xFFFBBF24),
    accentRose = Color(0xFFFB7185),
    cardBorderSubtle = Color(0x24FFFFFF),
    surfaceSunken = Color(0xFF121420),
    surfaceElevated = Color(0xFF1C1F2E)
)

@Composable
fun VideoMixTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkVmColors else LightVmColors

    CompositionLocalProvider(LocalVmColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VideoMixTypography,
            shapes = VideoMixShapes,
            content = content
        )
    }
}

/**
 * Dedicated obsidian dark theme scoping the entire VideoMix editor studio
 * (preview, timeline, top/bottom bars, clip panels, layer inspectors, dialogs, and overlays).
 */
@Composable
fun VideoMixEditorDarkTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalVmColors provides EditorDarkVmColors) {
        MaterialTheme(
            colorScheme = EditorDarkColorScheme,
            typography = VideoMixTypography,
            shapes = VideoMixShapes,
            content = content
        )
    }
}
