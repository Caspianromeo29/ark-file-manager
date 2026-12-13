package com.ark.filemanager.data.model

import java.io.File
import java.text.DecimalFormat
import kotlin.math.log10
import kotlin.math.pow

// ─── File Type Enum ────────────────────────────────────────────────────────────
enum class FileType {
    FOLDER, IMAGE, VIDEO, AUDIO, DOCUMENT, APK, ARCHIVE, OTHER;

    companion object {
        fun fromExtension(ext: String): FileType = when (ext.lowercase()) {
            "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "svg", "raw"
                -> IMAGE
            "mp4", "mkv", "avi", "mov", "wmv", "flv", "3gp", "webm", "ts", "m4v"
                -> VIDEO
            "mp3", "wav", "flac", "aac", "ogg", "m4a", "wma", "opus", "amr"
                -> AUDIO
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
            "txt", "rtf", "odt", "ods", "odp", "csv", "md", "json", "xml"
                -> DOCUMENT
            "apk", "xapk", "apks", "aab"
                -> APK
            "zip", "rar", "7z", "tar", "gz", "bz2", "xz", "lz", "lzma", "zst"
                -> ARCHIVE
            else -> OTHER
        }
    }
}

// ─── Sort Options ──────────────────────────────────────────────────────────────
enum class SortBy { NAME, SIZE, DATE, TYPE }
enum class SortOrder { ASCENDING, DESCENDING }

// ─── Main File Item Model ──────────────────────────────────────────────────────
data class FileItem(
    val file: File,
    val name: String        = file.name,
    val path: String        = file.absolutePath,
    val isDirectory: Boolean = file.isDirectory,
    val size: Long          = if (file.isFile) file.length() else 0L,
    val lastModified: Long  = file.lastModified(),
    val extension: String   = if (file.isFile) file.extension.lowercase() else "",
    val fileType: FileType  = if (file.isDirectory) FileType.FOLDER
                              else FileType.fromExtension(file.extension),
    val isHidden: Boolean   = file.name.startsWith(".")
) {
    val formattedSize: String get() = formatFileSize(size)
    val isMedia: Boolean get() = fileType in listOf(FileType.IMAGE, FileType.VIDEO, FileType.AUDIO)
    val canHavePreview: Boolean get() = fileType == FileType.IMAGE

    companion object {
        fun fromFile(file: File) = FileItem(file = file)
    }
}

// ─── Storage Info Model ────────────────────────────────────────────────────────
data class StorageInfo(
    val totalBytes: Long = 0L,
    val usedBytes: Long  = 0L,
    val freeBytes: Long  = totalBytes - usedBytes,
    val usedPercent: Float = if (totalBytes > 0) usedBytes.toFloat() / totalBytes else 0f,
    val formattedTotal: String = formatFileSize(totalBytes),
    val formattedUsed: String  = formatFileSize(usedBytes),
    val formattedFree: String  = formatFileSize(freeBytes)
)

// ─── Category Model ────────────────────────────────────────────────────────────
data class StorageCategory(
    val fileType: FileType,
    val label: String,
    val count: Int,
    val totalSize: Long,
    val formattedSize: String = formatFileSize(totalSize)
)

// ─── Quick Access Folder ───────────────────────────────────────────────────────
data class QuickFolder(
    val name: String,
    val path: String,
    val iconName: String,
    val isPinned: Boolean = false
)

// ─── File Operation Result ─────────────────────────────────────────────────────
sealed class FileOperationResult {
    object Success : FileOperationResult()
    data class Error(val message: String, val exception: Exception? = null) : FileOperationResult()
    data class Progress(val current: Int, val total: Int, val fileName: String) : FileOperationResult()
}

// ─── Clipboard State ───────────────────────────────────────────────────────────
data class ClipboardState(
    val files: List<FileItem> = emptyList(),
    val isCut: Boolean = false
) {
    val isEmpty get() = files.isEmpty()
}

// ─── Utility ───────────────────────────────────────────────────────────────────
fun formatFileSize(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    val digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt()
    return DecimalFormat("#,##0.#").format(
        bytes / 1024.0.pow(digitGroups.toDouble())
    ) + " " + units[digitGroups.coerceAtMost(units.size - 1)]
}
