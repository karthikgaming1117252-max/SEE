package com.karthik.see.domain.model

sealed class VisionError(val technicalMessage: String? = null) {
    data object NoInternet : VisionError("No internet connection")
    data object AiUnavailable : VisionError("AI provider not configured")
    data class InvalidConfig(val reason: String) : VisionError(reason)
    data object CameraPermissionDenied : VisionError("Camera permission denied")
    data object CameraUnavailable : VisionError("Camera unavailable")
    data object UnsupportedImage : VisionError("Unsupported image format")
    data object ImageTooLarge : VisionError("Image too large")
    data object Timeout : VisionError("Request timed out")
    data class ServerError(val code: Int, val body: String? = null) : VisionError("HTTP $code")
    data object EmptyImage : VisionError("Empty image")
    data class AnalysisFailed(val reason: String) : VisionError(reason)
}

data class VisionRequest(
    val imageBytes: ByteArray,
    val mimeType: String = "image/jpeg",
    val category: AnalysisCategory,
    val language: AppLanguage,
    val userPrompt: String? = null,
    val extractedOcrText: String? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is VisionRequest) return false
        return imageBytes.contentEquals(other.imageBytes) &&
            mimeType == other.mimeType &&
            category == other.category &&
            language == other.language &&
            userPrompt == other.userPrompt &&
            extractedOcrText == other.extractedOcrText
    }

    override fun hashCode(): Int {
        var result = imageBytes.contentHashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + category.hashCode()
        result = 31 * result + language.hashCode()
        result = 31 * result + (userPrompt?.hashCode() ?: 0)
        result = 31 * result + (extractedOcrText?.hashCode() ?: 0)
        return result
    }
}

data class VisionResult(
    val title: String,
    val summary: String,
    val details: List<String> = emptyList(),
    val confidenceNote: String? = null,
    val uncertaintyGuidance: String? = null,
    val safetyNote: String? = null,
    val rawResponse: String = ""
)

data class ChatMessage(
    val id: Long = 0L,
    val isUser: Boolean,
    val content: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val isError: Boolean = false
)

data class OcrResult(
    val fullText: String,
    val blockCount: Int,
    val isSupportedScript: Boolean = true
)

data class HistoryRecord(
    val id: Long = 0L,
    val title: String,
    val category: AnalysisCategory,
    val imageUri: String?,
    val aiDescription: String,
    val ocrText: String?,
    val questionsJson: List<ChatMessage> = emptyList(),
    val timestampMillis: Long = System.currentTimeMillis()
)
