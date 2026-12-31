package com.kiduyuk.klausk.kiduyutv.ui.player.directstream.api

import android.net.Uri
import android.util.Base64
import android.util.Log
import com.kiduyuk.klausk.kiduyutv.network.AndroidApp
import com.kiduyuk.klausk.kiduyutv.ui.player.directstream.model.SubtitleItem
import java.io.File
import java.security.MessageDigest
import java.util.Locale

/**
 * Materialises inline `data:` subtitle URIs into cache files.
 *
 * Some providers (Cinejoy, for one) inline the whole document as
 * `data:text/vtt;base64,...` and label it `application/octet-stream`. Media3
 * can open that scheme through its data source, but that source requires the
 * URI to contain exactly one comma, rewrites `+` to a space for non-base64
 * payloads, and decodes the entire body into memory. Decoding here keeps
 * playback on the existing file:// subtitle path and lets us sniff the real
 * format when the provider mislabels it.
 *
 * Call from Dispatchers.IO: this writes to the cache directory.
 */
internal object DataUriSubtitles {
    private const val TAG = "KiduyuLiteProvider"
    private const val PREFIX = "data:"
    private const val MAX_DECODED_BYTES = 2 * 1024 * 1024
    private const val CACHE_DIR = "directstream-subtitles"
    private const val MAX_CACHED_FILES = 64

    private const val MIME_VTT = "text/vtt"
    private const val MIME_SRT = "application/x-subrip"
    private const val MIME_SSA = "text/x-ssa"

    private val TEXT_MIME_TYPES = setOf(MIME_VTT, MIME_SRT, MIME_SSA)

    fun isDataUri(url: String): Boolean = url.startsWith(PREFIX, ignoreCase = true)

    /** Returns a cache-backed copy of [url], or null when the payload is unusable. */
    fun materialize(
        url: String,
        declaredMimeType: String,
        language: String?,
        label: String?,
        isDefault: Boolean
    ): SubtitleItem? {
        val body = if (url.startsWith(PREFIX, ignoreCase = true)) {
            url.substring(PREFIX.length)
        } else {
            url
        }
        val header = body.substringBefore(',')
        val payload = body.substringAfter(',', "")
        if (header.isEmpty() || payload.isEmpty()) {
            Log.w(TAG, "Inline subtitle rejected: malformed data URI")
            return null
        }

        val bytes = runCatching {
            if (header.contains(";base64", ignoreCase = true)) {
                decodeBase64(payload)
            } else {
                Uri.decode(payload).toByteArray(Charsets.UTF_8)
            }
        }.getOrNull()?.takeIf { it.isNotEmpty() && it.size <= MAX_DECODED_BYTES }
        if (bytes == null) {
            Log.w(TAG, "Inline subtitle rejected: undecodable or oversized payload (${payload.length} chars)")
            return null
        }

        val mimeType = sniffMimeType(bytes, header, declaredMimeType)
        if (mimeType == null) {
            Log.w(TAG, "Inline subtitle rejected: unsupported content (declared=${declaredMimeType.ifBlank { "-" }})")
            return null
        }

        val file = cacheFile(url, mimeType) ?: return null
        if (!file.exists() || file.length() == 0L) {
            val written = runCatching { file.writeBytes(bytes) }
            if (written.isFailure) {
                Log.w(TAG, "Inline subtitle could not be cached", written.exceptionOrNull())
                return null
            }
        }
        Log.i(TAG, "Inline subtitle cached mimeType=$mimeType bytes=${bytes.size}")
        return SubtitleItem(
            url = Uri.fromFile(file).toString(),
            mimeType = mimeType,
            language = language,
            label = label,
            headers = emptyMap(),
            isDefault = isDefault
        )
    }

    /** Tolerates whitespace, the URL-safe alphabet and stripped padding. */
    private fun decodeBase64(payload: String): ByteArray {
        val normalized = payload
            .filterNot { it.isWhitespace() }
            .replace('-', '+')
            .replace('_', '/')
            .trimEnd('=')
            .let { it + "=".repeat((4 - it.length % 4) % 4) }
        return Base64.decode(normalized, Base64.DEFAULT)
    }

    private fun sniffMimeType(bytes: ByteArray, header: String, declaredMimeType: String): String? {
        val head = bytes.take(64).toByteArray()
            .toString(Charsets.UTF_8)
            .trimStart('\uFEFF', ' ', '\r', '\n')
        val declaredInUri = header.substringBefore(';').lowercase(Locale.ROOT)
        return when {
            head.startsWith("WEBVTT", ignoreCase = true) -> MIME_VTT
            head.startsWith("[Script Info]", ignoreCase = true) -> MIME_SSA
            head.contains("-->") -> MIME_SRT
            declaredInUri in TEXT_MIME_TYPES -> declaredInUri
            declaredMimeType.lowercase(Locale.ROOT) in TEXT_MIME_TYPES ->
                declaredMimeType.lowercase(Locale.ROOT)
            else -> null
        }
    }

    private fun cacheFile(url: String, mimeType: String): File? = runCatching {
        val extension = when (mimeType) {
            MIME_SRT -> "srt"
            MIME_SSA -> "ass"
            else -> "vtt"
        }
        val directory = File(AndroidApp.instance.cacheDir, CACHE_DIR).apply { mkdirs() }
        prune(directory)
        File(directory, "${hashOf(url)}.$extension")
    }.getOrNull()

    /** Keeps the cache bounded; the player may still be reading a deleted file. */
    private fun prune(directory: File) {
        val files = directory.listFiles()?.filter { it.isFile } ?: return
        if (files.size <= MAX_CACHED_FILES) return
        files.sortedBy { it.lastModified() }
            .take(files.size - MAX_CACHED_FILES)
            .forEach { stale -> runCatching { stale.delete() } }
    }

    private fun hashOf(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray())
            .joinToString("") { "%02x".format(it.toInt() and 0xFF) }
            .take(32)
}
