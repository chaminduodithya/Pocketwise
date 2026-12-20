package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.webkit.MimeTypeMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.UUID

object ImageStorageHelper {
    const val GOAL_IMAGES_DIR = "goal_images"
    const val RECEIPT_IMAGES_DIR = "receipt_images"

    private const val MAX_IMAGE_DIMENSION_PX = 1440
    private const val JPEG_QUALITY = 88
    private const val MAX_DOWNLOAD_BYTES = 20L * 1024L * 1024L

    private val allowedExtensions = setOf("jpg", "jpeg", "png", "webp")

    /**
     * Copies and normalizes a picked [sourceUri] into app-private internal storage ([Context.getFilesDir])
     * so the image remains readable across app restarts, process death, and cache eviction without
     * needing storage permissions or relying on temporary Photo Picker URI grants.
     */
    suspend fun persistPickedImage(
        context: Context,
        sourceUri: Uri,
        subdirectory: String
    ): String? = withContext(Dispatchers.IO) {
        val targetDir = File(context.filesDir, subdirectory)
        if (isUriInsideDirectory(sourceUri, targetDir)) {
            val existingFile = sourceUri.path?.let(::File)
            if (existingFile != null && existingFile.exists() && existingFile.length() > 0L) {
                return@withContext sourceUri.toString()
            }
        }

        val tempFile = createTempCacheFile(context)
        try {
            val copiedBytes = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: 0L

            if (copiedBytes <= 0L || !tempFile.exists() || tempFile.length() <= 0L) {
                return@withContext null
            }

            val mimeType = runCatching { context.contentResolver.getType(sourceUri) }.getOrNull()
            val fallbackExt = resolveExtension(mimeType, sourceUri.lastPathSegment)
            persistNormalizedFromTempFile(tempFile, targetDir, subdirectory, fallbackExt)
        } catch (_: Throwable) {
            null
        } finally {
            tempFile.delete()
        }
    }

    /**
     * Downloads an `http://` or `https://` image URL into app-private persistent storage so web-linked
     * goal photos continue displaying offline and never disappear if remote hotlinks expire or evict.
     */
    suspend fun persistImageFromUrl(
        context: Context,
        urlString: String,
        subdirectory: String
    ): String? = withContext(Dispatchers.IO) {
        val trimmed = urlString.trim()
        if (!trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return@withContext null
        }

        val targetDir = File(context.filesDir, subdirectory)
        val tempFile = createTempCacheFile(context)
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(trimmed).openConnection() as? HttpURLConnection)?.apply {
                connectTimeout = 8_000
                readTimeout = 10_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Pocketwise-Android/1.0")
            } ?: return@withContext null

            val code = connection.responseCode
            if (code !in 200..299) {
                return@withContext null
            }

