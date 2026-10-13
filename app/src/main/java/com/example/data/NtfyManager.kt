package com.example.data

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.ui.NotesViewModel
import com.example.widget.ChatStatusWidgetProvider
import kotlinx.coroutines.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

object NtfyManager {
    private const val TAG = "NtfyManager"
    private const val NTFY_BASE_URL = "https://ntfy.sh"

    private val client = OkHttpClient.Builder()
        .readTimeout(0, TimeUnit.MILLISECONDS) // Indefinite SSE stream timeout
        .connectTimeout(15, TimeUnit.SECONDS)
        .build()

    private var subscribeJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    fun getTopicForRoom(roomId: String): String {
        val sanitized = roomId.trim().lowercase().replace("[^a-z0-9_]".toRegex(), "")
        return if (sanitized.isNotBlank()) "notes_vault_$sanitized" else "notes_vault_default"
    }

    fun publishPushSignal(roomId: String, sender: String) {
        val topic = getTopicForRoom(roomId)
        scope.launch {
            try {
                val url = "$NTFY_BASE_URL/$topic"
                val json = JSONObject().apply {
                    put("topic", topic)
                    put("message", "new_msg")
                    put("title", "Vault Update")
                    put("priority", 4)
                }
                val mediaType = "application/json; charset=utf-8".toMediaType()
                val request = Request.Builder()
                    .url(url)
                    .post(json.toString().toRequestBody(mediaType))
                    .build()

                client.newCall(request).execute().use { response ->
                    Log.d(TAG, "ntfy Publish status: ${response.code}")
                }
            } catch (e: Exception) {
                Log.e(TAG, "ntfy Publish failed", e)
            }
        }
    }

    fun startSubscription(context: Context) {
        val prefs = context.getSharedPreferences("secure_notes_prefs", Context.MODE_PRIVATE)
        val roomId = prefs.getString("chat_room_id", "") ?: ""
        val username = prefs.getString("chat_username", "") ?: ""

        if (roomId.isBlank() || username.isBlank()) return

        val topic = getTopicForRoom(roomId)

        subscribeJob?.cancel()
        subscribeJob = scope.launch {
            while (isActive) {
                try {
                    val url = "$NTFY_BASE_URL/$topic/json"
                    val request = Request.Builder().url(url).build()

                    client.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) {
                            delay(5000)
                            return@use
                        }

                        val inputStream = response.body?.byteStream() ?: return@use
                        val reader = BufferedReader(InputStreamReader(inputStream))

                        var line: String? = null
                        while (isActive && reader.readLine().also { line = it } != null) {
                            val currentLine = line
                            if (!currentLine.isNullOrBlank()) {
                                try {
                                    val obj = JSONObject(currentLine)
                                    val event = obj.optString("event", "")
                                    if (event == "message") {
                                        Log.d(TAG, "ntfy Message received: ${obj.optString("message")}")
                                        handleIncomingPush(context, roomId, username)
                                    }
                                } catch (e: Exception) {
                                    Log.e(TAG, "ntfy JSON parse error", e)
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "ntfy Subscription connection error, reconnecting in 5s...", e)
                    delay(5000)
                }
            }
        }
    }

    private suspend fun handleIncomingPush(context: Context, roomId: String, username: String) {
        try {
            val db = AppDatabase.getInstance(context)
            val chatDao = db.chatDao()
            val latestTimestamp = chatDao.getLatestTimestamp() ?: 0L

            val sinceTime = if (latestTimestamp > 0) latestTimestamp - 5000 else 0
            val remoteMessages = RailwayService.fetchMessages(context, roomId, username, sinceTime, 20)
            val prefs = context.getSharedPreferences("secure_notes_prefs", Context.MODE_PRIVATE)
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
                NotesViewModel.hasNewMessages.value = true
                ChatStatusWidgetProvider.updateAllWidgets(context, true)
                showSystemNotification(context)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error handling incoming ntfy push", e)
        }
    }

    private fun showSystemNotification(context: Context) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, "chat_notifications")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("System Update")
            .setContentText("You have new messages.")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setNumber(1)
            .setSilent(true)

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(1001, builder.build())
    }
}
