package com.ark.filemanager.data.repository

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import androidx.documentfile.provider.DocumentFile
import com.ark.filemanager.data.model.*
import com.ark.filemanager.utils.ScopedStorageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

class FileRepository(private val context: Context) {

    // ─── Storage Info ──────────────────────────────────────────────────────────
    suspend fun getStorageInfo(): StorageInfo = withContext(Dispatchers.IO) {
        try {
            val stat  = StatFs(Environment.getExternalStorageDirectory().path)
            val total = stat.blockCountLong * stat.blockSizeLong
            val free  = stat.availableBlocksLong * stat.blockSizeLong
            val used  = total - free
            StorageInfo(totalBytes = total, usedBytes = used, freeBytes = free)
        } catch (e: Exception) { StorageInfo() }
    }

    fun getStorageRootPath(): String =
        Environment.getExternalStorageDirectory().absolutePath

    // ─── MASTER list function — tries every strategy ───────────────────────────
    suspend fun listFiles(
        path: String,
        sortBy: SortBy = SortBy.NAME,
        sortOrder: SortOrder = SortOrder.ASCENDING,
        showHidden: Boolean = false
    ): List<FileItem> = withContext(Dispatchers.IO) {

        val isRestricted = ScopedStorageHelper.isRestrictedPath(path)

        if (isRestricted) {
            // Strategy 1: Try File API directly (works if MANAGE_EXTERNAL_STORAGE granted)
            val fromFile = tryFileApi(path, showHidden)
            if (fromFile.isNotEmpty()) {
                return@withContext sortFiles(fromFile, sortBy, sortOrder)
            }

            // Strategy 2: Try SAF with persisted URI
            val fromSaf = trySafUri(path, sortBy, sortOrder)
            if (fromSaf.isNotEmpty()) {
                return@withContext fromSaf
            }

            // Strategy 3: Try alternative File path formats
            val fromAlt = tryAlternativePaths(path, showHidden)
            if (fromAlt.isNotEmpty()) {
                return@withContext sortFiles(fromAlt, sortBy, sortOrder)
            }

            // All strategies failed — return empty so UI can show permission screen
            return@withContext emptyList()
        }

        // Normal path
        val files = tryFileApi(path, showHidden)
        sortFiles(files, sortBy, sortOrder)
    }

