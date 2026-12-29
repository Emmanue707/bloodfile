package com.waghitech.bloodfile.vault

object MimeTypes {
    fun forFileName(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif" -> "image/*"
            "mp4", "mkv", "webm", "avi", "mov", "m4v" -> "video/*"
            "mp3", "wav", "flac", "aac", "ogg", "m4a" -> "audio/*"
            "pdf" -> "application/pdf"
            "txt", "md", "csv", "log", "json", "xml", "html", "htm" -> "text/*"
            "doc", "docx" -> "application/msword"
            "xls", "xlsx" -> "application/vnd.ms-excel"
            "ppt", "pptx" -> "application/vnd.ms-powerpoint"
            "zip" -> "application/zip"
            else -> "application/octet-stream"
        }
    }
}