            val contentType = connection.contentType?.substringBefore(';')?.trim()
            var totalBytes = 0L
            connection.inputStream.use { input ->
                tempFile.outputStream().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > MAX_DOWNLOAD_BYTES) {
                            return@withContext null
                        }
                        output.write(buffer, 0, read)
                    }
                }
            }

            if (totalBytes <= 0L || !tempFile.exists() || tempFile.length() <= 0L) {
                return@withContext null
            }

            val fallbackExt = resolveExtension(contentType, Uri.parse(trimmed).lastPathSegment)
            persistNormalizedFromTempFile(tempFile, targetDir, subdirectory, fallbackExt)
        } catch (_: Throwable) {
            null
        } finally {
            connection?.disconnect()
            tempFile.delete()
        }
    }

    /**
     * Converts a stored URI string into a Coil-friendly model (preferring a direct [File] for
     * `file://` URIs so local images always bypass URI parsing quirks).
     */
    fun toCoilModel(uriString: String?): Any? {
        if (uriString.isNullOrBlank()) return null
        if (uriString.startsWith("file:", ignoreCase = true)) {
            val path = runCatching { java.net.URI(uriString).path }.getOrNull()
            if (!path.isNullOrBlank()) {
                return File(path)
            }
        }
        return uriString
    }

    fun isLocalFileMissing(uriString: String?): Boolean {
        if (uriString.isNullOrBlank()) return false
        if (!uriString.startsWith("file:", ignoreCase = true)) return false
        val path = runCatching { java.net.URI(uriString).path }.getOrNull() ?: return true
        val file = File(path)
        return !file.exists() || file.length() <= 0L
    }

    fun isOwnedLocalImage(context: Context, uriString: String?): Boolean {
        if (uriString.isNullOrBlank()) return false
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return false
        val goalDir = File(context.filesDir, GOAL_IMAGES_DIR)
        val receiptDir = File(context.filesDir, RECEIPT_IMAGES_DIR)
        return isUriInsideDirectory(uri, goalDir) || isUriInsideDirectory(uri, receiptDir)
    }

    fun deleteOwnedImage(context: Context, uriString: String?) {
        if (!isOwnedLocalImage(context, uriString)) return
        val path = runCatching { Uri.parse(uriString).path }.getOrNull() ?: return
        runCatching {
            val file = File(path)
            if (file.exists()) {
                file.delete()
            }
        }
    }

    private fun createTempCacheFile(context: Context): File {
        val dir = context.cacheDir
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "img_tmp_${UUID.randomUUID()}")
    }

    private fun persistNormalizedFromTempFile(
        tempFile: File,
        targetDir: File,
        subdirectory: String,
        fallbackExt: String
    ): String? {
        if (!targetDir.exists() && !targetDir.mkdirs()) {
            return null
        }
        val prefix = if (subdirectory == RECEIPT_IMAGES_DIR) "receipt" else "goal"
        val normalizedDest = File(targetDir, "${prefix}_${UUID.randomUUID()}.jpg")
        if (decodeAndNormalizeToJpeg(tempFile, normalizedDest)) {
            if (normalizedDest.exists() && normalizedDest.length() > 0L) {
                return Uri.fromFile(normalizedDest).toString()
            }
        }
        normalizedDest.delete()

        val rawDest = File(targetDir, "${prefix}_${UUID.randomUUID()}.$fallbackExt")
        return runCatching {
            tempFile.copyTo(rawDest, overwrite = true)
            if (rawDest.exists() && rawDest.length() > 0L) {
                Uri.fromFile(rawDest).toString()
            } else {
                rawDest.delete()
                null
            }
        }.getOrElse {
            rawDest.delete()
            null
        }
    }

    private fun decodeAndNormalizeToJpeg(sourceFile: File, destFile: File): Boolean {
        return runCatching {
            val bitmap: Bitmap? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(sourceFile)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    val h = info.size.height
                    val maxDim = maxOf(w, h)
                    if (maxDim > MAX_IMAGE_DIMENSION_PX && w > 0 && h > 0) {
                        val scale = MAX_IMAGE_DIMENSION_PX.toFloat() / maxDim.toFloat()
                        val targetW = (w * scale).toInt().coerceAtLeast(1)
                        val targetH = (h * scale).toInt().coerceAtLeast(1)
                        decoder.setTargetSize(targetW, targetH)
                    }
                }
            } else {
                decodeSampledAndRotatedLegacy(sourceFile)
            }

            if (bitmap == null) {
                false
            } else {
                try {
                    destFile.outputStream().use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                    }
                } finally {
                    bitmap.recycle()
                }
            }
        }.getOrDefault(false)
    }

    private fun decodeSampledAndRotatedLegacy(sourceFile: File): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(sourceFile.absolutePath, boundsOpts)
        val rawW = boundsOpts.outWidth
        val rawH = boundsOpts.outHeight
        if (rawW <= 0 || rawH <= 0) return null

        var sampleSize = 1
        while (maxOf(rawW / sampleSize, rawH / sampleSize) > MAX_IMAGE_DIMENSION_PX * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeFile(sourceFile.absolutePath, decodeOpts) ?: return null

        val orientation = runCatching {
            ExifInterface(sourceFile.absolutePath)
                .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        }

        val maxDim = maxOf(decoded.width, decoded.height)
        if (maxDim > MAX_IMAGE_DIMENSION_PX) {
            val scale = MAX_IMAGE_DIMENSION_PX.toFloat() / maxDim.toFloat()
            matrix.postScale(scale, scale)
        }

        if (matrix.isIdentity) {
            return decoded
        }

        val transformed = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        if (transformed !== decoded) {
            decoded.recycle()
        }
        return transformed
    }

    internal fun resolveExtension(mimeType: String?, pathHint: String?): String {
        val fromMime = if (!mimeType.isNullOrBlank()) {
            MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)?.lowercase(Locale.US)
        } else {
            null
        }
        if (fromMime != null && fromMime in allowedExtensions) {
            return fromMime
        }
        val fromPath = pathHint
            ?.substringAfterLast('.', "")
            ?.lowercase(Locale.US)
        return if (fromPath != null && fromPath in allowedExtensions) fromPath else "jpg"
    }

    internal fun isFileInsideDirectory(file: File, directory: File): Boolean {
        return runCatching {
            val dirCanonical = directory.canonicalPath.trimEnd(File.separatorChar) + File.separatorChar
            file.canonicalPath.startsWith(dirCanonical)
        }.getOrDefault(false)
    }

    private fun isUriInsideDirectory(uri: Uri, directory: File): Boolean {
        if (!"file".equals(uri.scheme, ignoreCase = true)) return false
        val path = uri.path ?: return false
        return isFileInsideDirectory(File(path), directory)
    }
}
