package com.karthik.see.domain.service

import com.karthik.see.domain.model.AiProviderConfig
import com.karthik.see.domain.model.AppLanguage
import com.karthik.see.domain.model.ChatMessage
import com.karthik.see.domain.model.VisionError
import com.karthik.see.domain.model.VisionRequest
import com.karthik.see.domain.model.VisionResult

sealed class ServiceOutcome<out T> {
    data class Success<T>(val data: T) : ServiceOutcome<T>()
    data class Failure(val error: VisionError) : ServiceOutcome<Nothing>()
}

interface VisionAnalysisService {
    suspend fun analyzeImage(
        request: VisionRequest,
        config: AiProviderConfig
    ): ServiceOutcome<VisionResult>

    suspend fun askFollowUp(
        request: VisionRequest,
        conversationHistory: List<ChatMessage>,
        question: String,
        config: AiProviderConfig
    ): ServiceOutcome<String>

    suspend fun translateText(
        text: String,
        targetLanguage: AppLanguage,
        config: AiProviderConfig
    ): ServiceOutcome<String>
}
