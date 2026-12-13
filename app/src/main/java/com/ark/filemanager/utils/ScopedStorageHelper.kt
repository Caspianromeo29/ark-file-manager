package com.ark.filemanager.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.documentfile.provider.DocumentFile
import java.io.File

object ScopedStorageHelper {

    private const val PREFS_NAME           = "ark_saf_prefs"
    private const val KEY_ANDROID_DATA_URI = "android_data_uri"
    private const val KEY_ANDROID_OBB_URI  = "android_obb_uri"

    // ─── Path Detection ───────────────────────────────────────────────────────
    fun isAndroidDataPath(path: String): Boolean =
        path.contains("/Android/data", ignoreCase = true)

    fun isAndroidObbPath(path: String): Boolean =
        path.contains("/Android/obb", ignoreCase = true)

    fun isRestrictedPath(path: String): Boolean =
        isAndroidDataPath(path) || isAndroidObbPath(path)

    // ─── Permission Check — only checks saved SAF URI ─────────────────────────
    // We do NOT use isExternalStorageManager() here because even when it returns
    // true, Android 16 still blocks File.listFiles() on Android/data.
    // The ONLY reliable way is SAF URI granted by the user via folder picker.
    fun hasAndroidDataAccess(context: Context): Boolean {
        return getAndroidDataUri(context) != null
    }

    fun hasAndroidObbAccess(context: Context): Boolean {
        return getAndroidObbUri(context) != null
    }

    fun hasAccessForPath(context: Context, path: String): Boolean = when {
        isAndroidDataPath(path) -> getAndroidDataUri(context) != null
        isAndroidObbPath(path)  -> getAndroidObbUri(context) != null
        else                    -> true
    }

    // ─── URI Storage ──────────────────────────────────────────────────────────
    fun getAndroidDataUri(context: Context): Uri? {
        val raw = prefs(context).getString(KEY_ANDROID_DATA_URI, null) ?: return null
        return Uri.parse(raw)
    }

    fun getAndroidObbUri(context: Context): Uri? {
        val raw = prefs(context).getString(KEY_ANDROID_OBB_URI, null) ?: return null
        return Uri.parse(raw)
    }

    fun saveAndroidDataUri(context: Context, uri: Uri) {
        persistUri(context, uri)
        prefs(context).edit().putString(KEY_ANDROID_DATA_URI, uri.toString()).apply()
    }

    fun saveAndroidObbUri(context: Context, uri: Uri) {
        persistUri(context, uri)
        prefs(context).edit().putString(KEY_ANDROID_OBB_URI, uri.toString()).apply()
    }

    private fun persistUri(context: Context, uri: Uri) {
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (_: Exception) {}
    }

    // ─── List files via SAF DocumentFile ──────────────────────────────────────
    fun listDocumentFiles(context: Context, path: String): List<DocumentFile> {
        return try {
            val doc = getDocumentFileForPath(context, path) ?: return emptyList()
            doc.listFiles()
                .filter { !it.name.orEmpty().startsWith(".") }
                .toList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    // ─── Navigate into subfolder from root SAF URI ────────────────────────────
    fun getDocumentFileForPath(context: Context, path: String): DocumentFile? {
        return try {
            val rootUri = if (isAndroidDataPath(path)) getAndroidDataUri(context)
            else getAndroidObbUri(context)
            rootUri ?: return null

            val rootDoc = DocumentFile.fromTreeUri(context, rootUri) ?: return null

            val storagePath = Environment.getExternalStorageDirectory().absolutePath
            val rootFolder  = if (isAndroidDataPath(path)) "Android/data" else "Android/obb"
            val afterRoot   = path
                .substringAfter("$storagePath/$rootFolder")
                .trim('/')

            // Path IS the root folder — return it directly
            if (afterRoot.isEmpty()) return rootDoc

            // Navigate into subfolders one level at a time
            var current: DocumentFile = rootDoc
            for (part in afterRoot.split("/").filter { it.isNotEmpty() }) {
                current = current.findFile(part) ?: return null
            }
            current
        } catch (_: Exception) {
            null
        }
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────
    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}