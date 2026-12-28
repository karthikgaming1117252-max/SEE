package com.karthik.see

import android.app.Application
import com.karthik.see.ai.OpenAiCompatibleVisionService
import com.karthik.see.data.local.SeeDatabase
import com.karthik.see.data.repository.HistoryRepository
import com.karthik.see.data.repository.SettingsRepository
import com.karthik.see.domain.service.TextRecognitionService
import com.karthik.see.domain.service.VisionAnalysisService
import com.karthik.see.ocr.MlKitTextRecognitionService

class AppContainer(application: Application) {
    private val database by lazy { SeeDatabase.getInstance(application) }

    val historyRepository: HistoryRepository by lazy {
        HistoryRepository(database.analysisDao())
    }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(application)
    }

    val visionAnalysisService: VisionAnalysisService by lazy {
        OpenAiCompatibleVisionService()
    }

    val textRecognitionService: TextRecognitionService by lazy {
        MlKitTextRecognitionService(application)
    }
}

class SeeApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
