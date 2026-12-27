package io.github.coderleexl.rocoapp.ui.components

import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.coderleexl.rocoapp.prefs.AppSettings
import io.github.coderleexl.rocoapp.prefs.ControlMode
import io.github.coderleexl.rocoapp.prefs.DirectionScheme
import io.github.coderleexl.rocoapp.prefs.GamepadPreset
import io.github.coderleexl.rocoapp.prefs.KeyPosition
import io.github.coderleexl.rocoapp.ui.theme.TcColors
import io.github.coderleexl.rocoapp.ui.theme.TcMotion
import io.github.coderleexl.rocoapp.ui.theme.frostedGlass
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

private data class VirtualKeySpec(
    val id: String,
    val label: String,
    val subLabel: String = "",
    val keyCode: Int,
    val defaultX: Float,
    val defaultY: Float,
    val sizeDp: Float
)

private val minigameRightKeys = listOf(
    VirtualKeySpec("space", "空格", "SPC", KeyEvent.KEYCODE_SPACE, 0.925f, 0.66f, 64f),
    VirtualKeySpec("enter", "确认", "ENT", KeyEvent.KEYCODE_ENTER, 0.925f, 0.41f, 50f),
    VirtualKeySpec("esc", "Esc", "", KeyEvent.KEYCODE_ESCAPE, 0.925f, 0.21f, 42f),
    VirtualKeySpec("key_z", "Z", "", KeyEvent.KEYCODE_Z, 0.855f, 0.78f, 44f),
    VirtualKeySpec("key_x", "X", "", KeyEvent.KEYCODE_X, 0.855f, 0.56f, 44f)
)

@Composable
fun VirtualGamepadOverlay(
    settings: AppSettings,
    editMode: Boolean,
    onSendKey: (keyCode: Int, isDown: Boolean) -> Unit,
    onReleaseAllKeys: () -> Unit,
    onUpdatePosition: (id: String, pos: KeyPosition) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onResetLayout: () -> Unit,
    onToggleMouse: () -> Unit,
    onOpenKeyboard: () -> Unit,
    onReloadGame: () -> Unit,
    onExitEditMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    DisposableEffect(settings.gamepadPreset, settings.directionScheme, editMode) {
        onDispose { onReleaseAllKeys() }
    }

    if (settings.gamepadPreset == GamepadPreset.HIDDEN && !editMode) return

    val view = LocalView.current
    val density = LocalDensity.current
    val opacity = if (editMode) 0.92f else settings.gamepadOpacity
    val scale = settings.gamepadScale

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        if (editMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x55000000))
            )
        }

        if (settings.gamepadPreset == GamepadPreset.SIDEBAR_MINIGAME) {
            val dpadPos = settings.customPositions["dpad"] ?: KeyPosition(0.085f, 0.58f)
            val dpadSize = (116f * scale).dp
            DraggableOverlaySlot(
                id = "dpad",
                position = dpadPos,
                size = dpadSize,
                containerWidthPx = widthPx,
                containerHeightPx = heightPx,
                editMode = editMode,
                onDragged = onUpdatePosition
            ) {
                GlassDPad(
                    size = dpadSize,
                    opacity = opacity,
                    editMode = editMode,
                    scheme = settings.directionScheme,
                    hapticsEnabled = settings.hapticsEnabled,
                    onDirectionKeys = { nextKeys, prevKeys ->
                        for (k in prevKeys - nextKeys) onSendKey(k, false)
                        for (k in nextKeys - prevKeys) onSendKey(k, true)
                    }
                )
            }

            minigameRightKeys.forEach { spec ->
                val pos = settings.customPositions[spec.id] ?: KeyPosition(spec.defaultX, spec.defaultY)
                val btnSize = (spec.sizeDp * scale).dp
                DraggableOverlaySlot(
                    id = spec.id,
                    position = pos,
                    size = btnSize,
                    containerWidthPx = widthPx,
                    containerHeightPx = heightPx,
                    editMode = editMode,
                    onDragged = onUpdatePosition
                ) {
                    GlassActionButton(
                        label = spec.label,
                        size = btnSize,
                        opacity = opacity,
                        editMode = editMode,
                        hapticsEnabled = settings.hapticsEnabled,
                        onPressChange = { pressed ->
                            if (pressed && settings.hapticsEnabled) {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            }
                            onSendKey(spec.keyCode, pressed)
                        }
                    )
                }
            }
        } else if (settings.gamepadPreset == GamepadPreset.COMPACT_COMBAT && !editMode) {
            // Ultra-minimal right black-bar quick pills for combat without clutter
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 8.dp)
                    .alpha(opacity)
            ) {
                androidx.compose.foundation.layout.Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CompactBlackBarPill(
                        icon = TcIcons.Mouse,
                        label = if (settings.controlMode == ControlMode.MOUSE) "直触" else "鼠标",
                        active = settings.controlMode == ControlMode.MOUSE,
                        onClick = {
                            if (settings.hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onToggleMouse()
                        }
                    )
                    CompactBlackBarPill(
                        icon = TcIcons.Keyboard,
                        label = "打字",
                        active = false,
                        onClick = {
                            if (settings.hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onOpenKeyboard()
                        }
                    )
                    CompactBlackBarPill(
                        icon = TcIcons.Refresh,
                        label = "刷新",
                        active = false,
                        onClick = {
                            if (settings.hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onReloadGame()
                        }
                    )
                }
            }
        }

        if (editMode) {
            LayoutEditorBar(
                settings = settings,
                onUpdateSettings = onUpdateSettings,
                onResetLayout = onResetLayout,
                onDone = onExitEditMode,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp, start = 16.dp, end = 16.dp)
            )
        }
    }
}

