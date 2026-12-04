package id.gamebooster.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.math.abs

data class NetResult(
    val sent: Int,
    val received: Int,
    val min: Double,
    val avg: Double,
    val max: Double,
    val jitter: Double
) {
    val lossPercent: Int get() = if (sent == 0) 0 else (sent - received) * 100 / sent
}

/** Mengukur waktu jabat tangan TCP (mendekati ping) ke host:port. */
suspend fun tcpPing(host: String, port: Int = 443, count: Int = 10): NetResult =
    withContext(Dispatchers.IO) {
        val times = mutableListOf<Double>()
        repeat(count) {
            val t0 = System.nanoTime()
            try {
                Socket().use { it.connect(InetSocketAddress(host, port), 1500) }
                times += (System.nanoTime() - t0) / 1_000_000.0
            } catch (_: Exception) {
            }
            delay(200)
        }
        val jitter = if (times.size > 1) times.zipWithNext { a, b -> abs(b - a) }.average() else 0.0
        NetResult(
            sent = count,
            received = times.size,
            min = times.minOrNull() ?: 0.0,
            avg = if (times.isEmpty()) 0.0 else times.average(),
            max = times.maxOrNull() ?: 0.0,
            jitter = jitter
        )
    }

private val TARGETS = listOf("1.1.1.1", "8.8.8.8", "9.9.9.9")

/** Coba beberapa server. Jika yang pertama tidak membalas sama sekali, coba yang lain. */
suspend fun pingWithFallback(): Pair<String, NetResult> {
    val first = tcpPing(TARGETS[0], 443, 10)
    if (first.received > 0) return TARGETS[0] to first
    for (h in TARGETS.drop(1)) {
        val r = tcpPing(h, 443, 3)
        if (r.received > 0) return h to tcpPing(h, 443, 10)
    }
    return TARGETS[0] to first
}
