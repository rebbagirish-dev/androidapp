package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.util.Log
import android.widget.RemoteViews
import com.example.R
import com.example.data.AppDatabase
import com.example.data.RailwayService
import com.example.ui.NotesViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ChatStatusWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_POLL_MESSAGES = "com.example.ACTION_POLL_MESSAGES"
        private const val TAG = "ChatStatusWidget"

        fun updateWidgetState(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, isGreen: Boolean) {
            val views = RemoteViews(context.packageName, R.layout.widget_chat_status)

            // Dynamic color: Green (#4CAF50) if unread messages exist, else Red (#F44336)
            val backgroundColor = if (isGreen) Color.parseColor("#4CAF50") else Color.parseColor("#F44336")
            views.setInt(R.id.widget_container, "setBackgroundColor", backgroundColor)

            // Setup click PendingIntent to trigger poll action
            val pollIntent = Intent(context, ChatStatusWidgetProvider::class.java).apply {
                action = ACTION_POLL_MESSAGES
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                appWidgetId,
                pollIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_container, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        fun updateWidgetLoadingState(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, ChatStatusWidgetProvider::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)

            val views = RemoteViews(context.packageName, R.layout.widget_chat_status)
            // Amber / Orange color (#FFB300) indicates active polling
            views.setInt(R.id.widget_container, "setBackgroundColor", Color.parseColor("#FFB300"))

            for (id in appWidgetIds) {
                appWidgetManager.updateAppWidget(id, views)
            }
        }

        fun updateAllWidgets(context: Context, isGreen: Boolean) {
            val prefs = context.getSharedPreferences("secure_notes_prefs", Context.MODE_PRIVATE)
            prefs.edit().putBoolean("widget_is_green", isGreen).apply()

            val appWidgetManager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, ChatStatusWidgetProvider::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)

            for (id in appWidgetIds) {
                updateWidgetState(context, appWidgetManager, id, isGreen)
            }

            try {
                val intent = Intent(context, ChatStatusWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, appWidgetIds)
                }
                context.sendBroadcast(intent)
            } catch (e: Exception) {}
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val prefs = context.getSharedPreferences("secure_notes_prefs", Context.MODE_PRIVATE)
        val isGreen = prefs.getBoolean("widget_is_green", false)

        for (id in appWidgetIds) {
            updateWidgetState(context, appWidgetManager, id, isGreen)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        if (intent.action == ACTION_POLL_MESSAGES) {
            // Instantly update widget to Amber/Yellow (#FFB300) to visually signal polling in progress
            updateWidgetLoadingState(context)

            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val prefs = context.getSharedPreferences("secure_notes_prefs", Context.MODE_PRIVATE)
                    val roomId = prefs.getString("chat_room_id", "") ?: ""
                    val username = prefs.getString("chat_username", "") ?: ""

                    if (roomId.isNotBlank() && username.isNotBlank()) {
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

                        NotesViewModel.hasNewMessages.value = isGreen
                        updateAllWidgets(context, isGreen)
                    } else {
                        updateAllWidgets(context, false)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error polling messages for widget", e)
                    updateAllWidgets(context, false)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
