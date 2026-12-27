package io.github.coderleexl.rocoapp.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object TcColors {
    val ObsidianBg = Color(0xFF0B0C10)
    val GlassPanelTop = Color(0xE01C1F2A)
    val GlassPanelBottom = Color(0xD612141B)
    val GlassPill = Color(0xD4161820)
    val GlassTileOff = Color(0x1EFFFFFF)
    val GlassTilePressed = Color(0x33FFFFFF)
    val GlassBorder = Color(0x2AFFFFFF)
    val GlassBorderStrong = Color(0x46FFFFFF)
    val AccentBlue = Color(0xFF0A84FF)
    val AccentBlueBright = Color(0xFF409CFF)
    val AccentCyan = Color(0xFF32ADE6)
    val AccentGreen = Color(0xFF30D158)
    val AccentAmber = Color(0xFFFF9F0A)
    val AccentRed = Color(0xFFFF453A)
    val TextPrimary = Color(0xFFF5F7FA)
    val TextSecondary = Color(0xFFA2A8B4)
    val TextMuted = Color(0xFF6E7582)
    val Scrim = Color(0x7A000000)
}

object TcMotion {
    fun <T> flymeSpring() = spring<T>(
        dampingRatio = 0.84f,
        stiffness = Spring.StiffnessMedium
    )

    fun <T> snappySpring() = spring<T>(
        dampingRatio = 0.78f,
        stiffness = 520f
    )
}

fun Modifier.frostedGlass(
    shape: Shape = RoundedCornerShape(22.dp),
    borderWidth: Dp = 0.75.dp,
    topColor: Color = TcColors.GlassPanelTop,
    bottomColor: Color = TcColors.GlassPanelBottom,
    borderColor: Color = TcColors.GlassBorder
): Modifier = this
    .clip(shape)
    .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
    .border(
        width = borderWidth,
        brush = Brush.verticalGradient(
            listOf(
                borderColor.copy(alpha = (borderColor.alpha * 1.45f).coerceAtMost(0.75f)),
                borderColor.copy(alpha = borderColor.alpha * 0.45f)
            )
        ),
        shape = shape
    )

private val DarkScheme = darkColorScheme(
    primary = TcColors.AccentBlue,
    onPrimary = Color.White,
    secondary = TcColors.AccentCyan,
    background = TcColors.ObsidianBg,
    surface = Color(0xFF14161E),
    onBackground = TcColors.TextPrimary,
    onSurface = TcColors.TextPrimary,
    error = TcColors.AccentRed
)

@Composable
fun TimeCasketTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkScheme,
        content = content
    )
}
