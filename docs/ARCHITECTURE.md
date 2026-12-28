# SEE Architecture Documentation

## Layer Overview

SEE follows a clean, modular layered architecture inside `com.karthik.see`:

```text
com.karthik.see
├── ui/
│   ├── theme/          # AMOLED Dark & Light Material 3 themes, typography, shapes
│   ├── components/     # SeeLogo (Canvas), SeeCard, VisionErrorBanner, EmptyStateCard
│   ├── navigation/     # SeeRoutes, BottomNavTab
│   └── screens/
│       ├── home/       # HomeScreen
│       ├── discover/   # DiscoverScreen (10 categories)
│       ├── camera/     # CameraScreen (CameraX Preview + ImageCapture)
│       ├── analysis/   # AnalysisScreen & AnalysisViewModel (OCR, AI, Ask SEE)
│       ├── history/    # HistoryScreen (search, filter, delete)
│       └── settings/   # SettingsScreen (theme, language, AI config, privacy)
├── domain/
│   ├── model/          # AnalysisCategory, AppSettings, VisionModels, VisionError
│   └── service/        # VisionAnalysisService, TextRecognitionService, ServiceOutcome
├── ai/
│   ├── VisionPromptBuilder.kt
│   └── OpenAiCompatibleVisionService.kt
├── ocr/
│   └── MlKitTextRecognitionService.kt
├── data/
│   ├── local/          # SeeDatabase, AnalysisEntity, AnalysisDao
│   └── repository/     # HistoryRepository, SettingsRepository
└── util/
    ├── ImageProcessor.kt
    └── LocaleHelper.kt
```

## Key Design Decisions

1. **No Fake AI Fallbacks:** `OpenAiCompatibleVisionService` returns `VisionError.AiUnavailable` if no HTTPS endpoint is configured. On-device ML Kit OCR remains independently usable.
2. **Memory-Safe Image Pipeline:** `ImageProcessor.prepareForAnalysis` performs a two-pass `BitmapFactory` decode (`inJustDecodeBounds` -> `inSampleSize`), applies EXIF rotation, and scales down to max 1280px JPEG before remote upload, while keeping the original file in app-private storage.
3. **Lifecycle-Safe CameraX:** `CameraScreen` binds `Preview` and `ImageCapture` to the Compose `LifecycleOwner` and explicitly calls `unbindAll()` on dispose.
4. **Private Persistence:** Room database (`see_private_history.db`) stores analysis metadata, summary, OCR text, and serialized `ChatMessage` lists. `allowBackup` is disabled and `data_extraction_rules.xml` excludes all app domains from cloud backup.
