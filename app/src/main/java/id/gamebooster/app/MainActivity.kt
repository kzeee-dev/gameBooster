package id.gamebooster.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Slider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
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
import androidx.compose.material3.OutlinedTextField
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
        vm.refreshOverlay()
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
        CrosshairCard(vm)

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

        if (vm.installedKnown.isNotEmpty()) {
            Text(
                "Game terdeteksi di HP ini",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            vm.installedKnown.forEach { g ->
                if (vm.selected?.pkg == g.pkg) {
                    Button(onClick = { vm.select(g) }, modifier = Modifier.fillMaxWidth()) { Text(g.label) }
                } else {
                    OutlinedButton(onClick = { vm.select(g) }, modifier = Modifier.fillMaxWidth()) { Text(g.label) }
                }
            }
        }
        if (vm.missingKnown.isNotEmpty()) {
            Text(
                "Belum terpasang di HP ini: " + vm.missingKnown.joinToString(", "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Text(
            "Game lain",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = vm.query,
            onValueChange = { vm.query = it },
            label = { Text("Cari aplikasi") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        var open by remember { mutableStateOf(false) }
        Box {
            OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
                Text(vm.selected?.label ?: "Pilih dari daftar")
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                val q = vm.query.trim()
                vm.games
                    .filter { q.isEmpty() || it.label.contains(q, ignoreCase = true) || it.pkg.contains(q, ignoreCase = true) }
                    .take(60)
                    .forEach { g ->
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
            "Atau ketik nama paket",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = vm.customPkg,
            onValueChange = {
                vm.customPkg = it
                vm.customError = null
            },
            label = { Text("Contoh: com.mobile.legends") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedButton(onClick = { vm.useCustomPackage() }) { Text("Pakai paket ini") }
        vm.customError?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        Text(
            "Di dalam game, setel grafis ke Smooth dan FPS ke yang tertinggi.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        vm.selected?.let {
            Text(
                "Dipilih: ${it.label} (${it.pkg})",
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

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    onDone: () -> Unit
) {
    Column {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            onValueChangeFinished = onDone
        )
    }
}

@Composable
private fun CrosshairCard(vm: MainViewModel) {
    val ctx = LocalContext.current
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        vm.startCrosshair()
    }
    CardBox {
        Text("Crosshair (titik bidik)", style = MaterialTheme.typography.titleMedium)
        Text(
            "Titik di tengah layar agar pusat bidikan mudah terlihat. Sentuhan tetap tembus ke game.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .background(Color(0xFF2B2B2B)),
            contentAlignment = Alignment.Center
        ) {
            AndroidView(
                factory = { CrosshairView(it) },
                update = { it.setConfig(vm.cross) },
                modifier = Modifier
                    .size(96.dp)
                    .offset(y = vm.cross.offsetYdp.dp)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("Titik", "Plus", "Cincin").forEachIndexed { i, label ->
                if (vm.cross.style == i) {
                    Button(
                        onClick = { vm.setCross(vm.cross.copy(style = i)) },
                        modifier = Modifier.weight(1f)
                    ) { Text(label) }
                } else {
                    OutlinedButton(
                        onClick = { vm.setCross(vm.cross.copy(style = i)) },
                        modifier = Modifier.weight(1f)
                    ) { Text(label) }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CROSSHAIR_COLORS.forEach { c ->
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(Color(c), CircleShape)
                        .border(if (vm.cross.color == c) 3.dp else 1.dp, Color.White, CircleShape)
                        .clickable { vm.setCross(vm.cross.copy(color = c)) }
                )
            }
        }

        LabeledSlider(
            "Ukuran: ${vm.cross.sizeDp.toInt()} dp",
            vm.cross.sizeDp, 4f..40f,
            { vm.setCross(vm.cross.copy(sizeDp = it), false) }
        ) { vm.commitCross() }

        LabeledSlider(
            "Transparansi: ${(vm.cross.opacity * 100).toInt()}%",
            vm.cross.opacity, 0.3f..1f,
            { vm.setCross(vm.cross.copy(opacity = it), false) }
        ) { vm.commitCross() }

        LabeledSlider(
            "Geser vertikal: ${vm.cross.offsetYdp.toInt()} dp",
            vm.cross.offsetYdp, -40f..40f,
            { vm.setCross(vm.cross.copy(offsetYdp = it), false) }
        ) { vm.commitCross() }

        if (!vm.overlayOk) {
            Text(
                "Izin 'Tampil di atas aplikasi lain' belum diberikan.",
                color = MaterialTheme.colorScheme.error
            )
            Button(onClick = {
                ctx.startActivity(
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + ctx.packageName))
                )
            }) { Text("Buka pengaturan izin") }
            if (vm.shizuku == ShizukuState.READY) {
                OutlinedButton(onClick = { vm.grantOverlayViaShizuku() }) { Text("Beri izin lewat Shizuku") }
            }
        } else {
            Button(
                onClick = {
                    if (vm.crossOn) {
                        vm.stopCrosshair()
                    } else if (Build.VERSION.SDK_INT >= 33 &&
                        ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        vm.startCrosshair()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (vm.crossOn) "Matikan crosshair" else "Nyalakan crosshair") }
        }

        OptionRow(
            "Nyalakan saat BOOST",
            "Muncul otomatis saat BOOST & MAIN, hilang saat Pulihkan setelan",
            vm.crossAuto
        ) { vm.toggleCrossAuto(it) }

        vm.crossMsg?.let { Text(it) }

        Text(
            "Peringatan: sebagian game melarang overlay pihak ketiga, dan akunmu bisa terkena tindakan " +
                "jika terdeteksi. Pakai dengan risiko sendiri, dan jangan dipakai di turnamen.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
    }
}
