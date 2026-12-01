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