    // ─── Strategy 1: Standard File API ────────────────────────────────────────
    private fun tryFileApi(path: String, showHidden: Boolean = false): List<FileItem> {
        return try {
            val dir = File(path)
            if (!dir.exists() || !dir.isDirectory) return emptyList()

            // Force canRead check
            if (!dir.canRead()) return emptyList()

            val result = dir.listFiles()
            if (result == null || result.isEmpty()) return emptyList()

            result
                .filter { showHidden || !it.name.startsWith(".") }
                .map { FileItem.fromFile(it) }
        } catch (e: SecurityException) {
            emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    // ─── Strategy 2: SAF with persisted URI ───────────────────────────────────
    private fun trySafUri(path: String, sortBy: SortBy, sortOrder: SortOrder): List<FileItem> {
        return try {
            val docFiles = ScopedStorageHelper.listDocumentFiles(context, path)
            if (docFiles.isEmpty()) return emptyList()

            val items = docFiles.map { doc ->
                val name = doc.name ?: "Unknown"
                val ext  = if (doc.isFile) name.substringAfterLast(".", "") else ""
                FileItem(
                    file         = File("$path/$name"),
                    name         = name,
                    path         = "$path/$name",
                    isDirectory  = doc.isDirectory,
                    size         = if (doc.isFile) doc.length() else 0L,
                    lastModified = doc.lastModified(),
                    extension    = ext,
                    fileType     = if (doc.isDirectory) FileType.FOLDER else FileType.fromExtension(ext)
                )
            }
            sortFiles(items, sortBy, sortOrder)
        } catch (e: Exception) {
            emptyList()
        }
    }

    // ─── Strategy 3: Try alternative path formats ──────────────────────────────
    private fun tryAlternativePaths(path: String, showHidden: Boolean): List<FileItem> {
        val alternatives = mutableListOf<String>()

        // Try /sdcard/ prefix instead of /storage/emulated/0/
        if (path.startsWith("/storage/emulated/0/")) {
            alternatives.add(path.replace("/storage/emulated/0/", "/sdcard/"))
        }
        if (path.startsWith("/sdcard/")) {
            alternatives.add(path.replace("/sdcard/", "/storage/emulated/0/"))
        }
        // Try /storage/self/primary/
        alternatives.add(path.replace("/storage/emulated/0/", "/storage/self/primary/"))

        for (altPath in alternatives) {
            val result = tryFileApi(altPath, showHidden)
            if (result.isNotEmpty()) return result
        }
        return emptyList()
    }

    // ─── List Files from SAF tree URI directly ─────────────────────────────────
    suspend fun listFilesFromUri(
        treeUri: Uri,
        sortBy: SortBy = SortBy.NAME,
        sortOrder: SortOrder = SortOrder.ASCENDING
    ): List<FileItem> = withContext(Dispatchers.IO) {
        try {
            val docFile = DocumentFile.fromTreeUri(context, treeUri)
                ?: return@withContext emptyList()
            val items = docFile.listFiles()
                .filter { !it.name.orEmpty().startsWith(".") }
                .map { doc ->
                    val name = doc.name ?: "Unknown"
                    val ext  = name.substringAfterLast(".", "")
                    FileItem(
                        file         = File(doc.uri.path ?: name),
                        name         = name,
                        path         = doc.uri.toString(),
                        isDirectory  = doc.isDirectory,
                        size         = if (doc.isFile) doc.length() else 0L,
                        lastModified = doc.lastModified(),
                        extension    = ext,
                        fileType     = if (doc.isDirectory) FileType.FOLDER else FileType.fromExtension(ext)
                    )
                }
            sortFiles(items, sortBy, sortOrder)
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun listFilesViaSAF(
        path: String,
        sortBy: SortBy = SortBy.NAME,
        sortOrder: SortOrder = SortOrder.ASCENDING
    ): List<FileItem> = withContext(Dispatchers.IO) {
        trySafUri(path, sortBy, sortOrder)
    }

    // ─── Sort ──────────────────────────────────────────────────────────────────
    private fun sortFiles(files: List<FileItem>, sortBy: SortBy, sortOrder: SortOrder): List<FileItem> {
        val comparator: Comparator<FileItem> = when (sortBy) {
            SortBy.NAME -> compareBy { it.name.lowercase() }
            SortBy.SIZE -> compareBy { it.size }
            SortBy.DATE -> compareBy { it.lastModified }
            SortBy.TYPE -> compareBy { it.extension }
        }
        val sorted = files.sortedWith(compareBy<FileItem> { !it.isDirectory }.then(comparator))
        return if (sortOrder == SortOrder.DESCENDING) sorted.reversed() else sorted
    }

    // ─── Quick Access Folders ──────────────────────────────────────────────────
    fun getQuickFolders(): List<QuickFolder> {
        val root = getStorageRootPath()
        return listOf(
            QuickFolder("Downloads", "$root/Download",   "download"),
            QuickFolder("DCIM",      "$root/DCIM",       "camera"),
            QuickFolder("Pictures",  "$root/Pictures",   "image"),
            QuickFolder("Music",     "$root/Music",      "music"),
            QuickFolder("Movies",    "$root/Movies",     "video"),
            QuickFolder("Documents", "$root/Documents",  "document"),
            QuickFolder("WhatsApp",  "$root/WhatsApp",   "whatsapp"),
        ).filter { File(it.path).exists() }
    }

    // ─── Recent Files ──────────────────────────────────────────────────────────
    suspend fun getRecentFiles(limit: Int = 20): List<FileItem> = withContext(Dispatchers.IO) {
        val root   = File(getStorageRootPath())
        val recent = mutableListOf<FileItem>()
        collectRecentFiles(root, recent, maxDepth = 4)
        recent.sortedByDescending { it.lastModified }.take(limit)
    }

    private fun collectRecentFiles(dir: File, result: MutableList<FileItem>, maxDepth: Int) {
        if (maxDepth == 0 || !dir.canRead()) return
        try {
            dir.listFiles()?.forEach { file ->
                if (file.isFile && !file.name.startsWith(".")) {
                    result.add(FileItem.fromFile(file))
                } else if (file.isDirectory && !file.name.startsWith(".") && file.name != "Android") {
                    collectRecentFiles(file, result, maxDepth - 1)
                }
            }
        } catch (_: Exception) {}
    }

    // ─── Search ────────────────────────────────────────────────────────────────
    suspend fun searchFiles(
        query: String,
        startPath: String = getStorageRootPath(),
        maxResults: Int = 100
    ): List<FileItem> = withContext(Dispatchers.IO) {
        val results = mutableListOf<FileItem>()
        searchRecursive(File(startPath), query.lowercase(), results, maxResults, maxDepth = 6)
        results.sortedByDescending { it.lastModified }
    }

    private fun searchRecursive(dir: File, query: String, results: MutableList<FileItem>, maxResults: Int, maxDepth: Int) {
        if (maxDepth == 0 || !dir.canRead() || results.size >= maxResults) return
        try {
            dir.listFiles()?.forEach { file ->
                if (results.size >= maxResults) return
                if (file.name.lowercase().contains(query) && !file.name.startsWith(".")) {
                    results.add(FileItem.fromFile(file))
                }
                if (file.isDirectory && !file.name.startsWith(".")) {
                    searchRecursive(file, query, results, maxResults, maxDepth - 1)
                }
            }
        } catch (_: Exception) {}
    }

    // ─── Storage Categories ────────────────────────────────────────────────────
    suspend fun getStorageCategories(): List<StorageCategory> = withContext(Dispatchers.IO) {
        val root   = File(getStorageRootPath())
        val counts = mutableMapOf<FileType, Pair<Int, Long>>()
        countByType(root, counts, maxDepth = 5)
        listOf(
            FileType.IMAGE    to "Images",
            FileType.VIDEO    to "Videos",
            FileType.AUDIO    to "Audio",
            FileType.DOCUMENT to "Documents",
            FileType.APK      to "APKs",
            FileType.ARCHIVE  to "Archives",
        ).mapNotNull { (type, label) ->
            val (count, size) = counts[type] ?: return@mapNotNull null
            if (count == 0) return@mapNotNull null
            StorageCategory(type, label, count, size)
        }.sortedByDescending { it.totalSize }
    }

    private fun countByType(dir: File, counts: MutableMap<FileType, Pair<Int, Long>>, maxDepth: Int) {
        if (maxDepth == 0 || !dir.canRead()) return
        try {
            dir.listFiles()?.forEach { file ->
                if (file.isFile && !file.name.startsWith(".")) {
                    val type     = FileType.fromExtension(file.extension)
                    val (c, s)   = counts[type] ?: (0 to 0L)
                    counts[type] = (c + 1) to (s + file.length())
                } else if (file.isDirectory && !file.name.startsWith(".")) {
                    countByType(file, counts, maxDepth - 1)
                }
            }
        } catch (_: Exception) {}
    }

    // ─── File Operations ───────────────────────────────────────────────────────
    suspend fun createFolder(parentPath: String, name: String): FileOperationResult =
        withContext(Dispatchers.IO) {
            try {
                val dir = File(parentPath, name)
                if (dir.exists()) return@withContext FileOperationResult.Error("Folder already exists")
                if (dir.mkdirs()) FileOperationResult.Success
                else FileOperationResult.Error("Failed to create folder")
            } catch (e: Exception) { FileOperationResult.Error(e.message ?: "Unknown error", e) }
        }

    suspend fun renameFile(file: FileItem, newName: String): FileOperationResult =
        withContext(Dispatchers.IO) {
            try {
                val newFile = File(file.file.parent, newName)
                if (newFile.exists()) return@withContext FileOperationResult.Error("File already exists")
                if (file.file.renameTo(newFile)) FileOperationResult.Success
                else FileOperationResult.Error("Failed to rename")
            } catch (e: Exception) { FileOperationResult.Error(e.message ?: "Unknown error", e) }
        }

    suspend fun deleteFiles(files: List<FileItem>): FileOperationResult =
        withContext(Dispatchers.IO) {
            try {
                files.forEach { if (it.isDirectory) deleteRecursive(it.file) else it.file.delete() }
                FileOperationResult.Success
            } catch (e: Exception) { FileOperationResult.Error(e.message ?: "Unknown error", e) }
        }

    private fun deleteRecursive(file: File) {
        if (file.isDirectory) file.listFiles()?.forEach { deleteRecursive(it) }
        file.delete()
    }

    suspend fun copyFiles(
        files: List<FileItem>,
        destinationPath: String,
        onProgress: (FileOperationResult.Progress) -> Unit = {}
    ): FileOperationResult = withContext(Dispatchers.IO) {
        try {
            files.forEachIndexed { index, item ->
                onProgress(FileOperationResult.Progress(index + 1, files.size, item.name))
                if (item.isDirectory && isInside(File(destinationPath), item.file)) {
                    return@withContext FileOperationResult.Error("Cannot copy a folder into itself")
                }
                val dest = uniqueDestination(File(destinationPath), item.name, item.isDirectory)
                if (item.isDirectory) copyDirectory(item.file, dest) else copyFile(item.file, dest)
            }
            FileOperationResult.Success
        } catch (e: Exception) { FileOperationResult.Error(e.message ?: "Copy failed", e) }
    }

    suspend fun moveFiles(
        files: List<FileItem>,
        destinationPath: String,
        onProgress: (FileOperationResult.Progress) -> Unit = {}
    ): FileOperationResult = withContext(Dispatchers.IO) {
        try {
            files.forEachIndexed { index, item ->
                onProgress(FileOperationResult.Progress(index + 1, files.size, item.name))
                val targetDir = File(destinationPath)
                if (item.file.parentFile?.canonicalFile == targetDir.canonicalFile) return@forEachIndexed
                if (item.isDirectory && isInside(targetDir, item.file)) {
                    return@withContext FileOperationResult.Error("Cannot move a folder into itself")
                }
                val dest = uniqueDestination(targetDir, item.name, item.isDirectory)
                if (!item.file.renameTo(dest)) {
                    if (item.isDirectory) copyDirectory(item.file, dest) else copyFile(item.file, dest)
                    deleteRecursive(item.file)
                }
            }
            FileOperationResult.Success
        } catch (e: Exception) { FileOperationResult.Error(e.message ?: "Move failed", e) }
    }

    private fun uniqueDestination(directory: File, name: String, isDirectory: Boolean): File {
        var candidate = File(directory, name)
        val dot = if (isDirectory) -1 else name.lastIndexOf('.')
        val stem = if (dot > 0) name.substring(0, dot) else name
        val suffix = if (dot > 0) name.substring(dot) else ""
        var index = 1
        while (candidate.exists()) {
            candidate = File(directory, "$stem ($index)$suffix")
            index++
        }
        return candidate
    }

    private fun isInside(child: File, parent: File): Boolean {
        val parentPath = parent.canonicalPath
        val childPath = child.canonicalPath
        return childPath == parentPath || childPath.startsWith(parentPath + File.separator)
    }

    private fun copyFile(source: File, destination: File) {
        FileInputStream(source).use { input ->
            FileOutputStream(destination).use { output ->
                input.copyTo(output, bufferSize = 8 * 1024)
            }
        }
    }

    private fun copyDirectory(source: File, destination: File) {
        destination.mkdirs()
        source.listFiles()?.forEach { file ->
            val dest = File(destination, file.name)
            if (file.isDirectory) copyDirectory(file, dest) else copyFile(file, dest)
        }
    }
}