package com.slm.slmai.data.local

import com.slm.slmai.domain.model.ConversationEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ConversationRepository(private val dao: ConversationDao) {
    val allEntries: Flow<List<ConversationEntry>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun saveEntry(entry: ConversationEntry): Long =
        dao.insert(ConversationEntity.fromDomain(entry))

    suspend fun deleteEntry(id: Long) {
        dao.deleteById(id)
    }

    suspend fun clearAll() {
        dao.clearAll()
    }
}
