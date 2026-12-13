package com.ark.filemanager

import com.ark.filemanager.data.model.FileType
import com.ark.filemanager.data.model.formatFileSize
import com.ark.filemanager.utils.FileUtils
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.Locale

class FileLogicTest {

    @Before
    fun useFixedLocale() {
        Locale.setDefault(Locale.US)
    }

    @Test
    fun detectsFileTypeIgnoringCase() {
        assertEquals(FileType.IMAGE, FileType.fromExtension("JPG"))
        assertEquals(FileType.VIDEO, FileType.fromExtension("mp4"))
        assertEquals(FileType.DOCUMENT, FileType.fromExtension("pdf"))
        assertEquals(FileType.ARCHIVE, FileType.fromExtension("zip"))
        assertEquals(FileType.OTHER, FileType.fromExtension(""))
    }

    @Test
    fun formatsFileSizes() {
        assertEquals("0 B", formatFileSize(0))
        assertEquals("512 B", formatFileSize(512))
        assertEquals("1.5 KB", formatFileSize(1536))
        assertEquals("1 MB", formatFileSize(1024L * 1024))
    }

    @Test
    fun numbersDuplicateNames() {
        assertEquals("a.txt", FileUtils.addNumberSuffix("a.txt", emptySet()))
        assertEquals("a (2).txt", FileUtils.addNumberSuffix("a.txt", setOf("a.txt", "a (1).txt")))
        assertEquals("notes (1)", FileUtils.addNumberSuffix("notes", setOf("notes")))
    }

    @Test
    fun readsExtensionsAndRelativePaths() {
        assertEquals("gz", FileUtils.getFileExtension("backup.tar.gz"))
        assertEquals("", FileUtils.getFileExtension("README"))
        assertEquals("/Download", FileUtils.getRelativePath("/storage/emulated/0/Download"))
        assertEquals("/", FileUtils.getRelativePath("/storage/emulated/0"))
    }
}
