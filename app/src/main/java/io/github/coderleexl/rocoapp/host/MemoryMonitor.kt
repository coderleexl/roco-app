package io.github.coderleexl.rocoapp.host

import android.os.Debug
import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executors

/**
 * Lightweight periodic PSS reader that never blocks the UI thread and combines
 * process memory with ComponentCallbacks2 trim signals.
 */
class MemoryMonitor(
    private val onUpdate: (pssMb: Int, health: MemoryHealth) -> Unit
) {
    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "time-casket-mem").apply { isDaemon = true }
    }
    private val mainHandler = Handler(Looper.getMainLooper())
    @Volatile private var running = false
    @Volatile private var lastTrimLevel = 0
    @Volatile private var lastPssMb = 0

    private val ticker = object : Runnable {
        override fun run() {
            if (!running) return
            sampleNow()
            mainHandler.postDelayed(this, INTERVAL_MS)
        }
    }

    fun start() {
        if (running) return
        running = true
        mainHandler.removeCallbacks(ticker)
        mainHandler.postDelayed(ticker, INITIAL_DELAY_MS)
    }

    fun stop() {
        running = false
        mainHandler.removeCallbacks(ticker)
    }

    fun onTrimMemory(level: Int) {
        lastTrimLevel = level
        val health = MemoryHealthPolicy.classify(lastPssMb, level)
        mainHandler.post { onUpdate(lastPssMb, health) }
    }

    fun sampleNow() {
        if (executor.isShutdown) return
        executor.execute {
            val pssKb = runCatching { Debug.getPss() }.getOrDefault(0L)
            val pssMb = (pssKb / 1024L).toInt().coerceAtLeast(0)
            lastPssMb = pssMb
            val health = MemoryHealthPolicy.classify(pssMb, lastTrimLevel)
            if (health == MemoryHealth.NORMAL) lastTrimLevel = 0
            mainHandler.post { onUpdate(pssMb, health) }
        }
    }

    fun shutdown() {
        stop()
        executor.shutdownNow()
    }

    companion object {
        private const val INITIAL_DELAY_MS = 4000L
        private const val INTERVAL_MS = 15000L
    }
}