@Composable
private fun DraggableOverlaySlot(
    id: String,
    position: KeyPosition,
    size: Dp,
    containerWidthPx: Float,
    containerHeightPx: Float,
    editMode: Boolean,
    onDragged: (String, KeyPosition) -> Unit,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val sizePx = with(density) { size.toPx() }
    var dragX by remember(id, position.xFraction) { mutableFloatStateOf(position.xFraction * containerWidthPx) }
    var dragY by remember(id, position.yFraction) { mutableFloatStateOf(position.yFraction * containerHeightPx) }

    val xOffset = (dragX - sizePx / 2f).roundToInt().coerceIn(0, (containerWidthPx - sizePx).roundToInt().coerceAtLeast(0))
    val yOffset = (dragY - sizePx / 2f).roundToInt().coerceIn(0, (containerHeightPx - sizePx).roundToInt().coerceAtLeast(0))

    Box(
        modifier = Modifier
            .offset { IntOffset(xOffset, yOffset) }
            .size(size)
            .then(
                if (editMode) {
                    Modifier
                        .border(1.2.dp, TcColors.AccentBlueBright, CircleShape)
                        .pointerInput(id, containerWidthPx, containerHeightPx) {
                            detectDragGestures(
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragX = (dragX + dragAmount.x).coerceIn(sizePx * 0.4f, containerWidthPx - sizePx * 0.4f)
                                    dragY = (dragY + dragAmount.y).coerceIn(sizePx * 0.4f, containerHeightPx - sizePx * 0.4f)
                                },
                                onDragEnd = {
                                    onDragged(
                                        id,
                                        KeyPosition(
                                            (dragX / containerWidthPx).coerceIn(0.03f, 0.97f),
                                            (dragY / containerHeightPx).coerceIn(0.05f, 0.95f)
                                        )
                                    )
                                }
                            )
                        }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun GlassDPad(
    size: Dp,
    opacity: Float,
    editMode: Boolean,
    scheme: DirectionScheme,
    hapticsEnabled: Boolean,
    onDirectionKeys: (next: Set<Int>, prev: Set<Int>) -> Unit
) {
    val view = LocalView.current
    var activeKeys by remember { mutableStateOf(emptySet<Int>()) }
    var thumbOffset by remember { mutableStateOf(Offset.Zero) }

    val upCode = if (scheme == DirectionScheme.WASD) KeyEvent.KEYCODE_W else KeyEvent.KEYCODE_DPAD_UP
    val downCode = if (scheme == DirectionScheme.WASD) KeyEvent.KEYCODE_S else KeyEvent.KEYCODE_DPAD_DOWN
    val leftCode = if (scheme == DirectionScheme.WASD) KeyEvent.KEYCODE_A else KeyEvent.KEYCODE_DPAD_LEFT
    val rightCode = if (scheme == DirectionScheme.WASD) KeyEvent.KEYCODE_D else KeyEvent.KEYCODE_DPAD_RIGHT

    fun resolveKeys(dx: Float, dy: Float, radius: Float): Set<Int> {
        val dist = hypot(dx, dy)
        if (dist < radius * 0.2f) return emptySet()
        val nx = dx / dist
        val ny = dy / dist
        val result = mutableSetOf<Int>()
        if (nx < -0.38f) result += leftCode
        if (nx > 0.38f) result += rightCode
        if (ny < -0.38f) result += upCode
        if (ny > 0.38f) result += downCode
        return result
    }

    Box(
        modifier = Modifier
            .size(size)
            .alpha(opacity)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(Color(0x521F2330), Color(0x8A101218))
                )
            )
            .border(1.dp, if (activeKeys.isNotEmpty()) TcColors.AccentBlueBright else TcColors.GlassBorderStrong, CircleShape)
            .then(
                if (!editMode) {
                    Modifier.pointerInput(scheme, hapticsEnabled) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            val cx = this.size.width / 2f
                            val cy = this.size.height / 2f
                            val maxR = cx * 0.72f

                            fun update(pos: Offset) {
                                val dx = pos.x - cx
                                val dy = pos.y - cy
                                val dist = hypot(dx, dy).coerceAtLeast(0.001f)
                                val clamped = dist.coerceAtMost(maxR)
                                thumbOffset = Offset(dx / dist * clamped, dy / dist * clamped)
                                val next = resolveKeys(dx, dy, cx)
                                if (next != activeKeys) {
                                    if (hapticsEnabled && next.isNotEmpty()) {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    }
                                    val prev = activeKeys
                                    activeKeys = next
                                    onDirectionKeys(next, prev)
                                }
                            }

                            update(down.position)
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                change.consume()
                                update(change.position)
                            }
                            val prev = activeKeys
                            activeKeys = emptySet()
                            thumbOffset = Offset.Zero
                            if (prev.isNotEmpty()) onDirectionKeys(emptySet(), prev)
                        }
                    }
                } else {
                    Modifier
                }
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val r = this.size.minDimension / 2f

            // Subtle cross guide
            val guideColor = Color(0x28FFFFFF)
            drawLine(guideColor, Offset(cx, r * 0.26f), Offset(cx, this.size.height - r * 0.26f), strokeWidth = 1.2f)
            drawLine(guideColor, Offset(r * 0.26f, cy), Offset(this.size.width - r * 0.26f, cy), strokeWidth = 1.2f)

            // Crisp directional chevrons
            fun chevron(center: Offset, dirX: Float, dirY: Float, active: Boolean) {
                val color = if (active) TcColors.AccentBlueBright else Color(0xB8F5F7FA)
                val s = r * 0.13f
                val path = Path().apply {
                    if (abs(dirY) > 0f) {
                        moveTo(center.x - s, center.y - dirY * s * 0.45f)
                        lineTo(center.x, center.y + dirY * s * 0.55f)
                        lineTo(center.x + s, center.y - dirY * s * 0.45f)
                    } else {
                        moveTo(center.x - dirX * s * 0.45f, center.y - s)
                        lineTo(center.x + dirX * s * 0.55f, center.y)
                        lineTo(center.x - dirX * s * 0.45f, center.y + s)
                    }
                }
                drawPath(path, color = color, style = Stroke(width = if (active) 3.6f else 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            chevron(Offset(cx, r * 0.28f), 0f, -1f, upCode in activeKeys)
            chevron(Offset(cx, this.size.height - r * 0.28f), 0f, 1f, downCode in activeKeys)
            chevron(Offset(r * 0.28f, cy), -1f, 0f, leftCode in activeKeys)
            chevron(Offset(this.size.width - r * 0.28f, cy), 1f, 0f, rightCode in activeKeys)

            // Floating frosted thumb puck
            val puckCenter = Offset(cx + thumbOffset.x * 0.65f, cy + thumbOffset.y * 0.65f)
            drawCircle(
                color = if (activeKeys.isNotEmpty()) TcColors.AccentBlue.copy(alpha = 0.42f) else Color(0x36FFFFFF),
                radius = r * 0.27f,
                center = puckCenter
            )
            drawCircle(
                color = if (activeKeys.isNotEmpty()) TcColors.AccentBlueBright else Color(0x60FFFFFF),
                radius = r * 0.27f,
                center = puckCenter,
                style = Stroke(width = 1.6f)
            )
        }
    }
}

@Composable
private fun GlassActionButton(
    label: String,
    size: Dp,
    opacity: Float,
    editMode: Boolean,
    hapticsEnabled: Boolean,
    onPressChange: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val animScale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = TcMotion.snappySpring(),
        label = "keyScale"
    )

    Box(
        modifier = Modifier
            .size(size)
            .scale(animScale)
            .alpha(if (pressed) 0.98f else opacity)
            .clip(CircleShape)
            .background(
                if (pressed) {
                    Brush.verticalGradient(listOf(TcColors.AccentBlueBright, TcColors.AccentBlue))
                } else {
                    Brush.verticalGradient(listOf(Color(0x78252A38), Color(0x9813161E)))
                }
            )
            .border(
                width = if (pressed) 1.5.dp else 0.9.dp,
                color = if (pressed) Color(0xCCFFFFFF) else TcColors.GlassBorderStrong,
                shape = CircleShape
            )
            .then(
                if (!editMode) {
                    Modifier.pointerInput(hapticsEnabled) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            pressed = true
                            onPressChange(true)
                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                if (!ch.pressed) {
                                    ch.consume()
                                    break
                                }
                            }
                            pressed = false
                            onPressChange(false)
                        }
                    }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = TcColors.TextPrimary,
            fontSize = if (label.length >= 2) 13.sp else 15.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun CompactBlackBarPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(width = 46.dp, height = 46.dp)
            .frostedGlass(
                shape = RoundedCornerShape(16.dp),
                topColor = if (active) TcColors.AccentBlue.copy(alpha = 0.85f) else TcColors.GlassPanelTop,
                bottomColor = if (active) TcColors.AccentBlue.copy(alpha = 0.65f) else TcColors.GlassPanelBottom,
                borderColor = if (active) TcColors.AccentBlueBright else TcColors.GlassBorder
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.layout.Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(17.dp))
            Text(text = label, color = TcColors.TextPrimary, fontSize = 9.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun LayoutEditorBar(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onResetLayout: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.layout.Column(
        modifier = modifier
            .frostedGlass(shape = RoundedCornerShape(22.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "拖动调整键位",
                color = TcColors.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.width(4.dp))
            GamepadPreset.entries.forEach { preset ->
                val selected = settings.gamepadPreset == preset
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (selected) TcColors.AccentBlue else TcColors.GlassTileOff)
                        .clickable { onUpdateSettings { it.copy(gamepadPreset = preset) } }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(preset.label, color = TcColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(TcColors.GlassTileOff)
                    .clickable {
                        val next = if (settings.directionScheme == DirectionScheme.ARROWS) DirectionScheme.WASD else DirectionScheme.ARROWS
                        onUpdateSettings { it.copy(directionScheme = next) }
                    }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(settings.directionScheme.label, color = TcColors.TextSecondary, fontSize = 11.sp)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(TcColors.GlassTileOff)
                    .clickable(onClick = onResetLayout)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text("重置", color = TcColors.TextSecondary, fontSize = 11.sp)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(TcColors.AccentBlue)
                    .clickable(onClick = onDone)
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text("完成", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("透明度 ${(settings.gamepadOpacity * 100).roundToInt()}%", color = TcColors.TextSecondary, fontSize = 11.sp)
            Slider(
                value = settings.gamepadOpacity,
                onValueChange = { v -> onUpdateSettings { it.copy(gamepadOpacity = v.coerceIn(0.2f, 0.95f)) } },
                valueRange = 0.2f..0.95f,
                modifier = Modifier.width(120.dp),
                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = TcColors.AccentBlue)
            )
            Text("大小 ${(settings.gamepadScale * 100).roundToInt()}%", color = TcColors.TextSecondary, fontSize = 11.sp)
            Slider(
                value = settings.gamepadScale,
                onValueChange = { v -> onUpdateSettings { it.copy(gamepadScale = v.coerceIn(0.75f, 1.35f)) } },
                valueRange = 0.75f..1.35f,
                modifier = Modifier.width(120.dp),
                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = TcColors.AccentBlue)
            )
        }
    }
}
