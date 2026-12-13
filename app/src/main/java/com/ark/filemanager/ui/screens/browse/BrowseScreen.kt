package com.ark.filemanager.ui.screens.browse

import android.net.Uri
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ark.filemanager.data.model.*
import com.ark.filemanager.ui.screens.home.fileTypeColor
import com.ark.filemanager.ui.screens.home.fileTypeIcon
import com.ark.filemanager.ui.theme.*
import com.ark.filemanager.utils.FileUtils
import com.ark.filemanager.utils.ScopedStorageHelper
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import java.text.SimpleDateFormat
import java.util.*


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseScreen(
    path: String,
    viewModel: BrowseViewModel = viewModel(),
    clipboardViewModel: ClipboardViewModel,
    onNavigateUp: () -> Unit,
    onNavigateToPath: (String) -> Unit,
    onNavigateToSearch: () -> Unit,
    onOpenImageViewer: (images: List<com.ark.filemanager.data.model.FileItem>, startIndex: Int) -> Unit = { _, _ -> },
    onMoveToVault: ((FileItem) -> Unit)? = null
) {
    val uiState        by viewModel.uiState.collectAsStateWithLifecycle()
    val clipboardState by clipboardViewModel.clipboard.collectAsStateWithLifecycle()
    val haptic         = LocalHapticFeedback.current
    val context        = LocalContext.current
    val snackbarHost   = remember { SnackbarHostState() }

    LaunchedEffect(path) { viewModel.loadPath(path) }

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
            BrowseTopBar(
                uiState          = uiState,
                onNavigateUp     = onNavigateUp,
                onSearch         = onNavigateToSearch,
                onToggleView     = viewModel::toggleViewMode,
                onShowSort       = viewModel::showSortSheet,
                onSelectAll      = viewModel::selectAll,
                onClearSelection = viewModel::clearSelection,
                onCopy           = {
                    clipboardViewModel.copy(viewModel.getSelectedFileItems())
                    viewModel.clearSelection()
                },
                onCut            = {
                    clipboardViewModel.cut(viewModel.getSelectedFileItems())
                    viewModel.clearSelection()
                },
                onDelete         = viewModel::showDeleteDialog,
                onRename         = { file -> viewModel.showRename(file) },
                onCreateFolder   = viewModel::showCreateFolder
            )
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = !clipboardState.isEmpty && uiState.safState == SafState.NONE,
                enter   = scaleIn() + fadeIn(),
                exit    = scaleOut() + fadeOut()
            ) {
                ExtendedFloatingActionButton(
                    onClick        = { viewModel.paste(clipboardViewModel) },
                    containerColor = ArkViolet,
                    icon = { Icon(Icons.Rounded.ContentPaste, null, tint = Color.White) },
                    text = {
                        val label = if (clipboardState.isCut) "Move" else "Paste"
                        Text(
                            "$label ${clipboardState.files.size} item${if (clipboardState.files.size > 1) "s" else ""} here",
                            color = Color.White, fontWeight = FontWeight.Bold
                        )
                    }
                )
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            when {
                uiState.safState == SafState.NEEDS_PERMISSION ->
                    SafPermissionScreen(
                        isDataFolder = uiState.isDataPath,
                        path = path,
                        viewModel = viewModel
                    )

                uiState.isLoading ->
                    BrowseLoadingState()

                uiState.error != null ->
                    BrowseErrorState(
                        error   = uiState.error!!,
                        onRetry = { viewModel.loadPath(path) }
                    )

                uiState.files.isEmpty() ->
                    BrowseEmptyState()

                uiState.isGridView ->
                    FileGrid(
                        files           = uiState.files,
                        selectedFiles   = uiState.selectedFiles,
                        onFileClick     = { file ->
                            if (uiState.isSelectionMode) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.toggleSelection(file)
                            } else if (file.isDirectory) {
                                onNavigateToPath(file.path)
                            } else if (file.fileType == FileType.IMAGE) {
                                val images = uiState.files.filter { it.fileType == FileType.IMAGE }
                                val index  = images.indexOfFirst { it.path == file.path }
                                onOpenImageViewer(images, index.coerceAtLeast(0))
                            } else {
                                FileUtils.openFile(context, file)
                            }
                        },
                        onFileLongClick = { file ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.toggleSelection(file)
                        }
                    )

                else ->
                    FileList(
                        files           = uiState.files,
                        selectedFiles   = uiState.selectedFiles,
                        onFileClick     = { file ->
                            if (uiState.isSelectionMode) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.toggleSelection(file)
                            } else if (file.isDirectory) {
                                onNavigateToPath(file.path)
                            } else if (file.fileType == FileType.IMAGE) {
                                val images = uiState.files.filter { it.fileType == FileType.IMAGE }
                                val index  = images.indexOfFirst { it.path == file.path }
                                onOpenImageViewer(images, index.coerceAtLeast(0))
                            } else {
                                FileUtils.openFile(context, file)
                            }
                        },
                        onFileLongClick = { file ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.toggleSelection(file)
                        },
                        onRename      = { viewModel.showRename(it) },
                        onDelete      = { viewModel.toggleSelection(it); viewModel.showDeleteDialog() },
                        onShare       = { FileUtils.shareFile(context, it) },
                        onMoveToVault = onMoveToVault
                    )
            }

            if (uiState.operationInProgress) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape  = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Dark3)
                    ) {
                        Column(
                            modifier = Modifier.padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            CircularProgressIndicator(color = ArkViolet)
                            Text("Working...", color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }

    if (uiState.showCreateFolderDialog) {
        CreateFolderDialog(onDismiss = viewModel::hideCreateFolder, onCreate = viewModel::createFolder)
    }
    if (uiState.showRenameDialog && uiState.renameTarget != null) {
        RenameDialog(file = uiState.renameTarget!!, onDismiss = viewModel::hideRename, onRename = viewModel::renameFile)
    }
    if (uiState.showDeleteDialog) {
        DeleteConfirmDialog(count = uiState.selectedCount, onDismiss = viewModel::hideDeleteDialog, onConfirm = viewModel::deleteSelected)
    }
    if (uiState.showSortSheet) {
        SortBottomSheet(
            currentSort   = uiState.sortBy,
            currentOrder  = uiState.sortOrder,
            onSort        = viewModel::setSortBy,
            onToggleOrder = viewModel::toggleSortOrder,
            onDismiss     = viewModel::hideSortSheet
        )
    }
}

// ─── SAF Permission Screen ────────────────────────────────────────────────────
@Composable
private fun SafPermissionScreen(
    isDataFolder: Boolean,
    path: String,
    viewModel: BrowseViewModel
) {
    val context    = LocalContext.current
    val folderName = if (isDataFolder) "Android / data" else "Android / obb"

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Dark3)
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(ArkViolet.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.FolderOpen, null, tint = ArkViolet, modifier = Modifier.size(36.dp))
            }
            Text(
                folderName,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                "This folder is managed by Android's system.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = {
                    try {
                        val intent = Intent("android.provider.action.BROWSE_DOCUMENT_ROOT").apply {
                            setDataAndType(
                                Uri.parse("content://com.android.externalstorage.documents/root/primary"),
                                "vnd.android.document/root"
                            )
                        }
                        context.startActivity(intent)
                    } catch (e: Exception) {
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(
                                Uri.parse("content://com.android.externalstorage.documents/document/primary%3AAndroid"),
                                "vnd.android.document/directory"
                            )
                        }
                        context.startActivity(intent)
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ArkViolet)
            ) {
                Icon(Icons.Rounded.OpenInNew, null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Open in System File Manager", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SafStep(number: Int, title: String, desc: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Dark3)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment     = Alignment.Top
    ) {
        Box(
            modifier = Modifier.size(32.dp).clip(CircleShape).background(ArkViolet),
            contentAlignment = Alignment.Center
        ) {
            Text("$number", color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = TextPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            Text(desc, color = TextTertiary, style = MaterialTheme.typography.bodySmall)
        }
    }
}

// ─── Top Bar ──────────────────────────────────────────────────────────────────
@Composable
private fun BrowseTopBar(
    uiState: BrowseUiState,
    onNavigateUp: () -> Unit,
    onSearch: () -> Unit,
    onToggleView: () -> Unit,
    onShowSort: () -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onDelete: () -> Unit,
    onRename: (FileItem) -> Unit,
    onCreateFolder: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().background(Dark2).statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedContent(targetState = uiState.isSelectionMode, label = "topbar") { selMode ->
                if (selMode) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onClearSelection) { Icon(Icons.Rounded.Close, null, tint = TextPrimary) }
                        Text("${uiState.selectedCount} selected", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                        IconButton(onClick = onSelectAll)  { Icon(Icons.Rounded.SelectAll, null, tint = ArkViolet) }
                        IconButton(onClick = onCopy)       { Icon(Icons.Rounded.ContentCopy, null, tint = TextPrimary) }
                        IconButton(onClick = onCut)        { Icon(Icons.Rounded.ContentCut, null, tint = TextPrimary) }
                        IconButton(onClick = onDelete)     { Icon(Icons.Rounded.DeleteOutline, null, tint = ArkRose) }
                    }
                } else {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onNavigateUp) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = TextPrimary) }
                        Text(
                            uiState.currentPath.substringAfterLast("/").ifEmpty { "Internal Storage" },
                            modifier = Modifier.weight(1f),
                            style    = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold, color = TextPrimary,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        IconButton(onClick = onSearch)     { Icon(Icons.Rounded.Search, null, tint = TextPrimary) }
                        val viewIcon = if (uiState.isGridView) Icons.Rounded.ViewList else Icons.Rounded.GridView
                        IconButton(onClick = onToggleView)   { Icon(imageVector = viewIcon, contentDescription = null, tint = TextPrimary) }
                        IconButton(onClick = onShowSort)     { Icon(Icons.Rounded.SortByAlpha, null, tint = TextPrimary) }
                        IconButton(onClick = onCreateFolder) { Icon(Icons.Rounded.CreateNewFolder, null, tint = ArkViolet) }
                    }
                }
            }
        }
        BreadcrumbBar(breadcrumbs = uiState.breadcrumbs)
        HorizontalDivider(color = DarkBorder, thickness = 0.5.dp)
    }
}

