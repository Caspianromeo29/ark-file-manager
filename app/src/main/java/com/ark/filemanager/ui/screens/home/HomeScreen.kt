package com.ark.filemanager.ui.screens.home

import android.os.Environment
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ark.filemanager.data.model.*
import com.ark.filemanager.data.model.formatFileSize
import com.ark.filemanager.ui.theme.*
import com.ark.filemanager.utils.FileUtils

// ─── Category color map ───────────────────────────────────────────────────────
fun categoryColor(type: FileType): Color = when (type) {
    FileType.IMAGE    -> FileColorImage
    FileType.VIDEO    -> FileColorVideo
    FileType.AUDIO    -> FileColorAudio
    FileType.DOCUMENT -> FileColorDoc
    FileType.APK      -> FileColorApk
    FileType.ARCHIVE  -> FileColorArchive
    else              -> FileColorOther
}

// ─── Category → route for browsing ───────────────────────────────────────────
fun getCategoryRoute(fileType: FileType): String {
    val root = Environment.getExternalStorageDirectory().absolutePath
    return when (fileType) {
        FileType.IMAGE    -> "$root/DCIM"
        FileType.VIDEO    -> "$root/DCIM"
        FileType.AUDIO    -> "$root/Music"
        FileType.DOCUMENT -> "$root/Documents"
        // APKs and Archives → navigate to root so user can browse freely
        else              -> root
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = viewModel(),
    onNavigateToBrowse: (String) -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToCategory: (FileType) -> Unit = {},
    onOpenImageViewer: (List<FileItem>, Int) -> Unit = { _, _ -> },
    onOpenVault: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val root    = Environment.getExternalStorageDirectory().absolutePath

    Scaffold(
        containerColor = Dark1,
        bottomBar = { ArkBottomBar(onNavigateToBrowse, onNavigateToSearch, onNavigateToSettings) }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(paddingValues),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item { HomeHeader(onNavigateToSearch, onNavigateToSettings, onOpenVault) }

            item {
                Spacer(Modifier.height(8.dp))
                StorageOverviewCard(
                    storageInfo = uiState.storageInfo,
                    categories  = uiState.categories,
                    onClick     = { viewModel.showStorageSheet() }
                )
                Spacer(Modifier.height(24.dp))
            }

            item {
                SectionHeader(title = "Browse by Type", icon = Icons.Rounded.Category)
                Spacer(Modifier.height(12.dp))
            }
            item {
                if (uiState.isLoading) CategorySkeletonRow()
                else CategoryRow(
                    categories      = uiState.categories,
                    onCategoryClick = { fileType -> onNavigateToCategory(fileType) }
                )
                Spacer(Modifier.height(24.dp))
            }

            if (uiState.quickFolders.isNotEmpty()) {
                item {
                    SectionHeader(title = "Quick Access", icon = Icons.Rounded.BookmarkBorder)
                    Spacer(Modifier.height(12.dp))
                }
                item {
                    QuickFolderGrid(
                        folders = uiState.quickFolders,
                        onFolderClick = { onNavigateToBrowse(it.path) }
                    )
                    Spacer(Modifier.height(24.dp))
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Rounded.History, contentDescription = null, tint = ArkViolet, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Recent Files", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.weight(1f))
                    if (uiState.selectedRecentFiles.isNotEmpty()) {
                        IconButton(onClick = { FileUtils.shareFiles(context, uiState.recentFiles.filter { uiState.selectedRecentFiles.contains(it.path) }) }) {
                            Icon(Icons.Rounded.Share, null, tint = TextPrimary, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { viewModel.deleteSelectedRecent() }) {
                            Icon(Icons.Rounded.DeleteOutline, null, tint = ArkRose, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { viewModel.clearRecentSelection() }) {
                            Icon(Icons.Rounded.Close, null, tint = TextPrimary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            if (uiState.isLoading) {
                items(5) { RecentFileSkeletonItem() }
            } else if (uiState.recentFiles.isEmpty()) {
                item { EmptyRecentState() }
            } else {
                items(items = uiState.recentFiles.take(10), key = { it.path }) { file ->
                    RecentFileItem(
                        file       = file,
                        isSelected = uiState.selectedRecentFiles.contains(file.path),
                        onClick    = {
                            if (uiState.selectedRecentFiles.isNotEmpty()) {
                                viewModel.toggleRecentSelection(file)
                            } else if (file.isDirectory) {
                                onNavigateToBrowse(file.path)
                            } else if (file.fileType == FileType.IMAGE) {
                                val images = uiState.recentFiles.filter { it.fileType == FileType.IMAGE }
                                val index  = images.indexOfFirst { it.path == file.path }
                                onOpenImageViewer(images, index.coerceAtLeast(0))
                            } else {
                                FileUtils.openFile(context, file)
                            }
                        },
                        onLongClick = { viewModel.toggleRecentSelection(file) }
                    )
                }
            }
        }
    }

    // ─── Storage Breakdown Bottom Sheet ───────────────────────────────────────
    if (uiState.showStorageSheet) {
        StorageBreakdownSheet(
            storageInfo = uiState.storageInfo,
            categories  = uiState.categories,
            onDismiss   = { viewModel.hideStorageSheet() },
            onBrowse    = { path ->
                viewModel.hideStorageSheet()
                onNavigateToBrowse(path)
            }
        )
    }
}

// ─── Storage Overview Card (multi-color ring) ─────────────────────────────────
@Composable
private fun StorageOverviewCard(
    storageInfo: StorageInfo,
    categories: List<StorageCategory>,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .background(
                Brush.linearGradient(
                    colors = listOf(Dark3, Dark4),
                    start  = Offset(0f, 0f),
                    end    = Offset(400f, 300f)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(listOf(DarkBorder, Color.Transparent, DarkBorder)),
                shape = RoundedCornerShape(24.dp)
            )
            .padding(24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Internal Storage",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextTertiary,
                    letterSpacing = 1.sp
                )
                Text(
                    storageInfo.formattedUsed,
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextPrimary
                )
                Text(
                    "of ${storageInfo.formattedTotal} used",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(Modifier.height(4.dp))
                StorageProgressBar(
                    progress   = storageInfo.usedPercent,
                    categories = categories,
                    totalBytes = storageInfo.totalBytes
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "${storageInfo.formattedFree} free",
                        style = MaterialTheme.typography.bodySmall,
                        color = ArkTeal,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text("· Tap for details", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                }
            }
            Spacer(Modifier.width(24.dp))
            MultiColorRingChart(
                storageInfo = storageInfo,
                categories  = categories,
                size        = 110.dp
            )
        }
    }
}

// ─── Multi-Color Ring Chart ───────────────────────────────────────────────────
@Composable
fun MultiColorRingChart(
    storageInfo: StorageInfo,
    categories: List<StorageCategory>,
    size: Dp
) {
    val strokeWidth = 12.dp
    val totalBytes  = storageInfo.totalBytes.toFloat().coerceAtLeast(1f)

    // Animate each segment
    val animatedProgress by animateFloatAsState(
        targetValue   = if (storageInfo.totalBytes > 0) 1f else 0f,
        animationSpec = tween(1200, easing = FastOutSlowInEasing),
        label         = "ring_anim"
    )

    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke    = strokeWidth.toPx()
            val diameter  = this.size.minDimension - stroke
            val topLeft   = Offset(stroke / 2, stroke / 2)
            val arcSize   = Size(diameter, diameter)

            // Background track
            drawArc(
                color       = DarkBorder,
                startAngle  = -90f,
                sweepAngle  = 360f,
                useCenter   = false,
                topLeft     = topLeft,
                size        = arcSize,
                style       = Stroke(width = stroke, cap = StrokeCap.Butt)
            )

            // Draw one arc segment per category
            var currentAngle = -90f
            val categoriesTotal = categories.sumOf { it.totalSize }.toFloat()
            val appsBytes = (storageInfo.usedBytes - categoriesTotal.toLong()).coerceAtLeast(0L)
            val freeBytes = storageInfo.freeBytes

            categories.forEach { category ->
                val sweep = (category.totalSize / totalBytes) * 360f * animatedProgress
                drawArc(
                    color       = categoryColor(category.fileType),
                    startAngle  = currentAngle,
                    sweepAngle  = sweep,
                    useCenter   = false,
                    topLeft     = topLeft,
                    size        = arcSize,
                    style       = Stroke(width = stroke, cap = StrokeCap.Butt)
                )
                currentAngle += sweep
            }
            // Apps & System segment
            if (appsBytes > 0) {
                val appsSweep = (appsBytes / totalBytes) * 360f * animatedProgress
                drawArc(
                    color       = Color(0xFF9B8EC4),
                    startAngle  = currentAngle,
                    sweepAngle  = appsSweep,
                    useCenter   = false,
                    topLeft     = topLeft,
                    size        = arcSize,
                    style       = Stroke(width = stroke, cap = StrokeCap.Butt)
                )
                currentAngle += appsSweep
            }
            // Free space segment — teal
            if (freeBytes > 0) {
                val freeSweep = (freeBytes / totalBytes) * 360f * animatedProgress
                drawArc(
                    color       = Color(0xFF00F0C8),
                    startAngle  = currentAngle,
                    sweepAngle  = freeSweep,
                    useCenter   = false,
                    topLeft     = topLeft,
                    size        = arcSize,
                    style       = Stroke(width = stroke, cap = StrokeCap.Butt)
                )
            }
        }

        // Center label
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "${(storageInfo.usedPercent * 100).toInt()}%",
                style      = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color      = TextPrimary
            )
            Text("used", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
        }
    }
}

// ─── Multi-Color Progress Bar ─────────────────────────────────────────────────
@Composable
private fun StorageProgressBar(
    progress: Float,
    categories: List<StorageCategory>,
    totalBytes: Long
) {
    Box(
        modifier = Modifier
            .fillMaxWidth(0.75f)
            .height(6.dp)
            .clip(CircleShape)
            .background(DarkBorder)
    ) {
        // Draw segments proportionally
        Row(modifier = Modifier.fillMaxSize()) {
            val total = totalBytes.toFloat().coerceAtLeast(1f)
            categories.forEach { category ->
                val fraction = (category.totalSize / total).coerceIn(0f, 1f)
                if (fraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fraction)
                            .background(categoryColor(category.fileType))
                    )
                }
            }
        }
    }
}

// ─── Storage Breakdown Bottom Sheet ──────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StorageBreakdownSheet(
    storageInfo: StorageInfo,
    categories: List<StorageCategory>,
    onDismiss: () -> Unit,
    onBrowse: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState       = sheetState,
        containerColor   = Dark2,
        tonalElevation   = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // Title
            Text(
                "Storage Breakdown",
                style      = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color      = TextPrimary
            )
            Text(
                "${storageInfo.formattedUsed} used of ${storageInfo.formattedTotal}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Spacer(Modifier.height(24.dp))

            // Large ring chart centered
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                MultiColorRingChart(
                    storageInfo = storageInfo,
                    categories  = categories,
                    size        = 180.dp
                )
            }

            Spacer(Modifier.height(28.dp))

            // Legend rows
            val totalBytes       = storageInfo.totalBytes.toFloat().coerceAtLeast(1f)
            val categoriesTotal  = categories.sumOf { it.totalSize }.toFloat()
            val appsBytes        = (storageInfo.usedBytes - categoriesTotal.toLong()).coerceAtLeast(0L)

            categories.forEach { category ->
                val pct = ((category.totalSize / totalBytes) * 100).toInt()
                StorageLegendRow(
                    color    = categoryColor(category.fileType),
                    label    = category.label,
                    size     = category.formattedSize,
                    percent  = pct,
                    fraction = category.totalSize / totalBytes,
                    onClick  = { onBrowse(getCategoryRoute(category.fileType)) }
                )
                Spacer(Modifier.height(10.dp))
            }

            // Apps & System row — covers installed apps, APK data, system files
            if (appsBytes > 0) {
                val appsPct      = ((appsBytes / totalBytes) * 100).toInt()
                val appsFraction = appsBytes / totalBytes
                StorageLegendRow(
                    color    = Color(0xFF9B8EC4),
                    label    = "Apps & System",
                    size     = formatFileSize(appsBytes),
                    percent  = appsPct,
                    fraction = appsFraction,
                    onClick  = null
                )
                Spacer(Modifier.height(10.dp))
            }

            // Free space row
            val freePct      = ((storageInfo.freeBytes / totalBytes) * 100).toInt()
            val freeFraction = storageInfo.freeBytes / totalBytes
            StorageLegendRow(
                color    = ArkTeal,
                label    = "Free Space",
                size     = storageInfo.formattedFree,
                percent  = freePct,
                fraction = freeFraction,
                onClick  = null
            )
        }
    }
}

