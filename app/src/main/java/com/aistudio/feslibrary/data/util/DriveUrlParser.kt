package com.aistudio.feslibrary.data.util

import android.util.Base64
import com.aistudio.feslibrary.data.model.DriveParseResult

object DriveUrlParser {

    private val folderRegex = Regex("""/folders/([a-zA-Z0-9_-]+)""")
    private val fileDRegex = Regex("""/file/d/([a-zA-Z0-9_-]+)""")
    private val idParamRegex = Regex("""[?&]id=([a-zA-Z0-9_-]+)""")
    private val docRegex = Regex("""docs\.google\.com/document/d/([a-zA-Z0-9_-]+)""")
    private val presentationRegex = Regex("""docs\.google\.com/presentation/d/([a-zA-Z0-9_-]+)""")
    private val sheetRegex = Regex("""docs\.google\.com/spreadsheets/d/([a-zA-Z0-9_-]+)""")

    fun parseGoogleDriveUrl(rawUrl: String): DriveParseResult {
        val url = rawUrl.trim()
        if (url.isEmpty()) {
            return DriveParseResult(
                valid = false,
                fileId = "",
                fileType = "link",
                previewUrl = "",
                downloadUrl = "",
                isFolder = false,
                errorMessage = "Please enter a valid Google Drive or document link."
            )
        }

        if (url.startsWith("asset://") || url.startsWith("/assets/")) {
            val cleanAsset = url.removePrefix("asset://").removePrefix("/")
            return DriveParseResult(
                valid = true,
                fileId = cleanAsset.substringAfterLast('/'),
                fileType = "pdf",
                previewUrl = url,
                downloadUrl = url,
                isFolder = false
            )
        }

        folderRegex.find(url)?.groupValues?.getOrNull(1)?.let { folderId ->
            return DriveParseResult(
                valid = true,
                fileId = folderId,
                fileType = "folder",
                previewUrl = "https://drive.google.com/embeddedfolderview?id=$folderId#list",
                downloadUrl = url,
                isFolder = true
            )
        }

        fileDRegex.find(url)?.groupValues?.getOrNull(1)?.let { fileId ->
            return DriveParseResult(
                valid = true,
                fileId = fileId,
                fileType = "pdf",
                previewUrl = "https://drive.google.com/file/d/$fileId/preview",
                downloadUrl = "https://drive.google.com/uc?export=download&id=$fileId",
                isFolder = false
            )
        }

        idParamRegex.find(url)?.groupValues?.getOrNull(1)?.let { fileId ->
            return DriveParseResult(
                valid = true,
                fileId = fileId,
                fileType = "pdf",
                previewUrl = "https://drive.google.com/file/d/$fileId/preview",
                downloadUrl = "https://drive.google.com/uc?export=download&id=$fileId",
                isFolder = false
            )
        }

        docRegex.find(url)?.groupValues?.getOrNull(1)?.let { fileId ->
            return DriveParseResult(
                valid = true,
                fileId = fileId,
                fileType = "doc",
                previewUrl = "https://docs.google.com/document/d/$fileId/preview",
                downloadUrl = "https://docs.google.com/document/d/$fileId/export?format=pdf",
                isFolder = false
            )
        }

        presentationRegex.find(url)?.groupValues?.getOrNull(1)?.let { fileId ->
            return DriveParseResult(
                valid = true,
                fileId = fileId,
                fileType = "ppt",
                previewUrl = "https://docs.google.com/presentation/d/$fileId/embed?start=false&loop=false",
                downloadUrl = "https://docs.google.com/presentation/d/$fileId/export/pdf",
                isFolder = false
            )
        }

        sheetRegex.find(url)?.groupValues?.getOrNull(1)?.let { fileId ->
            return DriveParseResult(
                valid = true,
                fileId = fileId,
                fileType = "sheet",
                previewUrl = "https://docs.google.com/spreadsheets/d/$fileId/preview",
                downloadUrl = "https://docs.google.com/spreadsheets/d/$fileId/export?format=xlsx",
                isFolder = false
            )
        }

        if (url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)) {
            val encodedId = Base64.encodeToString(url.toByteArray(), Base64.NO_WRAP).take(16)
            return DriveParseResult(
                valid = true,
                fileId = encodedId,
                fileType = "link",
                previewUrl = url,
                downloadUrl = url,
                isFolder = false
            )
        }

        return DriveParseResult(
            valid = false,
            fileId = "",
            fileType = "link",
            previewUrl = "",
            downloadUrl = "",
            isFolder = false,
            errorMessage = "Invalid URL. Please enter a valid Google Drive or web share link."
        )
    }

    fun guessFileType(url: String, category: String, explicitType: String? = null): String {
        if (!explicitType.isNullOrBlank() && explicitType != "link") return explicitType
        val lower = url.lowercase()
        return when {
            lower.contains("/folders/") -> "folder"
            lower.contains("presentation") || lower.contains(".ppt") || category == "slides" -> "ppt"
            lower.contains("spreadsheets") || lower.contains(".xls") -> "sheet"
            lower.contains("document") || lower.contains(".doc") -> "doc"
            category in listOf("pyq", "book", "practical", "syllabus") || lower.contains(".pdf") -> "pdf"
            else -> "pdf"
        }
    }
}
