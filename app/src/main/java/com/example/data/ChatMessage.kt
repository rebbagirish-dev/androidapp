package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class MessageStatus {
    SENT, DELIVERED, READ, FAILED
}

@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey val firestoreDocumentName: String,
    val roomId: String = "",
    val messageText: String,
    val imagePath: String? = null,
    val audioPath: String? = null,
    val reactions: String? = null, // JSON string for reactions map
    val isFromUser: Boolean,
    val sender: String,
    val timestamp: Long = System.currentTimeMillis(),
    val status: MessageStatus = MessageStatus.SENT,
    val replyToId: String? = null,
    val replyToText: String? = null,
    val replyToSender: String? = null,
    val deliveredAt: Long? = null,
    val readAt: Long? = null,
    val isEdited: Boolean = false,
    val isDeleted: Boolean = false
)
