package io.github.coderleexl.rocoapp

import io.github.coderleexl.rocoapp.host.MemoryHealth
import io.github.coderleexl.rocoapp.host.MemoryHealthPolicy
import io.github.coderleexl.rocoapp.prefs.AppSettingsCodec
import io.github.coderleexl.rocoapp.prefs.DprCap
import io.github.coderleexl.rocoapp.prefs.KeyPosition
import io.github.coderleexl.rocoapp.prefs.RenderQuality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsAndMemoryPolicyTest {
    @Test
    fun customPositionsRoundTripAndClampBounds() {
        val raw = AppSettingsCodec.encodePositions(
            mapOf(
                "dpad" to KeyPosition(0.08f, 0.52f),
                "space" to KeyPosition(1.5f, -0.4f),
                "BAD KEY!" to KeyPosition(0.5f, 0.5f)
            )
        )
        val decoded = AppSettingsCodec.decodePositions(raw)
        assertEquals(2, decoded.size)
        assertEquals(0.08f, decoded.getValue("dpad").xFraction, 0.001f)
        assertEquals(0.97f, decoded.getValue("space").xFraction, 0.001f)
        assertEquals(0.05f, decoded.getValue("space").yFraction, 0.001f)
        assertTrue(AppSettingsCodec.decodePositions("not-json").isEmpty())
    }

    @Test
    fun renderQualityAndDprCapWireFallbacks() {
        assertEquals(RenderQuality.LOW, RenderQuality.fromWire("low"))
        assertEquals(RenderQuality.LOW, RenderQuality.fromWire("unknown"))
        assertEquals(RenderQuality.LOW, RenderQuality.fromWire(null))
        assertEquals(RenderQuality.MEDIUM, RenderQuality.fromWire("medium"))
        assertEquals(RenderQuality.HIGH, RenderQuality.fromWire("high"))
        assertEquals(DprCap.X1_0, DprCap.fromWire(1.0))
        assertEquals(DprCap.NATIVE, DprCap.fromWire(0.0))
        assertEquals(DprCap.X1_0, DprCap.fromWire(9.9))
        assertEquals(DprCap.X1_5, DprCap.fromWire(1.5))
    }

    @Test
    fun memoryHealthClassificationRespectsPssAndTrim() {
        assertEquals(MemoryHealth.NORMAL, MemoryHealthPolicy.classify(900, 0))
        assertEquals(MemoryHealth.ELEVATED, MemoryHealthPolicy.classify(2400, 0))
        assertEquals(MemoryHealth.HIGH, MemoryHealthPolicy.classify(3700, 0))
        assertEquals(MemoryHealth.HIGH, MemoryHealthPolicy.classify(800, 15))
        assertEquals(MemoryHealth.NORMAL, MemoryHealthPolicy.classify(800, 20))
        assertEquals(MemoryHealth.ELEVATED, MemoryHealthPolicy.classify(2400, 20))
        assertEquals(MemoryHealth.HIGH, MemoryHealthPolicy.classify(3700, 20))
        assertEquals(MemoryHealth.ELEVATED, MemoryHealthPolicy.classify(800, 10))
        assertEquals(MemoryHealth.HIGH, MemoryHealthPolicy.classify(800, 40))
        assertEquals(MemoryHealth.NORMAL, MemoryHealthPolicy.classify(800))
    }
}
