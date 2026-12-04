package id.gamebooster.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Screen(vm)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refreshShizuku()
        vm.refreshInfo()
    }
}

@Composable
private fun CardBox(content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
private fun Screen(vm: MainViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Game Booster", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Pendamping untuk Free Fire dan game lain, lewat Shizuku tanpa root.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (vm.hasBackup) {
            CardBox {
                Text(
                    "Booster masih aktif",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.error
                )
                Text("Setelan sistem masih diubah. Tekan 'Pulihkan setelan' setelah selesai main.")
            }
        }

        ShizukuCard(vm)
        StatusCard(vm)
        GameCard(vm)
        OptionsCard(vm)

        Button(
            onClick = { vm.boost() },
            enabled = vm.shizuku == ShizukuState.READY && vm.selected != null && !vm.busy,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) { Text(if (vm.busy) "Memproses..." else "BOOST & MAIN") }

        OutlinedButton(
            onClick = { vm.restore() },
            enabled = vm.shizuku == ShizukuState.READY && vm.hasBackup && !vm.busy,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Pulihkan setelan") }

        if (vm.hasBackup && vm.backupInfo.isNotEmpty()) {
            CardBox {
                Text("Nilai asli yang tersimpan", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Jika Shizuku mati dan tombol Pulihkan tidak bisa dipakai, nilai ini bisa dikembalikan manual lewat ADB (null berarti dihapus).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    vm.backupInfo.joinToString("\n"),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp
                )
            }
        }

        NetCard(vm)

        if (vm.logs.isNotEmpty()) {
            CardBox {
                Text("Log", style = MaterialTheme.typography.titleMedium)
                Text(
                    vm.logs.joinToString("\n"),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp
                )
            }
        }

        Text(
            "Catatan: Shizuku tanpa root harus dimulai ulang lewat Debugging nirkabel setiap HP restart, " +
                "dan terputus bila Wi-Fi berganti. Pulihkan setelan saat Shizuku masih aktif.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ShizukuCard(vm: MainViewModel) {
    val ctx = LocalContext.current
    CardBox {
        Text("Shizuku", style = MaterialTheme.typography.titleMedium)
        when (vm.shizuku) {
            ShizukuState.NOT_INSTALLED -> {
                Text("Shizuku belum terpasang. Aplikasi ini memerlukannya untuk mengubah setelan sistem tanpa root.")
                Button(onClick = {
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/download/")))
                }) { Text("Unduh Shizuku") }
            }
            ShizukuState.NOT_RUNNING -> {
                Text("Shizuku terpasang tapi belum aktif. Buka Shizuku, lalu pilih mulai lewat Debugging nirkabel (HP harus tersambung Wi-Fi).")
                Button(onClick = { vm.openShizuku() }) { Text("Buka Shizuku") }
            }
            ShizukuState.NEED_PERMISSION -> {
                Text("Shizuku aktif. Beri izin agar aplikasi ini boleh memakainya.")
                if (vm.permDenied) {
                    Text(
                        "Izin ditolak. Buka Shizuku, masuk ke daftar aplikasi yang diizinkan, lalu aktifkan Game Booster.",
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Button(onClick = { vm.requestPermission() }) { Text("Beri izin") }
            }
            ShizukuState.READY -> Text("Siap. Shizuku aktif dan izin sudah diberikan.")
        }
    }
}

@Composable
private fun StatusCard(vm: MainViewModel) {
    CardBox {
        Text("Kondisi HP", style = MaterialTheme.typography.titleMedium)
        Text("Suhu baterai: ${"%.1f".format(vm.tempC)} °C   |   Baterai: ${vm.battery}%")
        Text("RAM tersedia: ${vm.ramMb} MB")
        Text("Wi-Fi: ${vm.wifiText}")
        if (vm.tempC >= 40.0) {
            Text(
                "Suhu sudah tinggi. Dinginkan dulu HP agar tidak throttle dan FPS tidak turun.",
                color = MaterialTheme.colorScheme.error
            )
        }
        vm.wifiWarn?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        OutlinedButton(onClick = { vm.refreshInfo() }) { Text("Segarkan") }
    }
}

@Composable
private fun GameCard(vm: MainViewModel) {
    CardBox {
        Text("Game", style = MaterialTheme.typography.titleMedium)
        var open by remember { mutableStateOf(false) }
        Box {
            OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
                Text(vm.selected?.label ?: "Pilih game")
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                vm.games.forEach { g ->
                    DropdownMenuItem(
                        text = { Text(g.label) },
                        onClick = {
                            vm.select(g)
                            open = false
                        }
                    )
                }
            }
        }
        Text(
            "Di dalam game, setel grafis ke Smooth dan FPS ke yang tertinggi.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        vm.selected?.let {
            Text(
                it.pkg,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun OptionRow(title: String, desc: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                desc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun OptionsCard(vm: MainViewModel) {
    CardBox {
        Text("Opsi", style = MaterialTheme.typography.titleMedium)
        OptionRow("Jangan Ganggu", "Bisukan notifikasi selama main", vm.dnd) { vm.dnd = it }
        OptionRow("Sensitivitas sentuh Samsung", "Mungkin tidak berefek di semua firmware", vm.touch) { vm.touch = it }
        OptionRow("Bersihkan proses cache", "Efeknya kecil, tapi tidak merugikan", vm.killCache) { vm.killCache = it }
        OptionRow("Kunci layar 120 Hz", "Lebih halus tapi lebih panas. Default adaptif biasanya cukup", vm.lock120) { vm.lock120 = it }
    }
}

@Composable
private fun NetCard(vm: MainViewModel) {
    CardBox {
        Text("Tes jaringan", style = MaterialTheme.typography.titleMedium)
        Button(onClick = { vm.runNetTest() }, enabled = !vm.testing) {
            Text(if (vm.testing) "Menguji..." else "Mulai tes")
        }
        vm.netText?.let { Text(it) }
    }
}
