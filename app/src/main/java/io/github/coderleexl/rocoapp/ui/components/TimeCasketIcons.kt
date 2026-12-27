package io.github.coderleexl.rocoapp.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Featherlight SF-Symbols / Flyme-style linear vector icons (24x24 viewport)
 * without pulling in the heavy material-icons-extended artifact.
 */
object TcIcons {
    private fun icon(name: String, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathFillType = PathFillType.NonZero,
                pathBuilder = block
            )
        }.build()

    val Gamepad: ImageVector by lazy {
        icon("gamepad") {
            moveTo(6.5f, 8f); lineTo(17.5f, 8f)
            curveTo(20f, 8f, 21.5f, 10.2f, 21f, 13.2f)
            lineTo(20.4f, 16.5f)
            curveTo(20f, 18.2f, 18.3f, 19f, 16.9f, 18f)
            lineTo(14.8f, 16.3f); lineTo(9.2f, 16.3f); lineTo(7.1f, 18f)
            curveTo(5.7f, 19f, 4f, 18.2f, 3.6f, 16.5f)
            lineTo(3f, 13.2f)
            curveTo(2.5f, 10.2f, 4f, 8f, 6.5f, 8f); close()
            moveTo(8f, 10.7f); lineTo(8f, 13.7f)
            moveTo(6.5f, 12.2f); lineTo(9.5f, 12.2f)
            moveTo(15.3f, 11.4f); lineTo(15.4f, 11.4f)
            moveTo(17.3f, 12.9f); lineTo(17.4f, 12.9f)
        }
    }

    val Mouse: ImageVector by lazy {
        icon("mouse") {
            moveTo(5.5f, 3.5f); lineTo(18.5f, 12.2f); lineTo(12.6f, 13.4f)
            lineTo(10.2f, 19.5f); close()
            moveTo(12.6f, 13.4f); lineTo(16.6f, 19.5f)
        }
    }

    val VolumeOn: ImageVector by lazy {
        icon("volume_on") {
            moveTo(4f, 9.5f); lineTo(8.2f, 9.5f); lineTo(13f, 5.5f); lineTo(13f, 18.5f)
            lineTo(8.2f, 14.5f); lineTo(4f, 14.5f); close()
            moveTo(16.3f, 8.8f); curveTo(17.7f, 10.5f, 17.7f, 13.5f, 16.3f, 15.2f)
            moveTo(19f, 6.5f); curveTo(21.4f, 9.6f, 21.4f, 14.4f, 19f, 17.5f)
        }
    }

    val VolumeOff: ImageVector by lazy {
        icon("volume_off") {
            moveTo(4f, 9.5f); lineTo(8.2f, 9.5f); lineTo(13f, 5.5f); lineTo(13f, 18.5f)
            lineTo(8.2f, 14.5f); lineTo(4f, 14.5f); close()
            moveTo(16.5f, 9.5f); lineTo(21f, 14.5f)
            moveTo(21f, 9.5f); lineTo(16.5f, 14.5f)
        }
    }

    val Sun: ImageVector by lazy {
        icon("sun") {
            moveTo(12f, 8f); arcTo(4f, 4f, 0f, true, true, 11.99f, 8f)
            moveTo(12f, 3f); lineTo(12f, 5f)
            moveTo(12f, 19f); lineTo(12f, 21f)
            moveTo(3f, 12f); lineTo(5f, 12f)
            moveTo(19f, 12f); lineTo(21f, 12f)
            moveTo(5.6f, 5.6f); lineTo(7f, 7f)
            moveTo(17f, 17f); lineTo(18.4f, 18.4f)
            moveTo(18.4f, 5.6f); lineTo(17f, 7f)
            moveTo(7f, 17f); lineTo(5.6f, 18.4f)
        }
    }

    val Refresh: ImageVector by lazy {
        icon("refresh") {
            moveTo(19.5f, 12f)
            arcTo(7.5f, 7.5f, 0f, true, true, 17.3f, 6.7f)
            moveTo(19.5f, 4.5f); lineTo(19.5f, 8.8f); lineTo(15.2f, 8.8f)
        }
    }

    val Keyboard: ImageVector by lazy {
        icon("keyboard") {
            moveTo(4.5f, 6.5f); lineTo(19.5f, 6.5f)
            quadTo(21f, 6.5f, 21f, 8f); lineTo(21f, 16f)
            quadTo(21f, 17.5f, 19.5f, 17.5f); lineTo(4.5f, 17.5f)
            quadTo(3f, 17.5f, 3f, 16f); lineTo(3f, 8f)
            quadTo(3f, 6.5f, 4.5f, 6.5f); close()
            moveTo(6.5f, 10f); lineTo(7.5f, 10f)
            moveTo(10.5f, 10f); lineTo(11.5f, 10f)
            moveTo(14.5f, 10f); lineTo(15.5f, 10f)
            moveTo(17.5f, 10f); lineTo(18f, 10f)
            moveTo(8f, 14f); lineTo(16f, 14f)
        }
    }

    val Zoom: ImageVector by lazy {
        icon("zoom") {
            moveTo(10.5f, 4.5f); arcTo(6f, 6f, 0f, true, true, 10.49f, 4.5f)
            moveTo(15f, 15f); lineTo(20f, 20f)
            moveTo(10.5f, 8f); lineTo(10.5f, 13f)
            moveTo(8f, 10.5f); lineTo(13f, 10.5f)
        }
    }

    val EditLayout: ImageVector by lazy {
        icon("edit_layout") {
            moveTo(4f, 6f); lineTo(20f, 6f)
            moveTo(4f, 12f); lineTo(20f, 12f)
            moveTo(4f, 18f); lineTo(20f, 18f)
            moveTo(9f, 4.2f); lineTo(9f, 7.8f)
            moveTo(15f, 10.2f); lineTo(15f, 13.8f)
            moveTo(10.5f, 16.2f); lineTo(10.5f, 19.8f)
        }
    }

    val Back: ImageVector by lazy {
        icon("back") {
            moveTo(15f, 5.5f); lineTo(8.5f, 12f); lineTo(15f, 18.5f)
        }
    }

    val Close: ImageVector by lazy {
        icon("close") {
            moveTo(6.5f, 6.5f); lineTo(17.5f, 17.5f)
            moveTo(17.5f, 6.5f); lineTo(6.5f, 17.5f)
        }
    }

    val Fullscreen: ImageVector by lazy {
        icon("fullscreen") {
            moveTo(4f, 9f); lineTo(4f, 4f); lineTo(9f, 4f)
            moveTo(15f, 4f); lineTo(20f, 4f); lineTo(20f, 9f)
            moveTo(20f, 15f); lineTo(20f, 20f); lineTo(15f, 20f)
            moveTo(9f, 20f); lineTo(4f, 20f); lineTo(4f, 15f)
        }
    }

    val Globe: ImageVector by lazy {
        icon("globe") {
            moveTo(12f, 3.5f); arcTo(8.5f, 8.5f, 0f, true, true, 11.99f, 3.5f)
            moveTo(3.8f, 12f); lineTo(20.2f, 12f)
            moveTo(12f, 3.5f); curveTo(14.8f, 6.5f, 14.8f, 17.5f, 12f, 20.5f)
            moveTo(12f, 3.5f); curveTo(9.2f, 6.5f, 9.2f, 17.5f, 12f, 20.5f)
        }
    }

    val Settings: ImageVector by lazy {
        icon("settings") {
            moveTo(12f, 9f); arcTo(3f, 3f, 0f, true, true, 11.99f, 9f)
            moveTo(12f, 3.2f); lineTo(12f, 5.2f)
            moveTo(12f, 18.8f); lineTo(12f, 20.8f)
            moveTo(3.2f, 12f); lineTo(5.2f, 12f)
            moveTo(18.8f, 12f); lineTo(20.8f, 12f)
            moveTo(5.8f, 5.8f); lineTo(7.2f, 7.2f)
            moveTo(16.8f, 16.8f); lineTo(18.2f, 18.2f)
            moveTo(18.2f, 5.8f); lineTo(16.8f, 7.2f)
            moveTo(7.2f, 16.8f); lineTo(5.8f, 18.2f)
        }
    }

    val Lock: ImageVector by lazy {
        icon("lock") {
            moveTo(6.5f, 11f); lineTo(17.5f, 11f)
            quadTo(19f, 11f, 19f, 12.5f); lineTo(19f, 18.5f)
            quadTo(19f, 20f, 17.5f, 20f); lineTo(6.5f, 20f)
            quadTo(5f, 20f, 5f, 18.5f); lineTo(5f, 12.5f)
            quadTo(5f, 11f, 6.5f, 11f); close()
            moveTo(8.5f, 11f); lineTo(8.5f, 8f)
            arcTo(3.5f, 3.5f, 0f, false, true, 15.5f, 8f); lineTo(15.5f, 11f)
        }
    }

    val Menu: ImageVector by lazy {
        icon("menu") {
            moveTo(4.5f, 7f); lineTo(19.5f, 7f)
            moveTo(4.5f, 12f); lineTo(19.5f, 12f)
            moveTo(4.5f, 17f); lineTo(19.5f, 17f)
        }
    }
}
