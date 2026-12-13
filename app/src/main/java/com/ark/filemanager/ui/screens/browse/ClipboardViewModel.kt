package com.ark.filemanager.ui.screens.browse

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.ark.filemanager.data.model.ClipboardState
import com.ark.filemanager.data.model.FileItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Activity-scoped ViewModel so clipboard persists across
 * ALL BrowseScreen instances as user navigates through folders.
 * Instantiated once in ArkApp() and passed down through navigation.
 */
class ClipboardViewModel(application: Application) : AndroidViewModel(application) {

    private val _clipboard = MutableStateFlow(ClipboardState())
    val clipboard: StateFlow<ClipboardState> = _clipboard.asStateFlow()

    fun copy(files: List<FileItem>) {
        _clipboard.update { ClipboardState(files = files, isCut = false) }
    }

    fun cut(files: List<FileItem>) {
        _clipboard.update { ClipboardState(files = files, isCut = true) }
    }

    fun clear() {
        _clipboard.update { ClipboardState() }
    }

    // Called after a successful cut-paste to clear the clipboard
    fun clearAfterCut() {
        if (_clipboard.value.isCut) clear()
    }
}