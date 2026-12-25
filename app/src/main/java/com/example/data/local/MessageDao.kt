package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {
    @Query("SELECT * FROM jarvis_messages ORDER BY timestamp ASC, id ASC")
    fun observeAll(): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: MessageEntity): Long

    @Query("DELETE FROM jarvis_messages WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM jarvis_messages")
    suspend fun clearAll()
}
