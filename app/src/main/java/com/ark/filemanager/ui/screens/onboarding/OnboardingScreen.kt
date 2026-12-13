package com.ark.filemanager.ui.screens.onboarding

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import com.ark.filemanager.utils.AppPreferences
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.*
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
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ark.filemanager.ui.theme.*
import com.ark.filemanager.utils.PermissionUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class OnboardingPage(
    val icon: ImageVector,
    val iconTint: Color,
    val gradientColors: List<Color>,
    val title: String,
    val subtitle: String,
    val features: List<Pair<ImageVector, String>>
)

private val onboardingPages = listOf(
    OnboardingPage(
        icon = Icons.Rounded.Folder,
        iconTint = FileColorFolder,
        gradientColors = listOf(Color(0xFF7C5CFC), Color(0xFF5B3DD4)),
        title = "Your Files,\nYour Rules",
        subtitle = "A beautiful, fast file manager built around privacy. No ads. No tracking. No nonsense.",
        features = listOf(
            Icons.Rounded.Shield to "100% private — no data collected",
            Icons.Rounded.Speed to "Blazing fast with smooth animations",
            Icons.Rounded.AutoAwesome to "Clean UI designed for everyone",
        )
    ),
    OnboardingPage(
        icon = Icons.Rounded.LockOpen,
        iconTint = ArkTeal,
        gradientColors = listOf(Color(0xFF00F0C8), Color(0xFF007A62)),
        title = "One Permission,\nFull Control",
        subtitle = "Ark needs access to your storage to manage your files. This is stored only on your device.",
        features = listOf(
            Icons.Rounded.FolderOpen to "Browse all folders & files",
            Icons.Rounded.ContentCopy to "Copy, move, rename & delete",
            Icons.Rounded.Search to "Search across your entire storage",
        )
    ),
    OnboardingPage(
        icon = Icons.Rounded.CheckCircle,
        iconTint = ArkViolet,
        gradientColors = GradientAurora,
        title = "You're Ready\nto Go!",
        subtitle = "Ark is set up and ready. All your files are right here, organized beautifully.",
        features = listOf(
            Icons.Rounded.Home to "Home dashboard with storage overview",
            Icons.Rounded.History to "Recent files at a glance",
            Icons.Rounded.Category to "Smart categories by file type",
        )
    )
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(onComplete: () -> Unit) {
    val context     = LocalContext.current
    val prefs       = remember { AppPreferences(context) }   // ADD THIS
    val lifecycle   = LocalLifecycleOwner.current
    val pagerState  = rememberPagerState { onboardingPages.size }
    val scope       = rememberCoroutineScope()
    var permGranted by remember {
        mutableStateOf(
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R)
                android.os.Environment.isExternalStorageManager()
            else
                true
        )
    }

    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permGranted = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R)
                    android.os.Environment.isExternalStorageManager()
                else
                    true
            }
        }
        lifecycle.lifecycle.addObserver(observer)
        onDispose { lifecycle.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(permGranted) {
        if (permGranted && pagerState.currentPage == 1) {
            delay(800)
            pagerState.animateScrollToPage(2)
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results.values.all { it }
        permGranted = granted
        if (!granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            PermissionUtils.openManageAllFilesSettings(context)
        }
    }

    // Wraps onComplete — saves flag first so onboarding never shows again
    val handleComplete = {
        prefs.onboardingComplete = true   // SAVE FLAG HERE
        onComplete()
    }

    Box(modifier = Modifier.fillMaxSize().background(Dark1)) {
        AmbientGlow(page = pagerState.currentPage)
        Column(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
            if (pagerState.currentPage < onboardingPages.size - 1) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    TextButton(onClick = {
                        scope.launch { pagerState.animateScrollToPage(onboardingPages.size - 1) }
                    }) {
                        Text("Skip", color = TextSecondary, style = MaterialTheme.typography.labelLarge)
                    }
                }
            } else {
                Spacer(Modifier.height(56.dp))
            }

            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth().weight(1f)) { pageIndex ->
                OnboardingPageContent(
                    page = onboardingPages[pageIndex],
                    isPermissionPage = pageIndex == 1,
                    permissionGranted = permGranted
                )
            }

            OnboardingBottom(
                currentPage       = pagerState.currentPage,
                totalPages        = onboardingPages.size,
                isPermissionPage  = pagerState.currentPage == 1,
                isLastPage        = pagerState.currentPage == onboardingPages.size - 1,
                permissionGranted = permGranted,
                onNext            = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
                onGrantPermission = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        // Open ALL FILES ACCESS settings directly
                        try {
                            val intent = android.content.Intent(
                                android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                android.net.Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            // Fallback
                            val intent = android.content.Intent(
                                android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION
                            )
                            context.startActivity(intent)
                        }
                    } else {
                        permLauncher.launch(PermissionUtils.getRequiredPermissions())
                    }
                },
                onComplete = handleComplete   // USE WRAPPED VERSION
            )
        }
    }
}
@Composable
private fun OnboardingPageContent(page: OnboardingPage, isPermissionPage: Boolean, permissionGranted: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "float")
    val floatY by infiniteTransition.animateFloat(
        initialValue = -8f, targetValue = 8f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "floatY"
    )
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(modifier = Modifier.size(140.dp).offset(y = floatY.dp), contentAlignment = Alignment.Center) {
            Box(modifier = Modifier.size(140.dp).clip(CircleShape).background(
                Brush.radialGradient(colors = listOf(page.iconTint.copy(alpha = 0.25f), Color.Transparent))
            ))
            Box(
                modifier = Modifier.size(100.dp).clip(RoundedCornerShape(32.dp)).background(
                    Brush.linearGradient(colors = page.gradientColors, start = Offset(0f, 0f), end = Offset(100f, 100f))
                ),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = page.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(52.dp))
            }
        }
        Spacer(Modifier.height(40.dp))
        Text(page.title, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.ExtraBold, color = TextPrimary, textAlign = TextAlign.Center, lineHeight = 38.sp)
        Spacer(Modifier.height(16.dp))
        Text(page.subtitle, style = MaterialTheme.typography.bodyLarge, color = TextSecondary, textAlign = TextAlign.Center, lineHeight = 24.sp)
        Spacer(Modifier.height(36.dp))
        Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
            page.features.forEach { (icon, text) -> FeatureRow(icon, text, page.iconTint) }
        }
    }
}

