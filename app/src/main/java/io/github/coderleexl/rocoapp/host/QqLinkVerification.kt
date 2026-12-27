package io.github.coderleexl.rocoapp.host

import android.content.Context
import android.content.Intent
import android.content.pm.verify.domain.DomainVerificationManager
import android.content.pm.verify.domain.DomainVerificationUserState
import android.net.Uri
import android.os.Build
import android.provider.Settings

/**
 * Checks whether Android 12+ Open-by-Default link handling is enabled for
 * ssl.ptlogin2.qq.com so Mobile QQ's OAuth return jumps back into Time Casket
 * instead of the system browser.
 */
object QqLinkVerification {
    const val CALLBACK_HOST = "ssl.ptlogin2.qq.com"

    fun isCallbackDomainEnabled(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return try {
            val manager = context.getSystemService(DomainVerificationManager::class.java) ?: return false
            val userState = manager.getDomainVerificationUserState(context.packageName) ?: return false
            if (!userState.isLinkHandlingAllowed) return false
            val hostState = userState.hostToStateMap[CALLBACK_HOST]
            hostState == DomainVerificationUserState.DOMAIN_STATE_SELECTED ||
                hostState == DomainVerificationUserState.DOMAIN_STATE_VERIFIED
        } catch (_: Exception) {
            false
        }
    }

    fun openByDefaultSettingsIntent(context: Context): Intent {
        val pkgUri = Uri.parse("package:${context.packageName}")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val direct = Intent(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS, pkgUri)
            if (direct.resolveActivity(context.packageManager) != null) return direct
        }
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri)
    }
}
