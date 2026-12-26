# AOV 120 FPS Unlocker (Indonesia)

Aplikasi Android ringan untuk membuka opsi 120 FPS di **Arena of Valor Indonesia**
(`com.garena.game.kgid`) tanpa root, memakai **Shizuku**.

## Cara kerja

AoV memutuskan "boleh 120 fps atau tidak" lewat 5 berkas konfigurasi di folder
resource-nya (zstd + kamus khusus game). Aplikasi ini:

1. Menghitung string perangkat (`manufacturer + model`) lalu hex-encode.
2. Mengunduh patch yang dibuat khusus per device dari `dnturbo.io.vn`.
3. Memakai Shizuku user-service (shell uid 2000) untuk menulis ke
   `/storage/emulated/0/Android/data/com.garena.game.kgid/files/Resources/<versi>/`.
4. Membackup berkas asli ke `/sdcard/cccodroid/aov-backup/<versi>/`.

## Syarat

- Android 8+ (yang utama Android 11+ agar akses `Android/data` lancar).
- **Shizuku** aktif (Wireless Debugging / root).

## Pakai

1. Aktifkan Shizuku.
2. Buka aplikasi → izinkan Shizuku.
3. Ketuk **UNLOCK 120 FPS**.
4. Buka AoV → Settings → Display → pilih FPS tertinggi.

Restore: ketuk **RESTORE**.

## Build

```
./gradlew assembleDebug
```

APK di `app/build/outputs/apk/debug/app-debug.apk`.

## Peringatan

Melanggar ToS Garena, berisiko akun kena tindakan. Patch bergantung layanan
`dnturbo.io.vn`; bila server mati, ulangi saat tersedia.