// ─── Legend Row ───────────────────────────────────────────────────────────────
@Composable
private fun StorageLegendRow(
    color: Color,
    label: String,
    size: String,
    percent: Int,
    fraction: Float,
    onClick: (() -> Unit)?
) {
    val animatedFraction by animateFloatAsState(
        targetValue   = fraction.coerceIn(0f, 1f),
        animationSpec = tween(900, easing = FastOutSlowInEasing),
        label         = "legend_bar"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .background(Dark3)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Color dot
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                label,
                style      = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color      = TextPrimary,
                modifier   = Modifier.weight(1f)
            )
            Text(
                size,
                style      = MaterialTheme.typography.bodySmall,
                color      = TextSecondary,
                fontWeight = FontWeight.Medium
            )
            Text(
                "$percent%",
                style      = MaterialTheme.typography.labelMedium,
                color      = color,
                fontWeight = FontWeight.Bold
            )
            if (onClick != null) {
                Icon(
                    Icons.Rounded.ChevronRight, null,
                    tint = TextTertiary, modifier = Modifier.size(16.dp)
                )
            }
        }

        // Mini progress bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(DarkBorder)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animatedFraction)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

// ─── Category Row ─────────────────────────────────────────────────────────────
private data class CategoryDisplay(
    val fileType: FileType,
    val label: String,
    val icon: ImageVector,
    val color: Color
)

