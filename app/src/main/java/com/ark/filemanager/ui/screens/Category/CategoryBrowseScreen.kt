package com.ark.filemanager.ui.screens.category

import android.app.Application
import android.os.Environment
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ark.filemanager.data.model.*
import com.ark.filemanager.data.repository.FileRepository
import com.ark.filemanager.ui.screens.browse.ClipboardViewModel
import com.ark.filemanager.ui.screens.home.fileTypeColor
import com.ark.filemanager.ui.screens.home.fileTypeIcon
import com.ark.filemanager.ui.theme.*
import com.ark.filemanager.utils.FileUtils
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest

// ─── UiState ──────────────────────────────────────────────────────────────────
data class CategoryUiState(
    val files: List<FileItem> = emptyList(),
    val selectedFiles: Set<String> = emptySet(),
    val isLoading: Boolean = true,
    val fileType: FileType = FileType.OTHER,
    val operationInProgress: Boolean = false,
    val showDeleteDialog: Boolean = false,
    val operationMessage: String? = null
) {
    val isSelectionMode: Boolean get() = selectedFiles.isNotEmpty()
    val selectedCount: Int get() = selectedFiles.size
}

// ─── ViewModel ────────────────────────────────────────────────────────────────
class CategoryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = FileRepository(application)
    private val _uiState   = MutableStateFlow(CategoryUiState())
    val uiState: StateFlow<CategoryUiState> = _uiState.asStateFlow()

    fun loadCategory(fileType: FileType) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, fileType = fileType) }
            val root    = File(Environment.getExternalStorageDirectory().absolutePath)
            val results = mutableListOf<FileItem>()
            scanForType(root, fileType, results, maxDepth = 8)
            _uiState.update { it.copy(files = results.sortedByDescending { f -> f.lastModified }, isLoading = false) }
        }
    }

    private fun scanForType(dir: File, targetType: FileType, results: MutableList<FileItem>, maxDepth: Int) {
        if (maxDepth == 0 || !dir.canRead()) return
        try {
            dir.listFiles()?.forEach { file ->
                if (file.isFile && !file.name.startsWith(".")) {
                    if (FileType.fromExtension(file.extension) == targetType) {
                        results.add(FileItem.fromFile(file))
                    }
                } else if (file.isDirectory && !file.name.startsWith(".")) {
                    scanForType(file, targetType, results, maxDepth - 1)
                }
            }
        } catch (_: Exception) {}
    }

    // ─── Selection ────────────────────────────────────────────────────────────
    fun toggleSelection(file: FileItem) {
        val sel = _uiState.value.selectedFiles.toMutableSet()
        if (sel.contains(file.path)) sel.remove(file.path) else sel.add(file.path)
        _uiState.update { it.copy(selectedFiles = sel) }
    }

    fun selectAll()      = _uiState.update { it.copy(selectedFiles = it.files.map { f -> f.path }.toSet()) }
    fun clearSelection() = _uiState.update { it.copy(selectedFiles = emptySet()) }

    fun getSelectedItems(): List<FileItem> =
        _uiState.value.files.filter { _uiState.value.selectedFiles.contains(it.path) }

    // ─── Copy / Cut ───────────────────────────────────────────────────────────
    fun copySelected(clipboardViewModel: ClipboardViewModel) {
        clipboardViewModel.copy(getSelectedItems())
        clearSelection()
        _uiState.update { it.copy(operationMessage = "Copied ${_uiState.value.selectedCount} item(s)") }
    }

    fun cutSelected(clipboardViewModel: ClipboardViewModel) {
        clipboardViewModel.cut(getSelectedItems())
        clearSelection()
        _uiState.update { it.copy(operationMessage = "Cut ${_uiState.value.selectedCount} item(s) — navigate to destination and paste") }
    }

    // ─── Delete ───────────────────────────────────────────────────────────────
    fun deleteSelected() {
        viewModelScope.launch {
            _uiState.update { it.copy(operationInProgress = true, showDeleteDialog = false) }
            repository.deleteFiles(getSelectedItems())
            clearSelection()
            _uiState.update { it.copy(operationInProgress = false, operationMessage = "Deleted successfully") }
            loadCategory(_uiState.value.fileType)
        }
    }

    fun showDeleteDialog()  = _uiState.update { it.copy(showDeleteDialog = true) }
    fun hideDeleteDialog()  = _uiState.update { it.copy(showDeleteDialog = false) }
    fun clearMessage()      = _uiState.update { it.copy(operationMessage = null) }
}

// ─── Category label ───────────────────────────────────────────────────────────
fun categoryLabel(fileType: FileType): String = when (fileType) {
    FileType.IMAGE    -> "Images"
    FileType.VIDEO    -> "Videos"
    FileType.AUDIO    -> "Audio"
    FileType.DOCUMENT -> "Documents"
    FileType.APK      -> "APKs"
    FileType.ARCHIVE  -> "Archives"
    FileType.FOLDER   -> "Folders"
    FileType.OTHER    -> "Other Files"
}

