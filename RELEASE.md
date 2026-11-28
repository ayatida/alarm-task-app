# Release guide – Alarm Task

## 1. One-time: create your signing key (keep it safe!)
Install a JDK (e.g. `winget install EclipseAdoptium.Temurin.17.JDK`), then in Git Bash:

    keytool -genkeypair -v -keystore release.jks -alias alarmtask -keyalg RSA -keysize 2048 -validity 10000
    base64 -w0 release.jks > release.jks.b64

Back up `release.jks` and its passwords somewhere private (NOT in git; `.gitignore` already blocks it).
If you lose the key you cannot update the app the same way. Prefer Play App Signing when Play Console offers it.

## 2. GitHub secrets (Repo > Settings > Secrets and variables > Actions)
- `KEYSTORE_BASE64` = contents of `release.jks.b64`
- `KEYSTORE_PASSWORD`, `KEY_ALIAS` (alarmtask), `KEY_PASSWORD`

## 3. Build a release
    git tag v0.3.0
    git push origin v0.3.0
The "Release" workflow runs the unit tests, builds a signed **.aab** (for Play) and **.apk**, and uploads them together with `mapping.txt`
(keep mapping.txt: it decodes crash reports). `versionCode` = the workflow run number, `versionName` = the tag.

## 4. Before you upload – test on real phones (at least 2 brands)
- [ ] Alarm rings on time with the screen locked, app swiped away, and after a reboot
- [ ] Once / Daily / Weekly alarms re-arm correctly; deleting and disabling work
- [ ] Task screen: camera permission flow, smile / head-turn check, emergency dismiss, back button blocked
- [ ] Dark and light mode; Android 14+ "full-screen alert" and "alarms & reminders" permission banners
- [ ] Battery saver ON and (Xiaomi/Oppo/Vivo/Samsung) strict battery settings: does the alarm still ring?

## 5. Google Play Console
- Host `PRIVACY_POLICY.md` as a web page, put its URL in Play Console, and set `PRIVACY_POLICY_URL` in `Constants.kt`.
- The app targets Android 16 (API 36), which Play requires for new apps and updates since 31 Aug 2026.
- Declarations Play will ask for: exact alarms (alarm-clock app), full-screen intent (alarms), foreground service type "media playback" (ringing), camera permission, Data safety (camera is processed on device, nothing collected or shared). Check the current policy wording in Play Console while filling the forms.
- Personal accounts created after 13 Nov 2023: run a **closed test with at least 12 opted-in testers for 14 continuous days**, then apply for production access.
- Needed assets: 512×512 icon, 1024×500 feature graphic, 2+ phone screenshots, short and full description, content rating questionnaire.

## 5b. Backend (AI check + contact email)
Deploy `backend/` first (see backend/README.md) and set the `VERIFY_API_URL` variable and `APP_TOKEN` secret in GitHub.
Without them the app still works: it uses the on-device smile / head-turn check and no email is sent.
Play Console: in Data safety, declare that photos/videos are shared with a service provider only when the user turns on the AI check,
and that email addresses of contacts are processed to send the message the user asked for.

## 6. Known limits (be honest in the store listing)
- The basic check only shows a live person at the camera (smile / turn head). The AI check judges a few frames against the task and your example,
  so it can be wrong or be fooled. It does **not** prove that someone swallowed a medicine. Do not market it as medical or health verification.
- AI checks cost money per request and need internet; the app falls back to the basic check when the AI is unavailable.
- Phone-only contacts need one tap to send the SMS (Google Play does not allow silent SMS sending for normal apps).
- Some phone brands kill background apps; alarms can be late there. Ask users to allow the app in battery settings.