private val staticCategories = listOf(
    CategoryDisplay(FileType.IMAGE,    "Images",   Icons.Rounded.Image,       FileColorImage),
    CategoryDisplay(FileType.VIDEO,    "Videos",   Icons.Rounded.VideoFile,   FileColorVideo),
    CategoryDisplay(FileType.AUDIO,    "Audio",    Icons.Rounded.AudioFile,   FileColorAudio),
    CategoryDisplay(FileType.DOCUMENT, "Docs",     Icons.Rounded.Description, FileColorDoc),
    CategoryDisplay(FileType.APK,      "APKs",     Icons.Rounded.Android,     FileColorApk),
    CategoryDisplay(FileType.ARCHIVE,  "Archives", Icons.Rounded.FolderZip,   FileColorArchive),
)

@Composable
private fun CategoryRow(
    categories: List<StorageCategory>,
    onCategoryClick: (FileType) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(staticCategories) { cat ->
            CategoryChip(
                display         = cat,
                storageCategory = categories.find { it.fileType == cat.fileType },
                onClick         = { onCategoryClick(cat.fileType) }
            )
        }
    }
}

@Composable
private fun CategoryChip(
    display: CategoryDisplay,
    storageCategory: StorageCategory?,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(76.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .background(Dark3)
            .padding(vertical = 14.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(display.color.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = display.icon,
                contentDescription = display.label,
                tint = display.color,
                modifier = Modifier.size(24.dp)
            )
        }
        Text(
            display.label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            fontWeight = FontWeight.SemiBold
        )
        if (storageCategory != null) {
            Text(
                storageCategory.formattedSize,
                style = MaterialTheme.typography.labelSmall,
                color = display.color,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ─── Home Header ──────────────────────────────────────────────────────────────
@Composable
private fun HomeHeader(onSearch: () -> Unit, onSettings: () -> Unit, onOpenVault: () -> Unit) {
    var tapCount    by remember { mutableIntStateOf(0) }
    var lastTapTime by remember { mutableLongStateOf(0L) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text("Good day 👋", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Text(
                text = "Ark",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.ExtraBold,
                color = TextPrimary,
                modifier = Modifier.clickable(
                    indication        = null,
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                ) {
                    val now = System.currentTimeMillis()
                    if (now - lastTapTime > 1200L) tapCount = 0
                    tapCount++
                    lastTapTime = now
                    if (tapCount >= 5) { tapCount = 0; onOpenVault() }
                }
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(
                onClick = onSearch,
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Dark3)
            ) {
                Icon(Icons.Rounded.Search, "Search", tint = TextPrimary, modifier = Modifier.size(22.dp))
            }
            IconButton(
                onClick = onSettings,
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Dark3)
            ) {
                Icon(Icons.Rounded.Settings, "Settings", tint = TextPrimary, modifier = Modifier.size(22.dp))
            }
        }
    }
}

// ─── Quick Folder Grid ────────────────────────────────────────────────────────
private val folderIconMap = mapOf(
    "download" to Icons.Rounded.Download, "camera" to Icons.Rounded.CameraAlt,
    "image" to Icons.Rounded.Image, "music" to Icons.Rounded.MusicNote,
    "video" to Icons.Rounded.VideoLibrary, "document" to Icons.Rounded.Description,
    "whatsapp" to Icons.Rounded.Chat,
)

@Composable
private fun QuickFolderGrid(folders: List<QuickFolder>, onFolderClick: (QuickFolder) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.heightIn(max = 300.dp)
    ) {
        items(folders) { folder ->
            val icon = folderIconMap[folder.iconName] ?: Icons.Rounded.Folder
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onFolderClick(folder) }
                    .background(Dark3)
                    .padding(vertical = 12.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(FileColorFolder.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = icon, contentDescription = folder.name, tint = FileColorFolder, modifier = Modifier.size(22.dp))
                }
                Text(folder.name, style = MaterialTheme.typography.labelSmall, color = TextSecondary, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}

// ─── Section Header ───────────────────────────────────────────────────────────
@Composable
private fun SectionHeader(title: String, icon: ImageVector) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = ArkViolet, modifier = Modifier.size(18.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
    }
}

// ─── Recent File Item ─────────────────────────────────────────────────────────
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentFileItem(
    file: FileItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        if (isSelected) ArkViolet.copy(alpha = 0.12f) else Color.Transparent,
        label = "recent_bg"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .background(bgColor)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (isSelected) ArkViolet.copy(alpha = 0.25f)
                    else fileTypeColor(file.fileType).copy(alpha = 0.15f)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Icon(imageVector = Icons.Rounded.CheckCircle, contentDescription = null, tint = ArkViolet, modifier = Modifier.size(24.dp))
            } else if (file.fileType == FileType.IMAGE) {
                coil.compose.AsyncImage(
                    model = file.file,
                    contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))
                )
            } else {
                Icon(imageVector = fileTypeIcon(file.fileType), contentDescription = null, tint = fileTypeColor(file.fileType), modifier = Modifier.size(24.dp))
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(file.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = TextPrimary, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            Text(
                if (file.isDirectory) "Folder" else "${file.formattedSize} · ${file.extension.uppercase()}",
                style = MaterialTheme.typography.bodySmall, color = TextTertiary
            )
        }
        Icon(imageVector = Icons.Rounded.ChevronRight, contentDescription = null, tint = TextTertiary, modifier = Modifier.size(18.dp))
    }
    HorizontalDivider(modifier = Modifier.padding(start = 80.dp, end = 20.dp), color = DarkDivider, thickness = 0.5.dp)
}

