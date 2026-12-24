package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY isPinned DESC, timestamp DESC")
    fun getAllNotes(): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
    suspend fun getNoteById(id: Int): Note?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: Note): Long

    @Update
    suspend fun updateNote(note: Note)

    @Delete
    suspend fun deleteNote(note: Note)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNoteById(id: Int)
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages WHERE roomId = :roomId ORDER BY timestamp ASC")
    fun getMessagesForRoom(roomId: String): Flow<List<ChatMessage>>

    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun getAllMessages(): Flow<List<ChatMessage>>

    @Query("SELECT MAX(timestamp) FROM chat_messages WHERE roomId = :roomId")
    suspend fun getLatestTimestampForRoom(roomId: String): Long?

    @Query("SELECT MAX(timestamp) FROM chat_messages")
    suspend fun getLatestTimestamp(): Long?

    @Query("SELECT * FROM chat_messages WHERE firestoreDocumentName = :docName LIMIT 1")
    suspend fun getMessageByDocName(docName: String): ChatMessage?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessage): Long

    @Query("DELETE FROM chat_messages WHERE firestoreDocumentName = :docName")
    suspend fun deleteMessageByDocName(docName: String)

    @Query("UPDATE chat_messages SET roomId = :defaultRoomId WHERE roomId = '' OR roomId IS NULL")
    suspend fun migrateLegacyBlankRoomIds(defaultRoomId: String)

    @Query("DELETE FROM chat_messages WHERE roomId = :roomId OR roomId = '' OR roomId IS NULL")
    suspend fun clearMessagesForRoom(roomId: String)

    @Query("DELETE FROM chat_messages")
    suspend fun clearAllMessages()

    @Query("SELECT COUNT(*) FROM chat_messages WHERE roomId = :roomId AND isFromUser = 0 AND status != 'READ'")
    suspend fun getUnreadCountForRoom(roomId: String): Int

    @Query("SELECT COUNT(*) FROM chat_messages WHERE isFromUser = 0 AND status != 'READ'")
    suspend fun getUnreadCount(): Int
}

@Database(entities = [Note::class, ChatMessage::class], version = 13, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun chatDao(): ChatDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: android.content.Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = androidx.room.Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "secure_notes_db"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
