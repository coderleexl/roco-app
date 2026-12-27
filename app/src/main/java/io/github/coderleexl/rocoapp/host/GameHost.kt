package io.github.coderleexl.rocoapp.host

import io.github.coderleexl.rocoapp.prefs.DprCap
import io.github.coderleexl.rocoapp.prefs.RenderQuality
import kotlinx.coroutines.flow.StateFlow

enum class MemoryHealth(val label: String) {
    NORMAL("良好"),
    ELEVATED("偏高"),
    HIGH("吃紧")
}

object MemoryHealthPolicy {
    fun classify(pssMb: Int, trimLevel: Int = 0): MemoryHealth {
        // TRIM_MEMORY_UI_HIDDEN (20) also occurs during a normal QQ round trip.
        if (trimLevel == 15 || trimLevel >= 40 || pssMb >= 3600) return MemoryHealth.HIGH
        if (trimLevel == 10 || pssMb >= 2200) return MemoryHealth.ELEVATED
        return MemoryHealth.NORMAL
    }
}

data class GameHostState(
    val sanitizedUrl: String = "",
    val isLoading: Boolean = true,
    val progress: Int = 0,
    val statusMessage: String = "",
    val lastError: String = "",
    val isGameReady: Boolean = false,
    val isGameModeRequested: Boolean = false,
    val isGameOnlyActive: Boolean = false,
    val windowCount: Int = 1,
    val isPopupWindow: Boolean = false,
    val desktopMode: Boolean = true,
    val zoomScale: Float = 1f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val memoryPssMb: Int = 0,
    val memoryHealth: MemoryHealth = MemoryHealth.NORMAL,
    val perfReloadHint: Boolean = false,
    val qqCallbackLinkEnabled: Boolean = true
)

/**
 * Engine-agnostic host interface decoupling the Flyme/iOS Compose shell and virtual
 * controls from GeckoView, so the browser engine can be swapped without UI rewrites.
 */
interface GameHost {
    val state: StateFlow<GameHostState>

    fun loadHome()
    fun goBack(): Boolean
    fun reloadGame(): Boolean
    fun reloadPage()
    fun closePopup()
    fun setGameMode(enabled: Boolean)
    fun setDesktopMode(enabled: Boolean)
    fun applyAudio(muted: Boolean, volume: Float)
    fun applyPerformance(quality: RenderQuality, dprCap: DprCap, diagnosticsEnabled: Boolean, userInitiated: Boolean = false)
    fun setZoom(scale: Float, panX: Float, panY: Float)
    fun focusGame()
    fun sendKey(keyCode: Int, isDown: Boolean)
    fun sendMouseHover(x: Float, y: Float)
    fun sendMouseButton(x: Float, y: Float, isDown: Boolean, secondary: Boolean = false)
    fun sendMouseMovePressed(x: Float, y: Float, secondary: Boolean = false)
    fun sendMouseScroll(x: Float, y: Float, vScroll: Float)
    fun commitTextToGame(text: String)
    fun diagnosticsReport(): String
}
