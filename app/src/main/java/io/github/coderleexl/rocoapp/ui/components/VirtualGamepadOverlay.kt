package io.github.coderleexl.rocoapp.ui.components

import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import kotlin.math.roundToInt

/**
 * Clean desktop-keyboard style frosted glass overlay designed for Roco Kingdom:
 * - Left: inverted-T arrow keycap cluster (Up / Left Down Right, or W / A S D)
 * - Right: wide Space keycap + compact Enter keycap (no console Z/X/Esc clutter)
 */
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
    val opacity = if (editMode) 0.94f else settings.gamepadOpacity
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
            // Left inverted-T arrow keyboard cluster
            val arrowsPos = settings.customPositions["arrows"] ?: KeyPosition(0.11f, 0.72f)
            val keyDp = 42f * scale
            val gapDp = 5f * scale
            val clusterW = (keyDp * 3f + gapDp * 2f).dp
            val clusterH = (keyDp * 2f + gapDp).dp

            DraggableOverlaySlot(
                id = "arrows",
                position = arrowsPos,
                slotWidth = clusterW,
                slotHeight = clusterH,
                containerWidthPx = widthPx,
                containerHeightPx = heightPx,
                editMode = editMode,
                onDragged = onUpdatePosition
            ) {
                KeyboardArrowCluster(
                    keySize = keyDp.dp,
                    gap = gapDp.dp,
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

            // Right primary wide Space keycap
            val spacePos = settings.customPositions["space"] ?: KeyPosition(0.90f, 0.76f)
            val spaceW = (92f * scale).dp
            val spaceH = (48f * scale).dp
            DraggableOverlaySlot(
                id = "space",
                position = spacePos,
                slotWidth = spaceW,
                slotHeight = spaceH,
                containerWidthPx = widthPx,
                containerHeightPx = heightPx,
                editMode = editMode,
                onDragged = onUpdatePosition
            ) {
                GlassKeycapButton(
                    label = "空格",
                    subLabel = "SPACE",
                    width = spaceW,
                    height = spaceH,
                    opacity = opacity,
                    editMode = editMode,
                    hapticsEnabled = settings.hapticsEnabled,
                    onPressChange = { pressed ->
                        if (pressed && settings.hapticsEnabled) {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                        onSendKey(KeyEvent.KEYCODE_SPACE, pressed)
                    }
                )
            }

            // Optional compact Enter keycap right above Space
            val enterPos = settings.customPositions["enter"] ?: KeyPosition(0.90f, 0.56f)
            val enterW = (72f * scale).dp
            val enterH = (38f * scale).dp
            DraggableOverlaySlot(
                id = "enter",
                position = enterPos,
                slotWidth = enterW,
                slotHeight = enterH,
                containerWidthPx = widthPx,
                containerHeightPx = heightPx,
                editMode = editMode,
                onDragged = onUpdatePosition
            ) {
                GlassKeycapButton(
                    label = "回车",
                    subLabel = "",
                    width = enterW,
                    height = enterH,
                    opacity = opacity,
                    editMode = editMode,
                    hapticsEnabled = settings.hapticsEnabled,
                    onPressChange = { pressed ->
                        if (pressed && settings.hapticsEnabled) {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                        onSendKey(KeyEvent.KEYCODE_ENTER, pressed)
                    }
                )
            }
        } else if (settings.gamepadPreset == GamepadPreset.COMPACT_COMBAT && !editMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 8.dp)
                    .alpha(opacity)
            ) {
                Column(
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
    slotWidth: Dp,
    slotHeight: Dp,
    containerWidthPx: Float,
    containerHeightPx: Float,
    editMode: Boolean,
    onDragged: (String, KeyPosition) -> Unit,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val wPx = with(density) { slotWidth.toPx() }
    val hPx = with(density) { slotHeight.toPx() }
    var dragX by remember(id, position.xFraction) { mutableFloatStateOf(position.xFraction * containerWidthPx) }
    var dragY by remember(id, position.yFraction) { mutableFloatStateOf(position.yFraction * containerHeightPx) }

    val xOffset = (dragX - wPx / 2f).roundToInt().coerceIn(0, (containerWidthPx - wPx).roundToInt().coerceAtLeast(0))
    val yOffset = (dragY - hPx / 2f).roundToInt().coerceIn(0, (containerHeightPx - hPx).roundToInt().coerceAtLeast(0))

    Box(
        modifier = Modifier
            .offset { IntOffset(xOffset, yOffset) }
            .size(width = slotWidth, height = slotHeight)
            .then(
                if (editMode) {
                    Modifier
                        .border(1.2.dp, TcColors.AccentBlueBright, RoundedCornerShape(14.dp))
                        .pointerInput(id, containerWidthPx, containerHeightPx) {
                            detectDragGestures(
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragX = (dragX + dragAmount.x).coerceIn(wPx * 0.4f, containerWidthPx - wPx * 0.4f)
                                    dragY = (dragY + dragAmount.y).coerceIn(hPx * 0.4f, containerHeightPx - hPx * 0.4f)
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

/**
 * Inverted-T keyboard arrow cluster supporting both single-key tap and smooth
 * thumb slide across Up / Down / Left / Right (plus diagonals).
 */
@Composable
private fun KeyboardArrowCluster(
    keySize: Dp,
    gap: Dp,
    opacity: Float,
    editMode: Boolean,
    scheme: DirectionScheme,
    hapticsEnabled: Boolean,
    onDirectionKeys: (next: Set<Int>, prev: Set<Int>) -> Unit
) {
    val view = LocalView.current
    var activeKeys by remember { mutableStateOf(emptySet<Int>()) }

    val upCode = if (scheme == DirectionScheme.WASD) KeyEvent.KEYCODE_W else KeyEvent.KEYCODE_DPAD_UP
    val downCode = if (scheme == DirectionScheme.WASD) KeyEvent.KEYCODE_S else KeyEvent.KEYCODE_DPAD_DOWN
    val leftCode = if (scheme == DirectionScheme.WASD) KeyEvent.KEYCODE_A else KeyEvent.KEYCODE_DPAD_LEFT
    val rightCode = if (scheme == DirectionScheme.WASD) KeyEvent.KEYCODE_D else KeyEvent.KEYCODE_DPAD_RIGHT

    val upLabel = if (scheme == DirectionScheme.WASD) "W" else "↑"
    val downLabel = if (scheme == DirectionScheme.WASD) "S" else "↓"
    val leftLabel = if (scheme == DirectionScheme.WASD) "A" else "←"
    val rightLabel = if (scheme == DirectionScheme.WASD) "D" else "→"

    fun resolveKeys(pos: Offset, width: Float, height: Float): Set<Int> {
        val colW = width / 3f
        val rowH = height / 2f
        val col = (pos.x / colW).toInt().coerceIn(0, 2)
        val row = (pos.y / rowH).toInt().coerceIn(0, 1)
        return when {
            row == 0 && col == 1 -> setOf(upCode)
            row == 0 && col == 0 -> setOf(upCode, leftCode)
            row == 0 && col == 2 -> setOf(upCode, rightCode)
            row == 1 && col == 0 -> setOf(leftCode)
            row == 1 && col == 1 -> setOf(downCode)
            row == 1 && col == 2 -> setOf(rightCode)
            else -> emptySet()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(opacity)
            .then(
                if (!editMode) {
                    Modifier.pointerInput(scheme, hapticsEnabled) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()

                            fun update(pos: Offset) {
                                val next = resolveKeys(pos, size.width.toFloat(), size.height.toFloat())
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
                            if (prev.isNotEmpty()) onDirectionKeys(emptySet(), prev)
                        }
                    }
                } else {
                    Modifier
                }
            )
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(gap),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top row: centered Up keycap
            Row(horizontalArrangement = Arrangement.Center) {
                StaticGlassKeycap(upLabel, keySize, keySize, upCode in activeKeys)
            }
            // Bottom row: Left, Down, Right keycaps
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                StaticGlassKeycap(leftLabel, keySize, keySize, leftCode in activeKeys)
                StaticGlassKeycap(downLabel, keySize, keySize, downCode in activeKeys)
                StaticGlassKeycap(rightLabel, keySize, keySize, rightCode in activeKeys)
            }
        }
    }
}

@Composable
private fun StaticGlassKeycap(
    label: String,
    width: Dp,
    height: Dp,
    pressed: Boolean
) {
    val animScale by animateFloatAsState(
        targetValue = if (pressed) 0.91f else 1f,
        animationSpec = TcMotion.snappySpring(),
        label = "arrowCapScale"
    )
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .size(width = width, height = height)
            .scale(animScale)
            .clip(shape)
            .background(
                if (pressed) {
                    Brush.verticalGradient(listOf(TcColors.AccentBlueBright, TcColors.AccentBlue))
                } else {
                    Brush.verticalGradient(listOf(Color(0x96272C3A), Color(0xB3151822)))
                }
            )
            .border(
                width = if (pressed) 1.3.dp else 0.85.dp,
                color = if (pressed) Color(0xD9FFFFFF) else TcColors.GlassBorderStrong,
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = TcColors.TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun GlassKeycapButton(
    label: String,
    subLabel: String,
    width: Dp,
    height: Dp,
    opacity: Float,
    editMode: Boolean,
    hapticsEnabled: Boolean,
    onPressChange: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val animScale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = TcMotion.snappySpring(),
        label = "keycapScale"
    )
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = Modifier
            .size(width = width, height = height)
            .scale(animScale)
            .alpha(if (pressed) 0.98f else opacity)
            .clip(shape)
            .background(
                if (pressed) {
                    Brush.verticalGradient(listOf(TcColors.AccentBlueBright, TcColors.AccentBlue))
                } else {
                    Brush.verticalGradient(listOf(Color(0x96272C3A), Color(0xB3151822)))
                }
            )
            .border(
                width = if (pressed) 1.4.dp else 0.85.dp,
                color = if (pressed) Color(0xD9FFFFFF) else TcColors.GlassBorderStrong,
                shape = shape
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
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                color = TcColors.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            if (subLabel.isNotEmpty()) {
                Text(
                    text = subLabel,
                    color = if (pressed) Color(0xE6FFFFFF) else TcColors.TextMuted,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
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
        Column(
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
    Column(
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
                modifier = Modifier.width(120.dp).height(30.dp),
                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = TcColors.AccentBlue)
            )
            Text("大小 ${(settings.gamepadScale * 100).roundToInt()}%", color = TcColors.TextSecondary, fontSize = 11.sp)
            Slider(
                value = settings.gamepadScale,
                onValueChange = { v -> onUpdateSettings { it.copy(gamepadScale = v.coerceIn(0.75f, 1.35f)) } },
                valueRange = 0.75f..1.35f,
                modifier = Modifier.width(120.dp).height(30.dp),
                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = TcColors.AccentBlue)
            )
        }
    }
}
