package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val color: Int = 0, // Index of color in palette
    val isPinned: Boolean = false,
    val isChecklist: Boolean = false,
    val checklistJson: String = "[]",
    val googleFileId: String? = null,
    val lastSyncedAt: Long = 0L
)
