package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.work.*
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.GifDecoder
import com.example.data.ChatSyncWorker
import java.util.concurrent.TimeUnit

class NotesApplication : Application(), ImageLoaderFactory {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        scheduleSync()
        com.example.data.NtfyManager.startSubscription(this)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                if (Build.VERSION.SDK_INT >= 28) {
                    add(coil.decode.ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Messages"
            val descriptionText = "Silent badge support for new messages"
            val importance = NotificationManager.IMPORTANCE_LOW // Low importance hides from status bar but keeps badge
            val channel = NotificationChannel("chat_notifications", name, importance).apply {
                description = descriptionText
                setShowBadge(true)
                enableLights(false)
                enableVibration(false)
                setSound(null, null)
            }
            val notificationManager: NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun scheduleSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val syncRequest = OneTimeWorkRequestBuilder<ChatSyncWorker>()
            .setInitialDelay(2, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .addTag("ChatSync")
            .build()

        WorkManager.getInstance(this).enqueueUniqueWork(
            "ChatSyncWork",
            ExistingWorkPolicy.REPLACE,
            syncRequest
        )
    }
}
