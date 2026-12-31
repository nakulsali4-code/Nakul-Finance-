package com.example.util

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class RemoteApkInfo(
    val releaseTitle: String,
    val updatedAtMillis: Long,
    val updatedAtFormatted: String,
    val sizeMb: String,
    val downloadUrl: String,
    val htmlUrl: String,
    val commitSha: String = ""
)

sealed interface AppUpdateCheckState {
    data object Idle : AppUpdateCheckState
    data object Checking : AppUpdateCheckState
    data class UpdateAvailable(
        val remote: RemoteApkInfo,
        val installedAtFormatted: String
    ) : AppUpdateCheckState
    data class UpToDate(
        val remote: RemoteApkInfo,
        val installedAtFormatted: String
    ) : AppUpdateCheckState
    data class Fallback(
        val message: String,
        val installedAtFormatted: String
    ) : AppUpdateCheckState
}

object AppUpdateHelper {
    const val REPO_OWNER = "nakulsali4-code"
    const val REPO_NAME = "Nakul-Finance-"
    const val APK_ASSET_NAME = "MyPersonalFinance.apk"
    const val LATEST_APK_URL =
        "https://github.com/$REPO_OWNER/$REPO_NAME/releases/download/latest/$APK_ASSET_NAME"
    const val RELEASES_PAGE_URL =
        "https://github.com/$REPO_OWNER/$REPO_NAME/releases/tag/latest"
    private const val RELEASE_API_URL =
        "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/tags/latest"
    private const val LATEST_RELEASE_API_URL =
        "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"