@Composable
private fun FeatureRow(icon: ImageVector, text: String, accentColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GlassWhite10).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(accentColor.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
            Icon(imageVector = icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
        }
        Text(text = text, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun AmbientGlow(page: Int) {
    val glowColors = listOf(
        listOf(ArkViolet.copy(alpha = 0.15f), Color.Transparent),
        listOf(ArkTeal.copy(alpha = 0.12f), Color.Transparent),
        listOf(ArkViolet.copy(alpha = 0.18f), ArkRose.copy(alpha = 0.08f), Color.Transparent)
    )
    Box(modifier = Modifier.fillMaxSize().background(
        Brush.radialGradient(colors = glowColors.getOrElse(page) { glowColors[0] }, center = Offset(0.5f, 0.3f), radius = 800f)
    ))
}

@Composable
private fun OnboardingBottom(
    currentPage: Int, totalPages: Int, isPermissionPage: Boolean, isLastPage: Boolean,
    permissionGranted: Boolean, onNext: () -> Unit, onGrantPermission: () -> Unit, onComplete: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(totalPages) { index ->
                val width by animateDpAsState(targetValue = if (index == currentPage) 28.dp else 8.dp, animationSpec = spring(stiffness = Spring.StiffnessMediumLow), label = "w")
                val color by animateColorAsState(targetValue = if (index == currentPage) ArkViolet else DarkBorder, label = "c")
                Box(modifier = Modifier.height(8.dp).width(width).clip(CircleShape).background(color))
            }
        }
        Button(
            onClick = when {
                isLastPage -> onComplete
                isPermissionPage && !permissionGranted -> onGrantPermission
                else -> onNext
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            contentPadding = PaddingValues(0.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.linearGradient(if (isPermissionPage && !permissionGranted) GradientTeal else GradientPrimary),
                    shape = RoundedCornerShape(16.dp)
                ),
                contentAlignment = Alignment.Center
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (isPermissionPage && !permissionGranted) {
                        Icon(imageVector = Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(20.dp), tint = Color.White)
                    }
                    Text(
                        text = when {
                            isLastPage -> "Open Ark"
                            isPermissionPage && !permissionGranted -> "Grant Storage Access"
                            isPermissionPage && permissionGranted  -> "Permission Granted ✓"
                            else -> "Continue"
                        },
                        color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        if (isPermissionPage) {
            Text(
                text = if (permissionGranted) "✓ Access granted — moving to next page…" else "You'll be taken to Settings — just toggle the switch",
                style = MaterialTheme.typography.bodySmall,
                color = if (permissionGranted) ArkTeal else TextTertiary,
                textAlign = TextAlign.Center
            )
        }
    }
}