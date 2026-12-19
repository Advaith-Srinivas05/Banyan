package io.github.advaithsrinivas05.banyan.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.core.graphics.scale
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** Profile photos as small JPEGs in app-private storage. */
@Singleton
class PhotoStore
@Inject
constructor(@ApplicationContext private val context: Context) {
    private val dir get() = File(context.filesDir, "photos").apply { mkdirs() }

    /** Where the camera app writes a new photo before it is cropped. */
    val cameraFile get() = File(context.cacheDir, "camera/capture.jpg").apply { parentFile?.mkdirs() }

    /** Decodes a picked or captured image, upright and at most 2048 px on its long side. */
    fun load(uri: Uri): Bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
        val longSide = maxOf(info.size.width, info.size.height)
        if (longSide > MAX_SOURCE) {
            val f = MAX_SOURCE.toFloat() / longSide
            decoder.setTargetSize((info.size.width * f).toInt(), (info.size.height * f).toInt())
        }
        // Software bitmaps can be cropped with Bitmap.createBitmap.
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
    }

    /** Saves a square crop as a new file and returns its path; a new name each time keeps image caches correct. */
    fun save(square: Bitmap): String {
        val file = File(dir, "${UUID.randomUUID()}.jpg")
        val out = if (square.width > SIZE) square.scale(SIZE, SIZE) else square
        file.outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        return file.absolutePath
    }

    fun delete(path: String?) {
        path?.let { File(it).takeIf { f -> f.parentFile == dir }?.delete() }
    }

    /** Moves [file] in as a photo and returns its new path. */
    fun take(file: File): String {
        val to = File(dir, "${UUID.randomUUID()}.jpg")
        check(file.renameTo(to)) { "Couldn't move a photo" }
        return to.absolutePath
    }

    /** Deletes every photo but those at [paths]. */
    fun keepOnly(paths: Set<String>) {
        dir.listFiles()?.forEach { if (it.absolutePath !in paths) it.delete() }
    }

    fun deleteAll() {
        dir.listFiles()?.forEach { it.delete() }
    }

    private companion object {
        const val SIZE = 512
        const val MAX_SOURCE = 2048
    }
}
