package com.example.engine

import android.graphics.Bitmap
import android.opengl.GLES30
import com.example.data.DetailTile
import com.example.data.PlanetTexKey
import com.example.data.PlanetTextureLoader
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/** Texture names and pending uploads belong to one EGL context only. */
internal class PlanetTextureSession(private val edge: Int) {
    private data class Upload(val key: PlanetTexKey, val bitmap: Bitmap, val tile: DetailTile? = null)
    private val uploads = Channel<Upload>(1, onUndeliveredElement = { it.bitmap.recycle() })
    private val requested = MutableStateFlow<DetailTile?>(null)
    private val textures = mutableMapOf<PlanetTexKey, Int>()
    private val fades = mutableMapOf<PlanetTexKey, Float>()
    private var active: DetailTile? = null
    private var tileId = 0
    private var tileFade = 0f
    val loaded = MutableStateFlow(0)
    val detailReady = MutableStateFlow(false)

    suspend fun stream(loader: PlanetTextureLoader) = coroutineScope {
        // Backpressure also applies while GLSurfaceView is paused.
        val slots = Semaphore(2)
        for (key in PlanetTexKey.entries) launch {
            slots.withPermit {
                val bitmap = loader.loadTextureBitmap(key, edge) ?: return@withPermit
                uploads.send(Upload(key, bitmap))
            }
        }
        try {
            requested.collectLatest { tile ->
                if (tile == null) return@collectLatest
                delay(250) // Skip intermediate views during fast swipes.
                val bitmap = loader.loadDetail(tile) ?: return@collectLatest
                uploads.send(Upload(tile.key, bitmap, tile))
            }
        } finally {
            uploads.cancel()
        }
    }

    // Everything below is called exclusively on the GL thread.
    fun request(tile: DetailTile?) {
        requested.value = tile
        detailReady.value = tile != null && tile == active && tileFade >= 0.95f
        if (active != null && active?.key != tile?.key) {
            GLES30.glDeleteTextures(1, intArrayOf(tileId), 0)
            tileId = 0
            active = null
        }
    }

    fun uploadFrame(dt: Float) {
        val upload = uploads.tryReceive().getOrNull()
        if (upload != null) {
            try {
                val tile = upload.tile
                if (tile == null || tile == requested.value) {
                    val id = GlUtils.createTextureFromBitmap(upload.bitmap, clampS = tile != null)
                    if (id != 0 && tile != null) {
                        if (tileId != 0) GLES30.glDeleteTextures(1, intArrayOf(tileId), 0)
                        active = tile
                        tileId = id
                        tileFade = 0f
                    } else if (id != 0) {
                        textures[upload.key] = id
                        fades[upload.key] = 0f
                        loaded.value = textures.size
                    }
                }
            } finally {
                upload.bitmap.recycle()
            }
        }
        for ((key, progress) in fades) {
            if (progress < 1f) fades[key] = (progress + dt * 1.1f).coerceAtMost(1f)
        }
        tileFade = (tileFade + dt * 3f).coerceAtMost(1f)
    }

    fun texture(key: PlanetTexKey): Int? = textures[key]
    fun fade(key: PlanetTexKey): Float = fades[key] ?: 0f

    fun bindDetail(program: GlProgram, key: PlanetTexKey?, fallback: Int) {
        val tile = active
        val enabled = tile != null && tile.key == key
        GLES30.glActiveTexture(GLES30.GL_TEXTURE4)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, if (enabled) tileId else fallback)
        program.setInt("uTile", 4)
        program.setFloat("uTileMix", if (enabled) tileFade else 0f)
        if (tile != null && enabled) program.setVec2("uTileOrigin", tile.left, tile.top)
    }
}
