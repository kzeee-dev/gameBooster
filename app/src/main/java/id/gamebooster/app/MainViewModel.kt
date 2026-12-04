package id.gamebooster.app

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.BatteryManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import rikka.shizuku.Shizuku
import java.util.Locale

enum class ShizukuState { NOT_INSTALLED, NOT_RUNNING, NEED_PERMISSION, READY }

private const val SHIZUKU_PKG = "moe.shizuku.privileged.api"

class MainViewModel(private val app: Application) : AndroidViewModel(app) {

    private val booster = Booster(app.getSharedPreferences("booster", Context.MODE_PRIVATE))
    private val ui = app.getSharedPreferences("ui", Context.MODE_PRIVATE)
    private val savedPkg: String? = ui.getString("sel", null)

    // Status
    var shizuku by mutableStateOf(ShizukuState.NOT_RUNNING)
    var permDenied by mutableStateOf(false)
    var tempC by mutableStateOf(0.0)
    var battery by mutableStateOf(-1)
    var ramMb by mutableStateOf(0L)
    var wifiText by mutableStateOf("-")
    var wifiWarn by mutableStateOf<String?>(null)

    // Pilihan (diingat antar sesi)
    var games by mutableStateOf<List<Game>>(emptyList())
    var selected by mutableStateOf<Game?>(null)
    var lock120 by mutableStateOf(ui.getBoolean("lock120", false))
    var touch by mutableStateOf(ui.getBoolean("touch", true))
    var dnd by mutableStateOf(ui.getBoolean("dnd", true))
    var killCache by mutableStateOf(ui.getBoolean("kill", true))

    // Proses
    var busy by mutableStateOf(false)
    var hasBackup by mutableStateOf(false)
    var backupInfo by mutableStateOf<List<String>>(emptyList())
    var logs by mutableStateOf<List<String>>(emptyList())
    var testing by mutableStateOf(false)
    var netText by mutableStateOf<String?>(null)

    private val onBinder = Shizuku.OnBinderReceivedListener { refreshShizuku() }
    private val onDead = Shizuku.OnBinderDeadListener { refreshShizuku() }
    private val onPerm = Shizuku.OnRequestPermissionResultListener { _, grant ->
        permDenied = grant != PackageManager.PERMISSION_GRANTED
        refreshShizuku()
    }

    init {
        try {
            Shizuku.addBinderReceivedListenerSticky(onBinder)
            Shizuku.addBinderDeadListener(onDead)
            Shizuku.addRequestPermissionResultListener(onPerm)
        } catch (_: Throwable) {
            // Aplikasi tetap terbuka walau Shizuku bermasalah; statusnya akan terbaca "belum aktif".
        }
        refreshShizuku()
        refreshInfo()
        loadGames()
    }

    override fun onCleared() {
        try {
            Shizuku.removeBinderReceivedListener(onBinder)
            Shizuku.removeBinderDeadListener(onDead)
            Shizuku.removeRequestPermissionResultListener(onPerm)
        } catch (_: Throwable) {
        }
    }

    private fun savePrefs() {
        ui.edit()
            .putString("sel", selected?.pkg)
            .putBoolean("lock120", lock120)
            .putBoolean("touch", touch)
            .putBoolean("dnd", dnd)
            .putBoolean("kill", killCache)
            .apply()
    }

    fun select(g: Game) {
        selected = g
        savePrefs()
    }

    @Suppress("DEPRECATION")
    fun refreshShizuku() {
        val installed = try {
            app.packageManager.getPackageInfo(SHIZUKU_PKG, 0)
            true
        } catch (_: Exception) {
            false
        }
        shizuku = when {
            !Shell.binderAlive() -> if (installed) ShizukuState.NOT_RUNNING else ShizukuState.NOT_INSTALLED
            !Shell.hasPermission() -> ShizukuState.NEED_PERMISSION
            else -> ShizukuState.READY
        }
        if (shizuku == ShizukuState.READY) permDenied = false
        syncBackup()
    }

    private fun syncBackup() {
        hasBackup = booster.hasBackup()
        backupInfo = booster.backupSummary()
    }

    fun requestPermission() {
        try {
            Shizuku.requestPermission(1001)
        } catch (_: Throwable) {
            refreshShizuku()
        }
    }

    fun openShizuku() {
        try {
            app.packageManager.getLaunchIntentForPackage(SHIZUKU_PKG)?.let {
                it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                app.startActivity(it)
            }
        } catch (_: Throwable) {
        }
    }

