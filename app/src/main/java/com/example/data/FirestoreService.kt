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
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.concurrent.TimeUnit

object FirestoreService {
    private const val TAG = "FirestoreService"

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    // Recommended: Use your own Firebase Project ID for 100% stability
    const val DEFAULT_PROJECT_ID = "notepad-46147"

    var lastError: String? = null
        private set

    var customApiKey: String? = null

    fun isSandbox(projectId: String): Boolean = projectId.isBlank() || projectId == DEFAULT_PROJECT_ID

    private fun getUrlWithKey(projectId: String, url: String): String {
        val apiKey = if (!customApiKey.isNullOrBlank()) {
            customApiKey
        } else if (projectId == com.example.BuildConfig.CURRENT_PROJECT_ID && com.example.BuildConfig.GEMINI_API_KEY.isNotBlank() && !com.example.BuildConfig.GEMINI_API_KEY.startsWith("MY_")) {
            com.example.BuildConfig.GEMINI_API_KEY
        } else {
            null
        }

        if (!apiKey.isNullOrBlank()) {
            val separator = if (url.contains("?")) "&" else "?"
            return "$url${separator}key=$apiKey"
        }
        return url
    }

    private fun parseErrorMessage(jsonStr: String): String? {
        return try {
            val json = JSONObject(jsonStr)
            json.optJSONObject("error")?.optString("message")
        } catch (e: Exception) {
            null
        }
    }

