package io.github.coderleexl.rocoapp.ui.components

import android.os.SystemClock
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.coderleexl.rocoapp.ui.theme.TcColors
import io.github.coderleexl.rocoapp.ui.theme.frostedGlass
import kotlin.math.hypot

/**
 * Puffin/Moonlight-style precision touchpad overlay for Flash games:
 * - 1-finger slide moves cursor & sends real SOURCE_MOUSE hover (reveals skill/item tooltips!)
 * - 1-finger tap sends left click
 * - 2-finger tap sends right click
 * - 2-finger vertical drag sends scroll wheel
 * - Dedicated hold-to-drag LMB pill makes Flash drag-and-drop effortless
 */
@Composable
fun VirtualMouseOverlay(
    sensitivity: Float,
    hapticsEnabled: Boolean,
    onHover: (x: Float, y: Float) -> Unit,
    onButton: (x: Float, y: Float, isDown: Boolean, secondary: Boolean) -> Unit,
    onDragMove: (x: Float, y: Float, secondary: Boolean) -> Unit,
    onScroll: (x: Float, y: Float, vScroll: Float) -> Unit,
    onSwitchToTouch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val tapSlopPx = with(density) { 10.dp.toPx() }

        var cursorX by remember { mutableFloatStateOf(widthPx * 0.5f) }
        var cursorY by remember { mutableFloatStateOf(heightPx * 0.5f) }
        var dragHolding by remember { mutableStateOf(false) }
        var clickingPulse by remember { mutableStateOf(false) }

        DisposableEffect(Unit) {
            onDispose {
                if (dragHolding) onButton(cursorX, cursorY, false, false)
            }
        }

        // Full-screen transparent touchpad surface
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(sensitivity, widthPx, heightPx, hapticsEnabled) {
                    awaitEachGesture {
                        val first = awaitFirstDown(requireUnconsumed = false)
                        first.consume()
                        val startTime = SystemClock.uptimeMillis()
                        var totalMoved = 0f
                        var maxPointers = 1
                        var lastSingle = first.position
                        var lastTwoY: Float? = null

                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.size > maxPointers) maxPointers = pressed.size
                            if (pressed.isEmpty()) {
                                event.changes.forEach { it.consume() }
                                break
                            }
                            if (pressed.size == 1 && maxPointers == 1) {
                                val pos = pressed[0].position
                                val dx = pos.x - lastSingle.x
                                val dy = pos.y - lastSingle.y
                                lastSingle = pos
                                val step = hypot(dx, dy)
                                totalMoved += step
                                if (step > 0.25f) {
                                    cursorX = (cursorX + dx * sensitivity).coerceIn(0f, widthPx - 1f)
                                    cursorY = (cursorY + dy * sensitivity).coerceIn(0f, heightPx - 1f)
                                    if (dragHolding) {
                                        onDragMove(cursorX, cursorY, false)
                                    } else {
                                        onHover(cursorX, cursorY)
                                    }
                                }
                                pressed[0].consume()
                            } else if (pressed.size >= 2) {
                                val avgY = (pressed[0].position.y + pressed[1].position.y) / 2f
                                val prevY = lastTwoY
                                lastTwoY = avgY
                                if (prevY != null) {
                                    val dy = avgY - prevY
                                    totalMoved += kotlin.math.abs(dy)
                                    if (kotlin.math.abs(dy) > 4f) {
                                        onScroll(cursorX, cursorY, dy / 36f)
                                    }
                                }
                                pressed.forEach { it.consume() }
                            }
                        }

                        val elapsed = SystemClock.uptimeMillis() - startTime
                        if (totalMoved < tapSlopPx && elapsed < 260L) {
                            if (maxPointers >= 2) {
                                if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onButton(cursorX, cursorY, true, true)
                                onButton(cursorX, cursorY, false, true)
                            } else if (!dragHolding) {
                                if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                clickingPulse = true
                                onButton(cursorX, cursorY, true, false)
                                onButton(cursorX, cursorY, false, false)
                                clickingPulse = false
                            }
                        }
                    }
                }
        )

        // Crisp translucent iOS/Flyme pointer cursor
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = cursorX.coerceIn(0f, size.width)
            val cy = cursorY.coerceIn(0f, size.height)
            // Soft outer halo for visibility over both dark & bright Flash art
            drawCircle(
                color = if (dragHolding || clickingPulse) TcColors.AccentBlue.copy(alpha = 0.35f) else Color(0x38000000),
                radius = if (dragHolding) 20f else 15f,
                center = Offset(cx + 4f, cy + 4f)
            )
            val arrow = Path().apply {
                moveTo(cx, cy)
                lineTo(cx, cy + 28f)
                lineTo(cx + 8f, cy + 21f)
                lineTo(cx + 15f, cy + 31f)
                lineTo(cx + 19f, cy + 28.5f)
                lineTo(cx + 12f, cy + 19f)
                lineTo(cx + 21f, cy + 18.5f)
                close()
            }
            drawPath(arrow, color = if (dragHolding) TcColors.AccentBlueBright else Color.White)
            drawPath(
                arrow,
                color = Color(0xD90B0C10),
                style = Stroke(width = 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        // Compact frosted mouse dock at bottom edge
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
                .frostedGlass(shape = RoundedCornerShape(999.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (dragHolding) TcColors.AccentBlue else TcColors.GlassTileOff)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            dragHolding = true
                            onButton(cursorX, cursorY, true, false)
                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                if (!ch.pressed) {
                                    ch.consume()
                                    break
                                }
                            }
                            dragHolding = false
                            onButton(cursorX, cursorY, false, false)
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (dragHolding) "按住拖拽中" else "按住左键",
                    color = TcColors.TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(TcColors.GlassTileOff)
                    .clickable {
                        if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onButton(cursorX, cursorY, true, true)
                        onButton(cursorX, cursorY, false, true)
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("右键", color = TcColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(TcColors.AccentBlue.copy(alpha = 0.25f))
                    .clickable {
                        if (dragHolding) {
                            dragHolding = false
                            onButton(cursorX, cursorY, false, false)
                        }
                        onSwitchToTouch()
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("切回直触", color = TcColors.AccentBlueBright, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
