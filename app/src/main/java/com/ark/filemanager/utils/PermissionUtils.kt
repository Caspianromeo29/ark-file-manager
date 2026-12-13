package com.ark.filemanager.utils

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.result.ActivityResultLauncher

object PermissionUtils {

    // ─── Permission State ──────────────────────────────────────────────────────
    enum class StoragePermissionState {
        GRANTED_FULL,       // MANAGE_EXTERNAL_STORAGE or legacy WRITE
        GRANTED_PARTIAL,    // READ_MEDIA_* on Android 13+
        DENIED,             // Denied, can request again
        PERMANENTLY_DENIED  // Must go to settings
    }

    fun getStoragePermissionState(context: Context): StoragePermissionState {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                if (Environment.isExternalStorageManager()) StoragePermissionState.GRANTED_FULL
                else StoragePermissionState.DENIED
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.M -> {
                val write = context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                if (write == android.content.pm.PackageManager.PERMISSION_GRANTED)
                    StoragePermissionState.GRANTED_FULL
                else StoragePermissionState.DENIED
            }
            else -> StoragePermissionState.GRANTED_FULL
        }
    }

    fun hasFullStorageAccess(context: Context): Boolean {
        return getStoragePermissionState(context) == StoragePermissionState.GRANTED_FULL
    }

    // ─── Required Permissions by API Level ────────────────────────────────────
    fun getRequiredPermissions(): Array<String> {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO
            )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.M -> arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            )
            else -> emptyArray()
        }
    }

    // ─── Open All-Files Permission Settings ───────────────────────────────────
    fun openManageAllFilesSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
                context.startActivity(intent)
            } catch (e: Exception) {
                val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                context.startActivity(intent)
            }
        }
    }

    // ─── Open App Settings ────────────────────────────────────────────────────
    fun openAppSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        context.startActivity(intent)
    }

    // ─── Onboarding Step Model ────────────────────────────────────────────────
    data class OnboardingStep(
        val id: Int,
        val title: String,
        val description: String,
        val illustration: String, // resource name
        val permissionRequired: Boolean,
        val actionLabel: String
    )

    fun getOnboardingSteps(): List<OnboardingStep> = listOf(
        OnboardingStep(
            id = 1,
            title = "Your Files, Your Rules",
            description = "Ark gives you complete control over your storage — fast, clean, and private. No ads. No tracking. Ever.",
            illustration = "onboarding_welcome",
            permissionRequired = false,
            actionLabel = "Get Started"
        ),
        OnboardingStep(
            id = 2,
            title = "One Permission, Full Access",
            description = "To manage your files, Ark needs access to your storage. Tap below and toggle the switch to grant access.",
            illustration = "onboarding_permission",
            permissionRequired = true,
            actionLabel = "Grant Storage Access"
        ),
        OnboardingStep(
            id = 3,
            title = "You're All Set!",
            description = "Ark is ready. All your files are organized and accessible in one beautiful place.",
            illustration = "onboarding_done",
            permissionRequired = false,
            actionLabel = "Open Ark"
        )
    )
}
