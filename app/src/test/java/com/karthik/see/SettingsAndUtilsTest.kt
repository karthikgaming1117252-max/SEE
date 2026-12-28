package com.karthik.see

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.karthik.see.data.repository.SettingsRepository
import com.karthik.see.domain.model.AiProviderConfig
import com.karthik.see.domain.model.AppLanguage
import com.karthik.see.domain.model.ProviderMode
import com.karthik.see.domain.model.ThemeMode
import com.karthik.see.domain.model.VisionError
import com.karthik.see.domain.service.ServiceOutcome
import com.karthik.see.ui.navigation.BottomNavTab
import com.karthik.see.ui.navigation.SeeRoute
import com.karthik.see.util.ImageProcessor
import com.karthik.see.util.LocaleHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsAndUtilsTest {

    @Test
    fun navigationRoutesAndTabsAreValid() {
        assertEquals(4, BottomNavTab.entries.size)
        assertEquals("camera?category=technology", SeeRoute.Camera.create("technology"))
        val analysisRoute = SeeRoute.Analysis.createFromImage("file:///a/b.jpg", "nature", true)
        assertTrue(analysisRoute.contains("category=nature"))
        assertTrue(analysisRoute.contains("autoOcr=true"))
        assertEquals(
            "analysis?imageUri=&category=everyday&historyId=42&autoOcr=false",
            SeeRoute.Analysis.createFromHistory(42L)
        )
    }

    @Test
    fun settingsPersistenceAndLanguageSwitching() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SettingsRepository(context)

        repo.setThemeMode(ThemeMode.LIGHT)
        repo.setLanguage(AppLanguage.MALAYALAM)
        repo.setSaveHistory(false)
        repo.saveAiConfig(
            AiProviderConfig(
                mode = ProviderMode.PROXY,
                endpointUrl = "https://see-proxy.example.com/vision",
                modelName = "gpt-4o",
                sessionApiToken = "ephemeral-token"
            )
        )

        val settings = repo.settingsFlow.first()
        assertEquals(ThemeMode.LIGHT, settings.themeMode)
        assertEquals(AppLanguage.MALAYALAM, settings.language)
        assertFalse(settings.saveHistoryEnabled)
        assertTrue(settings.aiConfig.isConfigured)
        assertEquals("gpt-4o", settings.aiConfig.modelName)

        LocaleHelper.applyLanguage(AppLanguage.MALAYALAM)
        assertEquals(AppLanguage.MALAYALAM, AppLanguage.fromTag("ml"))

        repo.clearAiConfig()
        val cleared = repo.settingsFlow.first()
        assertFalse(cleared.aiConfig.isConfigured)
    }

    @Test
    fun imageProcessorOptimizesLargeBitmapAndRejectsEmptyUri() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // Sample size calculation
        assertEquals(2, ImageProcessor.calculateInSampleSize(4000, 3000, 1280, 1280))
        assertEquals(1, ImageProcessor.calculateInSampleSize(800, 600, 1280, 1280))

        // Valid large image
        val tempFile = File(context.cacheDir, "test_large.jpg")
        val bitmap = Bitmap.createBitmap(2400, 1600, Bitmap.Config.ARGB_8888)
        FileOutputStream(tempFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        bitmap.recycle()

        val outcome = ImageProcessor.prepareForAnalysis(context, Uri.fromFile(tempFile))
        assertTrue(outcome is ServiceOutcome.Success)
        val processed = (outcome as ServiceOutcome.Success).data
        assertTrue(maxOf(processed.width, processed.height) <= 1280)
        assertTrue(processed.bytes.isNotEmpty())

        // Missing file returns EmptyImage
        val missingOutcome = ImageProcessor.prepareForAnalysis(
            context,
            Uri.fromFile(File(context.cacheDir, "does_not_exist.jpg"))
        )
        assertTrue(missingOutcome is ServiceOutcome.Failure)
        assertEquals(VisionError.EmptyImage, (missingOutcome as ServiceOutcome.Failure).error)
    }
}
