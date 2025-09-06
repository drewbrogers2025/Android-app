package com.example.myapplication.ui.files

import android.os.Bundle
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.myapplication.R
import com.example.myapplication.auth.AuthenticationManager
import com.example.myapplication.databinding.ActivityFileBrowserBinding
import com.example.myapplication.ui.files.adapter.FileAdapter
import com.example.myapplication.ui.files.decoration.GridSpacingItemDecoration
import com.example.myapplication.ui.files.model.DriveFile
import com.example.myapplication.ui.files.viewmodel.FileBrowserViewModel
import com.example.myapplication.utils.ErrorHandler
import com.example.myapplication.utils.OfflineManager
import com.example.myapplication.utils.UserGuidance
import kotlinx.coroutines.launch

class FileBrowserActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityFileBrowserBinding
    private lateinit var viewModel: FileBrowserViewModel
    private lateinit var fileAdapter: FileAdapter
    private lateinit var authManager: AuthenticationManager
    private lateinit var offlineManager: OfflineManager
    private lateinit var userGuidance: UserGuidance
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFileBrowserBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        // Initialize managers
        authManager = AuthenticationManager(this)
        offlineManager = OfflineManager(this)
        userGuidance = UserGuidance(this)

        setupViewModel()
        setupUI()
        setupRecyclerView()
        observeViewModel()

        // Check authentication status and network
        checkAuthenticationAndLoadFiles()

        // Start session monitoring
        startSessionMonitoring()

        // Show file browser tips for first-time users
        if (userGuidance.shouldShowFileBrowserTips()) {
            showFileBrowserTips()
        }
    }
    
    private fun setupViewModel() {
        viewModel = ViewModelProvider(this)[FileBrowserViewModel::class.java]
    }
    
    private fun setupUI() {
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
        
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.refreshFiles()
        }
        
        binding.btnRetry.setOnClickListener {
            viewModel.retryLoadFiles()
        }
        
        // Search functionality
        binding.searchInput.setOnEditorActionListener { _, _, _ ->
            val query = binding.searchInput.text.toString().trim()
            viewModel.searchFiles(query)
            true
        }
    }
    
    private fun setupRecyclerView() {
        fileAdapter = FileAdapter(
            onFileClick = { file ->
                if (file.isFolder) {
                    viewModel.navigateToFolder(file.id)
                } else {
                    viewModel.openFile(file)
                }
            },
            onMoreClick = { file ->
                showFileOptions(file)
            }
        )
        
        // Use adaptive grid layout based on screen size
        val spanCount = when {
            resources.configuration.screenWidthDp >= 1200 -> 3  // Very large displays
            resources.configuration.screenWidthDp >= 800 -> 2   // Large tablets
            resources.configuration.screenWidthDp >= 600 -> 2   // Small tablets
            else -> 1  // Phones
        }

        val layoutManager = GridLayoutManager(this, spanCount)
        binding.filesRecyclerView.layoutManager = layoutManager
        binding.filesRecyclerView.adapter = fileAdapter

        // Add item spacing for better visual separation on large displays
        val spacing = resources.getDimensionPixelSize(R.dimen.margin_small)
        binding.filesRecyclerView.addItemDecoration(
            GridSpacingItemDecoration(spanCount, spacing, true)
        )
    }
    
    private fun observeViewModel() {
        viewModel.files.observe(this) { files ->
            fileAdapter.submitList(files)
            updateEmptyState(files.isEmpty())
        }
        
        viewModel.isLoading.observe(this) { isLoading ->
            binding.swipeRefresh.isRefreshing = isLoading
            updateLoadingState(isLoading)
        }
        
        viewModel.error.observe(this) { error ->
            if (error != null) {
                showError(error)
                updateErrorState(true)
            } else {
                updateErrorState(false)
            }
        }
        
        // Authentication status is now handled by AuthenticationManager
        
        viewModel.currentPath.observe(this) { path ->
            updateBreadcrumb(path)
        }
    }
    
    private fun updateLoadingState(isLoading: Boolean) {
        if (isLoading && fileAdapter.itemCount == 0) {
            binding.loadingState.visibility = View.VISIBLE
            binding.loadingState.startAnimation(
                AnimationUtils.loadAnimation(this, R.anim.fade_in)
            )
        } else {
            binding.loadingState.startAnimation(
                AnimationUtils.loadAnimation(this, R.anim.fade_out)
            )
            binding.loadingState.visibility = View.GONE
        }
    }
    
    private fun updateEmptyState(isEmpty: Boolean) {
        if (isEmpty && !viewModel.isLoading.value!!) {
            binding.emptyState.visibility = View.VISIBLE
            binding.emptyState.startAnimation(
                AnimationUtils.loadAnimation(this, R.anim.fade_in)
            )
        } else {
            binding.emptyState.visibility = View.GONE
        }
    }
    
    private fun updateErrorState(hasError: Boolean) {
        if (hasError) {
            binding.errorState.visibility = View.VISIBLE
            binding.errorState.startAnimation(
                AnimationUtils.loadAnimation(this, R.anim.fade_in)
            )
            binding.filesRecyclerView.visibility = View.GONE
        } else {
            binding.errorState.visibility = View.GONE
            binding.filesRecyclerView.visibility = View.VISIBLE
        }
    }
    
    private fun updateBreadcrumb(path: List<DriveFile>) {
        binding.breadcrumbContainer.removeAllViews()
        
        for (i in path.indices) {
            val folder = path[i]
            val breadcrumbView = layoutInflater.inflate(
                R.layout.item_breadcrumb, 
                binding.breadcrumbContainer, 
                false
            )
            
            // Set folder name and click listener
            // Implementation would depend on breadcrumb item layout
            
            binding.breadcrumbContainer.addView(breadcrumbView)
        }
    }
    
    private fun showFileOptions(file: DriveFile) {
        // Show bottom sheet or dialog with file options
        // For now, just show a toast
        Toast.makeText(this, "Options for ${file.name}", Toast.LENGTH_SHORT).show()
    }
    
    private fun showError(message: String) {
        // Try to provide more helpful error information
        val errorInfo = try {
            val exception = Exception(message)
            ErrorHandler.handleError(this, exception)
        } catch (e: Exception) {
            ErrorHandler.ErrorInfo(
                title = "Error",
                message = message,
                isRetryable = true
            )
        }

        showErrorDialog(errorInfo)
    }

    private fun showErrorDialog(errorInfo: ErrorHandler.ErrorInfo) {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(errorInfo.title)
            .setMessage(errorInfo.message)
            .setPositiveButton(errorInfo.actionText ?: "OK") { dialog, _ ->
                dialog.dismiss()
                if (errorInfo.isRetryable && errorInfo.actionText == getString(R.string.retry)) {
                    viewModel.retryLoadFiles()
                }
            }
            .show()
    }

    private fun showFileBrowserTips() {
        val tips = userGuidance.getFileBrowserTips()
        if (tips.isNotEmpty()) {
            // Show the first tip
            Toast.makeText(this, tips.first().message, Toast.LENGTH_LONG).show()
            userGuidance.markFileBrowserTipsShown()
        }
    }
    
    private fun showStatus(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
    
    private fun checkAuthenticationAndLoadFiles() {
        if (authManager.isAuthenticated()) {
            val userEmail = authManager.getUserEmail()
            showStatus("Welcome back, $userEmail!")

            // Update toolbar subtitle with user info
            binding.toolbar.subtitle = userEmail

            viewModel.loadFiles()
        } else {
            showError("Authentication expired. Please scan QR code again.")
            finish()
        }
    }

    private fun startSessionMonitoring() {
        lifecycleScope.launch {
            while (authManager.isAuthenticated()) {
                val timeRemaining = authManager.getTimeUntilExpiry()

                // Show warning when 10 minutes remaining
                if (timeRemaining in 1..600000) { // 10 minutes in milliseconds
                    val timeFormatted = authManager.formatTimeRemaining(timeRemaining)
                    showStatus("Session expires in $timeFormatted")
                }

                // Auto-refresh token if needed
                authManager.refreshTokenIfNeeded()

                // Check every minute
                kotlinx.coroutines.delay(60000)
            }

            // Session expired
            showError("Session expired. Please scan QR code again.")
            finish()
        }
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (viewModel.canNavigateBack()) {
            viewModel.navigateBack()
        } else {
            super.onBackPressed()
        }
    }
}
