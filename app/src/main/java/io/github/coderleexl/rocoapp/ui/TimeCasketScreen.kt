package io.github.coderleexl.rocoapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.coderleexl.rocoapp.host.GeckoGameHost
import io.github.coderleexl.rocoapp.prefs.AppPreferences
import io.github.coderleexl.rocoapp.prefs.ControlMode
import io.github.coderleexl.rocoapp.prefs.GamepadPreset
import io.github.coderleexl.rocoapp.ui.components.BrowserGlassTopBar
import io.github.coderleexl.rocoapp.ui.components.ControlCenterDrawer
import io.github.coderleexl.rocoapp.ui.components.DynamicStatusPill
import io.github.coderleexl.rocoapp.ui.components.FloatingTextInputBar
import io.github.coderleexl.rocoapp.ui.components.FlymeEdgeHandle
import io.github.coderleexl.rocoapp.ui.components.LaunchCurtain
import io.github.coderleexl.rocoapp.ui.components.QqLinkReminderPill
import io.github.coderleexl.rocoapp.ui.components.SettingsModalSheet
import io.github.coderleexl.rocoapp.ui.components.VirtualGamepadOverlay
import io.github.coderleexl.rocoapp.ui.components.VirtualMouseOverlay
import io.github.coderleexl.rocoapp.ui.components.ZoomControlDock
import io.github.coderleexl.rocoapp.ui.theme.TcColors
import io.github.coderleexl.rocoapp.ui.theme.TimeCasketTheme

data class ShellOverlayState(
    val controlCenterOpen: Boolean = false,
    val settingsOpen: Boolean = false,
    val textInputOpen: Boolean = false,
    val zoomDockOpen: Boolean = false,
    val editLayoutMode: Boolean = false,
    val qqLinkReminderDismissed: Boolean = false,
    val pillMessage: String? = null
)

