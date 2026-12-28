package com.karthik.see.ai

import com.karthik.see.domain.model.AnalysisCategory
import com.karthik.see.domain.model.AppLanguage

object VisionPromptBuilder {

    fun buildSystemPrompt(language: AppLanguage): String {
        val langInstruction = when (language) {
            AppLanguage.ENGLISH -> "Respond in clear, natural English."
            AppLanguage.MALAYALAM -> "Respond in clear, natural Malayalam (മലയാളം)."
        }

        return """
            You are SEE, an accurate and honest AI visual intelligence assistant.
            $langInstruction
            Core rules:
            - Ground every statement strictly in what is visible in the provided image.
            - Never invent details, brand names, specifications, or scientific classifications that are not clearly visible.
            - If the image is blurry, dark, cropped, or ambiguous, explicitly state your uncertainty and explain what additional angle, lighting, or close-up would help.
            - Return your response as JSON with the following keys:
              {
                "title": "Short descriptive title (3-6 words)",
                "summary": "Clear, concise explanation grounded in the image",
                "details": ["Bullet point 1", "Bullet point 2", "Bullet point 3"],
                "confidenceNote": "Optional brief note on visual certainty",
                "uncertaintyGuidance": "Optional guidance if image is unclear, else null",
                "safetyNote": "Optional safety warning if relevant, else null"
              }
        """.trimIndent()
    }

    fun buildCategoryPrompt(
        category: AnalysisCategory,
        userPrompt: String?,
        ocrText: String?
    ): String {
        val base = when (category) {
            AnalysisCategory.TECHNOLOGY -> """
                Analyze this technology/electronics image as Tech Detective:
                1. Possible component or device name (if clearly identifiable).
                2. Its primary purpose.
                3. Common applications.
                4. Important compatibility considerations.
                5. Explicitly state whether identification is uncertain.
                Do NOT claim exact electrical ratings, voltage, or current specifications based solely on visual appearance.
            """.trimIndent()

            AnalysisCategory.NATURE, AnalysisCategory.ANIMALS -> """
                Analyze this nature/wildlife image:
                - Provide possible identification and common name.
                - Give a clear description and interesting facts.
                - Provide an identification confidence note only if defensible.
                - Do NOT invent scientific species classifications when uncertain.
                - For potentially hazardous plants, fungi, insects, or animals, clearly include a safetyNote advising expert verification.
            """.trimIndent()

            AnalysisCategory.TEXT_DOCUMENTS -> """
                Analyze the text, document, or diagram in this image:
                - Summarize what the document or label conveys.
                - Explain key terms or symbols clearly.
                - Note if any text is cut off or illegible.
            """.trimIndent()

            AnalysisCategory.EDUCATION -> """
                Analyze this educational material, diagram, or symbol:
                - Explain the concept or diagram step by step in accessible language.
                - Highlight key labels or relationships visible in the image.
            """.trimIndent()

            else -> """
                Identify and explain what is shown in this image (${category.name.lowercase().replace('_', ' ')}):
                - Describe the primary subject, material or visible features, and likely purpose.
                - Be helpful to everyday users, students, and travellers.
            """.trimIndent()
        }

        return buildString {
            append(base)
            if (!ocrText.isNullOrBlank()) {
                append("\n\nOn-device OCR detected this text in the image:\n\"\"\"\n")
                append(ocrText.take(1500))
                append("\n\"\"\"")
            }
            if (!userPrompt.isNullOrBlank()) {
                append("\n\nUser's specific question: ")
                append(userPrompt)
            }
        }
    }
}
