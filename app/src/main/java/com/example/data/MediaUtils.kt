package com.example.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.InetAddress
import java.net.URI
import java.util.UUID
import java.util.concurrent.TimeUnit

object MediaUtils {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun resolveDrawableResId(context: Context, source: String): Int {
        if (!source.startsWith("res:")) return 0
        val name = source.removePrefix("res:")
        return context.resources.getIdentifier(name, "drawable", context.packageName)
    }

    fun resolveRawResId(context: Context, source: String): Int {
        if (!source.startsWith("raw:")) return 0
        val name = source.removePrefix("raw:")
        return context.resources.getIdentifier(name, "raw", context.packageName)
    }

    fun resolveCoilModel(context: Context, source: String): Any? {
        return when {
            source.startsWith("res:") -> {
                val resId = resolveDrawableResId(context, source)
                if (resId != 0) resId else null
            }
            source.startsWith("raw:") -> {
                val resId = resolveRawResId(context, source)
                if (resId != 0) {
                    Uri.parse("android.resource://${context.packageName}/$resId")
                } else null
            }
            source.startsWith("file://") -> {
                val file = File(source.removePrefix("file://"))
                if (isInsideAppMediaDir(context, file) && file.exists()) file else null
            }
            isValidHttpsUrl(source) -> source
            else -> null
        }
    }

    fun resolveVideoUri(context: Context, source: String): Uri? {
        return when {
            source.startsWith("raw:") -> {
                val resId = resolveRawResId(context, source)
                if (resId != 0) Uri.parse("android.resource://${context.packageName}/$resId") else null
            }
            source.startsWith("file://") -> {
                val file = File(source.removePrefix("file://"))
                if (isInsideAppMediaDir(context, file) && file.exists()) Uri.fromFile(file) else null
            }
            isValidHttpsUrl(source) -> Uri.parse(source)
            else -> null
        }
    }

