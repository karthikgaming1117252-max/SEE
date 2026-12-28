package com.karthik.see

import com.karthik.see.ai.OpenAiCompatibleVisionService
import com.karthik.see.domain.model.AiProviderConfig
import com.karthik.see.domain.model.AnalysisCategory
import com.karthik.see.domain.model.AppLanguage
import com.karthik.see.domain.model.ProviderMode
import com.karthik.see.domain.model.VisionError
import com.karthik.see.domain.model.VisionRequest
import com.karthik.see.domain.service.ServiceOutcome
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class VisionServiceTest {

    private lateinit var server: MockWebServer
    private lateinit var service: OpenAiCompatibleVisionService

    @Before
    fun setup() {
        server = MockWebServer()
        server.start()
        service = OpenAiCompatibleVisionService()
    }

    @After
    fun teardown() {
        server.shutdown()
    }

    @Test
    fun unconfiguredEndpointReturnsAiUnavailable() = runTest {
        val request = VisionRequest(
            imageBytes = byteArrayOf(1, 2, 3),
            category = AnalysisCategory.EVERYDAY,
            language = AppLanguage.ENGLISH
        )
        val outcome = service.analyzeImage(request, AiProviderConfig())
        assertTrue(outcome is ServiceOutcome.Failure)
        assertEquals(VisionError.AiUnavailable, (outcome as ServiceOutcome.Failure).error)
    }

    @Test
    fun nonHttpsEndpointReturnsInvalidConfig() = runTest {
        val request = VisionRequest(
            imageBytes = byteArrayOf(1, 2, 3),
            category = AnalysisCategory.EVERYDAY,
            language = AppLanguage.ENGLISH
        )
        val config = AiProviderConfig(
            mode = ProviderMode.PROXY,
            endpointUrl = "http://insecure.example.com/v1/chat/completions"
        )
        val outcome = service.analyzeImage(request, config)
        assertTrue(outcome is ServiceOutcome.Failure)
        assertTrue((outcome as ServiceOutcome.Failure).error is VisionError.InvalidConfig)
    }

    @Test
    fun emptyImageReturnsEmptyImageError() = runTest {
        val request = VisionRequest(
            imageBytes = byteArrayOf(),
            category = AnalysisCategory.EVERYDAY,
            language = AppLanguage.ENGLISH
        )
        val config = AiProviderConfig(
            mode = ProviderMode.PROXY,
            endpointUrl = "https://proxy.example.com/v1/chat/completions"
        )
        val outcome = service.analyzeImage(request, config)
        assertTrue(outcome is ServiceOutcome.Failure)
        assertEquals(VisionError.EmptyImage, (outcome as ServiceOutcome.Failure).error)
    }

    @Test
    fun parsesStructuredVisionJsonResponse() {
        val raw = """
            ```json
            {
              "title": "USB-C Adapter",
              "summary": "A compact USB-C to USB-A adapter.",
              "details": ["Reversible USB-C plug", "Standard USB-A receptacle"],
              "confidenceNote": "High visual clarity",
              "uncertaintyGuidance": null,
              "safetyNote": "Verify wattage ratings on the label."
            }
            ```
        """.trimIndent()

        val result = service.parseVisionResult(raw)
        assertEquals("USB-C Adapter", result.title)
        assertEquals("A compact USB-C to USB-A adapter.", result.summary)
        assertEquals(2, result.details.size)
        assertEquals("High visual clarity", result.confidenceNote)
        assertEquals("Verify wattage ratings on the label.", result.safetyNote)
    }
}
