package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class RemoteReleaseInfo(
    val versionCode: Long,
    val versionName: String,
    val apkFile: String = "fzesports.apk",
    val downloadUrl: String = "",
    val sha256: String = "",
    val forceUpdate: Boolean = false,
    val notesBn: String = "",
    val notesEn: String = "",
    val sizeBytes: Long = 0L,
    val publishedAt: String = "",
    val sourceLabel: String = "GitHub Release"
)

sealed class ApkDownloadState {
    data object Idle : ApkDownloadState()
    data class Downloading(
        val progressPercent: Int,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : ApkDownloadState()
    data object Verifying : ApkDownloadState()
    data class ReadyToInstall(val file: File) : ApkDownloadState()
    data class PermissionRequired(val file: File) : ApkDownloadState()
    data class Error(val message: String) : ApkDownloadState()
}

/**
 * Self-contained automatic update engine for GitHub Releases and static `version.json` feeds.
 * Zero extra network libraries required — uses HttpURLConnection with redirect support,
 * SHA-256 verification, APK magic-byte check, and scoped FileProvider installation.
 */
object AppUpdateManager {
    private const val UPDATES_DIR = "updates"
    private const val DEFAULT_APK_NAME = "fzesports.apk"
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 30_000
    private const val MAX_REDIRECTS = 6

    fun normalizeFeedUrl(raw: String): String {
        val clean = raw.trim().removeSuffix("/")
        if (clean.isBlank()) return ""
        if (!clean.startsWith("https://") && !clean.startsWith("http://")) return clean

        // Convert plain GitHub repo URL -> GitHub Releases latest API URL
        val repoRegex = Regex("^https://github\\.com/([A-Za-z0-9_.-]+)/([A-Za-z0-9_.-]+)$")
        val match = repoRegex.matchEntire(clean)
        if (match != null) {
            val owner = match.groupValues[1]
            val repo = match.groupValues[2].removeSuffix(".git")
            return "https://api.github.com/repos/$owner/$repo/releases/latest"
        }

        // Convert GitHub web blob URL -> raw URL
        if (clean.startsWith("https://github.com/") && clean.contains("/blob/")) {
            return clean
                .replace("https://github.com/", "https://raw.githubusercontent.com/")
                .replace("/blob/", "/")
        }
        return clean
    }

    suspend fun fetchLatestRelease(rawFeedUrl: String): Result<RemoteReleaseInfo> =
        withContext(Dispatchers.IO) {
            val url = normalizeFeedUrl(rawFeedUrl)
            if (url.isBlank() || (!url.startsWith("https://") && !url.startsWith("http://"))) {
                return@withContext Result.failure(IllegalArgumentException("Invalid update feed URL"))
            }
            try {
                val body = fetchTextWithRedirects(url)
                val json = JSONObject(body)
                val parsed = if (json.has("assets") && json.has("tag_name")) {
                    parseGitHubRelease(json)
                } else {
                    parseVersionManifest(json)
                }
                Result.success(parsed)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun parseVersionManifest(json: JSONObject): RemoteReleaseInfo {
        val versionCode = json.optLong("versionCode", 1L).coerceAtLeast(1L)
        val versionName = json.optString("versionName", versionCode.toString()).ifBlank { versionCode.toString() }
        val apkFile = sanitizeApkName(json.optString("apkFile", DEFAULT_APK_NAME))
        return RemoteReleaseInfo(
            versionCode = versionCode,
            versionName = versionName,
            apkFile = apkFile,
            downloadUrl = json.optString("downloadUrl", "").trim(),
            sha256 = json.optString("sha256", "").trim().lowercase(Locale.US),
            forceUpdate = json.optBoolean("forceUpdate", false),
            notesBn = json.optString("releaseNotesBn", json.optString("notesBn", "")).trim(),
            notesEn = json.optString("releaseNotesEn", json.optString("notesEn", "")).trim(),
            sizeBytes = json.optLong("sizeBytes", 0L).coerceAtLeast(0L),
            publishedAt = json.optString("updatedAt", json.optString("publishedAt", "")).trim(),
            sourceLabel = "version.json"
        )
    }

    private fun parseGitHubRelease(json: JSONObject): RemoteReleaseInfo {
        val tagName = json.optString("tag_name", "").trim()
        val bodyText = json.optString("body", "").trim()
        val assets = json.optJSONArray("assets")
        var apkUrl = ""
        var apkName = DEFAULT_APK_NAME
        var apkSize = 0L
        var digestSha = ""
        var manifestAssetUrl = ""

        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "")
                val lower = name.lowercase(Locale.US)
                val downloadUrl = asset.optString("browser_download_url", "").trim()
                if (lower == "version.json" && downloadUrl.isNotBlank()) {
                    manifestAssetUrl = downloadUrl
                }
                if (lower == DEFAULT_APK_NAME || (apkUrl.isBlank() && lower.endsWith(".apk"))) {
                    apkName = sanitizeApkName(name)
                    apkUrl = downloadUrl
                    apkSize = asset.optLong("size", 0L).coerceAtLeast(0L)
                    val digest = asset.optString("digest", "")
                    if (digest.startsWith("sha256:", ignoreCase = true)) {
                        digestSha = digest.substringAfter(":").trim().lowercase(Locale.US)
                    }
                }
            }
        }

