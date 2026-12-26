package com.zesbe.aovunlock

import android.content.ComponentName
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import rikka.shizuku.Shizuku
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

class MainActivity : AppCompatActivity() {

    private val PKG = "com.garena.game.kgid"
    private val BASE = "/storage/emulated/0/Android/data/$PKG/files/Resources"

    // 5 berkas yang harus dipatch (path relatif terhadap folder versi)
    private val FILES = listOf(
        "Databin/Client/Text/60FPSWhiteList.bytes",
        "Databin/Client/Text/VeryHighFrameModeBlackList.bytes",
        "Databin/Client/Text/RenderQualityList.bytes",
        "Databin/Client/Text/LowReslutionDeviceList.bytes",
        "Databin/Client/Global/DeviceRecommendConfig.bytes"
    )

    private var userService: IUserService? = null
    private var gameVersion: String? = null
    private val SHIZUKU_CODE = 1000

    private lateinit var txtShizuku: TextView
    private lateinit var txtGame: TextView
    private lateinit var txtLog: TextView
    private lateinit var btnUnlock: Button
    private lateinit var btnRestore: Button

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            userService = IUserService.Stub.asInterface(binder)
            runOnUiThread {
                addLog("Shizuku service tersambung.")
                refreshGameVersion()
            }
        }
        override fun onServiceDisconnected(name: ComponentName?) {
            userService = null
        }
    }

    private val userServiceArgs by lazy {
        Shizuku.UserServiceArgs(
            ComponentName(packageName, UserService::class.java.name)
        ).processNameSuffix("aov_unlock").debuggable(BuildConfig.DEBUG).daemon(false)
    }

    private val permissionListener =
        Shizuku.OnRequestPermissionResultListener { code, grantResult ->
            if (code == SHIZUKU_CODE && grantResult == PackageManager.PERMISSION_GRANTED) {
                bindService()
            }
            updateShizukuUI()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        txtShizuku = findViewById(R.id.txtShizuku)
        txtGame = findViewById(R.id.txtGame)
        txtLog = findViewById(R.id.txtLog)
        btnUnlock = findViewById(R.id.btnUnlock)
        btnRestore = findViewById(R.id.btnRestore)

        btnUnlock.setOnClickListener { onUnlock() }
        btnRestore.setOnClickListener { onRestore() }

        Shizuku.addRequestPermissionResultListener(permissionListener)
        updateShizukuUI()
        if (Shizuku.pingBinder() &&
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        ) bindService()
    }

    private fun updateShizukuUI() {
        when {
            !Shizuku.pingBinder() -> {
                txtShizuku.text = "● Shizuku tidak aktif"
                txtShizuku.setTextColor(0xFFEF4444.toInt())
                btnUnlock.isEnabled = false
            }
            Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED -> {
                txtShizuku.text = "● Ketuk UNLOCK untuk izin Shizuku"
                txtShizuku.setTextColor(0xFFF59E0B.toInt())
                btnUnlock.isEnabled = true
            }
            else -> {
                txtShizuku.text = "● Shizuku siap"
                txtShizuku.setTextColor(0xFF22C55E.toInt())
                btnUnlock.isEnabled = true
            }
        }
    }

    private fun bindService() {
        try { Shizuku.bindUserService(userServiceArgs, connection) }
        catch (e: Exception) { addLog("bind gagal: ${e.message}") }
    }

    private fun refreshGameVersion() {
        try {
            gameVersion = userService?.findLatestVersion(BASE)
            if (gameVersion != null) {
                txtGame.text = "AoV terdeteksi: versi $gameVersion"
                txtGame.setTextColor(0xFF22C55E.toInt())
            } else {
                txtGame.text = "AoV tidak terdeteksi (belum install / belum pernah main)"
                txtGame.setTextColor(0xFFF59E0B.toInt())
            }
        } catch (e: Exception) {
            txtGame.text = "Gagal deteksi AoV"
        }
    }

    private fun onUnlock() {
        if (!Shizuku.pingBinder()) { addLog("Shizuku belum jalan."); return }
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            Shizuku.requestPermission(SHIZUKU_CODE)
            return
        }
        if (userService == null) { bindService(); addLog("Menyambungkan service…"); return }
        btnUnlock.isEnabled = false
        Thread { doUnlock() }.start()
    }

    private fun doUnlock() {
        try {
            val hex = deviceHex()
            log("Perangkat: ${Build.MANUFACTURER} ${Build.MODEL}")

            log("Mengunduh patch…")
            val zipBytes = download("https://dnturbo.io.vn/dnturbo/aov/tool/ModFPS.php?DEVICE=$hex&LIMIT=16")
            log("Patch ${zipBytes.size} byte, mengekstrak…")
            val extracted = unzip(zipBytes)

            val ver = userService!!.findLatestVersion(BASE)
            if (ver == null) { log("Folder versi tidak ditemukan!"); return }
            gameVersion = ver
            val dest = "$BASE/$ver"
            val backupDir = "/sdcard/cccodroid/aov-backup/$ver"

            var ok = 0
            for (rel in FILES) {
                val name = rel.substringAfterLast('/')
                val bytes = extracted[name] ?: continue
                val b = userService!!.backupFile("$dest/$rel", backupDir)
                val r = userService!!.saveFile("$dest/$rel", bytes)
                if (r == "OK") { ok++; log("  ✓ $name") } else { log("  ✗ $name: $r") }
            }
            log("Selesai: $ok/${FILES.size} berkas terpasang.")
            log("Buka AoV → Settings → Display → pilih FPS tertinggi.")
        } catch (e: Exception) {
            log("Gagal: ${e.message}")
        } finally {
            runOnUiThread { btnUnlock.isEnabled = true }
        }
    }

    private fun onRestore() {
        if (userService == null) { addLog("Service belum siap."); return }
        btnRestore.isEnabled = false
        Thread {
            try {
                val ver = userService!!.findLatestVersion(BASE) ?: return@Thread
                val dest = "$BASE/$ver"
                val backupDir = "/sdcard/cccodroid/aov-backup/$ver"
                var ok = 0
                var skip = 0
                for (rel in FILES) {
                    val name = rel.substringAfterLast('/')
                    val r = try {
                        val bytes = userService!!.readFile("$backupDir/$name")
                        userService!!.saveFile("$dest/$rel", bytes)
                    } catch (e: Exception) {
                        "ERR: ${e.message}"
                    }
                    if (r == "OK") { ok++; log("  ↺ $name") }
                    else if (r.startsWith("ERR")) { log("  ✗ $name: $r") }
                    else { log("  ? $name: $r"); skip++ }
                }
                log("Restore: $ok dipulihkan, $skip tanpa backup.")
            } catch (e: Exception) {
                log("Restore gagal: ${e.message}")
            } finally {
                runOnUiThread { btnRestore.isEnabled = true }
            }
        }.start()
    }

    private fun deviceHex(): String {
        val s = "${Build.MANUFACTURER} ${Build.MODEL}"
        val sb = StringBuilder()
        for (b in s.toByteArray(Charsets.UTF_8)) sb.append(String.format("%02x", b))
        return sb.toString()
    }

    private fun download(url: String): ByteArray {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.instanceFollowRedirects = true
        conn.connectTimeout = 30000
        conn.readTimeout = 60000
        conn.setRequestProperty("User-Agent", "Mozilla/5.0")
        conn.inputStream.use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(8192)
            var n: Int
            while (input.read(buf).also { n = it } != -1) out.write(buf, 0, n)
            return out.toByteArray()
        }
    }

    private fun unzip(zip: ByteArray): Map<String, ByteArray> {
        val map = HashMap<String, ByteArray>()
        ZipInputStream(zip.inputStream()).use { z ->
            var e = z.nextEntry
            while (e != null) {
                if (!e.isDirectory) {
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    var n: Int
                    while (z.read(buf).also { n = it } != -1) out.write(buf, 0, n)
                    map[e.name.substringAfterLast('/')] = out.toByteArray()
                }
                e = z.nextEntry
            }
        }
        return map
    }

    private fun log(msg: String) = runOnUiThread { addLog(msg) }
    private fun addLog(msg: String) {
        txtLog.append(msg + "\n")
        val s = txtLog.layout
        if (s != null) txtLog.scrollTo(0, s.getLineTop(txtLog.lineCount) - txtLog.height)
    }

    override fun onDestroy() {
        super.onDestroy()
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        try { Shizuku.unbindUserService(userServiceArgs, connection, true) } catch (_: Exception) {}
    }
}
