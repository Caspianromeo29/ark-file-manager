package com.ark.filemanager.ui.screens.vault

import android.os.Environment
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ark.filemanager.data.model.FileType
import com.ark.filemanager.data.model.formatFileSize
import com.ark.filemanager.ui.screens.home.fileTypeColor
import com.ark.filemanager.ui.screens.home.fileTypeIcon
import com.ark.filemanager.ui.theme.*
import com.ark.filemanager.vault.VaultItem
import com.ark.filemanager.ui.screens.vault.VaultState
import com.ark.filemanager.ui.screens.vault.VaultViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun VaultScreen(
    viewModel : VaultViewModel = viewModel(),
    activity: FragmentActivity,
    onNavigateUp: () -> Unit,
    onNavigateToBrowseForImport: () -> Unit = {}
) {
    val uiState  by viewModel.uiState.collectAsStateWithLifecycle()
    val context  = LocalContext.current
    val snackbar = remember { SnackbarHostState() }

    val biometricAvailable = remember {
        BiometricManager.from(context)
            .canAuthenticate(BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
    }

    LaunchedEffect(uiState.message) {
        uiState.message?.let { snackbar.showSnackbar(it); viewModel.clearMessage() }
    }

    Scaffold(
        containerColor = Dark1,
        snackbarHost   = { SnackbarHost(snackbar) }
    ) { padding ->
        AnimatedContent(
            targetState    = uiState.state,
            transitionSpec = {
                fadeIn(tween(300)) + slideInVertically(tween(300)) { it / 16 } togetherWith
                        fadeOut(tween(200))
            },
            label          = "vault_state",
            modifier       = Modifier.fillMaxSize().padding(padding)
        ) { state ->
            when (state) {

                VaultState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ArkViolet)
                    }
                }

                VaultState.NotSetUp -> VaultWelcomeScreen(
                    onSetupPin   = viewModel::startPinSetup,
                    onNavigateUp = onNavigateUp
                )

                VaultState.SetupPin -> PinEntryScreen(
                    title         = "Create a PIN",
                    subtitle      = "Choose a 6-digit PIN for your vault",
                    showBackArrow = true,
                    onPinComplete = viewModel::submitFirstPin,
                    onBack        = onNavigateUp
                )

                is VaultState.SetupConfirm -> PinEntryScreen(
                    title         = "Confirm PIN",
                    subtitle      = "Enter your PIN one more time",
                    showBackArrow = true,
                    onPinComplete = { viewModel.confirmPin(state.firstPin, it, biometricAvailable) },
                    onBack        = viewModel::startPinSetup
                )

                VaultState.SetupBiometric -> BiometricSetupScreen(
                    onEnable = {
                        showBiometricPrompt(
                            activity  = activity,
                            title     = "Enable Biometric",
                            subtitle  = "Confirm identity to enable fingerprint unlock",
                            onSuccess = { viewModel.enableBiometricAndUnlock() },
                            onFail    = { }
                        )
                    },
                    onSkip = viewModel::skipBiometricAndUnlock
                )

                VaultState.Locked -> VaultLockScreen(
                    biometricAvailable   = biometricAvailable && viewModel.isBiometricSetUp,
                    onPinSubmit          = viewModel::submitPin,
                    onBiometricRequested = {
                        showBiometricPrompt(
                            activity  = activity,
                            title     = "Vault",
                            subtitle  = "Unlock your secret vault",
                            onSuccess = { viewModel.onBiometricSuccess() },
                            onFail    = { }
                        )
                    },
                    onNavigateUp = onNavigateUp
                )

                is VaultState.Unlocked -> VaultUnlockedScreen(
                    files        = uiState.files,
                    isLoading    = uiState.isLoading,
                    onImport     = { onNavigateToBrowseForImport() },
                    onExport     = { viewModel.showExportOptions(it) },
                    onDelete     = { viewModel.showDeleteConfirm(it) },
                    onLoadImage  = viewModel::loadImage,
                    onNavigateUp = onNavigateUp
                )
            }
        }
    }

    // ─── Delete Dialog ─────────────────────────────────────────────────────
    if (uiState.showDeleteDialog && uiState.deleteTarget != null) {
        AlertDialog(
            onDismissRequest = viewModel::hideDeleteConfirm,
            containerColor   = Dark3,
            icon    = { Icon(Icons.Rounded.DeleteForever, null, tint = ArkRose) },
            title   = { Text("Delete Forever", color = TextPrimary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.headlineSmall) },
            text    = {
                Text(
                    "\"${uiState.deleteTarget!!.originalName}\" will be permanently deleted. This cannot be undone.",
                    color = TextSecondary, style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.deleteFile(uiState.deleteTarget!!) },
                    colors  = ButtonDefaults.buttonColors(containerColor = ArkRose),
                    shape   = RoundedCornerShape(12.dp)
                ) { Text("Delete", color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = viewModel::hideDeleteConfirm) { Text("Cancel", color = TextSecondary) } }
        )
    }

    // ─── Export Sheet ──────────────────────────────────────────────────────
    if (uiState.showExportSheet && uiState.exportTarget != null) {
        ExportConfirmSheet(
            item      = uiState.exportTarget!!,
            onExport  = { viewModel.exportFile(uiState.exportTarget!!) },
            onDismiss = viewModel::hideExportOptions
        )
    }
}

