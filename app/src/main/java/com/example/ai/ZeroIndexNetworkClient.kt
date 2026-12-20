package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.local.ChatMessageEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "ZeroIndexEngine"
private const val PRIMARY_MODEL_NAME = "gemini-4-neon"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val TITLE_TIMEOUT_MS = 10_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class ZeroIndexNetworkClient {

    private val primaryModels = mutableMapOf<AssistantMode, GenerativeModel>()
    private val fallbackModels = mutableMapOf<AssistantMode, GenerativeModel>()

    private val titleModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_NAME,
            generationConfig = generationConfig {
                maxOutputTokens = 64
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = content {
                text("Verilen kullanıcı mesajı için en fazla 4 kelimelik kısa, net ve tırnaksız Türkçe bir sohbet başlığı üret. Başka hiçbir açıklama ekleme.")
            }
        )
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        mode: AssistantMode
    ): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(mode.buildSystemInstruction())
            }
        )
    }

    private fun getPrimaryModel(mode: AssistantMode): GenerativeModel {
        return primaryModels.getOrPut(mode) {
            createModel(
                modelName = PRIMARY_MODEL_NAME,
                level = ThinkingLevel.LOW,
                mode = mode
            )
        }
    }

    private fun getFallbackModel(mode: AssistantMode): GenerativeModel {
        return fallbackModels.getOrPut(mode) {
            createModel(
                modelName = FALLBACK_MODEL_NAME,
                level = ThinkingLevel.MINIMAL,
                mode = mode
            )
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        mode: AssistantMode,
        block: suspend (GenerativeModel) -> T
    ): T {
        val primary = getPrimaryModel(mode)
        val fallback = getFallbackModel(mode)
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary engine timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary engine hit transient failure; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamReply(
        mode: AssistantMode,
        historyMessages: List<ChatMessageEntity>,
        promptText: String,
        attachedImage: Bitmap? = null,
        attachedFileName: String? = null,
        attachedFileContent: String? = null,
        onChunk: (String) -> Unit
    ): String {
        val sdkHistory = buildHistoryContent(historyMessages)
        val userTurnContent = buildUserContent(
            promptText = promptText,
            attachedImage = attachedImage,
            attachedFileName = attachedFileName,
            attachedFileContent = attachedFileContent
        )

        return runWithFallback(mode) { model ->
            val chat = model.startChat(history = sdkHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userTurnContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun generateSmartTitle(firstPrompt: String): String {
        val fallbackTitle = firstPrompt.trim()
            .replace("\n", " ")
            .take(40)
            .ifBlank { "Yeni Sohbet" }

        return try {
            withTimeout(TITLE_TIMEOUT_MS) {
                val response = titleModel.generateContent(firstPrompt.take(300))
                val generated = response.text
                    .orEmpty()
                    .trim()
                    .removeSurrounding("\"")
                    .removeSurrounding("'")
                    .replace("\n", " ")
                    .take(48)
                generated.ifBlank { fallbackTitle }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Smart title generation skipped, using fallback title", e)
            fallbackTitle
        }
    }

    private fun buildHistoryContent(messages: List<ChatMessageEntity>): List<Content> {
        // Keep the latest 24 turns to maintain sharp context while staying responsive
        return messages.takeLast(24).mapNotNull { entity ->
            val combinedText = buildString {
                if (!entity.attachmentName.isNullOrBlank() && !entity.attachmentTextContent.isNullOrBlank()) {
                    append("[Ekli Dosya: ${entity.attachmentName}]\n")
                    append(entity.attachmentTextContent.take(6000))
                    append("\n\n")
                } else if (!entity.attachmentName.isNullOrBlank() && entity.attachmentType == "image") {
                    append("[Kullanıcı bir görsel ekledi: ${entity.attachmentName}]\n")
                }
                append(entity.content)
            }.trim()

            if (combinedText.isBlank()) {
                null
            } else {
                content(role = entity.role) {
                    text(combinedText)
                }
            }
        }
    }

    private fun buildUserContent(
        promptText: String,
        attachedImage: Bitmap?,
        attachedFileName: String?,
        attachedFileContent: String?
    ): Content {
        return content(role = "user") {
            if (attachedImage != null) {
                image(attachedImage)
            }
            val finalPrompt = buildString {
                if (!attachedFileName.isNullOrBlank() && !attachedFileContent.isNullOrBlank()) {
                    append("Ekli dosya adı: $attachedFileName\n")
                    append("Dosya içeriği:\n```\n$attachedFileContent\n```\n\n")
                }
                if (promptText.isNotBlank()) {
                    append(promptText)
                } else if (attachedImage != null) {
                    append("Bu görseli detaylı şekilde incele ve açıkla.")
                } else if (!attachedFileName.isNullOrBlank()) {
                    append("Bu dosyayı incele, özetle ve varsa hatalarını/iyileştirmelerini belirt.")
                }
            }
            text(finalPrompt)
        }
    }
}
