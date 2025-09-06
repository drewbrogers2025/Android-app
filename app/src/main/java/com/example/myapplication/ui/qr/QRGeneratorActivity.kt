package com.example.myapplication.ui.qr

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.myapplication.R
import com.example.myapplication.auth.AuthenticationManager
import com.example.myapplication.databinding.ActivityQrGeneratorBinding
import com.example.myapplication.ui.files.FileBrowserActivity
import com.example.myapplication.utils.ErrorHandler
import com.example.myapplication.utils.UserGuidance
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.zxing.BarcodeFormat
import com.google.zxing.WriterException
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class QRGeneratorActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityQrGeneratorBinding
    private lateinit var authManager: AuthenticationManager
    private lateinit var userGuidance: UserGuidance
    private var currentQRUrl: String? = null
    
    companion object {
        private const val TAG = "QRGeneratorActivity"
        private const val QR_CODE_SIZE = 512
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Keep screen on for classroom display
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        
        binding = ActivityQrGeneratorBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupUI()
        
        // Initialize managers
        authManager = AuthenticationManager(this)
        userGuidance = UserGuidance(this)
        
        // Generate QR code
        generateQRCode()
    }
    
    private fun setupUI() {
        binding.btnBack.setOnClickListener {
            finish()
        }
        
        binding.btnSkipQr.setOnClickListener {
            // Skip QR code and go directly to file browser
            showSkipConfirmation()
        }
        
        binding.btnRefreshQr.setOnClickListener {
            // Generate a new QR code
            generateQRCode()
        }
        
        // Hide system UI for immersive classroom display
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_FULLSCREEN
        )
    }
    
    private fun generateQRCode() {
        binding.qrProgress.visibility = View.VISIBLE
        binding.qrStatus.text = "Generating QR Code..."
        binding.qrStatus.visibility = View.VISIBLE
        
        lifecycleScope.launch {
            try {
                val qrUrl = createAuthenticationUrl()
                currentQRUrl = qrUrl
                
                val qrBitmap = withContext(Dispatchers.IO) {
                    generateQRCodeBitmap(qrUrl)
                }
                
                // Update UI on main thread
                binding.qrCodeImage.setImageBitmap(qrBitmap)
                binding.qrProgress.visibility = View.GONE
                binding.qrStatus.text = "Students can scan this QR code to access Google Drive"
                binding.qrInstructions.visibility = View.VISIBLE
                
                Log.d(TAG, "QR Code generated successfully")
                
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate QR code", e)
                showError("Failed to generate QR code: ${e.message}")
            }
        }
    }
    
    private fun createAuthenticationUrl(): String {
        // Create a Google OAuth URL that students will scan
        // In production, this would be a real OAuth URL with proper client_id, etc.
        val baseUrl = "https://accounts.google.com/oauth/authorize"
        val clientId = "your-client-id.apps.googleusercontent.com"
        val redirectUri = "com.example.myapplication://oauth"
        val scope = "https://www.googleapis.com/auth/drive.readonly"
        val state = "classroom_session_${System.currentTimeMillis()}"
        
        return "$baseUrl?client_id=$clientId&redirect_uri=$redirectUri&scope=$scope&response_type=code&state=$state&access_type=offline"
    }
    
    private suspend fun generateQRCodeBitmap(text: String): Bitmap = withContext(Dispatchers.IO) {
        try {
            val writer = QRCodeWriter()
            val bitMatrix = writer.encode(text, BarcodeFormat.QR_CODE, QR_CODE_SIZE, QR_CODE_SIZE)
            val width = bitMatrix.width
            val height = bitMatrix.height
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
            
            for (x in 0 until width) {
                for (y in 0 until height) {
                    bitmap.setPixel(x, y, if (bitMatrix[x, y]) Color.BLACK else Color.WHITE)
                }
            }
            
            return@withContext bitmap
        } catch (e: WriterException) {
            throw Exception("Failed to generate QR code bitmap", e)
        }
    }
    
    private fun showSkipConfirmation() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Skip QR Code?")
            .setMessage("Are you sure you want to skip the QR code and access files directly? This is intended for teacher/admin use only.")
            .setPositiveButton("Yes, Skip") { _, _ ->
                // Simulate authentication for direct access
                simulateDirectAuthentication()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun simulateDirectAuthentication() {
        binding.qrStatus.text = "Authenticating for direct access..."
        binding.qrProgress.visibility = View.VISIBLE
        
        lifecycleScope.launch {
            try {
                // Simulate authentication process
                val authResult = authManager.authenticateWithQRCode(currentQRUrl ?: "direct_access")
                
                if (authResult.success) {
                    binding.qrStatus.text = "Authentication successful!"
                    binding.qrProgress.visibility = View.GONE
                    
                    // Start file browser activity
                    val intent = Intent(this@QRGeneratorActivity, FileBrowserActivity::class.java).apply {
                        putExtra("user_email", authResult.userEmail)
                        putExtra("access_mode", "direct")
                    }
                    startActivity(intent)
                    @Suppress("DEPRECATION")
                    overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
                    finish()
                } else {
                    showError(authResult.errorMessage ?: "Authentication failed")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Direct authentication failed", e)
                showError("Authentication failed: ${e.message}")
            }
        }
    }
    
    private fun showError(message: String) {
        binding.qrProgress.visibility = View.GONE
        binding.qrStatus.text = message
        binding.qrStatus.visibility = View.VISIBLE

        val errorInfo = ErrorHandler.handleError(this, Exception(message))
        showErrorDialog(errorInfo)
    }

    private fun showErrorDialog(errorInfo: ErrorHandler.ErrorInfo) {
        MaterialAlertDialogBuilder(this)
            .setTitle(errorInfo.title)
            .setMessage(errorInfo.message)
            .setPositiveButton(errorInfo.actionText ?: "OK") { dialog, _ ->
                dialog.dismiss()
                if (errorInfo.isRetryable) {
                    generateQRCode()
                }
            }
            .show()
    }
}
