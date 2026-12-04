package id.gamebooster.app

import android.content.pm.PackageManager
import rikka.shizuku.Shizuku
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/** Menjalankan perintah shell lewat Shizuku (hak akses setara ADB), dengan batas waktu. */
object Shell {

    private val BAD = Regex("exception|unknown command|error:|not found|denied", RegexOption.IGNORE_CASE)

    data class Result(val code: Int, val out: String) {
        val ok: Boolean
            get() = code == 0 && !BAD.containsMatchIn(out)
    }

    private val pool = Executors.newCachedThreadPool { r ->
        Thread(r, "shizuku-shell").apply { isDaemon = true }
    }

    // Shizuku.newProcess bersifat private sejak API 13, jadi dipanggil lewat refleksi.
    private val newProcess by lazy {
        Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java
        ).apply { isAccessible = true }
    }

    fun binderAlive(): Boolean = try {
        Shizuku.pingBinder()
    } catch (_: Throwable) {
        false
    }

    fun hasPermission(): Boolean = try {
        Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (_: Throwable) {
        false
    }

    private fun rootMessage(t: Throwable): String {
        var c: Throwable = t
        while (c.cause != null && c.cause !== c) c = c.cause!!
        return c.message ?: c.javaClass.simpleName
    }

    /** Blocking. Panggil dari thread background. Tidak akan menggantung lebih dari timeoutSec. */
    fun run(cmd: String, timeoutSec: Long = 10): Result {
        val holder = arrayOfNulls<Process>(1)
        val task = pool.submit(Callable {
            val p = newProcess.invoke(null, arrayOf("sh", "-c", "($cmd) 2>&1"), null, null) as Process
            holder[0] = p
            val out = p.inputStream.bufferedReader().use { it.readText() }
            Result(p.waitFor(), out.trim())
        })
        return try {
            task.get(timeoutSec, TimeUnit.SECONDS)
        } catch (e: TimeoutException) {
            task.cancel(true)
            try {
                holder[0]?.destroy()
            } catch (_: Throwable) {
            }
            Result(-2, "timeout setelah ${timeoutSec}s")
        } catch (t: Throwable) {
            Result(-1, rootMessage(t))
        }
    }
}
