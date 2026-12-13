package com.ark.filemanager.ui.screens.browse

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ark.filemanager.data.model.*
import com.ark.filemanager.data.repository.FileRepository
import com.ark.filemanager.utils.ScopedStorageHelper
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class SafState {
    NONE,
    NEEDS_PERMISSION
}
data class BrowseUiState(
    val currentPath: String = "",
    val files: List<FileItem> = emptyList(),
    val selectedFiles: Set<String> = emptySet(),
    val isLoading: Boolean = true,
    val isGridView: Boolean = false,
    val sortBy: SortBy = SortBy.NAME,
    val sortOrder: SortOrder = SortOrder.ASCENDING,
    val showHidden: Boolean = false,
    val error: String? = null,
    val operationInProgress: Boolean = false,
    val showCreateFolderDialog: Boolean = false,
    val showRenameDialog: Boolean = false,
    val showDeleteDialog: Boolean = false,
    val showSortSheet: Boolean = false,
    val renameTarget: FileItem? = null,
    val operationMessage: String? = null,
    val safState: SafState = SafState.NONE,
    val isDataPath: Boolean = true
) {
    val isSelectionMode: Boolean get() = selectedFiles.isNotEmpty()
    val selectedCount: Int get() = selectedFiles.size
    val breadcrumbs: List<String>
        get() {
            val root = "/storage/emulated/0"
            val relativePath = currentPath.removePrefix(root)
            val parts = relativePath.split("/").filter { it.isNotEmpty() }
            return listOf("Internal") + parts
        }
}

class BrowseViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = FileRepository(application)
    private val _uiState   = MutableStateFlow(BrowseUiState())
    val uiState: StateFlow<BrowseUiState> = _uiState.asStateFlow()

    // ─── Load Path ────────────────────────────────────────────────────────────
    fun loadPath(path: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(currentPath = path, isLoading = true, error = null, safState = SafState.NONE) }

            val isRestricted = ScopedStorageHelper.isRestrictedPath(path)
            val isDataPath   = ScopedStorageHelper.isAndroidDataPath(path)

            if (isRestricted) {
                val hasAccess = ScopedStorageHelper.hasAccessForPath(getApplication(), path)

                if (isRestricted) {
                    // Android/data and Android/obb — launch DocumentsUI
                    // Android's own system UI handles browsing with elevated privileges
                    // We don't list files inside Ark for these folders
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            safState = SafState.NEEDS_PERMISSION,
                            isDataPath = isDataPath
                        )
                    }
                    return@launch
                }
            }

            // Normal path — standard File API
            try {
                val files = repository.listFiles(
                    path       = path,
                    sortBy     = _uiState.value.sortBy,
                    sortOrder  = _uiState.value.sortOrder,
                    showHidden = _uiState.value.showHidden
                )
                _uiState.update {
                    it.copy(files = files, isLoading = false, safState = SafState.NONE)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, error = e.message ?: "Could not read folder")
                }
            }
        }
    }

    // ─── Called after user grants SAF permission via system picker ─────────────
    // This is the key function — saves URI and reloads path
    // Files will now show inside Ark via DocumentFile
    fun onSafPermissionGranted(uri: Uri, isData: Boolean) {
        val context = getApplication<Application>()
        if (isData) ScopedStorageHelper.saveAndroidDataUri(context, uri)
        else ScopedStorageHelper.saveAndroidObbUri(context, uri)
        _uiState.update { it.copy(safState = SafState.NEEDS_PERMISSION) }
        // Reload — now DocumentFile will list the files inside Ark
        loadPath(_uiState.value.currentPath)
    }

    // ─── View Options ─────────────────────────────────────────────────────────
    fun toggleViewMode() = _uiState.update { it.copy(isGridView = !it.isGridView) }

    fun toggleShowHidden() {
        _uiState.update { it.copy(showHidden = !it.showHidden) }
        loadPath(_uiState.value.currentPath)
    }

    fun setSortBy(sortBy: SortBy) {
        _uiState.update { it.copy(sortBy = sortBy, showSortSheet = false) }
        loadPath(_uiState.value.currentPath)
    }

    fun toggleSortOrder() {
        val newOrder = if (_uiState.value.sortOrder == SortOrder.ASCENDING)
            SortOrder.DESCENDING else SortOrder.ASCENDING
        _uiState.update { it.copy(sortOrder = newOrder) }
        loadPath(_uiState.value.currentPath)
    }

    // ─── Selection ────────────────────────────────────────────────────────────
    fun toggleSelection(file: FileItem) {
        val sel = _uiState.value.selectedFiles.toMutableSet()
        if (sel.contains(file.path)) sel.remove(file.path) else sel.add(file.path)
        _uiState.update { it.copy(selectedFiles = sel) }
    }

    fun selectAll() = _uiState.update {
        it.copy(selectedFiles = it.files.map { f -> f.path }.toSet())
    }

    fun clearSelection() = _uiState.update { it.copy(selectedFiles = emptySet()) }

    fun getSelectedFileItems(): List<FileItem> =
        _uiState.value.files.filter { _uiState.value.selectedFiles.contains(it.path) }

    // ─── Paste ────────────────────────────────────────────────────────────────
    fun paste(clipboardViewModel: ClipboardViewModel) {
        val clip = clipboardViewModel.clipboard.value
        if (clip.isEmpty) return
        viewModelScope.launch {
            _uiState.update { it.copy(operationInProgress = true) }
            try {
                val result = if (clip.isCut) {
                    repository.moveFiles(clip.files, _uiState.value.currentPath)
                } else {
                    repository.copyFiles(clip.files, _uiState.value.currentPath)
                }
                when (result) {
                    is FileOperationResult.Success -> {
                        clipboardViewModel.clearAfterCut()
                        _uiState.update {
                            it.copy(operationMessage = "Pasted ${clip.files.size} item(s) successfully")
                        }
                    }
                    is FileOperationResult.Error ->
                        _uiState.update { it.copy(error = result.message) }
                    else -> {}
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message) }
            } finally {
                _uiState.update { it.copy(operationInProgress = false) }
                loadPath(_uiState.value.currentPath)
            }
        }
    }

    // ─── File Operations ──────────────────────────────────────────────────────
    fun deleteSelected() {
        viewModelScope.launch {
            _uiState.update { it.copy(operationInProgress = true, showDeleteDialog = false) }
            repository.deleteFiles(getSelectedFileItems())
            _uiState.update { it.copy(operationInProgress = false) }
            clearSelection()
            loadPath(_uiState.value.currentPath)
        }
    }

    fun renameFile(newName: String) {
        val target = _uiState.value.renameTarget ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(operationInProgress = true, showRenameDialog = false) }
            repository.renameFile(target, newName)
            _uiState.update { it.copy(operationInProgress = false, renameTarget = null) }
            loadPath(_uiState.value.currentPath)
        }
    }

    fun createFolder(name: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(operationInProgress = true, showCreateFolderDialog = false) }
            repository.createFolder(_uiState.value.currentPath, name)
            _uiState.update { it.copy(operationInProgress = false) }
            loadPath(_uiState.value.currentPath)
        }
    }

    // ─── Dialog Controls ──────────────────────────────────────────────────────
    fun showCreateFolder()           = _uiState.update { it.copy(showCreateFolderDialog = true) }
    fun hideCreateFolder()           = _uiState.update { it.copy(showCreateFolderDialog = false) }
    fun showRename(file: FileItem)   = _uiState.update { it.copy(showRenameDialog = true, renameTarget = file) }
    fun hideRename()                 = _uiState.update { it.copy(showRenameDialog = false, renameTarget = null) }
    fun showDeleteDialog()           = _uiState.update { it.copy(showDeleteDialog = true) }
    fun hideDeleteDialog()           = _uiState.update { it.copy(showDeleteDialog = false) }
    fun showSortSheet()              = _uiState.update { it.copy(showSortSheet = true) }
    fun hideSortSheet()              = _uiState.update { it.copy(showSortSheet = false) }
    fun clearMessage()               = _uiState.update { it.copy(operationMessage = null) }
}