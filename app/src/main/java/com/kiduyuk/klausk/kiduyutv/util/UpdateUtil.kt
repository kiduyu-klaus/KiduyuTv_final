package com.kiduyuk.klausk.kiduyutv.util

import android.app.UiModeManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.FileProvider
import com.kiduyuk.klausk.kiduyutv.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Data class representing APK information from GitHub releases.
 */
data class ApkInfo(
    val url: String,
    val fileName: String,
    val version: String?,
    val buildNumber: Int,
    /** Exact byte size reported by GitHub — used to validate the local cached file. */
    val sizeBytes: Long = -1L
)

data class GitHubCommitSummary(
    val sha: String,
    val message: String,
    val author: String,
    val url: String
)

data class GitHubReleaseMetadata(
    val title: String,
    val notes: String,
    val tag: String,
    val publishedAt: String,
    val author: String,
    val commits: List<GitHubCommitSummary>
)

object UpdateUtil {
    private const val TAG = "UpdateUtil"
    
    // GitHub API endpoints
    private const val GITHUB_RELEASES_API_URL = "https://api.github.com/repos/kiduyu-klaus/KiduyuTv_final/releases"
    
    // GitHub raw URL for version file (fallback)
    private const val VERSION_URL = "https://raw.githubusercontent.com/kiduyu-klaus/KiduyuTv_final/refs/heads/main/VERSION"

    // Release metadata and ABI-specific APK fallback
    private const val LATEST_DOWNLOADS_URL = "https://sflatransport.com/api/downloads/latest"
    
    // Device type constants
    private const val DEVICE_TYPE_TV = "tv"
    private const val DEVICE_TYPE_PHONE = "phone"
    private val RELEASE_APK_ABIS = listOf(
        "arm64-v8a",
        "armeabi-v7a",
        "x86_64",
        "x86"
    )
    
    // OkHttpClient for network requests
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * Fetches the latest public release details and every commit listed in it.
     *
     * The release workflow writes the body as one bullet per commit: the short
     * SHA, the commit URL, then the subject and author. That makes the body both
     * the complete list and the only place the data exists. There is no
     * `releases/{id}/commits` endpoint on GitHub, which is why an earlier version
     * of this request always came back empty.
     */
    suspend fun fetchLatestReleaseMetadata(): GitHubReleaseMetadata? = withContext(Dispatchers.IO) {
        try {
            val releaseRequest = Request.Builder()
                .url("https://api.github.com/repos/kiduyu-klaus/KiduyuTv_final/releases/latest")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "KiduyuTV-Android")
                .build()

            val release = httpClient.newCall(releaseRequest).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                JSONObject(response.body?.string() ?: return@withContext null)
            }
            if (release.optBoolean("prerelease", false)) return@withContext null

            val (prose, commits) = parseReleaseBody(release.optString("body", ""))

