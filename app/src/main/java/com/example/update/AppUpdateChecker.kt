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
    val releaseNotes: String
)

object AppUpdateChecker {
    private const val VERSION_JSON_URL =
        "https://wudineh1447.github.io/Wudu-Cafe-Online-Food-Delivery/version.json"
    private const val FALLBACK_APK_URL =
        "https://wudineh1447.github.io/Wudu-Cafe-Online-Food-Delivery/WuduCafe.apk"

    suspend fun checkForUpdate(): AppUpdateInfo? = withContext(Dispatchers.IO) {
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
            if (connection.responseCode !in 200..299) return@withContext null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val latestCode = json.optInt("latestVersionCode", 0)
            if (latestCode <= BuildConfig.VERSION_CODE) return@withContext null

            val latestName = json.optString("latestVersionName", latestCode.toString()).ifBlank {
                latestCode.toString()
            }
            val apkUrl = json.optString("apkUrl", FALLBACK_APK_URL).ifBlank { FALLBACK_APK_URL }
            val releaseNotes = json.optString("releaseNotes", "").trim()

            AppUpdateInfo(
                latestVersionCode = latestCode,
                latestVersionName = latestName,
                apkUrl = apkUrl,
                releaseNotes = releaseNotes
            )
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    fun buildDownloadUri(apkUrl: String, versionCode: Int): Uri {
        val separator = if (apkUrl.contains("?")) "&" else "?"
        return Uri.parse("$apkUrl${separator}v=$versionCode")
    }

    fun openApkUpdateDownload(context: Context, info: AppUpdateInfo) {
        val intent = Intent(Intent.ACTION_VIEW, buildDownloadUri(info.apkUrl, info.latestVersionCode)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
