package id.gamebooster.app

import android.content.SharedPreferences

/** Logika boost/pulihkan. Semua fungsi blocking, panggil dari thread background. */
class Booster(private val prefs: SharedPreferences) {

    data class Options(
        val lock120: Boolean,
        val touch: Boolean,
        val dnd: Boolean,
        val killCache: Boolean
    )

    private fun settingsFor(o: Options): List<Triple<String, String, String>> = buildList {
        add(Triple("system", "peak_refresh_rate", "120.0"))
        add(Triple("global", "low_power", "0"))
        if (o.dnd) add(Triple("global", "zen_mode", "1"))
        if (o.lock120) add(Triple("system", "min_refresh_rate", "120.0"))
        if (o.touch) add(Triple("secure", "high_touch_sensitivity_enable", "1"))
    }

    fun hasBackup(): Boolean = prefs.all.keys.any { it.startsWith("bk:") }

    private fun step(desc: String, cmd: String, log: (String) -> Unit): Boolean {
        val r = Shell.run(cmd)
        log(
            if (r.ok) "[OK] $desc"
            else "[GAGAL] $desc: ${r.out.lineSequence().firstOrNull().orEmpty()}"
        )
        return r.ok
    }

    fun boost(pkg: String, o: Options, log: (String) -> Unit) {
        for ((ns, key, value) in settingsFor(o)) {
            val bk = "bk:$ns:$key"
            // Cadangkan nilai asli hanya sekali, supaya boost berulang tidak menimpanya.
            if (!prefs.contains(bk)) {
                val r = Shell.run("settings get $ns $key")
                if (!r.ok) {
                    log("[GAGAL] baca $ns $key: ${r.out.lineSequence().firstOrNull().orEmpty()}")
                    continue
                }
                prefs.edit().putString(bk, r.out.ifEmpty { "null" }).apply()
            }
            step("$ns $key=$value", "settings put $ns $key $value", log)
        }

        val pkgs = prefs.getStringSet("pkgs", emptySet()).orEmpty().toMutableSet().apply { add(pkg) }
        prefs.edit().putStringSet("pkgs", pkgs).apply()

        step("Game Mode Performance ($pkg)", "cmd game mode performance $pkg", log)
        step("Bebaskan $pkg dari Doze", "dumpsys deviceidle whitelist +$pkg", log)
        if (o.killCache) step("Bersihkan proses cache", "am kill-all", log)
        log("Selesai. Setelah main, tekan 'Pulihkan setelan'.")
    }

    fun restore(log: (String) -> Unit) {
        val keys = prefs.all.keys.filter { it.startsWith("bk:") }
        for (k in keys) {
            val parts = k.split(":", limit = 3)
            if (parts.size < 3) continue
            val ns = parts[1]
            val key = parts[2]
            val v = prefs.getString(k, "null") ?: "null"
            val cmd = if (v == "null") {
                "settings delete $ns $key"
            } else {
                "settings put $ns $key '${v.replace("'", "")}'"
            }
            if (step("pulihkan $ns $key", cmd, log)) prefs.edit().remove(k).apply()
        }
        for (pkg in prefs.getStringSet("pkgs", emptySet()).orEmpty()) {
            step("Game Mode standar ($pkg)", "cmd game mode standard $pkg", log)
            step("Doze normal ($pkg)", "dumpsys deviceidle whitelist -$pkg", log)
        }
        prefs.edit().remove("pkgs").apply()
        log("Pemulihan selesai.")
    }
}
