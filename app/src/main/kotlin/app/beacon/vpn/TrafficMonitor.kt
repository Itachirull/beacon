package app.beacon.vpn

import android.net.TrafficStats
import android.os.Process
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

data class TrafficSample(val up: Long = 0, val down: Long = 0)

class TrafficMonitor {
    private val running = AtomicBoolean(false)
    private val lastUp = AtomicLong(0)
    private val lastDown = AtomicLong(0)
    @Volatile private var thread: Thread? = null
    @Volatile private var loggedInterfaces = false

    fun start(
        onSample: (TrafficSample) -> Unit,
        onEvent: (String) -> Unit = {}
    ) {
        if (running.getAndSet(true)) return
        loggedInterfaces = false

        thread = Thread {
            try {
                sleepSafely(800) ?: return@Thread
                onEvent("traffic monitor started via interface+uid counters")
                var previousInterface = readInterfaceCounters(onEvent)
                var previousUid = readUidCounters(onEvent)
                if (previousInterface == null) onEvent("interface traffic counters unavailable")
                if (previousUid == null) onEvent("uid traffic counters unavailable")
                while (running.get()) {
                    sleepSafely(1000) ?: break
                    val currentInterface = readInterfaceCounters(onEvent)
                    val currentUid = readUidCounters(onEvent)
                    val interfaceSample = sampleFrom(previousInterface, currentInterface)
                    val uidSample = sampleFrom(previousUid, currentUid)
                    previousInterface = currentInterface ?: previousInterface
                    previousUid = currentUid ?: previousUid
                    val sample = TrafficSample(
                        up = maxOf(interfaceSample.up, uidSample.up),
                        down = maxOf(interfaceSample.down, uidSample.down),
                    )
                    lastUp.set(sample.up)
                    lastDown.set(sample.down)
                    onSample(sample)
                }
            } finally {
                onEvent("traffic monitor stopped")
            }
        }.apply {
            isDaemon = true
            name = "beacon-traffic-monitor"
            start()
        }
    }

    fun stop() {
        running.set(false)
        thread?.interrupt()
        thread = null
        lastUp.set(0)
        lastDown.set(0)
    }

    private fun sleepSafely(delayMs: Long): Unit? {
        return try {
            Thread.sleep(delayMs)
            Unit
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
            null
        }
    }

    private fun sampleFrom(previous: CounterSnapshot?, current: CounterSnapshot?): TrafficSample {
        if (previous == null || current == null) return TrafficSample()
        return TrafficSample(
            up = (current.txBytes - previous.txBytes).coerceAtLeast(0L),
            down = (current.rxBytes - previous.rxBytes).coerceAtLeast(0L),
        )
    }

    private fun readInterfaceCounters(onEvent: (String) -> Unit): CounterSnapshot? {
        val lines = runCatching { File("/proc/net/dev").readLines() }
            .getOrElse {
                onEvent("traffic counters read error: ${it.message ?: it.javaClass.simpleName}")
                return null
            }

        val matches = lines.mapNotNull { raw ->
            val trimmed = raw.trim()
            if (!trimmed.contains(':')) return@mapNotNull null
            val name = trimmed.substringBefore(':').trim()
            if (!isVpnInterface(name)) return@mapNotNull null
            val values = trimmed.substringAfter(':').trim().split(Regex("\\s+"))
            if (values.size < 16) return@mapNotNull null
            val rxBytes = values[0].toLongOrNull() ?: return@mapNotNull null
            val txBytes = values[8].toLongOrNull() ?: return@mapNotNull null
            CounterSnapshot(rxBytes = rxBytes, txBytes = txBytes, source = name)
        }

        if (!loggedInterfaces) {
            val available = lines.mapNotNull { raw ->
                raw.takeIf { it.contains(':') }?.substringBefore(':')?.trim()?.takeIf { it.isNotEmpty() }
            }
            onEvent("available interfaces: ${available.joinToString()}")
            onEvent("vpn interface matches: ${matches.joinToString { it.source }}")
            loggedInterfaces = true
        }

        if (matches.isEmpty()) return null
        return CounterSnapshot(
            rxBytes = matches.sumOf { it.rxBytes },
            txBytes = matches.sumOf { it.txBytes },
            source = matches.joinToString("+") { it.source }
        )
    }

    private fun readUidCounters(onEvent: (String) -> Unit): CounterSnapshot? {
        val uid = Process.myUid()
        val rxBytes = TrafficStats.getUidRxBytes(uid)
        val txBytes = TrafficStats.getUidTxBytes(uid)
        if (rxBytes < 0 || txBytes < 0) {
            onEvent("uid counters unsupported for uid=$uid")
            return null
        }
        return CounterSnapshot(rxBytes = rxBytes, txBytes = txBytes, source = "uid:$uid")
    }

    private fun isVpnInterface(name: String): Boolean {
        return name == "tun0" ||
            name.startsWith("tun") ||
            name.startsWith("vpn") ||
            name.startsWith("ppp")
    }

    private data class CounterSnapshot(
        val rxBytes: Long,
        val txBytes: Long,
        val source: String,
    )
}
