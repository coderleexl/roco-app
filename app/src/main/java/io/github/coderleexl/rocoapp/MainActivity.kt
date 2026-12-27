package io.github.coderleexl.rocoapp

import android.app.AlertDialog
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Color
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import io.github.coderleexl.rocoapp.host.GeckoGameHost
import io.github.coderleexl.rocoapp.host.QqLinkVerification
import io.github.coderleexl.rocoapp.ui.ShellOverlayState
import io.github.coderleexl.rocoapp.ui.TimeCasketScreen
import kotlinx.coroutines.launch
import org.mozilla.geckoview.GeckoView

class MainActivity : ComponentActivity() {
    private val app get() = application as RocoApplication
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var host: GeckoGameHost
    private var probeMode = false
    private var overlayState by mutableStateOf(ShellOverlayState())
    private var lastBackConfirmAt = 0L
    private var lastQqCallbackLinkEnabled = false
    private val dismissPillRunnable = Runnable {
        overlayState = overlayState.copy(pillMessage = null)
    }

    // Preserved public properties/methods for BrowserSmokeTest compatibility
    val gameModeRequested get() = host.gameModeRequested
    val gameOnlyActive get() = host.gameOnlyActive
    val browser: GeckoView get() = host.browser
    val popupOpened get() = host.popupOpened
    val popupClosed get() = host.popupClosed
    val probeTitle get() = host.probeTitle
    val pageSucceeded get() = host.pageSucceeded
    val windowCount get() = host.windowCount
    val mainWindowSelected get() = host.mainWindowSelected

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        probeMode = BuildConfig.DEBUG && intent.getBooleanExtra("probe", false)
        configureSystemWindow()
        app.startBrowser(probeMode)

        host = GeckoGameHost(
            activity = this,
            app = app,
            probeMode = probeMode,
            onToastPill = ::showPill,
            onPresentationChanged = ::applySystemBars
        )