    @Suppress("DEPRECATION")
    fun refreshInfo() {
        try {
            val b = app.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            tempC = (b?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10.0
            battery = b?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1

            val mi = ActivityManager.MemoryInfo()
            (app.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi)
            ramMb = mi.availMem / (1024 * 1024)

            val wm = app.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val wi = wm.connectionInfo
            val freq = wi?.frequency ?: -1
            val rssi = wi?.rssi ?: -127
            if (freq <= 0) {
                wifiText = "Tidak tersambung Wi-Fi"
                wifiWarn = null
            } else {
                val band = when {
                    freq < 3000 -> "2.4 GHz"
                    freq < 5900 -> "5 GHz"
                    else -> "6 GHz"
                }
                wifiText = "$band, sinyal $rssi dBm"
                wifiWarn = if (freq < 3000) "Kamu di 2.4 GHz. Pindah ke 5 GHz bila tersedia, biasanya jauh lebih stabil." else null
            }
        } catch (_: Throwable) {
            wifiText = "Info tidak terbaca"
        }
    }

    @Suppress("DEPRECATION")
    private fun loadGames() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val pm = app.packageManager
                val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                val list = pm.queryIntentActivities(intent, 0)
                    .map { Game(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
                    .filter { it.pkg != app.packageName }
                    .distinctBy { it.pkg }
                    .sortedWith(compareBy<Game>({ Games.priority(it) }, { it.label.lowercase() }))
                games = list
                if (selected == null) {
                    selected = list.firstOrNull { it.pkg == savedPkg } ?: list.firstOrNull()
                }
            } catch (_: Throwable) {
                games = emptyList()
            }
        }
    }

    fun boost() {
        val g = selected ?: return
        if (busy || shizuku != ShizukuState.READY) return
        busy = true
        savePrefs()
        logs = listOf("Menyiapkan booster untuk ${g.label}...")
        val opts = Booster.Options(lock120, touch, dnd, killCache)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                booster.boost(g.pkg, opts) { line -> logs = logs + line }
                if (booster.launch(g.pkg)) {
                    logs = logs + "[OK] Membuka ${g.label}"
                } else {
                    // Cara cadangan: buka dari aplikasi ini (hanya jalan bila aplikasi masih di depan).
                    val intent = app.packageManager.getLaunchIntentForPackage(g.pkg)
                    if (intent != null) {
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        app.startActivity(intent)
                        logs = logs + "[OK] Membuka ${g.label} (cara cadangan)"
                    } else {
                        logs = logs + "[GAGAL] ${g.label} tidak bisa dibuka"
                    }
                }
            } catch (t: Throwable) {
                logs = logs + "[GAGAL] Terjadi kesalahan: ${t.message ?: t.javaClass.simpleName}"
            } finally {
                syncBackup()
                busy = false
                refreshInfo()
            }
        }
    }

    fun restore() {
        if (busy || shizuku != ShizukuState.READY) return
        busy = true
        logs = listOf("Memulihkan setelan...")
        viewModelScope.launch(Dispatchers.IO) {
            try {
                booster.restore { line -> logs = logs + line }
                logs = logs + if (booster.hasBackup()) {
                    "Sebagian setelan belum pulih. Tekan 'Pulihkan setelan' lagi."
                } else {
                    "Pemulihan selesai."
                }
            } catch (t: Throwable) {
                logs = logs + "[GAGAL] Terjadi kesalahan: ${t.message ?: t.javaClass.simpleName}"
            } finally {
                syncBackup()
                busy = false
            }
        }
    }

    fun runNetTest() {
        if (testing) return
        testing = true
        netText = "Menguji (sekitar 12 detik)..."
        viewModelScope.launch {
            try {
                val (host, r) = pingWithFallback()
                netText = if (r.received == 0) {
                    "Gagal: tidak ada balasan dari server uji. Cek koneksi internet."
                } else {
                    val verdict = if (r.lossPercent == 0 && r.jitter < 15.0) "Stabil" else "Kurang stabil"
                    String.format(
                        Locale.US,
                        "%s\nPing rata-rata %.1f ms (min %.1f, maks %.1f)\nJitter %.1f ms, packet loss %d%%\n(diukur ke %s, bukan server game)",
                        verdict, r.avg, r.min, r.max, r.jitter, r.lossPercent, host
                    )
                }
            } catch (t: Throwable) {
                netText = "Gagal menguji: ${t.message ?: t.javaClass.simpleName}"
            } finally {
                testing = false
            }
        }
    }
}
