package com.swipeclean.app.data

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.swipeclean.app.model.MediaItem
import com.swipeclean.app.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MediaRepository(private val context: Context) {

    suspend fun loadGalleryMedia(): List<MediaItem> = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val items = mutableListOf<MediaItem>()
        items += queryImages(resolver)
        items += queryVideos(resolver)
        items.sortedByDescending { it.dateAddedSeconds }
    }

    private fun queryImages(resolver: ContentResolver): List<MediaItem> {
        val results = mutableListOf<MediaItem>()
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME
        )
        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"

        resolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            val dateTakenCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
            val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
            val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
            val bucketCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val dateAdded = cursor.getLong(dateAddedCol)
                val dateTakenMs = cursor.getLong(dateTakenCol)
                val effectiveSeconds = if (dateTakenMs > 0L) dateTakenMs / 1000L else dateAdded
                val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)

                results += MediaItem(
                    id = id,
                    contentUri = uri,
                    displayName = cursor.getString(nameCol) ?: "IMG_$id.jpg",
                    type = MediaType.PHOTO,
                    dateAddedSeconds = effectiveSeconds,
                    sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L),
                    width = cursor.getInt(widthCol),
                    height = cursor.getInt(heightCol),
                    durationMs = 0L,
                    bucketName = cursor.getString(bucketCol) ?: "Galeri"
                )
            }
        }
        return results
    }

    private fun queryVideos(resolver: ContentResolver): List<MediaItem> {
        val results = mutableListOf<MediaItem>()
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.DATE_TAKEN,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME
        )
        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"

        resolver.query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
            val dateTakenCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_TAKEN)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
            val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val bucketCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val dateAdded = cursor.getLong(dateAddedCol)
                val dateTakenMs = cursor.getLong(dateTakenCol)
                val effectiveSeconds = if (dateTakenMs > 0L) dateTakenMs / 1000L else dateAdded
                val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)

                results += MediaItem(
                    id = id,
                    contentUri = uri,
                    displayName = cursor.getString(nameCol) ?: "VID_$id.mp4",
                    type = MediaType.VIDEO,
                    dateAddedSeconds = effectiveSeconds,
                    sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L),
                    width = cursor.getInt(widthCol),
                    height = cursor.getInt(heightCol),
                    durationMs = cursor.getLong(durationCol).coerceAtLeast(0L),
                    bucketName = cursor.getString(bucketCol) ?: "Video"
                )
            }
        }
        return results
    }

    /**
     * Builds the system OS Trash confirmation IntentSender on Android 11+ (API 30+).
     * Returns null on Android 10 (API 29), where [deleteLegacy] handles removal.
     */
    fun createTrashOrDeleteSender(uris: List<Uri>): IntentSender? {
        if (uris.isEmpty()) return null
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            MediaStore.createTrashRequest(context.contentResolver, uris, true).intentSender
        } else {
            null
        }
    }

    suspend fun deleteLegacy(uris: List<Uri>): Int = withContext(Dispatchers.IO) {
        var deleted = 0
        for (uri in uris) {
            runCatching {
                deleted += context.contentResolver.delete(uri, null, null)
            }
        }
        deleted
    }
}
