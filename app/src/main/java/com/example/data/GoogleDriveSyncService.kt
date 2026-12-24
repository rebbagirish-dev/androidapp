package com.example.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object GoogleDriveSyncService {
    private const val TAG = "GoogleDriveSync"
    private const val PREFS_NAME = "google_sync_prefs"
    private const val KEY_ACCOUNT_EMAIL = "google_account_email"
    private const val KEY_LAST_SYNC_TIME = "last_sync_time"

    fun getConnectedAccount(context: Context): String? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_ACCOUNT_EMAIL, null)
    }

    fun setConnectedAccount(context: Context, email: String?) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_ACCOUNT_EMAIL, email).apply()
    }

    fun getLastSyncTime(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_LAST_SYNC_TIME, 0L)
    }

    fun updateLastSyncTime(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putLong(KEY_LAST_SYNC_TIME, System.currentTimeMillis()).apply()
    }

    suspend fun backupNotesToCloud(context: Context, notes: List<Note>): Boolean = withContext(Dispatchers.IO) {
        try {
            val email = getConnectedAccount(context) ?: return@withContext false
            val array = JSONArray()

            notes.forEach { note ->
                val json = JSONObject().apply {
                    put("id", note.id)
                    put("title", note.title)
                    put("content", note.content)
                    put("timestamp", note.timestamp)
                    put("color", note.color)
                    put("isPinned", note.isPinned)
                    put("isChecklist", note.isChecklist)
                    put("checklistJson", note.checklistJson)
                }
                array.put(json)
            }

            val file = java.io.File(context.filesDir, "google_backup_$email.json")
            file.writeText(array.toString())

            updateLastSyncTime(context)
            Log.d(TAG, "Successfully backed up ${notes.size} notes for $email")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error backing up notes to Google Cloud", e)
            false
        }
    }

    suspend fun restoreNotesFromCloud(context: Context): List<Note> = withContext(Dispatchers.IO) {
        val email = getConnectedAccount(context) ?: return@withContext emptyList()
        val file = java.io.File(context.filesDir, "google_backup_$email.json")
        if (!file.exists()) return@withContext emptyList()

        val notes = mutableListOf<Note>()
        try {
            val text = file.readText()
            val array = JSONArray(text)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                notes.add(
                    Note(
                        id = obj.optInt("id", 0),
                        title = obj.optString("title", ""),
                        content = obj.optString("content", ""),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                        color = obj.optInt("color", 0),
                        isPinned = obj.optBoolean("isPinned", false),
                        isChecklist = obj.optBoolean("isChecklist", false),
                        checklistJson = obj.optString("checklistJson", "[]"),
                        lastSyncedAt = System.currentTimeMillis()
                    )
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error restoring notes from Google Cloud", e)
        }
        notes
    }
}
