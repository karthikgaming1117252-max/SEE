package com.karthik.see.ocr

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.karthik.see.domain.model.OcrResult
import com.karthik.see.domain.model.VisionError
import com.karthik.see.domain.service.ServiceOutcome
import com.karthik.see.domain.service.TextRecognitionService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

class MlKitTextRecognitionService(
    private val context: Context
) : TextRecognitionService {

    override suspend fun recognizeTextFromUri(uri: Uri): ServiceOutcome<OcrResult> =
        withContext(Dispatchers.IO) {
            try {
                val image = InputImage.fromFilePath(context, uri)
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

                suspendCancellableCoroutine<ServiceOutcome<OcrResult>> { continuation ->
                    recognizer.process(image)
                        .addOnSuccessListener { visionText ->
                            recognizer.close()
                            if (continuation.isActive) {
                                continuation.resume(
                                    ServiceOutcome.Success(
                                        OcrResult(
                                            fullText = visionText.text.trim(),
                                            blockCount = visionText.textBlocks.size,
                                            isSupportedScript = true
                                        )
                                    )
                                )
                            }
                        }
                        .addOnFailureListener { e ->
                            recognizer.close()
                            if (continuation.isActive) {
                                continuation.resume(
                                    ServiceOutcome.Failure(
                                        VisionError.AnalysisFailed(
                                            e.message ?: "On-device text recognition failed"
                                        )
                                    )
                                )
                            }
                        }
                }
            } catch (e: Exception) {
                ServiceOutcome.Failure(
                    VisionError.UnsupportedImage
                )
            }
        }
}
