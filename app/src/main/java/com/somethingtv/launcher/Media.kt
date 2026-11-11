package com.somethingtv.launcher

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.ThumbnailUtils
import android.net.Uri
import android.provider.MediaStore
import android.util.Log

enum class MediaKind(val label: String) { VIDEO("Video"), PHOTO("Photo"), MUSIC("Music") }

data class MediaItem(
    val uri: Uri,
    val path: String,
    val title: String,
    val kind: MediaKind,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val artist: String?,
) {
    /** USB drives mount outside the TV's own /storage/emulated. */
    val removable get() = !path.startsWith("/storage/emulated")

    val meta: String
        get() = when (kind) {
            MediaKind.VIDEO -> listOfNotNull("Video", durationLabel(durationMs), resolution(height)).joinToString(" / ")
            MediaKind.PHOTO -> "Photo / $width x $height"
            MediaKind.MUSIC -> listOfNotNull("Music", artist?.takeIf { it != "<unknown>" }, durationLabel(durationMs)).joinToString(" / ")
        }
}

private fun durationLabel(ms: Long): String? = when {
    ms <= 0 -> null
    ms < 60_000 -> "${ms / 1000} s"
    else -> "${ms / 60_000} min"
}

fun resolution(height: Int): String? = when {
    height >= 2160 -> "4K"
    height >= 1080 -> "1080p"
    height >= 720 -> "720p"
    height > 0 -> "${height}p"
    else -> null
}

/** Everything the media scanner indexed on the TV and any USB drive, newest first. */
fun loadMedia(context: Context): List<MediaItem> {
    val out = mutableListOf<MediaItem>()
    fun query(base: Uri, kind: MediaKind, columns: Array<String>, read: (android.database.Cursor) -> MediaItem) {
        try {
            context.contentResolver.query(base, columns, null, null, "${MediaStore.MediaColumns.DATE_ADDED} DESC")?.use { c ->
                while (c.moveToNext()) out += read(c)
            }
        } catch (e: SecurityException) {
            Log.w("SomethingTV", "no access to $kind", e)
        }
    }
    @Suppress("DEPRECATION")
    val data = MediaStore.MediaColumns.DATA
    val id = MediaStore.MediaColumns._ID
    val title = MediaStore.MediaColumns.TITLE
    query(
        MediaStore.Video.Media.EXTERNAL_CONTENT_URI, MediaKind.VIDEO,
        arrayOf(id, data, title, MediaStore.Video.Media.DURATION, MediaStore.MediaColumns.WIDTH, MediaStore.MediaColumns.HEIGHT),
    ) { c ->
        MediaItem(ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, c.getLong(0)), c.getString(1) ?: "",
            c.getString(2) ?: "Video", MediaKind.VIDEO, c.getLong(3), c.getInt(4), c.getInt(5), null)
    }
    query(
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI, MediaKind.PHOTO,
        arrayOf(id, data, title, MediaStore.MediaColumns.WIDTH, MediaStore.MediaColumns.HEIGHT),
    ) { c ->
        MediaItem(ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, c.getLong(0)), c.getString(1) ?: "",
            c.getString(2) ?: "Photo", MediaKind.PHOTO, 0, c.getInt(3), c.getInt(4), null)
    }
    query(
        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, MediaKind.MUSIC,
        arrayOf(id, data, title, MediaStore.Audio.Media.DURATION, MediaStore.Audio.Media.ARTIST),
    ) { c ->
        MediaItem(ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, c.getLong(0)), c.getString(1) ?: "",
            c.getString(2) ?: "Track", MediaKind.MUSIC, c.getLong(3), 0, 0, c.getString(4))
    }
    // The index can lag behind deletions; drop rows whose file is gone.
    return out.filter { it.path.isEmpty() || java.io.File(it.path).exists() }
}

/** A small preview for a card; null for music, which uses the artboard's placeholder art. */
fun thumbnail(item: MediaItem): Bitmap? = runCatching {
    when (item.kind) {
        @Suppress("DEPRECATION")
        MediaKind.VIDEO -> ThumbnailUtils.createVideoThumbnail(item.path, MediaStore.Video.Thumbnails.MINI_KIND)
        MediaKind.PHOTO -> decodeSampled(item.path, 640)
        MediaKind.MUSIC -> null
    }
}.getOrNull()

fun decodeSampled(path: String, maxSide: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
    return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
}