// ─── Bottom Nav ───────────────────────────────────────────────────────────────
@Composable
private fun ArkBottomBar(
    onNavigateToBrowse: (String) -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    Box(modifier = Modifier.fillMaxWidth().navigationBarsPadding().background(Dark2)) {
        HorizontalDivider(color = DarkBorder, thickness = 0.5.dp)
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            BottomNavItem(Icons.Rounded.Home,       "Home",     true)  {}
            BottomNavItem(Icons.Rounded.FolderOpen, "Browse",   false) { onNavigateToBrowse("/storage/emulated/0") }
            BottomNavItem(Icons.Rounded.Search,     "Search",   false, onNavigateToSearch)
            BottomNavItem(Icons.Rounded.Settings,   "Settings", false, onNavigateToSettings)
        }
    }
}

@Composable
private fun BottomNavItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(if (selected) ArkViolet.copy(alpha = 0.18f) else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = if (selected) ArkViolet else TextTertiary, modifier = Modifier.size(22.dp))
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected) ArkViolet else TextTertiary, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
    }
}

// ─── Skeleton Loaders ─────────────────────────────────────────────────────────
@Composable
private fun SkeletonBox(modifier: Modifier) {
    val shimmerAlpha by rememberInfiniteTransition(label = "shimmer").animateFloat(
        initialValue = 0.3f, targetValue = 0.7f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "alpha"
    )
    Box(modifier = modifier.background(DarkBorder.copy(alpha = shimmerAlpha)))
}

