package com.example.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.security.SecureRandom

data class IssuedApiKeyResult(
    val apiKey: String,
    val serverIssued: Boolean
)

data class ApiEndpointTestResult(
    val success: Boolean,
    val message: String
)

class ZeroIndexApiPortalClient {

    private val secureRandom = SecureRandom()

    fun generateLocalSecureKey(): String {
        val bytes = ByteArray(24)
        secureRandom.nextBytes(bytes)
        val hex = bytes.joinToString("") { "%02x".format(it) }
        return "zi_live_$hex"
    }

    suspend fun checkServerHealth(rawBaseUrl: String): ApiEndpointTestResult {
        val baseUrl = normalizeBaseUrl(rawBaseUrl)
            ?: return ApiEndpointTestResult(false, "Geçerli bir https:// veya http:// sunucu adresi girin.")

        return withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL("$baseUrl/health").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    setRequestProperty("Accept", "application/json")
                }
                val code = connection.responseCode
                val body = readStreamText(connection, code in 200..299)
                if (code in 200..299) {
                    val engineName = runCatching {
                        JSONObject(body).optString("engine", "Zero Index Engine")
                    }.getOrDefault("Zero Index Engine")
                    ApiEndpointTestResult(true, "$engineName çevrimiçi ve hazır (HTTP $code).")
                } else {
                    ApiEndpointTestResult(false, "Sunucu HTTP $code yanıtı döndürdü.")
                }
            } catch (e: Exception) {
                ApiEndpointTestResult(
                    false,
                    "Sunucuya ulaşılamadı: ${e.localizedMessage ?: "Bağlantı hatası"}"
                )
            } finally {
                connection?.disconnect()
            }
        }
    }

    suspend fun issueKeyOnServer(
        rawBaseUrl: String,
        label: String,
        modelId: String
    ): Result<IssuedApiKeyResult> {
        val baseUrl = normalizeBaseUrl(rawBaseUrl)
            ?: return Result.failure(IllegalArgumentException("Geçersiz sunucu adresi."))

        return withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL("$baseUrl/v1/keys/issue").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 10_000
                    readTimeout = 12_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Accept", "application/json")
                }

                val payload = JSONObject().apply {
                    put("label", label)
                    put("model", modelId)
                }
                connection.outputStream.use { out ->
                    out.write(payload.toString().toByteArray(Charsets.UTF_8))
                }

                val code = connection.responseCode
                val body = readStreamText(connection, code in 200..299)
                if (code in 200..299) {
                    val json = JSONObject(body)
                    val mintedKey = json.optString("api_key").trim()
                    if (mintedKey.isNotEmpty()) {
                        Result.success(IssuedApiKeyResult(apiKey = mintedKey, serverIssued = true))
                    } else {
                        Result.failure(IllegalStateException("Sunucu geçerli bir API anahtarı döndürmedi."))
                    }
                } else {
                    val serverError = runCatching {
                        JSONObject(body).optJSONObject("error")?.optString("message")
                    }.getOrNull()
                    Result.failure(
                        IllegalStateException(
                            serverError?.takeIf { it.isNotBlank() } ?: "Anahtar oluşturulamadı (HTTP $code)."
                        )
                    )
                }
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                connection?.disconnect()
            }
        }
    }

    suspend fun sendLiveTestRequest(
        rawBaseUrl: String,
        apiKey: String,
        modelId: String,
        prompt: String
    ): ApiEndpointTestResult {
        val baseUrl = normalizeBaseUrl(rawBaseUrl)
            ?: return ApiEndpointTestResult(false, "Canlı test için önce dağıtılmış Zero Index API adresini girin.")

        return withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL("$baseUrl/v1/chat/completions").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 12_000
                    readTimeout = 25_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Authorization", "Bearer $apiKey")
                }

                val messages = JSONArray().apply {
                    put(
                        JSONObject().apply {
                            put("role", "user")
                            put("content", prompt)
                        }
                    )
                }
                val payload = JSONObject().apply {
                    put("model", modelId)
                    put("messages", messages)
                }

                connection.outputStream.use { out ->
                    out.write(payload.toString().toByteArray(Charsets.UTF_8))
                }

                val code = connection.responseCode
                val body = readStreamText(connection, code in 200..299)
                if (code in 200..299) {
                    val json = JSONObject(body)
                    val reply = json.optJSONArray("choices")
                        ?.optJSONObject(0)
                        ?.optJSONObject("message")
                        ?.optString("content")
                        .orEmpty()
                        .trim()
                    if (reply.isNotEmpty()) {
                        ApiEndpointTestResult(true, reply)
                    } else {
                        ApiEndpointTestResult(true, "HTTP $code başarılı yanıt alındı.")
                    }
                } else {
                    val errMsg = runCatching {
                        JSONObject(body).optJSONObject("error")?.optString("message")
                    }.getOrNull()
                    ApiEndpointTestResult(
                        false,
                        errMsg?.takeIf { it.isNotBlank() } ?: "İstek reddedildi (HTTP $code)."
                    )
                }
            } catch (e: Exception) {
                ApiEndpointTestResult(
                    false,
                    "Test isteği başarısız: ${e.localizedMessage ?: "Bağlantı hatası"}"
                )
            } finally {
                connection?.disconnect()
            }
        }
    }

    fun normalizeBaseUrl(raw: String): String? {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isEmpty()) return null
        return if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    private fun readStreamText(connection: HttpURLConnection, success: Boolean): String {
        val stream = if (success) connection.inputStream else connection.errorStream
        if (stream == null) return ""
        return BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
    }
}
