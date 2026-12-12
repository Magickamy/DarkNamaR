package com.dark.darknama.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.Segmenter
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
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
 *
 * Two engines are tried in order:
 *  1. Google's subject segmentation (best quality; needs Google Play services), and
 *  2. ML Kit's bundled selfie/person segmentation, which ships inside the APK and also works
 *     on TVs without Google Play services (people on posters only).
 * Returns null when neither works; callers then fall back to a plain poster.
 */
object PosterCutout {
    private const val RETRY_AFTER_MS = 60_000L

    private val memory = LruCache<String, Bitmap>(12)
    private val failedAt = HashMap<String, Long>()
    private val mutex = Mutex()
    private var segmenter: SubjectSegmenter? = null
    private var personSegmenter: Segmenter? = null

    /** Human-readable result of the latest attempt, shown in Settings for troubleshooting. */
    var status by mutableStateOf("Not used yet")
        private set

    /** Lets the next poster try again right away (e.g. after the model finished downloading). */
    fun resetFailures() {
        synchronized(failedAt) { failedAt.clear() }
        status = "Not used yet"
    }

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
                val source = try { loadPoster(app, url) } catch (_: Throwable) { null }
                var cut: Bitmap? = null
                if (source != null) {
                    var subjectError: Throwable? = null
                    try {
                        cut = trim(segment(source))
                        if (cut != null) status = "Working (Google subject model)"
                    } catch (e: Throwable) {
                        subjectError = e
                    }
                    if (cut == null) {
                        try {
                            cut = trim(segmentPerson(source))
                            if (cut != null) status = "Working (built-in person model)"
                        } catch (e: Throwable) {
                            if (subjectError == null) subjectError = e
                        }
                    }
                    if (cut == null) {
                        status = "No cutout: " + (subjectError?.let {
                            (it.message ?: it.javaClass.simpleName).take(90)
                        } ?: "no clear subject in this poster")
                    }
                } else {
                    status = "Poster image could not be loaded"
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

    /** Bundled model: no Google Play services needed. Keeps people, hides the background. */
    private suspend fun segmentPerson(source: Bitmap): Bitmap? {
        val client = personSegmenter ?: Segmentation.getClient(
            SelfieSegmenterOptions.Builder()
                .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
                .build()
        ).also { personSegmenter = it }
        val mask = client.process(InputImage.fromBitmap(source, 0)).awaitResult()
        val w = mask.width
        val h = mask.height
        val buffer = mask.buffer
        buffer.rewind()
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(source.width * source.height)
        source.getPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val confidence = buffer.float
                if (x >= source.width || y >= source.height) continue
                // Soft edge: fully hidden below 0.35, fully visible above 0.75.
                val alpha = ((confidence - 0.35f) / 0.40f).coerceIn(0f, 1f)
                val index = y * source.width + x
                val a = (alpha * 255f).toInt()
                pixels[index] = (pixels[index] and 0x00FFFFFF) or (a shl 24)
            }
        }
        out.setPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
        return out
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
