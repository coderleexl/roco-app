package io.github.coderleexl.rocoapp.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.coderleexl.rocoapp.host.GameHostState
import io.github.coderleexl.rocoapp.host.MemoryHealth
import io.github.coderleexl.rocoapp.prefs.AppSettings
import io.github.coderleexl.rocoapp.prefs.ControlMode
import io.github.coderleexl.rocoapp.prefs.DprCap
import io.github.coderleexl.rocoapp.prefs.GamepadPreset
import io.github.coderleexl.rocoapp.prefs.HandleSide
import io.github.coderleexl.rocoapp.prefs.RenderQuality
import io.github.coderleexl.rocoapp.ui.theme.TcColors
import io.github.coderleexl.rocoapp.ui.theme.TcMotion
import io.github.coderleexl.rocoapp.ui.theme.frostedGlass
import kotlin.math.roundToInt

/**
 * Flyme Game Mode style ultra-discreet edge pill handle + iOS Control Center frosted drawer.
 */
@Composable
fun FlymeEdgeHandle(
    side: HandleSide,
    offsetFraction: Float,
    memoryHealth: MemoryHealth,
    hapticsEnabled: Boolean,
    onOpen: () -> Unit,
    onOffsetChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val handleHeightPx = with(density) { 64.dp.toPx() }
        var dragY by remember(offsetFraction) { mutableFloatStateOf(offsetFraction * heightPx) }
        var accumulatedX by remember { mutableFloatStateOf(0f) }

        val topPx = (dragY - handleHeightPx / 2f).roundToInt()
            .coerceIn(with(density) { 24.dp.toPx() }.roundToInt(), (heightPx - handleHeightPx - 24f).roundToInt().coerceAtLeast(0))

        Box(
            modifier = Modifier
                .align(if (side == HandleSide.LEFT) Alignment.TopStart else Alignment.TopEnd)
                .offset { IntOffset(0, topPx) }
                .size(width = 24.dp, height = 64.dp)
                .pointerInput(side, heightPx, hapticsEnabled) {
                    detectDragGestures(
                        onDragStart = { accumulatedX = 0f },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            accumulatedX += dragAmount.x
                            val inward = if (side == HandleSide.LEFT) accumulatedX else -accumulatedX
                            if (inward > 28f) {
                                accumulatedX = -9999f
                                if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onOpen()
                            } else if (accumulatedX > -5000f) {
                                dragY = (dragY + dragAmount.y).coerceIn(heightPx * 0.14f, heightPx * 0.86f)
                            }
                        },
                        onDragEnd = {
                            if (accumulatedX > -5000f) {
                                onOffsetChanged((dragY / heightPx).coerceIn(0.14f, 0.86f))
                            }
                        }
                    )
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onOpen()
                },
            contentAlignment = if (side == HandleSide.LEFT) Alignment.CenterStart else Alignment.CenterEnd
        ) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .size(width = 5.dp, height = 42.dp)
                    .alpha(if (memoryHealth == MemoryHealth.NORMAL) 0.55f else 0.92f)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        when (memoryHealth) {
                            MemoryHealth.NORMAL -> Color(0xCCFFFFFF)
                            MemoryHealth.ELEVATED -> TcColors.AccentAmber
                            MemoryHealth.HIGH -> TcColors.AccentRed
                        }
                    )
                    .border(0.5.dp, Color(0x66000000), RoundedCornerShape(999.dp))
            )
        }
    }
}

