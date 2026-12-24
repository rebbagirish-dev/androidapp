package com.example.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ChatSyncReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_SYNC = "com.example.ACTION_SYNC_MESSAGES"
        private const val TAG = "ChatSyncReceiver"

        fun scheduleAlarm(context: Context) {
            try {
                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                val intent = Intent(context, ChatSyncReceiver::class.java).apply {
                    action = ACTION_SYNC
                }
                val pendingIntent = PendingIntent.getBroadcast(
                    context,
                    1002,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val intervalMs = 2 * 60 * 1000L // 2 minutes
                val triggerAtMs = System.currentTimeMillis() + intervalMs

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMs,
                        pendingIntent
                    )
                } else {
                    alarmManager.set(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMs,
                        pendingIntent
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error scheduling alarm", e)
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_SYNC || intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    ChatSyncWorker.performBackgroundSync(context)
                } catch (e: Exception) {
                    Log.e(TAG, "Sync error in receiver", e)
                } finally {
                    scheduleAlarm(context)
                    pendingResult.finish()
                }
            }
        }
    }
}
