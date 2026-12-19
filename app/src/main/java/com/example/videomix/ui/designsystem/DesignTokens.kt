package com.example.videomix.ui.designsystem

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Semantic extended color tokens for VideoMix that complement MaterialTheme.colorScheme.
 * Single source of truth for light and dark studio surfaces, status colors, and media accents.
 */
@Immutable
data class VmExtendedColors(
    val heroStart: Color,
    val heroMid: Color,
    val heroEnd: Color,
    val heroAccentGlow: Color,
    val heroButtonText: Color,
    val studioCanvas: Color,
    val studioCanvasBorder: Color,
    val studioFramePlaceholder: Color,
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val onInfoContainer: Color,
    val accentPrimary: Color,
    val accentTeal: Color,
    val accentAmber: Color,
    val accentRose: Color,
    val trimRail: Color,
    val trimHandleSurface: Color,
    val trimHandleBorder: Color,
    val trimShade: Color,
    val scrimDark: Color,
    val overlayTextBg: Color,
    val stickerStar: Color,
    val stickerHeart: Color,
    val stickerSparkle: Color,
    val stickerBolt: Color,
    val cardBorderSubtle: Color,
    val surfaceSunken: Color,
    val surfaceElevated: Color
)

val LightVmColors = VmExtendedColors(
    heroStart = Color(0xFF4F46E5),
    heroMid = Color(0xFF312E81),
    heroEnd = Color(0xFF1E1B4B),
    heroAccentGlow = Color(0xFF818CF8),
    heroButtonText = Color(0xFF312E81),
    studioCanvas = Color(0xFF0E1018),
    studioCanvasBorder = Color(0xFF23283A),
    studioFramePlaceholder = Color(0xFF1A1E2E),
    success = Color(0xFF0F7652),
    onSuccess = Color.White,
    successContainer = Color(0xFFD6F5E7),
    onSuccessContainer = Color(0xFF063B27),
    warning = Color(0xFF9A5B00),
    warningContainer = Color(0xFFFFECCC),
    onWarningContainer = Color(0xFF452600),
    info = Color(0xFF3730A3),
    infoContainer = Color(0xFFE8E7FF),
    onInfoContainer = Color(0xFF1A1464),
    accentPrimary = Color(0xFF4F46E5),
    accentTeal = Color(0xFF0D9488),
    accentAmber = Color(0xFFC2720A),
    accentRose = Color(0xFFBE2F4A),
    trimRail = Color(0xFFEC4899),
    trimHandleSurface = Color(0xFFF8FAFC),
    trimHandleBorder = Color(0xFFCBD5E1),
    trimShade = Color(0x9E040812),
    scrimDark = Color(0x9E05070E),
    overlayTextBg = Color(0xA60B0E18),
    stickerStar = Color(0xFFFFD166),
    stickerHeart = Color(0xFFFF5C8A),
    stickerSparkle = Color(0xFF7DD3FC),
    stickerBolt = Color(0xFFFDE047),
    cardBorderSubtle = Color(0xFFE3E6F0),
    surfaceSunken = Color(0xFFF0F2F8),
    surfaceElevated = Color(0xFFFFFFFF)
)

val DarkVmColors = VmExtendedColors(
    heroStart = Color(0xFF4C43D6),
    heroMid = Color(0xFF2A246E),
    heroEnd = Color(0xFF16133B),
    heroAccentGlow = Color(0xFFA5B4FC),
    heroButtonText = Color(0xFF261F78),
    studioCanvas = Color(0xFF090B12),
    studioCanvasBorder = Color(0xFF262A3C),
    studioFramePlaceholder = Color(0xFF151826),
    success = Color(0xFF5EEAD4),
    onSuccess = Color(0xFF003730),
    successContainer = Color(0xFF0E3D33),
    onSuccessContainer = Color(0xFFC2F5E4),
    warning = Color(0xFFFCD34D),
    warningContainer = Color(0xFF452E04),
    onWarningContainer = Color(0xFFFFE5B0),
    info = Color(0xFFB4B0FF),
    infoContainer = Color(0xFF28255E),
    onInfoContainer = Color(0xFFE5E3FF),
    accentPrimary = Color(0xFFA5A0FF),
    accentTeal = Color(0xFF5EEAD4),
    accentAmber = Color(0xFFFBBF24),
    accentRose = Color(0xFFFB7185),
    trimRail = Color(0xFFF472B6),
    trimHandleSurface = Color(0xFFE2E8F0),
    trimHandleBorder = Color(0xFF94A3B8),
    trimShade = Color(0xB802050B),
    scrimDark = Color(0xB304060B),
    overlayTextBg = Color(0xB3090C16),
    stickerStar = Color(0xFFFFD166),
    stickerHeart = Color(0xFFFF5C8A),
    stickerSparkle = Color(0xFF7DD3FC),
    stickerBolt = Color(0xFFFDE047),
    cardBorderSubtle = Color(0x24FFFFFF),
    surfaceSunken = Color(0xFF121420),
    surfaceElevated = Color(0xFF1C1F2E)
)

val LocalVmColors = staticCompositionLocalOf { LightVmColors }

/**
 * 4dp/8dp grid spacing scale used consistently across all screens and components.
 */
object VmSpacing {
    val none: Dp = 0.dp
    val xxs: Dp = 4.dp
    val xs: Dp = 8.dp
    val sm: Dp = 12.dp
    val md: Dp = 16.dp
    val lg: Dp = 20.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 32.dp
    val xxxl: Dp = 40.dp
}

/**
 * Standardized corner radius tokens.
 */
object VmRadius {
    val xs: Dp = 8.dp
    val sm: Dp = 12.dp
    val md: Dp = 16.dp
    val lg: Dp = 20.dp
    val xl: Dp = 26.dp
    val pill: Dp = 999.dp
}

/**
 * Standardized component sizes & accessibility constraints.
 */
object VmSizes {
    val minTouchTarget: Dp = 48.dp
    val buttonHeight: Dp = 52.dp
    val buttonHeightCompact: Dp = 44.dp
    val iconXs: Dp = 16.dp
    val iconSm: Dp = 18.dp
    val iconMd: Dp = 20.dp
    val iconLg: Dp = 24.dp
    val iconXl: Dp = 32.dp
    val iconContainerSm: Dp = 36.dp
    val iconContainerMd: Dp = 44.dp
    val iconContainerLg: Dp = 64.dp
    val maxContentWidth: Dp = 840.dp
    val previewHeight: Dp = 228.dp
    val trimStripHeight: Dp = 84.dp
    val trimHandleVisualWidth: Dp = 20.dp
}

/**
 * Centralized motion specs (kept crisp and under 300ms for responsive studio feel).
 */
object VmMotion {
    const val FastMs = 150
    const val StandardMs = 240
    const val EmphasisMs = 300

    fun <T> fastTween() = tween<T>(durationMillis = FastMs)
    fun <T> standardTween() = tween<T>(durationMillis = StandardMs)
    fun <T> snappySpring() = spring<T>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium
    )
}
