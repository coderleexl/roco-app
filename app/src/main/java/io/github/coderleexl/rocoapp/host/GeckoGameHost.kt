package io.github.coderleexl.rocoapp.host

import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.MotionEvent
import android.widget.EditText
import androidx.activity.ComponentActivity
import io.github.coderleexl.rocoapp.BuildConfig
import io.github.coderleexl.rocoapp.MainActivity
import io.github.coderleexl.rocoapp.PlaybackPolicy
import io.github.coderleexl.rocoapp.RocoApplication
import io.github.coderleexl.rocoapp.SafeDiagnostics
import io.github.coderleexl.rocoapp.WindowRegistry
import io.github.coderleexl.rocoapp.prefs.AppSettings
import io.github.coderleexl.rocoapp.prefs.DprCap
import io.github.coderleexl.rocoapp.prefs.RenderQuality
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.GeckoView
import org.mozilla.geckoview.WebRequestError

/**
 * GeckoView-backed implementation of [GameHost].
 * Keeps every existing smoke-test contract intact while isolating GeckoView details
 * behind a clean reactive state + command boundary.
 */
class GeckoGameHost(
    private val activity: ComponentActivity,
    private val app: RocoApplication,
    private val probeMode: Boolean,
    private val onToastPill: (String) -> Unit,
    private val onPresentationChanged: (Boolean) -> Unit
) : GameHost {

    val browser: GeckoView = GeckoView(activity).apply {
        isFocusable = true
        isFocusableInTouchMode = true
    }

    private val handler = Handler(Looper.getMainLooper())
    private val registry = WindowRegistry<GeckoSession>()
    private val windows get() = registry.items
    private val current get() = registry.current
    private val history = mutableMapOf<GeckoSession, Boolean>()
    private val sessionUrls = mutableMapOf<GeckoSession, String>()
    private val prompts = mutableListOf<AlertDialog>()
    private val pressedKeys = mutableMapOf<Int, Long>()
    private var mouseDownTime = 0L

    private val _state = MutableStateFlow(GameHostState())
    override val state: StateFlow<GameHostState> = _state.asStateFlow()

    // Preserved read-only properties for BrowserSmokeTest compatibility
    var popupOpened = 0
        private set
    var popupClosed = 0
        private set
    var probeTitle = ""
        private set
    var pageSucceeded = false
        private set
    val windowCount get() = windows.size
    val mainWindowSelected get() = windows.isNotEmpty() && current == windows.first()
    val gameModeRequested get() = _state.value.isGameModeRequested
    val gameOnlyActive get() = _state.value.isGameOnlyActive

    private var desktop = true
    private var lastError = ""
    private var destroyed = false
    private var currentSettings: AppSettings = app.prefs.state.value
    private var pendingQqCallbackUrl: String? = null
    private var pendingQqCallbackExpiresAt = 0L
    private val expireCallback = Runnable {
        if (pendingQqCallbackUrl != null) {
            pendingQqCallbackUrl = null
            if (!destroyed && !probeMode) onToastPill("登录页未就绪，请重新登录")
        }
    }
    private val effectiveQqMobileAuth get() = currentSettings.qqMobileAuth && _state.value.qqCallbackLinkEnabled

    fun setQqCallbackLinkEnabled(enabled: Boolean) {
        _state.update { it.copy(qqCallbackLinkEnabled = enabled) }
    }

    private val memoryMonitor = MemoryMonitor { pssMb, health ->
        if (destroyed) return@MemoryMonitor
        val prev = _state.value.memoryHealth
        _state.update { it.copy(memoryPssMb = pssMb, memoryHealth = health) }
        if (health == MemoryHealth.HIGH && prev != MemoryHealth.HIGH && !probeMode) {
            onToastPill("内存压力较高，可在空闲时重载游戏")
        }
    }

    fun initialize(initialGameMode: Boolean, initialProbePath: String?) {
        val main = newWindow()
        registry.add(main)
        main.open(app.runtime)
        browser.setSession(main)
        main.setActive(true)
        syncWindowState()
        applySettingsToSession(main, currentSettings)
        setGameMode(initialGameMode)
        waitForExtension(initialProbePath)
    }

    fun syncSettings(settings: AppSettings, userInitiatedPerfChange: Boolean = false) {
        val perfChanged = settings.quality != currentSettings.quality || settings.dprCap != currentSettings.dprCap
        currentSettings = settings
        if (settings.diagnosticsEnabled) {
            app.ensureDiagnosticsInstalled()
        }
        windows.forEach { applySettingsToSession(it, settings) }
        if (userInitiatedPerfChange && perfChanged && _state.value.isGameReady) {
            _state.update { it.copy(perfReloadHint = true) }
        }
    }

    private fun applySettingsToSession(session: GeckoSession, settings: AppSettings) {
        app.gameFrames.setAudio(session, settings.muted, settings.volume)
        app.gameFrames.setPerformance(
            session,
            settings.quality.wire,
            settings.dprCap.wire,
            BuildConfig.DEBUG || settings.diagnosticsEnabled
        )
    }

    private fun waitForExtension(initialProbePath: String?) {
        if (destroyed) return
        val statusMsg = if (app.ruffleReady && !app.compatibilityReady) app.compatibilityState else app.ruffleState
        _state.update { it.copy(statusMessage = statusMsg) }
        if (app.ruffleReady && app.compatibilityReady) {
            if (BuildConfig.DEBUG && probeMode) {
                val safePath = initialProbePath.takeIf { it in ALLOWED_PROBES } ?: "/probe.html"
                loadProbe(safePath)
            } else {
                current.loadUri(MainActivity.HOME)
            }
        } else if (app.ruffleState.contains("失败") || app.ruffleState.contains("损坏") || app.compatibilityState.contains("失败")) {
            lastError = if (app.compatibilityState.contains("失败")) app.compatibilityState else app.ruffleState
            _state.update { it.copy(lastError = lastError, statusMessage = lastError, isLoading = false) }
        } else {
            handler.postDelayed({ waitForExtension(initialProbePath) }, 200)
        }
    }

    fun loadProbe(path: String = "/probe.html") {
        check(BuildConfig.DEBUG)
        check(path in ALLOWED_PROBES)
        probeTitle = ""
        current.loadUri(app.probe.baseUrl + path)
    }

    fun handleAuthCallbackUri(rawUri: String?): Boolean {
        val jumpUrl = QqAuthPolicy.extractCallbackJumpUrl(rawUri) ?: return false
        app.log.record("qq-auth-callback")
        handler.removeCallbacks(expireCallback)
        pendingQqCallbackUrl = jumpUrl
        pendingQqCallbackExpiresAt = SystemClock.elapsedRealtime() + 20_000L
        handler.postDelayed(expireCallback, 20_000L)
        if (windows.isEmpty()) return true
        val main = windows.first()
        if (current != main) showWindow(main)
        flushPendingQqCallback(main)
        if (pendingQqCallbackUrl == null) return true
        // Never navigate top-level window directly to ssl.ptlogin2.qq.com/jump:
        // web2.17roco.qq.com must remain inside https://17roco.qq.com/'s #mainiframe
        // so socket-config.js and game-http.js can delegate through window.top.
        val currentTop = sessionUrls[main].orEmpty()
        if (app.ruffleReady && app.compatibilityReady && !currentTop.startsWith("https://17roco.qq.com/")) {
            main.loadUri(MainActivity.HOME)
        }
        if (!probeMode) onToastPill("已收到 QQ 回跳，正在载入登录页…")
        return true
    }

    private fun flushPendingQqCallback(session: GeckoSession) {
        val pending = pendingQqCallbackUrl ?: return
        if (SystemClock.elapsedRealtime() >= pendingQqCallbackExpiresAt) {
            expireCallback.run()
            return
        }
        if (destroyed || windows.isEmpty() || session != windows.first()) return
        if (app.gameFrames.loadQqCallbackInHomeFrame(session, pending)) {
            handler.removeCallbacks(expireCallback)
            pendingQqCallbackUrl = null
            app.log.record("qq-auth-callback-posted")
            if (!probeMode) onToastPill("已收到 QQ 回跳，正在登录…")
        }
    }

    override fun loadHome() {
        if (windows.isEmpty()) return
        current.loadUri(MainActivity.HOME)
    }

    override fun reloadPage() {
        if (windows.isEmpty()) return
        current.reload()
    }

    override fun reloadGame(): Boolean {
        if (windows.isEmpty()) return false
        val started = app.gameFrames.reload(current)
        if (started) {
            _state.update { it.copy(perfReloadHint = false, statusMessage = "正在重载游戏…") }
            onToastPill("正在热重载游戏…")
        } else {
            onToastPill("当前没有就绪的游戏画面")
        }
        return started
    }

    override fun closePopup() {
        if (windows.size <= 1) return
        val target = if (current != windows.first()) current else windows.last()
        closeWindow(target)
    }

    override fun setGameMode(enabled: Boolean) {
        _state.update { it.copy(isGameModeRequested = enabled) }
        app.log.record("game-view-requested", number = if (enabled) 1 else 0)
        activity.requestedOrientation = if (enabled) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        if (windows.isNotEmpty()) app.gameFrames.setGameView(current, enabled)
        if (!enabled) {
            applyPresentation(false)
            setZoom(1f, 0f, 0f)
        } else if (!_state.value.isGameOnlyActive) {
            _state.update { it.copy(statusMessage = "正在进入游戏画面…") }
        }
    }

    private fun applyPresentation(active: Boolean) {
        val effective = active && _state.value.isGameModeRequested
        _state.update { it.copy(isGameOnlyActive = effective) }
        onPresentationChanged(effective)
    }

    override fun setDesktopMode(enabled: Boolean) {
        desktop = enabled
        _state.update { it.copy(desktopMode = enabled) }
        windows.forEach { configureSettings(it.settings) }
        if (windows.isNotEmpty()) current.reload()
    }

    override fun applyAudio(muted: Boolean, volume: Float) {
        val next = app.prefs.update { it.copy(muted = muted, volume = volume.coerceIn(0f, 1f)) }
        currentSettings = next
        windows.forEach { app.gameFrames.setAudio(it, next.muted, next.volume) }
    }

    override fun applyPerformance(
        quality: RenderQuality,
        dprCap: DprCap,
        diagnosticsEnabled: Boolean,
        userInitiated: Boolean
    ) {
        val next = app.prefs.update {
            it.copy(quality = quality, dprCap = dprCap, diagnosticsEnabled = diagnosticsEnabled)
        }
        syncSettings(next, userInitiatedPerfChange = userInitiated)
    }

    override fun setZoom(scale: Float, panX: Float, panY: Float) {
        val clampedScale = scale.coerceIn(1f, 3f)
        val effectivePanX = if (clampedScale <= 1.01f) 0f else panX.coerceIn(-1f, 1f)
        val effectivePanY = if (clampedScale <= 1.01f) 0f else panY.coerceIn(-1f, 1f)
        _state.update { it.copy(zoomScale = clampedScale, panX = effectivePanX, panY = effectivePanY) }
        if (windows.isNotEmpty()) {
            app.gameFrames.setZoom(current, clampedScale, effectivePanX, effectivePanY)
        }
    }

    override fun focusGame() {
        if (windows.isEmpty()) return
        if (!browser.hasFocus()) browser.requestFocus()
        app.gameFrames.focusGame(current)
    }

    override fun sendKey(keyCode: Int, isDown: Boolean) {
        if (destroyed || windows.isEmpty()) return
        val now = SystemClock.uptimeMillis()
        if (isDown) {
            if (!browser.hasFocus()) browser.requestFocus()
            if (pressedKeys.isEmpty()) app.gameFrames.focusGame(current)
            val downTime = pressedKeys.getOrPut(keyCode) { now }
            val repeat = if (downTime == now) 0 else 1
            val event = KeyEvent(
                downTime,
                now,
                KeyEvent.ACTION_DOWN,
                keyCode,
                repeat,
                0,
                KeyCharacterMap.VIRTUAL_KEYBOARD,
                0,
                KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE,
                InputDevice.SOURCE_KEYBOARD
            )
            browser.dispatchKeyEvent(event)
        } else {
            val downTime = pressedKeys.remove(keyCode) ?: now
            val event = KeyEvent(
                downTime,
                now,
                KeyEvent.ACTION_UP,
                keyCode,
                0,
                0,
                KeyCharacterMap.VIRTUAL_KEYBOARD,
                0,
                KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE,
                InputDevice.SOURCE_KEYBOARD
            )
            browser.dispatchKeyEvent(event)
        }
    }

    fun releaseAllKeys() {
        if (pressedKeys.isEmpty()) return
        val keys = pressedKeys.keys.toList()
        keys.forEach { sendKey(it, false) }
    }

    override fun sendMouseHover(x: Float, y: Float) {
        if (destroyed || browser.width <= 0 || browser.height <= 0) return
        val now = SystemClock.uptimeMillis()
        val ev = obtainMouseEvent(now, now, MotionEvent.ACTION_HOVER_MOVE, x, y, 0)
        browser.dispatchGenericMotionEvent(ev)
        ev.recycle()
    }

    override fun sendMouseButton(x: Float, y: Float, isDown: Boolean, secondary: Boolean) {
        if (destroyed || browser.width <= 0 || browser.height <= 0) return
        val now = SystemClock.uptimeMillis()
        val button = if (secondary) MotionEvent.BUTTON_SECONDARY else MotionEvent.BUTTON_PRIMARY
        if (isDown) {
            if (!browser.hasFocus()) browser.requestFocus()
            mouseDownTime = now
            val down = obtainMouseEvent(mouseDownTime, now, MotionEvent.ACTION_DOWN, x, y, button)
            browser.dispatchTouchEvent(down)
            down.recycle()
        } else {
            val dt = if (mouseDownTime > 0L) mouseDownTime else now
            val up = obtainMouseEvent(dt, now, MotionEvent.ACTION_UP, x, y, 0)
            browser.dispatchTouchEvent(up)
            up.recycle()
            mouseDownTime = 0L
        }
    }

    override fun sendMouseMovePressed(x: Float, y: Float, secondary: Boolean) {
        if (destroyed || browser.width <= 0 || browser.height <= 0) return
        val now = SystemClock.uptimeMillis()
        val dt = if (mouseDownTime > 0L) mouseDownTime else now
        val button = if (secondary) MotionEvent.BUTTON_SECONDARY else MotionEvent.BUTTON_PRIMARY
        val move = obtainMouseEvent(dt, now, MotionEvent.ACTION_MOVE, x, y, button)
        browser.dispatchTouchEvent(move)
        move.recycle()
    }

    override fun sendMouseScroll(x: Float, y: Float, vScroll: Float) {
        if (destroyed || browser.width <= 0 || browser.height <= 0) return
        val now = SystemClock.uptimeMillis()
        val props = arrayOf(MotionEvent.PointerProperties().apply {
            id = 0
            toolType = MotionEvent.TOOL_TYPE_MOUSE
        })
        val coords = arrayOf(MotionEvent.PointerCoords().apply {
            this.x = x.coerceIn(0f, (browser.width - 1).coerceAtLeast(0).toFloat())
            this.y = y.coerceIn(0f, (browser.height - 1).coerceAtLeast(0).toFloat())
            setAxisValue(MotionEvent.AXIS_VSCROLL, vScroll)
        })
        val scroll = MotionEvent.obtain(
            now, now, MotionEvent.ACTION_SCROLL, 1, props, coords,
            0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_MOUSE, 0
        )
        browser.dispatchGenericMotionEvent(scroll)
        scroll.recycle()
    }

    private fun obtainMouseEvent(
        downTime: Long,
        eventTime: Long,
        action: Int,
        rawX: Float,
        rawY: Float,
        buttonState: Int
    ): MotionEvent {
        val props = arrayOf(MotionEvent.PointerProperties().apply {
            id = 0
            toolType = MotionEvent.TOOL_TYPE_MOUSE
        })
        val coords = arrayOf(MotionEvent.PointerCoords().apply {
            x = rawX.coerceIn(0f, (browser.width - 1).coerceAtLeast(0).toFloat())
            y = rawY.coerceIn(0f, (browser.height - 1).coerceAtLeast(0).toFloat())
            pressure = if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) 1f else 0f
            size = 0.05f
        })
        return MotionEvent.obtain(
            downTime, eventTime, action, 1, props, coords,
            0, buttonState, 1f, 1f, 0, 0, InputDevice.SOURCE_MOUSE, 0
        )
    }

    override fun commitTextToGame(text: String) {
        if (text.isEmpty() || destroyed || windows.isEmpty()) return
        val clipboard = activity.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("时光匣输入", text))
        focusGame()
        val isSimpleAscii = text.length <= 64 && text.all { it.code in 32..126 }
        if (isSimpleAscii) {
            val kcm = KeyCharacterMap.load(KeyCharacterMap.VIRTUAL_KEYBOARD)
            val events = kcm.getEvents(text.toCharArray())
            if (events != null) {
                for (ev in events) browser.dispatchKeyEvent(ev)
                onToastPill("已输入文本")
                return
            }
        }
        // For CJK / complex Unicode text, trigger paste (Ctrl+V) in addition to clipboard copy.
        val now = SystemClock.uptimeMillis()
        val ctrlMeta = KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
        browser.dispatchKeyEvent(
            KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_V, 0, ctrlMeta, KeyCharacterMap.VIRTUAL_KEYBOARD, 0, 0, InputDevice.SOURCE_KEYBOARD)
        )
        browser.dispatchKeyEvent(
            KeyEvent(now, now + 15, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_V, 0, ctrlMeta, KeyCharacterMap.VIRTUAL_KEYBOARD, 0, 0, InputDevice.SOURCE_KEYBOARD)
        )
        onToastPill("已发送并复制到剪贴板")
    }

    override fun goBack(): Boolean {
        if (windows.isEmpty()) return false
        if (_state.value.isGameModeRequested) {
            setGameMode(false)
            return true
        }
        if (history[current] == true) {
            current.goBack()
            return true
        }
        if (current != windows.first()) {
            closeWindow(current)
            return true
        }
        return false
    }

    override fun diagnosticsReport(): String {
        val s = _state.value
        val prefs = currentSettings
        return buildString {
            appendLine("版本：${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("引擎：${app.ruffleState}")
            appendLine("兼容：${app.compatibilityState}")
            appendLine("诊断扩展：${if (app.diagnosticReady) "已启用" else "未启用（低开销模式）"}")
            appendLine("画质 / 分辨率：${prefs.quality.label} / ${prefs.dprCap.label}")
            appendLine("主进程内存（不含网页和 GPU 子进程）：${if (s.memoryPssMb > 0) "${s.memoryPssMb} MiB" else "采样中"}")
            appendLine("窗口数：${windows.size}")
            if (lastError.isNotEmpty()) appendLine("最近错误：$lastError")
            appendLine()
            append(app.log.text())
        }
    }

    private fun configureSettings(settings: GeckoSessionSettings) {
        settings.userAgentMode = if (desktop) GeckoSessionSettings.USER_AGENT_MODE_DESKTOP else GeckoSessionSettings.USER_AGENT_MODE_MOBILE
        settings.viewportMode = if (desktop) GeckoSessionSettings.VIEWPORT_MODE_DESKTOP else GeckoSessionSettings.VIEWPORT_MODE_MOBILE
    }

    private fun syncWindowState() {
        val count = windows.size
        val isPopup = count > 1 && current != windows.firstOrNull()
        _state.update { it.copy(windowCount = count, isPopupWindow = isPopup) }
    }

    private fun newWindow(): GeckoSession {
        val session = GeckoSession(GeckoSessionSettings.Builder().usePrivateMode(false).build())
        app.gameFrames.attach(
            session,
            presentation = { active ->
                if (!destroyed && windows.isNotEmpty() && session == current) applyPresentation(active)
            },
            readyChanged = { ready ->
                if (!destroyed && windows.isNotEmpty() && session == current) {
                    _state.update { it.copy(isGameReady = ready, perfReloadHint = if (ready) it.perfReloadHint else false) }
                }
            },
            homeFrameConnected = {
                flushPendingQqCallback(session)
            }
        ) { message ->
            if (!destroyed && windows.isNotEmpty() && session == current) {
                _state.update { it.copy(statusMessage = message) }
                if (!probeMode) onToastPill(message)
            }
        }
        configureSettings(session.settings)
        session.permissionDelegate = object : GeckoSession.PermissionDelegate {
            override fun onContentPermissionRequest(
                session: GeckoSession,
                perm: GeckoSession.PermissionDelegate.ContentPermission
            ): GeckoResult<Int>? {
                app.log.record("content-permission", number = perm.permission)
                if (perm.permission == GeckoSession.PermissionDelegate.PERMISSION_LOCAL_DEVICE_ACCESS) {
                    val allowed = PlaybackPolicy.allowsLoopback(perm.uri, perm.permission)
                    app.log.record(if (allowed) "loopback-allowed" else "loopback-denied", number = perm.permission)
                    return GeckoResult.fromValue(
                        if (allowed) GeckoSession.PermissionDelegate.ContentPermission.VALUE_ALLOW
                        else GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY
                    )
                }
                if (perm.permission != GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_AUDIBLE &&
                    perm.permission != GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_INAUDIBLE
                ) return null
                val allowed = PlaybackPolicy.allowsAutoplay(perm.uri, perm.permission)
                app.log.record(if (allowed) "autoplay-allowed" else "autoplay-denied", number = perm.permission)
                return GeckoResult.fromValue(
                    if (allowed) GeckoSession.PermissionDelegate.ContentPermission.VALUE_ALLOW
                    else GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY
                )
            }
        }
        session.navigationDelegate = object : GeckoSession.NavigationDelegate {
            private fun handleExternalScheme(
                session: GeckoSession,
                request: GeckoSession.NavigationDelegate.LoadRequest,
                isSubframe: Boolean
            ): GeckoResult<AllowOrDeny>? {
                val scheme = Uri.parse(request.uri).scheme?.lowercase()
                if (scheme in setOf("https", "http", "about", "resource", "data", "blob")) return null
                val trustedSource = listOfNotNull(request.triggerUri, sessionUrls[session])
                    .firstOrNull { QqAuthPolicy.isTrustedAuthSource(it) }
                when (QqAuthPolicy.decideExternalLaunch(request.uri, trustedSource, effectiveQqMobileAuth)) {
                    QqLaunchDecision.ALLOW_DIRECT -> {
                        launchExternalQq(Uri.parse(request.uri), isIntentUri = false, rawUri = request.uri)
                        return GeckoResult.fromValue(AllowOrDeny.DENY)
                    }
                    QqLaunchDecision.ALLOW_INTENT -> {
                        launchExternalQq(null, isIntentUri = true, rawUri = request.uri)
                        return GeckoResult.fromValue(AllowOrDeny.DENY)
                    }
                    QqLaunchDecision.DENY_DISABLED -> {
                        app.log.record("qq-auth-disabled")
                        if (session == current && !probeMode) {
                            onToastPill(
                                if (!currentSettings.qqMobileAuth) "已在设置中关闭手机 QQ 授权，可使用网页登录"
                                else "未开启 QQ 回跳，请先点击顶部红条开启或扫码登录"
                            )
                        }
                        return GeckoResult.fromValue(AllowOrDeny.DENY)
                    }
                    QqLaunchDecision.DENY_UNTRUSTED -> {
                        app.log.record(if (isSubframe) "subframe-scheme-blocked" else "external-scheme-blocked")
                        if (!isSubframe && session == current) {
                            lastError = "网页尝试拉起外部应用，已拦截；请使用网页方式登录"
                            _state.update { it.copy(lastError = lastError, statusMessage = lastError) }
                            if (!probeMode) onToastPill("已拦截外部应用跳转，请用网页登录")
                        }
                        return GeckoResult.fromValue(AllowOrDeny.DENY)
                    }
                }
            }

            override fun onLoadRequest(session: GeckoSession, request: GeckoSession.NavigationDelegate.LoadRequest): GeckoResult<AllowOrDeny>? =
                handleExternalScheme(session, request, isSubframe = false)

            override fun onSubframeLoadRequest(session: GeckoSession, request: GeckoSession.NavigationDelegate.LoadRequest): GeckoResult<AllowOrDeny>? =
                handleExternalScheme(session, request, isSubframe = true)

            override fun onNewSession(session: GeckoSession, uri: String): GeckoResult<GeckoSession>? {
                if (windows.size >= 5) {
                    app.log.record("popup-limit")
                    return null
                }
                val child = newWindow()
                if (effectiveQqMobileAuth && QqAuthPolicy.isMobileAuthHost(uri)) {
                    child.settings.userAgentMode = GeckoSessionSettings.USER_AGENT_MODE_MOBILE
                    child.settings.viewportMode = GeckoSessionSettings.VIEWPORT_MODE_MOBILE
                }
                registry.add(child, session)
                applySettingsToSession(child, currentSettings)
                popupOpened++
                app.log.record("popup-open", uri)
                syncWindowState()
                // Never call open()/loadUri() here: Gecko opens it and preserves window.opener.
                handler.post { showWhenOpened(child) }
                return GeckoResult.fromValue(child)
            }

            override fun onLocationChange(
                session: GeckoSession,
                url: String?,
                perms: MutableList<GeckoSession.PermissionDelegate.ContentPermission>,
                hasUserGesture: Boolean
            ) {
                app.log.record("navigation", url)
                if (!url.isNullOrBlank()) sessionUrls[session] = url
                if (session == current) {
                    _state.update { it.copy(sanitizedUrl = SafeDiagnostics.url(url)) }
                }
            }

            override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
                history[session] = canGoBack
            }

            override fun onLoadError(session: GeckoSession, uri: String?, error: WebRequestError): GeckoResult<String>? {
                app.log.record("load-error", uri, error.code)
                if (session == current) {
                    lastError = "加载失败（${error.code}），可刷新重试"
                    _state.update { it.copy(lastError = lastError, statusMessage = lastError, isLoading = false) }
                }
                return null
            }
        }
        session.progressDelegate = object : GeckoSession.ProgressDelegate {
            override fun onPageStart(session: GeckoSession, url: String) {
                if (session == current) {
                    lastError = ""
                    pageSucceeded = false
                    _state.update { it.copy(lastError = "", isLoading = true, progress = 8) }
                }
                app.log.record("page-start", url)
            }

            override fun onProgressChange(session: GeckoSession, value: Int) {
                if (session == current) _state.update { it.copy(progress = value.coerceIn(0, 100)) }
            }

            override fun onPageStop(session: GeckoSession, success: Boolean) {
                app.log.record(if (success) "page-loaded" else "page-failed")
                if (session == current) {
                    pageSucceeded = success
                    _state.update {
                        it.copy(
                            isLoading = false,
                            progress = 100,
                            statusMessage = if (success) app.ruffleState else lastError.ifEmpty { "页面未完整加载" }
                        )
                    }
                }
            }
        }
        session.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onCloseRequest(session: GeckoSession) {
                if (windows.firstOrNull() != session) closeWindow(session)
            }

            override fun onFocusRequest(session: GeckoSession) {
                if (session.isOpen && windows.contains(session)) showWindow(session)
            }

            override fun onTitleChange(session: GeckoSession, title: String?) {
                if (title != null && title.matches(Regex("ROCO:[a-z-]{1,40}"))) probeTitle = title
            }

            override fun onCrash(session: GeckoSession) {
                app.log.record("content-crash")
                lastError = "网页进程异常退出，可点主页重新进入"
                _state.update { it.copy(lastError = lastError, statusMessage = lastError, isGameReady = false) }
                if (!probeMode) onToastPill("网页进程异常，请点击刷新或重进")
            }
        }
        session.promptDelegate = object : GeckoSession.PromptDelegate {
            override fun onAlertPrompt(
                session: GeckoSession,
                prompt: GeckoSession.PromptDelegate.AlertPrompt
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                app.log.record("page-alert", number = SafeDiagnostics.alertCode(prompt.message))
                if (SafeDiagnostics.alertIsIO(prompt.message)) app.log.record("page-alert-io", number = 1)
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                val dialog = AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle("游戏提示")
                    .setMessage(prompt.message)
                    .setPositiveButton("确定") { _, _ -> result.complete(prompt.dismiss()) }
                    .setOnCancelListener { result.complete(prompt.dismiss()) }
                    .create()
                prompts.add(dialog)
                dialog.show()
                return result
            }

            override fun onButtonPrompt(
                session: GeckoSession,
                prompt: GeckoSession.PromptDelegate.ButtonPrompt
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                val dialog = AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle("确认操作")
                    .setMessage(prompt.message)
                    .setPositiveButton("确定") { _, _ -> result.complete(prompt.confirm(GeckoSession.PromptDelegate.ButtonPrompt.Type.POSITIVE)) }
                    .setNegativeButton("取消") { _, _ -> result.complete(prompt.confirm(GeckoSession.PromptDelegate.ButtonPrompt.Type.NEGATIVE)) }
                    .setOnCancelListener { result.complete(prompt.dismiss()) }
                    .create()
                prompts.add(dialog)
                dialog.show()
                return result
            }

            override fun onTextPrompt(
                session: GeckoSession,
                prompt: GeckoSession.PromptDelegate.TextPrompt
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                val input = EditText(activity).apply { setText(prompt.defaultValue) }
                val dialog = AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle("输入内容")
                    .setMessage(prompt.message)
                    .setView(input)
                    .setPositiveButton("确定") { _, _ -> result.complete(prompt.confirm(input.text.toString())) }
                    .setNegativeButton("取消") { _, _ -> result.complete(prompt.dismiss()) }
                    .setOnCancelListener { result.complete(prompt.dismiss()) }
                    .create()
                prompts.add(dialog)
                dialog.show()
                return result
            }
        }
        return session
    }

    private fun showWhenOpened(session: GeckoSession) {
        if (destroyed || !windows.contains(session)) return
        if (session.isOpen) showWindow(session)
        else handler.postDelayed({ showWhenOpened(session) }, 30)
    }

    private fun showWindow(session: GeckoSession) {
        registry.focus(session)
        syncWindowState()
        if (browser.session == session) return
        browser.session?.setActive(false)
        browser.releaseSession()
        browser.setSession(session)
        session.setActive(true)
        _state.update { it.copy(isGameReady = app.gameFrames.isGameReady(session)) }
        applyPresentation(app.gameFrames.isGameViewActive(session))
        app.gameFrames.setGameView(session, _state.value.isGameModeRequested)
    }

    private fun launchExternalQq(directUri: Uri?, isIntentUri: Boolean, rawUri: String) {
        try {
            val baseIntent = if (isIntentUri) {
                val parsed = Intent.parseUri(rawUri, Intent.URI_INTENT_SCHEME)
                parsed.selector = null
                parsed.component = null
                if (!QqAuthPolicy.allowsParsedIntent(parsed.scheme, parsed.`package`)) {
                    app.log.record("qq-auth-denied")
                    return
                }
                parsed.action = Intent.ACTION_VIEW
                parsed
            } else {
                val targetUri = Uri.parse(QqAuthPolicy.attachCallbackScheme(rawUri))
                Intent(Intent.ACTION_VIEW, targetUri)
            }
            // Keep Mobile QQ in the same task flow (no NEW_TASK) so confirming returns cleanly.
            baseIntent.flags = baseIntent.flags and Intent.FLAG_ACTIVITY_NEW_TASK.inv()

            val pm = activity.packageManager
            val preferred = baseIntent.`package`
            val candidates = if (preferred != null && preferred in QqAuthPolicy.ALLOWED_QQ_PACKAGES) {
                listOf(preferred)
            } else {
                QqAuthPolicy.ALLOWED_QQ_PACKAGES
            }

            // First try explicit resolution without requiring CATEGORY_BROWSABLE
            for (pkg in candidates) {
                val candidate = Intent(baseIntent).setPackage(pkg)
                val matches = pm.queryIntentActivities(candidate, 0)
                if (matches.isNotEmpty()) {
                    activity.startActivity(candidate)
                    app.log.record("qq-auth-launch")
                    if (!probeMode) onToastPill("正在唤起手机 QQ 授权…")
                    return
                }
            }

            // Fallback: if package is installed on strict ROMs where queryIntentActivities is filtered
            var anyInstalled = false
            for (pkg in candidates) {
                val installed = runCatching { pm.getPackageInfo(pkg, 0) }.isSuccess
                if (!installed) continue
                anyInstalled = true
                try {
                    activity.startActivity(Intent(baseIntent).setPackage(pkg))
                    app.log.record("qq-auth-launch")
                    if (!probeMode) onToastPill("正在唤起手机 QQ 授权…")
                    return
                } catch (_: android.content.ActivityNotFoundException) {
                    // Try next allowed package
                }
            }

            if (anyInstalled) {
                app.log.record("qq-auth-no-handler")
                if (!probeMode) onToastPill("当前手机 QQ 版本未响应授权深链，可尝试网页账密或扫码")
            } else {
                app.log.record("qq-auth-missing")
                if (!probeMode) onToastPill("未检测到手机 QQ / TIM，请用网页账密或扫码登录")
            }
        } catch (_: Exception) {
            app.log.record("qq-auth-failed")
            if (!probeMode) onToastPill("唤起手机 QQ 失败，可使用网页账密或扫码")
        }
    }

    private fun closeWindow(session: GeckoSession) {
        if (!registry.remove(session)) return
        history.remove(session)
        sessionUrls.remove(session)
        if (browser.session == session) browser.releaseSession()
        app.gameFrames.detach(session)
        session.close()
        popupClosed++
        app.log.record("popup-close")
        showWindow(current)
    }

    fun openDebugAudioProbe() {
        if (!BuildConfig.DEBUG) return
        if (windows.size < 5) {
            val child = newWindow()
            registry.add(child, current)
            child.open(app.runtime)
            showWindow(child)
            child.loadUri(app.probe.baseUrl + "/audio.html")
        } else {
            onToastPill("请先关闭一个子窗口")
        }
    }

    fun onResume() {
        if (windows.isNotEmpty() && current.isOpen) current.setActive(true)
        if (!probeMode) memoryMonitor.start()
    }

    fun onPause() {
        releaseAllKeys()
        memoryMonitor.stop()
        if (windows.isNotEmpty() && current.isOpen) current.setActive(false)
    }

    fun onTrimMemory(level: Int) {
        if (!probeMode) memoryMonitor.onTrimMemory(level)
    }

    fun onDestroy() {
        destroyed = true
        pendingQqCallbackUrl = null
        releaseAllKeys()
        memoryMonitor.shutdown()
        handler.removeCallbacksAndMessages(null)
        prompts.forEach { if (it.isShowing) it.cancel() }
        prompts.clear()
        browser.releaseSession()
        windows.forEach { app.gameFrames.detach(it); it.close() }
        registry.clear()
    }

    companion object {
        private val ALLOWED_PROBES = setOf(
            "/probe.html", "/seed.html", "/check.html",
            "/audio.html", "/view.html", "/http.html", "/text.html"
        )
    }
}
