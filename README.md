# AOV 120 FPS Unlocker (Indonesia)

Aplikasi Android ringan untuk membuka opsi 120 FPS di **Arena of Valor Indonesia**
(`com.garena.game.kgid`) tanpa root, memakai **Shizuku**.

## File yang diubah

Semua path relatif terhadap folder versi resource game:

```
/storage/emulated/0/Android/data/com.garena.game.kgid/files/Resources/<versi>/
```

| # | File | Fungsi |
|---|---|---|
| 1 | `Databin/Client/Text/60FPSWhiteList.bytes` | Daftar perangkat yang diizinkan mode 60 FPS |
| 2 | `Databin/Client/Text/VeryHighFrameModeBlackList.bytes` | Daftar perangkat yang **dilarang** mode Very High — `vivo V2046` dicabut dari sini |
| 3 | `Databin/Client/Text/RenderQualityList.bytes` | Daftar kualitas render per perangkat |
| 4 | `Databin/Client/Text/LowReslutionDeviceList.bytes` | Daftar perangkat resolusi rendah |
| 5 | `Databin/Client/Global/DeviceRecommendConfig.bytes` | **Rekomendasi konfigurasi perangkat** (paling menentukan) |

Kelima berkas terkompresi **zstd dengan kamus khusus game** (magic `22 4a 00 ef`),
jadi tidak bisa diedit teks biasa. Patch diunduh dari layanan `dnturbo.io.vn`
yang membuat berkas valid khusus per device.

> Berkas `resourceverificationinfosetall.assetbundle` (bundle verifikasi) **tidak**
> diubah. Menimpanya justru memicu game memulihkan semua berkas.

## Cara kerja aplikasi

1. Menghitung string perangkat (`manufacturer + model`) lalu hex-encode.
2. Mengunduh patch khusus per device dari `dnturbo.io.vn`.
3. Memakai Shizuku user-service (shell uid 2000) untuk menulis 5 berkas di atas.
4. Membackup berkas asli ke `/sdcard/cccodroid/aov-backup/<versi>/`.

## Syarat

- Android 8+ (disarankan 11+ agar akses `Android/data` lancar).
- **Shizuku** aktif (Wireless Debugging / root).

> Tanpa Shizuku (atau root, atau ADB dari PC), aplikasi **tidak bisa** menulis ke
> `Android/data` karena scoped storage Android 11+.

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
