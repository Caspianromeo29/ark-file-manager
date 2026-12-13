package com.ark.filemanager.ui.screens.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ark.filemanager.data.model.*
import com.ark.filemanager.data.repository.FileRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class HomeUiState(
    val storageInfo: StorageInfo = StorageInfo(),
    val recentFiles: List<FileItem> = emptyList(),
    val quickFolders: List<QuickFolder> = emptyList(),
    val categories: List<StorageCategory> = emptyList(),
    val isLoading: Boolean = true,
    val showStorageSheet: Boolean = false,
    val error: String? = null,
    val selectedRecentFiles: Set<String> = emptySet()
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = FileRepository(application)
    private val _uiState   = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init { loadHomeData() }

    fun loadHomeData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val storageInfo  = repository.getStorageInfo()
                val quickFolders = repository.getQuickFolders()
                val recentFiles  = repository.getRecentFiles(limit = 20)
                val categories   = repository.getStorageCategories()
                _uiState.update {
                    it.copy(
                        storageInfo  = storageInfo,
                        quickFolders = quickFolders,
                        recentFiles  = recentFiles,
                        categories   = categories,
                        isLoading    = false
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    fun showStorageSheet() = _uiState.update { it.copy(showStorageSheet = true) }
    fun hideStorageSheet() = _uiState.update { it.copy(showStorageSheet = false) }
    fun refresh()          = loadHomeData()

    fun toggleRecentSelection(file: FileItem) {
        val sel = _uiState.value.selectedRecentFiles.toMutableSet()
        if (sel.contains(file.path)) sel.remove(file.path) else sel.add(file.path)
        _uiState.update { it.copy(selectedRecentFiles = sel) }
    }

    fun clearRecentSelection() = _uiState.update { it.copy(selectedRecentFiles = emptySet()) }

    fun deleteSelectedRecent() {
        viewModelScope.launch {
            val toDelete = _uiState.value.recentFiles
                .filter { _uiState.value.selectedRecentFiles.contains(it.path) }
            repository.deleteFiles(toDelete)
            clearRecentSelection()
            loadHomeData()
        }
    }
}