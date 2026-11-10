package com.metrolist.music.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Semantic brand palette for the 7xTune Listening Canvas.
 *
 * Keep the canvas and surfaces close in value: hierarchy should come from
 * spacing, typography and artwork, not a stack of loudly coloured cards.
 */
object SevenXTunePalette {
    val Midnight = Color(0xFF0B0A14)
    val MidnightSoft = Color(0xFF100E1B)
    val Surface = Color(0xFF151320)
    val SurfaceRaised = Color(0xFF1D1A2B)
    val SurfaceBright = Color(0xFF26233A)
    val SurfaceHighlight = Color(0xFF312B48)

    val Violet = Color(0xFF8266FF)
    val ElectricBlue = Color(0xFF49C8FF)
    val PulsePink = Color(0xFFF06ACF)
    val Magenta = Color(0xFFD45CFF)

    val TextPrimary = Color(0xFFF7F4FF)
    val TextSecondary = Color(0xFFBEB8D1)
    val TextMuted = Color(0xFF827C94)
    val Hairline = Color(0xFF998BC5).copy(alpha = 0.20f)
}

/** Brand accents are reserved for identity and focused emphasis. */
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
            SevenXTunePalette.Violet.copy(alpha = 0.18f),
            SevenXTunePalette.ElectricBlue.copy(alpha = 0.08f),
        ),
    )

    val BrandOutline = Brush.horizontalGradient(
        colors = listOf(
            SevenXTunePalette.Violet.copy(alpha = 0.28f),
            SevenXTunePalette.ElectricBlue.copy(alpha = 0.14f),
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
    val display = 48.dp
}

object SevenXTuneSizes {
    val controlHeight = 48.dp
    val compactControlHeight = 40.dp
    val iconSmall = 18.dp
    val iconMedium = 22.dp
    val iconLarge = 28.dp
    val borderHairline = 1.dp
}

object SevenXTuneRadii {
    val compact = 12.dp
    val control = 16.dp
    val card = 22.dp
    val hero = 28.dp
    val artwork = 18.dp
}

val SevenXTuneShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(SevenXTuneRadii.compact),
    medium = RoundedCornerShape(SevenXTuneRadii.control),
    large = RoundedCornerShape(SevenXTuneRadii.card),
    extraLarge = RoundedCornerShape(SevenXTuneRadii.hero),
)
