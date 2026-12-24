package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.PI
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.tan

/**
 * Ultra-lightweight dark-mode slippy map tile fetcher with strict RAM & storage caps:
 * - RAM: LruCache capped at 20 tiles (~1.3 MB max), storing both Bitmap and pre-converted ImageBitmap
 * - Disk: cacheDir/map_tiles_v2 capped at 64 tiles (~3 MB max, oldest evicted)
 * - Throttled network concurrency (max 4 simultaneous requests) to keep dragging buttery smooth
 * - Zero extra SDK dependencies, free OpenStreetMap tiles tinted dark in UI
 */
object MapTileCache {

    private const val MAX_RAM_TILES = 20
    private const val MAX_DISK_TILES = 64

    private class CachedTile(
        val bitmap: Bitmap,
        val imageBitmap: ImageBitmap
    )

    private val networkSemaphore = Semaphore(4)

    private val ramCache = object : LruCache<String, CachedTile>(MAX_RAM_TILES) {
        override fun sizeOf(key: String, value: CachedTile): Int = 1
    }

    private fun tileDir(context: Context): File =
        File(context.cacheDir, "map_tiles_v2").apply { if (!exists()) mkdirs() }

    private fun tileFile(context: Context, key: String): File =
        File(tileDir(context), "${key.replace('/', '_')}.png")

    private fun normalizeKey(z: Int, x: Int, y: Int): Pair<String, Int>? {
        if (z < 0 || z > 20) return null
        val maxIdx = 1 shl z
        if (y < 0 || y >= maxIdx) return null
        val wrappedX = ((x % maxIdx) + maxIdx) % maxIdx
        return "$z/$wrappedX/$y" to wrappedX
    }

    private fun getCachedEntry(key: String): CachedTile? {
        val entry = ramCache.get(key) ?: return null
        if (entry.bitmap.isRecycled) {
            ramCache.remove(key)
            return null
        }
        return entry
    }

    private fun putCachedEntry(key: String, bmp: Bitmap): CachedTile {
        val entry = CachedTile(bitmap = bmp, imageBitmap = bmp.asImageBitmap())
        ramCache.put(key, entry)
        return entry
    }

    fun peekRam(z: Int, x: Int, y: Int): Bitmap? {
        val (key, _) = normalizeKey(z, x, y) ?: return null
        return getCachedEntry(key)?.bitmap
    }

    fun peekRamImageBitmap(z: Int, x: Int, y: Int): ImageBitmap? {
        val (key, _) = normalizeKey(z, x, y) ?: return null
        return getCachedEntry(key)?.imageBitmap
    }

    suspend fun getTile(context: Context, z: Int, x: Int, y: Int): Bitmap? =
        loadTileEntry(context, z, x, y)?.bitmap

    suspend fun getTileImageBitmap(context: Context, z: Int, x: Int, y: Int): ImageBitmap? =
        loadTileEntry(context, z, x, y)?.imageBitmap

    private suspend fun loadTileEntry(context: Context, z: Int, x: Int, y: Int): CachedTile? {
        val (key, wrappedX) = normalizeKey(z, x, y) ?: return null
        getCachedEntry(key)?.let { return it }

        return withContext(Dispatchers.IO) {
            // Re-check RAM after hopping onto IO dispatcher
            getCachedEntry(key)?.let { return@withContext it }

            // Fast disk cache path (does not consume a network permit)
            val file = tileFile(context, key)
            if (file.exists() && file.length() > 0L) {
                val decoded = try {
                    BitmapFactory.decodeFile(file.absolutePath)
                } catch (_: Exception) {
                    null
                }
                if (decoded != null) {
                    file.setLastModified(System.currentTimeMillis())
                    return@withContext putCachedEntry(key, decoded)
                }
            }

            // Throttled network fetch
            networkSemaphore.withPermit {
                getCachedEntry(key)?.let { return@withPermit it }

                if (file.exists() && file.length() > 0L) {
                    val decoded = try {
                        BitmapFactory.decodeFile(file.absolutePath)
                    } catch (_: Exception) {
                        null
                    }
                    if (decoded != null) {
                        file.setLastModified(System.currentTimeMillis())
                        return@withPermit putCachedEntry(key, decoded)
                    }
                }

                var conn: HttpURLConnection? = null
                try {
                    val url = URL("https://tile.openstreetmap.org/$z/$wrappedX/$y.png")
                    conn = (url.openConnection() as HttpURLConnection).apply {
                        connectTimeout = 4500
                        readTimeout = 4500
                        setRequestProperty("User-Agent", "PayDexAndroid/1.0 (https://github.com/paydex)")
                    }
                    if (conn.responseCode != HttpURLConnection.HTTP_OK) return@withPermit null
                    conn.inputStream.use { stream ->
                        val bytes = stream.readBytes()
                        if (bytes.isNotEmpty()) {
                            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            if (bmp != null) {
                                file.writeBytes(bytes)
                                pruneDiskCache(context)
                                return@withPermit putCachedEntry(key, bmp)
                            }
                        }
                    }
                    null
                } catch (_: Exception) {
                    null
                } finally {
                    conn?.disconnect()
                }
            }
        }
    }

    private fun pruneDiskCache(context: Context) {
        try {
            val files = tileDir(context).listFiles() ?: return
            if (files.size <= MAX_DISK_TILES) return
            files.sortedBy { it.lastModified() }
                .take(files.size - MAX_DISK_TILES)
                .forEach { it.delete() }
        } catch (_: Exception) {
            // Best-effort cleanup
        }
    }

    // Web Mercator projection helpers
    fun latLngToTileXY(lat: Double, lng: Double, zoom: Int): Pair<Double, Double> {
        val clampedLat = lat.coerceIn(-85.0511, 85.0511)
        val n = 2.0.pow(zoom)
        val x = (lng + 180.0) / 360.0 * n
        val latRad = Math.toRadians(clampedLat)
        val y = (1.0 - asinh(tan(latRad)) / PI) / 2.0 * n
        return x to y
    }

    fun tileXYToLatLng(tileX: Double, tileY: Double, zoom: Int): Pair<Double, Double> {
        val n = 2.0.pow(zoom)
        val lng = tileX / n * 360.0 - 180.0
        val latRad = atan(sinh(PI * (1.0 - 2.0 * tileY / n)))
        val lat = Math.toDegrees(latRad)
        return lat.coerceIn(-85.0511, 85.0511) to ((lng + 540.0) % 360.0 - 180.0)
    }

    fun tileIndicesAround(lat: Double, lng: Double, zoom: Int): Triple<Int, Int, Pair<Double, Double>> {
        val (tx, ty) = latLngToTileXY(lat, lng, zoom)
        return Triple(floor(tx).toInt(), floor(ty).toInt(), tx to ty)
    }
}
