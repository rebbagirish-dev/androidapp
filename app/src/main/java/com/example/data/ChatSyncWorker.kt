package com.example.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.ui.NotesViewModel
import com.example.widget.ChatStatusWidgetProvider

class ChatSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        suspend fun performBackgroundSync(context: Context): Boolean {
            val prefs = context.getSharedPreferences("secure_notes_prefs", Context.MODE_PRIVATE)
            val roomId = prefs.getString("chat_room_id", "") ?: ""
            val username = prefs.getString("chat_username", "") ?: ""

            if (roomId.isBlank() || username.isBlank()) return false

            return try {
                val db = AppDatabase.getInstance(context)
                val chatDao = db.chatDao()
                val latestTimestamp = chatDao.getLatestTimestamp() ?: 0L

                val sinceTime = if (latestTimestamp > 0) latestTimestamp - 5000 else 0
                val remoteMessages = RailwayService.fetchMessages(context, roomId, username, sinceTime, 20)
                val locallyDeleted = prefs.getStringSet("deleted_for_me", emptySet()) ?: emptySet()

                var hasNewUnread = false

                for (msg in remoteMessages) {
                    if (!locallyDeleted.contains(msg.firestoreDocumentName)) {
                        val existing = chatDao.getMessageByDocName(msg.firestoreDocumentName)
                        if (existing == null) {
                            chatDao.insertMessage(msg)
                            if (!msg.isFromUser) {
                                hasNewUnread = true
                            }
                        }
                    }
                }

                val unreadInDb = chatDao.getUnreadCount() > 0
                val isGreen = hasNewUnread || unreadInDb

                if (isGreen) {
                    NotesViewModel.triggerNotification(context)
                    ChatStatusWidgetProvider.updateAllWidgets(context, true)
                }
                isGreen
            } catch (e: Exception) {
                false
            }
        }
    }

    override suspend fun doWork(): Result {
        performBackgroundSync(applicationContext)
        return Result.success()
    }
}
