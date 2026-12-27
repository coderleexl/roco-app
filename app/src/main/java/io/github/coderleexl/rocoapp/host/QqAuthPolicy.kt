package io.github.coderleexl.rocoapp.host

import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

enum class QqLaunchDecision {
    ALLOW_DIRECT,
    ALLOW_INTENT,
    DENY_DISABLED,
    DENY_UNTRUSTED
}

/**
 * Strict fail-closed policy for launching Mobile QQ / TIM during official QQ OAuth login
 * and receiving the exact ssl.ptlogin2.qq.com/jump callback back into Time Casket.
 * Never logs or persists raw auth URLs or query parameters.
 */
object QqAuthPolicy {
    const val CALLBACK_SCHEME = "timecasket"
    const val CALLBACK_PREFIX = "timecasket://"
    val ALLOWED_QQ_SCHEMES = setOf("wtloginmqq", "mqqapi", "mqqwpa", "tim")
    val ALLOWED_QQ_PACKAGES = listOf("com.tencent.mobileqq", "com.tencent.tim", "com.tencent.qqlite")

    private val MOBILE_AUTH_HOSTS = setOf(
        "graph.qq.com",
        "xui.ptlogin2.qq.com",
        "ssl.ptlogin2.qq.com",
        "ui.ptlogin2.qq.com",
        "ptlogin2.qq.com",
        "openmobile.qq.com"
    )

    private val TRUSTED_SOURCE_HOSTS = MOBILE_AUTH_HOSTS + setOf(
        "17roco.qq.com",
        "web2.17roco.qq.com",
        "connect.qq.com",
        "aq.qq.com"
    )

    fun isMobileAuthHost(rawUrl: String?): Boolean {
        val uri = parseHttps(rawUrl) ?: return false
        return uri.host?.lowercase(Locale.ROOT) in MOBILE_AUTH_HOSTS
    }

    fun isTrustedAuthSource(rawUrl: String?): Boolean {
        val uri = parseHttps(rawUrl) ?: return false
        return uri.host?.lowercase(Locale.ROOT) in TRUSTED_SOURCE_HOSTS
    }

    fun allowsDirectScheme(rawUri: String?): Boolean {
        if (rawUri.isNullOrBlank() || rawUri.length > 8192) return false
        if (rawUri.any { it == '\r' || it == '\n' || it == '\u0000' }) return false
        val colon = rawUri.indexOf(':')
        if (colon <= 0) return false
        val scheme = rawUri.substring(0, colon).lowercase(Locale.ROOT)
        return scheme in ALLOWED_QQ_SCHEMES
    }

    fun allowsParsedIntent(scheme: String?, targetPackage: String?): Boolean {
        val normScheme = scheme?.lowercase(Locale.ROOT) ?: return false
        if (normScheme !in ALLOWED_QQ_SCHEMES) return false
        if (targetPackage != null && targetPackage !in ALLOWED_QQ_PACKAGES) return false
        return true
    }

    fun decideExternalLaunch(
        requestUri: String?,
        sourceUrl: String?,
        enabled: Boolean
    ): QqLaunchDecision {
        if (requestUri.isNullOrBlank() || requestUri.length > 8192) return QqLaunchDecision.DENY_UNTRUSTED
        if (requestUri.any { it == '\r' || it == '\n' || it == '\u0000' }) return QqLaunchDecision.DENY_UNTRUSTED
        val colon = requestUri.indexOf(':')
        if (colon <= 0) return QqLaunchDecision.DENY_UNTRUSTED
        val scheme = requestUri.substring(0, colon).lowercase(Locale.ROOT)
        val isQqScheme = scheme in ALLOWED_QQ_SCHEMES
        val isIntentScheme = scheme == "intent"
        if (!isQqScheme && !isIntentScheme) return QqLaunchDecision.DENY_UNTRUSTED
        if (!enabled) return QqLaunchDecision.DENY_DISABLED
        if (!isTrustedAuthSource(sourceUrl)) return QqLaunchDecision.DENY_UNTRUSTED
        return if (isQqScheme) QqLaunchDecision.ALLOW_DIRECT else QqLaunchDecision.ALLOW_INTENT
    }

    /**
     * Attaches Time Casket's browser return scheme to wtloginmqq://ptlogin/qlogin?p=...
     * when no schemacallback is already present, so Mobile QQ returns to Time Casket instead of Chrome.
     */
    fun attachCallbackScheme(rawUri: String): String {
        val lower = rawUri.lowercase(Locale.ROOT)
        if (!lower.startsWith("wtloginmqq://ptlogin/qlogin?")) return rawUri
        if (lower.contains("schemacallback=")) return rawUri
        val encoded = URLEncoder.encode(CALLBACK_PREFIX, StandardCharsets.UTF_8.name())
        return "$rawUri&schemacallback=$encoded"
    }

    /**
     * Strictly extracts and validates an official https://ssl.ptlogin2.qq.com/jump callback URL
     * from either direct HTTPS link or timecasket:// schemacallback variants.
     */
    fun extractCallbackJumpUrl(rawUri: String?): String? {
        if (rawUri.isNullOrBlank() || rawUri.length > 8192) return null
        if (rawUri.any { it == '\r' || it == '\n' || it == '\u0000' }) return null
        val candidates = mutableListOf<String>()
        val lower = rawUri.lowercase(Locale.ROOT)
        if (lower.startsWith("https://")) {
            candidates += rawUri
        } else if (lower.startsWith(CALLBACK_PREFIX)) {
            val rest = rawUri.substring(CALLBACK_PREFIX.length)
            if (rest.lowercase(Locale.ROOT).startsWith("https://")) {
                candidates += rest
            } else if (rest.lowercase(Locale.ROOT).startsWith("ssl.ptlogin2.qq.com/jump")) {
                candidates += "https://$rest"
            } else {
                val decoded = runCatching { URLDecoder.decode(rest, StandardCharsets.UTF_8.name()) }.getOrNull()
                if (decoded != null && decoded.lowercase(Locale.ROOT).startsWith("https://")) {
                    candidates += decoded
                }
                val qIdx = rest.indexOf('?')
                if (qIdx >= 0) {
                    for (pair in rest.substring(qIdx + 1).split('&')) {
                        val eq = pair.indexOf('=')
                        if (eq <= 0) continue
                        val k = pair.substring(0, eq).lowercase(Locale.ROOT)
                        if (k in setOf("url", "p", "u", "jump")) {
                            val v = runCatching { URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8.name()) }.getOrNull()
                            if (v != null) candidates += v
                        }
                    }
                }
            }
        }
        return candidates.firstOrNull { isValidPtloginJumpUrl(it) }
    }

    fun isValidPtloginJumpUrl(rawUrl: String?): Boolean {
        val uri = parseHttps(rawUrl) ?: return false
        return uri.host?.lowercase(Locale.ROOT) == "ssl.ptlogin2.qq.com" && uri.rawPath == "/jump"
    }

    private fun parseHttps(rawUrl: String?): URI? {
        if (rawUrl.isNullOrBlank() || rawUrl.length > 8192) return null
        return try {
            val uri = URI(rawUrl)
            if (uri.scheme?.lowercase(Locale.ROOT) != "https") return null
            if (uri.rawUserInfo != null) return null
            if (uri.port !in setOf(-1, 443)) return null
            if (uri.host.isNullOrBlank()) return null
            uri
        } catch (_: Exception) {
            null
        }
    }
}