@Composable
private fun BreadcrumbBar(breadcrumbs: List<String>) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        itemsIndexed(breadcrumbs) { index, crumb ->
            if (index > 0) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = TextTertiary, modifier = Modifier.size(14.dp))
            }
            val isLast = index == breadcrumbs.lastIndex
            Text(
                text       = crumb,
                style      = MaterialTheme.typography.labelMedium,
                color      = if (isLast) ArkVioletLight else TextTertiary,
                fontWeight = if (isLast) FontWeight.Bold else FontWeight.Normal,
                modifier   = Modifier.clip(RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

// ─── File List ────────────────────────────────────────────────────────────────
@Composable
private fun FileList(
    files: List<FileItem>,
    selectedFiles: Set<String>,
    onFileClick: (FileItem) -> Unit,
    onFileLongClick: (FileItem) -> Unit,
    onRename: (FileItem) -> Unit,
    onDelete: (FileItem) -> Unit,
    onShare: (FileItem) -> Unit,
    onMoveToVault: ((FileItem) -> Unit)? = null
) {
    LazyColumn(contentPadding = PaddingValues(top = 8.dp, bottom = 80.dp)) {
        items(files, key = { it.path }) { file ->
            FileListRow(
                file          = file,
                isSelected    = selectedFiles.contains(file.path),
                onClick       = { onFileClick(file) },
                onLongClick   = { onFileLongClick(file) },
                onRename      = { onRename(file) },
                onDelete      = { onDelete(file) },
                onShare       = { onShare(file) },
                onMoveToVault = if (onMoveToVault != null && !file.isDirectory) ({ onMoveToVault(file) }) else null
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileListRow(
    file: FileItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit,
    onMoveToVault: (() -> Unit)? = null
) {
    val bgColor    by animateColorAsState(if (isSelected) ArkViolet.copy(0.12f) else Color.Transparent, label = "bg")
    var showMenu   by remember { mutableStateOf(false) }
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = { onLongClick(); showMenu = true })
                .background(bgColor)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment     = Alignment.CenterVertically,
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
                } else if (file.fileType == com.ark.filemanager.data.model.FileType.IMAGE || file.fileType == com.ark.filemanager.data.model.FileType.VIDEO) {
                    val ctx = LocalContext.current
                    val model = if (file.fileType == com.ark.filemanager.data.model.FileType.VIDEO) {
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
                    if (file.fileType == com.ark.filemanager.data.model.FileType.VIDEO) {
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
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        if (file.isDirectory) "Folder" else "${file.formattedSize} · ${file.extension.uppercase().ifEmpty { "File" }}",
                        style = MaterialTheme.typography.bodySmall, color = TextTertiary
                    )
                    Text("·", color = DarkBorder, style = MaterialTheme.typography.bodySmall)
                    Text(dateFormat.format(Date(file.lastModified)), style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                }
            }

            IconButton(onClick = { showMenu = true }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.MoreVert, null, tint = TextTertiary, modifier = Modifier.size(18.dp))
            }
        }

        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }, modifier = Modifier.background(Dark4)) {
            DropdownMenuItem(text = { Text("Rename", color = TextPrimary, style = MaterialTheme.typography.bodyMedium) }, leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, null, tint = TextPrimary, modifier = Modifier.size(18.dp)) }, onClick = { showMenu = false; onRename() })
            DropdownMenuItem(text = { Text("Share", color = TextPrimary, style = MaterialTheme.typography.bodyMedium) }, leadingIcon = { Icon(Icons.Rounded.Share, null, tint = TextPrimary, modifier = Modifier.size(18.dp)) }, onClick = { showMenu = false; onShare() })
            if (onMoveToVault != null) {
                DropdownMenuItem(
                    text        = { Text("Move to Vault", color = ArkVioletLight, style = MaterialTheme.typography.bodyMedium) },
                    leadingIcon = { Icon(Icons.Rounded.Lock, null, tint = ArkViolet, modifier = Modifier.size(18.dp)) },
                    onClick     = { showMenu = false; onMoveToVault() }
                )
            }
        }
    }
}

