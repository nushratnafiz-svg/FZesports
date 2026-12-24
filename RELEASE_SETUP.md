# FZ Esports (`fzespots.apk`) — GitHub Build & Auto-Update Guide

## 1. Where to Find `fzespots.apk`
- **In this project root:** `fzespots.apk`
- **In the AI Studio artifacts folder:** `.aistudio/artifacts/brain/c3fc91f0-17e2-44a1-9af3-bb3d2b9692b9/fzespots.apk`
- **After pushing to GitHub:**
  - **Actions tab →** `Build & Release fzespots.apk` → **Artifacts → `fzespots-apk`**
  - **Releases tab →** `https://github.com/<OWNER>/<REPO>/releases/latest/download/fzespots.apk`

## 2. How Automatic In-App Updates Work
Every push to `main` (or a `v*` tag) runs `.github/workflows/build-apk.yml`, which:
1. Restores the exact same signing key from `debug.keystore.base64` so players can update **in-place** without uninstalling.
2. Builds `fzespots.apk` and computes its `sha256` checksum and byte size.
3. Generates `version.json` with `versionCode`, `versionName`, `downloadUrl`, and `sha256`.
4. Uploads `fzespots.apk` + `version.json` to the **latest GitHub Release** and Actions Artifacts.

### One-Time Admin Setup Inside the App
1. Open the app as Super Admin → **Admin Panel → Version Control**.
2. Paste your GitHub repository URL into **GitHub Repo / version.json Feed URL** (e.g. `https://github.com/<OWNER>/<REPO>` or `https://raw.githubusercontent.com/<OWNER>/<REPO>/main/version.json`).
3. Tap **Fill APK URL** and **Test Feed Now** to verify.
4. Tap **Publish Live Update**.

From that point forward, players automatically check for updates on launch (or manually via **Profile → Settings → Check for Updates**), download `fzespots.apk` inside the app with a live progress bar, verify its SHA-256 checksum, and install it directly.

## 3. Publishing a New Version
To trigger an update prompt on all installed phones:
1. Increment `versionCode` (e.g. `1` → `2`) and `versionName` (e.g. `"1.0"` → `"1.1"`) in `app/build.gradle.kts`.
2. Push to `main` (or tag `v1.1`). GitHub Actions automatically publishes the new `fzespots.apk` and `version.json`.
3. Optionally enable **Mandatory Blocking Update** in **Admin Panel → Version Control** if you want to require the new version.

> **Note for Google Play:** `REQUEST_INSTALL_PACKAGES` in `AndroidManifest.xml` is only needed for direct GitHub APK self-updates (`fzespots.apk`). Remove that permission if you later publish to Google Play Store.
