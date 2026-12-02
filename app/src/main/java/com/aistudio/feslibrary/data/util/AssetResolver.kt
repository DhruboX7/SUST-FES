package com.aistudio.feslibrary.data.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.widget.Toast
import androidx.core.content.FileProvider
import com.aistudio.feslibrary.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object AssetResolver {

    fun resolveImageModel(rawUrl: String?): Any? {
        if (rawUrl.isNullOrBlank()) return null
        val trimmed = rawUrl.trim()
        return when {
            trimmed.contains("hero_forestry_sust") -> R.drawable.hero_forestry_sust
            trimmed.contains("shahjalal-university") || trimmed.contains("sust_logo") -> R.drawable.sust_logo
            trimmed.startsWith("/assets/faculty/") -> "file:///android_asset/${trimmed.removePrefix("/assets/")}"
            trimmed.startsWith("assets/faculty/") -> "file:///android_asset/${trimmed.removePrefix("assets/")}"
            trimmed.startsWith("asset://") -> "file:///android_asset/${trimmed.removePrefix("asset://")}"
            else -> trimmed
        }
    }

    fun isBundledPdfUrl(rawUrl: String?): Boolean {
        if (rawUrl.isNullOrBlank()) return false
        val lower = rawUrl.trim().lowercase()
        return (lower.startsWith("/assets/") || lower.startsWith("assets/") || lower.startsWith("asset://")) &&
            lower.endsWith(".pdf")
    }

    fun resolveAssetDocPath(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        val fileName = trimmed.substringAfterLast('/')
        return when {
            fileName.contains("Final_BSc_Curriculum") -> "docs/Final_BSc_Curriculum-2025-2026_9f635d9c.pdf"
            fileName.contains("Tree_Species_List") -> "docs/Tree_Species_List_864f7844.pdf"
            trimmed.startsWith("asset://docs/") -> trimmed.removePrefix("asset://")
            else -> null
        }
    }

    suspend fun copyBundledDocToCache(context: Context, rawUrl: String): File? = withContext(Dispatchers.IO) {
        val assetPath = resolveAssetDocPath(rawUrl) ?: return@withContext null
        val outFile = File(context.cacheDir, assetPath.substringAfterLast('/'))
        if (!outFile.exists() || outFile.length() == 0L) {
            runCatching {
                context.assets.open(assetPath).use { input ->
                    FileOutputStream(outFile).use { output ->
                        input.copyTo(output)
                    }
                }
            }.onFailure { return@withContext null }
        }
        outFile
    }

    suspend fun renderPdfPageBitmap(file: File, pageIndex: Int): Pair<Bitmap?, Int> = withContext(Dispatchers.IO) {
        runCatching {
            val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            PdfRenderer(pfd).use { renderer ->
                val count = renderer.pageCount
                val safeIndex = pageIndex.coerceIn(0, (count - 1).coerceAtLeast(0))
                if (count == 0) {
                    pfd.close()
                    return@runCatching null to 0
                }
                renderer.openPage(safeIndex).use { page ->
                    val width = 1080
                    val height = (width.toFloat() * page.height / page.width.coerceAtLeast(1)).toInt()
                    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(android.graphics.Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    pfd.close()
                    bmp to count
                }
            }
        }.getOrElse { null to 0 }
    }

    fun shareCachedPdf(context: Context, file: File) {
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Open PDF"))
        }.onFailure {
            Toast.makeText(context, "No PDF viewer found on device.", Toast.LENGTH_SHORT).show()
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
    }

    fun openExternalUrl(context: Context, url: String) {
        val clean = url.trim()
        if (clean.isBlank()) return
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(clean)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, "Unable to open link", Toast.LENGTH_SHORT).show()
        }
    }

    fun openEmail(context: Context, email: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openDialer(context: Context, phone: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
