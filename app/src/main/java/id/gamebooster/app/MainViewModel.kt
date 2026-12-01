package id.gamebooster.app

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.wifi.WifiManager
import android.os.BatteryManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.util.Locale

enum class ShizukuState { NOT_INSTALLED, NOT_RUNNING, NEED_PERMISSION, READY }

data class Game(val label: String, val pkg: String)

private const val SHIZUKU_PKG = "moe.shizuku.privileged.api"
private val PINNED = listOf("com.dts.freefireth", "com.dts.freefiremax")

class MainViewModel(private val app: Application) : AndroidViewModel(app) {

    private val booster = Booster(app.getSharedPreferences("booster", Context.MODE_PRIVATE))

    // Status
    var shizuku by mutableStateOf(ShizukuState.NOT_RUNNING)
    var tempC by mutableStateOf(0.0)
    var battery by mutableStateOf(-1)
    var ramMb by mutableStateOf(0L)
    var wifiText by mutableStateOf("-")
    var wifiWarn by mutableStateOf<String?>(null)

    // Pilihan
    var games by mutableStateOf<List<Game>>(emptyList())
    var selected by mutableStateOf<Game?>(null)
    var lock120 by mutableStateOf(false)
    var touch by mutableStateOf(true)
    var dnd by mutableStateOf(true)
    var killCache by mutableStateOf(true)

    // Proses
    var busy by mutableStateOf(false)
    var hasBackup by mutableStateOf(false)
    var logs by mutableStateOf<List<String>>(emptyList())
    var testing by mutableStateOf(false)
    var netText by mutableStateOf<String?>(null)

    private val onBinder = Shizuku.OnBinderReceivedListener { refreshShizuku() }
    private val onDead = Shizuku.OnBinderDeadListener { refreshShizuku() }
    private val onPerm = Shizuku.OnRequestPermissionResultListener { _, _ -> refreshShizuku() }

    init {
        Shizuku.addBinderReceivedListenerSticky(onBinder)
        Shizuku.addBinderDeadListener(onDead)
        Shizuku.addRequestPermissionResultListener(onPerm)
        refreshShizuku()
        refreshInfo()
        loadGames()
    }

    override fun onCleared() {
        Shizuku.removeBinderReceivedListener(onBinder)
        Shizuku.removeBinderDeadListener(onDead)
        Shizuku.removeRequestPermissionResultListener(onPerm)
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
        hasBackup = booster.hasBackup()
    }

    fun requestPermission() {
        try {
            Shizuku.requestPermission(1001)
        } catch (_: Throwable) {
            refreshShizuku()
        }
    }

    fun openShizuku() {
        app.packageManager.getLaunchIntentForPackage(SHIZUKU_PKG)?.let {
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            app.startActivity(it)
        }
    }

    @Suppress("DEPRECATION")
    fun refreshInfo() {
        val b = app.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        tempC = (b?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10.0
        battery = b?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1

        val mi = ActivityManager.MemoryInfo()
        (app.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi)
        ramMb = mi.availMem / (1024 * 1024)

        val wm = app.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val wi = try {
            wm.connectionInfo
        } catch (_: Throwable) {
            null
        }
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
    }

    @Suppress("DEPRECATION")
    private fun loadGames() {
        viewModelScope.launch(Dispatchers.IO) {
            val pm = app.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val list = pm.queryIntentActivities(intent, 0)
                .map { Game(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
                .filter { it.pkg != app.packageName }
                .distinctBy { it.pkg }
                .sortedBy { it.label.lowercase() }
                .sortedBy { if (it.pkg in PINNED) 0 else 1 }
            withContext(Dispatchers.Main) {
                games = list
                if (selected == null) selected = list.firstOrNull()
            }
        }
    }

    fun boost() {
        val g = selected ?: return
        if (busy || shizuku != ShizukuState.READY) return
        busy = true
        logs = listOf("Menyiapkan booster untuk ${g.label}...")
        val opts = Booster.Options(lock120, touch, dnd, killCache)
        viewModelScope.launch(Dispatchers.IO) {
            booster.boost(g.pkg, opts) { line -> logs = logs + line }
            withContext(Dispatchers.Main) {
                hasBackup = booster.hasBackup()
                val launch = app.packageManager.getLaunchIntentForPackage(g.pkg)
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    app.startActivity(launch)
                    logs = logs + "Membuka ${g.label}..."
                } else {
                    logs = logs + "[GAGAL] ${g.label} tidak bisa dibuka"
                }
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
            booster.restore { line -> logs = logs + line }
            withContext(Dispatchers.Main) {
                hasBackup = booster.hasBackup()
                busy = false
            }
        }
    }

    fun runNetTest() {
        if (testing) return
        testing = true
        netText = "Menguji (sekitar 12 detik)..."
        viewModelScope.launch {
            val r = tcpPing()
            netText = if (r.received == 0) {
                "Gagal: tidak ada balasan. Cek koneksi internet."
            } else {
                val verdict = if (r.lossPercent == 0 && r.jitter < 15.0) "Stabil" else "Kurang stabil"
                String.format(
                    Locale.US,
                    "%s\nPing rata-rata %.1f ms (min %.1f, maks %.1f)\nJitter %.1f ms, packet loss %d%%\n(diukur ke Cloudflare, bukan server game)",
                    verdict, r.avg, r.min, r.max, r.jitter, r.lossPercent
                )
            }
            testing = false
        }
    }
}
