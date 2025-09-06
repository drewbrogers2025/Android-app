package com.example.myapplication.auth

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.*

class AuthenticationManager(private val context: Context) {
    
    companion object {
        private const val TAG = "AuthenticationManager"
        private const val PREFS_NAME = "classroom_file_picker_auth"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_TOKEN_EXPIRY = "token_expiry"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_SESSION_START = "session_start"
        
        // Session timeout: 2 hours for classroom use
        private const val SESSION_TIMEOUT_MS = 2 * 60 * 60 * 1000L
    }
    
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    
    data class AuthResult(
        val success: Boolean,
        val accessToken: String? = null,
        val userEmail: String? = null,
        val errorMessage: String? = null
    )
    
    data class SessionInfo(
        val isValid: Boolean,
        val userEmail: String? = null,
        val timeRemaining: Long = 0L
    )
    
    suspend fun authenticateWithQRCode(qrCodeUrl: String): AuthResult = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Processing QR code authentication: $qrCodeUrl")
            
            // Parse the QR code URL
            val uri = Uri.parse(qrCodeUrl)
            
            // Validate that this is a Google OAuth URL
            if (!isValidGoogleOAuthUrl(uri)) {
                return@withContext AuthResult(
                    success = false,
                    errorMessage = "Invalid QR code. Please scan a valid Google Drive authentication QR code."
                )
            }
            
            // Extract parameters from the URL
            val clientId = uri.getQueryParameter("client_id")
            val scope = uri.getQueryParameter("scope")
            val state = uri.getQueryParameter("state")
            
            if (clientId == null || scope == null) {
                return@withContext AuthResult(
                    success = false,
                    errorMessage = "Invalid authentication parameters in QR code."
                )
            }
            
            // For demo purposes, simulate successful authentication
            // In production, you would:
            // 1. Use the authorization code flow
            // 2. Exchange authorization code for access token
            // 3. Validate the token with Google's servers
            
            // Simulate network delay
            Thread.sleep(2000)
            
            // Generate mock tokens for demo
            val mockAccessToken = "mock_access_token_${System.currentTimeMillis()}"
            val mockUserEmail = "student@school.edu"
            
            // Store authentication data
            storeAuthenticationData(
                accessToken = mockAccessToken,
                refreshToken = "mock_refresh_token",
                userEmail = mockUserEmail,
                expiryTime = System.currentTimeMillis() + (60 * 60 * 1000) // 1 hour
            )
            
            Log.d(TAG, "Authentication successful for user: $mockUserEmail")
            
            return@withContext AuthResult(
                success = true,
                accessToken = mockAccessToken,
                userEmail = mockUserEmail
            )
            
        } catch (e: Exception) {
            Log.e(TAG, "Authentication failed", e)
            return@withContext AuthResult(
                success = false,
                errorMessage = "Authentication failed: ${e.message}"
            )
        }
    }
    
    private fun isValidGoogleOAuthUrl(uri: Uri): Boolean {
        val host = uri.host?.lowercase()
        return (host == "accounts.google.com" || host?.endsWith(".google.com") == true) &&
               uri.path?.contains("oauth") == true &&
               (uri.getQueryParameter("scope")?.contains("drive") == true ||
                uri.getQueryParameter("scope")?.contains("https://www.googleapis.com/auth/drive") == true)
    }
    
    private fun storeAuthenticationData(
        accessToken: String,
        refreshToken: String,
        userEmail: String,
        expiryTime: Long
    ) {
        prefs.edit().apply {
            putString(KEY_ACCESS_TOKEN, accessToken)
            putString(KEY_REFRESH_TOKEN, refreshToken)
            putString(KEY_USER_EMAIL, userEmail)
            putLong(KEY_TOKEN_EXPIRY, expiryTime)
            putLong(KEY_SESSION_START, System.currentTimeMillis())
            apply()
        }
    }
    
    fun getSessionInfo(): SessionInfo {
        val accessToken = prefs.getString(KEY_ACCESS_TOKEN, null)
        val userEmail = prefs.getString(KEY_USER_EMAIL, null)
        val tokenExpiry = prefs.getLong(KEY_TOKEN_EXPIRY, 0)
        val sessionStart = prefs.getLong(KEY_SESSION_START, 0)
        
        if (accessToken == null || userEmail == null) {
            return SessionInfo(isValid = false)
        }
        
        val currentTime = System.currentTimeMillis()
        val sessionAge = currentTime - sessionStart
        val tokenValid = currentTime < tokenExpiry
        val sessionValid = sessionAge < SESSION_TIMEOUT_MS
        
        val isValid = tokenValid && sessionValid
        val timeRemaining = if (isValid) {
            minOf(tokenExpiry - currentTime, SESSION_TIMEOUT_MS - sessionAge)
        } else {
            0L
        }
        
        return SessionInfo(
            isValid = isValid,
            userEmail = if (isValid) userEmail else null,
            timeRemaining = timeRemaining
        )
    }
    
    fun getAccessToken(): String? {
        val sessionInfo = getSessionInfo()
        return if (sessionInfo.isValid) {
            prefs.getString(KEY_ACCESS_TOKEN, null)
        } else {
            null
        }
    }
    
    fun getUserEmail(): String? {
        val sessionInfo = getSessionInfo()
        return sessionInfo.userEmail
    }
    
    fun isAuthenticated(): Boolean {
        return getSessionInfo().isValid
    }
    
    fun getTimeUntilExpiry(): Long {
        return getSessionInfo().timeRemaining
    }
    
    fun logout() {
        Log.d(TAG, "Logging out user")
        prefs.edit().clear().apply()
    }
    
    suspend fun refreshTokenIfNeeded(): Boolean = withContext(Dispatchers.IO) {
        val sessionInfo = getSessionInfo()
        
        if (!sessionInfo.isValid) {
            return@withContext false
        }
        
        // Check if token expires within 10 minutes
        if (sessionInfo.timeRemaining < 10 * 60 * 1000) {
            try {
                // In production, implement actual token refresh
                Log.d(TAG, "Token refresh would be performed here")
                
                // For demo, extend the current session
                val currentExpiry = prefs.getLong(KEY_TOKEN_EXPIRY, 0)
                val newExpiry = currentExpiry + (30 * 60 * 1000) // Extend by 30 minutes
                
                prefs.edit().putLong(KEY_TOKEN_EXPIRY, newExpiry).apply()
                
                return@withContext true
            } catch (e: Exception) {
                Log.e(TAG, "Token refresh failed", e)
                logout()
                return@withContext false
            }
        }
        
        return@withContext true
    }
    
    fun formatTimeRemaining(timeMs: Long): String {
        val minutes = timeMs / (60 * 1000)
        val hours = minutes / 60
        val remainingMinutes = minutes % 60
        
        return when {
            hours > 0 -> "${hours}h ${remainingMinutes}m"
            minutes > 0 -> "${minutes}m"
            else -> "< 1m"
        }
    }
}
