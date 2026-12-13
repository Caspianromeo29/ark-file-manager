package com.ark.filemanager.ui.screens.search

import android.app.Application
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ark.filemanager.data.model.*
import com.ark.filemanager.data.repository.FileRepository
import com.ark.filemanager.ui.screens.home.fileTypeColor
import com.ark.filemanager.ui.screens.home.fileTypeIcon
import com.ark.filemanager.ui.theme.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

// ─── ViewModel ────────────────────────────────────────────────────────────────
data class SearchUiState(
    val query: String = "",
    val results: List<FileItem> = emptyList(),
    val isSearching: Boolean = false,
    val hasSearched: Boolean = false,
    val activeFilter: FileType? = null,
    val recentSearches: List<String> = listOf("Documents", "Downloads", "WhatsApp", "Photos")
)

class SearchViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FileRepository(application)
    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()
    private var searchJob: Job? = null

    fun onQueryChange(query: String) {
        _uiState.update { it.copy(query = query) }
        searchJob?.cancel()
        if (query.length < 2) {
            _uiState.update { it.copy(results = emptyList(), isSearching = false, hasSearched = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(300) // debounce
            _uiState.update { it.copy(isSearching = true) }
            val results = repository.searchFiles(query)
            _uiState.update { it.copy(results = results, isSearching = false, hasSearched = true) }
        }
    }

    fun setFilter(filter: FileType?) = _uiState.update { it.copy(activeFilter = filter) }
    fun clearQuery() = onQueryChange("")

    val filteredResults: List<FileItem>
        get() {
            val state = _uiState.value
            return if (state.activeFilter == null) state.results
            else state.results.filter { it.fileType == state.activeFilter }
        }
}

// ─── Search Screen ────────────────────────────────────────────────────────────
@Composable
fun SearchScreen(
    viewModel: SearchViewModel = viewModel(),
    onNavigateUp: () -> Unit,
    onNavigateToFile: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val results = remember(uiState.results, uiState.activeFilter) { viewModel.filteredResults }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Scaffold(
        containerColor = Dark1,
        topBar = {
            SearchTopBar(
                query = uiState.query,
                onQueryChange = viewModel::onQueryChange,
                onClear = viewModel::clearQuery,
                onNavigateUp = onNavigateUp,
                focusRequester = focusRequester
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Filter chips
            AnimatedVisibility(visible = uiState.hasSearched && results.isNotEmpty()) {
                FilterChipRow(
                    activeFilter = uiState.activeFilter,
                    onFilterChange = viewModel::setFilter
                )
            }

            when {
                uiState.isSearching -> SearchingIndicator()
                uiState.query.length < 2 && !uiState.hasSearched ->
                    SearchSuggestions(
                        recentSearches = uiState.recentSearches,
                        onSuggestionClick = { viewModel.onQueryChange(it) }
                    )
                uiState.hasSearched && results.isEmpty() ->
                    SearchEmptyState(query = uiState.query)
                uiState.hasSearched ->
                    SearchResultsList(
                        results = results,
                        query = uiState.query,
                        onFileClick = { file ->
                            val dirPath = if (file.isDirectory) file.path
                                         else file.file.parent ?: file.path
                            onNavigateToFile(dirPath)
                        }
                    )
            }
        }
    }
}

// ─── Search Top Bar ───────────────────────────────────────────────────────────
@Composable
private fun SearchTopBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    onNavigateUp: () -> Unit,
    focusRequester: FocusRequester
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconButton(onClick = onNavigateUp) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = TextPrimary)
        }

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester),
            placeholder = {
                Text("Search files and folders...", color = TextTertiary)
            },
            leadingIcon = {
                Icon(Icons.Rounded.Search, null, tint = TextTertiary, modifier = Modifier.size(20.dp))
            },
            trailingIcon = {
                AnimatedVisibility(visible = query.isNotEmpty()) {
                    IconButton(onClick = onClear) {
                        Icon(Icons.Rounded.Cancel, null, tint = TextTertiary, modifier = Modifier.size(20.dp))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ArkViolet,
                unfocusedBorderColor = DarkBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = ArkViolet,
                focusedContainerColor = Dark3,
                unfocusedContainerColor = Dark3
            )
        )
    }
}

// ─── Filter Chips ─────────────────────────────────────────────────────────────
private val filterOptions = listOf(
    null to "All",
    FileType.FOLDER   to "Folders",
    FileType.IMAGE    to "Images",
    FileType.VIDEO    to "Videos",
    FileType.AUDIO    to "Audio",
    FileType.DOCUMENT to "Docs",
    FileType.APK      to "APKs",
)

@Composable
private fun FilterChipRow(
    activeFilter: FileType?,
    onFilterChange: (FileType?) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(filterOptions) { (type, label) ->
            val isActive = activeFilter == type
            FilterChip(
                selected = isActive,
                onClick = { onFilterChange(type) },
                label = {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                    )
                },
                leadingIcon = if (type != null) ({
                    Icon(
                        fileTypeIcon(type), null,
                        Modifier.size(14.dp),
                        tint = if (isActive) ArkViolet else TextTertiary
                    )
                }) else null,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ArkViolet.copy(alpha = 0.2f),
                    selectedLabelColor = ArkVioletLight,
                    containerColor = Dark3,
                    labelColor = TextSecondary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isActive,
                    selectedBorderColor = ArkViolet,
                    borderColor = DarkBorder
                )
            )
        }
    }
}

// ─── Search Results ───────────────────────────────────────────────────────────
@Composable
private fun SearchResultsList(
    results: List<FileItem>,
    query: String,
    onFileClick: (FileItem) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.FindInPage, null, tint = ArkViolet, modifier = Modifier.size(16.dp))
                Text(
                    "${results.size} result${if (results.size != 1) "s" else ""} for \"$query\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
        items(results, key = { it.path }) { file ->
            SearchResultItem(file = file, onClick = { onFileClick(file) })
        }
    }
}

@Composable
private fun SearchResultItem(file: FileItem, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(fileTypeColor(file.fileType).copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                fileTypeIcon(file.fileType), null,
                tint = fileTypeColor(file.fileType),
                modifier = Modifier.size(24.dp)
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                file.name, color = TextPrimary,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                file.file.parent?.replace("/storage/emulated/0", "~") ?: "",
                color = TextTertiary, style = MaterialTheme.typography.bodySmall,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        if (!file.isDirectory) {
            Text(
                file.formattedSize, color = TextTertiary,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
    HorizontalDivider(modifier = Modifier.padding(start = 76.dp), color = DarkDivider, thickness = 0.5.dp)
}

// ─── State Screens ────────────────────────────────────────────────────────────
@Composable
private fun SearchingIndicator() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CircularProgressIndicator(color = ArkViolet, strokeWidth = 2.dp)
            Text("Searching...", color = TextTertiary, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun SearchSuggestions(recentSearches: List<String>, onSuggestionClick: (String) -> Unit) {
    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Recent Searches", color = TextSecondary, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        recentSearches.forEach { term ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSuggestionClick(term) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.History, null, tint = TextTertiary, modifier = Modifier.size(18.dp))
                Text(term, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Type at least 2 characters to search across your entire storage",
            color = TextTertiary,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun SearchEmptyState(query: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(40.dp)
        ) {
            Icon(Icons.Rounded.SearchOff, null, tint = TextTertiary, modifier = Modifier.size(60.dp))
            Text("No results for \"$query\"", color = TextPrimary, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Text("Try a different name or spelling", color = TextTertiary, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