// ─── Welcome / Setup Screen ───────────────────────────────────────────────────
@Composable
private fun VaultWelcomeScreen(onSetupPin: () -> Unit, onNavigateUp: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Dark1)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Hero icon
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(RoundedCornerShape(36.dp))
                    .background(Brush.linearGradient(GradientPrimary)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Lock, null, tint = Color.White, modifier = Modifier.size(56.dp))
            }
            Spacer(Modifier.height(32.dp))
            Text(
                "Secret Vault",
                style      = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.ExtraBold,
                color      = TextPrimary
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "A hidden, encrypted space for your most private files. Wrong PIN shows an empty vault — nobody will know.",
                style       = MaterialTheme.typography.bodyLarge,
                color       = TextSecondary,
                textAlign   = TextAlign.Center,
                lineHeight  = 24.sp
            )
            Spacer(Modifier.height(36.dp))
            // Feature rows
            listOf(
                Icons.Rounded.Lock        to "AES-256-GCM encryption",
                Icons.Rounded.VisibilityOff to "Wrong PIN → empty vault (plausible deniability)",
                Icons.Rounded.Shield      to "Private app storage, invisible to other apps"
            ).forEach { (icon, text) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(GlassWhite10)
                        .padding(16.dp),
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(ArkViolet.copy(0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, null, tint = ArkViolet, modifier = Modifier.size(18.dp))
                    }
                    Text(text, color = TextPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                }
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(32.dp))
            // CTA button
            Button(
                onClick        = onSetupPin,
                modifier       = Modifier.fillMaxWidth().height(56.dp),
                shape          = RoundedCornerShape(16.dp),
                colors         = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues(0.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(GradientPrimary), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LockOpen, null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Text("Set Up Vault", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            TextButton(onClick = onNavigateUp) {
                Text("Not now", color = TextTertiary)
            }
        }
    }
}

// ─── PIN Entry Screen (reused for setup and confirm) ─────────────────────────
@Composable
private fun PinEntryScreen(
    title: String,
    subtitle: String,
    showBackArrow: Boolean,
    onPinComplete: (String) -> Unit,
    onBack: () -> Unit
) {
    var pin        by remember { mutableStateOf("") }
    val haptic     = LocalHapticFeedback.current
    val PIN_LENGTH = 6

    // Auto-submit when all digits entered
    LaunchedEffect(pin) {
        if (pin.length == PIN_LENGTH) {
            val completed = pin
            pin = ""
            onPinComplete(completed)
        }
    }

    Box(Modifier.fillMaxSize().background(Dark1)) {
        Column(
            modifier = Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(16.dp))
            if (showBackArrow) {
                Row(Modifier.fillMaxWidth()) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = TextPrimary)
                    }
                }
            } else {
                Spacer(Modifier.height(48.dp))
            }
            Spacer(Modifier.weight(0.3f))
            Box(
                modifier = Modifier.size(72.dp).clip(RoundedCornerShape(22.dp)).background(ArkViolet.copy(0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Lock, null, tint = ArkViolet, modifier = Modifier.size(36.dp))
            }
            Spacer(Modifier.height(24.dp))
            Text(title, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
            Spacer(Modifier.height(8.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(40.dp))
            PinDots(enteredLength = pin.length, totalLength = PIN_LENGTH)
            Spacer(Modifier.height(48.dp))
            PinNumpad(
                onDigit  = { if (pin.length < PIN_LENGTH) pin += it },
                onDelete = { if (pin.isNotEmpty()) pin = pin.dropLast(1) },
                haptic   = haptic
            )
            Spacer(Modifier.weight(0.5f))
        }
    }
}

