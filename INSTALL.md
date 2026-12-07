# Installing IPO Pulse on Android

Choose whichever installation path is easiest for you:

## Option 1: Direct APK Download from AI Studio (Fastest)
1. Open the **Settings / Export** menu in Google AI Studio.
2. Select **Generate APK** (for direct phone installation) or **Generate AAB** (for Google Play upload).
3. Transfer the `.apk` file to your Android phone and tap it to install (allow **Install unknown apps** for your browser or file manager if prompted).

## Option 2: Automated GitHub Actions APK Builds
This project includes `.github/workflows/build-install-apk.yml`, which automatically runs tests and builds an installable `IPO-Pulse-debug.apk` on every push to `main` or manual workflow run.

1. Push this repository to GitHub from AI Studio.
2. Open your repository's **Actions** tab → **Build & Package Installable APK**.
3. Open the latest completed run and download the **IPO-Pulse-debug-apk** artifact, unzip it, and install `IPO-Pulse-debug.apk` on your Android device.

### Optional Signed Release Builds (`v*` Tags)
To publish signed release APKs and Play Store AABs on tagged releases (e.g. `git tag v1.0.0 && git push --tags`), add these repository secrets in GitHub (**Settings → Secrets and variables → Actions**):
- `KEYSTORE_BASE64`: Base64-encoded contents of your upload keystore (`.jks`, key alias `upload`)
- `STORE_PASSWORD`: Keystore password
- `KEY_PASSWORD`: Upload key password

## Option 3: Local Build via Android Studio or USB (ADB)
1. Export the project ZIP or clone from GitHub and open it in **Android Studio**.
2. Connect an Android phone with **USB Debugging** enabled (or start an emulator).
3. Click **Run ▶** in Android Studio, or build and install via terminal:
   ```bash
   base64 -d debug.keystore.base64 > debug.keystore
   ./gradlew :app:assembleDebug
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
