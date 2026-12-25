# PayDex

Offline-first Android expense tracker, QR payment launcher, and bill-splitting app built with **Jetpack Compose**, **Room**, **CameraX**, **ZXing**, and optional private **Google Drive (`appDataFolder`)** backup.

- **Package ID:** `com.rheon.paydex`
- **Min SDK:** 24 (Android 7.0) | **Target / Compile SDK:** 36
- **Privacy Policy:** [PRIVACY.md](PRIVACY.md)
- **Google Drive Backup Setup:** [GOOGLE_DRIVE_SETUP.md](GOOGLE_DRIVE_SETUP.md)

## Features
- **Fast Bento Dashboard & Analytics** — Owed, Owe, Due, Paid, Last expense, compact rupee spend donut (`₹500`, `₹1K`, `₹1.5K`), and a full **Analytics** screen (`7D` / `30D` / `All` filters, KPI cards, donut chart, bar chart, method split, top payees).
- **Offline QR Scanning & UPI Hand-off** — CameraX + ZXing offline QR decoding, auto-learning payee names per UPI ID, optional on-device phonebook name matching for phone-number UPI IDs, and real installed UPI app discovery with real launcher icons.
- **4-Mode Bill Splitting** — Equal, Amounts (`123`), Shares (`- 1 +` steppers), and Percentages (`%`) with instant auto-rebalance and icon-only reminders.
- **Rich Expense Context** — Voice notes with smooth playback slider, on-device voice-to-text note transcription, Camera/Gallery receipt photos, and a lightweight dark-themed OpenStreetMap picker & interactive viewer (pinch-to-zoom, cached tiles, zero Maps SDK bloat).
- **Offline Accounts & Private Cloud Backup** — Slide-by-slide Setup onboarding, optional local multi-account profiles with salted SHA-256 PINs, JSON export/import, and optional private backup to each user's own hidden Google Drive `appDataFolder`.
- **Pure Black & Outline Mode** — True `#000000` AMOLED mode with an optional minimal colored outline toggle.

## Tech Stack
- Kotlin, Jetpack Compose, Material 3
- Room v4 (local SQLite)
- CameraX + ZXing (`3.5.3`)
- Coil (images & avatars)
- OkHttp + Google Play Services Auth (`drive.appdata` REST v3)
- Robolectric + JUnit unit tests

## Build & Run Locally
```bash
git clone https://github.com/SyntaXPixel/PayDex.git
cd PayDex
./gradlew testDebugUnitTest assembleDebug
```
The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

For enabling optional Google Drive backup with friends (zero server cost, no Play Store required), see [GOOGLE_DRIVE_SETUP.md](GOOGLE_DRIVE_SETUP.md).
