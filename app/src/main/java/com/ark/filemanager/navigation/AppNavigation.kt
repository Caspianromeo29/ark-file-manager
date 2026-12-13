package com.ark.filemanager.navigation

import androidx.activity.ComponentActivity
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.ark.filemanager.data.model.FileType
import com.ark.filemanager.data.model.FileItem
import com.ark.filemanager.ui.screens.browse.BrowseScreen
import com.ark.filemanager.ui.screens.browse.ClipboardViewModel
import com.ark.filemanager.ui.screens.category.CategoryBrowseScreen
import com.ark.filemanager.ui.screens.home.HomeScreen
import com.ark.filemanager.ui.screens.imageviewer.ImageViewerScreen
import com.ark.filemanager.ui.screens.onboarding.OnboardingScreen
import com.ark.filemanager.ui.screens.search.SearchScreen
import com.ark.filemanager.ui.screens.settings.SettingsScreen
import com.ark.filemanager.ui.screens.vault.VaultScreen
import java.net.URLDecoder
import java.net.URLEncoder
import androidx.fragment.app.FragmentActivity

sealed class Screen(val route: String) {
    object Onboarding  : Screen("onboarding")
    object Home        : Screen("home")
    object Browse      : Screen("browse/{path}") {
        fun createRoute(path: String) = "browse/${URLEncoder.encode(path, "UTF-8")}"
    }
    object VaultBrowse : Screen("vaultbrowse/{path}") {
        fun createRoute(path: String) = "vaultbrowse/${URLEncoder.encode(path, "UTF-8")}"
    }
    object Category    : Screen("category/{fileType}") {
        fun createRoute(fileType: FileType) = "category/${fileType.name}"
    }
    object Search      : Screen("search")
    object Settings    : Screen("settings")
    object Vault       : Screen("vault")
    object ImageViewer : Screen("imageviewer/{folderPath}/{startIndex}") {
        fun createRoute(folderPath: String, startIndex: Int) =
            "imageviewer/${URLEncoder.encode(folderPath, "UTF-8")}/$startIndex"
    }
}

// Shared image list passed between BrowseScreen and ImageViewerScreen
object ImageCache {
    var images: List<FileItem> = emptyList()
}

