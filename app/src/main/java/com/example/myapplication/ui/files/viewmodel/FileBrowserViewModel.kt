package com.example.myapplication.ui.files.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.repository.GoogleDriveRepository
import com.example.myapplication.ui.files.model.DriveFile
import kotlinx.coroutines.launch

class FileBrowserViewModel(application: Application) : AndroidViewModel(application) {
    
    private val repository = GoogleDriveRepository(application)
    
    private val _files = MutableLiveData<List<DriveFile>>()
    val files: LiveData<List<DriveFile>> = _files
    
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading
    
    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error
    
    // Authentication is now handled by AuthenticationManager
    
    private val _currentPath = MutableLiveData<List<DriveFile>>()
    val currentPath: LiveData<List<DriveFile>> = _currentPath
    
    private var currentFolderId: String? = null
    private val navigationStack = mutableListOf<DriveFile>()

    init {
        _currentPath.value = emptyList()
    }
    
    fun loadFiles(folderId: String? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            
            try {
                val fileList = repository.listFiles(folderId)
                _files.value = fileList
                currentFolderId = folderId
            } catch (e: Exception) {
                _error.value = "Failed to load files: ${e.message}"
                _files.value = emptyList()
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun refreshFiles() {
        loadFiles(currentFolderId)
    }
    
    fun retryLoadFiles() {
        _error.value = null
        loadFiles(currentFolderId)
    }
    
    fun navigateToFolder(folderId: String) {
        // Find the folder in current files list to add to navigation stack
        val folder = _files.value?.find { it.id == folderId && it.isFolder }
        if (folder != null) {
            navigationStack.add(folder)
            _currentPath.value = navigationStack.toList()
            loadFiles(folderId)
        }
    }
    
    fun navigateBack(): Boolean {
        return if (navigationStack.isNotEmpty()) {
            navigationStack.removeLastOrNull()
            _currentPath.value = navigationStack.toList()
            
            val parentFolderId = navigationStack.lastOrNull()?.id
            loadFiles(parentFolderId)
            true
        } else {
            false
        }
    }
    
    fun canNavigateBack(): Boolean {
        return navigationStack.isNotEmpty()
    }
    
    fun navigateToBreadcrumb(index: Int) {
        if (index < navigationStack.size) {
            // Remove all items after the selected index
            while (navigationStack.size > index + 1) {
                navigationStack.removeLastOrNull()
            }
            _currentPath.value = navigationStack.toList()
            
            val targetFolderId = if (index >= 0) navigationStack[index].id else null
            loadFiles(targetFolderId)
        }
    }
    
    fun searchFiles(query: String) {
        if (query.isBlank()) {
            loadFiles(currentFolderId)
            return
        }
        
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            
            try {
                val searchResults = repository.searchFiles(query, currentFolderId)
                _files.value = searchResults
            } catch (e: Exception) {
                _error.value = "Search failed: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun openFile(file: DriveFile) {
        viewModelScope.launch {
            try {
                repository.openFile(file)
            } catch (e: Exception) {
                _error.value = "Failed to open file: ${e.message}"
            }
        }
    }
    
    fun downloadFile(file: DriveFile) {
        viewModelScope.launch {
            try {
                repository.downloadFile(file)
            } catch (e: Exception) {
                _error.value = "Failed to download file: ${e.message}"
            }
        }
    }
}
