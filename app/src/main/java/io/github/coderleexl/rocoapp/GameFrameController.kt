package io.github.coderleexl.rocoapp

import java.net.URI
import org.json.JSONObject
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.WebExtension

/** Only restarts a ready main.swf in the selected session. Never falls back to a page reload. */
class GameFrameController(private val log: DiagnosticLog) {
    private data class Frame(var ready: Boolean = false, var busy: Boolean = false, var gameView: Boolean = false, val signals: MutableMap<String, Int> = mutableMapOf())
    private data class AudioSpec(val muted: Boolean, val volume: Float)
    private data class PerfSpec(val quality: String, val dprCap: Double, val diagnostics: Boolean)
    private data class ZoomSpec(val scale: Float, val panX: Float, val panY: Float)
    private class Session(
        val feedback: (String) -> Unit,
        val presentation: (Boolean) -> Unit,
        val readyChanged: (Boolean) -> Unit,
        val homeFrameConnected: () -> Unit
    ) {
        val frames = linkedMapOf<WebExtension.Port, Frame>()
        var gameViewRequested = false
        var audio: AudioSpec? = null
        var perf: PerfSpec? = null
        var zoom: ZoomSpec = ZoomSpec(1f, 0f, 0f)
    }
    private val sessions = linkedMapOf<GeckoSession, Session>()
    private var extension: WebExtension? = null

