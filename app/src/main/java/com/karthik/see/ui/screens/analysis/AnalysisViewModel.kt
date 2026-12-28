package com.karthik.see.ui.screens.analysis

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.karthik.see.AppContainer
import com.karthik.see.domain.model.AnalysisCategory
import com.karthik.see.domain.model.AppLanguage
import com.karthik.see.domain.model.AppSettings
import com.karthik.see.domain.model.ChatMessage
import com.karthik.see.domain.model.HistoryRecord
import com.karthik.see.domain.model.OcrResult
import com.karthik.see.domain.model.VisionError
import com.karthik.see.domain.model.VisionRequest
import com.karthik.see.domain.model.VisionResult
import com.karthik.see.domain.service.ServiceOutcome
import com.karthik.see.util.ImageProcessor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AnalysisUiState(
    val imageUri: Uri? = null,
    val category: AnalysisCategory = AnalysisCategory.EVERYDAY,
    val historyId: Long = 0L,
    val isAnalyzing: Boolean = false,
    val isRunningOcr: Boolean = false,
    val isSendingChat: Boolean = false,
    val isTranslatingOcr: Boolean = false,
    val visionResult: VisionResult? = null,
    val ocrResult: OcrResult? = null,
    val translatedOcrText: String? = null,
    val chatMessages: List<ChatMessage> = emptyList(),
    val visionError: VisionError? = null,
    val ocrError: VisionError? = null,
    val chatError: VisionError? = null,
    val lastFailedQuestion: String? = null,
    val savedToHistory: Boolean = false
)

