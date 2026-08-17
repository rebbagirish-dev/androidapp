package com.example.data

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.ui.NotesViewModel

class ChatSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences("secure_notes_prefs", Context.MODE_PRIVATE)
        val roomId = prefs.getString("chat_room_id", "") ?: ""
        val username = prefs.getString("chat_username", "") ?: ""

        if (roomId.isBlank() || username.isBlank()) return Result.success()

        try {
            val history = RailwayService.fetchMessages(applicationContext, roomId, username, 0, 10)
            val locallyDeleted = prefs.getStringSet("deleted_for_me", emptySet()) ?: emptySet()
            
            // We can't easily access the repository here without a lot of DI setup
            // For a simple worker, we can just check if any message is NOT from user AND not READ
            // and if its timestamp is newer than what we've seen? 
            // Actually, triggerNotification in ViewModel already handles sound/vibrate.
            // But we need a SYSTEM notification for the badge.
            
            val hasNew = history.any { 
                !it.isFromUser && 
                it.status != MessageStatus.READ && 
                !locallyDeleted.contains(it.firestoreDocumentName)
            }

            if (hasNew) {
                showSystemNotification()
            }

            return Result.success()
        } catch (e: Exception) {
            return Result.retry()
        }
    }

    private fun showSystemNotification() {
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext, 
            0, 
            intent, 
            PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(applicationContext, "chat_notifications")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("System Update")
            .setContentText("You have new secure messages.")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setNumber(1)
            .setSilent(true)

        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(1001, builder.build())
        
        // Also update the internal state if possible (though ViewModel isn't active)
        // We can use SharedPreferences to flag new messages for when the app opens
        val prefs = applicationContext.getSharedPreferences("secure_notes_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("bg_has_new_messages", true).apply()
    }
}