// ─── File Grid ────────────────────────────────────────────────────────────────
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileGrid(
    files: List<FileItem>,
    selectedFiles: Set<String>,
    onFileClick: (FileItem) -> Unit,
    onFileLongClick: (FileItem) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 80.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement   = Arrangement.spacedBy(10.dp)
    ) {
        items(files, key = { it.path }) { file ->
            val isSelected = selectedFiles.contains(file.path)
            val scale by animateFloatAsState(if (isSelected) 0.94f else 1f, spring(stiffness = Spring.StiffnessHigh), label = "scale")
            val gridIcon = if (isSelected) Icons.Rounded.CheckCircle else fileTypeIcon(file.fileType)
            val gridTint = if (isSelected) ArkViolet else fileTypeColor(file.fileType)

            Column(
                modifier = Modifier
                    .scale(scale)
                    .clip(RoundedCornerShape(16.dp))
                    .combinedClickable(onClick = { onFileClick(file) }, onLongClick = { onFileLongClick(file) })
                    .background(if (isSelected) ArkViolet.copy(0.18f) else Dark3)
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier.size(52.dp).clip(RoundedCornerShape(16.dp))
                        .background(if (isSelected) ArkViolet.copy(0.3f) else fileTypeColor(file.fileType).copy(0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!isSelected && (file.fileType == com.ark.filemanager.data.model.FileType.IMAGE || file.fileType == com.ark.filemanager.data.model.FileType.VIDEO)) {
                        val ctx = LocalContext.current
                        val model = if (file.fileType == com.ark.filemanager.data.model.FileType.VIDEO) {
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
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp))
                        )
                        if (file.fileType == com.ark.filemanager.data.model.FileType.VIDEO) {
                            Icon(
                                imageVector = Icons.Rounded.PlayCircle,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    } else {
                        Icon(imageVector = gridIcon, contentDescription = null, tint = gridTint, modifier = Modifier.size(28.dp))
                    }
                }
                Text(file.name, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, fontWeight = FontWeight.Medium)
                if (!file.isDirectory) {
                    Text(file.formattedSize, style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                }
            }
        }
    }
}