// ─── PIN Dots ─────────────────────────────────────────────────────────────────
@Composable
private fun PinDots(enteredLength: Int, totalLength: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        repeat(totalLength) { index ->
            val filled = index < enteredLength
            val scale  by animateFloatAsState(if (filled) 1.25f else 1f, spring(stiffness = Spring.StiffnessMediumLow), label = "dot_$index")
            Box(
                modifier = Modifier
                    .scale(scale)
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(if (filled) ArkViolet else DarkBorder)
            )
        }
    }
}

// ─── PIN Numpad ───────────────────────────────────────────────────────────────
@Composable
private fun PinNumpad(
    onDigit : (String) -> Unit,
    onDelete: () -> Unit,
    haptic  : androidx.compose.ui.hapticfeedback.HapticFeedback
) {
    val keys = listOf("1","2","3","4","5","6","7","8","9","","0","⌫")
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        keys.chunked(3).forEach { row ->
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
            ) {
                row.forEach { key ->
                    Box(
                        modifier = Modifier
                            .size(78.dp)
                            .clip(CircleShape)
                            .background(if (key.isEmpty()) Color.Transparent else Dark3)
                            .then(
                                if (key.isNotEmpty()) Modifier.clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (key == "⌫") onDelete() else onDigit(key)
                                } else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        when (key) {
                            "⌫"  -> Icon(Icons.Rounded.Backspace, null, tint = TextSecondary, modifier = Modifier.size(22.dp))
                            ""   -> {}
                            else -> Text(key, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                        }
                    }
                }
            }
        }
    }
}

