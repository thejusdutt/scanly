package com.scanly.data.files

import android.content.Context
import android.graphics.Bitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * On-device storage for scanned page images and generated exports.
 *
 * Everything lives under the app's private files dir (documents/, exports/). Nothing is
 * world-readable; sharing happens via FileProvider + the system share sheet, so the user
 * explicitly chooses where anything goes. This is the "clear, single storage location"
 * the research flagged as a pain point.
 */
@Singleton
class DocumentStorage @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val docsDir = File(context.filesDir, "documents").apply { mkdirs() }

    /** Copies made for sharing, saving or printing. Kept a day: another app may still read one. */
    val exportsDir: File = File(context.filesDir, "exports").apply {
        mkdirs()
        deleteOlderThan(this, System.currentTimeMillis() - EXPORT_KEEP_MS)
    }

    private fun docDir(documentId: Long) = File(docsDir, documentId.toString()).apply { mkdirs() }

    /** Persist a processed page bitmap as JPEG; returns the absolute path. */
    fun savePageImage(documentId: Long, bitmap: Bitmap, quality: Int = 90): String {
        return writeJpeg(File(docDir(documentId), "page_${UUID.randomUUID()}.jpg"), bitmap, quality)
    }

    /** Persist the original capture (for later re-cropping). */
    fun saveOriginal(documentId: Long, bitmap: Bitmap): String {
        return writeJpeg(File(docDir(documentId), "orig_${UUID.randomUUID()}.jpg"), bitmap, 95)
    }

    /** compress() reports a full disk by returning false, not by throwing. */
    private fun writeJpeg(file: File, bitmap: Bitmap, quality: Int): String {
        val written = FileOutputStream(file).use {
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, it)
        }
        if (!written) {
            file.delete()
            throw IOException("Could not write page image")
        }
        return file.absolutePath
    }

    fun exportFile(name: String): File = File(exportsDir, name)

    /** Saved signatures (transparent PNGs), newest first. */
    val signaturesDir: File get() = File(context.filesDir, "signatures").apply { mkdirs() }

    fun latestSignature(): File? =
        signaturesDir.listFiles { f -> f.extension == "png" }?.maxByOrNull { it.lastModified() }

    /**
     * Move a page image file into [targetDocumentId]'s directory (page moves between
     * documents — merge/split). Returns the new absolute path; falls back to copy+delete
     * when rename crosses filesystems.
     */
    fun movePageFile(path: String, targetDocumentId: Long): String {
        val src = File(path)
        val dst = File(docDir(targetDocumentId), src.name)
        if (src.absolutePath == dst.absolutePath) return path
        val renamed = runCatching { src.renameTo(dst) }.getOrDefault(false)
        if (!renamed) {
            src.copyTo(dst, overwrite = true)
            src.delete()
        }
        return dst.absolutePath
    }

    fun deletePage(path: String) { runCatching { File(path).delete() } }

    fun deleteDocument(documentId: Long) { runCatching { docDir(documentId).deleteRecursively() } }

    private companion object {
        const val EXPORT_KEEP_MS = 24L * 60 * 60 * 1000
    }
}

/** Deletes the files directly in [dir] that were last written before [cutoffMs]. */
internal fun deleteOlderThan(dir: File, cutoffMs: Long) {
    dir.listFiles()?.filter { it.isFile && it.lastModified() < cutoffMs }?.forEach { it.delete() }
}
