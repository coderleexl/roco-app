package io.github.coderleexl.rocoapp.prefs

import android.content.Context
import io.github.coderleexl.rocoapp.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class ControlMode { TOUCH, MOUSE }

enum class GamepadPreset(val label: String) {
    SIDEBAR_MINIGAME("小游戏手柄"),
    COMPACT_COMBAT("极简战斗"),
    HIDDEN("隐藏按键")
}

enum class DirectionScheme(val label: String) {
    ARROWS("方向键 ↑↓←→"),
    WASD("WASD")
}

enum class RenderQuality(val wire: String, val label: String) {
    LOW("low", "流畅"),
    MEDIUM("medium", "均衡"),
    HIGH("high", "清晰");

    companion object {
        fun fromWire(value: String?): RenderQuality =
            entries.firstOrNull { it.wire == value } ?: MEDIUM
    }
}

enum class DprCap(val wire: Double, val label: String) {
    X1_0(1.0, "1.0x"),
    X1_5(1.5, "1.5x"),
    NATIVE(0.0, "原生");

    companion object {
        fun fromWire(value: Double): DprCap =
            entries.firstOrNull { kotlin.math.abs(it.wire - value) < 0.01 } ?: X1_5
    }
}

enum class HandleSide(val label: String) { LEFT("左侧"), RIGHT("右侧") }

data class KeyPosition(val xFraction: Float, val yFraction: Float)

data class AppSettings(
    val autoGameMode: Boolean = true,
    val controlMode: ControlMode = ControlMode.TOUCH,
    val gamepadPreset: GamepadPreset = GamepadPreset.SIDEBAR_MINIGAME,
    val directionScheme: DirectionScheme = DirectionScheme.ARROWS,
    val gamepadOpacity: Float = 0.62f,
    val gamepadScale: Float = 1.0f,
    val hapticsEnabled: Boolean = true,
    val keepScreenOn: Boolean = true,
    val muted: Boolean = false,
    val volume: Float = 1.0f,
    val quality: RenderQuality = RenderQuality.MEDIUM,
    val dprCap: DprCap = DprCap.X1_5,
    val mouseSensitivity: Float = 1.35f,
    val qqMobileAuth: Boolean = true,
    val diagnosticsEnabled: Boolean = BuildConfig.DEBUG,
    val handleSide: HandleSide = HandleSide.RIGHT,
    val handleOffsetFraction: Float = 0.36f,
    val customPositions: Map<String, KeyPosition> = emptyMap()
)

object AppSettingsCodec {
    private val validKeyId = Regex("[a-z0-9_]{1,24}")

    fun encodePositions(map: Map<String, KeyPosition>): String {
        val parts = mutableListOf<String>()
        for ((id, pos) in map) {
            if (!validKeyId.matches(id)) continue
            val x = pos.xFraction.coerceIn(0.03f, 0.97f)
            val y = pos.yFraction.coerceIn(0.05f, 0.95f)
            parts += String.format(Locale.US, "%s=%.4f,%.4f", id, x, y)
        }
        return parts.joinToString(";")
    }