@Composable
fun ControlCenterDrawer(
    visible: Boolean,
    side: HandleSide,
    hostState: GameHostState,
    settings: AppSettings,
    onDismiss: () -> Unit,
    onCycleGamepad: () -> Unit,
    onToggleMouse: () -> Unit,
    onToggleMute: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleKeepScreenOn: () -> Unit,
    onReloadGame: () -> Unit,
    onOpenKeyboard: () -> Unit,
    onToggleZoomPanel: () -> Unit,
    onEnterEditMode: () -> Unit,
    onSelectQuality: (RenderQuality) -> Unit,
    onSelectDprCap: (DprCap) -> Unit,
    onToggleGameMode: () -> Unit,
    onClosePopup: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    fun tick() {
        if (settings.hapticsEnabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(TcColors.Scrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(animationSpec = TcMotion.flymeSpring()) { if (side == HandleSide.LEFT) -it else it } + fadeIn(),
            exit = slideOutHorizontally(animationSpec = TcMotion.flymeSpring()) { if (side == HandleSide.LEFT) -it else it } + fadeOut(),
            modifier = Modifier
                .align(if (side == HandleSide.LEFT) Alignment.CenterStart else Alignment.CenterEnd)
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .width(314.dp)
                    .fillMaxHeight()
                    .frostedGlass(shape = RoundedCornerShape(26.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "时光匣 · 控制台",
                            color = TcColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            val dotColor = when (hostState.memoryHealth) {
                                MemoryHealth.NORMAL -> TcColors.AccentGreen
                                MemoryHealth.ELEVATED -> TcColors.AccentAmber
                                MemoryHealth.HIGH -> TcColors.AccentRed
                            }
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            val memText = if (hostState.memoryPssMb > 0) "主进程 ${hostState.memoryPssMb} MiB" else "采样中"
                            val stateText = if (hostState.isGameReady) "游戏就绪" else "网页浏览中"
                            Text(
                                text = "$stateText · $memText",
                                color = TcColors.TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(TcColors.GlassTileOff)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(TcIcons.Close, contentDescription = "关闭", tint = TcColors.TextPrimary, modifier = Modifier.size(15.dp))
                    }
                }

                // 2x2 iOS Control Center Squircle Tiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    ControlTile(
                        icon = TcIcons.Gamepad,
                        title = "键盘按键",
                        subtitle = settings.gamepadPreset.label,
                        active = settings.gamepadPreset != GamepadPreset.HIDDEN,
                        onClick = { tick(); onCycleGamepad() },
                        modifier = Modifier.weight(1f)
                    )
                    ControlTile(
                        icon = TcIcons.Mouse,
                        title = "虚拟鼠标",
                        subtitle = if (settings.controlMode == ControlMode.MOUSE) "悬停精点开" else "直触模式",
                        active = settings.controlMode == ControlMode.MOUSE,
                        onClick = { tick(); onToggleMouse() },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    ControlTile(
                        icon = if (settings.muted) TcIcons.VolumeOff else TcIcons.VolumeOn,
                        title = "游戏声音",
                        subtitle = if (settings.muted) "已静音" else "${(settings.volume * 100).roundToInt()}%",
                        active = !settings.muted,
                        onClick = { tick(); onToggleMute() },
                        modifier = Modifier.weight(1f)
                    )
                    ControlTile(
                        icon = TcIcons.Sun,
                        title = "屏幕常亮",
                        subtitle = if (settings.keepScreenOn) "防熄屏开" else "跟随系统",
                        active = settings.keepScreenOn,
                        onClick = { tick(); onToggleKeepScreenOn() },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Inline Volume Pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(TcColors.GlassTileOff)
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (settings.muted) TcIcons.VolumeOff else TcIcons.VolumeOn,
                        contentDescription = null,
                        tint = TcColors.TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Slider(
                        value = if (settings.muted) 0f else settings.volume,
                        onValueChange = onVolumeChange,
                        valueRange = 0f..1f,
                        modifier = Modifier.weight(1f).height(32.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = TcColors.AccentBlue,
                            inactiveTrackColor = Color(0x33FFFFFF)
                        )
                    )
                }

                // 4 Quick Action Capsules
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    QuickActionPill(TcIcons.Refresh, "热重载", Modifier.weight(1f)) { tick(); onReloadGame(); onDismiss() }
                    QuickActionPill(TcIcons.Keyboard, "打字", Modifier.weight(1f)) { tick(); onOpenKeyboard(); onDismiss() }
                    QuickActionPill(TcIcons.Zoom, if (hostState.zoomScale > 1.01f) "${String.format("%.1f", hostState.zoomScale)}x" else "缩放", Modifier.weight(1f)) { tick(); onToggleZoomPanel(); onDismiss() }
                    QuickActionPill(TcIcons.EditLayout, "键位", Modifier.weight(1f)) { tick(); onEnterEditMode(); onDismiss() }
                }

                // Performance Segmented Controls
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(TcColors.GlassTileOff)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SegmentedRow(
                        label = "画质",
                        options = RenderQuality.entries.map { it to it.label },
                        selected = settings.quality,
                        onSelect = { tick(); onSelectQuality(it) }
                    )
                    SegmentedRow(
                        label = "分辨率",
                        options = DprCap.entries.map { it to it.label },
                        selected = settings.dprCap,
                        onSelect = { tick(); onSelectDprCap(it) }
                    )
                    if (hostState.perfReloadHint) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(TcColors.AccentBlue.copy(alpha = 0.24f))
                                .clickable { tick(); onReloadGame(); onDismiss() }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "画质/分辨率已调整 · 点此热重载生效",
                                color = TcColors.AccentBlueBright,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Footer Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FooterPill(
                        icon = if (hostState.isGameModeRequested) TcIcons.Globe else TcIcons.Fullscreen,
                        label = if (hostState.isGameModeRequested) "网页模式" else "沉浸全屏",
                        modifier = Modifier.weight(1f),
                        onClick = { tick(); onToggleGameMode(); onDismiss() }
                    )
                    if (hostState.windowCount > 1) {
                        FooterPill(
                            icon = TcIcons.Close,
                            label = "关弹窗(${hostState.windowCount})",
                            tint = TcColors.AccentRed,
                            modifier = Modifier.weight(1f),
                            onClick = { tick(); onClosePopup(); onDismiss() }
                        )
                    }
                    FooterPill(
                        icon = TcIcons.Settings,
                        label = "设置",
                        modifier = Modifier.weight(0.85f),
                        onClick = { tick(); onOpenSettings(); onDismiss() }
                    )
                }
            }
        }
    }
}

@Composable
private fun ControlTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (active) {
                    Brush.horizontalGradient(listOf(TcColors.AccentBlue, TcColors.AccentBlueBright))
                } else {
                    Brush.horizontalGradient(listOf(TcColors.GlassTileOff, TcColors.GlassTileOff))
                }
            )
            .border(
                0.75.dp,
                if (active) Color(0x55FFFFFF) else TcColors.GlassBorder,
                RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(if (active) Color(0x33FFFFFF) else Color(0x1EFFFFFF)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(16.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = if (active) Color(0xE6FFFFFF) else TcColors.TextSecondary,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickActionPill(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(TcColors.GlassTileOff)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = TcColors.TextPrimary, modifier = Modifier.size(17.dp))
        Text(label, color = TcColors.TextSecondary, fontSize = 10.sp, maxLines = 1)
    }
}

@Composable
private fun <T> SegmentedRow(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            color = TcColors.TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(38.dp)
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0x45000000))
                .padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            options.forEach { (value, text) ->
                val isSel = value == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSel) TcColors.AccentBlue else Color.Transparent)
                        .clickable { onSelect(value) }
                        .padding(vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = text,
                        color = if (isSel) Color.White else TcColors.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun FooterPill(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    tint: Color = TcColors.TextPrimary,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(TcColors.GlassTileOff)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, color = tint, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}
