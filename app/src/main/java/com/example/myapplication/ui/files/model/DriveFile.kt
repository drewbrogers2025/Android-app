package com.example.myapplication.ui.files.model

import java.util.Date

data class DriveFile(
    val id: String,
    val name: String,
    val mimeType: String,
    val size: Long?,
    val modifiedTime: Date?,
    val isFolder: Boolean,
    val thumbnailUrl: String? = null,
    val webViewLink: String? = null,
    val downloadUrl: String? = null
) {
    
    val fileType: FileType
        get() = when {
            isFolder -> FileType.FOLDER
            mimeType.startsWith("image/") -> FileType.IMAGE
            mimeType.startsWith("video/") -> FileType.VIDEO
            mimeType.startsWith("audio/") -> FileType.AUDIO
            mimeType.contains("document") || 
            mimeType.contains("text") || 
            mimeType.contains("pdf") -> FileType.DOCUMENT
            else -> FileType.UNKNOWN
        }
    
    val formattedSize: String
        get() = if (size == null || isFolder) {
            ""
        } else {
            formatFileSize(size)
        }
    
    val formattedModifiedTime: String
        get() = modifiedTime?.let { formatDate(it) } ?: ""
    
    private fun formatFileSize(bytes: Long): String {
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        var size = bytes.toDouble()
        var unitIndex = 0
        
        while (size >= 1024 && unitIndex < units.size - 1) {
            size /= 1024
            unitIndex++
        }
        
        return if (size == size.toInt().toDouble()) {
            "${size.toInt()} ${units[unitIndex]}"
        } else {
            "%.1f %s".format(size, units[unitIndex])
        }
    }
    
    private fun formatDate(date: Date): String {
        val now = Date()
        val diffInMillis = now.time - date.time
        val diffInHours = diffInMillis / (1000 * 60 * 60)
        val diffInDays = diffInHours / 24
        
        return when {
            diffInHours < 1 -> "Just now"
            diffInHours < 24 -> "${diffInHours}h ago"
            diffInDays < 7 -> "${diffInDays}d ago"
            else -> {
                val formatter = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
                formatter.format(date)
            }
        }
    }
}

enum class FileType {
    FOLDER,
    DOCUMENT,
    IMAGE,
    VIDEO,
    AUDIO,
    UNKNOWN
}
