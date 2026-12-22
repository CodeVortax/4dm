package com.fourdm.app.ui

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.webkit.WebView
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SavedPage(val file: File) {
    val displayName: String get() = file.nameWithoutExtension
    val savedAt: Long get() = file.lastModified()
    val sizeBytes: Long get() = file.length()
}

/**
 * Saves pages as single-file MHTML archives inside app-private storage and
 * manages the saved-page library.
 */
object PageArchiveSaver {
    private const val INVALID_NAME_CHARS = "\\/:*?\"<>|\n\r\t"

    fun directory(context: Context): File = File(context.filesDir, "saved_pages").apply { mkdirs() }

    fun list(context: Context): List<SavedPage> {
        val files = directory(context).listFiles { file ->
            file.isFile && file.extension.equals("mhtml", ignoreCase = true)
        } ?: return emptyList()
        return files.sortedByDescending { it.lastModified() }.map(::SavedPage)
    }

    fun save(
        context: Context,
        webView: WebView,
        title: String,
        onResult: (Result<File>) -> Unit,
    ) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            Handler(Looper.getMainLooper()).post { save(context, webView, title, onResult) }
            return
        }
        val target = File(directory(context), uniqueFileName(context, title))
        try {
            webView.saveWebArchive(target.absolutePath, false) { savedPath ->
                if (savedPath.isNullOrBlank()) {
                    runCatching { target.delete() }
                    onResult(Result.failure(IOException("The page could not be saved")))
                } else {
                    onResult(Result.success(File(savedPath)))
                }
            }
        } catch (t: Throwable) {
            runCatching { target.delete() }
            onResult(Result.failure(IOException(t.message ?: "The page could not be saved")))
        }
    }

    fun open(context: Context, page: SavedPage) {
        val uri = pageUri(context, page.file) ?: return
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "multipart/related")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            Toast.makeText(
                context,
                "No app can open MHTML files. Try Share instead.",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    fun share(context: Context, page: SavedPage) {
        val uri = pageUri(context, page.file) ?: return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "multipart/related"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Share saved page"))
        }.onFailure {
            Toast.makeText(context, "No app can share this page", Toast.LENGTH_SHORT).show()
        }
    }

    fun delete(page: SavedPage): Boolean = runCatching { page.file.delete() }.getOrDefault(false)

    private fun pageUri(context: Context, file: File) = runCatching {
        FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    }.onFailure {
        Toast.makeText(context, "Saved page is unavailable", Toast.LENGTH_SHORT).show()
    }.getOrNull()

    private fun uniqueFileName(context: Context, title: String): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val base = buildString {
            for (char in title.trim()) {
                when {
                    char.code < 32 || char in INVALID_NAME_CHARS -> append(' ')
                    else -> append(char)
                }
            }
        }.trim().trim('.').take(56).ifBlank { "page" }
        var candidate = File(directory(context), "$base-$stamp.mhtml")
        var index = 2
        while (candidate.exists() && index < 10_000) {
            candidate = File(directory(context), "$base-$stamp-$index.mhtml")
            index++
        }
        return candidate.name
    }
}
