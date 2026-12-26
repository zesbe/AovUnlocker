package com.zesbe.aovunlock

import java.io.File
import kotlin.system.exitProcess

/**
 * Berjalan di bawah user service Shizuku = shell (uid 2000),
 * sehingga bisa menulis ke /storage/emulated/0/Android/data/<pkg>/...
 */
class UserService : IUserService.Stub() {

    override fun destroy() {
        exitProcess(0)
    }

    override fun findLatestVersion(basePath: String): String? {
        return try {
            val base = File(basePath)
            if (!base.isDirectory) return null
            val regex = Regex("""\d+\.\d+\.\d+.*""")
            base.listFiles()
                ?.filter { it.isDirectory && it.name.matches(regex) }
                ?.maxByOrNull { it.name }
                ?.name
        } catch (e: Exception) {
            null
        }
    }

    override fun saveFile(path: String, content: ByteArray): String {
        return try {
            val f = File(path)
            f.parentFile?.let { if (!it.exists()) it.mkdirs() }
            if (f.parentFile != null && !f.parentFile!!.canWrite()) {
                return "ERR: no write permission to ${f.parentFile}"
            }
            f.writeBytes(content)
            "OK"
        } catch (e: Exception) {
            "ERR: ${e.message}"
        }
    }

    override fun backupFile(srcPath: String, backupDir: String): String {
        return try {
            val src = File(srcPath)
            if (!src.exists()) return "SKIP"
            val dir = File(backupDir)
            if (!dir.exists()) dir.mkdirs()
            val dst = File(dir, src.name)
            // jangan timpa backup yang sudah ada — biarkan backup kondisi bersih tetap utuh
            if (dst.exists()) return "SKIP"
            src.copyTo(dst, overwrite = false)
            "OK"
        } catch (e: Exception) {
            "ERR: ${e.message}"
        }
    }

    override fun readFile(path: String): ByteArray {
        return File(path).readBytes()
    }
}