@Composable
private fun CategorySkeletonRow() {
    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(6) { SkeletonBox(Modifier.width(76.dp).height(95.dp).clip(RoundedCornerShape(18.dp))) }
    }
}

@Composable
private fun RecentFileSkeletonItem() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SkeletonBox(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SkeletonBox(Modifier.fillMaxWidth(0.6f).height(13.dp).clip(RoundedCornerShape(6.dp)))
            SkeletonBox(Modifier.fillMaxWidth(0.35f).height(10.dp).clip(RoundedCornerShape(6.dp)))
        }
    }
}

@Composable
private fun EmptyRecentState() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(Icons.Rounded.FolderOpen, null, tint = TextTertiary, modifier = Modifier.size(48.dp))
        Text("No recent files yet", color = TextTertiary, style = MaterialTheme.typography.bodyMedium)
    }
}

// ─── File Type Helpers (shared across app) ────────────────────────────────────
fun fileTypeIcon(type: FileType): ImageVector = when (type) {
    FileType.FOLDER   -> Icons.Rounded.Folder
    FileType.IMAGE    -> Icons.Rounded.Image
    FileType.VIDEO    -> Icons.Rounded.VideoFile
    FileType.AUDIO    -> Icons.Rounded.AudioFile
    FileType.DOCUMENT -> Icons.Rounded.Description
    FileType.APK      -> Icons.Rounded.Android
    FileType.ARCHIVE  -> Icons.Rounded.FolderZip
    FileType.OTHER    -> Icons.Rounded.InsertDriveFile
}

fun fileTypeColor(type: FileType): Color = when (type) {
    FileType.FOLDER   -> FileColorFolder
    FileType.IMAGE    -> FileColorImage
    FileType.VIDEO    -> FileColorVideo
    FileType.AUDIO    -> FileColorAudio
    FileType.DOCUMENT -> FileColorDoc
    FileType.APK      -> FileColorApk
    FileType.ARCHIVE  -> FileColorArchive
    FileType.OTHER    -> FileColorOther
}