// ─── Biometric Setup Screen ───────────────────────────────────────────────────
@Composable
private fun BiometricSetupScreen(onEnable: () -> Unit, onSkip: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Dark1)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(100.dp).clip(RoundedCornerShape(30.dp)).background(ArkTeal.copy(0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Fingerprint, null, tint = ArkTeal, modifier = Modifier.size(52.dp))
            }
            Spacer(Modifier.height(32.dp))
            Text("Enable Biometric?", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
            Spacer(Modifier.height(12.dp))
            Text(
                "Use fingerprint or face unlock to open the vault quickly. Your PIN remains as backup.",
                style      = MaterialTheme.typography.bodyLarge,
                color      = TextSecondary,
                textAlign  = TextAlign.Center,
                lineHeight = 24.sp
            )
            Spacer(Modifier.height(48.dp))
            Button(
                onClick  = onEnable,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape    = RoundedCornerShape(16.dp),
                colors   = ButtonDefaults.buttonColors(containerColor = ArkTeal)
            ) {
                Icon(Icons.Rounded.Fingerprint, null, tint = Color(0xFF003829), modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text("Enable Biometric", color = Color(0xFF003829), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = onSkip) {
                Text("Use PIN only", color = TextTertiary, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

// ─── Vault Lock Screen ────────────────────────────────────────────────────────
@Composable
private fun VaultLockScreen(
    biometricAvailable   : Boolean,
    onPinSubmit          : (String) -> Unit,
    onBiometricRequested : () -> Unit,
    onNavigateUp         : () -> Unit
) {
    var pin        by remember { mutableStateOf("") }
    val haptic     = LocalHapticFeedback.current
    val PIN_LENGTH = 6

    // Auto-trigger biometric on first open if available
    LaunchedEffect(Unit) {
        if (biometricAvailable) onBiometricRequested()
    }

    // Auto-submit PIN
    LaunchedEffect(pin) {
        if (pin.length == PIN_LENGTH) {
            val completed = pin
            pin = ""
            onPinSubmit(completed)
        }
    }

    // Ambient pulsing glow
    val transition = rememberInfiniteTransition(label = "glow")
    val glowAlpha  by transition.animateFloat(
        initialValue = 0.08f, targetValue = 0.22f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Dark0)
    ) {
        // Ambient glow behind icon
        Box(
            modifier = Modifier
                .size(280.dp)
                .align(Alignment.TopCenter)
                .offset(y = 80.dp)
                .blur(80.dp)
                .background(ArkViolet.copy(glowAlpha), CircleShape)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth()) {
                IconButton(onClick = onNavigateUp) {
                    Icon(Icons.Rounded.Close, null, tint = TextTertiary)
                }
            }
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier.size(80.dp).clip(RoundedCornerShape(24.dp)).background(ArkViolet.copy(0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Lock, null, tint = ArkViolet, modifier = Modifier.size(40.dp))
            }
            Spacer(Modifier.height(20.dp))
            Text("Vault", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
            Spacer(Modifier.height(6.dp))
            Text("Enter your PIN", style = MaterialTheme.typography.bodyMedium, color = TextTertiary)
            Spacer(Modifier.height(36.dp))
            PinDots(enteredLength = pin.length, totalLength = PIN_LENGTH)
            Spacer(Modifier.height(44.dp))
            PinNumpad(
                onDigit  = { if (pin.length < PIN_LENGTH) pin += it },
                onDelete = { if (pin.isNotEmpty()) pin = pin.dropLast(1) },
                haptic   = haptic
            )
            Spacer(Modifier.height(24.dp))
            if (biometricAvailable) {
                FilledTonalButton(
                    onClick = onBiometricRequested,
                    shape   = RoundedCornerShape(16.dp),
                    colors  = ButtonDefaults.filledTonalButtonColors(containerColor = Dark3)
                ) {
                    Icon(Icons.Rounded.Fingerprint, null, tint = ArkTeal, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Use Biometric", color = ArkTeal, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.weight(1f))
        }
    }
}

// ─── Vault Unlocked Screen ────────────────────────────────────────────────────
@Composable
private fun VaultUnlockedScreen(
    files       : List<VaultItem>,
    isLoading   : Boolean,
    onImport    : () -> Unit,
    onExport    : (VaultItem) -> Unit,
    onDelete    : (VaultItem) -> Unit,
    onLoadImage : suspend (VaultItem) -> android.graphics.Bitmap?,
    onNavigateUp: () -> Unit
) {
    var viewing by remember { mutableStateOf<VaultItem?>(null) }

    viewing?.let { item ->
        VaultImageViewer(item = item, loadImage = onLoadImage, onDismiss = { viewing = null })
    }

    Scaffold(
        containerColor = Dark1,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Dark2)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onNavigateUp) {
                        Icon(Icons.Rounded.Close, null, tint = TextPrimary)
                    }
                    Row(
                        modifier              = Modifier.weight(1f).padding(horizontal = 4.dp),
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Lock, null, tint = ArkViolet, modifier = Modifier.size(16.dp))
                        Text("Secret Vault", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = TextPrimary)
                    }
                    IconButton(
                        onClick  = onImport,
                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(ArkViolet.copy(0.18f))
                    ) {
                        Icon(Icons.Rounded.Add, null, tint = ArkViolet, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                }
                HorizontalDivider(color = DarkBorder, thickness = 0.5.dp)
            }
        }
    ) { padding ->
        when {
            isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ArkViolet)
            }

            files.isEmpty() -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier            = Modifier.padding(40.dp)
                ) {
                    Icon(Icons.Rounded.Lock, null, tint = TextTertiary.copy(0.4f), modifier = Modifier.size(72.dp))
                    Text("Vault is empty", color = TextTertiary, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    Text("Tap  +  to import files", color = TextTertiary.copy(0.6f), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                }
            }

            else -> LazyColumn(
                contentPadding = PaddingValues(top = 8.dp, bottom = 80.dp),
                modifier       = Modifier.padding(padding)
            ) {
                items(files, key = { it.id }) { item ->
                    VaultFileRow(
                        item     = item,
                        onView   = { viewing = item },
                        onExport = { onExport(item) },
                        onDelete = { onDelete(item) }
                    )
                }
            }
        }
    }
}

// ─── Vault File Row ───────────────────────────────────────────────────────────
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VaultFileRow(
    item    : VaultItem,
    onView  : () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }
    val fileType   = FileType.fromExtension(item.originalName.substringAfterLast(".", ""))
    var showMenu   by remember { mutableStateOf(false) }

    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = { if (fileType == FileType.IMAGE) onView() }, onLongClick = { showMenu = true })
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // File type icon
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(fileTypeColor(fileType).copy(0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(fileTypeIcon(fileType), null, tint = fileTypeColor(fileType), modifier = Modifier.size(26.dp))
            }

            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    item.originalName,
                    style     = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color     = TextPrimary,
                    maxLines  = 1,
                    overflow  = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(formatFileSize(item.size), style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                    Text("·", color = DarkBorder, style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Added ${dateFormat.format(Date(item.dateAdded))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextTertiary
                    )
                }
            }

            // Lock badge
            Box(
                modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(ArkViolet.copy(0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Lock, null, tint = ArkViolet.copy(0.7f), modifier = Modifier.size(14.dp))
            }

            IconButton(onClick = { showMenu = true }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.MoreVert, null, tint = TextTertiary, modifier = Modifier.size(18.dp))
            }
        }

        HorizontalDivider(
            modifier  = Modifier.align(Alignment.BottomCenter).padding(start = 78.dp, end = 16.dp),
            color     = DarkDivider,
            thickness = 0.5.dp
        )

        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }, modifier = Modifier.background(Dark4)) {
            DropdownMenuItem(
                text         = { Text("Export to Downloads", color = TextPrimary, style = MaterialTheme.typography.bodyMedium) },
                leadingIcon  = { Icon(Icons.Rounded.FileDownload, null, tint = ArkTeal, modifier = Modifier.size(18.dp)) },
                onClick      = { showMenu = false; onExport() }
            )
            DropdownMenuItem(
                text         = { Text("Delete Forever", color = ArkRose, style = MaterialTheme.typography.bodyMedium) },
                leadingIcon  = { Icon(Icons.Rounded.DeleteForever, null, tint = ArkRose, modifier = Modifier.size(18.dp)) },
                onClick      = { showMenu = false; onDelete() }
            )
        }
    }
}

