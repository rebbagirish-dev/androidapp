package com.example.data

import android.util.Log
import io.socket.client.IO
import io.socket.client.Socket
import org.json.JSONObject
import org.json.JSONArray
import java.net.URISyntaxException

object SocketService {
    private const val TAG = "SocketService"
    private var socket: Socket? = null

    var baseUrl: String = "https://mynotepad.up.railway.app"

    interface SocketListener {
        fun onMessageReceived(msg: ChatMessage)
        fun onMessageEdited(msg: ChatMessage)
        fun onMessageDeleted(id: String)
        fun onRoomCleared(roomId: String)
        fun onStatusUpdate(data: JSONObject)
        fun onStatusSyncResponse(data: Any)
        fun onPresenceInitial(data: JSONArray)
        fun onPresenceUpdate(data: JSONObject)
        fun onReactionReceived(data: JSONObject)
        fun onConnect()
        fun onDisconnect()
    }

    private var currentRoomId: String? = null
    private var currentUsername: String? = null
    private var listener: SocketListener? = null

    fun connect(roomId: String, username: String, listener: SocketListener) {
        if (socket?.connected() == true && currentRoomId == roomId && currentUsername == username) {
            this.listener = listener
            return
        }
        
        disconnect()
        this.listener = listener
        currentRoomId = roomId
        currentUsername = username

        try {
            val opts = IO.Options()
            opts.transports = arrayOf("websocket")
            socket = IO.socket(baseUrl, opts)

            socket?.on(Socket.EVENT_CONNECT) {
                Log.d(TAG, "Socket Connected")
                socket?.emit("join:room", JSONObject().apply {
                    put("roomId", roomId)
                    put("username", username)
                })
                this.listener?.onConnect()
            }

            socket?.on(Socket.EVENT_DISCONNECT) {
                this.listener?.onDisconnect()
            }

            socket?.on("message:received") { args ->
                val data = args[0] as JSONObject
                val msg = parseMessage(data, username)
                this.listener?.onMessageReceived(msg)
            }

            socket?.on("message:edit") { args ->
                val data = args[0] as JSONObject
                val msg = parseMessage(data, username).copy(isEdited = true)
                this.listener?.onMessageEdited(msg)
            }

            socket?.on("message:deleted") { args ->
                val data = args[0] as JSONObject
                this.listener?.onMessageDeleted(data.getString("id"))
            }

            socket?.on("room:cleared") { args ->
                val data = if (args.isNotEmpty()) args[0] as? JSONObject else null
                val rId = data?.optString("roomId") ?: ""
                this.listener?.onRoomCleared(rId)
            }

            socket?.on("message:statusUpdate") { args ->
                this.listener?.onStatusUpdate(args[0] as JSONObject)
            }

            socket?.on("message:statusSyncResponse") { args ->
                this.listener?.onStatusSyncResponse(args[0])
            }

            socket?.on("presence:initial") { args ->
                this.listener?.onPresenceInitial(args[0] as JSONArray)
            }

            socket?.on("presence:update") { args ->
                this.listener?.onPresenceUpdate(args[0] as JSONObject)
            }

            socket?.on("message:reaction") { args ->
                this.listener?.onReactionReceived(args[0] as JSONObject)
            }

            socket?.connect()
        } catch (e: URISyntaxException) {
            Log.e(TAG, "Socket connect failed", e)
        }
    }

    fun requestPresence(roomId: String) {
        socket?.emit("presence:request", JSONObject().apply {
            put("roomId", roomId)
        })
    }

    fun sendMessage(roomId: String, msg: ChatMessage, imageB64: String?, callback: (Boolean, String?) -> Unit) {
        val json = JSONObject().apply {
            put("id", msg.firestoreDocumentName)
            put("roomId", roomId)
            put("sender", msg.sender)
            put("messageText", msg.messageText)
            put("imageB64", imageB64)
            put("audioB64", null)
            put("timestamp", msg.timestamp)
            put("replyToId", msg.replyToId)
            put("replyToText", msg.replyToText)
            put("replyToSender", msg.replyToSender)
        }

        socket?.emit("message:send", json, io.socket.client.Ack { args ->
            val response = args[0] as JSONObject
            if (response.has("error")) {
                callback(false, response.getString("error"))
            } else {
                callback(true, null)
            }
        })
    }

