package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

object RailwayService {
    private const val TAG = "RailwayService"

    // Helper to safely get string or null from JSON, avoiding "null" string trap
    private fun JSONObject.optRealString(key1: String, key2: String): String? {
        val s1 = if (!isNull(key1)) optString(key1) else null
        if (s1 != null && s1 != "null" && s1.isNotBlank()) return s1
        
        val s2 = if (!isNull(key2)) optString(key2) else null
        if (s2 != null && s2 != "null" && s2.isNotBlank()) return s2

        return null
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    var lastError: String? = null
        private set

    // Set this to your unique Railway deployment URL
    var baseUrl: String = "https://mynotepad.up.railway.app"

    suspend fun fetchMessages(
        context: Context,
        roomId: String,
        localUsername: String,
        sinceTimestamp: Long = 0,
        limit: Int = 0
    ): List<ChatMessage> = withContext(Dispatchers.IO) {
        var url = "$baseUrl/messages?roomId=$roomId&since=$sinceTimestamp"
        if (limit > 0) url += "&limit=$limit"
        val messagesList = mutableListOf<ChatMessage>()
        
        try {
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    lastError = "Railway Error: ${response.code}"
                    return@withContext emptyList()
                }

                lastError = null
                val body = response.body?.string() ?: "[]"
                val jsonArray = JSONArray(body)

                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    val sender = obj.optRealString("sender", "sender") ?: "User"
                    val messageText = obj.optRealString("messageText", "messagetext") ?: ""
                    val imageB64 = obj.optRealString("imageB64", "imageb64") ?: obj.optRealString("image_b64", "image_b64")
                    val timestamp = obj.optLong("timestamp", obj.optLong("timestamp", 0L))
                    val id = obj.optRealString("id", "id") ?: UUID.randomUUID().toString()
                    val statusStr = obj.optRealString("status", "status") ?: "SENT"
                    val status = try { MessageStatus.valueOf(statusStr.uppercase(Locale.US)) } catch (e: Exception) { MessageStatus.SENT }

                    val replyToId = obj.optRealString("replyToId", "replytoid") ?: if (!obj.isNull("reply_to_id")) obj.optString("reply_to_id") else null
                    val replyToText = obj.optRealString("replyToText", "replytotext") ?: if (!obj.isNull("reply_to_text")) obj.optString("reply_to_text") else null
                    val replyToSender = obj.optRealString("replyToSender", "replytosender") ?: if (!obj.isNull("reply_to_sender")) obj.optString("reply_to_sender") else null
                    
                    val isEdited = obj.optBoolean("isEdited", false) || obj.optBoolean("is_edited", false)
                    val isDeleted = obj.optBoolean("isDeleted", false) || obj.optBoolean("is_deleted", false)
                    val audioB64 = obj.optRealString("audioB64", "audiob64")
                    val reactions = obj.optRealString("reactions", "reactions")

                    var localImagePath: String? = null
                    if (!imageB64.isNullOrEmpty() && !isDeleted) {
                        localImagePath = saveBase64ToCache(context, imageB64, id)
                    }

                    var localAudioPath: String? = null
                    if (!audioB64.isNullOrEmpty() && !isDeleted) {
                        localAudioPath = saveAudioToCache(context, audioB64, id)
                    }

                    val msgRoomId = obj.optString("roomId", roomId)
                    messagesList.add(
                        ChatMessage(
                            firestoreDocumentName = id,
                            roomId = msgRoomId,
                            messageText = if (isDeleted) "This message was deleted" else messageText,
                            imagePath = if (isDeleted) null else localImagePath,
                            audioPath = if (isDeleted) null else localAudioPath,
                            reactions = reactions,
                            isFromUser = sender.equals(localUsername, ignoreCase = true),
                            sender = sender,
                            timestamp = timestamp,
                            status = status,
                            replyToId = if (replyToId == "null") null else replyToId,
                            replyToText = if (replyToText == "null") null else replyToText,
                            replyToSender = if (replyToSender == "null") null else replyToSender,
                            isEdited = isEdited,
                            isDeleted = isDeleted
                        )
                    )
                }
            }
        } catch (e: Exception) {
            lastError = "Connection Failed: ${e.message}"
            Log.e(TAG, "Fetch failed", e)
        }
        return@withContext messagesList
    }

    private fun saveAudioToCache(context: Context, base64: String, id: String): String? {
        return try {
            val file = File(context.filesDir, "chat_audio/rec_$id.m4a")
            if (file.exists()) return file.absolutePath
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            file.parentFile?.mkdirs()
            FileOutputStream(file).use { it.write(bytes) }
            file.absolutePath
        } catch (e: Exception) { null }
    }

    suspend fun sendMessage(
        context: Context,
        roomId: String,
        sender: String,
        messageText: String,
        imagePath: String?,
        id: String? = null,
        replyToId: String? = null,
        replyToText: String? = null,
        replyToSender: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val url = "$baseUrl/messages"
        try {
            val json = JSONObject().apply {
                put("id", id ?: UUID.randomUUID().toString())
                put("roomId", roomId)
                put("sender", sender)
                put("messageText", messageText)
                put("timestamp", System.currentTimeMillis())
                if (imagePath != null) {
                    val b64 = encodeImageToBase64(imagePath)
                    if (b64 != null) put("imageB64", b64)
                }
                if (replyToId != null) {
                    put("replyToId", replyToId)
                    put("replytoid", replyToId)
                    put("reply_to_id", replyToId)
                }
                if (replyToText != null) {
                    put("replyToText", replyToText)
                    put("replytotext", replyToText)
                    put("reply_to_text", replyToText)
                }
                if (replyToSender != null) {
                    put("replyToSender", replyToSender)
                    put("replytosender", replyToSender)
                    put("reply_to_sender", replyToSender)
                }
            }

            val mediaType = "application/json; charset=utf-8".toMediaType()
            val request = Request.Builder()
                .url(url)
                .post(json.toString().toRequestBody(mediaType))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    lastError = "Send Failed: ${response.code}"
                    return@withContext false
                }
                lastError = null
                NtfyManager.publishPushSignal(roomId, sender)
                return@withContext true
            }
        } catch (e: Exception) {
            lastError = "Network Error"
            return@withContext false
        }
    }

    suspend fun deleteMessage(id: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder().url("$baseUrl/messages/$id").delete().build()
            client.newCall(request).execute().use { it.isSuccessful }
        } catch (e: Exception) { false }
    }

    suspend fun clearRoomMessages(roomId: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder().url("$baseUrl/messages/room/$roomId").delete().build()
            client.newCall(request).execute().use { it.isSuccessful }
        } catch (e: Exception) { false }
    }

    suspend fun updateMessageStatus(id: String, status: MessageStatus): Boolean = withContext(Dispatchers.IO) {
        val url = "$baseUrl/messages/$id/status"
        try {
            val json = JSONObject().apply { put("status", status.name) }
            val mediaType = "application/json; charset=utf-8".toMediaType()
            val request = Request.Builder().url(url).patch(json.toString().toRequestBody(mediaType)).build()
            client.newCall(request).execute().use { it.isSuccessful }
        } catch (e: Exception) { false }
    }

    suspend fun updateUserPresence(
        roomId: String,
        username: String,
        status: String,
        isTyping: Boolean
    ): Boolean = withContext(Dispatchers.IO) {
        val url = "$baseUrl/presence"
        try {
            val json = JSONObject().apply {
                put("username", username)
                put("roomId", roomId)
                put("status", status)
                put("isTyping", isTyping)
            }
            val mediaType = "application/json; charset=utf-8".toMediaType()
            val request = Request.Builder().url(url).post(json.toString().toRequestBody(mediaType)).build()
            client.newCall(request).execute().use { it.isSuccessful }
        } catch (e: Exception) { false }
    }

    suspend fun fetchAllPresences(roomId: String): Map<String, UserPresence> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder().url("$baseUrl/presence?roomId=$roomId").get().build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyMap()
                val array = JSONArray(response.body?.string() ?: "[]")
                val map = mutableMapOf<String, UserPresence>()
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    map[obj.getString("username")] = UserPresence(obj.getString("status"), obj.optBoolean("isTyping"), obj.optLong("lastSeen"))
                }
                map
            }
        } catch (e: Exception) { emptyMap() }
    }

    data class UserPresence(val status: String, val isTyping: Boolean, val lastSeen: Long)

    fun encodeImageToBase64Internal(path: String): String? {
        return encodeImageToBase64(path)
    }

    private fun saveBase64ToCache(context: Context, base64Str: String, msgId: String): String? {
        return try {
            val file = File(context.filesDir, "chat_images/rail_$msgId.jpg")
            if (file.exists()) return file.absolutePath
            val bytes = Base64.decode(base64Str, Base64.DEFAULT)
            file.parentFile?.mkdirs()
            FileOutputStream(file).use { it.write(bytes) }
            file.absolutePath
        } catch (e: Exception) { null }
    }

    private fun encodeImageToBase64(path: String): String? {
        return try {
            if (path.endsWith(".gif", ignoreCase = true)) {
                val bytes = File(path).readBytes()
                return Base64.encodeToString(bytes, Base64.NO_WRAP)
            }
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, options)
            var inSampleSize = 1
            val maxDim = 800
            if (options.outHeight > maxDim || options.outWidth > maxDim) {
                val halfHeight = options.outHeight / 2
                val halfWidth = options.outWidth / 2
                while (halfHeight / inSampleSize >= maxDim && halfWidth / inSampleSize >= maxDim) {
                    inSampleSize *= 2
                }
            }
            val bitmap = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { this.inSampleSize = inSampleSize })
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 60, out)
            val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            bitmap.recycle()
            b64
        } catch (e: Exception) { null }
    }
}