            GitHubReleaseMetadata(
                title = release.optString("name", "Update available").ifBlank { "Update available" },
                notes = prose,
                tag = release.optString("tag_name", "").trim(),
                publishedAt = release.optString("published_at", release.optString("created_at", "")),
                author = release.optJSONObject("author")?.optString("login").orEmpty()
                    .ifBlank { "unknown" },
                commits = commits
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching latest GitHub release metadata", e)
            null
        }
    }

    private val commitBullet = Regex("""^[-*]\s+\[`?([0-9a-fA-F]{7,40})`?]\((https?://[^)\s]+)\)\s*(.*)""")
    private val gitHubLogin = Regex("""[A-Za-z0-9](?:[A-Za-z0-9-]{0,38})""")

    /**
     * Splits a release body into hand-written notes and commit entries.
     *
     * Lines that do not look like a commit bullet are kept as notes, so a release
     * that mixes prose with the generated list renders both.
     */
    fun parseReleaseBody(body: String): Pair<String, List<GitHubCommitSummary>> {
        val notes = mutableListOf<String>()
        val commits = mutableListOf<GitHubCommitSummary>()

        body.lines().forEach { line ->
            val match = commitBullet.matchEntire(line.trim())
            if (match == null) {
                notes += line
                return@forEach
            }

            val (sha, url, remainder) = match.destructured
            val atIndex = remainder.lastIndexOf(" @")
            val possibleAuthor = if (atIndex > 0) remainder.substring(atIndex + 2).trim() else ""
            val hasAuthor = possibleAuthor.isNotEmpty() && gitHubLogin.matches(possibleAuthor)
            val message = if (hasAuthor) remainder.substring(0, atIndex).trim() else remainder.trim()

            commits += GitHubCommitSummary(
                sha = sha.take(7),
                message = message.ifBlank { "Commit" },
                author = if (hasAuthor) possibleAuthor else "",
                url = url
            )
        }

        return notes.joinToString("\n").trim() to commits
    }

    /**
     * Fetches the latest release title from GitHub Releases API using OkHttpClient.
     */
    suspend fun fetchLatestReleaseTitle(): String? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("https://api.github.com/repos/kiduyu-klaus/KiduyuTv_final/releases/latest")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "KiduyuTV-Android")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val jsonString = response.body?.string() ?: return@withContext null
                val json = JSONObject(jsonString)
                json.optString("name", null)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching latest release title", e)
            null
        }
    }

    /**
     * Fetches the latest release version from GitHub Releases API using OkHttpClient.
     * Returns the tag_name from the latest release (e.g., "1.1.76" from "v1.1.76").
     */
    suspend fun fetchLatestGitHubReleaseVersion(): String? = withContext(Dispatchers.IO) {
        val githubVersion = try {
            val request = Request.Builder()
                .url("https://api.github.com/repos/kiduyu-klaus/KiduyuTv_final/releases/latest")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "KiduyuTV-Android")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.w(TAG, "GitHub API request failed with code: ${response.code}")
                    return@withContext null
                }

                val jsonString = response.body?.string() ?: return@withContext null
                val release = JSONObject(jsonString)
                if (release.optBoolean("prerelease", false)) return@withContext null

                release.optString("tag_name", null)
                    ?.removePrefix("v")
                    ?.trim()
                    ?.takeIf { it.isNotBlank() }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching GitHub release version", e)
            null
        }

        githubVersion ?: fetchLatestTransportRelease()?.optString("tagName", null)
            ?.removePrefix("v")
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?.also { Log.i(TAG, "Using sflatransport latest release version: $it") }
    }

    /**
     * Fetches the latest compatible APK from the non-GitHub release metadata
     * endpoint. The endpoint publishes separate phone/TV assets for each ABI.
     */
    suspend fun fetchLatestTransportApkInfo(context: Context): ApkInfo? = withContext(Dispatchers.IO) {
        val release = fetchLatestTransportRelease() ?: return@withContext null
        val deviceType = getInstalledAppType(context)
        val supportedAbis = getSupportedReleaseAbis()
        val releaseVersion = release.optString("tagName", "")
            .removePrefix("v")
            .trim()
        val apks = release.optJSONArray("apks") ?: return@withContext null

        for (abi in supportedAbis) {
            for (index in 0 until apks.length()) {
                val apk = apks.optJSONObject(index) ?: continue
                val name = apk.optString("name", "")
                val url = apk.optString("url", "")
                val platform = apk.optString("platform", "").lowercase(Locale.ROOT)
                val lowerName = name.lowercase(Locale.ROOT)
                if (platform != deviceType ||
                    !matchesDeviceType(name, deviceType) ||
                    !lowerName.endsWith("-$abi.apk") ||
                    url.isBlank()
                ) continue

                val result = ApkInfo(
                    url = url,
                    fileName = name,
                    version = releaseVersion.ifBlank { extractVersionFromApkName(name) },
                    buildNumber = extractBuildNumber(name)
                )
                Log.i(TAG, "Selected sflatransport APK: ${result.fileName} for $deviceType/$abi")
                return@withContext result
            }
        }

        Log.w(TAG, "No sflatransport APK matched $deviceType/${supportedAbis.joinToString()}")
        null
    }

    private suspend fun fetchLatestTransportRelease(): JSONObject? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(LATEST_DOWNLOADS_URL)
                .header("Accept", "application/json")
                .header("User-Agent", "KiduyuTV-Android")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.w(TAG, "sflatransport latest-download request failed with code: ${response.code}")
                    return@withContext null
                }
                val json = JSONObject(response.body?.string() ?: return@withContext null)
                if (!json.optBoolean("success", false)) {
                    Log.w(TAG, "sflatransport latest-download response was not successful")
                    return@withContext null
                }
                json
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching sflatransport latest release", e)
            null
        }
    }

    /**
     * Legacy method for backward compatibility.
     * Fetches remote version from the raw VERSION file.
     */
    suspend fun fetchRemoteVersion(): String? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(VERSION_URL)
                .header("User-Agent", "KiduyuTV-Android")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    response.body?.string()?.trim()
                } else null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching remote version", e)
            null
        }
    }

    /**
     * Cleans a version string by removing platform suffixes and 'v' prefix.
     * Examples:
     * - "1.1.76-phone" -> "1.1.76"
     * - "1.1.76-tv" -> "1.1.76"
     * - "v1.1.76" -> "1.1.76"
     */
    fun cleanVersionString(version: String): String {
        return version
            .removePrefix("v")
            .split("-")[0]
            .trim()
    }

    /**
     * Checks if the remote version is newer than the local version.
     * Handles platform-specific suffixes and 'v' prefix.
     */
    fun isNewerVersion(remote: String, local: String = BuildConfig.VERSION_NAME): Boolean {
        return try {
            val cleanedRemote = cleanVersionString(remote)
            val cleanedLocal = cleanVersionString(local)

            // Helper to extract only numeric part from a version segment (e.g., "73-phone" -> 73)
            fun String.toNumericPart(): Int = this.takeWhile { it.isDigit() }.toIntOrNull() ?: 0

            val remoteParts = cleanedRemote.split(".").map { it.toNumericPart() }
            val localParts = cleanedLocal.split(".").map { it.toNumericPart() }

            val maxLength = maxOf(remoteParts.size, localParts.size)
            for (i in 0 until maxLength) {
                val r = remoteParts.getOrElse(i) { 0 }
                val l = localParts.getOrElse(i) { 0 }
                if (r > l) return true
                if (l > r) return false
            }
            false
        } catch (e: Exception) {
            // Fallback: strip everything but dots and digits for a basic comparison
            val rClean = cleanVersionString(remote).filter { it.isDigit() || it == '.' }
            val lClean = cleanVersionString(local).filter { it.isDigit() || it == '.' }
            rClean > lClean
        }
    }

    /**
     * Determines if the current device is a TV.
     * Uses UiModeManager as the primary (authoritative) check,
     * with system feature and model string checks as fallbacks.
     */
    fun isTvDevice(context: Context): Boolean {
        // Primary check: UiModeManager is the official Android API for this
        val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        if (uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION) {
            Log.i(TAG, "TV detected via UiModeManager")
            return true
        }

        val packageManager = context.packageManager

        // Secondary: system feature flags
        if (packageManager.hasSystemFeature("amazon.hardware.fire_tv")) {
            Log.i(TAG, "TV detected via Fire TV feature")
            return true
        }
        if (packageManager.hasSystemFeature("android.software.leanback") ||
            packageManager.hasSystemFeature("android.software.leanback_only") ||
            packageManager.hasSystemFeature("android.hardware.type.tv")
        ) {
            Log.i(TAG, "TV detected via leanback/tv feature")
            return true
        }

        // Tertiary: model string heuristics (least reliable, keep as last resort)
        val model = Build.MODEL
        val isTvBuild = model.contains("TV", ignoreCase = true) ||
                        model.contains("AFT", ignoreCase = true) ||
                        model.contains("Chromecast", ignoreCase = true)

        Log.i(TAG, "TV model heuristic for '$model': $isTvBuild")
        return isTvBuild
    }

    /**
     * Determines whether the device is an Amazon Fire TV device.
     *
     * Fire TV devices do not consistently expose Google Play Services, so ad
     * initialization uses this narrower check when selecting secondary ad
     * network eligibility. The Amazon feature flag is preferred, with the
     * manufacturer and AFT model checks retained for older Fire OS releases.
     */
    fun isFireTvDevice(context: Context): Boolean {
        val packageManager = context.packageManager
        val hasFireTvFeature = packageManager.hasSystemFeature("amazon.hardware.fire_tv")
        val manufacturer = Build.MANUFACTURER
        val model = Build.MODEL
        val isAmazonDevice = manufacturer.equals("Amazon", ignoreCase = true)
        val hasFireTvModel = model.startsWith("AFT", ignoreCase = true)

        val isFireTv = hasFireTvFeature || (isAmazonDevice && hasFireTvModel)
        Log.i(
            TAG,
            "Fire TV detection: feature=$hasFireTvFeature, " +
                "manufacturer=$manufacturer, model=$model, result=$isFireTv"
        )
        return isFireTv
    }

    /**
     * Determines the appropriate device type string for APK matching.
     * Returns "tv" for TV devices, "phone" for mobile devices.
     */
    fun getDeviceType(context: Context): String {
        val isTv = isTvDevice(context)
        Log.i(TAG, "Detected device type: ${if (isTv) "TV" else "PHONE"}")
        return if (isTv) DEVICE_TYPE_TV else DEVICE_TYPE_PHONE
    }

    /**
     * Returns whether a configured Firebase APK URL is for this device flavor
     * and one of the ABIs supported by the installed device.
     */
    fun isApkUrlCompatible(context: Context, url: String): Boolean {
        val fileName = Uri.parse(url).lastPathSegment.orEmpty().lowercase(Locale.ROOT)
        if (fileName.isBlank() || !fileName.endsWith(".apk")) return false

        val deviceType = getDeviceType(context)
        val supportedAbis = Build.SUPPORTED_ABIS
            .map { it.lowercase(Locale.ROOT) }
            .filter { it in RELEASE_APK_ABIS }

        val matchesDevice = fileName.contains("kiduyutv-$deviceType-")
        val matchesAbi = supportedAbis.any { fileName.endsWith("-$it.apk") }
        val compatible = matchesDevice && matchesAbi
        Log.i(
            TAG,
            "Firebase APK compatibility: file=$fileName, device=$deviceType, " +
                "supportedAbis=${supportedAbis.joinToString()}, compatible=$compatible"
        )
        return compatible
    }

    /** Creates download metadata for a validated direct APK URL. */
    fun apkInfoFromUrl(url: String, version: String? = null): ApkInfo? {
        val fileName = Uri.parse(url).lastPathSegment?.takeIf { it.endsWith(".apk", ignoreCase = true) }
            ?: return null
        return ApkInfo(
            url = url,
            fileName = fileName,
            version = extractVersionFromApkName(fileName) ?: version,
            buildNumber = extractBuildNumber(fileName)
        )
    }

    /**
     * Uses the installed product flavor when it is available. This avoids relying
     * on hardware heuristics when a TV build is running on non-TV hardware (or
     * vice versa), while retaining those heuristics for non-flavored builds.
     */
    private fun getInstalledAppType(context: Context): String {
        return BuildConfig.FLAVOR
            .lowercase(Locale.ROOT)
            .takeIf { it == DEVICE_TYPE_TV || it == DEVICE_TYPE_PHONE }
            ?: getDeviceType(context)
    }

    /**
     * Returns supported release ABIs in Android's preference order.
     */
    private fun getSupportedReleaseAbis(): List<String> {
        return Build.SUPPORTED_ABIS
            .asSequence()
            .map { it.lowercase(Locale.ROOT) }
            .filter { it in RELEASE_APK_ABIS }
            .distinct()
            .toList()
    }

    /**
     * Extracts the version string from an APK filename.
     * Example: "KiduyuTV-phone-release-1.1.76-phone-tv-build383.apk" -> "1.1.76"
     */
    private fun extractVersionFromApkName(fileName: String): String? {
        // Pattern: KiduyuTV-{device}-release-{version}-{device}-{type}-build{number}.apk
        // We need to extract the version part which comes after "release-"
        val releasePattern = Regex("release[-_]([0-9]+\\.[0-9]+\\.[0-9]+)")
        return releasePattern.find(fileName)?.groupValues?.getOrNull(1)
    }

    /**
     * Extracts the build number from an APK filename.
     * Example: "KiduyuTV-phone-release-1.1.76-phone-tv-build383.apk" -> 383
     */
    private fun extractBuildNumber(fileName: String): Int {
        val buildPattern = Regex("build(\\d+)")
        return buildPattern.find(fileName)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: -1
    }

    /**
     * Checks if an APK filename matches the current device type based on filename prefix.
     * TV APKs start with "KiduyuTV-tv-release"
     * Phone APKs start with "KiduyuTV-phone-release"
     * 
     * Note: Both APK names contain "-phone-tv-" in them, so we must check the prefix
     * instead of just searching for patterns within the filename.
     */
    private fun matchesDeviceType(fileName: String, deviceType: String): Boolean {
        val lowerName = fileName.lowercase(Locale.ROOT)
        
        // Check the prefix to determine device type
        // TV APK: "kiduyutv-tv-release-..."
        // Phone APK: "kiduyutv-phone-release-..."
        return when (deviceType) {
            DEVICE_TYPE_TV -> lowerName.startsWith("kiduyutv-tv-release")
            DEVICE_TYPE_PHONE -> lowerName.startsWith("kiduyutv-phone-release")
            else -> true
        }
    }

    /**
     * Extracts the ABI suffix used by release assets, for example
     * "KiduyuTV-tv-release-1.1.880-build1237-arm64-v8a.apk".
     */
    private fun extractAbiFromApkName(fileName: String): String? {
        val lowerName = fileName.lowercase(Locale.ROOT)
        return RELEASE_APK_ABIS.firstOrNull { abi ->
            lowerName.endsWith("-$abi.apk")
        }
    }

    /**
     * Fetches the best APK info from GitHub releases based on the installed app
     * flavor and the device's ABI preference order. A TV install therefore only
     * receives TV APKs, a phone install only receives phone APKs, and neither
     * install receives an APK for an unsupported CPU architecture.
     * 
     * Returns ApkInfo containing URL, filename, version, and build number.
     * 
     * APK naming convention:
     * - TV: KiduyuTV-tv-release-X.X.X-buildYYY-arm64-v8a.apk
     * - Phone: KiduyuTV-phone-release-X.X.X-buildYYY-arm64-v8a.apk
     */
    suspend fun fetchBestApkInfo(context: Context): ApkInfo? = withContext(Dispatchers.IO) {
        try {
            val appType = getInstalledAppType(context)
            val supportedAbis = getSupportedReleaseAbis()
            if (supportedAbis.isEmpty()) {
                Log.w(TAG, "No supported release ABI found in ${Build.SUPPORTED_ABIS.joinToString()}")
                return@withContext null
            }
            Log.i(
                TAG,
                "Fetching APK for app type: $appType; ABI preference=${supportedAbis.joinToString()}"
            )

            val request = Request.Builder()
                .url(GITHUB_RELEASES_API_URL)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "KiduyuTV-Android")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.w(TAG, "GitHub API request failed with code: ${response.code}")
                    return@withContext null
                }

                val jsonString = response.body?.string() ?: return@withContext null
                val releases = JSONArray(jsonString)

                // Iterate through releases to find the best APK
                for (i in 0 until releases.length()) {
                    val release = releases.getJSONObject(i)
                    
                    // Skip prereleases
                    if (release.optBoolean("prerelease", false)) continue

                    val assets = release.getJSONArray("assets")
                    var bestApkInfoForRelease: ApkInfo? = null
                    var bestAbiRank = Int.MAX_VALUE
                    var bestBuildNumber = -1
                    
                    for (j in 0 until assets.length()) {
                        val asset = assets.getJSONObject(j)
                        val name = asset.optString("name", "")

                        // Skip non-APK files and debug builds
                        val lowerName = name.lowercase(Locale.ROOT)
                        if (!lowerName.endsWith(".apk") ||
                            lowerName.contains("debug") ||
                            !lowerName.contains("release")) {
                            continue
                        }

                        if (!matchesDeviceType(name, appType)) {
                            Log.i(TAG, "Skipping APK (app type mismatch): $name for app type: $appType")
                            continue
                        }

                        val abi = extractAbiFromApkName(name)
                        val abiRank = abi?.let(supportedAbis::indexOf) ?: -1
                        if (abiRank < 0) {
                            Log.i(
                                TAG,
                                "Skipping APK (unsupported or missing ABI): $name; supported=${supportedAbis.joinToString()}"
                            )
                            continue
                        }

                        // Extract version and build number
                        val version = extractVersionFromApkName(name)
                        val buildNumber = extractBuildNumber(name)

                        Log.i(TAG, "Found matching APK: $name, ABI: $abi, version: $version, build: $buildNumber")

                        // Prefer the device's first supported ABI. Build number is
                        // only a tie-breaker among assets with the same ABI.
                        if (abiRank < bestAbiRank ||
                            (abiRank == bestAbiRank && buildNumber > bestBuildNumber)) {
                            val apkUrl = asset.optString("browser_download_url", null)
                            if (apkUrl != null) {
                                bestAbiRank = abiRank
                                bestBuildNumber = buildNumber
                                bestApkInfoForRelease = ApkInfo(
                                    url = apkUrl,
                                    fileName = name,
                                    version = version,
                                    buildNumber = buildNumber,
                                    sizeBytes = asset.optLong("size", -1L)
                                )
                            }
                        }
                    }

                    // If we found a valid APK in this release, we're done
                    // (releases are ordered by date, so first match is likely the best)
                    if (bestApkInfoForRelease != null) {
                        Log.i(
                            TAG,
                            "Selected APK: ${bestApkInfoForRelease.fileName}, " +
                                "version=${bestApkInfoForRelease.version}, " +
                                "build=${bestApkInfoForRelease.buildNumber}"
                        )
                        return@use bestApkInfoForRelease
                    }
                }

                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching best APK info", e)
            null
        }
    }

    /**
     * Fallback lookup for devices whose generated flavor or ABI list cannot be
     * matched by [fetchBestApkInfo]. It uses the runtime device type and the
     * latest non-prerelease release, then selects a matching asset URL.
     */
    suspend fun fetchLatestReleaseApkInfoFallback(context: Context): ApkInfo? = withContext(Dispatchers.IO) {
        try {
            val deviceType = getDeviceType(context)
            val supportedAbis = Build.SUPPORTED_ABIS
                .asSequence()
                .map { it.lowercase(Locale.ROOT) }
                .filter { it in RELEASE_APK_ABIS }
                .distinct()
                .toList()
                .ifEmpty {
                    listOfNotNull(Build.CPU_ABI?.lowercase(Locale.ROOT)?.takeIf { it in RELEASE_APK_ABIS })
                }

            if (supportedAbis.isEmpty()) {
                Log.w(TAG, "Fallback GitHub lookup has no supported ABI for ${Build.SUPPORTED_ABIS.joinToString()}")
                return@withContext null
            }

            val request = Request.Builder()
                .url("https://api.github.com/repos/kiduyu-klaus/KiduyuTv_final/releases/latest")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "KiduyuTV-Android")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.w(TAG, "Fallback GitHub release request failed with code: ${response.code}")
                    return@withContext null
                }

                val release = JSONObject(response.body?.string() ?: return@withContext null)
                if (release.optBoolean("prerelease", false)) return@withContext null
                val releaseVersion = release.optString("tag_name", "").removePrefix("v").trim()
                val assets = release.optJSONArray("assets") ?: return@withContext null

                for (abi in supportedAbis) {
                    for (index in 0 until assets.length()) {
                        val asset = assets.optJSONObject(index) ?: continue
                        val name = asset.optString("name", "")
                        val lowerName = name.lowercase(Locale.ROOT)
                        if (!lowerName.endsWith(".apk") ||
                            lowerName.contains("debug") ||
                            !lowerName.contains("release") ||
                            !lowerName.contains("kiduyutv-$deviceType-") ||
                            !lowerName.endsWith("-$abi.apk")
                        ) continue

                        val url = asset.optString("browser_download_url", "").takeIf { it.isNotBlank() }
                            ?: continue
                        val result = ApkInfo(
                            url = url,
                            fileName = name,
                            // The GitHub release tag is authoritative. APK filenames
                            // can lag behind the tag when assets are replaced.
                            version = releaseVersion.ifBlank { extractVersionFromApkName(name).orEmpty() },
                            buildNumber = extractBuildNumber(name),
                            sizeBytes = asset.optLong("size", -1L)
                        )
                        Log.i(TAG, "Fallback selected GitHub APK: ${result.fileName} for $deviceType/$abi")
                        return@withContext result
                    }
                }

                Log.w(TAG, "No fallback GitHub APK matched $deviceType/${supportedAbis.joinToString()}")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching fallback GitHub APK", e)
            null
        }
    }

    /**
     * Legacy method for backward compatibility.
     * Fetches the best APK URL from GitHub releases based on device type.
     */
    suspend fun fetchBestApkUrl(context: Context): String? {
        return fetchBestApkInfo(context)?.url
    }

    /**
     * Legacy method for backward compatibility.
     * Fetches the latest APK URL without device-specific filtering.
     */
    suspend fun fetchLatestApkUrl(): String? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(GITHUB_RELEASES_API_URL)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "KiduyuTV-Android")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null

                val jsonString = response.body?.string() ?: return@withContext null
                val releases = JSONArray(jsonString)

                var bestApkUrl: String? = null
                var maxBuildNumber = -1

                for (i in 0 until releases.length()) {
                    val release = releases.getJSONObject(i)
                    if (release.optBoolean("prerelease", false)) continue

                    val assets = release.getJSONArray("assets")
                    for (j in 0 until assets.length()) {
                        val asset = assets.getJSONObject(j)
                        val name = asset.optString("name", "").lowercase()

                        if (name.endsWith(".apk") &&
                            name.contains("release") &&
                            !name.contains("debug")
                        ) {
                            val buildMatch = Regex("build(\\d+)").find(name)
                            val buildNumber = buildMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: -1
                            
                            if (buildNumber > maxBuildNumber) {
                                maxBuildNumber = buildNumber
                                bestApkUrl = asset.optString("browser_download_url", null)
                            }
                        }
                    }
                    if (bestApkUrl != null) break
                }
                bestApkUrl
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching APK URL", e)
            null
        }
    }

    // ── Local APK cache validation ────────────────────────────────────────────

    private const val PREFS_APK_CACHE   = "apk_cache_meta"
    private const val KEY_APK_FILE_NAME = "cached_apk_file_name"
    private const val KEY_APK_SIZE      = "cached_apk_size_bytes"

    /**
     * Persists the metadata of a successfully downloaded APK so we can
     * validate the cached file on the next launch without re-fetching GitHub.
     */
    fun saveDownloadedApkMeta(context: Context, apkInfo: ApkInfo) {
        context.getSharedPreferences(PREFS_APK_CACHE, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_APK_FILE_NAME, apkInfo.fileName)
            .putLong(KEY_APK_SIZE, apkInfo.sizeBytes)
            .apply()
        Log.i(TAG, "Saved APK meta: ${apkInfo.fileName}, size=${apkInfo.sizeBytes}")
    }

    /**
     * Returns true only when ALL of the following hold:
     *
     * 1. The local APK file exists on disk.
     * 2. The cached filename matches [apkInfo.fileName] — same version AND same
     *    device type (TV vs Phone), because the filename encodes both.
     * 3. The file size on disk matches the expected size from GitHub.
     *    If GitHub didn't report a size (sizeBytes == -1) the size check is
     *    skipped so a version/name match alone is sufficient.
     *
     * Any failure means the cached file is stale, wrong device type, or
     * incomplete — caller should delete it and re-download.
     */
    fun isLocalApkValid(context: Context, apkInfo: ApkInfo): Boolean {
        val localFile = getLocalApkFile(context)

        if (!localFile.exists()) {
            Log.i(TAG, "No local APK file found")
            return false
        }

        val prefs = context.getSharedPreferences(PREFS_APK_CACHE, Context.MODE_PRIVATE)
        val cachedName = prefs.getString(KEY_APK_FILE_NAME, null)
        val cachedSize = prefs.getLong(KEY_APK_SIZE, -1L)

        // 1. Filename must match exactly (encodes version + device type)
        if (cachedName != apkInfo.fileName) {
            Log.i(TAG, "Cached APK name mismatch: cached=$cachedName expected=${apkInfo.fileName}")
            return false
        }

        // 2. File size must match (skip if GitHub size unknown)
        val localSize = localFile.length()
        if (apkInfo.sizeBytes > 0 && localSize != apkInfo.sizeBytes) {
            Log.w(TAG, "Cached APK size mismatch: local=$localSize expected=${apkInfo.sizeBytes}")
            return false
        }

        // 3. Sanity-check the cached size prefs entry if GitHub size is unavailable
        if (apkInfo.sizeBytes <= 0 && cachedSize > 0 && localSize != cachedSize) {
            Log.w(TAG, "Cached APK size mismatch (prefs): local=$localSize cached=$cachedSize")
            return false
        }

        Log.i(TAG, "Local APK is valid: ${apkInfo.fileName} ($localSize bytes)")
        return true
    }

    /**
     * Returns the local APK file path used for updates.
     */
    fun getLocalApkFile(context: Context): File {
        return File(context.getExternalFilesDir(null), "kiduyutv-update.apk")
    }

    /**
     * Downloads an APK file and reports progress.
     * Uses OkHttpClient for better network performance and timeout handling.
     * 
     * @param context Application context for accessing file storage.
     * @param apkInfo ApkInfo object containing URL and filename.
     * @param onProgress Callback function to report download progress (0-100) and filename.
     * @return The downloaded File object, or null if the download failed.
     */
    suspend fun downloadApk(
        context: Context,
        apkInfo: ApkInfo,
        onProgress: (Int, String) -> Unit
    ): File? = withContext(Dispatchers.IO) {
        try {
            Log.i(TAG, "Starting download: ${apkInfo.fileName}")
            
            val request = Request.Builder()
                .url(apkInfo.url)
                .header("User-Agent", "KiduyuTV-Android")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.e(TAG, "Download request failed with code: ${response.code}")
                    return@withContext null
                }

                val body = response.body ?: return@withContext null
                val totalBytes = body.contentLength()
                val outFile = getLocalApkFile(context)

                body.byteStream().use { input ->
                    FileOutputStream(outFile).use { output ->
                        val buffer = ByteArray(8192)
                        var downloaded = 0L
                        var read: Int

                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0) {
                                val pct = ((downloaded * 100) / totalBytes).toInt()
                                withContext(Dispatchers.Main) {
                                    onProgress(pct.coerceIn(0, 100), apkInfo.fileName)
                                }
                            }
                        }
                    }
                }

                Log.i(TAG, "APK downloaded successfully: ${outFile.absolutePath}")
                outFile
            }
        } catch (e: Exception) {
            Log.e(TAG, "APK download failed", e)
            null
        }
    }

    /**
     * Legacy download method for backward compatibility.
     * Downloads an APK file using the URL string.
     */
    suspend fun downloadApk(
        context: Context,
        apkUrl: String,
        onProgress: (Int) -> Unit
    ): File? = withContext(Dispatchers.IO) {
        try {
            Log.i(TAG, "Starting download from URL: $apkUrl")
            
            val request = Request.Builder()
                .url(apkUrl)
                .header("User-Agent", "KiduyuTV-Android")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.e(TAG, "Download request failed with code: ${response.code}")
                    return@withContext null
                }

                val body = response.body ?: return@withContext null
                val totalBytes = body.contentLength()
                val outFile = File(context.getExternalFilesDir(null), "kiduyutv-update.apk")

                body.byteStream().use { input ->
                    FileOutputStream(outFile).use { output ->
                        val buffer = ByteArray(8192)
                        var downloaded = 0L
                        var read: Int

                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0) {
                                val pct = ((downloaded * 100) / totalBytes).toInt()
                                withContext(Dispatchers.Main) {
                                    onProgress(pct.coerceIn(0, 100))
                                }
                            }
                        }
                    }
                }

                Log.i(TAG, "APK downloaded successfully: ${outFile.absolutePath}")
                outFile
            }
        } catch (e: Exception) {
            Log.e(TAG, "APK download failed", e)
            null
        }
    }

    /**
     * Initiates the APK installation process using FileProvider.
     */
    fun installApk(context: Context, apkFile: File) {
        try {
            AppOpenAdObserver.suppressForExternalActivity()
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_INSTALL_PACKAGE).apply {
                data = uri
                flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or 
                        Intent.FLAG_ACTIVITY_NEW_TASK
                putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
                putExtra(Intent.EXTRA_RETURN_RESULT, true)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to install APK", e)
            // Fallback to older method if FileProvider fails
            try {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(Uri.fromFile(apkFile), "application/vnd.android.package-archive")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            } catch (e2: Exception) {
                Log.e(TAG, "Fallback install also failed", e2)
            }
        }
    }

    /**
     * Creates an intent for APK installation that can be launched with ActivityResultLauncher.
     * Returns the intent to be used with activity result APIs.
     */
    fun getInstallIntent(context: Context, apkFile: File): Intent? {
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                apkFile
            )
            Intent(Intent.ACTION_INSTALL_PACKAGE).apply {
                data = uri
                flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or 
                        Intent.FLAG_ACTIVITY_NEW_TASK
                putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
                putExtra(Intent.EXTRA_RETURN_RESULT, true)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create install intent", e)
            null
        }
    }

    /**
     * Checks if the app has permission to install packages from unknown sources.
     * For Android 8.0+ (API 26), this permission must be granted at runtime.
     */
    fun checkPermissionAndInstall(context: Context, apkFile: File, onPermissionRequired: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (!context.packageManager.canRequestPackageInstalls()) {
                onPermissionRequired()
                return
            }
        }
        installApk(context, apkFile)
    }

    /**
     * Opens the system settings page where users can grant 
     * permission to install unknown apps.
     */
    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            AppOpenAdObserver.suppressForExternalActivity()
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } else {
            // For older Android versions, open app settings
            val intent = Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    // ── Build Release Annotated String ────────────────────────────────────────────
    fun buildReleaseAnnotatedString(body: String): AnnotatedString {
        return buildAnnotatedString {
            val lines = body.lines()
            var reachedDownloadsSection = false
            var reachedKeyChangesSection = false
    
            lines.forEach { rawLine ->
                val line = rawLine.trim()

                if (line.startsWith("Key changes", ignoreCase = true)) {
                    reachedKeyChangesSection = true
                }
                if (!reachedKeyChangesSection) return@forEach

                // Ignore everything from "### Downloads" onward.
                if (line.startsWith("### Downloads", ignoreCase = true)) {
                    reachedDownloadsSection = true
                }
                if (reachedDownloadsSection) return@forEach
    
                when {
                    // 🔥 Main section header
                    line.startsWith("Key changes", ignoreCase = true) -> {
                        appendLine()
                        pushStyle(
                            SpanStyle(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF4CAF50)
                            )
                        )
                        append("Key changes")
                        pop()
                        appendLine("\n")
                    }
    
                    // 🧩 Subsections (e.g. **Package Reorganization**:)
                    line.startsWith("- **") && line.contains("**:") -> {
                        val title = line
                            .removePrefix("- **")
                            .substringBefore("**:")
    
                        append("• ")
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                        append(title)
                        pop()
                        append(":\n")
                    }
    
                    // 📌 Nested bullet points
                    line.startsWith("-") -> {
                        val content = line.removePrefix("-").trim()
                        append("• $content\n")
                    }
    
                    // Divider
                    line.startsWith("---") -> {
                        appendLine()
                    }
    
                    // Normal text
                    line.isNotBlank() -> {
                        append(line)
                        appendLine()
                    }
                }
            }
        }
    }

    suspend fun fetchLatestReleaseAnnotated(): AnnotatedString? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("https://api.github.com/repos/kiduyu-klaus/KiduyuTv_final/releases/latest")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "KiduyuTV-Android")
                .build()
    
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
    
                val jsonString = response.body?.string() ?: return@withContext null
                val json = JSONObject(jsonString)
    
                val body = json.optString("body", "")
                buildReleaseAnnotatedString(body)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching annotated release body", e)
            null
        }
    }
}
