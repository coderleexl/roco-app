package io.github.coderleexl.rocoapp.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.coderleexl.rocoapp.BuildConfig
import io.github.coderleexl.rocoapp.host.GameHostState
import io.github.coderleexl.rocoapp.prefs.AppSettings
import io.github.coderleexl.rocoapp.prefs.DirectionScheme
import io.github.coderleexl.rocoapp.prefs.HandleSide
import io.github.coderleexl.rocoapp.ui.theme.TcColors
import io.github.coderleexl.rocoapp.ui.theme.TcMotion
import io.github.coderleexl.rocoapp.ui.theme.frostedGlass
import kotlin.math.roundToInt

/**
 * Dynamic Island / Flyme capsule status banner at top-center.
 */
@Composable
fun DynamicStatusPill(
    message: String?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = slideInVertically(animationSpec = TcMotion.snappySpring()) { -it } + fadeIn(),
        exit = slideOutVertically(animationSpec = TcMotion.snappySpring()) { -it } + fadeOut(),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .padding(top = 12.dp)
                .frostedGlass(
                    shape = RoundedCornerShape(999.dp),
                    topColor = Color(0xEB151822),
                    bottomColor = Color(0xE60E1017),
                    borderColor = TcColors.GlassBorderStrong
                )
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(TcColors.AccentBlueBright)
            )
            Text(
                text = message.orEmpty(),
                color = TcColors.TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Floating red-accented frosted glass reminder pill shown when Mobile QQ one-tap login
 * is desired but Android Open-by-Default link handling for ssl.ptlogin2.qq.com is disabled
 * (so the app automatically falls back to QR code login until enabled).
 */
@Composable
fun QqLinkReminderPill(
    visible: Boolean,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(animationSpec = TcMotion.snappySpring()) { -it } + fadeIn(),
        exit = slideOutVertically(animationSpec = TcMotion.snappySpring()) { -it } + fadeOut(),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .padding(top = 12.dp, start = 14.dp, end = 14.dp)
                .frostedGlass(
                    shape = RoundedCornerShape(999.dp),
                    borderWidth = 1.dp,
                    topColor = Color(0xEC321318),
                    bottomColor = Color(0xE6200B0F),
                    borderColor = TcColors.AccentRed.copy(alpha = 0.72f)
                )
                .clickable(onClick = onOpenSettings)
                .padding(start = 12.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(TcColors.AccentRed)
            )
            Text(
                text = "未开启 QQ 回跳（已自动切扫码）",
                color = Color(0xFFFFD6D4),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(TcColors.AccentRed)
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "去开启 ›",
                    color = Color.White,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color(0x28FFFFFF))
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Icon(TcIcons.Close, contentDescription = "暂不提醒", tint = Color(0xFFFFD6D4), modifier = Modifier.size(11.dp))
            }
        }
    }
}

/**
 * Clean dark iOS/Flyme navigation bar used only when browsing web pages or handling
 * QQ login popups (hidden automatically in fullscreen game immersion).
 */
@Composable
fun BrowserGlassTopBar(
    hostState: GameHostState,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onClosePopup: () -> Unit,
    onEnterGameMode: () -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xF0101218))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconGlassCircle(TcIcons.Back, "返回", onBack)
            if (hostState.isPopupWindow) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(TcColors.AccentRed.copy(alpha = 0.22f))
                        .clickable(onClick = onClosePopup)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("关闭登录窗", color = TcColors.AccentRed, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            } else {
                IconGlassCircle(TcIcons.Globe, "官网", onHome)
            }

            // Frosted sanitized URL capsule
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(TcColors.GlassTileOff)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(TcIcons.Lock, contentDescription = null, tint = TcColors.AccentGreen, modifier = Modifier.size(12.dp))
                Text(
                    text = hostState.sanitizedUrl.ifBlank { hostState.statusMessage.ifBlank { "17roco.qq.com" } },
                    color = TcColors.TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!hostState.isPopupWindow) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(TcColors.AccentBlue)
                        .clickable(onClick = onEnterGameMode)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (hostState.isGameModeRequested) "进入中" else "沉浸全屏",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            IconGlassCircle(TcIcons.Menu, "控制台", onOpenMenu)
        }
        if (hostState.isLoading) {
            LinearProgressIndicator(
                progress = { (hostState.progress / 100f).coerceIn(0.08f, 1f) },
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = TcColors.AccentBlueBright,
                trackColor = Color.Transparent
            )
        }
    }
}

@Composable
private fun IconGlassCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(TcColors.GlassTileOff)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = desc, tint = TcColors.TextPrimary, modifier = Modifier.size(16.dp))
    }
}

/**
 * Obsidian cold-start curtain so users never see a blinding white flash while Gecko/Ruffle boots.
 */
