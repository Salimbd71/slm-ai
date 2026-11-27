package com.slm.slmai.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversation_history ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<ConversationEntity>>

    @Query(
        "SELECT * FROM conversation_history " +
            "WHERE userText LIKE '%' || :query || '%' OR assistantReply LIKE '%' || :query || '%' " +
            "ORDER BY timestampMillis DESC",
    )
    fun searchHistory(query: String): Flow<List<ConversationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ConversationEntity): Long

    @Query("DELETE FROM conversation_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM conversation_history")
    suspend fun clearAll()
}
