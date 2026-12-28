# SEE — AI Vision Assistant

**Tagline:** *See the world. Understand everything.*  
**Developer:** KARTHIK  
**Minimum SDK:** Android 10 (API 29)  
**Target SDK:** Android 15 (API 35)

---

## Overview

**SEE** is an Android visual intelligence application built with Kotlin, Jetpack Compose, Material 3, CameraX, Room, and ML Kit. It lets users point their camera at objects, electronics, plants, documents, or scenes—or upload images via the Android Photo Picker—to identify them, extract text on-device, and ask follow-up questions.

## Key Features

- **AMOLED-Friendly Design System:** Deep charcoal dark theme (`#07090D`), electric blue (`#2E7DFF`) and subtle violet (`#8A6CFF`) accents, custom geometric eye logo, and full Light / System theme support.
- **Live CameraX System:** Supports rear/front camera switching, torch toggle, lifecycle-aware preview, and two explicit modes: *Capture & Analyse* and *Live Preview*. No hidden or background camera capture.
- **Android Photo Picker Upload:** EXIF-aware decoding, memory-safe downsampling, dimension optimization (max 1280px), and graceful handling of corrupt, empty, or unsupported images.
- **On-Device Text Intelligence (ML Kit):** Extracts, copies, selects, and shares printed Latin-script text completely offline—no API key required. Optional translation to Malayalam via configured AI service.
- **AI Vision Engine (`VisionAnalysisService`):** Modular, HTTPS-only architecture supporting a Backend Proxy (recommended) or an OpenAI-compatible Vision API.
- **Ask SEE Conversational Q&A:** Context-aware follow-up questions attached to the analyzed image, with retry, copy, clear conversation, and persistent storage.
- **Tech Detective & Nature Discovery:** Specialized prompts and responsible safety/accuracy notices (no fabricated electrical ratings or species claims; expert verification warnings for hazardous flora/fauna).
- **Private Persistent History (Room):** Searchable, category-filterable local history with individual delete and clear-all confirmation.
- **Bilingual Localization:** Full English (`en`) and Malayalam (`ml`) UI resources and runtime language switching.

---

## Privacy & Security

- **Minimal Permissions:** Requests only `CAMERA`, `INTERNET`, and `ACCESS_NETWORK_STATE`. Never requests contacts, SMS, call logs, or location.
- **No Embedded Secrets:** API keys are never hardcoded in the APK or persisted in plain preferences. Session tokens are held in memory only.
- **HTTPS-Only:** Cleartext HTTP traffic is disabled via `network_security_config.xml` and enforced in `OpenAiCompatibleVisionService`.
- **Private Storage:** Captured/copied images and Room history are stored strictly in app-private storage (`allowBackup="false"`).
- **Explicit Consent:** Images are only uploaded when the user explicitly triggers AI analysis or Ask SEE.

---

## Configuring the AI Vision Provider

SEE works out-of-the-box for **On-Device Text Recognition (ML Kit)** without any API key. To enable **AI Vision Analysis, Ask SEE, and Translation**:

### Option 1: Backend Proxy (Recommended for Production)
Deploy a lightweight HTTPS proxy (e.g., Cloud Run, Cloudflare Workers, or FastAPI/Express) that holds your Vision API key server-side and forwards requests to OpenAI / Gemini / compatible vision endpoints.

1. Open **Settings → AI Vision Provider** in SEE.
2. Select **Backend Proxy (Recommended)**.
3. Enter your HTTPS endpoint URL (e.g. `https://your-see-proxy.example.com/v1/chat/completions`).
4. Enter the model name (e.g. `gpt-4o-mini`).
5. Tap **Save Configuration**.

### Option 2: Direct OpenAI-Compatible HTTPS API (Development / Session Use)
1. Open **Settings → AI Vision Provider**.
2. Select **OpenAI-Compatible HTTPS API**.
3. Enter an HTTPS `/v1/chat/completions` URL and a session API token.
4. Tap **Save Configuration**.

---

## Build & Test Instructions

### Prerequisites
- JDK 17+ (tested on OpenJDK 21)
- Android SDK 35

### Build Debug APK
```bash
./gradlew assembleDebug
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`

### Run Unit & Integration Tests
```bash
./gradlew testDebugUnitTest
```

### Open in Android Studio
Open the `SEE` root directory in Android Studio (Ladybug or newer) and sync Gradle.

---

*Designed and developed by KARTHIK.*