@Composable
fun TimeCasketScreen(
    host: GeckoGameHost,
    prefs: AppPreferences,
    overlayState: ShellOverlayState,
    onOverlayChange: ((ShellOverlayState) -> ShellOverlayState) -> Unit,
    onShowPill: (String) -> Unit,
    onToggleQqMobileAuth: (Boolean) -> Unit,
    onOpenQqLinkSettings: () -> Unit,
    onBackClick: () -> Unit,
    onDebugSelfProbe: () -> Unit
) {
    val hostState by host.state.collectAsState()
    val settings by prefs.state.collectAsState()

    TimeCasketTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(TcColors.ObsidianBg)
        ) {
            // Base layer: optional sleek top bar (portrait/login/popup only) + GeckoView
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (!hostState.isGameOnlyActive) Modifier.safeDrawingPadding() else Modifier)
            ) {
                if (!hostState.isGameOnlyActive) {
                    BrowserGlassTopBar(
                        hostState = hostState,
                        onBack = onBackClick,
                        onHome = { host.loadHome() },
                        onClosePopup = { host.closePopup() },
                        onEnterGameMode = { host.setGameMode(true) },
                        onOpenMenu = { onOverlayChange { it.copy(controlCenterOpen = true) } }
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    AndroidView(
                        factory = { host.browser },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Virtual mouse touchpad layer (sits directly over the game canvas)
                    if (hostState.isGameOnlyActive &&
                        settings.controlMode == ControlMode.MOUSE &&
                        !overlayState.editLayoutMode &&
                        !overlayState.controlCenterOpen &&
                        !overlayState.settingsOpen &&
                        !overlayState.textInputOpen
                    ) {
                        VirtualMouseOverlay(
                            sensitivity = settings.mouseSensitivity,
                            hapticsEnabled = settings.hapticsEnabled,
                            onHover = host::sendMouseHover,
                            onButton = host::sendMouseButton,
                            onDragMove = host::sendMouseMovePressed,
                            onScroll = host::sendMouseScroll,
                            onSwitchToTouch = {
                                prefs.update { it.copy(controlMode = ControlMode.TOUCH) }
                                onShowPill("已切回直触模式")
                            }
                        )
                    }

                    // Handheld black-bar virtual gamepad & layout editor
                    if (hostState.isGameOnlyActive || overlayState.editLayoutMode) {
                        VirtualGamepadOverlay(
                            settings = settings,
                            editMode = overlayState.editLayoutMode,
                            onSendKey = host::sendKey,
                            onReleaseAllKeys = host::releaseAllKeys,
                            onUpdatePosition = { id, pos ->
                                prefs.update { it.copy(customPositions = it.customPositions + (id to pos)) }
                            },
                            onUpdateSettings = { transform -> prefs.update(transform) },
                            onResetLayout = {
                                prefs.resetCustomPositions()
                                onShowPill("已恢复默认键位")
                            },
                            onToggleMouse = {
                                val next = if (settings.controlMode == ControlMode.MOUSE) ControlMode.TOUCH else ControlMode.MOUSE
                                prefs.update { it.copy(controlMode = next) }
                                onShowPill(if (next == ControlMode.MOUSE) "虚拟鼠标已开启 · 滑动触发悬停" else "已切回直触模式")
                            },
                            onOpenKeyboard = { onOverlayChange { it.copy(textInputOpen = true) } },
                            onReloadGame = { host.reloadGame() },
                            onExitEditMode = { onOverlayChange { it.copy(editLayoutMode = false) } }
                        )
                    }
                }
            }

            // Cold-start obsidian splash curtain (covers initial cold boot seamlessly into fullscreen)
            val launchCurtainVisible = hostState.lastError.isEmpty() && hostState.isLoading &&
                (hostState.sanitizedUrl.isEmpty() || (hostState.isGameModeRequested && !hostState.isGameOnlyActive && !hostState.isPopupWindow))
            LaunchCurtain(
                visible = launchCurtainVisible,
                statusText = hostState.statusMessage,
                progress = hostState.progress
            )

            // Discreet Flyme edge pill handle (always reachable in game immersion)
            if (!overlayState.controlCenterOpen && !overlayState.settingsOpen && !overlayState.editLayoutMode) {
                FlymeEdgeHandle(
                    side = settings.handleSide,
                    offsetFraction = settings.handleOffsetFraction,
                    memoryHealth = hostState.memoryHealth,
                    hapticsEnabled = settings.hapticsEnabled,
                    onOpen = { onOverlayChange { it.copy(controlCenterOpen = true) } },
                    onOffsetChanged = { fraction -> prefs.update { it.copy(handleOffsetFraction = fraction) } }
                )
            }

            // Top-center floating Zoom dock
            ZoomControlDock(
                visible = overlayState.zoomDockOpen && !overlayState.controlCenterOpen,
                scale = hostState.zoomScale,
                panX = hostState.panX,
                panY = hostState.panY,
                onSetZoom = host::setZoom,
                onDismiss = { onOverlayChange { it.copy(zoomDockOpen = false) } },
                modifier = Modifier.align(Alignment.TopCenter)
            )

            // Top-center floating CJK text-input bar
            FloatingTextInputBar(
                visible = overlayState.textInputOpen,
                onSend = host::commitTextToGame,
                onDismiss = { onOverlayChange { it.copy(textInputOpen = false) } },
                modifier = Modifier.align(Alignment.TopCenter)
            )

            // Red-accented floating reminder when QQ callback link is not enabled (auto-fallback to QR)
            val showQqReminder = settings.qqMobileAuth &&
                !hostState.qqCallbackLinkEnabled &&
                !hostState.isGameReady &&
                !launchCurtainVisible &&
                !overlayState.qqLinkReminderDismissed &&
                !overlayState.controlCenterOpen &&
                !overlayState.settingsOpen &&
                !overlayState.textInputOpen &&
                !overlayState.zoomDockOpen &&
                !overlayState.editLayoutMode &&
                overlayState.pillMessage.isNullOrBlank()
            QqLinkReminderPill(
                visible = showQqReminder,
                onOpenSettings = onOpenQqLinkSettings,
                onDismiss = { onOverlayChange { it.copy(qqLinkReminderDismissed = true) } },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .then(
                        if (!hostState.isGameOnlyActive) Modifier.safeDrawingPadding().padding(top = 52.dp)
                        else Modifier
                    )
            )

            // Dynamic Island status pill
            DynamicStatusPill(
                message = overlayState.pillMessage,
                modifier = Modifier.align(Alignment.TopCenter)
            )

            // iOS Control Center glass drawer
            ControlCenterDrawer(
                visible = overlayState.controlCenterOpen,
                side = settings.handleSide,
                hostState = hostState,
                settings = settings,
                onDismiss = { onOverlayChange { it.copy(controlCenterOpen = false) } },
                onCycleGamepad = {
                    val order = GamepadPreset.entries
                    val next = order[(order.indexOf(settings.gamepadPreset) + 1) % order.size]
                    prefs.update { it.copy(gamepadPreset = next) }
                    onShowPill("按键模式：${next.label}")
                },
                onToggleMouse = {
                    val next = if (settings.controlMode == ControlMode.MOUSE) ControlMode.TOUCH else ControlMode.MOUSE
                    prefs.update { it.copy(controlMode = next) }
                    onShowPill(if (next == ControlMode.MOUSE) "虚拟鼠标已开启 · 滑动触发悬停" else "已切回直触模式")
                },
                onToggleMute = {
                    val nextMuted = !settings.muted
                    host.applyAudio(nextMuted, settings.volume)
                    onShowPill(if (nextMuted) "已静音" else "已恢复声音")
                },
                onVolumeChange = { vol ->
                    host.applyAudio(vol <= 0.01f, if (vol <= 0.01f) settings.volume else vol)
                },
                onToggleKeepScreenOn = {
                    val next = !settings.keepScreenOn
                    prefs.update { it.copy(keepScreenOn = next) }
                    onShowPill(if (next) "已开启屏幕常亮" else "已恢复系统熄屏")
                },
                onReloadGame = { host.reloadGame() },
                onOpenKeyboard = { onOverlayChange { it.copy(textInputOpen = true) } },
                onToggleZoomPanel = { onOverlayChange { it.copy(zoomDockOpen = !it.zoomDockOpen) } },
                onEnterEditMode = {
                    if (settings.gamepadPreset == GamepadPreset.HIDDEN) {
                        prefs.update { it.copy(gamepadPreset = GamepadPreset.SIDEBAR_MINIGAME) }
                    }
                    onOverlayChange { it.copy(editLayoutMode = true) }
                },
                onSelectQuality = { quality ->
                    host.applyPerformance(quality, settings.dprCap, settings.diagnosticsEnabled, userInitiated = true)
                    onShowPill("画质已设为「${quality.label}」")
                },
                onSelectDprCap = { dprCap ->
                    host.applyPerformance(settings.quality, dprCap, settings.diagnosticsEnabled, userInitiated = true)
                    onShowPill("渲染倍率已设为 ${dprCap.label}")
                },
                onToggleGameMode = {
                    host.setGameMode(!hostState.isGameModeRequested)
                },
                onClosePopup = { host.closePopup() },
                onOpenSettings = { onOverlayChange { it.copy(settingsOpen = true) } }
            )

            // Settings & diagnostics modal sheet
            SettingsModalSheet(
                visible = overlayState.settingsOpen,
                settings = settings,
                hostState = hostState,
                diagnosticsReport = host::diagnosticsReport,
                onUpdateSettings = { transform ->
                    val updated = prefs.update(transform)
                    host.syncSettings(updated)
                },
                onToggleQqMobileAuth = { enabled ->
                    val updated = prefs.update { it.copy(qqMobileAuth = enabled) }
                    host.syncSettings(updated)
                    onToggleQqMobileAuth(enabled)
                    if (enabled && !hostState.qqCallbackLinkEnabled) {
                        onOverlayChange { it.copy(qqLinkReminderDismissed = false) }
                        onShowPill("请先在默认打开中勾选 ssl.ptlogin2.qq.com")
                    } else {
                        onShowPill(if (enabled) "已开启手机 QQ 快捷授权 · 刷新登录页生效" else "已切回网页扫码 / 账密登录")
                    }
                },
                onOpenQqLinkSettings = onOpenQqLinkSettings,
                onToggleDesktopMode = { host.setDesktopMode(it) },
                onToggleDiagnostics = { enabled ->
                    host.applyPerformance(settings.quality, settings.dprCap, enabled, userInitiated = false)
                },
                onDebugAudioProbe = { host.openDebugAudioProbe() },
                onDebugSelfProbe = onDebugSelfProbe,
                onDismiss = { onOverlayChange { it.copy(settingsOpen = false) } }
            )
        }
    }
}
