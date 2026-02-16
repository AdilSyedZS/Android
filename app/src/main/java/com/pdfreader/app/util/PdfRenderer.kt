package com.pdfreader.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer as AndroidPdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class PdfRendererHelper(private val context: Context) {

    private var pdfRenderer: AndroidPdfRenderer? = null
    private var fileDescriptor: ParcelFileDescriptor? = null
    private val mutex = Mutex()
    private val pageCache = LinkedHashMap<Int, Bitmap>(20, 0.75f, true)
    private val maxCacheSize = 10

    val pageCount: Int
        get() = pdfRenderer?.pageCount ?: 0

    suspend fun openDocument(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                close()
                val fd = context.contentResolver.openFileDescriptor(uri, "r")
                    ?: return@withContext Result.failure(Exception("Cannot open file"))
                fileDescriptor = fd
                val renderer = AndroidPdfRenderer(fd)
                pdfRenderer = renderer
                Result.success(renderer.pageCount)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    suspend fun renderPage(pageIndex: Int, width: Int, quality: Float = 1.0f): Bitmap? =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                try {
                    pageCache[pageIndex]?.let { cached ->
                        if (cached.width >= (width * 0.8f).toInt()) {
                            return@withContext cached
                        }
                    }

                    val renderer = pdfRenderer ?: return@withContext null
                    if (pageIndex < 0 || pageIndex >= renderer.pageCount) return@withContext null

                    val page = renderer.openPage(pageIndex)
                    val scale = (width.toFloat() / page.width) * quality
                    val bitmapWidth = (page.width * scale).toInt()
                    val bitmapHeight = (page.height * scale).toInt()

                    val bitmap = Bitmap.createBitmap(
                        bitmapWidth.coerceAtLeast(1),
                        bitmapHeight.coerceAtLeast(1),
                        Bitmap.Config.ARGB_8888
                    )
                    bitmap.eraseColor(android.graphics.Color.WHITE)

                    page.render(
                        bitmap,
                        null,
                        null,
                        AndroidPdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
                    )
                    page.close()

                    if (pageCache.size >= maxCacheSize) {
                        val oldestKey = pageCache.keys.first()
                        pageCache.remove(oldestKey)?.recycle()
                    }
                    pageCache[pageIndex] = bitmap

                    bitmap
                } catch (e: Exception) {
                    null
                }
            }
        }

    suspend fun getPageDimensions(pageIndex: Int): Pair<Int, Int>? = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                val renderer = pdfRenderer ?: return@withContext null
                if (pageIndex < 0 || pageIndex >= renderer.pageCount) return@withContext null
                val page = renderer.openPage(pageIndex)
                val dimensions = Pair(page.width, page.height)
                page.close()
                dimensions
            } catch (e: Exception) {
                null
            }
        }
    }

    fun clearCache() {
        pageCache.values.forEach { it.recycle() }
        pageCache.clear()
    }

    fun close() {
        clearCache()
        try {
            pdfRenderer?.close()
        } catch (_: Exception) {}
        try {
            fileDescriptor?.close()
        } catch (_: Exception) {}
        pdfRenderer = null
        fileDescriptor = null
    }
}
