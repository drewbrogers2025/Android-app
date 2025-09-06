package com.example.myapplication.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.example.myapplication.R
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

object ErrorHandler {
    
    private const val TAG = "ErrorHandler"
    
    data class ErrorInfo(
        val title: String,
        val message: String,
        val actionText: String? = null,
        val isRetryable: Boolean = false,
        val errorType: ErrorType = ErrorType.GENERIC
    )
    
    enum class ErrorType {
        NETWORK,
        AUTHENTICATION,
        PERMISSION,
        FILE_ACCESS,
        CAMERA,
        GENERIC
    }
    
    fun handleError(context: Context, throwable: Throwable): ErrorInfo {
        Log.e(TAG, "Handling error: ${throwable.message}", throwable)
        
        return when (throwable) {
            is UnknownHostException, is IOException -> {
                if (!isNetworkAvailable(context)) {
                    ErrorInfo(
                        title = context.getString(R.string.error_no_internet_title),
                        message = context.getString(R.string.error_no_internet_message),
                        actionText = context.getString(R.string.retry),
                        isRetryable = true,
                        errorType = ErrorType.NETWORK
                    )
                } else {
                    ErrorInfo(
                        title = context.getString(R.string.error_network_title),
                        message = context.getString(R.string.error_network_message),
                        actionText = context.getString(R.string.retry),
                        isRetryable = true,
                        errorType = ErrorType.NETWORK
                    )
                }
            }
            
            is SocketTimeoutException -> {
                ErrorInfo(
                    title = context.getString(R.string.error_timeout_title),
                    message = context.getString(R.string.error_timeout_message),
                    actionText = context.getString(R.string.retry),
                    isRetryable = true,
                    errorType = ErrorType.NETWORK
                )
            }
            
            is SecurityException -> {
                ErrorInfo(
                    title = context.getString(R.string.error_permission_title),
                    message = context.getString(R.string.error_permission_message),
                    actionText = context.getString(R.string.grant_permission),
                    isRetryable = false,
                    errorType = ErrorType.PERMISSION
                )
            }
            
            else -> {
                val message = throwable.message ?: context.getString(R.string.error_unknown_message)
                ErrorInfo(
                    title = context.getString(R.string.error_generic_title),
                    message = message,
                    actionText = context.getString(R.string.retry),
                    isRetryable = true,
                    errorType = ErrorType.GENERIC
                )
            }
        }
    }
    
    fun handleAuthenticationError(context: Context, errorMessage: String?): ErrorInfo {
        return when {
            errorMessage?.contains("invalid", ignoreCase = true) == true -> {
                ErrorInfo(
                    title = context.getString(R.string.error_auth_invalid_title),
                    message = context.getString(R.string.error_auth_invalid_message),
                    actionText = context.getString(R.string.scan_again),
                    isRetryable = true,
                    errorType = ErrorType.AUTHENTICATION
                )
            }
            
            errorMessage?.contains("expired", ignoreCase = true) == true -> {
                ErrorInfo(
                    title = context.getString(R.string.error_auth_expired_title),
                    message = context.getString(R.string.error_auth_expired_message),
                    actionText = context.getString(R.string.scan_again),
                    isRetryable = true,
                    errorType = ErrorType.AUTHENTICATION
                )
            }
            
            else -> {
                ErrorInfo(
                    title = context.getString(R.string.error_auth_failed_title),
                    message = errorMessage ?: context.getString(R.string.error_auth_failed_message),
                    actionText = context.getString(R.string.scan_again),
                    isRetryable = true,
                    errorType = ErrorType.AUTHENTICATION
                )
            }
        }
    }
    
    fun handleCameraError(context: Context, errorMessage: String?): ErrorInfo {
        return ErrorInfo(
            title = context.getString(R.string.error_camera_title),
            message = errorMessage ?: context.getString(R.string.error_camera_message),
            actionText = context.getString(R.string.retry),
            isRetryable = true,
            errorType = ErrorType.CAMERA
        )
    }
    
    fun handleFileAccessError(context: Context, errorMessage: String?): ErrorInfo {
        return ErrorInfo(
            title = context.getString(R.string.error_file_access_title),
            message = errorMessage ?: context.getString(R.string.error_file_access_message),
            actionText = context.getString(R.string.retry),
            isRetryable = true,
            errorType = ErrorType.FILE_ACCESS
        )
    }
    
    private fun isNetworkAvailable(context: Context): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val networkCapabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        
        return networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
               networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
    
    fun getNetworkStatus(context: Context): NetworkStatus {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork
        
        if (network == null) {
            return NetworkStatus.DISCONNECTED
        }
        
        val networkCapabilities = connectivityManager.getNetworkCapabilities(network)
        if (networkCapabilities == null) {
            return NetworkStatus.DISCONNECTED
        }
        
        return when {
            networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkStatus.WIFI
            networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkStatus.CELLULAR
            networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkStatus.ETHERNET
            else -> NetworkStatus.UNKNOWN
        }
    }
    
    enum class NetworkStatus {
        WIFI,
        CELLULAR,
        ETHERNET,
        UNKNOWN,
        DISCONNECTED
    }
}