    suspend fun fetchMessages(
        context: Context,
        projectId: String,
        roomId: String,
        localUsername: String,
        sinceTimestamp: Long = 0
    ): List<ChatMessage> = withContext(Dispatchers.IO) {
        val actualProjectId = projectId.ifBlank { DEFAULT_PROJECT_ID }
        val actualRoomId = roomId.ifBlank { "general" }

        // Use runQuery for highly efficient filtered fetching (Save Quota)
        var url = "https://firestore.googleapis.com/v1/projects/$actualProjectId/databases/(default)/documents/rooms/$actualRoomId:runQuery"
        url = getUrlWithKey(actualProjectId, url)

        val messagesList = mutableListOf<ChatMessage>()
        try {
            val queryJson = JSONObject().apply {
                val structuredQuery = JSONObject().apply {
                    put("from", org.json.JSONArray().put(JSONObject().put("collectionId", "messages")))
                    
                    if (sinceTimestamp > 0) {
                        put("where", JSONObject().apply {
                            put("fieldFilter", JSONObject().apply {
                                put("field", JSONObject().put("fieldPath", "timestamp"))
                                put("op", "GREATER_THAN")
                                put("value", JSONObject().put("integerValue", sinceTimestamp.toString()))
                            })
                        })
                    }

                    put("orderBy", org.json.JSONArray().put(JSONObject().apply {
                        put("field", JSONObject().put("fieldPath", "timestamp"))
                        put("direction", "ASCENDING")
                    }))
                    put("limit", 100)
                }
                put("structuredQuery", structuredQuery)
            }

            val mediaType = "application/json; charset=utf-8".toMediaType()
            val request = Request.Builder()
                .url(url)
                .post(queryJson.toString().toRequestBody(mediaType))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errorBody = response.body?.string() ?: ""
                    lastError = parseErrorMessage(errorBody) ?: "Cloud Error: ${response.code}"
                    return@withContext emptyList()
                }

                lastError = null
                val responseBody = response.body?.string() ?: "[]"
                val resultsArray = org.json.JSONArray(responseBody)

                for (i in 0 until resultsArray.length()) {
                    val resultObj = resultsArray.optJSONObject(i) ?: continue
                    val docObj = resultObj.optJSONObject("document") ?: continue
                    val fieldsObj = docObj.optJSONObject("fields") ?: continue
                    
                    val sender = fieldsObj.optJSONObject("sender")?.optString("stringValue") ?: "User"
                    val messageText = fieldsObj.optJSONObject("messageText")?.optString("stringValue") ?: ""
                    val timestamp = fieldsObj.optJSONObject("timestamp")?.optString("integerValue")?.toLongOrNull() ?: 0L
                    val imageB64 = fieldsObj.optJSONObject("imageB64")?.optString("stringValue")
                    val statusStr = fieldsObj.optJSONObject("status")?.optString("stringValue") ?: "SENT"
                    val status = try { MessageStatus.valueOf(statusStr) } catch(e: Exception) { MessageStatus.SENT }

                    var localImagePath: String? = null
                    if (!imageB64.isNullOrEmpty()) {
                        localImagePath = saveBase64ToCache(context, imageB64)
                    }

                    val docName = docObj.optString("name")
                    if (docName.isNotEmpty()) {
                        messagesList.add(
                            ChatMessage(
                                firestoreDocumentName = docName,
                                messageText = messageText,
                                imagePath = localImagePath,
                                isFromUser = sender.equals(localUsername, ignoreCase = true),
                                sender = sender,
                                timestamp = timestamp,
                                status = status
                            )
                        )
                    }
                }
            }
        } catch (e: Exception) {
            lastError = "Sync Paused"
        }
        return@withContext messagesList
    }

    suspend fun sendMessage(
        context: Context,
        projectId: String,
        roomId: String,
        sender: String,
        messageText: String,
        imagePath: String?
    ): Boolean = withContext(Dispatchers.IO) {
        val actualProjectId = projectId.ifBlank { DEFAULT_PROJECT_ID }
        val actualRoomId = roomId.ifBlank { "general" }

        var url = "https://firestore.googleapis.com/v1/projects/$actualProjectId/databases/(default)/documents/rooms/$actualRoomId/messages"
        url = getUrlWithKey(actualProjectId, url)

        try {
            val fieldsJson = JSONObject().apply {
                put("sender", JSONObject().put("stringValue", sender))
                put("messageText", JSONObject().put("stringValue", messageText))
                put("timestamp", JSONObject().put("integerValue", System.currentTimeMillis().toString()))
                put("status", JSONObject().put("stringValue", MessageStatus.SENT.name))
                if (imagePath != null) {
                    val b64 = encodeImageToBase64(imagePath)
                    if (b64 != null) put("imageB64", JSONObject().put("stringValue", b64))
                }
            }

            val requestJson = JSONObject().put("fields", fieldsJson)
            val mediaType = "application/json; charset=utf-8".toMediaType()
            val request = Request.Builder()
                .url(url)
                .post(requestJson.toString().toRequestBody(mediaType))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errorBody = response.body?.string() ?: ""
                    lastError = parseErrorMessage(errorBody) ?: "Send Failed"
                    return@withContext false
                }
                lastError = null
                return@withContext true
            }
        } catch (e: Exception) {
            lastError = "Network Error"
            return@withContext false
        }
    }

    suspend fun deleteMessage(context: Context, documentName: String): Boolean = withContext(Dispatchers.IO) {
        if (documentName.isBlank()) return@withContext false
        val actualProjectId = if (documentName.startsWith("projects/")) documentName.split("/")[1] else ""
        var url = "https://firestore.googleapis.com/v1/$documentName"
        url = getUrlWithKey(actualProjectId, url)
        
        try {
            val request = Request.Builder().url(url).delete().build()
            client.newCall(request).execute().use { it.isSuccessful }
        } catch (e: Exception) { false }
    }

    suspend fun updateMessageStatus(documentName: String, status: MessageStatus): Boolean = withContext(Dispatchers.IO) {
        if (documentName.isBlank()) return@withContext false
        val actualProjectId = if (documentName.startsWith("projects/")) documentName.split("/")[1] else ""
        var url = "https://firestore.googleapis.com/v1/$documentName?updateMask.fieldPaths=status"
        url = getUrlWithKey(actualProjectId, url)
        
        try {
            val fieldsJson = JSONObject().apply {
                put("status", JSONObject().put("stringValue", status.name))
            }
            val requestJson = JSONObject().put("fields", fieldsJson)
            val mediaType = "application/json; charset=utf-8".toMediaType()
            val request = Request.Builder()
                .url(url)
                .patch(requestJson.toString().toRequestBody(mediaType))
                .build()

            client.newCall(request).execute().use { it.isSuccessful }
        } catch (e: Exception) { false }
    }

    suspend fun updateUserPresence(
        projectId: String,
        roomId: String,
        username: String,
        status: String,
        isTyping: Boolean
    ): Boolean = withContext(Dispatchers.IO) {
        val actualProjectId = projectId.ifBlank { DEFAULT_PROJECT_ID }
        val actualRoomId = roomId.ifBlank { "general" }
        val safeUsername = username.replace("/", "_")

        var url = "https://firestore.googleapis.com/v1/projects/$actualProjectId/databases/(default)/documents/rooms/$actualRoomId/presence/$safeUsername"
        url = getUrlWithKey(actualProjectId, url)

        try {
            val fieldsJson = JSONObject().apply {
                put("status", JSONObject().put("stringValue", status))
                put("isTyping", JSONObject().put("booleanValue", isTyping))
                put("lastSeen", JSONObject().put("integerValue", System.currentTimeMillis().toString()))
            }
            val requestJson = JSONObject().put("fields", fieldsJson)
            val mediaType = "application/json; charset=utf-8".toMediaType()
            val request = Request.Builder()
                .url(url)
                .patch(requestJson.toString().toRequestBody(mediaType))
                .build()

            client.newCall(request).execute().use { it.isSuccessful }
        } catch (e: Exception) { false }
    }

    suspend fun fetchUserPresence(
        projectId: String,
        roomId: String,
        username: String
    ): UserPresence? = withContext(Dispatchers.IO) {
        val actualProjectId = projectId.ifBlank { DEFAULT_PROJECT_ID }
        val actualRoomId = roomId.ifBlank { "general" }
        val safeUsername = username.replace("/", "_")

        var url = "https://firestore.googleapis.com/v1/projects/$actualProjectId/databases/(default)/documents/rooms/$actualRoomId/presence/$safeUsername"
        url = getUrlWithKey(actualProjectId, url)

        try {
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string() ?: return@withContext null
                    val json = JSONObject(body)
                    val fields = json.optJSONObject("fields") ?: return@withContext null
                    
                    return@withContext UserPresence(
                        status = fields.optJSONObject("status")?.optString("stringValue") ?: "offline",
                        isTyping = fields.optJSONObject("isTyping")?.optBoolean("booleanValue") ?: false,
                        lastSeen = fields.optJSONObject("lastSeen")?.optString("integerValue")?.toLongOrNull() ?: 0L
                    )
                }
            }
        } catch (e: Exception) { }
        null
    }

    suspend fun fetchAllPresences(
        projectId: String,
        roomId: String
    ): Map<String, UserPresence> = withContext(Dispatchers.IO) {
        val actualProjectId = projectId.ifBlank { DEFAULT_PROJECT_ID }
        val actualRoomId = roomId.ifBlank { "general" }

        var url = "https://firestore.googleapis.com/v1/projects/$actualProjectId/databases/(default)/documents/rooms/$actualRoomId/presence"
        url = getUrlWithKey(actualProjectId, url)

        val resultMap = mutableMapOf<String, UserPresence>()
        try {
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string() ?: return@withContext emptyMap()
                    val json = JSONObject(body)
                    val documents = json.optJSONArray("documents") ?: return@withContext emptyMap()
                    
                    for (i in 0 until documents.length()) {
                        val doc = documents.getJSONObject(i)
                        val name = doc.optString("name").split("/").last()
                        val fields = doc.optJSONObject("fields") ?: continue
                        
                        resultMap[name] = UserPresence(
                            status = fields.optJSONObject("status")?.optString("stringValue") ?: "offline",
                            isTyping = fields.optJSONObject("isTyping")?.optBoolean("booleanValue") ?: false,
                            lastSeen = fields.optJSONObject("lastSeen")?.optString("integerValue")?.toLongOrNull() ?: 0L
                        )
                    }
                }
            }
        } catch (e: Exception) { }
        resultMap
    }

    data class UserPresence(
        val status: String,
        val isTyping: Boolean,
        val lastSeen: Long
    )

    suspend fun clearRoomMessages(context: Context, projectId: String, roomId: String): Boolean = withContext(Dispatchers.IO) {
        val messages = fetchMessages(context, projectId, roomId, "")
        var allDeleted = true
        for (msg in messages) {
            msg.firestoreDocumentName?.let { 
                if (!deleteMessage(context, it)) allDeleted = false
            }
        }
        allDeleted
    }

    private fun saveBase64ToCache(context: Context, base64Str: String): String? {
        return try {
            val bytes = Base64.decode(base64Str, Base64.DEFAULT)
            val file = File(context.filesDir, "chat_images/recv_${UUID.randomUUID()}.jpg")
            file.parentFile?.mkdirs()
            FileOutputStream(file).use { it.write(bytes) }
            file.absolutePath
        } catch (e: Exception) { null }
    }

    private fun encodeImageToBase64(path: String): String? {
        return try {
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeFile(path, options)
            
            // Downscale to roughly 800px max dimension to fit Firestore 1MB limit and avoid OOM
            var inSampleSize = 1
            val maxDim = 800
            if (options.outHeight > maxDim || options.outWidth > maxDim) {
                val halfHeight = options.outHeight / 2
                val halfWidth = options.outWidth / 2
                while (halfHeight / inSampleSize >= maxDim && halfWidth / inSampleSize >= maxDim) {
                    inSampleSize *= 2
                }
            }

            val decodeOptions = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
            }
            
            val bitmap = BitmapFactory.decodeFile(path, decodeOptions) ?: return null
            val out = ByteArrayOutputStream()
            // High compression for cloud storage efficiency
            bitmap.compress(Bitmap.CompressFormat.JPEG, 60, out)
            val base64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            bitmap.recycle()
            base64
        } catch (e: Throwable) {
            Log.e("FirestoreService", "Error encoding image", e)
            null
        }
    }
}
