package com.dark.darknama.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import androidx.core.graphics.drawable.toBitmap
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenter
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * On-device "AI" subject cut-out for posters (Google ML Kit subject segmentation).
 * Results are cached in memory and on disk, so each poster is processed only once.
 * Returns null when the model is unavailable (e.g. TV without Google Play services, or the
 * model is still downloading); callers then fall back to a plain poster.
 */
object PosterCutout {
    private const val RETRY_AFTER_MS = 60_000L

    private val memory = LruCache<String, Bitmap>(12)
    private val failedAt = HashMap<String, Long>()
    private val mutex = Mutex()
    private var segmenter: SubjectSegmenter? = null

    suspend fun get(context: Context, url: String): Bitmap? {
        if (url.isBlank()) return null
        memory.get(url)?.let { return it }
        val app = context.applicationContext
        return mutex.withLock {
            memory.get(url)?.let { return@withLock it }
            withContext(Dispatchers.IO) {
                val dir = File(app.cacheDir, "cutouts").apply { mkdirs() }
                val file = File(dir, "${sha(url)}.png")
                val saved = if (file.exists()) BitmapFactory.decodeFile(file.path) else null
                if (saved != null) {
                    memory.put(url, saved)
                    return@withContext saved
                }
                val last = synchronized(failedAt) { failedAt[url] }
                if (last != null && System.currentTimeMillis() - last < RETRY_AFTER_MS) {
                    return@withContext null
                }
                val cut = try {
                    val source = loadPoster(app, url)
                    if (source == null) null else trim(segment(source))
                } catch (_: Throwable) {
                    null
                }
                if (cut == null) {
                    synchronized(failedAt) { failedAt[url] = System.currentTimeMillis() }
                    null
                } else {
                    memory.put(url, cut)
                    runCatching {
                        file.outputStream().use { cut.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    }
                    cut
                }
            }
        }
    }

    private suspend fun loadPoster(context: Context, url: String): Bitmap? {
        val request = ImageRequest.Builder(context).data(url)
            .size(512, 768).allowHardware(false).build()
        return (context.imageLoader.execute(request) as? SuccessResult)?.drawable?.toBitmap()
    }

    private suspend fun segment(source: Bitmap): Bitmap? {
        val client = segmenter ?: SubjectSegmentation.getClient(
            SubjectSegmenterOptions.Builder().enableForegroundBitmap().build()
        ).also { segmenter = it }
        val result = client.process(InputImage.fromBitmap(source, 0)).awaitResult()
        return result.foregroundBitmap
    }

    /** Crops transparent margins so the subject can be sized and aligned boldly. */
    private fun trim(bitmap: Bitmap?): Bitmap? {
        bitmap ?: return null
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        var minX = w; var minY = h; var maxX = -1; var maxY = -1
        for (y in 0 until h) {
            for (x in 0 until w) {
                if ((pixels[y * w + x] ushr 24) > 24) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        if (maxX < 0) return null
        val cropW = maxX - minX + 1
        val cropH = maxY - minY + 1
        // A tiny subject (a logo, a stray object) makes a poor hero image.
        if (cropW.toLong() * cropH < w.toLong() * h / 12) return null
        return Bitmap.createBitmap(bitmap, minX, minY, cropW, cropH)
    }

    private fun sha(text: String): String =
        MessageDigest.getInstance("SHA-1").digest(text.toByteArray())
            .joinToString("") { "%02x".format(it) }
}

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { cont.resume(it) }
    addOnFailureListener { cont.resumeWithException(it) }
}
