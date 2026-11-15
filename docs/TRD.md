# Technical Requirements Document (TRD)

## Stack
- **Language:** Kotlin 2.0+
- **UI:** Jetpack Compose (Material 3)
- **Persistence:** Room Database (KSP)
- **Architecture:** MVVM + Repository Pattern
- **Concurrency:** Kotlin Coroutines & Flow
- **Background:** WorkManager (future) & Foreground Services
- **Camera:** CameraX API

## Critical Components
- `AlarmService`: Foreground service for playback and full-screen intent.
- `AlarmRepository`: Single source of truth for all alarm data.
- `FaceAnalyzer/LivenessChecker`: Core verification logic modules.
