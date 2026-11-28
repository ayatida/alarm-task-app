# Alarm Task
Alarm app where the alarm stops only after the camera confirms your task. Kotlin, Jetpack Compose, Room, CameraX, ML Kit, WorkManager.
- Task example: pick a photo or video when creating the alarm (stored privately as 1 to 3 small images).
- Alarm screen: AI task check through your own backend (optional), otherwise an on-device smile / head-turn check.
- Contact: email sent automatically through the backend, or an SMS-ready notification for phone numbers.
- Debug APK: GitHub Actions "Build APK". Signed release: push a `v*` tag (see RELEASE.md). Backend: see backend/README.md.
