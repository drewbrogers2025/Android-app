package com.example.myapplication.utils

import android.content.Context
import android.content.SharedPreferences
import com.example.myapplication.R

class UserGuidance(private val context: Context) {
    
    companion object {
        private const val PREFS_NAME = "user_guidance"
        private const val KEY_FIRST_LAUNCH = "first_launch"
        private const val KEY_QR_SCAN_TIPS_SHOWN = "qr_scan_tips_shown"
        private const val KEY_FILE_BROWSER_TIPS_SHOWN = "file_browser_tips_shown"
        private const val KEY_HELP_ACCESSED = "help_accessed"
    }
    
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    
    data class GuidanceMessage(
        val title: String,
        val message: String,
        val actionText: String? = null,
        val priority: Priority = Priority.NORMAL
    )
    
    enum class Priority {
        LOW,
        NORMAL,
        HIGH,
        CRITICAL
    }
    
    fun isFirstLaunch(): Boolean {
        return prefs.getBoolean(KEY_FIRST_LAUNCH, true)
    }
    
    fun markFirstLaunchComplete() {
        prefs.edit().putBoolean(KEY_FIRST_LAUNCH, false).apply()
    }
    
    fun shouldShowQRScanTips(): Boolean {
        return !prefs.getBoolean(KEY_QR_SCAN_TIPS_SHOWN, false)
    }
    
    fun markQRScanTipsShown() {
        prefs.edit().putBoolean(KEY_QR_SCAN_TIPS_SHOWN, true).apply()
    }
    
    fun shouldShowFileBrowserTips(): Boolean {
        return !prefs.getBoolean(KEY_FILE_BROWSER_TIPS_SHOWN, false)
    }
    
    fun markFileBrowserTipsShown() {
        prefs.edit().putBoolean(KEY_FILE_BROWSER_TIPS_SHOWN, true).apply()
    }
    
    fun hasAccessedHelp(): Boolean {
        return prefs.getBoolean(KEY_HELP_ACCESSED, false)
    }
    
    fun markHelpAccessed() {
        prefs.edit().putBoolean(KEY_HELP_ACCESSED, true).apply()
    }
    
    fun getWelcomeMessage(): GuidanceMessage {
        return GuidanceMessage(
            title = "Welcome to Classroom File Picker!",
            message = context.getString(R.string.guidance_scan_qr),
            actionText = "Get Started",
            priority = Priority.HIGH
        )
    }
    
    fun getQRScanningTips(): List<GuidanceMessage> {
        return listOf(
            GuidanceMessage(
                title = "Scanning Tips",
                message = context.getString(R.string.guidance_hold_steady),
                priority = Priority.NORMAL
            ),
            GuidanceMessage(
                title = "Better Results",
                message = context.getString(R.string.guidance_ensure_lighting),
                priority = Priority.NORMAL
            ),
            GuidanceMessage(
                title = "Can't Scan?",
                message = context.getString(R.string.guidance_move_closer),
                actionText = "Need Help?",
                priority = Priority.NORMAL
            )
        )
    }
    
    fun getFileBrowserTips(): List<GuidanceMessage> {
        return listOf(
            GuidanceMessage(
                title = "Browse Your Files",
                message = "Tap on folders to open them, or tap on files to view them.",
                priority = Priority.NORMAL
            ),
            GuidanceMessage(
                title = "Search Files",
                message = "Use the search bar at the top to quickly find specific files.",
                priority = Priority.NORMAL
            ),
            GuidanceMessage(
                title = "File Options",
                message = "Tap the three dots next to any file for more options.",
                priority = Priority.NORMAL
            )
        )
    }
    
    fun getContextualGuidance(context: GuidanceContext): GuidanceMessage? {
        return when (context) {
            GuidanceContext.QR_SCAN_FAILED -> GuidanceMessage(
                title = "Scan Failed",
                message = "Make sure the QR code is clearly visible and try again.",
                actionText = "Retry",
                priority = Priority.HIGH
            )
            
            GuidanceContext.CAMERA_PERMISSION_DENIED -> GuidanceMessage(
                title = "Camera Access Needed",
                message = "To scan QR codes, please allow camera access in your device settings.",
                actionText = "Open Settings",
                priority = Priority.CRITICAL
            )
            
            GuidanceContext.NETWORK_UNAVAILABLE -> GuidanceMessage(
                title = "No Internet Connection",
                message = "Connect to Wi-Fi or mobile data to access your Google Drive files.",
                actionText = "Check Connection",
                priority = Priority.HIGH
            )
            
            GuidanceContext.SESSION_EXPIRING -> GuidanceMessage(
                title = "Session Expiring Soon",
                message = "Your session will expire in a few minutes. Save your work if needed.",
                priority = Priority.HIGH
            )
            
            GuidanceContext.FIRST_FILE_ACCESS -> GuidanceMessage(
                title = "File Access",
                message = "Tap on any file to open it, or use the menu for more options.",
                priority = Priority.NORMAL
            )
            
            GuidanceContext.LARGE_FILE_WARNING -> GuidanceMessage(
                title = "Large File",
                message = "This file is quite large and may take some time to load.",
                priority = Priority.NORMAL
            )
            
            else -> null
        }
    }
    
    fun getProgressMessage(operation: Operation, progress: Int = -1): String {
        return when (operation) {
            Operation.AUTHENTICATING -> context.getString(R.string.loading_authentication)
            Operation.LOADING_FILES -> context.getString(R.string.loading_files)
            Operation.STARTING_CAMERA -> context.getString(R.string.loading_camera)
            Operation.DOWNLOADING_FILE -> {
                if (progress >= 0) {
                    "Downloading file... $progress%"
                } else {
                    "Downloading file..."
                }
            }
            Operation.OPENING_FILE -> "Opening file..."
        }
    }
    
    fun getSuccessMessage(operation: Operation): String {
        return when (operation) {
            Operation.AUTHENTICATING -> context.getString(R.string.success_authenticated)
            Operation.OPENING_FILE -> context.getString(R.string.success_file_opened)
            else -> "Operation completed successfully"
        }
    }
    
    enum class GuidanceContext {
        QR_SCAN_FAILED,
        CAMERA_PERMISSION_DENIED,
        NETWORK_UNAVAILABLE,
        SESSION_EXPIRING,
        FIRST_FILE_ACCESS,
        LARGE_FILE_WARNING,
        SLOW_NETWORK
    }
    
    enum class Operation {
        AUTHENTICATING,
        LOADING_FILES,
        STARTING_CAMERA,
        DOWNLOADING_FILE,
        OPENING_FILE
    }
}
