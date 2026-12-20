package com.example.data.repository

import android.graphics.Bitmap
import com.example.ai.AssistantMode
import com.example.ai.ZeroIndexNetworkClient
import com.example.data.local.ChatDao
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatSessionEntity
import kotlinx.coroutines.flow.Flow

class ChatRepository(
    private val chatDao: ChatDao,
    private val networkClient: ZeroIndexNetworkClient
) {
    fun observeSessions(): Flow<List<ChatSessionEntity>> = chatDao.observeAllSessions()

    fun observeMessages(sessionId: Long): Flow<List<ChatMessageEntity>> =
        chatDao.observeMessagesForSession(sessionId)

    suspend fun getSessionById(sessionId: Long): ChatSessionEntity? =
        chatDao.getSessionById(sessionId)

    suspend fun getMessagesOnce(sessionId: Long): List<ChatMessageEntity> =
        chatDao.getMessagesForSessionOnce(sessionId)

    suspend fun createSession(title: String, mode: AssistantMode): Long {
        val now = System.currentTimeMillis()
        return chatDao.insertSession(
            ChatSessionEntity(
                title = title,
                modeName = mode.name,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun renameSession(sessionId: Long, newTitle: String) {
        val cleaned = newTitle.trim()
        if (cleaned.isNotEmpty()) {
            chatDao.updateSessionTitle(sessionId, cleaned)
        }
    }

    suspend fun updateSessionMode(sessionId: Long, mode: AssistantMode) {
        chatDao.updateSessionMode(sessionId, mode.name)
    }

    suspend fun deleteSession(sessionId: Long) {
        chatDao.deleteSessionById(sessionId)
    }

    suspend fun clearAllHistory() {
        chatDao.deleteAllSessions()
    }

    suspend fun saveMessage(message: ChatMessageEntity): Long {
        val id = chatDao.insertMessage(message)
        chatDao.touchSession(message.sessionId)
        return id
    }

    suspend fun deleteMessage(messageId: Long) {
        chatDao.deleteMessageById(messageId)
    }

    suspend fun streamAssistantReply(
        mode: AssistantMode,
        historyMessages: List<ChatMessageEntity>,
        promptText: String,
        attachedImage: Bitmap?,
        attachedFileName: String?,
        attachedFileContent: String?,
        onChunk: (String) -> Unit
    ): String {
        return networkClient.streamReply(
            mode = mode,
            historyMessages = historyMessages,
            promptText = promptText,
            attachedImage = attachedImage,
            attachedFileName = attachedFileName,
            attachedFileContent = attachedFileContent,
            onChunk = onChunk
        )
    }

    suspend fun generateSmartTitle(firstPrompt: String): String {
        return networkClient.generateSmartTitle(firstPrompt)
    }
}