// ─── Dialogs ──────────────────────────────────────────────────────────────────
@Composable
private fun CreateFolderDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    ArkDialog("New Folder", Icons.Rounded.CreateNewFolder, onDismiss, { if (name.isNotBlank()) onCreate(name.trim()) }, "Create", name.isNotBlank()) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Folder name") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ArkViolet, focusedLabelColor = ArkViolet, cursorColor = ArkViolet, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary, unfocusedBorderColor = DarkBorder))
    }
}

@Composable
private fun RenameDialog(file: FileItem, onDismiss: () -> Unit, onRename: (String) -> Unit) {
    var name by remember { mutableStateOf(file.name) }
    ArkDialog("Rename", Icons.Rounded.DriveFileRenameOutline, onDismiss, { if (name.isNotBlank() && name != file.name) onRename(name.trim()) }, "Rename", name.isNotBlank() && name != file.name) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("New name") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ArkViolet, focusedLabelColor = ArkViolet, cursorColor = ArkViolet, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary, unfocusedBorderColor = DarkBorder))
    }
}

@Composable
private fun DeleteConfirmDialog(count: Int, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    ArkDialog("Delete", Icons.Rounded.DeleteOutline, onDismiss, onConfirm, "Delete", true, ArkRose, true) {
        Text("Delete $count item${if (count > 1) "s" else ""}? This cannot be undone.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ArkDialog(
    title: String, icon: ImageVector,
    onDismiss: () -> Unit, onConfirm: () -> Unit,
    confirmLabel: String, confirmEnabled: Boolean,
    iconTint: Color = ArkViolet, isDestructive: Boolean = false,
    content: @Composable () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = Dark3,
        icon    = { Icon(icon, null, tint = iconTint) },
        title   = { Text(title, color = TextPrimary, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) },
        text    = content,
        confirmButton = {
            Button(onClick = onConfirm, enabled = confirmEnabled,
                colors = ButtonDefaults.buttonColors(containerColor = if (isDestructive) ArkRose else ArkViolet),
                shape  = RoundedCornerShape(12.dp)) {
                Text(confirmLabel, color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) } }
    )
}

// ─── Sort Sheet ───────────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SortBottomSheet(currentSort: SortBy, currentOrder: SortOrder, onSort: (SortBy) -> Unit, onToggleOrder: () -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Dark3, tonalElevation = 0.dp) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Sort by", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.padding(bottom = 12.dp))
            listOf(SortBy.NAME to "Name", SortBy.SIZE to "Size", SortBy.DATE to "Date Modified", SortBy.TYPE to "Type").forEach { (sort, label) ->
                SortOption(label = label, isSelected = currentSort == sort, onClick = { onSort(sort) })
            }
            HorizontalDivider(color = DarkBorder, modifier = Modifier.padding(vertical = 8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onToggleOrder).padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Text("Order: ${if (currentOrder == SortOrder.ASCENDING) "A → Z" else "Z → A"}", color = TextPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                val orderIcon = if (currentOrder == SortOrder.ASCENDING) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward
                Icon(imageVector = orderIcon, contentDescription = null, tint = ArkViolet)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SortOption(label: String, isSelected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick)
            .background(if (isSelected) ArkViolet.copy(0.15f) else Color.Transparent).padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment     = Alignment.CenterVertically
    ) {
        Text(label, color = if (isSelected) ArkVioletLight else TextPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
        if (isSelected) Icon(Icons.Rounded.Check, null, tint = ArkViolet, modifier = Modifier.size(18.dp))
    }
}

// ─── State Screens ────────────────────────────────────────────────────────────
@Composable
private fun BrowseLoadingState() {
    LazyColumn(contentPadding = PaddingValues(16.dp)) {
        items(12) {
            val shimmer by rememberInfiniteTransition(label = "s").animateFloat(0.2f, 0.6f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "a")
            Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(DarkBorder.copy(shimmer)))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.fillMaxWidth(0.55f).height(12.dp).clip(RoundedCornerShape(6.dp)).background(DarkBorder.copy(shimmer)))
                    Box(Modifier.fillMaxWidth(0.35f).height(9.dp).clip(RoundedCornerShape(6.dp)).background(DarkBorder.copy(shimmer)))
                }
            }
        }
    }
}

@Composable
private fun BrowseEmptyState() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(40.dp)) {
            Icon(Icons.Rounded.FolderOpen, null, tint = TextTertiary, modifier = Modifier.size(64.dp))
            Text("This folder is empty", color = TextTertiary, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun BrowseErrorState(error: String, onRetry: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(40.dp)) {
            Icon(Icons.Rounded.ErrorOutline, null, tint = ArkRose, modifier = Modifier.size(64.dp))
            Text("Cannot read folder", color = TextPrimary, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
            Text(error, color = TextTertiary, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            Button(onClick = onRetry, colors = ButtonDefaults.buttonColors(containerColor = ArkViolet), shape = RoundedCornerShape(12.dp)) {
                Text("Retry", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}