        if (probeMode) {
            // Keep probe instrumentation surface direct and completely unobstructed.
            val root = FrameLayout(this).apply { setBackgroundColor(Color.parseColor("#0B0C10")) }
            root.addView(host.browser, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            setContentView(root)
        } else {
            setContent {
                TimeCasketScreen(
                    host = host,
                    prefs = app.prefs,
                    overlayState = overlayState,
                    onOverlayChange = { transform -> overlayState = transform(overlayState) },
                    onShowPill = ::showPill,
                    onToggleQqMobileAuth = { app.notifyQqMobileAuthChanged() },
                    onOpenQqLinkSettings = ::openQqLinkSettings,
                    onBackClick = ::handleBack,
                    onDebugSelfProbe = { if (BuildConfig.DEBUG) loadProbe() }
                )
            }
        }

        registerGameShortcut()

        val initialGameMode = when {
            probeMode -> savedInstanceState?.getBoolean(EXTRA_GAME_MODE) ?: intent.getBooleanExtra(EXTRA_GAME_MODE, false)
            savedInstanceState != null -> savedInstanceState.getBoolean(EXTRA_GAME_MODE)
            intent.hasExtra(EXTRA_GAME_MODE) -> intent.getBooleanExtra(EXTRA_GAME_MODE, true)
            else -> app.prefs.state.value.autoGameMode
        }
        lastQqCallbackLinkEnabled = QqLinkVerification.isCallbackDomainEnabled(this)
        host.setQqCallbackLinkEnabled(lastQqCallbackLinkEnabled)
        host.initialize(initialGameMode, intent.getStringExtra("probePath"))
        if (!probeMode && intent.action == Intent.ACTION_VIEW && intent.dataString != null) {
            host.handleAuthCallbackUri(intent.dataString)
        }

        lifecycleScope.launch {
            app.prefs.state.collect { settings ->
                if (!probeMode) {
                    if (settings.keepScreenOn) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { handleBack() }
        })
    }

    private fun configureSystemWindow() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.decorView.setBackgroundColor(Color.parseColor("#0B0C10"))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    private fun applySystemBars(immersive: Boolean) {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (immersive) hide(WindowInsetsCompat.Type.systemBars())
            else show(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun showPill(message: String) {
        if (probeMode || isDestroyed) return
        handler.removeCallbacks(dismissPillRunnable)
        overlayState = overlayState.copy(pillMessage = message)
        handler.postDelayed(dismissPillRunnable, 2200L)
    }

    private fun registerGameShortcut() {
        try {
            val manager = getSystemService(ShortcutManager::class.java) ?: return
            val shortcut = ShortcutInfo.Builder(this, "landscape_game")
                .setShortLabel(getString(R.string.shortcut_game))
                .setLongLabel(getString(R.string.shortcut_game_long))
                .setIcon(Icon.createWithResource(this, R.mipmap.ic_launcher))
                .setIntent(
                    Intent(this, MainActivity::class.java).setAction(Intent.ACTION_VIEW)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        .putExtra(EXTRA_GAME_MODE, true)
                ).build()
            val success = manager.addDynamicShortcuts(listOf(shortcut))
            app.log.record("game-shortcut-ready", number = if (success) 1 else 0)
        } catch (_: Exception) {
            app.log.record("game-shortcut-unavailable")
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (!probeMode && intent.action == Intent.ACTION_VIEW && intent.dataString != null) {
            if (host.handleAuthCallbackUri(intent.dataString)) return
        }
        if (intent.getBooleanExtra(EXTRA_GAME_MODE, false)) setGameMode(true)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(EXTRA_GAME_MODE, gameModeRequested)
        super.onSaveInstanceState(outState)
    }

    fun setGameMode(enabled: Boolean) {
        host.setGameMode(enabled)
    }

    fun loadProbe(path: String = "/probe.html") {
        host.loadProbe(path)
    }

    private fun handleBack() {
        if (probeMode) {
            if (!host.goBack()) finish()
            return
        }
        val ov = overlayState
        when {
            ov.textInputOpen -> { overlayState = ov.copy(textInputOpen = false); return }
            ov.settingsOpen -> { overlayState = ov.copy(settingsOpen = false); return }
            ov.controlCenterOpen -> { overlayState = ov.copy(controlCenterOpen = false); return }
            ov.editLayoutMode -> { overlayState = ov.copy(editLayoutMode = false); return }
            ov.zoomDockOpen -> { overlayState = ov.copy(zoomDockOpen = false); return }
        }
        if (host.state.value.zoomScale > 1.01f) {
            host.setZoom(1f, 0f, 0f)
            showPill("画面已复位 1.0x")
            return
        }
        if (host.gameOnlyActive) {
            val now = SystemClock.uptimeMillis()
            if (now - lastBackConfirmAt > 2200L) {
                lastBackConfirmAt = now
                showPill("再按一次返回网页 · 边缘轻划呼出控制台")
                return
            }
            lastBackConfirmAt = 0L
        }
        if (!host.goBack()) {
            AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("退出时光匣")
                .setMessage("确定要退出当前游戏并返回桌面吗？")
                .setPositiveButton("退出") { _, _ -> finish() }
                .setNegativeButton("取消", null)
                .show()
        }
    }

    private fun openQqLinkSettings() {
        try {
            startActivity(QqLinkVerification.openByDefaultSettingsIntent(this))
        } catch (_: Exception) {
            showPill("请手动前往 系统设置 → 应用管理 → 时光匣 → 默认打开")
        }
    }

    override fun onResume() {
        super.onResume()
        if (!probeMode) {
            val nowEnabled = QqLinkVerification.isCallbackDomainEnabled(this)
            val turnedOn = !lastQqCallbackLinkEnabled && nowEnabled
            lastQqCallbackLinkEnabled = nowEnabled
            host.setQqCallbackLinkEnabled(nowEnabled)
            app.notifyQqMobileAuthChanged()
            if (turnedOn && app.prefs.state.value.qqMobileAuth) {
                overlayState = overlayState.copy(qqLinkReminderDismissed = false)
                showPill("已开启 QQ 自动回跳，正在切换一键登录…")
                if (!host.state.value.isGameReady) {
                    handler.postDelayed({
                        if (!isDestroyed && !host.state.value.isGameReady) {
                            host.loadHome()
                        }
                    }, 250L)
                }
            }
        }
        host.onResume()
    }

    override fun onPause() {
        host.onPause()
        super.onPause()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        host.onTrimMemory(level)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        host.onDestroy()
        super.onDestroy()
    }

    companion object {
        const val HOME = "https://17roco.qq.com/"
        const val EXTRA_GAME_MODE = "game_mode"
    }
}
