package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import com.example.myapplication.databinding.ActivityMainBinding
import com.example.myapplication.ui.qr.QRGeneratorActivity
import com.example.myapplication.ui.files.FileBrowserActivity
import com.example.myapplication.ui.help.HelpActivity

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Keep screen on for classroom display
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
    }

    private fun setupUI() {
        // Set up toolbar
        setSupportActionBar(binding.toolbar)

        // Generate QR Code button click (for classroom display)
        binding.btnScanQr.setOnClickListener {
            startQRGenerator()
        }

        // Browse Files button click (direct access)
        binding.btnBrowseFiles?.setOnClickListener {
            startFileBrowser()
        }

        // Help button click
        binding.btnHelp.setOnClickListener {
            showHelpDialog()
        }
    }

    private fun startQRGenerator() {
        val intent = Intent(this, QRGeneratorActivity::class.java)
        startActivity(intent)
        @Suppress("DEPRECATION")
        overridePendingTransition(R.anim.slide_in_right, R.anim.fade_out)
    }

    private fun startFileBrowser() {
        val intent = Intent(this, FileBrowserActivity::class.java).apply {
            putExtra("user_email", "teacher@school.edu")
            putExtra("access_mode", "direct")
        }
        startActivity(intent)
        @Suppress("DEPRECATION")
        overridePendingTransition(R.anim.slide_in_right, R.anim.fade_out)
    }

    private fun showHelpDialog() {
        val intent = Intent(this, HelpActivity::class.java)
        startActivity(intent)
        @Suppress("DEPRECATION")
        overridePendingTransition(R.anim.slide_in_right, R.anim.fade_out)
    }

}