// ─── Screen ───────────────────────────────────────────────────────────────────
@Composable
fun CategoryBrowseScreen(
    fileType: FileType,
    viewModel: CategoryViewModel = viewModel(),
    clipboardViewModel: ClipboardViewModel,
    onNavigateUp: () -> Unit,
    onOpenFile: (FileItem) -> Unit,
    onOpenImageViewer: (List<FileItem>, Int) -> Unit = { _, _ -> }
) {
    val uiState        by viewModel.uiState.collectAsStateWithLifecycle()
    val clipboardState by clipboardViewModel.clipboard.collectAsStateWithLifecycle()
    val context        = LocalContext.current
    val haptic         = LocalHapticFeedback.current
    val snackbarHost   = remember { SnackbarHostState() }

    LaunchedEffect(fileType) { viewModel.loadCategory(fileType) }

    LaunchedEffect(uiState.operationMessage) {
        uiState.operationMessage?.let {
            snackbarHost.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        containerColor = Dark1,
        snackbarHost   = { SnackbarHost(snackbarHost) },
        topBar = {
            CategoryTopBar(
                uiState          = uiState,
                fileType         = fileType,
                onNavigateUp     = onNavigateUp,
                onSelectAll      = viewModel::selectAll,
                onClearSelection = viewModel::clearSelection,
                onCopy           = { viewModel.copySelected(clipboardViewModel) },
                onCut            = { viewModel.cutSelected(clipboardViewModel) },
                onDelete         = viewModel::showDeleteDialog
            )
        },
        floatingActionButton = {
            // Paste FAB — shows when clipboard has items
            AnimatedVisibility(
                visible = !clipboardState.isEmpty,
                enter   = scaleIn() + fadeIn(),
                exit    = scaleOut() + fadeOut()
            ) {
                ExtendedFloatingActionButton(
                    onClick        = { /* paste not applicable in category view — navigate to Browse */ },
                    containerColor = ArkViolet,
                    icon = { Icon(Icons.Rounded.ContentPaste, null, tint = Color.White) },
                    text = {
                        Text(
                            "${clipboardState.files.size} item(s) ready — go to a folder to paste",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                )
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            when {
                uiState.isLoading  -> CategoryLoadingState()
                uiState.files.isEmpty() -> CategoryEmptyState(fileType)
                else -> LazyColumn(contentPadding = PaddingValues(top = 8.dp, bottom = 80.dp)) {
                    items(uiState.files, key = { it.path }) { file ->
                        CategoryFileRow(
                            file       = file,
                            isSelected = uiState.selectedFiles.contains(file.path),
                            onClick    = {
                                if (uiState.isSelectionMode) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.toggleSelection(file)
                                } else if (file.fileType == FileType.IMAGE) {
                                    val images = uiState.files.filter { it.fileType == FileType.IMAGE }
                                    val index  = images.indexOfFirst { it.path == file.path }
                                    onOpenImageViewer(images, index.coerceAtLeast(0))
                                } else {
                                    FileUtils.openFile(context, file)
                                }
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.toggleSelection(file)
                            },
                            onShare  = { FileUtils.shareFile(context, file) },
                            onDelete = { viewModel.toggleSelection(file); viewModel.showDeleteDialog() }
                        )
                    }
                }
            }

            // Operation overlay
            if (uiState.operationInProgress) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Dark3)) {
                        Column(Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            CircularProgressIndicator(color = ArkViolet)
                            Text("Working...", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }

    // Delete confirmation dialog
    if (uiState.showDeleteDialog) {
        AlertDialog(
            onDismissRequest = viewModel::hideDeleteDialog,
            containerColor   = Dark3,
            icon    = { Icon(Icons.Rounded.DeleteOutline, null, tint = ArkRose) },
            title   = { Text("Delete", color = TextPrimary, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) },
            text    = { Text("Delete ${uiState.selectedCount} item${if (uiState.selectedCount > 1) "s" else ""}? This cannot be undone.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                Button(onClick = viewModel::deleteSelected, colors = ButtonDefaults.buttonColors(containerColor = ArkRose), shape = RoundedCornerShape(12.dp)) {
                    Text("Delete", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::hideDeleteDialog) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}

// ─── Top Bar ──────────────────────────────────────────────────────────────────
@Composable
private fun CategoryTopBar(
    uiState: CategoryUiState,
    fileType: FileType,
    onNavigateUp: () -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onDelete: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().background(Dark2).statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedContent(targetState = uiState.isSelectionMode, label = "catbar") { selMode ->
                if (selMode) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onClearSelection) {
                            Icon(Icons.Rounded.Close, null, tint = TextPrimary)
                        }
                        Text(
                            "${uiState.selectedCount} selected",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        IconButton(onClick = onSelectAll)  { Icon(Icons.Rounded.SelectAll, null, tint = ArkViolet) }
                        IconButton(onClick = onCopy)       { Icon(Icons.Rounded.ContentCopy, null, tint = TextPrimary) }
                        IconButton(onClick = onCut)        { Icon(Icons.Rounded.ContentCut, null, tint = TextPrimary) }
                        IconButton(onClick = onDelete)     { Icon(Icons.Rounded.DeleteOutline, null, tint = ArkRose) }
                    }
                } else {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onNavigateUp) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = TextPrimary)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(categoryLabel(fileType), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = TextPrimary)
                            if (!uiState.isLoading) {
                                Text("${uiState.files.size} file${if (uiState.files.size != 1) "s" else ""}", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                            }
                        }
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(fileTypeColor(fileType)))
                        Spacer(Modifier.width(16.dp))
                    }
                }
            }
        }
        HorizontalDivider(color = DarkBorder, thickness = 0.5.dp)
    }
}

// ─── File Row ─────────────────────────────────────────────────────────────────
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CategoryFileRow(
    file: FileItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onRename: () -> Unit = {}
) {
    val bgColor    by animateColorAsState(if (isSelected) ArkViolet.copy(0.12f) else Color.Transparent, label = "bg")
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }
    val parentPath = file.file.parent?.replace("/storage/emulated/0", "~") ?: ""
    var showMenu   by remember { mutableStateOf(false) }

    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = { onLongClick(); showMenu = true })
                .background(bgColor)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isSelected) ArkViolet.copy(0.25f) else fileTypeColor(file.fileType).copy(0.15f)),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(imageVector = Icons.Rounded.CheckCircle, contentDescription = null, tint = ArkViolet, modifier = Modifier.size(26.dp))
                } else if (file.fileType == FileType.IMAGE || file.fileType == FileType.VIDEO) {
                    val ctx = LocalContext.current
                    val model = if (file.fileType == FileType.VIDEO) {
                        ImageRequest.Builder(ctx)
                            .data(file.file)
                            .decoderFactory(VideoFrameDecoder.Factory())
                            .build()
                    } else {
                        file.file
                    }
                    coil.compose.AsyncImage(
                        model = model,
                        contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))
                    )
                    if (file.fileType == FileType.VIDEO) {
                        Icon(
                            imageVector = Icons.Rounded.PlayCircle,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else {
                    Icon(imageVector = fileTypeIcon(file.fileType), contentDescription = null, tint = fileTypeColor(file.fileType), modifier = Modifier.size(26.dp))
                }
            }

            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(file.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(parentPath, style = MaterialTheme.typography.bodySmall, color = TextTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${file.formattedSize} · ${dateFormat.format(Date(file.lastModified))}", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
            }

            IconButton(onClick = { showMenu = true }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.MoreVert, null, tint = TextTertiary, modifier = Modifier.size(18.dp))
            }
        }

        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }, modifier = Modifier.background(Dark4)) {
            DropdownMenuItem(
                text = { Text("Rename", color = TextPrimary, style = MaterialTheme.typography.bodyMedium) },
                leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, null, tint = TextPrimary, modifier = Modifier.size(18.dp)) },
                onClick = { showMenu = false; onRename() }
            )
            DropdownMenuItem(
                text = { Text("Share", color = TextPrimary, style = MaterialTheme.typography.bodyMedium) },
                leadingIcon = { Icon(Icons.Rounded.Share, null, tint = TextPrimary, modifier = Modifier.size(18.dp)) },
                onClick = { showMenu = false; onShare() }
            )
        }
    }
    HorizontalDivider(modifier = Modifier.padding(start = 78.dp, end = 16.dp), color = DarkDivider, thickness = 0.5.dp)
}

