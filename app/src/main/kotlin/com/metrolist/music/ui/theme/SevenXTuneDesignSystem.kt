package com.metrolist.music.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Shared 7xTune brand tokens. Keep effects restrained and reusable so visual
 * consistency does not come at the cost of per-frame rendering work.
 */
object SevenXTunePalette {
    val Midnight = Color(0xFF121029)
    val MidnightSoft = Color(0xFF0F0E1D)
    val Surface = Color(0xFF141324)
    val SurfaceRaised = Color(0xFF1B1930)
    val SurfaceBright = Color(0xFF242141)
    val SurfaceHighlight = Color(0xFF30294B)

    val Violet = Color(0xFF7657FF)
    val ElectricBlue = Color(0xFF4BCBFF)
    val PulsePink = Color(0xFFF34BD8)
    val Magenta = Color(0xFFE84DFF)

    val TextPrimary = Color(0xFFF5F1FF)
    val TextSecondary = Color(0xFFB8B2CC)
    val TextMuted = Color(0xFF858096)
    val Hairline = Color(0xFF8176A6).copy(alpha = 0.24f)
}

/** Predefined gradients avoid slightly different brand treatments in each screen. */
object SevenXTuneGradients {
    val Brand = Brush.linearGradient(
        colors = listOf(
            SevenXTunePalette.ElectricBlue,
            SevenXTunePalette.Violet,
            SevenXTunePalette.Magenta,
        ),
    )

    val BrandSoft = Brush.linearGradient(
        colors = listOf(
            SevenXTunePalette.Violet.copy(alpha = 0.24f),
            SevenXTunePalette.ElectricBlue.copy(alpha = 0.10f),
        ),
    )

    val BrandOutline = Brush.horizontalGradient(
        colors = listOf(
            SevenXTunePalette.Violet.copy(alpha = 0.34f),
            SevenXTunePalette.ElectricBlue.copy(alpha = 0.18f),
            SevenXTunePalette.PulsePink.copy(alpha = 0.28f),
        ),
    )
}

object SevenXTuneSpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 24.dp
    val xxl = 32.dp
    val huge = 40.dp
}

object SevenXTuneSizes {
    val controlHeight = 48.dp
    val compactControlHeight = 40.dp
    val iconSmall = 18.dp
    val iconMedium = 22.dp
    val iconLarge = 28.dp
    val borderHairline = 1.dp
}

val SevenXTuneShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)
