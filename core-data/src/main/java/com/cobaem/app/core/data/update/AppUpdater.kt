package com.cobaem.app.core.data.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class ReleaseInfo(
    val tagName: String,
    val releaseName: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val publishedAt: String,
    val apkName: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val remoteSha256: String?
)

data class UpdateCheckResult(
    val localVersionName: String,
    val localVersionCode: Long,
    val localSha256: String?,
    val release: ReleaseInfo,
    val evaluation: UpdateEvaluation
)

sealed class DownloadState {
    object Idle : DownloadState()
    data class Downloading(
        val downloadedBytes: Long,
        val totalBytes: Long,
        val progress: Float
    ) : DownloadState()
    object Verifying : DownloadState()
    data class ReadyToInstall(
        val apkFile: File,
        val verifiedSha256: String
    ) : DownloadState()
    data class Error(val message: String) : DownloadState()
}

object AppUpdater {
    private const val TAG = "CobaemUpdater"
    const val GITHUB_OWNER = "Kineyo"
    const val GITHUB_REPO = "cobaem_refactor"
    private const val LATEST_RELEASE_URL =
        "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
    private const val RELEASES_LIST_URL =
        "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases?per_page=1"

    private const val PREFS_NAME = "cobaem_app_updater"
    private const val KEY_AUTO_UPDATE_ENABLED = "auto_update_enabled"
    private const val KEY_LAST_CHECK_MS = "last_check_ms"
    private const val AUTO_CHECK_COOLDOWN_MS = 5 * 60 * 1000L
    private const val MAX_CHECKSUM_BYTES = 64L * 1024L

    @Volatile
    private var autoCheckedThisSession: Boolean = false