// ─── Loading / Empty States ───────────────────────────────────────────────────
@Composable
private fun CategoryLoadingState() {
    LazyColumn(contentPadding = PaddingValues(16.dp)) {
        items(10) {
            val shimmer by rememberInfiniteTransition(label = "s").animateFloat(0.2f, 0.6f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "a")
            Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(DarkBorder.copy(shimmer)))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.fillMaxWidth(0.6f).height(12.dp).clip(RoundedCornerShape(6.dp)).background(DarkBorder.copy(shimmer)))
                    Box(Modifier.fillMaxWidth(0.4f).height(10.dp).clip(RoundedCornerShape(6.dp)).background(DarkBorder.copy(shimmer)))
                    Box(Modifier.fillMaxWidth(0.3f).height(9.dp).clip(RoundedCornerShape(6.dp)).background(DarkBorder.copy(shimmer)))
                }
            }
        }
    }
}

@Composable
private fun CategoryEmptyState(fileType: FileType) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(40.dp)) {
            Icon(fileTypeIcon(fileType), null, tint = TextTertiary, modifier = Modifier.size(64.dp))
            Text("No ${categoryLabel(fileType).lowercase()} found", color = TextPrimary, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Text("Files will appear here once they are on your device", color = TextTertiary, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        }
    }
}