@Composable
fun LaunchCurtain(
    visible: Boolean,
    statusText: String,
    progress: Int,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(TcColors.ObsidianBg),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "时光匣",
                    color = TcColors.TextPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
                Text(
                    text = statusText.ifBlank { "正在唤醒 Ruffle 引擎…" },
                    color = TcColors.TextSecondary,
                    fontSize = 12.sp
                )
                LinearProgressIndicator(
                    progress = { (progress / 100f).coerceIn(0.1f, 1f) },
                    modifier = Modifier
                        .width(168.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = TcColors.AccentBlue,
                    trackColor = TcColors.GlassTileOff
                )
            }
        }
    }
}

/**
 * Floating safe text-input bar for Flash TextFields: uses system IME for CJK input
 * without squashing the 960x560 game canvas.
 */
@Composable
fun FloatingTextInputBar(
    visible: Boolean,
    onSend: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(animationSpec = TcMotion.flymeSpring()) { -it } + fadeIn(),
        exit = slideOutVertically(animationSpec = TcMotion.flymeSpring()) { -it } + fadeOut(),
        modifier = modifier
    ) {
        var text by remember { mutableStateOf("") }
        val focusRequester = remember { FocusRequester() }

        LaunchedEffect(Unit) {
            runCatching { focusRequester.requestFocus() }
        }

        Row(
            modifier = Modifier
                .padding(top = 12.dp, start = 16.dp, end = 16.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .frostedGlass(shape = RoundedCornerShape(20.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x55000000))
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                if (text.isEmpty()) {
                    Text("输入文字发送到游戏（支持中文/兑换码）", color = TcColors.TextMuted, fontSize = 13.sp)
                }
                BasicTextField(
                    value = text,
                    onValueChange = { if (it.length <= 200) text = it },
                    singleLine = true,
                    textStyle = TextStyle(color = TcColors.TextPrimary, fontSize = 13.sp),
                    cursorBrush = SolidColor(TcColors.AccentBlueBright),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        if (text.isNotEmpty()) {
                            onSend(text)
                            text = ""
                            onDismiss()
                        }
                    }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(TcColors.AccentBlue)
                    .clickable {
                        if (text.isNotEmpty()) {
                            onSend(text)
                            text = ""
                            onDismiss()
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text("输入", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            IconGlassCircle(TcIcons.Close, "关闭输入", onDismiss)
        }
    }
}

/**
 * Compact zoom & pan glass capsule for small Flash activity UIs.
 */
@Composable
fun ZoomControlDock(
    visible: Boolean,
    scale: Float,
    panX: Float,
    panY: Float,
    onSetZoom: (scale: Float, panX: Float, panY: Float) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(animationSpec = TcMotion.flymeSpring()) { -it } + fadeIn(),
        exit = slideOutVertically(animationSpec = TcMotion.flymeSpring()) { -it } + fadeOut(),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .padding(top = 12.dp)
                .frostedGlass(shape = RoundedCornerShape(999.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(1f to "1.0x", 1.5f to "1.5x", 2f to "2.0x", 2.5f to "2.5x").forEach { (s, label) ->
                val active = kotlin.math.abs(scale - s) < 0.12f
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (active) TcColors.AccentBlue else TcColors.GlassTileOff)
                        .clickable { onSetZoom(s, if (s <= 1.01f) 0f else panX, if (s <= 1.01f) 0f else panY) }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }
            }
            if (scale > 1.01f) {
                listOf("←" to (-0.3f to 0f), "→" to (0.3f to 0f), "↑" to (0f to -0.3f), "↓" to (0f to 0.3f)).forEach { (arrow, d) ->
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(TcColors.GlassTileOff)
                            .clickable { onSetZoom(scale, (panX + d.first).coerceIn(-1f, 1f), (panY + d.second).coerceIn(-1f, 1f)) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(arrow, color = TcColors.TextPrimary, fontSize = 12.sp)
                    }
                }
            }
            IconGlassCircle(TcIcons.Close, "关闭缩放", onDismiss)
        }
    }
}

/**
 * Clean iOS grouped-list settings & diagnostics sheet.
 */
@Composable
fun SettingsModalSheet(
    visible: Boolean,
    settings: AppSettings,
    hostState: GameHostState,
    diagnosticsReport: () -> String,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onToggleQqMobileAuth: (Boolean) -> Unit,
    onOpenQqLinkSettings: () -> Unit,
    onToggleDesktopMode: (Boolean) -> Unit,
    onToggleDiagnostics: (Boolean) -> Unit,
    onDebugAudioProbe: () -> Unit,
    onDebugSelfProbe: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier.fillMaxSize()
    ) {
        var showLog by remember { mutableStateOf(false) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(TcColors.Scrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .widthIn(max = 420.dp)
                    .heightIn(max = 520.dp)
                    .frostedGlass(shape = RoundedCornerShape(26.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (showLog) "脱敏诊断日志" else "时光匣 · 设置",
                        color = TcColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (showLog) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(TcColors.GlassTileOff)
                                    .clickable { showLog = false }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("返回设置", color = TcColors.TextPrimary, fontSize = 11.sp)
                            }
                        }
                        IconGlassCircle(TcIcons.Close, "关闭设置", onDismiss)
                    }
                }

                if (showLog) {
                    SelectionContainer {
                        Text(
                            text = diagnosticsReport(),
                            color = TcColors.TextSecondary,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 16.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0x55000000))
                                .padding(10.dp)
                        )
                    }
                } else {
                    SettingSwitchRow("启动自动进入沉浸横屏", "下次打开直接进入游戏壳", settings.autoGameMode) { v ->
                        onUpdateSettings { it.copy(autoGameMode = v) }
                    }
                    SettingSwitchRow("按键与菜单触感震动", "Flyme 轻脆线性反馈", settings.hapticsEnabled) { v ->
                        onUpdateSettings { it.copy(hapticsEnabled = v) }
                    }
                    SettingChoiceRow(
                        title = "虚拟方向键方案",
                        options = DirectionScheme.entries.map { it to it.label },
                        selected = settings.directionScheme
                    ) { scheme -> onUpdateSettings { it.copy(directionScheme = scheme) } }
                    SettingChoiceRow(
                        title = "侧边呼出条位置",
                        options = HandleSide.entries.map { it to it.label },
                        selected = settings.handleSide
                    ) { side -> onUpdateSettings { it.copy(handleSide = side) } }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(TcColors.GlassTileOff)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "虚拟鼠标灵敏度 · ${(settings.mouseSensitivity * 100).roundToInt()}%",
                            color = TcColors.TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Slider(
                            value = settings.mouseSensitivity,
                            onValueChange = { v -> onUpdateSettings { it.copy(mouseSensitivity = v.coerceIn(0.6f, 2.5f)) } },
                            valueRange = 0.6f..2.5f,
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = TcColors.AccentBlue)
                        )
                    }

                    SettingSwitchRow("手机 QQ 快捷授权", "需开启 ssl.ptlogin2.qq.com 回跳；未开启时自动切扫码", settings.qqMobileAuth) { v ->
                        onToggleQqMobileAuth(v)
                    }
                    if (settings.qqMobileAuth) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (hostState.qqCallbackLinkEnabled) TcColors.AccentGreen.copy(alpha = 0.14f)
                                    else TcColors.AccentRed.copy(alpha = 0.18f)
                                )
                                .clickable(onClick = onOpenQqLinkSettings)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (hostState.qqCallbackLinkEnabled) TcColors.AccentGreen else TcColors.AccentRed)
                                )
                                Text(
                                    text = if (hostState.qqCallbackLinkEnabled) {
                                        "QQ 授权回跳 · 已开启"
                                    } else {
                                        "QQ 授权回跳未开启 · 勾选 ssl.ptlogin2.qq.com"
                                    },
                                    color = if (hostState.qqCallbackLinkEnabled) TcColors.AccentGreen else Color(0xFFFFB4B0),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Text(
                                text = if (hostState.qqCallbackLinkEnabled) "查看 ›" else "去开启 ›",
                                color = if (hostState.qqCallbackLinkEnabled) TcColors.TextSecondary else TcColors.AccentRed,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    SettingSwitchRow("桌面版网页标识", "洛克王国官网需要桌面模式", hostState.desktopMode) { v ->
                        onToggleDesktopMode(v)
                    }
                    SettingSwitchRow("启用诊断记录", "正式版关闭可降低后台抓包开销", settings.diagnosticsEnabled) { v ->
                        onToggleDiagnostics(v)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(TcColors.GlassTileOff)
                                .clickable { showLog = true }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("查看脱敏诊断", color = TcColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                        if (BuildConfig.DEBUG) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(TcColors.GlassTileOff)
                                    .clickable { onDebugAudioProbe(); onDismiss() }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("声音测试", color = TcColors.TextSecondary, fontSize = 12.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(TcColors.GlassTileOff)
                                    .clickable { onDebugSelfProbe(); onDismiss() }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("自检", color = TcColors.TextSecondary, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(TcColors.GlassTileOff)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = TcColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = TcColors.TextSecondary, fontSize = 10.sp)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = TcColors.AccentBlue,
                uncheckedThumbColor = Color(0xFFCCCCCC),
                uncheckedTrackColor = Color(0x33FFFFFF)
            )
        )
    }
}

@Composable
private fun <T> SettingChoiceRow(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(TcColors.GlassTileOff)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = TcColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { (value, label) ->
                val sel = value == selected
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (sel) TcColors.AccentBlue else Color(0x33000000))
                        .clickable { onSelect(value) }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(label, color = if (sel) Color.White else TcColors.TextSecondary, fontSize = 11.sp)
                }
            }
        }
    }
}
