package com.example.data.remote

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AppUpdateInfo(
    val latestVersion: String,
    val currentVersion: String,
    val releaseUrl: String,
    val releaseNotes: String? = null
)

object VersionComparator {
    fun parseNumericParts(version: String): List<Int> {
        val cleaned = version.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("-")
            .substringBefore("+")
        if (cleaned.isBlank()) return emptyList()
        return cleaned.split(".")
            .mapNotNull { part ->
                val digits = part.takeWhile { it.isDigit() }
                digits.toIntOrNull()
            }
    }

    fun isNewerVersion(remoteVersion: String, currentVersion: String): Boolean {
        val remoteParts = parseNumericParts(remoteVersion)
        val currentParts = parseNumericParts(currentVersion)
        if (remoteParts.isEmpty() || currentParts.isEmpty()) return false
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }
}

object UpdateChecker {
    const val REPO_URL = "https://github.com/varAnish/LyserFocii"
    private const val RELEASES_PAGE_URL = "$REPO_URL/releases"
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/varAnish/LyserFocii/releases/latest"
    private const val TAGS_API = "https://api.github.com/repos/varAnish/LyserFocii/tags?per_page=15"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    private fun sanitizeRepoUrl(rawUrl: String?): String {
        val candidate = rawUrl?.trim().orEmpty()
        return if (candidate.startsWith(REPO_URL)) candidate else RELEASES_PAGE_URL
    }

    suspend fun checkForUpdate(
        currentVersion: String = BuildConfig.VERSION_NAME
    ): AppUpdateInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val releaseReq = Request.Builder()
                .url(LATEST_RELEASE_API)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "LyserFocii-Android/${currentVersion}")
                .build()

            client.newCall(releaseReq).execute().use { res ->
                if (res.isSuccessful) {
                    val body = res.body?.string().orEmpty()
                    if (body.isNotBlank()) {
                        val json = JSONObject(body)
                        val tag = json.optString("tag_name").trim()
                        if (tag.isNotBlank() && VersionComparator.isNewerVersion(tag, currentVersion)) {
                            return@withContext AppUpdateInfo(
                                latestVersion = tag.removePrefix("v").removePrefix("V"),
                                currentVersion = currentVersion,
                                releaseUrl = sanitizeRepoUrl(json.optString("html_url")),
                                releaseNotes = json.optString("body").trim().take(280).ifBlank { null }
                            )
                        } else if (tag.isNotBlank()) {
                            return@withContext null
                        }
                    }
                }
            }

            // Fallback: inspect repository Git tags if no formal release is published yet
            val tagsReq = Request.Builder()
                .url(TAGS_API)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "LyserFocii-Android/${currentVersion}")
                .build()

            client.newCall(tagsReq).execute().use { res ->
                if (!res.isSuccessful) return@withContext null
                val body = res.body?.string().orEmpty()
                if (body.isBlank()) return@withContext null
                val array = JSONArray(body)
                var highestTag: String? = null
                for (i in 0 until array.length()) {
                    val tagName = array.optJSONObject(i)?.optString("name")?.trim().orEmpty()
                    if (tagName.isNotBlank() && VersionComparator.isNewerVersion(tagName, currentVersion)) {
                        if (highestTag == null || VersionComparator.isNewerVersion(tagName, highestTag)) {
                            highestTag = tagName
                        }
                    }
                }
                if (highestTag != null) {
                    AppUpdateInfo(
                        latestVersion = highestTag.removePrefix("v").removePrefix("V"),
                        currentVersion = currentVersion,
                        releaseUrl = "$REPO_URL/releases/tag/$highestTag",
                        releaseNotes = null
                    )
                } else {
                    null
                }
            }
        }.getOrNull()
    }
}