        // Prefer the attached version.json manifest so tags like "latest" still report exact versionCode/versionName
        if (manifestAssetUrl.isNotBlank()) {
            runCatching {
                val manifestJson = JSONObject(fetchTextWithRedirects(manifestAssetUrl))
                val m = parseVersionManifest(manifestJson)
                return m.copy(
                    apkFile = m.apkFile.ifBlank { apkName },
                    downloadUrl = m.downloadUrl.ifBlank { apkUrl },
                    sha256 = m.sha256.ifBlank { digestSha },
                    sizeBytes = if (m.sizeBytes > 0L) m.sizeBytes else apkSize,
                    publishedAt = m.publishedAt.ifBlank { json.optString("published_at", "").trim() },
                    sourceLabel = "GitHub Release"
                )
            }
        }

        // Parse optional embedded versionCode marker from release body (e.g., "versionCode: 2")
        val bodyCode = Regex("versionCode\\s*[:=]\\s*(\\d+)", RegexOption.IGNORE_CASE)
            .find(bodyText)?.groupValues?.getOrNull(1)?.toLongOrNull()
        val tagCode = Regex("(\\d+)").findAll(tagName).toList().let { matches ->
            // Support tags like v1.2-b5 or build-5
            val buildMatch = Regex("(?:b|build|code)[-_]?(\\d+)", RegexOption.IGNORE_CASE)
                .find(tagName)?.groupValues?.getOrNull(1)?.toLongOrNull()
            buildMatch ?: matches.lastOrNull()?.groupValues?.getOrNull(1)?.toLongOrNull()
        }
        val cleanVerName = tagName.removePrefix("v").removePrefix("V").ifBlank { "1.0" }
        val force = bodyText.contains("[force]", ignoreCase = true) ||
            bodyText.contains("forceUpdate: true", ignoreCase = true)

        // Extract optional SHA-256 line from release body if GitHub digest wasn't populated
        val bodySha = Regex("sha256\\s*[:=]\\s*([0-9a-fA-F]{64})", RegexOption.IGNORE_CASE)
            .find(bodyText)?.groupValues?.getOrNull(1)?.lowercase(Locale.US).orEmpty()

        return RemoteReleaseInfo(
            versionCode = (bodyCode ?: tagCode ?: 1L).coerceAtLeast(1L),
            versionName = cleanVerName,
            apkFile = apkName,
            downloadUrl = apkUrl,
            sha256 = digestSha.ifBlank { bodySha },
            forceUpdate = force,
            notesBn = bodyText.take(380),
            notesEn = bodyText.take(380),
            sizeBytes = apkSize,
            publishedAt = json.optString("published_at", "").trim(),
            sourceLabel = "GitHub Release"
        )
    }

    fun downloadApk(
        context: Context,
        url: String,
        expectedSha256: String = "",
        fileName: String = DEFAULT_APK_NAME
    ): Flow<ApkDownloadState> = flow {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank() || (!cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://"))) {
            emit(ApkDownloadState.Error("Invalid APK download URL."))
            return@flow
        }

        val updatesDir = File(context.cacheDir, UPDATES_DIR).apply { mkdirs() }
        val safeName = sanitizeApkName(fileName)
        val tmpFile = File(updatesDir, "$safeName.tmp")
        val targetFile = File(updatesDir, safeName)
        if (tmpFile.exists()) tmpFile.delete()

        var connection: HttpURLConnection? = null
        try {
            emit(ApkDownloadState.Downloading(0, 0L, 0L))
            connection = openConnectionWithRedirects(cleanUrl, accept = "application/vnd.android.package-archive,application/octet-stream,*/*")
            val statusCode = connection.responseCode
            if (statusCode !in 200..299) {
                emit(ApkDownloadState.Error("Server returned HTTP $statusCode"))
                return@flow
            }
            val totalBytes = connection.contentLengthLong.coerceAtLeast(0L)
            val digest = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L
            var lastEmittedPct = -1

            BufferedInputStream(connection.inputStream).use { input ->
                FileOutputStream(tmpFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        downloaded += read
                        val pct = if (totalBytes > 0L) {
                            ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 99)
                        } else {
                            ((downloaded / (512L * 1024L)) % 95).toInt()
                        }
                        if (pct != lastEmittedPct) {
                            lastEmittedPct = pct
                            emit(ApkDownloadState.Downloading(pct, downloaded, totalBytes))
                        }
                    }
                    output.flush()
                }
            }

