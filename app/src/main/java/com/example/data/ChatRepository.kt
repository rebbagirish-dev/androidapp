package com.example.data

import kotlinx.coroutines.flow.Flow

class ChatRepository(private val chatDao: ChatDao) {
    val allMessages: Flow<List<ChatMessage>> = chatDao.getAllMessages()

    suspend fun insertMessage(message: ChatMessage): Long = chatDao.insertMessage(message)

    suspend fun getMessageByDocName(docName: String): ChatMessage? = chatDao.getMessageByDocName(docName)

    suspend fun getLatestTimestamp(): Long = chatDao.getLatestTimestamp() ?: 0L

    suspend fun deleteMessageByDocName(docName: String) = chatDao.deleteMessageByDocName(docName)

    suspend fun clearAllMessages() = chatDao.clearAllMessages()
}
