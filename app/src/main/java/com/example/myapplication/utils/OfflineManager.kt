package com.example.myapplication.utils

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.myapplication.ui.files.model.DriveFile
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.*

class OfflineManager(private val context: Context) {
    
    companion object {
        private const val TAG = "OfflineManager"
        private const val PREFS_NAME = "offline_data"
        private const val KEY_CACHED_FILES = "cached_files"
        private const val KEY_LAST_SYNC = "last_sync"
        private const val CACHE_EXPIRY_HOURS = 24
    }
    
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()
    private val cacheDir = File(context.cacheDir, "drive_files")
    
    init {
        if (!cacheDir.exists()) {
            cacheDir.mkdirs()
        }
    }
    
    data class CachedFileInfo(
        val file: DriveFile,
        val cachedAt: Long,
        val localPath: String? = null
    )
    
    suspend fun cacheFileList(files: List<DriveFile>, folderId: String? = null) = withContext(Dispatchers.IO) {
        try {
            val cacheKey = "files_${folderId ?: "root"}"
            val cachedFiles = files.map { file ->
                CachedFileInfo(
                    file = file,
                    cachedAt = System.currentTimeMillis()
                )
            }
            
            val json = gson.toJson(cachedFiles)
            prefs.edit().putString(cacheKey, json).apply()
            
            // Update last sync time
            prefs.edit().putLong(KEY_LAST_SYNC, System.currentTimeMillis()).apply()
            
            Log.d(TAG, "Cached ${files.size} files for folder: ${folderId ?: "root"}")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to cache file list", e)
        }
    }
    
    suspend fun getCachedFileList(folderId: String? = null): List<DriveFile>? = withContext(Dispatchers.IO) {
        try {
            val cacheKey = "files_${folderId ?: "root"}"
            val json = prefs.getString(cacheKey, null) ?: return@withContext null
            
            val type = object : TypeToken<List<CachedFileInfo>>() {}.type
            val cachedFiles: List<CachedFileInfo> = gson.fromJson(json, type)
            
            // Check if cache is still valid
            val now = System.currentTimeMillis()
            val cacheExpiry = CACHE_EXPIRY_HOURS * 60 * 60 * 1000L
            
            val validFiles = cachedFiles.filter { cachedFile ->
                (now - cachedFile.cachedAt) < cacheExpiry
            }
            
            if (validFiles.isEmpty()) {
                Log.d(TAG, "Cache expired for folder: ${folderId ?: "root"}")
                return@withContext null
            }
            
            Log.d(TAG, "Retrieved ${validFiles.size} cached files for folder: ${folderId ?: "root"}")
            return@withContext validFiles.map { it.file }
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to retrieve cached file list", e)
            return@withContext null
        }
    }
    
    suspend fun cacheFileContent(file: DriveFile, content: ByteArray): String? = withContext(Dispatchers.IO) {
        try {
            val fileName = "${file.id}_${file.name.replace("[^a-zA-Z0-9.-]".toRegex(), "_")}"
            val cacheFile = File(cacheDir, fileName)
            
            cacheFile.writeBytes(content)
            
            // Update cached file info with local path
            updateCachedFileInfo(file, cacheFile.absolutePath)
            
            Log.d(TAG, "Cached file content: ${file.name}")
            return@withContext cacheFile.absolutePath
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to cache file content", e)
            return@withContext null
        }
    }
    
    suspend fun getCachedFileContent(file: DriveFile): ByteArray? = withContext(Dispatchers.IO) {
        try {
            val fileName = "${file.id}_${file.name.replace("[^a-zA-Z0-9.-]".toRegex(), "_")}"
            val cacheFile = File(cacheDir, fileName)
            
            if (cacheFile.exists()) {
                Log.d(TAG, "Retrieved cached file content: ${file.name}")
                return@withContext cacheFile.readBytes()
            }
            
            return@withContext null
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to retrieve cached file content", e)
            return@withContext null
        }
    }
    
    private fun updateCachedFileInfo(file: DriveFile, localPath: String) {
        // This would update the cached file info with the local path
        // Implementation depends on how you want to track cached files
        Log.d(TAG, "Updated cache info for file: ${file.name} -> $localPath")
    }
    
    fun isCacheValid(): Boolean {
        val lastSync = prefs.getLong(KEY_LAST_SYNC, 0)
        val now = System.currentTimeMillis()
        val cacheExpiry = CACHE_EXPIRY_HOURS * 60 * 60 * 1000L
        
        return (now - lastSync) < cacheExpiry
    }
    
    fun getLastSyncTime(): Date? {
        val lastSync = prefs.getLong(KEY_LAST_SYNC, 0)
        return if (lastSync > 0) Date(lastSync) else null
    }
    
    suspend fun clearCache() = withContext(Dispatchers.IO) {
        try {
            // Clear cached files
            cacheDir.listFiles()?.forEach { file ->
                file.delete()
            }
            
            // Clear preferences
            prefs.edit().clear().apply()
            
            Log.d(TAG, "Cache cleared successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to clear cache", e)
        }
    }
    
    fun getCacheSize(): Long {
        return try {
            cacheDir.listFiles()?.sumOf { it.length() } ?: 0L
        } catch (e: Exception) {
            Log.e(TAG, "Failed to calculate cache size", e)
            0L
        }
    }
    
    fun formatCacheSize(bytes: Long): String {
        val units = arrayOf("B", "KB", "MB", "GB")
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
    
    suspend fun preloadImportantFiles(files: List<DriveFile>) = withContext(Dispatchers.IO) {
        // This could be used to preload frequently accessed files
        // or files marked as important by the user
        Log.d(TAG, "Preloading ${files.size} important files")
        
        files.forEach { file ->
            if (!file.isFolder && file.size != null && file.size < 10 * 1024 * 1024) { // < 10MB
                // In a real implementation, you would download the file content here
                Log.d(TAG, "Would preload: ${file.name}")
            }
        }
    }
}
