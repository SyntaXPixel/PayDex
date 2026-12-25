# Google Drive Backup Setup (Free, No Play Store Needed)

PayDex uses Google Drive's private **`appDataFolder`** to back up your data into a single hidden file (`paydex_backup.json`). It costs **Rs 0** (no billing card required) and works for sideloaded APKs shared directly with friends.

## How Your Data Is Stored
- **Single hidden file**: `paydex_backup.json` inside Google Drive's `appDataFolder`.
- **Private & invisible**: Does not appear in your normal Drive folders and can only be read or written by PayDex.
- **Zero server cost**: Data lives directly inside each user's own Google Drive quota.

---

## 5-Step Google Cloud Console Setup

### Step 1: Create a Free Project
1. Open [Google Cloud Console](https://console.cloud.google.com/).
2. Click the project selector at the top -> **New Project**.
3. Name it `PayDex` and click **Create** (no billing account is required).

### Step 2: Enable the Google Drive API
1. In your new project, go to **APIs & Services** -> **Library**.
2. Search for **Google Drive API**.
3. Click **Enable**.

### Step 3: Configure Google Auth Platform (Branding, Scope & Publishing)
1. Go to **Google Auth platform** -> **Overview** -> **Get started** (or **APIs & Services** -> **OAuth consent screen**).
2. Enter:
   - **App name**: `PayDex`
   - **User support email**: your Gmail address
   - **Audience**: **External**
   - **Developer contact email**: your Gmail address
3. Under **Branding**, fill in:
   - **Application home page**: `https://github.com/SyntaXPixel/PayDex`
   - **Application privacy policy link**: `https://github.com/SyntaXPixel/PayDex/blob/main/PRIVACY.md`
   - **Authorized domains**: `github.com`
   - *(Leave **App logo** empty to avoid review.)*
   - Click **Save**.
4. Under **Data Access** / **Scopes**, add ONLY this single non-sensitive scope:
   ```
   https://www.googleapis.com/auth/drive.appdata
   ```
   *(Do NOT add `drive` or `drive.readonly`.)*
5. Under **Audience**, click **Publish app** -> **Confirm** so publishing status switches to **In production**.
   - Because `drive.appdata` is a **non-sensitive** scope, friends can install your APK and sign in with their own Gmail directly — **no Test users email list needed** (first-time users simply tap through the one-time *"Google hasn't verified this app"* prompt).

### Step 4: Create an Android OAuth 2.0 Client ID
1. Go to **APIs & Services** -> **Credentials** -> **Create Credentials** -> **OAuth client ID**.
2. Select **Application type**: **Android**.
3. Enter these exact values for the default PayDex `debug.keystore`:
   - **Package name**: `com.rheon.paydex`
   - **SHA-1 certificate fingerprint**:
     ```
     E3:E1:22:23:4E:27:1B:86:B1:DE:6C:C8:80:F9:B0:1C:B3:8E:14:91
     ```
   - *(Reference SHA-256 fingerprint)*:
     ```
     98:70:BE:88:04:39:C0:EC:BD:BE:67:93:35:C4:80:C8:F3:21:5B:5E:A1:A6:1C:CD:BF:9D:4C:6B:48:95:D2:6F
     ```
4. Click **Create**. You do **not** need to paste the client ID anywhere in the app code — Android Play Services matches automatically using package name + SHA-1.

### Step 5: Connect in PayDex
1. Open PayDex -> **Settings** -> **Google Drive**.
2. Tap **Connect Drive** and pick a Gmail account listed under **Test users**.
3. Grant the hidden app-folder permission once.
4. PayDex immediately uploads `paydex_backup.json` and keeps it updated quietly when **Auto-backup** is enabled.

---

## Important Note for Sharing With Friends
- Every APK you share must be signed with the **same keystore** whose SHA-1 is registered in Step 4 (either the same `debug.keystore` or a shared release keystore).
- If you later create a release keystore, add a second **Android OAuth client ID** with the same package name (`com.rheon.paydex`) and that release keystore's SHA-1:
  ```bash
  keytool -list -v -keystore path/to/release.keystore -alias your_alias
  ```
- **Upgrading from an older build**: Changing `applicationId` from `com.aistudio.paydex.vbrntb` to `com.rheon.paydex` installs as a new app. Export a backup JSON from the old app and import it in the new one (or restore via local backup JSON).

---

## Troubleshooting
- **Error mentioning `DEVELOPER_ERROR` (code 10) or `API_NOT_CONNECTED` (code 16)**:
  - Confirm **Google Drive API** is enabled in the project.
  - Double-check the package name is exactly `com.rheon.paydex`.
  - Verify the installed APK's signing SHA-1 matches your Android OAuth Client ID.
- **"Access blocked: app has not completed Google verification"**:
  - Make sure the Gmail account you selected is added under **Test users** in the OAuth consent screen.
- **No backup found on restore**:
  - Run **Back up now** on the original device first using the same Gmail account.