    fun decodePositions(raw: String?): Map<String, KeyPosition> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = linkedMapOf<String, KeyPosition>()
        for (entry in raw.split(';')) {
            val eq = entry.indexOf('=')
            if (eq <= 0) continue
            val id = entry.substring(0, eq)
            if (!validKeyId.matches(id)) continue
            val coords = entry.substring(eq + 1).split(',')
            if (coords.size != 2) continue
            val x = coords[0].toFloatOrNull() ?: continue
            val y = coords[1].toFloatOrNull() ?: continue
            if (x.isFinite() && y.isFinite()) {
                result[id] = KeyPosition(x.coerceIn(0.03f, 0.97f), y.coerceIn(0.05f, 0.95f))
            }
        }
        return result
    }
}

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<AppSettings> = _state.asStateFlow()

    private fun load(): AppSettings {
        val controlMode = runCatching {
            ControlMode.valueOf(prefs.getString("control_mode", ControlMode.TOUCH.name) ?: ControlMode.TOUCH.name)
        }.getOrDefault(ControlMode.TOUCH)
        val preset = runCatching {
            GamepadPreset.valueOf(prefs.getString("gamepad_preset", GamepadPreset.SIDEBAR_MINIGAME.name) ?: GamepadPreset.SIDEBAR_MINIGAME.name)
        }.getOrDefault(GamepadPreset.SIDEBAR_MINIGAME)
        val scheme = runCatching {
            DirectionScheme.valueOf(prefs.getString("direction_scheme", DirectionScheme.ARROWS.name) ?: DirectionScheme.ARROWS.name)
        }.getOrDefault(DirectionScheme.ARROWS)
        val handleSide = runCatching {
            HandleSide.valueOf(prefs.getString("handle_side", HandleSide.RIGHT.name) ?: HandleSide.RIGHT.name)
        }.getOrDefault(HandleSide.RIGHT)
        val dprRaw = prefs.getString("dpr_cap", DprCap.X1_5.wire.toString())?.toDoubleOrNull() ?: DprCap.X1_5.wire
        return AppSettings(
            autoGameMode = prefs.getBoolean("auto_game_mode", true),
            controlMode = controlMode,
            gamepadPreset = preset,
            directionScheme = scheme,
            gamepadOpacity = prefs.getFloat("gamepad_opacity", 0.62f).coerceIn(0.2f, 0.95f),
            gamepadScale = prefs.getFloat("gamepad_scale", 1.0f).coerceIn(0.75f, 1.35f),
            hapticsEnabled = prefs.getBoolean("haptics_enabled", true),
            keepScreenOn = prefs.getBoolean("keep_screen_on", true),
            muted = prefs.getBoolean("muted", false),
            volume = prefs.getFloat("volume", 1.0f).coerceIn(0f, 1f),
            quality = RenderQuality.fromWire(prefs.getString("quality", RenderQuality.MEDIUM.wire)),
            dprCap = DprCap.fromWire(dprRaw),
            mouseSensitivity = prefs.getFloat("mouse_sensitivity", 1.35f).coerceIn(0.6f, 2.5f),
            qqMobileAuth = prefs.getBoolean("qq_mobile_auth", true),
            diagnosticsEnabled = prefs.getBoolean("diagnostics_enabled", BuildConfig.DEBUG),
            handleSide = handleSide,
            handleOffsetFraction = prefs.getFloat("handle_offset", 0.36f).coerceIn(0.14f, 0.86f),
            customPositions = AppSettingsCodec.decodePositions(prefs.getString("custom_positions", null))
        )
    }

    fun update(transform: (AppSettings) -> AppSettings): AppSettings {
        val next = transform(_state.value)
        _state.value = next
        save(next)
        return next
    }

    fun resetCustomPositions() {
        update { it.copy(customPositions = emptyMap()) }
    }

    private fun save(s: AppSettings) {
        prefs.edit()
            .putBoolean("auto_game_mode", s.autoGameMode)
            .putString("control_mode", s.controlMode.name)
            .putString("gamepad_preset", s.gamepadPreset.name)
            .putString("direction_scheme", s.directionScheme.name)
            .putFloat("gamepad_opacity", s.gamepadOpacity)
            .putFloat("gamepad_scale", s.gamepadScale)
            .putBoolean("haptics_enabled", s.hapticsEnabled)
            .putBoolean("keep_screen_on", s.keepScreenOn)
            .putBoolean("muted", s.muted)
            .putFloat("volume", s.volume)
            .putString("quality", s.quality.wire)
            .putString("dpr_cap", s.dprCap.wire.toString())
            .putFloat("mouse_sensitivity", s.mouseSensitivity)
            .putBoolean("qq_mobile_auth", s.qqMobileAuth)
            .putBoolean("diagnostics_enabled", s.diagnosticsEnabled)
            .putString("handle_side", s.handleSide.name)
            .putFloat("handle_offset", s.handleOffsetFraction)
            .putString("custom_positions", AppSettingsCodec.encodePositions(s.customPositions))
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "time_casket_prefs"
    }
}
