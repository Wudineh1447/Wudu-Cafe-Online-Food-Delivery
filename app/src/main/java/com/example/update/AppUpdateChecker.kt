package com.example.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val latestVersionCode: Int,
    val latestVersionName: String,
    val apkUrl: String,
    val releaseUrl: String = "",
    val sizeLabel: String = "",
    val releaseNotes: String = ""
)

sealed interface AppUpdateCheckState {
    data object Idle : AppUpdateCheckState
    data object Checking : AppUpdateCheckState
    data class UpdateAvailable(val info: AppUpdateInfo) : AppUpdateCheckState
    data class UpToDate(val info: AppUpdateInfo) : AppUpdateCheckState
    data class Failed(val message: String) : AppUpdateCheckState
}

object AppUpdateChecker {
    private const val VERSION_JSON_URL =
        "https://wudineh1447.github.io/Wudu-Cafe-Online-Food-Delivery/version.json"
    private const val FALLBACK_APK_URL =
        "https://github.com/Wudineh1447/Wudu-Cafe-Online-Food-Delivery/releases/download/latest/WuduCafe.apk"
    private const val FALLBACK_DIRECT_URL =
        "https://wudineh1447.github.io/Wudu-Cafe-Online-Food-Delivery/WuduCafe.apk"

    suspend fun checkLatestStatus(): AppUpdateCheckState = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val url = URL("$VERSION_JSON_URL?t=${System.currentTimeMillis()}")
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7000
                readTimeout = 7000
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
            }
            if (connection.responseCode !in 200..299) {
                return@withContext AppUpdateCheckState.Failed("Could not reach update server (HTTP ${connection.responseCode}).")
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val latestCode = json.optInt("latestVersionCode", 0)
            if (latestCode <= 0) {
                return@withContext AppUpdateCheckState.Failed("Invalid version info received.")
            }

            val latestName = json.optString("latestVersionName", latestCode.toString()).ifBlank {
                latestCode.toString()
            }
            val rawApkUrl = json.optString("apkUrl", "").trim()
            val rawReleaseUrl = json.optString("releaseUrl", "").trim()
            val rawDirectUrl = json.optString("directUrl", "").trim()
            val resolvedDirectUrl = when {
                rawDirectUrl.startsWith("http") -> rawDirectUrl
                rawDirectUrl.isNotBlank() ->
                    "https://wudineh1447.github.io/Wudu-Cafe-Online-Food-Delivery/$rawDirectUrl"
                else -> FALLBACK_DIRECT_URL
            }
            val apkUrl = rawApkUrl.ifBlank { rawReleaseUrl.ifBlank { resolvedDirectUrl } }
            val releaseUrl = rawReleaseUrl.ifBlank { resolvedDirectUrl }
            val sizeLabel = json.optString("sizeLabel", "").trim()
            val releaseNotes = json.optString("releaseNotes", "").trim()

            val info = AppUpdateInfo(
                latestVersionCode = latestCode,
                latestVersionName = latestName,
                apkUrl = apkUrl,
                releaseUrl = releaseUrl,
                sizeLabel = sizeLabel,
                releaseNotes = releaseNotes
            )

            if (latestCode > BuildConfig.VERSION_CODE) {
                AppUpdateCheckState.UpdateAvailable(info)
            } else {
                AppUpdateCheckState.UpToDate(info)
            }
        } catch (_: Exception) {
            AppUpdateCheckState.Failed("Offline or slow network. Tap Check Updates to retry.")
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun checkForUpdate(): AppUpdateInfo? {
        return (checkLatestStatus() as? AppUpdateCheckState.UpdateAvailable)?.info
    }

    fun buildDownloadUri(apkUrl: String, versionCode: Int): Uri {
        val cleanUrl = apkUrl.trim().ifBlank { FALLBACK_APK_URL }
        val isLegacyUnversioned = cleanUrl.endsWith("/WuduCafe.apk") && !cleanUrl.contains("/releases/")
        if (!isLegacyUnversioned) {
            return Uri.parse(cleanUrl)
        }
        val separator = if (cleanUrl.contains("?")) "&" else "?"
        return Uri.parse("$cleanUrl${separator}v=$versionCode")
    }

    fun openApkUpdateDownload(context: Context, info: AppUpdateInfo, useMirror: Boolean = false) {
        val chosenUrl = if (useMirror && info.releaseUrl.isNotBlank()) info.releaseUrl else info.apkUrl
        val intent = Intent(Intent.ACTION_VIEW, buildDownloadUri(chosenUrl, info.latestVersionCode)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