class AnalysisViewModel(
    application: Application,
    private val container: AppContainer
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(AnalysisUiState())
    val uiState: StateFlow<AnalysisUiState> = _uiState.asStateFlow()

    private var cachedImageBytes: ByteArray? = null
    private var cachedMimeType: String = "image/jpeg"

    fun initialize(
        imageUriString: String?,
        categoryId: String?,
        historyId: Long,
        autoOcr: Boolean,
        settings: AppSettings
    ) {
        if (historyId > 0L && _uiState.value.historyId != historyId) {
            loadFromHistory(historyId)
            return
        }

        val parsedUri = imageUriString
            ?.takeIf { it.isNotBlank() }
            ?.let { Uri.parse(it) }
        val category = AnalysisCategory.fromId(categoryId)

        if (parsedUri != null && _uiState.value.imageUri != parsedUri) {
            cachedImageBytes = null
            _uiState.value = AnalysisUiState(
                imageUri = parsedUri,
                category = category
            )
            if (autoOcr) {
                runOcr(settings)
            }
        }
    }

    private fun loadFromHistory(historyId: Long) {
        viewModelScope.launch {
            val record = container.historyRepository.getById(historyId) ?: return@launch
            cachedImageBytes = null
            _uiState.value = AnalysisUiState(
                imageUri = record.imageUri?.let { Uri.parse(it) },
                category = record.category,
                historyId = record.id,
                visionResult = VisionResult(
                    title = record.title,
                    summary = record.aiDescription
                ),
                ocrResult = record.ocrText?.let {
                    OcrResult(fullText = it, blockCount = 1)
                },
                chatMessages = record.questionsJson,
                savedToHistory = true
            )
        }
    }

    fun replaceImage(newUri: Uri) {
        viewModelScope.launch {
            val privateUri = ImageProcessor.copyToPrivateStorage(getApplication(), newUri) ?: newUri
            cachedImageBytes = null
            _uiState.update {
                it.copy(
                    imageUri = privateUri,
                    historyId = 0L,
                    visionResult = null,
                    ocrResult = null,
                    translatedOcrText = null,
                    chatMessages = emptyList(),
                    visionError = null,
                    ocrError = null,
                    chatError = null,
                    savedToHistory = false
                )
            }
        }
    }

    fun removeImage() {
        cachedImageBytes = null
        _uiState.value = AnalysisUiState(category = _uiState.value.category)
    }

    fun updateCategory(category: AnalysisCategory) {
        _uiState.update { it.copy(category = category) }
    }

    fun runOcr(settings: AppSettings) {
        val uri = _uiState.value.imageUri ?: run {
            _uiState.update { it.copy(ocrError = VisionError.EmptyImage) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isRunningOcr = true, ocrError = null) }
            when (val outcome = container.textRecognitionService.recognizeTextFromUri(uri)) {
                is ServiceOutcome.Success -> {
                    _uiState.update {
                        it.copy(
                            isRunningOcr = false,
                            ocrResult = outcome.data,
                            ocrError = null
                        )
                    }
                    if (settings.saveHistoryEnabled && outcome.data.fullText.isNotBlank()) {
                        persistHistoryIfPossible(settings)
                    }
                }
                is ServiceOutcome.Failure -> {
                    _uiState.update {
                        it.copy(isRunningOcr = false, ocrError = outcome.error)
                    }
                }
            }
        }
    }

    fun translateOcrToMalayalam(settings: AppSettings) {
        val text = _uiState.value.ocrResult?.fullText ?: return
        if (text.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isTranslatingOcr = true, ocrError = null) }
            when (
                val outcome = container.visionAnalysisService.translateText(
                    text = text,
                    targetLanguage = AppLanguage.MALAYALAM,
                    config = settings.aiConfig
                )
            ) {
                is ServiceOutcome.Success -> {
                    _uiState.update {
                        it.copy(isTranslatingOcr = false, translatedOcrText = outcome.data)
                    }
                }
                is ServiceOutcome.Failure -> {
                    _uiState.update {
                        it.copy(isTranslatingOcr = false, ocrError = outcome.error)
                    }
                }
            }
        }
    }

    fun analyzeWithAi(settings: AppSettings) {
        val uri = _uiState.value.imageUri ?: run {
            _uiState.update { it.copy(visionError = VisionError.EmptyImage) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzing = true, visionError = null) }

            val bytesOutcome = ensureOptimizedBytes(uri)
            if (bytesOutcome is ServiceOutcome.Failure) {
                _uiState.update { it.copy(isAnalyzing = false, visionError = bytesOutcome.error) }
                return@launch
            }

            val bytes = (bytesOutcome as ServiceOutcome.Success).data
            val request = VisionRequest(
                imageBytes = bytes,
                mimeType = cachedMimeType,
                category = _uiState.value.category,
                language = settings.language,
                extractedOcrText = _uiState.value.ocrResult?.fullText
            )

            when (val outcome = container.visionAnalysisService.analyzeImage(request, settings.aiConfig)) {
                is ServiceOutcome.Success -> {
                    _uiState.update {
                        it.copy(
                            isAnalyzing = false,
                            visionResult = outcome.data,
                            visionError = null
                        )
                    }
                    if (settings.saveHistoryEnabled) {
                        persistHistoryIfPossible(settings)
                    }
                }
                is ServiceOutcome.Failure -> {
                    _uiState.update {
                        it.copy(isAnalyzing = false, visionError = outcome.error)
                    }
                }
            }
        }
    }

    fun sendQuestion(question: String, settings: AppSettings) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return
        val uri = _uiState.value.imageUri ?: run {
            _uiState.update { it.copy(chatError = VisionError.EmptyImage) }
            return
        }

        viewModelScope.launch {
            val userMsg = ChatMessage(
                id = System.currentTimeMillis(),
                isUser = true,
                content = trimmed
            )
            _uiState.update {
                it.copy(
                    chatMessages = it.chatMessages + userMsg,
                    isSendingChat = true,
                    chatError = null,
                    lastFailedQuestion = null
                )
            }

            val bytesOutcome = ensureOptimizedBytes(uri)
            if (bytesOutcome is ServiceOutcome.Failure) {
                _uiState.update {
                    it.copy(
                        isSendingChat = false,
                        chatError = bytesOutcome.error,
                        lastFailedQuestion = trimmed
                    )
                }
                return@launch
            }

            val bytes = (bytesOutcome as ServiceOutcome.Success).data
            val request = VisionRequest(
                imageBytes = bytes,
                mimeType = cachedMimeType,
                category = _uiState.value.category,
                language = settings.language,
                extractedOcrText = _uiState.value.ocrResult?.fullText
            )

            when (
                val outcome = container.visionAnalysisService.askFollowUp(
                    request = request,
                    conversationHistory = _uiState.value.chatMessages.dropLast(1),
                    question = trimmed,
                    config = settings.aiConfig
                )
            ) {
                is ServiceOutcome.Success -> {
                    val replyMsg = ChatMessage(
                        id = System.currentTimeMillis() + 1,
                        isUser = false,
                        content = outcome.data
                    )
                    _uiState.update {
                        it.copy(
                            chatMessages = it.chatMessages + replyMsg,
                            isSendingChat = false,
                            chatError = null
                        )
                    }
                    if (settings.saveHistoryEnabled) {
                        persistHistoryIfPossible(settings)
                    }
                }
                is ServiceOutcome.Failure -> {
                    _uiState.update {
                        it.copy(
                            isSendingChat = false,
                            chatError = outcome.error,
                            lastFailedQuestion = trimmed
                        )
                    }
                }
            }
        }
    }

    fun retryLastQuestion(settings: AppSettings) {
        val last = _uiState.value.lastFailedQuestion ?: return
        // Remove the trailing user message before re-sending
        _uiState.update { state ->
            val updated = if (state.chatMessages.lastOrNull()?.content == last) {
                state.chatMessages.dropLast(1)
            } else {
                state.chatMessages
            }
            state.copy(chatMessages = updated, lastFailedQuestion = null)
        }
        sendQuestion(last, settings)
    }

    fun clearConversation(settings: AppSettings) {
        _uiState.update {
            it.copy(chatMessages = emptyList(), chatError = null, lastFailedQuestion = null)
        }
        if (settings.saveHistoryEnabled && _uiState.value.historyId > 0L) {
            viewModelScope.launch { persistHistoryIfPossible(settings) }
        }
    }

    private suspend fun ensureOptimizedBytes(uri: Uri): ServiceOutcome<ByteArray> {
        cachedImageBytes?.let { return ServiceOutcome.Success(it) }
        return when (val processed = ImageProcessor.prepareForAnalysis(getApplication(), uri)) {
            is ServiceOutcome.Success -> {
                cachedImageBytes = processed.data.bytes
                cachedMimeType = processed.data.mimeType
                ServiceOutcome.Success(processed.data.bytes)
            }
            is ServiceOutcome.Failure -> processed
        }
    }

    private suspend fun persistHistoryIfPossible(settings: AppSettings) {
        val state = _uiState.value
        val title = state.visionResult?.title
            ?: state.ocrResult?.fullText?.lines()?.firstOrNull()?.take(40)
            ?: "Visual Analysis"
        val description = buildString {
            state.visionResult?.let { res ->
                append(res.summary)
                if (res.details.isNotEmpty()) {
                    append("\n")
                    res.details.forEach { append("\n• ").append(it) }
                }
            } ?: state.ocrResult?.let { ocr ->
                append(ocr.fullText)
            }
        }.ifBlank { "Saved image" }

        val record = HistoryRecord(
            id = state.historyId,
            title = title,
            category = state.category,
            imageUri = state.imageUri?.toString(),
            aiDescription = description,
            ocrText = state.ocrResult?.fullText,
            questionsJson = state.chatMessages,
            timestampMillis = System.currentTimeMillis()
        )
        val savedId = container.historyRepository.saveRecord(record)
        _uiState.update { it.copy(historyId = savedId, savedToHistory = true) }
    }
}