            emit(ApkDownloadState.Verifying)
            if (downloaded < 100_000L || !isValidApkHeader(tmpFile)) {
                tmpFile.delete()
                emit(ApkDownloadState.Error("Downloaded file is not a valid APK package."))
                return@flow
            }

            val expected = expectedSha256.trim().lowercase(Locale.US)
            if (expected.length == 64) {
                val actual = digest.digest().joinToString("") { "%02x".format(Locale.US, it) }
                if (actual != expected) {
                    tmpFile.delete()
                    emit(ApkDownloadState.Error("APK integrity check (SHA-256) failed."))
                    return@flow
                }
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tmpFile.renameTo(targetFile)) {
                tmpFile.copyTo(targetFile, overwrite = true)
                tmpFile.delete()
            }

            if (needsInstallPermission(context)) {
                emit(ApkDownloadState.PermissionRequired(targetFile))
            } else {
                emit(ApkDownloadState.ReadyToInstall(targetFile))
            }
        } catch (e: CancellationException) {
            tmpFile.delete()
            throw e
        } catch (e: Exception) {
            tmpFile.delete()
            emit(ApkDownloadState.Error(e.message ?: "Download failed."))
        } finally {
            connection?.disconnect()
        }
    }.flowOn(Dispatchers.IO)

    fun needsInstallPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()

    fun openInstallUnknownAppsSettings(context: Context): Result<Unit> = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun launchInstallIntent(context: Context, apkFile: File): Result<Unit> = runCatching {
        require(apkFile.exists() && apkFile.length() > 0L) { "APK file not found." }
        if (needsInstallPermission(context)) {
            openInstallUnknownAppsSettings(context).getOrThrow()
            return@runCatching
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openExternalUrl(context: Context, rawUrl: String): Result<Unit> = runCatching {
        val clean = rawUrl.trim()
        require(clean.startsWith("https://") || clean.startsWith("http://")) {
            "Invalid download link."
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(clean)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun clearCachedApks(context: Context) {
        runCatching {
            val dir = File(context.cacheDir, UPDATES_DIR)
            if (dir.exists()) dir.deleteRecursively()
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "—"
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) String.format(Locale.US, "%.1f MB", mb)
        else String.format(Locale.US, "%d KB", (bytes / 1024L).coerceAtLeast(1L))
    }

    private fun sanitizeApkName(raw: String): String {
        val base = raw.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
        return if (base.lowercase(Locale.US).endsWith(".apk")) base else DEFAULT_APK_NAME
    }

    private fun isValidApkHeader(file: File): Boolean = runCatching {
        file.inputStream().use { stream ->
            val header = ByteArray(4)
            val read = stream.read(header)
            read == 4 &&
                header[0] == 0x50.toByte() && // 'P'
                header[1] == 0x4B.toByte() && // 'K'
                header[2] == 0x03.toByte() &&
                header[3] == 0x04.toByte()
        }
    }.getOrDefault(false)

    private fun fetchTextWithRedirects(url: String): String {
        val conn = openConnectionWithRedirects(url, accept = "application/vnd.github+json,application/json,*/*")
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Feed returned HTTP $code")
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun openConnectionWithRedirects(
        startUrl: String,
        accept: String
    ): HttpURLConnection {
        var currentUrl = startUrl
        var redirects = 0
        while (redirects <= MAX_REDIRECTS) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty("Accept", accept)
                setRequestProperty("User-Agent", "FZEsports-Updater/1.0")
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) throw IllegalStateException("Redirect missing Location header")
                currentUrl = URL(URL(currentUrl), location).toString()
                redirects++
            } else {
                return conn
            }
        }
        throw IllegalStateException("Too many redirects while fetching update")
    }
}
