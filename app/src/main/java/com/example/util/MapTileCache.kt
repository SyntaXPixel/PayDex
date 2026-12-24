package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.PI
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.tan

/**
 * Ultra-lightweight dark-mode slippy map tile fetcher with strict RAM & storage caps:
 * - RAM: LruCache capped at 16 tiles (~1 MB max)
 * - Disk: cacheDir/map_tiles capped at 64 tiles (~3 MB max, oldest evicted)
 * - Zero extra SDK dependencies, native CartoDB Dark Matter styling matching PayDex.
 */
object MapTileCache {

    private const val MAX_RAM_TILES = 16
    private const val MAX_DISK_TILES = 64

    private val ramCache = object : LruCache<String, Bitmap>(MAX_RAM_TILES) {
        override fun sizeOf(key: String, value: Bitmap): Int = 1
    }

    private fun tileDir(context: Context): File =
        File(context.cacheDir, "map_tiles_v2").apply { if (!exists()) mkdirs() }

    private fun tileFile(context: Context, key: String): File =
        File(tileDir(context), "${key.replace('/', '_')}.png")

    fun peekRam(z: Int, x: Int, y: Int): Bitmap? = ramCache.get("$z/$x/$y")

    suspend fun getTile(context: Context, z: Int, x: Int, y: Int): Bitmap? {
        val maxIdx = (1 shl z)
        if (y < 0 || y >= maxIdx) return null
        val wrappedX = ((x % maxIdx) + maxIdx) % maxIdx
        val key = "$z/$wrappedX/$y"

        ramCache.get(key)?.let { if (!it.isRecycled) return it }

        return withContext(Dispatchers.IO) {
            val file = tileFile(context, key)
            if (file.exists() && file.length() > 0L) {
                val decoded = BitmapFactory.decodeFile(file.absolutePath)
                if (decoded != null) {
                    file.setLastModified(System.currentTimeMillis())
                    ramCache.put(key, decoded)
                    return@withContext decoded
                }
            }

            try {
                // Free OpenStreetMap standard tiles (zero API key required), tinted dark in UI
                val url = URL("https://tile.openstreetmap.org/$z/$wrappedX/$y.png")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 4000
                    readTimeout = 4000
                    setRequestProperty("User-Agent", "PayDexAndroid/1.0 (https://github.com/paydex)")
                }
                conn.inputStream.use { stream ->
                    val bytes = stream.readBytes()
                    if (bytes.isNotEmpty()) {
                        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        if (bmp != null) {
                            file.writeBytes(bytes)
                            pruneDiskCache(context)
                            ramCache.put(key, bmp)
                            return@withContext bmp
                        }
                    }
                }
                null
            } catch (_: Exception) {
                null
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
