package com.ark.filemanager.vault

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.UUID

// ─── Vault File Model ──────────────────────────────────────────────────────────
data class VaultItem(
    val id           : String,
    val originalName : String,
    val size         : Long,
    val dateAdded    : Long,
    val encryptedFile: File
)

class VaultRepository(private val context: Context) {

    // ─── Directories & Files ──────────────────────────────────────────────────
    private val vaultDir: File
        get() = File(context.filesDir, "vault").also { if (!it.exists()) it.mkdirs() }

    private val metaFile: File
        get() = File(context.filesDir, "vault_meta.json")

    private val authPrefs: SharedPreferences
        get() = context.getSharedPreferences("ark_vault_auth", Context.MODE_PRIVATE)

    // ─── Auth State ───────────────────────────────────────────────────────────
    fun isVaultSetUp()       : Boolean = authPrefs.contains("pin_hash")
    fun isBiometricEnabled() : Boolean = authPrefs.getBoolean("biometric_enabled", false)

    fun setupPin(pin: String) {
        val salt = UUID.randomUUID().toString()
        authPrefs.edit()
            .putString("pin_salt", salt)
            .putString("pin_hash", hashPin(pin, salt))
            .apply()
    }

    /** Returns true only for the correct PIN; false for any wrong PIN (decoy). */
    fun verifyPin(pin: String): Boolean {
        val salt = authPrefs.getString("pin_salt", "") ?: return false
        val hash = authPrefs.getString("pin_hash", "") ?: return false
        return hashPin(pin, salt) == hash
    }

    fun enableBiometric()  = authPrefs.edit().putBoolean("biometric_enabled", true).apply()
    fun disableBiometric() = authPrefs.edit().putBoolean("biometric_enabled", false).apply()

    private fun hashPin(pin: String, salt: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest((salt + pin).toByteArray())
            .joinToString("") { "%02x".format(it) }

    // ─── Metadata ─────────────────────────────────────────────────────────────
    private fun readMeta(): MutableMap<String, VaultItem> {
        if (!metaFile.exists()) return mutableMapOf()
        return try {
            val json = JSONObject(metaFile.readText())
            val map  = mutableMapOf<String, VaultItem>()
            json.keys().forEach { id ->
                val obj = json.getJSONObject(id)
                map[id] = VaultItem(
                    id            = id,
                    originalName  = obj.getString("name"),
                    size          = obj.getLong("size"),
                    dateAdded     = obj.getLong("dateAdded"),
                    encryptedFile = File(vaultDir, "$id.ark")
                )
            }
            map
        } catch (_: Exception) { mutableMapOf() }
    }

    private fun writeMeta(meta: Map<String, VaultItem>) {
        val json = JSONObject()
        meta.forEach { (id, item) ->
            json.put(id, JSONObject().apply {
                put("name",      item.originalName)
                put("size",      item.size)
                put("dateAdded", item.dateAdded)
            })
        }
        metaFile.writeText(json.toString())
    }

    // ─── List ─────────────────────────────────────────────────────────────────
    fun listFiles(): List<VaultItem> =
        readMeta().values.sortedByDescending { it.dateAdded }

    // ─── Import via File path (from internal BrowseScreen) ───────────────────
    fun importFromFile(file: com.ark.filemanager.data.model.FileItem): Boolean = try {
        val id      = UUID.randomUUID().toString()
        val encFile = File(vaultDir, "$id.ark")

        file.file.inputStream().use { input ->
            encFile.outputStream().use { output ->
                VaultCrypto.encrypt(input, output)
            }
        }

        val meta = readMeta()
        meta[id] = VaultItem(
            id            = id,
            originalName  = file.name,
            size          = file.size,
            dateAdded     = System.currentTimeMillis(),
            encryptedFile = encFile
        )
        writeMeta(meta)

        // Delete the original
        file.file.delete()
        true
    } catch (_: Exception) { false }

    // ─── Import via content URI (file picker) ─────────────────────────────────
    // Reads from URI stream → encrypts → writes to vault → deletes original
    fun importFromUri(uri: Uri): Boolean {
        return try {
            val fileName = resolveFileName(uri) ?: "file_${System.currentTimeMillis()}"
            val fileSize = resolveFileSize(uri) ?: 0L
            val id       = UUID.randomUUID().toString()
            val encFile  = File(vaultDir, "$id.ark")

            context.contentResolver.openInputStream(uri)?.use { input ->
                encFile.outputStream().use { output ->
                    VaultCrypto.encrypt(input, output)
                }
            } ?: return false

            // Persist metadata
            val meta = readMeta()
            meta[id] = VaultItem(
                id            = id,
                originalName  = fileName,
                size          = fileSize,
                dateAdded     = System.currentTimeMillis(),
                encryptedFile = encFile
            )
            writeMeta(meta)

            // Delete the original — try DocumentsContract first, then raw path
            tryDeleteOriginal(uri)
            true
        } catch (_: Exception) { false }
    }

    private fun tryDeleteOriginal(uri: Uri) {
        try {
            DocumentsContract.deleteDocument(context.contentResolver, uri)
            return
        } catch (_: Exception) {}
        try {
            val path = resolveRealPath(uri) ?: return
            File(path).delete()
        } catch (_: Exception) {}
    }

    // ─── Export ───────────────────────────────────────────────────────────────
    // Decrypts vault file → writes to destinationDir → removes from vault
    fun exportFile(item: VaultItem, destinationDir: File): Boolean {
        var partial: File? = null
        return try {
            destinationDir.mkdirs()
            val dest = availableFile(destinationDir, item.originalName)
            partial = dest
            item.encryptedFile.inputStream().use { input ->
                dest.outputStream().use { output ->
                    VaultCrypto.decrypt(input, output)
                }
            }
            partial = null
            item.encryptedFile.delete()
            val meta = readMeta()
            meta.remove(item.id)
            writeMeta(meta)
            true
        } catch (_: Exception) {
            partial?.delete()
            false
        }
    }

    private fun availableFile(directory: File, name: String): File {
        var candidate = File(directory, name)
        val dot = name.lastIndexOf('.')
        val stem = if (dot > 0) name.substring(0, dot) else name
        val suffix = if (dot > 0) name.substring(dot) else ""
        var index = 1
        while (candidate.exists()) {
            candidate = File(directory, "$stem ($index)$suffix")
            index++
        }
        return candidate
    }

    // ─── Delete ───────────────────────────────────────────────────────────────
    fun deleteFile(item: VaultItem): Boolean = try {
        item.encryptedFile.delete()
        val meta = readMeta()
        meta.remove(item.id)
        writeMeta(meta)
        true
    } catch (_: Exception) { false }

    // ─── URI Helpers ──────────────────────────────────────────────────────────
    private fun resolveFileName(uri: Uri): String? = try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    } catch (_: Exception) { null }

    private fun resolveFileSize(uri: Uri): Long? = try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use {
            if (it.moveToFirst()) it.getLong(0) else null
        }
    } catch (_: Exception) { null }

    private fun resolveRealPath(uri: Uri): String? = try {
        val col = android.provider.MediaStore.Files.FileColumns.DATA
        context.contentResolver.query(uri, arrayOf(col), null, null, null)?.use {
            if (it.moveToFirst()) {
                val idx = it.getColumnIndex(col)
                if (idx >= 0) it.getString(idx) else null
            } else null
        }
    } catch (_: Exception) { null }
}