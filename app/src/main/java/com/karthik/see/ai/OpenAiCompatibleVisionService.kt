package com.karthik.see.ai

import android.util.Base64
import com.karthik.see.domain.model.AiProviderConfig
import com.karthik.see.domain.model.AppLanguage
import com.karthik.see.domain.model.ChatMessage
import com.karthik.see.domain.model.ProviderMode
import com.karthik.see.domain.model.VisionError
import com.karthik.see.domain.model.VisionRequest
import com.karthik.see.domain.model.VisionResult
import com.karthik.see.domain.service.ServiceOutcome
import com.karthik.see.domain.service.VisionAnalysisService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

class OpenAiCompatibleVisionService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
) : VisionAnalysisService {

    private val json = Json { ignoreUnknownKeys = true }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    override suspend fun analyzeImage(
        request: VisionRequest,
        config: AiProviderConfig
    ): ServiceOutcome<VisionResult> = withContext(Dispatchers.IO) {
        validateConfig(config)?.let { return@withContext ServiceOutcome.Failure(it) }
        if (request.imageBytes.isEmpty()) {
            return@withContext ServiceOutcome.Failure(VisionError.EmptyImage)
        }

        val base64Image = Base64.encodeToString(request.imageBytes, Base64.NO_WRAP)
        val dataUrl = "data:${request.mimeType};base64,$base64Image"

        val systemPrompt = VisionPromptBuilder.buildSystemPrompt(request.language)
        val userPrompt = VisionPromptBuilder.buildCategoryPrompt(
            category = request.category,
            userPrompt = request.userPrompt,
            ocrText = request.extractedOcrText
        )

        val payload = buildJsonObject {
            put("model", JsonPrimitive(config.modelName.ifBlank { "gpt-4o-mini" }))
            put("temperature", JsonPrimitive(0.2))
            put("max_tokens", JsonPrimitive(900))
            put(
                "messages",
                buildJsonArray {
                    add(
                        buildJsonObject {
                            put("role", JsonPrimitive("system"))
                            put("content", JsonPrimitive(systemPrompt))
                        }
                    )
                    add(
                        buildJsonObject {
                            put("role", JsonPrimitive("user"))
                            put(
                                "content",
                                buildJsonArray {
                                    add(
                                        buildJsonObject {
                                            put("type", JsonPrimitive("text"))
                                            put("text", JsonPrimitive(userPrompt))
                                        }
                                    )
                                    add(
                                        buildJsonObject {
                                            put("type", JsonPrimitive("image_url"))
                                            put(
                                                "image_url",
                                                buildJsonObject {
                                                    put("url", JsonPrimitive(dataUrl))
                                                }
                                            )
                                        }
                                    )
                                }
                            )
                        }
                    )
                }
            )
        }

        when (val responseOutcome = executeChatCompletion(config, payload.toString())) {
            is ServiceOutcome.Failure -> responseOutcome
            is ServiceOutcome.Success -> ServiceOutcome.Success(parseVisionResult(responseOutcome.data))
        }
    }

    override suspend fun askFollowUp(
        request: VisionRequest,
        conversationHistory: List<ChatMessage>,
        question: String,
        config: AiProviderConfig
    ): ServiceOutcome<String> = withContext(Dispatchers.IO) {
        validateConfig(config)?.let { return@withContext ServiceOutcome.Failure(it) }
        if (request.imageBytes.isEmpty()) {
            return@withContext ServiceOutcome.Failure(VisionError.EmptyImage)
        }

        val base64Image = Base64.encodeToString(request.imageBytes, Base64.NO_WRAP)
        val dataUrl = "data:${request.mimeType};base64,$base64Image"

        val langInstruction = when (request.language) {
            AppLanguage.ENGLISH -> "Answer in clear English."
            AppLanguage.MALAYALAM -> "Answer in clear Malayalam (മലയാളം)."
        }

        val payload = buildJsonObject {
            put("model", JsonPrimitive(config.modelName.ifBlank { "gpt-4o-mini" }))
            put("temperature", JsonPrimitive(0.3))
            put("max_tokens", JsonPrimitive(700))
            put(
                "messages",
                buildJsonArray {
                    add(
                        buildJsonObject {
                            put("role", JsonPrimitive("system"))
                            put(
                                "content",
                                JsonPrimitive(
                                    "You are SEE, an AI vision assistant. $langInstruction " +
                                        "Answer strictly based on the attached image. If the image does not show enough detail, state what is unclear."
                                )
                            )
                        }
                    )
                    add(
                        buildJsonObject {
                            put("role", JsonPrimitive("user"))
                            put(
                                "content",
                                buildJsonArray {
                                    add(
                                        buildJsonObject {
                                            put("type", JsonPrimitive("text"))
                                            put("text", JsonPrimitive("Reference image for our conversation."))
                                        }
                                    )
                                    add(
                                        buildJsonObject {
                                            put("type", JsonPrimitive("image_url"))
                                            put(
                                                "image_url",
                                                buildJsonObject {
                                                    put("url", JsonPrimitive(dataUrl))
                                                }
                                            )
                                        }
                                    )
                                }
                            )
                        }
                    )
                    conversationHistory.filter { !it.isError }.takeLast(8).forEach { msg ->
                        add(
                            buildJsonObject {
                                put("role", JsonPrimitive(if (msg.isUser) "user" else "assistant"))
                                put("content", JsonPrimitive(msg.content))
                            }
                        )
                    }
                    add(
                        buildJsonObject {
                            put("role", JsonPrimitive("user"))
                            put("content", JsonPrimitive(question))
                        }
                    )
                }
            )
        }

        executeChatCompletion(config, payload.toString())
    }

    override suspend fun translateText(
        text: String,
        targetLanguage: AppLanguage,
        config: AiProviderConfig
    ): ServiceOutcome<String> = withContext(Dispatchers.IO) {
        validateConfig(config)?.let { return@withContext ServiceOutcome.Failure(it) }

        val targetName = when (targetLanguage) {
            AppLanguage.ENGLISH -> "English"
            AppLanguage.MALAYALAM -> "Malayalam"
        }

        val payload = buildJsonObject {
            put("model", JsonPrimitive(config.modelName.ifBlank { "gpt-4o-mini" }))
            put("temperature", JsonPrimitive(0.1))
            put("max_tokens", JsonPrimitive(700))
            put(
                "messages",
                buildJsonArray {
                    add(
                        buildJsonObject {
                            put("role", JsonPrimitive("system"))
                            put(
                                "content",
                                JsonPrimitive(
                                    "Translate the provided text accurately into $targetName. Return only the translation."
                                )
                            )
                        }
                    )
                    add(
                        buildJsonObject {
                            put("role", JsonPrimitive("user"))
                            put("content", JsonPrimitive(text))
                        }
                    )
                }
            )
        }

        executeChatCompletion(config, payload.toString())
    }

    private fun validateConfig(config: AiProviderConfig): VisionError? {
        val url = config.endpointUrl.trim()
        if (url.isEmpty()) return VisionError.AiUnavailable
        if (!url.startsWith("https://", ignoreCase = true)) {
            return VisionError.InvalidConfig("Endpoint must use HTTPS")
        }
        if (config.mode == ProviderMode.OPENAI_COMPATIBLE && config.sessionApiToken.isBlank()) {
            return VisionError.InvalidConfig("Session API token is required for direct API mode")
        }
        return null
    }

    private fun executeChatCompletion(
        config: AiProviderConfig,
        jsonBody: String
    ): ServiceOutcome<String> {
        val requestBuilder = Request.Builder()
            .url(config.endpointUrl.trim())
            .post(jsonBody.toRequestBody(jsonMediaType))
            .header("Content-Type", "application/json")

        if (config.sessionApiToken.isNotBlank()) {
            requestBuilder.header("Authorization", "Bearer ${config.sessionApiToken.trim()}")
        }

        return try {
            client.newCall(requestBuilder.build()).execute().use { response ->
                val bodyString = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return ServiceOutcome.Failure(
                        VisionError.ServerError(response.code, bodyString.take(300))
                    )
                }
                val content = extractAssistantContent(bodyString)
                if (content.isNullOrBlank()) {
                    ServiceOutcome.Failure(VisionError.AnalysisFailed("Empty response from AI service"))
                } else {
                    ServiceOutcome.Success(content.trim())
                }
            }
        } catch (_: SocketTimeoutException) {
            ServiceOutcome.Failure(VisionError.Timeout)
        } catch (_: UnknownHostException) {
            ServiceOutcome.Failure(VisionError.NoInternet)
        } catch (e: IOException) {
            ServiceOutcome.Failure(VisionError.NoInternet)
        } catch (e: Exception) {
            ServiceOutcome.Failure(VisionError.AnalysisFailed(e.message ?: "Unexpected error"))
        }
    }

    private fun extractAssistantContent(rawJson: String): String? {
        return runCatching {
            val root = json.parseToJsonElement(rawJson).jsonObject
            // Standard OpenAI chat completions shape
            val choices = root["choices"] as? JsonArray
            val firstChoice = choices?.firstOrNull()?.jsonObject
            val message = firstChoice?.get("message")?.jsonObject
            message?.get("content")?.jsonPrimitive?.content
                // Or simplified proxy response {"content": "..."} / {"result": "..."}
                ?: root["content"]?.jsonPrimitive?.content
                ?: root["result"]?.jsonPrimitive?.content
        }.getOrNull()
    }

    internal fun parseVisionResult(raw: String): VisionResult {
        val cleaned = raw
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        return runCatching {
            val obj: JsonObject = json.parseToJsonElement(cleaned).jsonObject
            val title = obj["title"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() } ?: "Visual Analysis"
            val summary = obj["summary"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() } ?: cleaned
            val details = (obj["details"] as? JsonArray)
                ?.mapNotNull { runCatching { it.jsonPrimitive.content }.getOrNull() }
                ?.filter { it.isNotBlank() }
                ?: emptyList()
            val confidence = (obj["confidenceNote"] as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() && it != "null" }
            val uncertainty = (obj["uncertaintyGuidance"] as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() && it != "null" }
            val safety = (obj["safetyNote"] as? JsonPrimitive)?.content?.takeIf { it.isNotBlank() && it != "null" }

            VisionResult(
                title = title,
                summary = summary,
                details = details,
                confidenceNote = confidence,
                uncertaintyGuidance = uncertainty,
                safetyNote = safety,
                rawResponse = raw
            )
        }.getOrElse {
            VisionResult(
                title = "Visual Analysis",
                summary = raw.trim(),
                rawResponse = raw
            )
        }
    }
}
