package com.slm.slmai.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.slm.slmai.domain.model.CommandExecutionType
import com.slm.slmai.domain.model.ConversationEntry

@Entity(tableName = "conversation_history")
data class ConversationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userText: String,
    val assistantReply: String,
    val executionType: String,
    val actionLabel: String,
    val isSampleAi: Boolean,
    val languageTag: String,
    val timestampMillis: Long = System.currentTimeMillis(),
) {
    fun toDomain(): ConversationEntry {
        val type = CommandExecutionType.entries.firstOrNull { it.name == executionType }
            ?: CommandExecutionType.AI_RESPONSE
        return ConversationEntry(
            id = id,
            userText = userText,
            assistantReply = assistantReply,
            executionType = type,
            actionLabel = actionLabel,
            isSampleAi = isSampleAi,
            languageTag = languageTag,
            timestampMillis = timestampMillis,
        )
    }

    companion object {
        fun fromDomain(entry: ConversationEntry): ConversationEntity =
            ConversationEntity(
                id = entry.id,
                userText = entry.userText,
                assistantReply = entry.assistantReply,
                executionType = entry.executionType.name,
                actionLabel = entry.actionLabel,
                isSampleAi = entry.isSampleAi,
                languageTag = entry.languageTag,
                timestampMillis = entry.timestampMillis,
            )
    }
}
