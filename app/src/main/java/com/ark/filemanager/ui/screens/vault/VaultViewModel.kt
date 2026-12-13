package com.ark.filemanager.ui.screens.vault

import android.app.Application
import android.graphics.Bitmap
import android.os.Environment
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ark.filemanager.vault.VaultImageDecoder
import com.ark.filemanager.vault.VaultItem
import com.ark.filemanager.vault.VaultRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ─── Vault State Machine ───────────────────────────────────────────────────────
sealed class VaultState {
    object Loading                              : VaultState()
    object NotSetUp                             : VaultState()
    object SetupPin                             : VaultState()
    data class SetupConfirm(val firstPin: String) : VaultState()
    object SetupBiometric                       : VaultState()
    object Locked                               : VaultState()
    data class Unlocked(val isDecoy: Boolean = false) : VaultState()
}

data class VaultUiState(
    val state             : VaultState      = VaultState.Loading,
    val files             : List<VaultItem>  = emptyList(),
    val isLoading         : Boolean          = false,
    val message           : String?          = null,
    val showDeleteDialog  : Boolean          = false,
    val deleteTarget      : VaultItem?       = null,
    val showExportSheet   : Boolean          = false,
    val exportTarget      : VaultItem?       = null
)

class VaultViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = VaultRepository(application)
    private val _uiState   = MutableStateFlow(VaultUiState())
    val uiState: StateFlow<VaultUiState> = _uiState.asStateFlow()

    val isBiometricSetUp: Boolean get() = repository.isBiometricEnabled()

    init { checkSetup() }

    // ─── Setup Check ──────────────────────────────────────────────────────────
    private fun checkSetup() {
        _uiState.update {
            it.copy(state = if (repository.isVaultSetUp()) VaultState.Locked else VaultState.NotSetUp)
        }
    }

    fun lock() {
        _uiState.value = VaultUiState(
            state = if (repository.isVaultSetUp()) VaultState.Locked else VaultState.NotSetUp
        )
    }

    private fun isOpen(state: VaultState): Boolean =
        state is VaultState.Unlocked && !state.isDecoy

    // ─── Setup Flow ───────────────────────────────────────────────────────────
    fun startPinSetup() = _uiState.update { it.copy(state = VaultState.SetupPin) }

    fun submitFirstPin(pin: String) =
        _uiState.update { it.copy(state = VaultState.SetupConfirm(pin)) }

    fun confirmPin(firstPin: String, secondPin: String, biometricAvailable: Boolean) {
        if (firstPin != secondPin) {
            _uiState.update { it.copy(message = "PINs don't match — try again", state = VaultState.SetupPin) }
            return
        }
        repository.setupPin(firstPin)
        _uiState.update {
            it.copy(state = if (biometricAvailable) VaultState.SetupBiometric else VaultState.Unlocked())
        }
        if (!biometricAvailable) loadFiles()
    }

    fun enableBiometricAndUnlock() {
        repository.enableBiometric()
        _uiState.update { it.copy(state = VaultState.Unlocked()) }
        loadFiles()
    }

    fun skipBiometricAndUnlock() {
        _uiState.update { it.copy(state = VaultState.Unlocked()) }
        loadFiles()
    }

    // ─── Auth ─────────────────────────────────────────────────────────────────
    fun submitPin(pin: String) {
        val correct = repository.verifyPin(pin)
        _uiState.update { it.copy(state = VaultState.Unlocked(isDecoy = !correct)) }
        if (correct) loadFiles()
        // Wrong PIN → decoy empty vault — no error shown, no real files loaded
    }

    fun onBiometricSuccess() {
        _uiState.update { it.copy(state = VaultState.Unlocked(isDecoy = false)) }
        loadFiles()
    }

    // ─── Files ────────────────────────────────────────────────────────────────
    private fun loadFiles() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true) }
            val files = repository.listFiles()
            _uiState.update {
                it.copy(files = if (isOpen(it.state)) files else emptyList(), isLoading = false)
            }
        }
    }

    suspend fun loadImage(item: VaultItem): Bitmap? = withContext(Dispatchers.IO) {
        if (isOpen(_uiState.value.state)) VaultImageDecoder.decode(item) else null
    }

    fun importFileFromUri(uri: android.net.Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true) }
            val ok = repository.importFromUri(uri)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    message   = if (ok) "File moved to vault" else "Import failed"
                )
            }
            if (ok) loadFiles()
        }
    }

    fun importFileFromPath(file: com.ark.filemanager.data.model.FileItem) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true) }
            val ok = repository.importFromFile(file)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    message   = if (ok) "${file.name} moved to vault" else "Import failed"
                )
            }
            if (ok) loadFiles()
        }
    }

    fun exportFile(item: VaultItem) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(showExportSheet = false, exportTarget = null, isLoading = true) }
            val dest = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val ok   = repository.exportFile(item, dest)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    message   = if (ok) "${item.originalName} moved to Downloads" else "Export failed"
                )
            }
            if (ok) loadFiles()
        }
    }

    fun deleteFile(item: VaultItem) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteFile(item)
            _uiState.update { it.copy(showDeleteDialog = false, deleteTarget = null) }
            loadFiles()
        }
    }

    // ─── Dialog Controls ──────────────────────────────────────────────────────
    fun showDeleteConfirm(item: VaultItem) = _uiState.update { it.copy(showDeleteDialog = true,  deleteTarget  = item) }
    fun hideDeleteConfirm()                = _uiState.update { it.copy(showDeleteDialog = false, deleteTarget  = null) }
    fun showExportOptions(item: VaultItem) = _uiState.update { it.copy(showExportSheet  = true,  exportTarget  = item) }
    fun hideExportOptions()                = _uiState.update { it.copy(showExportSheet  = false, exportTarget  = null) }
    fun clearMessage()                     = _uiState.update { it.copy(message = null) }
}