package com.example.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Canvas
import android.graphics.Rect
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

enum class PlanetTexKey(val urls: List<String>) {
    EARTH_DAY(listOf("https://www.solarsystemscope.com/textures/download/2k_earth_daymap.jpg", "https://cdn.jsdelivr.net/npm/three-globe@2.25.1/example/img/earth-blue-marble.jpg")),
    EARTH_NIGHT(listOf("https://www.solarsystemscope.com/textures/download/2k_earth_nightmap.jpg", "https://cdn.jsdelivr.net/npm/three-globe@2.25.1/example/img/earth-night.jpg")),
    EARTH_WATER(listOf("https://cdn.jsdelivr.net/npm/three-globe@2.25.1/example/img/earth-water.png")),
    EARTH_CLOUD(listOf(
        "https://www.solarsystemscope.com/textures/download/2k_earth_clouds.jpg",
        "https://cdn.jsdelivr.net/gh/jeromeetienne/threex.planets@master/images/earthcloudmap.jpg"
    )),
    MOON_MAP(listOf(
        "https://www.solarsystemscope.com/textures/download/2k_moon.jpg",
        "https://cdn.jsdelivr.net/gh/jeromeetienne/threex.planets@master/images/moonmap1k.jpg",
        "https://raw.githubusercontent.com/jeromeetienne/threex.planets/master/images/moonmap1k.jpg"
    )),
    MERCURY_MAP(listOf(
        "https://www.solarsystemscope.com/textures/download/2k_mercury.jpg",
        "https://cdn.jsdelivr.net/gh/jeromeetienne/threex.planets@master/images/mercurymap.jpg"
    )),
    MARS_MAP(listOf(
        "https://www.solarsystemscope.com/textures/download/2k_mars.jpg",
        "https://cdn.jsdelivr.net/gh/jeromeetienne/threex.planets@master/images/marsmap1k.jpg",
        "https://raw.githubusercontent.com/jeromeetienne/threex.planets/master/images/marsmap1k.jpg"
    )),
    JUPITER_MAP(listOf(
        "https://www.solarsystemscope.com/textures/download/2k_jupiter.jpg",
        "https://cdn.jsdelivr.net/gh/jeromeetienne/threex.planets@master/images/jupitermap.jpg",
        "https://raw.githubusercontent.com/jeromeetienne/threex.planets/master/images/jupitermap.jpg"
    )),
    SATURN_MAP(listOf(
        "https://www.solarsystemscope.com/textures/download/2k_saturn.jpg",
        "https://cdn.jsdelivr.net/gh/jeromeetienne/threex.planets@master/images/saturnmap.jpg",
        "https://raw.githubusercontent.com/jeromeetienne/threex.planets/master/images/saturnmap.jpg"
    )),
    URANUS_MAP(listOf("https://cdn.jsdelivr.net/gh/jeromeetienne/threex.planets@master/images/uranusmap.jpg")),
    NEPTUNE_MAP(listOf("https://cdn.jsdelivr.net/gh/jeromeetienne/threex.planets@master/images/neptunemap.jpg"));

    val detailUrl: String? by lazy {
        when (this) {
            EARTH_DAY, MOON_MAP, MERCURY_MAP, MARS_MAP, JUPITER_MAP, SATURN_MAP ->
                urls.first().replace("/2k_", "/8k_")
            else -> null
        }
    }
}

class PlanetTextureLoader(
    private val cacheDir: File,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .callTimeout(40, TimeUnit.SECONDS)
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
) {
    // Keep only compressed files across context loss. Stream responses to disk so a large
    // source never needs to coexist with its decoded pixels in the Java heap.
    private suspend fun cachedFile(url: String, name: String, maxBytes: Int): File? {
        val file = File(cacheDir, "cosmos-$name")
        if (file.isFile) return file
        val tmp = File.createTempFile("cosmos-", ".part", cacheDir)
        try {
            client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body ?: return null
                if (body.contentLength() > maxBytes) return null
                val stream = body.byteStream()
                val buffer = ByteArray(32 * 1024)
                tmp.outputStream().use { out ->
                    var total = 0
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val count = stream.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > maxBytes) return null
                        out.write(buffer, 0, count)
                    }
                }
            }
            return if (tmp.renameTo(file)) file else null
        } finally {
            tmp.delete()
        }
    }

    suspend fun loadTextureBitmap(key: PlanetTexKey, maxEdge: Int): Bitmap? = withContext(Dispatchers.IO) {
        for ((index, url) in key.urls.withIndex()) {
            ensureActive()
            try {
                val file = cachedFile(url, "base-${key.name}-$index", 8 * 1024 * 1024) ?: continue
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.path, bounds)
                if (bounds.outWidth !in 1..16384 || bounds.outHeight !in 1..8192) {
                    file.delete()
                    continue
                }
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = 1
                    while (maxOf(bounds.outWidth, bounds.outHeight) > maxEdge * inSampleSize) {
                        inSampleSize *= 2
                    }
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val bitmap = BitmapFactory.decodeFile(file.path, opts)
                if (bitmap != null) return@withContext bitmap
                file.delete()
            } catch (_: IOException) {
                // Try the mirror, then keep the procedural surface.
            }
        }
        null
    }

    @Suppress("DEPRECATION") // File-path overload for Android 7 through 11.
    suspend fun loadDetail(tile: DetailTile): Bitmap? = withContext(Dispatchers.IO) {
        val url = tile.key.detailUrl ?: return@withContext null
        val file = try {
            cachedFile(url, "detail-${tile.key.name}", 24 * 1024 * 1024)
        } catch (_: IOException) {
            null
        } ?: return@withContext null
        ensureActive()
        val decoder = try {
            BitmapRegionDecoder.newInstance(file.path, false)
        } catch (_: IOException) {
            null
        } ?: run {
            file.delete()
            return@withContext null
        }
        try {
            val width = decoder.width
            if (width !in 7680..8192 || decoder.height * 2 != width || width % 16 != 0) {
                file.delete()
                return@withContext null
            }
            val size = width / 4
            val x = tile.column * width / 16
            val y = tile.row * width / 16
            val options = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
            if (x + size <= width) {
                return@withContext decoder.decodeRegion(Rect(x, y, x + size, y + size), options)
            }
            // Stitch the two sides at longitude 0 without decoding the entire JPEG.
            val result = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(result)
            for (rect in listOf(Rect(x, y, width, y + size), Rect(0, y, x + size - width, y + size))) {
                val part = decoder.decodeRegion(rect, options) ?: run {
                    result.recycle()
                    return@withContext null
                }
                val offset = if (rect.left == 0) width - x else 0
                canvas.drawBitmap(part, null, Rect(offset, 0, offset + rect.width(), size), null)
                part.recycle()
            }
            result
        } finally {
            decoder.recycle()
        }
    }
}