// ─── Export Confirm Sheet ─────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExportConfirmSheet(
    item     : VaultItem,
    onExport : () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor   = Dark3,
        tonalElevation   = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Export File", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text(
                "\"${item.originalName}\" will be moved to your Downloads folder and removed from the vault.",
                style      = MaterialTheme.typography.bodyMedium,
                color      = TextSecondary,
                lineHeight = 20.sp
            )
            Button(
                onClick  = onExport,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape    = RoundedCornerShape(14.dp),
                colors   = ButtonDefaults.buttonColors(containerColor = ArkViolet)
            ) {
                Icon(Icons.Rounded.FileDownload, null, tint = Color.White)
                Spacer(Modifier.width(8.dp))
                Text("Move to Downloads", color = Color.White, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Cancel", color = TextTertiary)
            }
        }
    }
}

// ─── Biometric Prompt Helper (fingerprint only) ───────────────────────────────
fun showBiometricPrompt(
    activity :FragmentActivity,
    title    : String,
    subtitle : String,
    onSuccess: () -> Unit,
    onFail   : () -> Unit
) {
    try {
        val executor = ContextCompat.getMainExecutor(activity)
        BiometricPrompt(
            activity, executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON) {
                        onFail()
                    }
                }
                override fun onAuthenticationFailed() { }
            }
        ).authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setNegativeButtonText("Use PIN instead")
                .setAllowedAuthenticators(BIOMETRIC_STRONG)
                .setConfirmationRequired(false)
                .build()
        )
    } catch (e: Exception) {
        onFail()
    }
}