    fun install(value: WebExtension) {
        extension = value
        sessions.keys.toList().forEach { bind(it, value) }
    }
    fun attach(
        session: GeckoSession,
        presentation: (Boolean) -> Unit = {},
        readyChanged: (Boolean) -> Unit = {},
        homeFrameConnected: () -> Unit = {},
        feedback: (String) -> Unit
    ) {
        sessions[session] = Session(feedback, presentation, readyChanged, homeFrameConnected)
        extension?.let { bind(session, it) }
    }
    private fun bind(session: GeckoSession, extension: WebExtension) {
        session.webExtensionController.setMessageDelegate(extension, object : WebExtension.MessageDelegate {
            override fun onConnect(port: WebExtension.Port) {
                val sender = port.sender
                val state = sessions[session]
                val reloadAllowed = allowsPage(sender.url)
                if (state == null || sender.session !== session || sender.webExtension.id != "compatibility@roco.local" ||
                    sender.environmentType != WebExtension.MessageSender.ENV_TYPE_CONTENT_SCRIPT ||
                    !(reloadAllowed || allowsPresentationPage(sender.url)) || state.frames.size >= 8) {
                    port.disconnect(); return
                }
                val frame = Frame()
                state.frames[port] = frame
                port.setDelegate(object : WebExtension.PortDelegate {
                    override fun onPortMessage(message: Any, port: WebExtension.Port) {
                        if (sessions[session] !== state || state.frames[port] !== frame) return
                        val data = message as? JSONObject ?: return
                        when (data.optString("kind")) {
                            "signals" -> {
                                if (!reloadAllowed) return
                                val values = data.optJSONObject("values") ?: return
                                for ((key, label) in signalLabels) {
                                    val value = values.opt(key) as? Int ?: continue
                                    if (value in 0..1000 && frame.signals.put(key, value) != value) log.record(label, number = value)
                                }
                            }
                            "ready" -> {
                                val ready = reloadAllowed && data.opt("ready") == true
                                if (ready != frame.ready) {
                                    log.record("game-frame-ready", number = if (ready) 1 else 0)
                                    frame.ready = ready
                                    state.readyChanged(state.frames.values.any { it.ready })
                                }
                                if (ready) {
                                    state.audio?.let { postAudio(port, it) }
                                    state.perf?.let { postPerf(port, it) }
                                    if (state.gameViewRequested) postGameView(port, true)
                                }
                            }
                            "game-view-state" -> {
                                val enabled = data.opt("enabled") as? Boolean ?: return
                                frame.gameView = enabled && state.gameViewRequested
                                log.record("game-view-active", number = if (frame.gameView) 1 else 0)
                                state.presentation(state.frames.values.any { it.gameView })
                            }
                            "qq-frame-unavailable" -> {
                                if (allowsPresentationPage(sender.url)) {
                                    log.record("qq-frame-unavailable")
                                    state.feedback("登录页未就绪，请重新登录")
                                }
                            }
                            "game-view-failed" -> {
                                log.record("game-view-unavailable")
                                state.feedback("暂时无法切换游戏画面，可返回后重试")
                            }
                            "reloaded", "reload-failed", "reload-unavailable" -> {
                                if (!frame.busy) return
                                frame.busy = false
                                val success = data.optString("kind") == "reloaded"
                                log.record(if (success) "game-reloaded" else "game-reload-failed")
                                state.feedback(if (success) "已重新启动游戏加载" else "游戏重载未完成，请查看诊断")
                            }
                        }
                    }
                    override fun onDisconnect(port: WebExtension.Port) {
                        state.frames.remove(port)
                        state.presentation(state.frames.values.any { it.gameView })
                        state.readyChanged(state.frames.values.any { it.ready })
                    }
                })
                if (state.gameViewRequested) postGameView(port, true)
                state.audio?.let { postAudio(port, it) }
                state.perf?.let { postPerf(port, it) }
                if (state.zoom.scale > 1.001f) postZoom(port, state.zoom)
                if (allowsPresentationPage(sender.url)) state.homeFrameConnected()
            }
        }, "time_casket_game_control")
    }
    private fun postGameView(port: WebExtension.Port, enabled: Boolean) {
        try { port.postMessage(JSONObject().put("kind", "game-view").put("enabled", enabled)) }
        catch (_: Exception) { log.record("game-view-unavailable") }
    }
    private fun postAudio(port: WebExtension.Port, spec: AudioSpec) {
        try { port.postMessage(JSONObject().put("kind", "audio").put("muted", spec.muted).put("volume", spec.volume.toDouble())) }
        catch (_: Exception) {}
    }
    private fun postPerf(port: WebExtension.Port, spec: PerfSpec) {
        try {
            port.postMessage(
                JSONObject()
                    .put("kind", "perf")
                    .put("quality", spec.quality)
                    .put("dprCap", spec.dprCap)
                    .put("diagnostics", spec.diagnostics)
            )
        } catch (_: Exception) {}
    }
    private fun postZoom(port: WebExtension.Port, spec: ZoomSpec) {
        try {
            port.postMessage(
                JSONObject()
                    .put("kind", "view-zoom")
                    .put("scale", spec.scale.toDouble())
                    .put("panX", spec.panX.toDouble())
                    .put("panY", spec.panY.toDouble())
            )
        } catch (_: Exception) {}
    }
    fun setGameView(session: GeckoSession, enabled: Boolean) {
        val state = sessions[session] ?: return
        state.gameViewRequested = enabled
        state.frames.keys.toList().forEach { postGameView(it, enabled) }
        if (!enabled) { state.frames.values.forEach { it.gameView = false }; state.presentation(false) }
    }
    fun setAudio(session: GeckoSession, muted: Boolean, volume: Float) {
        val state = sessions[session] ?: return
        val spec = AudioSpec(muted, volume.coerceIn(0f, 1f))
        state.audio = spec
        state.frames.keys.toList().forEach { postAudio(it, spec) }
    }
    fun setPerformance(session: GeckoSession, quality: String, dprCap: Double, diagnostics: Boolean) {
        val state = sessions[session] ?: return
        val spec = PerfSpec(quality, dprCap, diagnostics)
        state.perf = spec
        state.frames.keys.toList().forEach { postPerf(it, spec) }
    }
    fun setZoom(session: GeckoSession, scale: Float, panX: Float, panY: Float) {
        val state = sessions[session] ?: return
        val spec = ZoomSpec(scale.coerceIn(1f, 3f), panX.coerceIn(-1f, 1f), panY.coerceIn(-1f, 1f))
        state.zoom = spec
        state.frames.keys.toList().forEach { postZoom(it, spec) }
    }
    fun focusGame(session: GeckoSession) {
        val state = sessions[session] ?: return
        val port = state.frames.entries.lastOrNull { it.value.ready }?.key ?: return
        try { port.postMessage(JSONObject().put("kind", "focus")) } catch (_: Exception) {}
    }
    fun loadQqCallbackInHomeFrame(session: GeckoSession, jumpUrl: String): Boolean {
        val state = sessions[session] ?: return false
        val port = state.frames.keys.firstOrNull { allowsPresentationPage(it.sender.url) } ?: return false
        return try {
            port.postMessage(JSONObject().put("kind", "qq-callback").put("url", jumpUrl))
            true
        } catch (_: Exception) {
            false
        }
    }
    fun isGameViewActive(session: GeckoSession) = sessions[session]?.frames?.values?.any { it.gameView } == true
    fun isGameReady(session: GeckoSession) = sessions[session]?.frames?.values?.any { it.ready } == true
    fun reload(session: GeckoSession): Boolean {
        val state = sessions[session] ?: return false
        if (state.frames.values.any { it.busy }) return true
        val (port, frame) = state.frames.entries.lastOrNull { it.value.ready } ?: return false
        frame.busy = true
        try { port.postMessage(JSONObject().put("kind", "reload")) }
        catch (_: Exception) { frame.busy = false; log.record("game-reload-failed"); return false }
        log.record("game-reload-requested")
        return true
    }
    fun detach(session: GeckoSession) {
        sessions.remove(session)?.frames?.keys?.toList()?.forEach { it.disconnect() }
        extension?.let { session.webExtensionController.setMessageDelegate(it, null, "time_casket_game_control") }
    }
    companion object {
        private val signalLabels = mapOf("traceAttached" to "phase-trace", "configsLoaded" to "phase-configs", "loginInitialized" to "phase-login",
            "directoryRequests" to "phase-dir-requests", "traceErrors" to "phase-errors", "ioErrors" to "phase-io-errors", "httpErrors" to "phase-http-errors", "missingSocketProxy" to "phase-missing-socket",
            "scriptErrors" to "phase-script-errors", "unsupportedFeatures" to "phase-unsupported",
            "nullObjectErrors" to "phase-null-object", "undefinedAccessErrors" to "phase-undefined-access",
            "streamErrors" to "phase-stream-errors", "fontWarnings" to "phase-font-warnings",
            "bitmapDrawErrors" to "phase-bitmap-draw-errors",
            "httpBridgeAttempt" to "http-bridge-attempt", "httpBridgeComplete" to "http-bridge-complete",
            "httpBridgeFailed" to "http-bridge-failed", "httpBridgeUnavailable" to "http-bridge-unavailable",
            "httpBridgeProbeAttempt" to "http-probe-attempt", "httpBridgeProbeAccepted" to "http-probe-accepted",
            "httpBridgeProbeRejected" to "http-probe-rejected", "httpBridgeProbeFailed" to "http-probe-failed",
            "httpBridgeProbeLimited" to "http-probe-limited", "httpBridgeHttpErrors" to "http-bridge-http-errors",
            "dirWsAttempt" to "dir-ws-attempt", "dirWsOpen" to "dir-ws-open", "dirWsError" to "dir-ws-error", "dirWsClose" to "dir-ws-close",
            "statWsAttempt" to "stat-ws-attempt", "statWsOpen" to "stat-ws-open", "statWsError" to "stat-ws-error", "statWsClose" to "stat-ws-close")
        fun allowsPage(raw: String?): Boolean = try {
            val uri = URI(raw ?: "")
            uri.scheme == "https" && uri.host == "web2.17roco.qq.com" && uri.port in setOf(-1, 443) && uri.rawUserInfo == null
        } catch (_: Exception) { false }
        fun allowsPresentationPage(raw: String?): Boolean = try {
            val uri = URI(raw ?: "")
            uri.scheme == "https" && uri.host == "17roco.qq.com" && uri.port in setOf(-1, 443) &&
                uri.rawUserInfo == null && uri.rawPath in setOf("/", "/default.html")
        } catch (_: Exception) { false }
    }
}
