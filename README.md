# TwinSpace — Android App Cloner

TwinSpace lets you run **2 separate instances of apps on one Android device** using Android's official **Isolated Work Profile (Twin Profile)** and **Multi-Profile WebView Sandboxes**.

## Build APK via GitHub Actions

Once you push this repository to GitHub:

1. Open your repository on GitHub and go to the **Actions** tab.
2. Select **Build TwinSpace Android APK & AAB** (it runs automatically on every push to `main` or `master`, or you can click **Run workflow**).
3. Download **`TwinSpace-debug-apk`** or **`TwinSpace-release-apk`** from the **Artifacts** section at the bottom of the workflow run.

### Optional: Custom Release Signing (For Play Store)

By default, the workflow generates a temporary signing key for Release builds so builds never fail. To sign with your own upload key, add these Repository Secrets under **Settings → Secrets and variables → Actions**:

- `KEYSTORE_BASE64`: Base64-encoded `.jks` keystore (`base64 -w 0 my-upload-key.jks`)
- `STORE_PASSWORD`: Keystore password
- `KEY_PASSWORD`: Key password (alias must be `upload`)

## Build Locally

```bash
base64 -d debug.keystore.base64 > debug.keystore
chmod +x gradlew
./gradlew :app:assembleDebug
```

The APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.
