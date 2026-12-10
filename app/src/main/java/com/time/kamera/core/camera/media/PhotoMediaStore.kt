package com.time.kamera.core.camera.media

import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.location.Location
import android.net.Uri
import android.provider.MediaStore
import android.util.Size
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LatestMediaItem(
    val uri: Uri,
    val thumbnail: Bitmap?,
    val isVideo: Boolean = false,
)

object PhotoMediaStore {
    const val RELATIVE_PICTURES_DIR = "Pictures/Kamera"
    const val RELATIVE_MOVIES_DIR = "Movies/Kamera"

    fun createPhotoContentValues(
        timestampMs: Long = System.currentTimeMillis(),
        suffix: String = "",
    ): ContentValues {
        val formatter = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US)
        val displayName = "IMG_${formatter.format(Date(timestampMs))}$suffix.jpg"
        return ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, RELATIVE_PICTURES_DIR)
        }
    }

    fun createVideoContentValues(
        timestampMs: Long = System.currentTimeMillis(),
        prefix: String = "VID",
    ): ContentValues {
        val formatter = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
        val displayName = "${prefix}_${formatter.format(Date(timestampMs))}.mp4"
        return ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, RELATIVE_MOVIES_DIR)
        }
    }

    suspend fun loadLatestKameraMedia(context: Context): LatestMediaItem? =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val latestPhoto = queryLatestMediaEntry(resolver, isVideo = false)
            val latestVideo = queryLatestMediaEntry(resolver, isVideo = true)

            val chosen =
                when {
                    latestPhoto == null -> latestVideo
                    latestVideo == null -> latestPhoto
                    latestVideo.dateAddedSec >= latestPhoto.dateAddedSec -> latestVideo
                    else -> latestPhoto
                } ?: return@withContext null

            val thumb = loadThumbnail(resolver, chosen.uri)
            LatestMediaItem(uri = chosen.uri, thumbnail = thumb, isVideo = chosen.isVideo)
        }

    suspend fun loadThumbnailForUri(
        context: Context,
        uri: Uri,
    ): Bitmap? =
        withContext(Dispatchers.IO) {
            loadThumbnail(context.contentResolver, uri)
        }

    fun saveVideoFileToMediaStore(
        context: Context,
        sourceFile: File,
        prefix: String = "TLAPSE",
    ): Uri {
        val resolver = context.contentResolver
        val values =
            createVideoContentValues(prefix = prefix).apply {
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        val uri =
            resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Failed to create MediaStore video entry")

        try {
            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            } ?: error("Failed to open video output stream")

            val doneValues =
                ContentValues().apply {
                    put(MediaStore.Video.Media.IS_PENDING, 0)
                }
            resolver.update(uri, doneValues, null, null)
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
        return uri
    }

    fun saveSquareCroppedFromFile(
        context: Context,
        sourceFile: File,
        mirrorHorizontal: Boolean,
        location: Location?,
    ): Uri {
        val rawExif = runCatching { ExifInterface(sourceFile.absolutePath) }.getOrNull()
        val orientation =
            rawExif?.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            ) ?: ExifInterface.ORIENTATION_NORMAL

        val decoded =
            BitmapFactory.decodeFile(sourceFile.absolutePath)
                ?: error("Failed to decode captured image for 1:1 crop")

        val oriented = applyOrientationAndMirror(decoded, orientation, mirrorHorizontal)
        if (oriented !== decoded) {
            decoded.recycle()
        }

        val edge = minOf(oriented.width, oriented.height)
        val startX = (oriented.width - edge) / 2
        val startY = (oriented.height - edge) / 2
        val cropped = Bitmap.createBitmap(oriented, startX, startY, edge, edge)
        if (cropped !== oriented) {
            oriented.recycle()
        }

        val resolver = context.contentResolver
        val values =
            createPhotoContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        val uri =
            resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: run {
                    cropped.recycle()
                    error("Failed to create MediaStore entry")
                }

        try {
            resolver.openOutputStream(uri)?.use { out ->
                cropped.compress(Bitmap.CompressFormat.JPEG, 95, out)
            } ?: error("Failed to open MediaStore output stream")

            if (location != null) {
                resolver.openFileDescriptor(uri, "rw")?.use { pfd ->
                    val exif = ExifInterface(pfd.fileDescriptor)
                    exif.setAttribute(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL.toString(),
                    )
                    exif.setLatLongCompat(location)
                    exif.saveAttributes()
                }
            }

            val finishValues =
                ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
            resolver.update(uri, finishValues, null, null)
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        } finally {
            cropped.recycle()
            sourceFile.delete()
        }
        return uri
    }

    private data class MediaEntry(
        val uri: Uri,
        val dateAddedSec: Long,
        val isVideo: Boolean,
    )

    private fun queryLatestMediaEntry(
        resolver: ContentResolver,
        isVideo: Boolean,
    ): MediaEntry? {
        val collection =
            if (isVideo) {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            } else {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }
        val dir = if (isVideo) RELATIVE_MOVIES_DIR else RELATIVE_PICTURES_DIR
        val projection = arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DATE_ADDED)
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
        val selectionArgs = arrayOf("$dir%")
        val sortOrder = "${MediaStore.MediaColumns.DATE_ADDED} DESC"
        return runCatching {
            resolver.query(collection, projection, selection, selectionArgs, sortOrder)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID))
                    val date = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED))
                    MediaEntry(
                        uri = ContentUris.withAppendedId(collection, id),
                        dateAddedSec = date,
                        isVideo = isVideo,
                    )
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    private fun loadThumbnail(
        resolver: ContentResolver,
        uri: Uri,
    ): Bitmap? =
        runCatching {
            resolver.loadThumbnail(uri, Size(192, 192), null)
        }.getOrNull()

    private fun applyOrientationAndMirror(
        bitmap: Bitmap,
        orientation: Int,
        mirrorHorizontal: Boolean,
    ): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)

            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)

            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)

            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)

            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)

            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }

            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
        }
        if (mirrorHorizontal) {
            matrix.postScale(-1f, 1f)
        }
        return if (matrix.isIdentity) {
            bitmap
        } else {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }
    }

    private fun ExifInterface.setLatLongCompat(location: Location) {
        val latRef = if (location.latitude >= 0.0) "N" else "S"
        val lonRef = if (location.longitude >= 0.0) "E" else "W"
        setAttribute(ExifInterface.TAG_GPS_LATITUDE, decimalToDms(kotlin.math.abs(location.latitude)))
        setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF, latRef)
        setAttribute(ExifInterface.TAG_GPS_LONGITUDE, decimalToDms(kotlin.math.abs(location.longitude)))
        setAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF, lonRef)
    }

    private fun decimalToDms(coord: Double): String {
        val degrees = coord.toInt()
        val minutesFloat = (coord - degrees) * 60.0
        val minutes = minutesFloat.toInt()
        val secondsMillis = ((minutesFloat - minutes) * 60.0 * 1000.0).toInt()
        return "$degrees/1,$minutes/1,$secondsMillis/1000"
    }
}
