package com.fourdm.app.download

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.util.concurrent.TimeUnit

data class UpdateInfo(
    val tag: String,
    val version: String,
    val releaseUrl: String,
    val apkUrl: String?,
    val notes: String,
    val publishedAt: String,
)

class UpdateChecker(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build(),
) {
    suspend fun check(currentVersion: String): Result<UpdateInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(RELEASES_URL)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "4DM-Android/$currentVersion")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("GitHub returned HTTP ${response.code}")
                }
                val body = response.body?.string() ?: error("Empty update response")
                val releases = JSONArray(body)
                var found: UpdateInfo? = null
                for (index in 0 until releases.length()) {
                    val release = releases.getJSONObject(index)
                    if (release.optBoolean("draft")) continue
                    val tag = release.optString("tag_name")
                    val version = tag.removePrefix("v")
                    if (!isNewer(version, currentVersion)) continue

                    var apkUrl: String? = null
                    val assets = release.optJSONArray("assets")
                    if (assets != null) {
                        for (assetIndex in 0 until assets.length()) {
                            val asset = assets.getJSONObject(assetIndex)
                            val name = asset.optString("name")
                            if (name.endsWith(".apk", ignoreCase = true)) {
                                apkUrl = asset.optString("browser_download_url")
                                    .takeIf { it.isNotBlank() }
                                break
                            }
                        }
                    }

                    found = UpdateInfo(
                        tag = tag,
                        version = version,
                        releaseUrl = release.optString("html_url"),
                        apkUrl = apkUrl,
                        notes = release.optString("body"),
                        publishedAt = release.optString("published_at"),
                    )
                    break
                }
                found
            }
        }
    }

    companion object {
        private const val RELEASES_URL =
            "https://api.github.com/repos/CodeVortax/4dm/releases?per_page=10"

        private data class ParsedVersion(
            val numbers: List<Int>,
            val preRelease: List<String>,
        )

        fun isNewer(candidate: String, current: String): Boolean {
            val a = parseVersion(candidate)
            val b = parseVersion(current)
            val core = compareNumeric(a.numbers, b.numbers)
            if (core != 0) return core > 0
            return comparePreRelease(a.preRelease, b.preRelease) > 0
        }

        private fun parseVersion(raw: String): ParsedVersion {
            val clean = raw.removePrefix("v").substringBefore('+')
            val core = clean.substringBefore('-')
            val preRelease = clean.substringAfter('-', "")
            val numbers = core.split('.').map { part ->
                part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
            }
            val preParts = if (preRelease.isBlank()) emptyList() else preRelease.split('.')
            return ParsedVersion(numbers, preParts)
        }

        private fun compareNumeric(a: List<Int>, b: List<Int>): Int {
            val size = maxOf(a.size, b.size)
            for (index in 0 until size) {
                val left = a.getOrElse(index) { 0 }
                val right = b.getOrElse(index) { 0 }
                if (left != right) return left.compareTo(right)
            }
            return 0
        }

        private fun comparePreRelease(a: List<String>, b: List<String>): Int {
            if (a.isEmpty() && b.isEmpty()) return 0
            if (a.isEmpty()) return 1
            if (b.isEmpty()) return -1

            val size = minOf(a.size, b.size)
            for (index in 0 until size) {
                val left = a[index]
                val right = b[index]
                val leftNumber = left.toIntOrNull()
                val rightNumber = right.toIntOrNull()
                val comparison = when {
                    leftNumber != null && rightNumber != null -> leftNumber.compareTo(rightNumber)
                    leftNumber != null -> -1
                    rightNumber != null -> 1
                    else -> left.compareTo(right)
                }
                if (comparison != 0) return comparison
            }
            return a.size.compareTo(b.size)
        }
    }
}
