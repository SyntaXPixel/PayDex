# Privacy Policy — PayDex

**Last updated:** December 25, 2026

PayDex (`com.rheon.paydex`) is a personal offline-first UPI expense tracker and bill-splitting Android app. Your privacy is central to how PayDex works: **there is no PayDex backend server, no analytics tracking, no ads, and no data selling.**

## 1. Data Stored Locally on Your Device
By default, all data you create in PayDex stays strictly inside the app's private local storage on your Android phone:
- Transactions, notes, categories, split shares, contacts, and groups
- Profile details (display name, optional UPI ID, optional profile photo)
- Optional receipt photos, voice notes, and pinned location names/coordinates
- App preferences and optional offline account profiles (PINs are stored only as salted SHA-256 hashes)

## 2. Optional Google Drive Backup (`drive.appdata`)
If you choose to tap **Connect Drive** inside **Settings -> Google Drive**, PayDex requests **only one** Google OAuth permission:

- `https://www.googleapis.com/auth/drive.appdata`

This scope grants access **exclusively** to PayDex's hidden application data folder inside **your own** Google Drive. It **cannot** view, edit, or delete any of your regular Google Drive files or folders.

PayDex uses this permission solely to:
- Upload your backup snapshot (`paydex_backup.json`) to your own Drive `appDataFolder`
- Download and restore your own `paydex_backup.json` when you choose **Restore**

We do not receive, store, or have access to your Google Drive data on any external server.

## 3. Android Device Permissions (All Optional)
- **Camera** — Used only to scan UPI QR codes and capture receipt or profile photos you choose to take.
- **Microphone** — Used only when you record a voice note or tap the note transcription button.
- **Contacts (`READ_CONTACTS`)** — Read-only lookup used strictly on-device to match saved phonebook names for phone-number UPI QR codes (for example, `9876543210@ybl`) and to read a contact you explicitly pick. Contacts are never uploaded to any server.
- **Location** — Used only on-device to attach a place name and map pin to an expense when you save or pick a location. Map tiles are fetched from OpenStreetMap without sending your identity.

## 4. Data Sharing & Third-Party Services
PayDex does **not** sell, rent, or share your personal data with third parties or advertisers. Network requests occur only when you:
- Connect or sync your own Google Drive backup via Google's official APIs
- Open an external UPI app or external map app (triggered explicitly by your tap)
- Load public map tiles from OpenStreetMap inside the location picker/viewer

## 5. Deleting Your Data & Revoking Access
- **Inside PayDex:** Use **Settings -> Clear Data** to permanently delete local records, or **Settings -> Google Drive -> Disconnect** to unlink Drive backup.
- **Inside Google Account:** Revoke PayDex's Drive permission anytime at https://myaccount.google.com/permissions.
- **Inside Google Drive:** Delete PayDex's hidden app data anytime under **Drive Settings -> Manage apps -> PayDex -> Options -> Delete hidden app data**.

## 6. Contact
For questions about this privacy policy or PayDex, please open an issue at:
https://github.com/SyntaXPixel/PayDex/issues