    fun isValidHttpsUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || trimmed.length > 1024) return false
        return try {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase() ?: return false
            val host = uri.host?.lowercase() ?: return false
            if (scheme != "https") return false
            if (host == "localhost" || host.endsWith(".local") || host.endsWith(".internal")) return false
            if (host == "127.0.0.1" || host == "0.0.0.0" || host == "::1" || host == "169.254.169.254") return false
            if (host.startsWith("10.") || host.startsWith("192.168.")) return false
            if (host.matches(Regex("^172\\.(1[6-9]|2[0-9]|3[0-1])\\..*"))) return false
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun isInsideAppMediaDir(context: Context, file: File): Boolean {
        return try {
            val baseDir = File(context.filesDir, "media").canonicalFile
            val target = file.canonicalFile
            target.path.startsWith(baseDir.path + File.separator)
        } catch (_: Exception) {
            false
        }
    }

    private fun isPublicHostSafe(url: String): Boolean {
        return try {
            val uri = URI(url)
            val host = uri.host ?: return false
            val addresses = InetAddress.getAllByName(host)
            addresses.none { addr ->
                addr.isLoopbackAddress || addr.isSiteLocalAddress || addr.isLinkLocalAddress || addr.isAnyLocalAddress
            }
        } catch (_: Exception) {
            false
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    suspend fun saveImportedMedia(context: Context, uri: Uri, isVideo: Boolean): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val mediaDir = File(context.filesDir, "media").apply { mkdirs() }
                val ext = if (isVideo) "mp4" else "jpg"
                val dest = File(mediaDir, "${UUID.randomUUID()}.$ext")
                val input: InputStream = context.contentResolver.openInputStream(uri)
                    ?: error("Unable to open selected file")
                input.use { inStream ->
                    FileOutputStream(dest).use { outStream ->
                        inStream.copyTo(outStream)
                    }
                }
                "file://${dest.absolutePath}"
            }
        }

    suspend fun downloadMediaToGallery(context: Context, item: GalleryItem): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val isVideo = item.isVideo
                val safeName = item.titleEn
                    .lowercase()
                    .replace(Regex("[^a-z0-9]+"), "_")
                    .trim('_')
                    .take(36)
                    .ifBlank { "rishi_prompt" }
                val ext = if (isVideo) "mp4" else "jpg"
                val mime = if (isVideo) "video/mp4" else "image/jpeg"
                val fileName = "${safeName}_${System.currentTimeMillis()}.$ext"

                val sourceBytes: ByteArray = readSourceBytes(context, item.mediaSource)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val collection = if (isVideo) {
                        MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                    } else {
                        MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                    }
                    val folder = if (isVideo) {
                        "${Environment.DIRECTORY_MOVIES}/RishiYaduvanshi"
                    } else {
                        "${Environment.DIRECTORY_PICTURES}/RishiYaduvanshi"
                    }
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                        put(MediaStore.MediaColumns.MIME_TYPE, mime)
                        put(MediaStore.MediaColumns.RELATIVE_PATH, folder)
                        put(MediaStore.MediaColumns.IS_PENDING, 1)
                    }
                    val uri = context.contentResolver.insert(collection, values)
                        ?: error("Could not create MediaStore entry")
                    try {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(sourceBytes)
                        } ?: error("Output stream unavailable")
                        values.clear()
                        values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                        context.contentResolver.update(uri, values, null, null)
                        fileName
                    } catch (e: Exception) {
                        context.contentResolver.delete(uri, null, null)
                        throw e
                    }
                } else {
                    val baseDir = Environment.getExternalStoragePublicDirectory(
                        if (isVideo) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_PICTURES
                    )
                    val targetDir = File(baseDir, "RishiYaduvanshi").apply { mkdirs() }
                    val outFile = File(targetDir, fileName)
                    FileOutputStream(outFile).use { it.write(sourceBytes) }
                    fileName
                }
            }
        }

    suspend fun shareGalleryItem(context: Context, item: GalleryItem) =
        withContext(Dispatchers.IO) {
            val shareText = buildString {
                append(item.titleEn)
                if (item.titleHi.isNotBlank()) append(" / ${item.titleHi}")
                append("\n\nAI Prompt (${item.aiModel}):\n")
                append(item.promptText)
                append("\n\n— RISHI YADUVANSHI • Published by Rishab Yadav")
            }

            val shareIntent = Intent(Intent.ACTION_SEND)
            val cachedFile = runCatching {
                val bytes = readSourceBytes(context, item.mediaSource)
                val sharedDir = File(context.cacheDir, "shared").apply { mkdirs() }
                val ext = if (item.isVideo) "mp4" else "jpg"
                val file = File(sharedDir, "share_${item.id}.$ext")
                FileOutputStream(file).use { it.write(bytes) }
                file
            }.getOrNull()

            if (cachedFile != null && cachedFile.exists()) {
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    cachedFile
                )
                shareIntent.type = if (item.isVideo) "video/mp4" else "image/jpeg"
                shareIntent.putExtra(Intent.EXTRA_STREAM, uri)
                shareIntent.putExtra(Intent.EXTRA_TEXT, shareText)
                shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } else {
                shareIntent.type = "text/plain"
                shareIntent.putExtra(Intent.EXTRA_TEXT, shareText)
            }

            val chooser = Intent.createChooser(shareIntent, "Share via")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            withContext(Dispatchers.Main) {
                context.startActivity(chooser)
            }
        }

    private fun readSourceBytes(context: Context, source: String): ByteArray {
        return when {
            source.startsWith("res:") -> {
                val resId = resolveDrawableResId(context, source)
                require(resId != 0) { "Drawable resource not found" }
                context.resources.openRawResource(resId).use { it.readBytes() }
            }
            source.startsWith("raw:") -> {
                val resId = resolveRawResId(context, source)
                require(resId != 0) { "Video resource not found" }
                context.resources.openRawResource(resId).use { it.readBytes() }
            }
            source.startsWith("file://") -> {
                val file = File(source.removePrefix("file://"))
                require(isInsideAppMediaDir(context, file) && file.exists()) { "Local file missing" }
                file.readBytes()
            }
            isValidHttpsUrl(source) -> {
                require(isPublicHostSafe(source)) { "Blocked unsafe network host" }
                val request = Request.Builder().url(source).build()
                httpClient.newCall(request).execute().use { response ->
                    require(response.isSuccessful) { "HTTP ${response.code}" }
                    response.body?.bytes() ?: error("Empty response body")
                }
            }
            else -> error("Unsupported media source")
        }
    }
}
