package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

sealed interface PendingAttachment {
    val displayName: String

    data class ImageAttachment(
        override val displayName: String,
        val localFilePath: String,
        val bitmap: Bitmap
    ) : PendingAttachment

    data class TextFileAttachment(
        override val displayName: String,
        val content: String
    ) : PendingAttachment
}

object AttachmentHelper {

    private const val MAX_IMAGE_DIMENSION = 1280
    private const val MAX_TEXT_CHARS = 40_000

    suspend fun loadAndCacheImage(context: Context, uri: Uri): PendingAttachment.ImageAttachment? {
        return withContext(Dispatchers.IO) {
            try {
                val displayName = resolveDisplayName(context, uri) ?: "gorsel.jpg"
                val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOptions)
                }

                val sampleSize = calculateInSampleSize(
                    boundsOptions.outWidth,
                    boundsOptions.outHeight,
                    MAX_IMAGE_DIMENSION,
                    MAX_IMAGE_DIMENSION
                )

                val decodeOptions = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                }
                val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOptions)
                } ?: return@withContext null

                val scaledBitmap = scaleBitmapIfNeeded(rawBitmap, MAX_IMAGE_DIMENSION)

                // Persist locally inside app storage so Room history images stay valid after restart
                val attachmentsDir = File(context.filesDir, "attachments").apply { mkdirs() }
                val outFile = File(attachmentsDir, "img_${UUID.randomUUID()}.jpg")
                FileOutputStream(outFile).use { fos ->
                    scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 86, fos)
                }

                PendingAttachment.ImageAttachment(
                    displayName = displayName,
                    localFilePath = outFile.absolutePath,
                    bitmap = scaledBitmap
                )
            } catch (_: Exception) {
                null
            }
        }
    }

    suspend fun loadBitmapFromPath(path: String): Bitmap? {
        return withContext(Dispatchers.IO) {
            try {
                val file = File(path)
                if (!file.exists()) return@withContext null
                BitmapFactory.decodeFile(file.absolutePath)
            } catch (_: Exception) {
                null
            }
        }
    }

    suspend fun loadTextFile(context: Context, uri: Uri): PendingAttachment.TextFileAttachment? {
        return withContext(Dispatchers.IO) {
            try {
                val displayName = resolveDisplayName(context, uri) ?: "kod_dosyasi.txt"
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
                    val buffer = StringBuilder()
                    val chunk = CharArray(4096)
                    var read = reader.read(chunk)
                    while (read != -1 && buffer.length < MAX_TEXT_CHARS) {
                        val remaining = MAX_TEXT_CHARS - buffer.length
                        buffer.append(chunk, 0, minOf(read, remaining))
                        read = reader.read(chunk)
                    }
                    buffer.toString()
                } ?: return@withContext null

                if (content.isBlank()) return@withContext null

                PendingAttachment.TextFileAttachment(
                    displayName = displayName,
                    content = content
                )
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && cursor.moveToFirst()) {
                    cursor.getString(nameIndex)
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun calculateInSampleSize(
        width: Int,
        height: Int,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            var halfHeight = height / 2
            var halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDimension && height <= maxDimension) return bitmap

        val ratio = width.toFloat() / height.toFloat()
        val targetWidth: Int
        val targetHeight: Int
        if (width > height) {
            targetWidth = maxDimension
            targetHeight = (maxDimension / ratio).toInt().coerceAtLeast(1)
        } else {
            targetHeight = maxDimension
            targetWidth = (maxDimension * ratio).toInt().coerceAtLeast(1)
        }
        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }
}
