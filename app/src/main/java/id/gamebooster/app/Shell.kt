package id.gamebooster.app

import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

/** Menjalankan perintah shell lewat Shizuku (hak akses setara ADB). */
object Shell {

    private val BAD = Regex("exception|unknown command|error:|not found|denied", RegexOption.IGNORE_CASE)

    data class Result(val code: Int, val out: String) {
        val ok: Boolean
            get() = code == 0 && !BAD.containsMatchIn(out)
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

    /** Blocking. Panggil dari thread background. */
    fun run(cmd: String): Result = try {
        val p = newProcess.invoke(null, arrayOf("sh", "-c", "($cmd) 2>&1"), null, null) as Process
        val out = p.inputStream.bufferedReader().use { it.readText() }
        val code = p.waitFor()
        Result(code, out.trim())
    } catch (t: Throwable) {
        Result(-1, t.message ?: t.javaClass.simpleName)
    }
}
