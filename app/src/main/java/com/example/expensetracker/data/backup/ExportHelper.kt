package com.example.expensetracker.data.backup

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.BufferedOutputStream
import java.io.File

object ExportHelper {

    private const val DOWNLOADS_SUBDIR = "ExpenseTracker"

    fun buildCreateDocumentIntent(mimeType: String, fileName: String): Intent =
        Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = mimeType
            putExtra(Intent.EXTRA_TITLE, fileName)
        }

    fun buildOpenDocumentIntent(mimeTypes: Array<String>): Intent =
        Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes)
        }

    fun buildGetContentFallbackIntent(): Intent =
        Intent(Intent.ACTION_GET_CONTENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }

    fun writeTextToUri(context: Context, uri: Uri, content: String): Result<Unit> = runCatching {
        val resolver = context.contentResolver
        val rawStream = runCatching { resolver.openOutputStream(uri, "wt") }.getOrNull()
            ?: runCatching { resolver.openOutputStream(uri, "w") }.getOrNull()
            ?: resolver.openOutputStream(uri)
            ?: error("Could not open the selected file location for writing.")

        BufferedOutputStream(rawStream).use { stream ->
            stream.write(content.toByteArray(Charsets.UTF_8))
            stream.flush()
        }
    }

    fun readTextFromUri(context: Context, uri: Uri): Result<String> = runCatching {
        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { reader ->
            reader.readText()
        } ?: error("Could not read the selected file.")
    }

    /**
     * Saves directly into Downloads/ExpenseTracker on Android 10+ (no storage permission needed).
     * Returns a user-friendly saved path on success.
     */
    fun saveToDownloads(
        context: Context,
        fileName: String,
        mimeType: String,
        content: String
    ): Result<String> = runCatching {
        val bytes = content.toByteArray(Charsets.UTF_8)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/$DOWNLOADS_SUBDIR")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
            val uri = resolver.insert(collection, values)
                ?: error("Could not create file in Downloads folder.")
            try {
                val stream = resolver.openOutputStream(uri, "wt")
                    ?: resolver.openOutputStream(uri)
                    ?: error("Could not open Downloads output stream.")
                BufferedOutputStream(stream).use { out ->
                    out.write(bytes)
                    out.flush()
                }
                val doneValues = ContentValues().apply {
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }
                resolver.update(uri, doneValues, null, null)
            } catch (t: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                throw t
            }
            "Downloads/$DOWNLOADS_SUBDIR/$fileName"
        } else {
            val docsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
                ?: File(context.filesDir, "exports")
            val targetDir = File(docsDir, DOWNLOADS_SUBDIR).apply { mkdirs() }
            val outFile = File(targetDir, fileName)
            outFile.outputStream().buffered().use { out ->
                out.write(bytes)
                out.flush()
            }
            outFile.absolutePath
        }
    }

    /**
     * Writes to app cache and launches Android's Share sheet via FileProvider.
     */
    fun shareTextAsFile(
        context: Context,
        fileName: String,
        mimeType: String,
        content: String
    ): Result<Unit> = runCatching {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, fileName)
        file.outputStream().buffered().use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
            out.flush()
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Export $fileName").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    }
}
