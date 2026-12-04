# Game Booster (Shizuku, tanpa root)

Aplikasi pendamping untuk Free Fire dan game lain di Samsung S21 FE (Android 12+).
Fitur: Game Mode Performance, Jangan Ganggu, bebas Doze, refresh rate 120 Hz,
sensitivitas sentuh Samsung, bersihkan cache, tes ping/jitter/loss, dan pemulihan setelan.

STATUS: kode ini belum pernah dikompilasi atau diuji. Build pertama bisa menampilkan
error kompilasi kecil. Kalau itu terjadi, salin log error dari GitHub Actions dan
minta perbaikan.

## 1. Pasang Shizuku (sekali saja)
1. Pasang Shizuku dari https://shizuku.rikka.app/download/
2. Buka Shizuku > "Start via Wireless debugging" > ikuti petunjuknya (HP harus tersambung Wi-Fi).
3. Tanpa root, langkah ini perlu diulang setiap HP restart.

## 2. Bangun APK lewat GitHub Actions (tanpa komputer)
1. Buat akun GitHub, lalu buat repository kosong (misal: gamebooster).
2. Buat Personal Access Token: GitHub > Settings > Developer settings >
   Personal access tokens > Tokens (classic) > centang "repo".
3. Di Termux:

       pkg install git unzip
       unzip GameBoosterApp.zip
       cd GameBoosterApp
       git config --global user.name "namamu"
       git config --global user.email "emailmu@contoh.com"
       git init -b main
       git add .
       git commit -m "first commit"
       git remote add origin https://github.com/USERNAME/gamebooster.git
       git push -u origin main

   Saat diminta password, tempel token (bukan password akun).
4. Buka repository di GitHub > tab Actions > tunggu "Build APK" selesai (3-6 menit).
5. Buka run yang berhasil > bagian Artifacts > unduh "GameBooster-debug-apk",
   ekstrak, lalu pasang app-debug.apk.

Alternatif: buka folder ini di Android Studio di komputer, lalu Build > Build APK(s).

## 3. Cara pakai
1. Pastikan Shizuku aktif, buka Game Booster, tekan "Beri izin".
2. Pilih game (Free Fire dan Free Fire MAX otomatis di urutan teratas).
3. Tekan "BOOST & MAIN".
4. Setelah selesai main, buka lagi aplikasi dan tekan "Pulihkan setelan".

## Versi 1.1
Game yang didukung (otomatis di urutan teratas): Free Fire, Free Fire MAX,
Mobile Legends, PUBG Mobile, PUBG Mobile Flash, PUBG Mobile Lite.
Game lain tetap bisa dipilih dari daftar.

Catatan PUBG Mobile Flash: sumber yang saya temukan menyebut dua nama paket
(com.tencent.igfit dan com.tencent.pubgmobilelight), jadi keduanya didaftarkan.
Aplikasi juga menaikkan game yang namanya mengandung "pubg". Kalau Flash-mu tidak
muncul di urutan atas, cari namanya di daftar game, atau cek paketnya lewat Termux:
    bash gamebooster.sh list pubg

Perbaikan dan ketangguhan:
- Perintah shell punya batas waktu, jadi aplikasi tidak menggantung bila Shizuku mati.
- Tombol tidak lagi bisa macet "Memproses..." bila terjadi error.
- Tiap setelan dibaca ulang setelah ditulis; hasil yang tidak diterima sistem
  ditandai [TIDAK BERPENGARUH], bukan dilaporkan sukses.
- Game dibuka lewat shell, jadi tidak diblokir Android walau aplikasi sudah di belakang.
- Pilihan game dan opsi diingat antar sesi.
- Banner "Booster masih aktif" dan daftar nilai asli untuk pemulihan manual.
- Petunjuk bila izin Shizuku ditolak; tes jaringan mencoba beberapa server.
- Ikon aplikasi, dan kunci tanda tangan tetap (app/debug.keystore).

PENTING saat memperbarui dari versi 1.0: karena kunci tanda tangan berubah, versi 1.0
harus dihapus dulu. Tekan "Pulihkan setelan" SEBELUM menghapus, lalu beri izin Shizuku
lagi di versi baru. Mulai versi 1.1, pembaruan berikutnya bisa dipasang menimpa.

## Versi 1.2
Kartu Game kini menampilkan game yang terdeteksi sebagai tombol, daftar game yang
belum terpasang, kolom cari untuk semua aplikasi, dan kolom nama paket manual
(untuk game yang tidak terdeteksi otomatis). Aplikasi hanya bisa membuka game yang
benar-benar terpasang di HP.

Crosshair (v1.2): overlay titik bidik di tengah layar untuk game tembak. Gaya titik,
plus, atau cincin; ukuran, warna, transparansi, dan geser vertikal bisa diatur.
Butuh izin "Tampil di atas aplikasi lain" (bisa diberikan lewat Shizuku). Overlay
tidak bisa disentuh, jadi sentuhan tetap sampai ke game. Jendela overlay dibatasi
opasitas 0.8 karena Android 12+ memblokir sentuhan yang menembus overlay lebih pekat.
PERINGATAN: sebagian game melarang overlay pihak ketiga. Risiko ditanggung pengguna.