    @Volatile
    private var cachedLocalSha256: String? = null

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isAutoUpdateEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_AUTO_UPDATE_ENABLED, true)

    fun setAutoUpdateEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_AUTO_UPDATE_ENABLED, enabled).apply()
    }

    fun shouldRunAutoCheck(context: Context): Boolean {
        if (!isAutoUpdateEnabled(context)) return false
        if (autoCheckedThisSession) return false
        val lastCheck = prefs(context).getLong(KEY_LAST_CHECK_MS, 0L)
        return (System.currentTimeMillis() - lastCheck) >= AUTO_CHECK_COOLDOWN_MS
    }

    fun markAutoCheckStarted() {
        autoCheckedThisSession = true
    }

    @Suppress("DEPRECATION")
    private fun getPackageInfoCompat(context: Context) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0)
            )
        } else {
            context.packageManager.getPackageInfo(context.packageName, 0)
        }

    fun getInstalledVersionName(context: Context): String = runCatching {
        getPackageInfoCompat(context).versionName.orEmpty()
    }.getOrDefault("")

    fun getInstalledVersionCode(context: Context): Long = runCatching {
        PackageInfoCompat.getLongVersionCode(getPackageInfoCompat(context))
    }.getOrDefault(0L)

    fun computeInstalledApkSha256(context: Context): String? {
        cachedLocalSha256?.let { return it }
        val sourceDir = context.applicationInfo.sourceDir ?: return null
        val file = File(sourceDir)
        if (!file.exists() || !file.canRead()) return null
        return runCatching {
            computeFileSha256(file).also { cachedLocalSha256 = it }
        }.getOrNull()
    }

    fun computeFileSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(64 * 1024)
        FileInputStream(file).use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun githubRequest(url: String): Request =
        Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "COBAEM-Android-Updater")
            .build()

    private fun fetchLatestReleaseJson(): Result<JSONObject> {
        httpClient.newCall(githubRequest(LATEST_RELEASE_URL)).execute().use { resp ->
            when {
                resp.isSuccessful -> {
                    val body = resp.body?.string().orEmpty()
                    return Result.success(JSONObject(body))
                }
                resp.code == 403 || resp.code == 429 -> {
                    return Result.failure(
                        IOException("Límite de consultas de GitHub alcanzado. Intenta más tarde.")
                    )
                }
                resp.code == 404 -> {
                    // Fallback to releases list if no "latest" non-prerelease release is marked
                }
                else -> {
                    return Result.failure(
                        IOException("GitHub respondió con código HTTP ${resp.code}.")
                    )
                }
            }
        }

        httpClient.newCall(githubRequest(RELEASES_LIST_URL)).execute().use { resp ->
            return when {
                resp.isSuccessful -> {
                    val arr = JSONArray(resp.body?.string().orEmpty())
                    if (arr.length() == 0) {
                        Result.failure(IOException("No hay releases publicadas en GitHub."))
                    } else {
                        Result.success(arr.getJSONObject(0))
                    }
                }
                resp.code == 403 || resp.code == 429 -> {
                    Result.failure(
                        IOException("Límite de consultas de GitHub alcanzado. Intenta más tarde.")
                    )
                }
                else -> {
                    Result.failure(
                        IOException("No se pudo consultar las releases de GitHub (HTTP ${resp.code}).")
                    )
                }
            }
        }
    }

    private fun downloadChecksumText(url: String): String? = runCatching {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "COBAEM-Android-Updater")
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            val body = resp.body ?: return@use null
            if (body.contentLength() > MAX_CHECKSUM_BYTES) return@use null
            val buf = ByteArray(MAX_CHECKSUM_BYTES.toInt())
            var total = 0
            body.byteStream().use { input ->
                while (total < buf.size) {
                    val read = input.read(buf, total, buf.size - total)
                    if (read <= 0) break
                    total += read
                }
            }
            if (total <= 0) null else String(buf, 0, total, Charsets.UTF_8)
        }
    }.getOrNull()

    private fun selectApkAsset(assets: JSONArray): JSONObject? {
        val apkAssets = buildList {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    add(asset)
                }
            }
        }
        if (apkAssets.isEmpty()) return null
        return apkAssets.firstOrNull { it.optString("name").contains("release", ignoreCase = true) }
            ?: apkAssets.first()
    }

    private fun findChecksumAssetUrl(assets: JSONArray, apkName: String): String? {
        val exactName = "$apkName.sha256"
        var fallbackUrl: String? = null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name", "")
            val url = asset.optString("browser_download_url", "")
            if (url.isBlank()) continue
            if (name.equals(exactName, ignoreCase = true)) return url
            val lower = name.lowercase()
            if (fallbackUrl == null && (
                    lower.endsWith(".sha256") ||
                        lower.endsWith(".sha256sum") ||
                        lower == "sha256sums.txt"
                    )
            ) {
                fallbackUrl = url
            }
        }
        return fallbackUrl
    }

    suspend fun checkForUpdate(context: Context): Result<UpdateCheckResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val appCtx = context.applicationContext
                val localVersionName = getInstalledVersionName(appCtx)
                val localVersionCode = getInstalledVersionCode(appCtx)
                val localSha256 = computeInstalledApkSha256(appCtx)
                Log.i(TAG, "Checking updates: local=$localVersionName ($localVersionCode) sha=${shortSha(localSha256)}")

                val releaseJson = fetchLatestReleaseJson().getOrThrow()
                val tagName = releaseJson.optString("tag_name", "").trim()
                if (tagName.isBlank()) {
                    throw IOException("La release de GitHub no contiene un tag válido.")
                }

                val assets = releaseJson.optJSONArray("assets") ?: JSONArray()
                val apkAsset = selectApkAsset(assets)
                    ?: throw IOException("La release $tagName no incluye un archivo APK.")

                val apkName = apkAsset.optString("name", "update.apk")
                val apkDownloadUrl = apkAsset.optString("browser_download_url", "")
                if (apkDownloadUrl.isBlank()) {
                    throw IOException("La release $tagName no tiene URL de descarga para el APK.")
                }
                val apkSize = apkAsset.optLong("size", 0L)
                val releaseBody = releaseJson.optString("body", "")

                // 3-tier SHA-256 resolution:
                // 1) GitHub native asset digest (sha256:...)
                // 2) Sidecar .sha256 / sha256sums asset
                // 3) SHA-256 hash mentioned in release notes body
                val digestFromApi = UpdateVersionEvaluator.normalizeSha256(
                    apkAsset.optString("digest", "")
                )
                val digestFromSidecar = if (digestFromApi == null) {
                    findChecksumAssetUrl(assets, apkName)
                        ?.let { downloadChecksumText(it) }
                        ?.let { UpdateVersionEvaluator.extractSha256FromChecksumText(it, apkName) }
                } else {
                    null
                }
                val digestFromBody = if (digestFromApi == null && digestFromSidecar == null) {
                    UpdateVersionEvaluator.extractSha256FromReleaseBody(releaseBody)
                } else {
                    null
                }
                val remoteSha256 = digestFromApi ?: digestFromSidecar ?: digestFromBody
                val shaSource = when {
                    digestFromApi != null -> "api-digest"
                    digestFromSidecar != null -> "sidecar"
                    digestFromBody != null -> "body"
                    else -> "none"
                }

                val release = ReleaseInfo(
                    tagName = tagName,
                    releaseName = releaseJson.optString("name", tagName).ifBlank { tagName },
                    releaseNotes = releaseBody,
                    htmlUrl = releaseJson.optString(
                        "html_url",
                        "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/tag/$tagName"
                    ),
                    publishedAt = releaseJson.optString("published_at", ""),
                    apkName = apkName,
                    apkDownloadUrl = apkDownloadUrl,
                    apkSizeBytes = apkSize,
                    remoteSha256 = remoteSha256
                )

                val evaluation = UpdateVersionEvaluator.evaluateUpdate(
                    localVersionName = localVersionName,
                    remoteTag = tagName,
                    localSha256 = localSha256,
                    remoteSha256 = remoteSha256
                )
                Log.i(
                    TAG,
                    "Release tag=$tagName asset=$apkName sha=${shortSha(remoteSha256)} (src=$shaSource) -> shouldUpdate=${evaluation.shouldUpdate} reason=${evaluation.reason}"
                )

                prefs(appCtx).edit().putLong(KEY_LAST_CHECK_MS, System.currentTimeMillis()).apply()

                UpdateCheckResult(
                    localVersionName = localVersionName,
                    localVersionCode = localVersionCode,
                    localSha256 = localSha256,
                    release = release,
                    evaluation = evaluation
                )
            }.onFailure { err ->
                Log.e(TAG, "Update check failed: ${err.message}", err)
            }
        }

    suspend fun downloadAndVerifyApk(
        context: Context,
        release: ReleaseInfo,
        onState: (DownloadState) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val updatesDir = File(context.applicationContext.cacheDir, "updates")
        if (!updatesDir.exists()) {
            updatesDir.mkdirs()
        } else {
            updatesDir.listFiles()?.forEach { it.delete() }
        }
        val partFile = File(updatesDir, "cobaem-update.apk.part")
        val targetFile = File(updatesDir, "cobaem-update.apk")

        try {
            Log.i(TAG, "Starting APK download: ${release.apkName} from ${release.apkDownloadUrl}")
            onState(DownloadState.Downloading(0L, release.apkSizeBytes, 0f))
            val request = Request.Builder()
                .url(release.apkDownloadUrl)
                .header("User-Agent", "COBAEM-Android-Updater")
                .build()

            httpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IOException("Error al descargar el APK (HTTP ${resp.code}).")
                }
                val body = resp.body ?: throw IOException("Respuesta vacía al descargar el APK.")
                val totalBytes = when {
                    body.contentLength() > 0L -> body.contentLength()
                    release.apkSizeBytes > 0L -> release.apkSizeBytes
                    else -> -1L
                }

                var downloaded = 0L
                var lastEmitMs = 0L
                val buffer = ByteArray(32 * 1024)
                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmitMs >= 100L || (totalBytes > 0L && downloaded >= totalBytes)) {
                                lastEmitMs = now
                                val progress = if (totalBytes > 0L) {
                                    (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                } else {
                                    0f
                                }
                                onState(DownloadState.Downloading(downloaded, totalBytes, progress))
                            }
                        }
                    }
                }
            }

            onState(DownloadState.Verifying)
            val actualSha256 = computeFileSha256(partFile)
            val expectedSha256 = UpdateVersionEvaluator.normalizeSha256(release.remoteSha256)
            Log.i(
                TAG,
                "Download finished (${partFile.length()} bytes). Verifying SHA-256: expected=${shortSha(expectedSha256)} actual=${shortSha(actualSha256)}"
            )
            if (expectedSha256 != null && !actualSha256.equals(expectedSha256, ignoreCase = true)) {
                partFile.delete()
                throw SecurityException(
                    "Error de integridad: el SHA-256 del APK descargado no coincide con la release."
                )
            }

            if (targetFile.exists()) targetFile.delete()
            if (!partFile.renameTo(targetFile)) {
                partFile.copyTo(targetFile, overwrite = true)
                partFile.delete()
            }

            Log.i(TAG, "APK verified and ready to install: ${targetFile.absolutePath}")
            onState(DownloadState.ReadyToInstall(targetFile, actualSha256))
            Result.success(targetFile)
        } catch (t: Throwable) {
            if (partFile.exists()) partFile.delete()
            val message = t.message?.takeIf { it.isNotBlank() }
                ?: "No se pudo descargar ni verificar la actualización."
            Log.e(TAG, "Download/verify failed: $message", t)
            onState(DownloadState.Error(message))
            Result.failure(t)
        }
    }

    fun canInstallPackages(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

    fun createInstallPermissionIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        )

    fun launchApkInstaller(context: Context, apkFile: File): Result<Unit> = runCatching {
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
        Log.i(TAG, "Launching APK installer for uri=$uri")
        context.startActivity(intent)
    }.onFailure { err ->
        Log.e(TAG, "Failed to launch APK installer: ${err.message}", err)
    }

    fun shortSha(sha: String?): String {
        val norm = UpdateVersionEvaluator.normalizeSha256(sha) ?: return "No disponible"
        return "${norm.take(12)}…${norm.takeLast(8)}"
    }
}