    fun sendAudioMessage(roomId: String, msg: ChatMessage, audioB64: String?, callback: (Boolean, String?) -> Unit) {
        val json = JSONObject().apply {
            put("id", msg.firestoreDocumentName)
            put("roomId", roomId)
            put("sender", msg.sender)
            put("messageText", "[Voice Message]")
            put("imageB64", null)
            put("audioB64", audioB64)
            put("timestamp", msg.timestamp)
        }

        socket?.emit("message:send", json, io.socket.client.Ack { args ->
            val response = args[0] as JSONObject
            if (response.has("error")) {
                callback(false, response.getString("error"))
            } else {
                callback(true, null)
            }
        })
    }

    fun emitReaction(roomId: String, messageId: String, username: String, emoji: String) {
        socket?.emit("message:reaction", JSONObject().apply {
            put("roomId", roomId)
            put("messageId", messageId)
            put("username", username)
            put("emoji", emoji)
        })
    }

    fun emitDelivered(msgId: String, roomId: String) {
        socket?.emit("message:delivered", JSONObject().apply {
            put("id", msgId)
            put("roomId", roomId)
        })
    }

    fun emitRead(roomId: String, username: String, lastMessageId: String) {
        socket?.emit("message:read", JSONObject().apply {
            put("roomId", roomId)
            put("username", username)
            put("lastMessageId", lastMessageId)
        })
    }

    fun emitTyping(roomId: String, username: String, isTyping: Boolean) {
        socket?.emit("presence:typing", JSONObject().apply {
            put("roomId", roomId)
            put("username", username)
            put("isTyping", isTyping)
        })
    }

    fun syncStatus(roomId: String, username: String, since: Long) {
        socket?.emit("message:statusSync", JSONObject().apply {
            put("roomId", roomId)
            put("username", username)
            put("since", since)
        })
    }

    fun emitMessageEdit(roomId: String, message: ChatMessage) {
        try {
            val json = JSONObject().apply {
                put("roomId", roomId)
                put("messageId", message.firestoreDocumentName)
                put("newText", message.messageText)
                put("sender", message.sender)
            }
            socket?.emit("message:edit", json)
        } catch (e: Exception) {
            Log.e(TAG, "Edit emit failed", e)
        }
    }

    fun emitClearRoom(roomId: String) {
        try {
            socket?.emit("room:clear", JSONObject().apply {
                put("roomId", roomId)
            })
        } catch (e: Exception) {
            Log.e(TAG, "Clear room emit failed", e)
        }
    }

    fun leaveRoom(roomId: String, username: String) {
        try {
            socket?.emit("presence:leave", JSONObject().apply {
                put("roomId", roomId)
                put("username", username)
            })
        } catch (e: Exception) {
            Log.e(TAG, "Leave room emit failed", e)
        }
    }

    fun disconnect() {
        socket?.disconnect()
        socket?.off()
        listener = null
    }

    private fun parseMessage(obj: JSONObject, localUsername: String): ChatMessage {
        val sender = obj.optString("sender", "User")
        val id = if (obj.has("messageId")) obj.getString("messageId") else obj.optString("id", "")
        
        val messageText = when {
            obj.has("newText") -> obj.getString("newText")
            obj.has("messageText") -> obj.getString("messageText")
            obj.has("messagetext") -> obj.getString("messagetext")
            else -> ""
        }
        
        val imageB64 = obj.optString("imageB64", "")
        val audioB64 = obj.optString("audioB64", "")
        val reactions = obj.optString("reactions", null)
        val statusStr = obj.optString("status", "SENT")
        val status = try { MessageStatus.valueOf(statusStr.uppercase(java.util.Locale.US)) } catch (e: Exception) { MessageStatus.SENT }
        
        val msgRoomId = obj.optString("roomId", currentRoomId ?: "")
        return ChatMessage(
            firestoreDocumentName = id,
            roomId = msgRoomId,
            messageText = messageText,
            imagePath = if (imageB64.isNotEmpty()) imageB64 else null,
            audioPath = if (audioB64.isNotEmpty()) audioB64 else null, // Note: This will be Base64 from server
            reactions = reactions,
            isFromUser = sender.equals(localUsername, ignoreCase = true),
            sender = sender,
            timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
            status = status,
            replyToId = if (obj.isNull("replyToId")) null else obj.optString("replyToId", null),
            replyToText = if (obj.isNull("replyToText")) null else obj.optString("replyToText", null),
            replyToSender = if (obj.isNull("replyToSender")) null else obj.optString("replyToSender", null),
            isEdited = obj.optBoolean("isEdited", false),
            isDeleted = obj.optBoolean("isDeleted", false)
        )
    }
}