    private const val UPDATE_THRESHOLD_MILLIS = 60 * 1000L
    private const val PREFS_NAME = "mandatory_update_prefs"
    private const val KEY_TITLE = "pending_title"
    private const val KEY_UPDATED_AT = "pending_updated_at"
    private const val KEY_UPDATED_LABEL = "pending_updated_label"
    private const val KEY_SIZE_MB = "pending_size_mb"
    private const val KEY_DOWNLOAD_URL = "pending_download_url"
    private const val KEY_HTML_URL = "pending_html_url"
    private const val KEY_COMMIT_SHA = "pending_commit_sha"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .cache(null)
            .build()
    }

    private fun installedCommitSha(): String =
        BuildConfig.BUILD_COMMIT_SHA.trim().lowercase(Locale.US)

    private fun extractBuildShaFromBody(body: String): String {
        val match = Regex("BUILD_SHA:([0-9a-fA-F]{7,40})").find(body)
        return match?.groupValues?.getOrNull(1)?.lowercase(Locale.US).orEmpty()
    }

    fun loadPendingUpdate(context: Context): RemoteApkInfo? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val remoteMillis = prefs.getLong(KEY_UPDATED_AT, 0L)
        val pendingSha = prefs.getString(KEY_COMMIT_SHA, null).orEmpty().lowercase(Locale.US)
        if (remoteMillis <= 0L && pendingSha.isBlank()) return null

        val localSha = installedCommitSha()
        if (localSha.isNotBlank() && pendingSha.isNotBlank()) {
            if (localSha == pendingSha) {
                clearPendingUpdate(context)
                return null
            }
        } else {
            val installedMillis = getInstalledUpdateTimeMillis(context)
            if (installedMillis > 0L && remoteMillis <= installedMillis + UPDATE_THRESHOLD_MILLIS) {
                clearPendingUpdate(context)
                return null
            }
        }
        return RemoteApkInfo(
            releaseTitle = prefs.getString(KEY_TITLE, null).orEmpty().ifBlank { "My Personal Finance APK" },
            updatedAtMillis = remoteMillis,
            updatedAtFormatted = prefs.getString(KEY_UPDATED_LABEL, null).orEmpty().ifBlank { formatLocalTime(remoteMillis) },
            sizeMb = prefs.getString(KEY_SIZE_MB, null).orEmpty(),
            downloadUrl = prefs.getString(KEY_DOWNLOAD_URL, null).orEmpty().ifBlank { LATEST_APK_URL },
            htmlUrl = prefs.getString(KEY_HTML_URL, null).orEmpty().ifBlank { RELEASES_PAGE_URL },
            commitSha = pendingSha
        )
    }

    fun savePendingUpdate(context: Context, info: RemoteApkInfo) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TITLE, info.releaseTitle)
            .putLong(KEY_UPDATED_AT, info.updatedAtMillis)
            .putString(KEY_UPDATED_LABEL, info.updatedAtFormatted)
            .putString(KEY_SIZE_MB, info.sizeMb)
            .putString(KEY_DOWNLOAD_URL, info.downloadUrl)
            .putString(KEY_HTML_URL, info.htmlUrl)
            .putString(KEY_COMMIT_SHA, info.commitSha)
            .apply()
    }

    fun clearPendingUpdate(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }

    @Suppress("DEPRECATION")
    fun getInstalledUpdateTimeMillis(context: Context): Long {
        return try {
            val pm = context.packageManager
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0L)
                )
            } else {
                pm.getPackageInfo(context.packageName, 0)
            }
            info.lastUpdateTime
        } catch (_: Exception) {
            0L
        }
    }

    fun formatLocalTime(millis: Long): String {
        if (millis <= 0L) return "અજ્ઞાત"
        val outFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        return outFormat.format(Date(millis))
    }

    suspend fun checkForUpdate(context: Context): AppUpdateCheckState = withContext(Dispatchers.IO) {
        val installedMillis = getInstalledUpdateTimeMillis(context)
        val installedLabel = formatLocalTime(installedMillis)
        try {
            fun fetchReleaseJson(baseUrl: String): Pair<Int, String> {
                val req = Request.Builder()
                    .url("$baseUrl?t=${System.currentTimeMillis()}")
                    .header("Accept", "application/vnd.github+json")
                    .header("Cache-Control", "no-cache, no-store, must-revalidate")
                    .header("Pragma", "no-cache")
                    .header("User-Agent", "MyPersonalFinanceManager-Android")
                    .get()
                    .build()
                return client.newCall(req).execute().use { resp ->
                    resp.code to resp.body?.string().orEmpty()
                }
            }

            var (statusCode, body) = fetchReleaseJson(RELEASE_API_URL)
            if (statusCode == 404) {
                val fallbackResult = fetchReleaseJson(LATEST_RELEASE_API_URL)
                if (fallbackResult.first in 200..299 && fallbackResult.second.isNotBlank()) {
                    statusCode = fallbackResult.first
                    body = fallbackResult.second
                }
            }

            if (statusCode !in 200..299) {
                val hint = if (statusCode == 404) {
                    "GitHub પરથી સીધી માહિતી મળી શકી નહીં (repo private હોઈ શકે છે). નીચેના બટનથી સીધી APK ડાઉનલોડ કરો."
                } else {
                    "અપડેટ તપાસવામાં અડચણ આવી (Code $statusCode). નીચેના બટનથી સીધી APK ડાઉનલોડ કરો."
                }
                return@withContext AppUpdateCheckState.Fallback(hint, installedLabel)
            }
                if (body.isBlank()) {
                    return@withContext AppUpdateCheckState.Fallback(
                        "ખાલી જવાબ મળ્યો. નીચેના બટનથી સીધી APK ડાઉનલોડ કરો.",
                        installedLabel
                    )
                }

                val json = JSONObject(body)
                val releaseTitle = json.optString("name").ifBlank { "My Personal Finance APK" }
                val htmlUrl = json.optString("html_url").ifBlank { RELEASES_PAGE_URL }
                val assets = json.optJSONArray("assets")

                var apkObject: JSONObject? = null
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val item = assets.optJSONObject(i) ?: continue
                        if (item.optString("name").equals(APK_ASSET_NAME, ignoreCase = true) ||
                            item.optString("name").endsWith(".apk", ignoreCase = true)
                        ) {
                            apkObject = item
                            break
                        }
                    }
                }

                val rawUpdated = apkObject?.optString("updated_at").orEmpty()
                    .ifBlank { json.optString("published_at") }
                val remoteMillis = parseIsoUtcToMillis(rawUpdated)
                val sizeBytes = apkObject?.optLong("size") ?: 0L
                val sizeMb = if (sizeBytes > 0L) {
                    String.format(Locale.US, "%.1f MB", sizeBytes / (1024.0 * 1024.0))
                } else {
                    ""
                }
                val downloadUrl = apkObject?.optString("browser_download_url")
                    .orEmpty()
                    .ifBlank { LATEST_APK_URL }

                val rawTargetCommit = json.optString("target_commitish").trim().lowercase(Locale.US)
                val targetSha = if (rawTargetCommit.matches(Regex("^[0-9a-f]{7,40}$"))) {
                    rawTargetCommit
                } else {
                    ""
                }
                val remoteSha = extractBuildShaFromBody(json.optString("body"))
                    .ifBlank { targetSha }

                val info = RemoteApkInfo(
                    releaseTitle = releaseTitle,
                    updatedAtMillis = remoteMillis,
                    updatedAtFormatted = formatLocalTime(remoteMillis),
                    sizeMb = sizeMb,
                    downloadUrl = downloadUrl,
                    htmlUrl = htmlUrl,
                    commitSha = remoteSha
                )

                val localSha = installedCommitSha()
                val isNewer = when {
                    localSha.isNotBlank() && remoteSha.isNotBlank() ->
                        !localSha.startsWith(remoteSha) && !remoteSha.startsWith(localSha)
                    else -> remoteMillis > 0L && installedMillis > 0L &&
                        (remoteMillis > installedMillis + UPDATE_THRESHOLD_MILLIS)
                }

                if (isNewer) {
                    savePendingUpdate(context, info)
                    AppUpdateCheckState.UpdateAvailable(info, installedLabel)
                } else {
                    clearPendingUpdate(context)
                    AppUpdateCheckState.UpToDate(info, installedLabel)
                }
        } catch (_: Exception) {
            AppUpdateCheckState.Fallback(
                "ઇન્ટરનેટ અથવા GitHub કનેક્શન મળી શક્યું નહીં. નીચેના બટનથી બ્રાઉઝરમાં APK ખોલી શકો છો.",
                installedLabel
            )
        }
    }

    fun openDownloadUrl(context: Context, url: String = LATEST_APK_URL) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                context,
                "લિંક ખોલવા માટે બ્રાઉઝર મળ્યું નહીં.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun parseIsoUtcToMillis(iso: String): Long {
        if (iso.isBlank()) return 0L
        return try {
            val normalized = iso.replace(Regex("\\.\\d+Z$"), "Z")
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            parser.parse(normalized)?.time ?: 0L
        } catch (_: Exception) {
            0L
        }
    }
}
