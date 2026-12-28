package com.karthik.see.domain.service

import android.net.Uri
import com.karthik.see.domain.model.OcrResult

interface TextRecognitionService {
    suspend fun recognizeTextFromUri(uri: Uri): ServiceOutcome<OcrResult>
}