@Composable
fun ArkNavHost(
    navController: NavHostController,
    startDestination: String,
    activity: FragmentActivity
) {
    val clipboardViewModel: ClipboardViewModel = viewModel()
    val vaultViewModel: com.ark.filemanager.ui.screens.vault.VaultViewModel = viewModel()

    DisposableEffect(navController, activity) {
        val destinationListener = NavController.OnDestinationChangedListener { controller, _, _ ->
            val vaultInStack = runCatching { controller.getBackStackEntry(Screen.Vault.route) }.isSuccess
            if (!vaultInStack) vaultViewModel.lock()
        }
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) vaultViewModel.lock()
        }
        navController.addOnDestinationChangedListener(destinationListener)
        activity.lifecycle.addObserver(lifecycleObserver)
        onDispose {
            navController.removeOnDestinationChangedListener(destinationListener)
            activity.lifecycle.removeObserver(lifecycleObserver)
        }
    }

    NavHost(
        navController       = navController,
        startDestination    = startDestination,
        enterTransition     = { fadeIn(tween(280)) + slideInHorizontally(tween(280)) { it / 12 } },
        exitTransition      = { fadeOut(tween(200)) },
        popEnterTransition  = { fadeIn(tween(280)) },
        popExitTransition   = { fadeOut(tween(200)) + slideOutHorizontally(tween(280)) { it / 12 } }
    ) {

        composable(Screen.Onboarding.route) {
            OnboardingScreen(
                onComplete = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateToBrowse   = { path -> navController.navigate(Screen.Browse.createRoute(path)) },
                onNavigateToSearch   = { navController.navigate(Screen.Search.route) },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                onNavigateToCategory = { fileType -> navController.navigate(Screen.Category.createRoute(fileType)) },
                onOpenImageViewer    = { images, startIndex ->
                    ImageCache.images = images
                    navController.navigate(Screen.ImageViewer.createRoute("", startIndex))
                },
                onOpenVault = { navController.navigate(Screen.Vault.route) }
            )
        }

        composable(
            route     = Screen.Browse.route,
            arguments = listOf(navArgument("path") { type = NavType.StringType })
        ) { backStack ->
            val path = URLDecoder.decode(backStack.arguments?.getString("path") ?: "", "UTF-8")
            BrowseScreen(
                path               = path,
                clipboardViewModel = clipboardViewModel,
                onNavigateUp       = { navController.popBackStack() },
                onNavigateToPath   = { newPath -> navController.navigate(Screen.Browse.createRoute(newPath)) },
                onNavigateToSearch = { navController.navigate(Screen.Search.route) },
                onOpenImageViewer  = { images, startIndex ->
                    ImageCache.images = images
                    navController.navigate(Screen.ImageViewer.createRoute("", startIndex))
                },
                onMoveToVault      = null
            )
        }

        composable(
            route     = Screen.VaultBrowse.route,
            arguments = listOf(navArgument("path") { type = NavType.StringType })
        ) { backStack ->
            val path = URLDecoder.decode(backStack.arguments?.getString("path") ?: "", "UTF-8")
            BrowseScreen(
                path               = path,
                clipboardViewModel = clipboardViewModel,
                onNavigateUp       = { navController.popBackStack() },
                onNavigateToPath   = { newPath -> navController.navigate(Screen.VaultBrowse.createRoute(newPath)) },
                onNavigateToSearch = { navController.navigate(Screen.Search.route) },
                onOpenImageViewer  = { images, startIndex ->
                    ImageCache.images = images
                    navController.navigate(Screen.ImageViewer.createRoute("", startIndex))
                },
                onMoveToVault = { file ->
                    vaultViewModel.importFileFromPath(file)
                    navController.popBackStack(Screen.Vault.route, inclusive = false)
                }
            )
        }

        composable(
            route     = Screen.Category.route,
            arguments = listOf(navArgument("fileType") { type = NavType.StringType })
        ) { backStack ->
            val typeName = backStack.arguments?.getString("fileType") ?: FileType.OTHER.name
            val fileType = try { FileType.valueOf(typeName) } catch (_: Exception) { FileType.OTHER }
            CategoryBrowseScreen(
                fileType           = fileType,
                clipboardViewModel = clipboardViewModel,
                onNavigateUp       = { navController.popBackStack() },
                onOpenFile         = { file -> navController.navigate(Screen.Browse.createRoute(file.path)) },
                onOpenImageViewer  = { images, startIndex ->
                    ImageCache.images = images
                    navController.navigate(Screen.ImageViewer.createRoute("", startIndex))
                }
            )
        }

        composable(Screen.Search.route) {
            SearchScreen(
                onNavigateUp     = { navController.popBackStack() },
                onNavigateToFile = { path -> navController.navigate(Screen.Browse.createRoute(path)) }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(onNavigateUp = { navController.popBackStack() })
        }

        composable(Screen.Vault.route) {
            VaultScreen(
                viewModel    = vaultViewModel,
                activity     = activity,
                onNavigateUp = { navController.popBackStack() },
                onNavigateToBrowseForImport = {
                    navController.navigate(
                        Screen.VaultBrowse.createRoute(
                            android.os.Environment.getExternalStorageDirectory().absolutePath
                        )
                    )
                }
            )
        }

        composable(
            route     = Screen.ImageViewer.route,
            arguments = listOf(
                navArgument("folderPath")  { type = NavType.StringType },
                navArgument("startIndex")  { type = NavType.IntType }
            )
        ) { backStack ->
            val startIndex = backStack.arguments?.getInt("startIndex") ?: 0
            ImageViewerScreen(
                images     = ImageCache.images,
                startIndex = startIndex,
                onNavigateUp = { navController.popBackStack() }
            )
        }
    }
}
