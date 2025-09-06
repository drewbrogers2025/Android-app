package com.example.myapplication.ui.scanner

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.myapplication.R
import com.example.myapplication.auth.AuthenticationManager
import com.example.myapplication.databinding.ActivityQrScannerBinding
import com.example.myapplication.ui.files.FileBrowserActivity
import com.example.myapplication.utils.ErrorHandler
import com.example.myapplication.utils.UserGuidance
import com.google.mlkit.vision.barcode.BarcodeScanner
import kotlinx.coroutines.launch
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class QRScannerActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityQrScannerBinding
    private var imageCapture: ImageCapture? = null
    private var imageAnalyzer: ImageAnalysis? = null
    private lateinit var cameraExecutor: ExecutorService
    private lateinit var barcodeScanner: BarcodeScanner
    private lateinit var authManager: AuthenticationManager
    private lateinit var userGuidance: UserGuidance
    private var isScanning = true
    
    companion object {
        private const val TAG = "QRScannerActivity"
        private const val REQUEST_CODE_PERMISSIONS = 10
        private val REQUIRED_PERMISSIONS = arrayOf(Manifest.permission.CAMERA)
    }
    
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            startCamera()
        } else {
            showPermissionDeniedMessage()
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityQrScannerBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupUI()
        setupBarcodeScanner()

        // Initialize managers
        authManager = AuthenticationManager(this)
        userGuidance = UserGuidance(this)

        // Show guidance for first-time users
        if (userGuidance.shouldShowQRScanTips()) {
            showScanningTips()
        }

        // Request camera permissions
        if (allPermissionsGranted()) {
            startCamera()
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }

        cameraExecutor = Executors.newSingleThreadExecutor()
    }
    
    private fun setupUI() {
        binding.btnBack.setOnClickListener {
            finish()
        }
        
        // Hide system UI for immersive experience
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_FULLSCREEN
        )
    }
    
    private fun setupBarcodeScanner() {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
        barcodeScanner = BarcodeScanning.getClient(options)
    }
    
    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        
        cameraProviderFuture.addListener({
            val cameraProvider: ProcessCameraProvider = cameraProviderFuture.get()
            
            val preview = Preview.Builder()
                .build()
                .also {
                    it.setSurfaceProvider(binding.cameraPreview.surfaceProvider)
                }
            
            imageAnalyzer = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also {
                    it.setAnalyzer(cameraExecutor, QRCodeAnalyzer { qrCode ->
                        if (isScanning) {
                            handleQRCodeDetected(qrCode)
                        }
                    })
                }
            
            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
            
            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this, cameraSelector, preview, imageAnalyzer
                )
            } catch (exc: Exception) {
                Log.e(TAG, "Use case binding failed", exc)
                showError("Failed to start camera")
            }
            
        }, ContextCompat.getMainExecutor(this))
    }
    
    private fun handleQRCodeDetected(qrCode: String) {
        isScanning = false
        runOnUiThread {
            binding.scannerStatus.text = "QR Code detected!"
            binding.scannerStatus.visibility = View.VISIBLE
            binding.scannerProgress.visibility = View.VISIBLE
            
            // Simulate processing time
            binding.scannerStatus.postDelayed({
                processQRCode(qrCode)
            }, 1000)
        }
    }
    
    private fun processQRCode(qrCode: String) {
        Log.d(TAG, "QR Code detected: $qrCode")

        runOnUiThread {
            binding.scannerStatus.text = "Authenticating..."
            binding.scannerProgress.visibility = View.VISIBLE
        }

        // Use authentication manager to handle the QR code
        lifecycleScope.launch {
            try {
                val authResult = authManager.authenticateWithQRCode(qrCode)

                runOnUiThread {
                    if (authResult.success) {
                        binding.scannerStatus.text = "Authentication successful!"
                        binding.scannerProgress.visibility = View.GONE

                        // Start file browser activity
                        val intent = Intent(this@QRScannerActivity, FileBrowserActivity::class.java).apply {
                            putExtra("user_email", authResult.userEmail)
                        }
                        startActivity(intent)
                        @Suppress("DEPRECATION")
                        overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
                        finish()
                    } else {
                        showError(authResult.errorMessage ?: "Authentication failed")
                        resetScanner()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    showError("Authentication error: ${e.message}")
                    resetScanner()
                }
            }
        }
    }
    
    // Removed isValidGoogleDriveAuthUrl as it's now handled by AuthenticationManager
    
    private fun resetScanner() {
        runOnUiThread {
            binding.scannerStatus.visibility = View.GONE
            binding.scannerProgress.visibility = View.GONE
            isScanning = true
        }
    }
    
    private fun showError(message: String) {
        runOnUiThread {
            binding.scannerStatus.text = message
            binding.scannerStatus.visibility = View.VISIBLE
            binding.scannerProgress.visibility = View.GONE

            // Show contextual guidance
            val guidance = userGuidance.getContextualGuidance(UserGuidance.GuidanceContext.QR_SCAN_FAILED)
            if (guidance != null) {
                showGuidanceDialog(guidance)
            } else {
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
            }
        }
    }
    
    private fun showPermissionDeniedMessage() {
        binding.scannerStatus.text = getString(R.string.scanner_permission_required)
        binding.scannerStatus.visibility = View.VISIBLE

        // Show specific guidance for permission denial
        val guidance = userGuidance.getContextualGuidance(UserGuidance.GuidanceContext.CAMERA_PERMISSION_DENIED)
        if (guidance != null) {
            showGuidanceDialog(guidance)
        }
    }

    private fun showScanningTips() {
        val tips = userGuidance.getQRScanningTips()
        if (tips.isNotEmpty()) {
            // Show the first tip as a toast for now
            // In a more sophisticated implementation, you could show a tutorial overlay
            Toast.makeText(this, tips.first().message, Toast.LENGTH_LONG).show()
            userGuidance.markQRScanTipsShown()
        }
    }

    private fun showGuidanceDialog(guidance: UserGuidance.GuidanceMessage) {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(guidance.title)
            .setMessage(guidance.message)
            .setPositiveButton(guidance.actionText ?: "OK") { dialog, _ ->
                dialog.dismiss()
                if (guidance.actionText == "Retry") {
                    resetScanner()
                }
            }
            .show()
    }
    
    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
        ContextCompat.checkSelfPermission(baseContext, it) == PackageManager.PERMISSION_GRANTED
    }
    
    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
        barcodeScanner.close()
    }
    
    private inner class QRCodeAnalyzer(private val onQRCodeDetected: (String) -> Unit) : ImageAnalysis.Analyzer {
        
        override fun analyze(imageProxy: ImageProxy) {
            val mediaImage = imageProxy.image
            if (mediaImage != null && isScanning) {
                val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                
                barcodeScanner.process(image)
                    .addOnSuccessListener { barcodes ->
                        for (barcode in barcodes) {
                            barcode.rawValue?.let { qrCode ->
                                onQRCodeDetected(qrCode)
                                return@addOnSuccessListener
                            }
                        }
                    }
                    .addOnFailureListener {
                        Log.e(TAG, "Barcode scanning failed", it)
                    }
                    .addOnCompleteListener {
                        imageProxy.close()
                    }
            } else {
                imageProxy.close()
            }
        }
    }
}
