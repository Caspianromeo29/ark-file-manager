package com.ark.filemanager.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.ark.filemanager.data.model.FileItem
import com.ark.filemanager.data.model.FileType
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

object FileUtils {

    fun getMimeType(file: File): String {
        val ext = file.extension.lowercase()
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: when (file.extension.lowercase()) {
                "apk"  -> "application/vnd.android.package-archive"
                "json" -> "application/json"
                "md"   -> "text/markdown"
                "ts"   -> "video/mp2t"
                else   -> "application/octet-stream"
            }
    }

    fun getMimeTypeForType(fileType: FileType): String = when (fileType) {
        FileType.IMAGE    -> "image/*"
        FileType.VIDEO    -> "video/*"
        FileType.AUDIO    -> "audio/*"
        FileType.DOCUMENT -> "application/*"
        FileType.APK      -> "application/vnd.android.package-archive"
        FileType.ARCHIVE  -> "application/zip"
        else              -> "*/*"
    }

    // ─── Share ────────────────────────────────────────────────────────────────
    fun shareFile(context: Context, file: FileItem) {
        val uri = getFileUri(context, file.file) ?: return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = getMimeType(file.file)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${file.name}"))
    }

    fun shareFiles(context: Context, files: List<FileItem>) {
        if (files.isEmpty()) return
        if (files.size == 1) { shareFile(context, files.first()); return }
        val uris = ArrayList<Uri>()
        files.forEach { file -> getFileUri(context, file.file)?.let { uris.add(it) } }
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "*/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${files.size} files"))
    }

    // ─── Open File ────────────────────────────────────────────────────────────
    fun openFile(context: Context, file: FileItem) {
        val uri = getFileUri(context, file.file) ?: return
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, getMimeType(file.file))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            context.startActivity(Intent.createChooser(intent, "Open with"))
        }
    }

    // ─── Edit File (Bug 4 fix — proper write permission flags) ────────────────
    fun editFile(context: Context, file: FileItem) {
        val uri = getFileUri(context, file.file) ?: return
        val intent = Intent(Intent.ACTION_EDIT).apply {
            setDataAndType(uri, getMimeType(file.file))
            // Both read AND write flags required to avoid SecurityException
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            // Fallback to open if no edit handler found
            openFile(context, file)
        }
    }

    // ─── Install APK ──────────────────────────────────────────────────────────
    fun installApk(context: Context, file: FileItem) {
        val uri = getFileUri(context, file.file) ?: return
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    // ─── FileProvider URI ─────────────────────────────────────────────────────
    fun getFileUri(context: Context, file: File): Uri? {
        return try {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        } catch (e: Exception) { null }
    }

    // ─── Date Formatting ──────────────────────────────────────────────────────
    fun formatDate(timestamp: Long, pattern: String = "MMM d, yyyy"): String =
        SimpleDateFormat(pattern, Locale.getDefault()).format(Date(timestamp))

    fun formatDateTime(timestamp: Long): String {
        val now  = System.currentTimeMillis()
        val diff = now - timestamp
        return when {
            diff < 60_000L           -> "Just now"
            diff < 3_600_000L        -> "${diff / 60_000} min ago"
            diff < 86_400_000L       -> "${diff / 3_600_000}h ago"
            diff < 86_400_000L * 2   -> "Yesterday"
            diff < 86_400_000L * 7   -> formatDate(timestamp, "EEEE")
            else                     -> formatDate(timestamp)
        }
    }

    // ─── Path Utilities ───────────────────────────────────────────────────────
    fun getRelativePath(absolutePath: String): String =
        absolutePath.removePrefix("/storage/emulated/0").ifEmpty { "/" }

    fun isInternalStorage(path: String): Boolean =
        path.startsWith("/storage/emulated/0")

    fun getFileExtension(name: String): String =
        name.substringAfterLast(".", "")

    fun addNumberSuffix(name: String, existingNames: Set<String>): String {
        if (!existingNames.contains(name)) return name
        val dotIndex = name.lastIndexOf(".")
        val baseName = if (dotIndex >= 0) name.substring(0, dotIndex) else name
        val ext      = if (dotIndex >= 0) name.substring(dotIndex) else ""
        var counter  = 1
        while (true) {
            val candidate = "$baseName ($counter)$ext"
            if (!existingNames.contains(candidate)) return candidate
            counter++
        }
    }
}