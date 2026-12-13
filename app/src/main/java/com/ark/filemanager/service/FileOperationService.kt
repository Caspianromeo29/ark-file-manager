package com.ark.filemanager.service

import android.annotation.SuppressLint
import android.app.*
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.ark.filemanager.R

class FileOperationService : Service() {

    companion object {
        const val CHANNEL_ID = "ark_file_ops"
        const val CHANNEL_NAME = "File Operations"
        const val NOTIFICATION_ID = 1001

        const val ACTION_COPY   = "ark.action.COPY"
        const val ACTION_MOVE   = "ark.action.MOVE"
        const val ACTION_DELETE = "ark.action.DELETE"
        const val ACTION_CANCEL = "ark.action.CANCEL"

        const val EXTRA_FILES       = "extra_files"
        const val EXTRA_DESTINATION = "extra_destination"
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = buildNotification("Preparing...", 0, 0)
        startForeground(NOTIFICATION_ID, notification)
        return START_NOT_STICKY
    }

    // ─── Update progress notification ─────────────────────────────────────────
    @SuppressLint("NotificationPermission")
    fun updateProgress(fileName: String, current: Int, total: Int) {
        val notification = buildNotification(
            text = "Processing: $fileName",
            progress = current,
            max = total
        )
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, notification)
    }

    @SuppressLint("NotificationPermission")
    fun completeOperation(message: String = "Operation complete") {
        val notification = buildNotification(message, 0, 0, isDone = true)
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, notification)
        stopForeground(STOP_FOREGROUND_DETACH)
        stopSelf()
    }

    // ─── Notification Builder ──────────────────────────────────────────────────
    private fun buildNotification(
        text: String,
        progress: Int,
        max: Int,
        isDone: Boolean = false
    ): Notification {
        val cancelIntent = Intent(this, FileOperationService::class.java).apply {
            action = ACTION_CANCEL
        }
        val cancelPi = PendingIntent.getService(
            this, 0, cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(if (isDone) "Done" else "Ark — Working")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_menu_manage) // Replace with @drawable/ic_ark_notif
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(!isDone)
            .apply {
                if (!isDone && max > 0) {
                    setProgress(max, progress, false)
                    addAction(android.R.drawable.ic_delete, "Cancel", cancelPi)
                } else if (isDone) {
                    setProgress(0, 0, false)
                    setAutoCancel(true)
                } else {
                    setProgress(0, 0, true) // indeterminate
                }
            }
            .build()
    }

    // ─── Create Notification Channel ──────────────────────────────────────────
    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows progress for file copy, move, and delete operations"
            setShowBadge(false)
        }
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }
}
