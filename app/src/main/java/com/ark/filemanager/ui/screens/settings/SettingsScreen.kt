package com.ark.filemanager.ui.screens.settings

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.ark.filemanager.ui.theme.*
import com.ark.filemanager.utils.PermissionUtils

@Composable
fun SettingsScreen(onNavigateUp: () -> Unit) {
    val context = LocalContext.current
    var showHidden        by remember { mutableStateOf(false) }
    var gridViewDefault   by remember { mutableStateOf(false) }
    var hapticFeedback    by remember { mutableStateOf(true) }
    var dynamicColor      by remember { mutableStateOf(true) }
    var darkTheme         by remember { mutableStateOf(true) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Dark1,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onNavigateUp) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = TextPrimary)
                }
                Text(
                    "Settings",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PrivacyBadgeCard()

            Spacer(Modifier.height(4.dp))

            // ── Appearance ───────────────────────────────────────────────────
            SettingsSection(title = "Appearance") {
                SettingsToggleItem(
                    icon = Icons.Rounded.DarkMode,
                    iconColor = ArkViolet,
                    title = "Dark Theme",
                    subtitle = "Use dark background everywhere",
                    checked = darkTheme,
                    onCheckedChange = { darkTheme = it }
                )
                SettingsDivider()
                SettingsToggleItem(
                    icon = Icons.Rounded.Palette,
                    iconColor = ArkTeal,
                    title = "Dynamic Color",
                    subtitle = "Match app colors to your wallpaper (Android 12+)",
                    checked = dynamicColor,
                    onCheckedChange = { dynamicColor = it }
                )
                SettingsDivider()
                SettingsToggleItem(
                    icon = Icons.Rounded.GridView,
                    iconColor = FileColorImage,
                    title = "Grid View by Default",
                    subtitle = "Show files as a grid instead of list",
                    checked = gridViewDefault,
                    onCheckedChange = { gridViewDefault = it }
                )
            }

            Spacer(Modifier.height(4.dp))

            // ── Files ────────────────────────────────────────────────────────
            SettingsSection(title = "Files") {
                SettingsToggleItem(
                    icon = Icons.Rounded.VisibilityOff,
                    iconColor = TextSecondary,
                    title = "Show Hidden Files",
                    subtitle = "Show files and folders starting with a dot",
                    checked = showHidden,
                    onCheckedChange = { showHidden = it }
                )
                SettingsDivider()
                SettingsToggleItem(
                    icon = Icons.Rounded.Vibration,
                    iconColor = FileColorAudio,
                    title = "Haptic Feedback",
                    subtitle = "Vibrate on selection and actions",
                    checked = hapticFeedback,
                    onCheckedChange = { hapticFeedback = it }
                )
            }

            Spacer(Modifier.height(4.dp))

            // ── Permissions ──────────────────────────────────────────────────
            SettingsSection(title = "Permissions") {
                val hasPermission = PermissionUtils.hasFullStorageAccess(context)
                SettingsActionItem(
                    icon = Icons.Rounded.FolderOpen,
                    iconColor = if (hasPermission) ArkTeal else ArkRose,
                    title = "Storage Access",
                    subtitle = if (hasPermission) "Full access granted ✓" else "Tap to grant access",
                    onClick = { PermissionUtils.openManageAllFilesSettings(context) }
                )
                SettingsDivider()
                SettingsActionItem(
                    icon = Icons.Rounded.AppSettingsAlt,
                    iconColor = ArkViolet,
                    title = "App Permissions",
                    subtitle = "View all permissions in Android Settings",
                    onClick = { PermissionUtils.openAppSettings(context) }
                )
            }

            Spacer(Modifier.height(4.dp))

            // ── About ────────────────────────────────────────────────────────
            SettingsSection(title = "About") {
                SettingsInfoItem(
                    icon = Icons.Rounded.Info,
                    iconColor = ArkVioletLight,
                    title = "Version",
                    value = "1.1.0"
                )
                SettingsDivider()
                SettingsInfoItem(
                    icon = Icons.Rounded.SignalWifiOff,
                    iconColor = ArkTeal,
                    title = "Internet Permission",
                    value = "Not used"
                )
                SettingsDivider()
                SettingsInfoItem(
                    icon = Icons.Rounded.Shield,
                    iconColor = ArkTeal,
                    title = "Data Collection",
                    value = "None"
                )
                SettingsDivider()
                SettingsInfoItem(
                    icon = Icons.Rounded.Block,
                    iconColor = ArkTeal,
                    title = "Ads",
                    value = "Never"
                )
                SettingsDivider()
                SettingsActionItem(
                    icon = Icons.Rounded.Policy,
                    iconColor = ArkViolet,
                    title = "Privacy Policy",
                    subtitle = "Read our full privacy commitment",
                    onClick = { showPrivacyDialog = true }
                )
            }

            Spacer(Modifier.height(32.dp))

            Text(
                "Built with ❤️ for privacy",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                style = MaterialTheme.typography.bodySmall,
                color = TextTertiary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }

    // ─── Privacy Policy Dialog ────────────────────────────────────────────────
    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor   = Dark3,
            icon  = { Icon(Icons.Rounded.Policy, null, tint = ArkViolet) },
            title = {
                Text(
                    "Privacy Policy",
                    color      = TextPrimary,
                    style      = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PrivacySection("No Data Collection",
                        "Ark does not collect, store, transmit or sell any personal data. Ever. Your files stay on your device.")
                    PrivacySection("No Internet Access",
                        "Ark does not have internet permission. It is physically impossible for this app to send anything outside your device.")
                    PrivacySection("No Ads",
                        "Ark contains zero advertisements and is not connected to any ad network.")
                    PrivacySection("No Analytics",
                        "We use no analytics SDK, no crash reporter that phones home, and no usage tracking of any kind.")
                    PrivacySection("Storage Permission",
                        "Ark requests storage access solely to let you manage your own files. This data never leaves your device.")
                    Text(
                        "Last updated: January 2025",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextTertiary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("Got it", color = ArkViolet, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

// ─── Privacy Badge ─────────────────────────────────────────────────────────────
@Composable
private fun PrivacyBadgeCard() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF0D2B1A), Color(0xFF0D1F2B))))
            .border(1.dp, ArkTeal.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
            .padding(20.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(ArkTeal.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Shield, null, tint = ArkTeal, modifier = Modifier.size(28.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Privacy Guaranteed",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = ArkTeal
                )
                Text(
                    "No ads · No tracking · No internet · No data collection",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}

// ─── Settings Section ─────────────────────────────────────────────────────────
@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        Text(
            title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = ArkVioletLight,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp,
            modifier = Modifier.padding(bottom = 10.dp, start = 4.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Dark3),
            content = content
        )
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 64.dp),
        color = DarkDivider,
        thickness = 0.5.dp
    )
}

// ─── Toggle Item ──────────────────────────────────────────────────────────────
@Composable
private fun SettingsToggleItem(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SettingsIcon(icon, iconColor)
        Column(Modifier.weight(1f)) {
            Text(title, color = TextPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = TextTertiary, style = MaterialTheme.typography.bodySmall)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor   = Color.White,
                checkedTrackColor   = ArkViolet,
                uncheckedThumbColor = TextTertiary,
                uncheckedTrackColor = DarkBorder
            )
        )
    }
}

// ─── Action Item ──────────────────────────────────────────────────────────────
@Composable
private fun SettingsActionItem(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SettingsIcon(icon, iconColor)
        Column(Modifier.weight(1f)) {
            Text(title, color = TextPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = TextTertiary, style = MaterialTheme.typography.bodySmall)
        }
        Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, null, tint = TextTertiary, modifier = Modifier.size(14.dp))
    }
}

// ─── Info Item ────────────────────────────────────────────────────────────────
@Composable
private fun SettingsInfoItem(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SettingsIcon(icon, iconColor)
        Text(title, color = TextPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Text(value, color = TextTertiary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
    }
}

// ─── Settings Icon ────────────────────────────────────────────────────────────
@Composable
private fun SettingsIcon(icon: ImageVector, color: Color) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
    }
}

// ─── Privacy Section ──────────────────────────────────────────────────────────
@Composable
private fun PrivacySection(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = ArkVioletLight)
        Text(body, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}