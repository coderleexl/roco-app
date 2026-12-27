package io.github.coderleexl.rocoapp

import io.github.coderleexl.rocoapp.host.QqAuthPolicy
import io.github.coderleexl.rocoapp.host.QqLaunchDecision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QqAuthPolicyTest {
    @Test
    fun trustedQqAuthSourcesAndDirectSchemesAreAllowedWhenEnabled() {
        val sources = listOf(
            "https://17roco.qq.com/",
            "https://graph.qq.com/oauth2.0/authorize?client_id=102061779",
            "https://xui.ptlogin2.qq.com/cgi-bin/xlogin?style=35",
            "https://ssl.ptlogin2.qq.com/ptlogin"
        )
        val uris = listOf(
            "wtloginmqq://ptlogin/qlogin?p=token",
            "mqqapi://forward/url?src_type=web",
            "tim://ptlogin/qlogin"
        )
        for (src in sources) {
            for (uri in uris) {
                assertEquals(
                    QqLaunchDecision.ALLOW_DIRECT,
                    QqAuthPolicy.decideExternalLaunch(uri, src, enabled = true)
                )
            }
        }
        assertEquals(
            QqLaunchDecision.ALLOW_INTENT,
            QqAuthPolicy.decideExternalLaunch(
                "intent://ptlogin/qlogin#Intent;scheme=wtloginmqq;package=com.tencent.mobileqq;end",
                "https://xui.ptlogin2.qq.com/cgi-bin/xlogin",
                enabled = true
            )
        )
    }

    @Test
    fun untrustedSourcesNonQqSchemesAndDisabledToggleFailClosed() {
        assertEquals(
            QqLaunchDecision.DENY_DISABLED,
            QqAuthPolicy.decideExternalLaunch("wtloginmqq://ptlogin/qlogin", "https://xui.ptlogin2.qq.com/", enabled = false)
        )
        for (badSource in listOf(
            null,
            "http://xui.ptlogin2.qq.com/",
            "https://evil.example/",
            "https://graph.qq.com.evil.example/",
            "https://user:pass@graph.qq.com/",
            "https://graph.qq.com:8443/"
        )) {
            assertEquals(
                QqLaunchDecision.DENY_UNTRUSTED,
                QqAuthPolicy.decideExternalLaunch("wtloginmqq://ptlogin/qlogin", badSource, enabled = true)
            )
        }
        for (badUri in listOf(
            "tel:10086",
            "weixin://dl/scan",
            "javascript:alert(1)",
            "wtloginmqq://ptlogin/qlogin\r\ninject"
        )) {
            assertEquals(
                QqLaunchDecision.DENY_UNTRUSTED,
                QqAuthPolicy.decideExternalLaunch(badUri, "https://xui.ptlogin2.qq.com/", enabled = true)
            )
        }
    }

    @Test
    fun parsedIntentChecksBothSchemeAndTargetPackage() {
        assertTrue(QqAuthPolicy.allowsParsedIntent("wtloginmqq", "com.tencent.mobileqq"))
        assertTrue(QqAuthPolicy.allowsParsedIntent("mqqapi", "com.tencent.tim"))
        assertTrue(QqAuthPolicy.allowsParsedIntent("wtloginmqq", null))
        assertFalse(QqAuthPolicy.allowsParsedIntent("wtloginmqq", "com.evil.app"))
        assertFalse(QqAuthPolicy.allowsParsedIntent("https", "com.tencent.mobileqq"))
    }

    @Test
    fun mobileAuthHostMatchesOnlyQqOAuthDomainsNotGameHomepage() {
        assertTrue(QqAuthPolicy.isMobileAuthHost("https://graph.qq.com/oauth2.0/authorize"))
        assertTrue(QqAuthPolicy.isMobileAuthHost("https://xui.ptlogin2.qq.com/cgi-bin/xlogin"))
        assertFalse(QqAuthPolicy.isMobileAuthHost("https://17roco.qq.com/"))
        assertFalse(QqAuthPolicy.isMobileAuthHost("https://web2.17roco.qq.com/"))
        assertFalse(QqAuthPolicy.isMobileAuthHost("https://res.17roco.qq.com/main.swf"))
    }
}
