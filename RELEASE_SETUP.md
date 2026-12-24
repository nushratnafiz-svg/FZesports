# FZ Esports (`fzesports.apk`) — Build & Auto-Update Guide

## 1. Where to Get `fzesports.apk`
- **In this project root:** `fzesports.apk`
- **In the AI Studio artifacts folder:** `.aistudio/artifacts/brain/c3fc91f0-17e2-44a1-9af3-bb3d2b9692b9/fzesports.apk`
- **On GitHub (`nushratnafiz-svg/FZesports`):**
  1. Open the **Actions** tab → **`Build & Release fzesports.apk`**.
  2. Click the latest green run (or click **Run workflow** if none started yet).
  3. Scroll to **Artifacts → `fzesports-apk`** to download it — or open **Releases** on the right sidebar (`https://github.com/nushratnafiz-svg/FZesports/releases/latest/download/fzesports.apk`).

> **Note:** On Android, installable app files must end in **`.apk`** (so the file is named `fzesports.apk`).

## 2. How Automatic In-App Updates Work
Every push to `main` (or a `v*` tag) runs `.github/workflows/build-apk.yml`, which:
1. Restores the exact same signing key from `debug.keystore.base64` so players can update **in-place** without uninstalling.
2. Builds `fzesports.apk` and computes its `sha256` checksum and byte size.
3. Generates `version.json` with `versionCode`, `versionName`, `downloadUrl`, and `sha256`.
4. Uploads `fzesports.apk` + `version.json` to the **latest GitHub Release** and Actions Artifacts.

### One-Time Admin Setup Inside the App
1. Make sure your GitHub repo (or a dedicated releases repo) is **Public** so players can download updates without logging into GitHub.
2. Open the app as Super Admin → **Admin Panel → Version Control**.
3. Paste `https://github.com/nushratnafiz-svg/FZesports` into **GitHub Repo / version.json Feed URL**.
4. Tap **Fill APK URL** and **Test Feed Now** to verify.
5. Tap **Publish Live Update**.

Players will automatically check for updates on launch (or via **Profile → Settings → Check for Updates**), download `fzesports.apk` with live progress, verify its SHA-256 checksum, and install it directly.

## 3. Publishing a New Version
1. Increment `versionCode` (e.g. `1` → `2`) and `versionName` (e.g. `"1.0"` → `"1.1"`) in `app/build.gradle.kts`.
2. Push to `main` (or tag `v1.1`). GitHub Actions publishes the new `fzesports.apk` and `version.json` automatically.
3. Optionally enable **Mandatory Blocking Update** in **Admin Panel → Version Control**.

> **Note for Google Play:** `REQUEST_INSTALL_PACKAGES` in `AndroidManifest.xml` is only needed for direct GitHub APK self-updates (`fzesports.apk`). Remove that permission if you later publish to Google Play Store.
