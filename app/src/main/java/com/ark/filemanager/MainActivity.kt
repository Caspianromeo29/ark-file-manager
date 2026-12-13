package com.ark.filemanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.rememberNavController
import com.ark.filemanager.navigation.ArkNavHost
import com.ark.filemanager.navigation.Screen
import com.ark.filemanager.ui.theme.ArkTheme
import com.ark.filemanager.utils.AppPreferences
import androidx.fragment.app.FragmentActivity

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ArkTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ArkApp(activity = this@MainActivity)
                }
            }
        }
    }
}

@Composable
fun ArkApp(activity: FragmentActivity) {
    val context       = LocalContext.current
    val prefs         = remember { AppPreferences(context) }
    val navController = rememberNavController()

    val startDestination = if (prefs.onboardingComplete)
        Screen.Home.route
    else
        Screen.Onboarding.route

    ArkNavHost(
        navController    = navController,
        startDestination = startDestination,
        activity         = activity
    )
}