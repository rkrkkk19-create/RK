package com.example.game.gl

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.opengl.GLES30
import android.opengl.GLUtils
import com.example.R
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Loads high-resolution bundled textures (HDRI sky, soil albedo, grass albedo)
 * and maintains procedural + live dynamic OpenGL textures (soil displacement map & state map).
 */
class ProceduralTextures(context: Context) {

    companion object {
        const val MAP_SIZE = 256
    }

    val hdriSkyTex: Int
    val soilAlbedoTex: Int
    val grassAlbedoTex: Int
    val canopyTex: Int
    val hoodSideTex: Int
    val grilleTex: Int
    val trolleyTex: Int
    val displacementTex: Int
    val stateTex: Int

    // CPU-side live soil buffers uploaded to GPU when dirty
    val dispData = ByteArray(MAP_SIZE * MAP_SIZE)       // R8 luminance: 128 = flat baseline
    val stateData = ByteArray(MAP_SIZE * MAP_SIZE * 4)  // RGBA: R=tilled, G=ploughed, B=wetness, A=255
    private val dispBuffer: ByteBuffer = ByteBuffer.allocateDirect(dispData.size)
    private val stateBuffer: ByteBuffer = ByteBuffer.allocateDirect(stateData.size)
    private var fieldDirty = false

    // Fast lookup for coverage percentage calculation
    private var workedCells = 0
    private val cellWorked = BooleanArray(MAP_SIZE * MAP_SIZE)

    init {
        hdriSkyTex = loadDrawableTexture(context, R.drawable.img_hdri_sky, wrapClamp = true)
        soilAlbedoTex = loadDrawableTexture(context, R.drawable.img_soil_albedo, wrapClamp = false)
        grassAlbedoTex = loadDrawableTexture(context, R.drawable.img_grass_albedo, wrapClamp = false)
        canopyTex = createBitmapTexture(buildPunjabiCanopyBitmap(), wrapClamp = false)
        hoodSideTex = createBitmapTexture(buildHoodDecalBitmap(), wrapClamp = true)
        grilleTex = createBitmapTexture(buildGrilleBitmap(), wrapClamp = false)
        trolleyTex = createBitmapTexture(buildPunjabiTrolleyBitmap(), wrapClamp = false)

        displacementTex = createSingleChannelTexture(MAP_SIZE)
        stateTex = createRgbaTexture(MAP_SIZE)
        resetField()
    }

    /** Generates natural gently furrowed baseline agricultural soil with fresh starter strips */
    fun resetField() {
        workedCells = 0
        cellWorked.fill(false)
        for (z in 0 until MAP_SIZE) {
            for (x in 0 until MAP_SIZE) {
                val i = z * MAP_SIZE + x
                val u = x.toFloat() / MAP_SIZE
                val v = z.toFloat() / MAP_SIZE
                // Natural micro-undulation & subtle old furrow tracks
                val micro = (sin(u * 46f) * cos(v * 38f) * 6f + sin(u * 130f + v * 90f) * 4f)
                val baseH = (128f + micro).toInt().coerceIn(80, 175)
                dispData[i] = baseH.toByte()

                val si = i * 4
                stateData[si] = 0
                stateData[si + 1] = 0
                stateData[si + 2] = 0
                stateData[si + 3] = 255.toByte()
            }
        }
        // Pre-plough a small scenic showcase strip on the far side so displacement depth is visible immediately!
        for (z in 36 until 170) {
            for (x in 28 until 64) {
                val ridge = sin(x * 1.45f) * 34f
                val i = z * MAP_SIZE + x
                dispData[i] = (128f + ridge).toInt().coerceIn(20, 235).toByte()
                val si = i * 4
                stateData[si] = 180.toByte()
                stateData[si + 1] = 165.toByte()
                stateData[si + 2] = 45.toByte()
                cellWorked[i] = true
                workedCells++
            }
        }
        fieldDirty = true
        uploadIfDirty()
    }

    /**
     * Stamps real dynamic displacement furrows & soil state directly into the GPU textures
     * as the tractor drives over the agricultural plot with an active implement.
     */
    fun stampFieldWork(
        worldX: Float,
        worldZ: Float,
        headingYaw: Float,
        workWidth: Float,
        fieldHalfSize: Float,
        mode: WorkMode,
    ) {
        val fx = (worldX / (fieldHalfSize * 2f)) + 0.5f
        val fz = (worldZ / (fieldHalfSize * 2f)) + 0.5f
        if (fx < 0.01f || fx > 0.99f || fz < 0.01f || fz > 0.99f) return

        val rightX = cos(headingYaw)
        val rightZ = -sin(headingYaw)
        val halfW = workWidth * 0.5f
        val steps = (workWidth * 5.2f).toInt().coerceIn(6, 26)
        val cellWorldSize = (fieldHalfSize * 2f) / MAP_SIZE

        for (s in 0..steps) {
            val t = s.toFloat() / steps // 0..1 across implement width
            val off = (t - 0.5f) * 2f * halfW
            val wx = worldX + rightX * off
            val wz = worldZ + rightZ * off
            val u = (wx / (fieldHalfSize * 2f)) + 0.5f
            val v = (wz / (fieldHalfSize * 2f)) + 0.5f
            if (u < 0.015f || u > 0.985f || v < 0.015f || v > 0.985f) continue

            val cx = (u * MAP_SIZE).toInt().coerceIn(1, MAP_SIZE - 2)
            val cz = (v * MAP_SIZE).toInt().coerceIn(1, MAP_SIZE - 2)

            val brushR = (0.34f / cellWorldSize).toInt().coerceIn(1, 2)
            for (dz in -brushR..brushR) {
                for (dx in -brushR..brushR) {
                    val px = (cx + dx).coerceIn(1, MAP_SIZE - 2)
                    val pz = (cz + dz).coerceIn(1, MAP_SIZE - 2)
                    val idx = pz * MAP_SIZE + px
                    val sIdx = idx * 4

                    when (mode) {
                        WorkMode.ROTAVATOR -> {
                            val fineWave = sin(t * 28f) * 14f
                            val curH = dispData[idx].toInt() and 0xFF
                            val targetH = (128f + fineWave).toInt().coerceIn(65, 190)
                            dispData[idx] = ((curH * 0.45f + targetH * 0.55f).toInt()).toByte()
                            stateData[sIdx] = maxByte(stateData[sIdx], 245)
                            stateData[sIdx + 1] = ((stateData[sIdx + 1].toInt() and 0xFF) * 0.4f).toInt().toByte()
                            markWorked(idx)
                        }
                        WorkMode.CULTIVATOR -> {
                            val groove = cos(t * 9f * 3.14159f) * 30f
                            val curH = dispData[idx].toInt() and 0xFF
                            val targetH = (128f + groove).toInt().coerceIn(40, 215)
                            dispData[idx] = ((curH * 0.35f + targetH * 0.65f).toInt()).toByte()
                            stateData[sIdx] = maxByte(stateData[sIdx], 210)
                            stateData[sIdx + 1] = maxByte(stateData[sIdx + 1], 90)
                            markWorked(idx)
                        }
                        WorkMode.PLOUGH -> {
                            val deepRidge = sin(t * 3f * 2f * 3.14159f) * 58f
                            val targetH = (128f + deepRidge).toInt().coerceIn(12, 244)
                            dispData[idx] = targetH.toByte()
                            stateData[sIdx] = maxByte(stateData[sIdx], 220)
                            stateData[sIdx + 1] = 255.toByte()
                            markWorked(idx)
                        }
                        WorkMode.WATER -> {
                            val curW = stateData[sIdx + 2].toInt() and 0xFF
                            val nextW = (curW + 32).coerceAtMost(245)
                            stateData[sIdx + 2] = nextW.toByte()
                            // Slight smoothing of dry clods when wet
                            val curH = dispData[idx].toInt() and 0xFF
                            dispData[idx] = ((curH * 0.96f + 128f * 0.04f).toInt()).toByte()
                        }
                    }
                    fieldDirty = true
                }
            }
        }
    }

    private fun markWorked(idx: Int) {
        if (!cellWorked[idx]) {
            cellWorked[idx] = true
            workedCells++
        }
    }

    fun getCoveragePercent(): Float {
        return (workedCells.toFloat() / (MAP_SIZE * MAP_SIZE) * 100f).coerceIn(0f, 100f)
    }

    private fun maxByte(cur: Byte, candidate: Int): Byte {
        val c = cur.toInt() and 0xFF
        return maxOf(c, candidate.coerceIn(0, 255)).toByte()
    }

    fun uploadIfDirty() {
        if (!fieldDirty) return
        fieldDirty = false

        dispBuffer.position(0)
        dispBuffer.put(dispData)
        dispBuffer.position(0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, displacementTex)
        GLES30.glTexSubImage2D(
            GLES30.GL_TEXTURE_2D, 0, 0, 0, MAP_SIZE, MAP_SIZE,
            GLES30.GL_RED, GLES30.GL_UNSIGNED_BYTE, dispBuffer,
        )

        stateBuffer.position(0)
        stateBuffer.put(stateData)
        stateBuffer.position(0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, stateTex)
        GLES30.glTexSubImage2D(
            GLES30.GL_TEXTURE_2D, 0, 0, 0, MAP_SIZE, MAP_SIZE,
            GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, stateBuffer,
        )
    }

    private fun createSingleChannelTexture(size: Int): Int {
        val tex = IntArray(1)
        GLES30.glGenTextures(1, tex, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex[0])
        GLES30.glPixelStorei(GLES30.GL_UNPACK_ALIGNMENT, 1)
        GLES30.glTexImage2D(
            GLES30.GL_TEXTURE_2D, 0, GLES30.GL_R8, size, size, 0,
            GLES30.GL_RED, GLES30.GL_UNSIGNED_BYTE, null,
        )
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
        return tex[0]
    }

    private fun createRgbaTexture(size: Int): Int {
        val tex = IntArray(1)
        GLES30.glGenTextures(1, tex, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex[0])
        GLES30.glTexImage2D(
            GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA, size, size, 0,
            GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, null,
        )
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
        return tex[0]
    }

    private fun loadDrawableTexture(context: Context, resId: Int, wrapClamp: Boolean): Int {
        val maxDim = if (wrapClamp) 1024 else 512
        val boundsOpts = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
            inScaled = false
        }
        BitmapFactory.decodeResource(context.resources, resId, boundsOpts)
        var sampleSize = 1
        while (boundsOpts.outWidth / sampleSize > maxDim || boundsOpts.outHeight / sampleSize > maxDim) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inScaled = false
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val bmp = BitmapFactory.decodeResource(context.resources, resId, opts)
        val id = createBitmapTexture(bmp, wrapClamp)
        bmp.recycle()
        return id
    }

    private fun createBitmapTexture(bitmap: Bitmap, wrapClamp: Boolean): Int {
        val tex = IntArray(1)
        GLES30.glGenTextures(1, tex, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex[0])
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        val wrap = if (wrapClamp) GLES30.GL_CLAMP_TO_EDGE else GLES30.GL_REPEAT
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, wrap)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, wrap)
        return tex[0]
    }

    /** Authentic royal-blue, gold, and crimson Punjabi embroidered umbrella canopy texture */
    private fun buildPunjabiCanopyBitmap(): Bitmap {
        val w = 512; val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.rgb(6, 56, 138))

        // Radial alternating blue/crimson traditional segments
        val segs = 16
        val segW = w.toFloat() / segs
        for (i in 0 until segs) {
            paint.color = when {
                i % 2 == 0 -> Color.rgb(6, 62, 152)
                i % 4 == 1 -> Color.rgb(156, 22, 26)
                else -> Color.rgb(10, 44, 112)
            }
            c.drawRect(i * segW, 0f, (i + 1) * segW, h.toFloat(), paint)
            // Gold rib piping
            paint.color = Color.rgb(245, 190, 38)
            c.drawRect(i * segW - 2f, 0f, i * segW + 2f, h.toFloat(), paint)
        }
        // Ornamental golden horizontal trim bands near rim
        paint.color = Color.rgb(245, 192, 42)
        c.drawRect(0f, h * 0.78f, w.toFloat(), h * 0.83f, paint)
        paint.color = Color.rgb(175, 24, 24)
        c.drawRect(0f, h * 0.83f, w.toFloat(), h * 0.90f, paint)
        paint.color = Color.rgb(252, 210, 62)
        for (x in 0 until w step 24) {
            c.drawCircle(x + 12f, h * 0.865f, 5f, paint)
            c.drawCircle(x + 12f, h * 0.65f, 4f, paint)
        }
        paint.color = Color.rgb(240, 185, 36)
        c.drawRect(0f, h * 0.92f, w.toFloat(), h * 0.96f, paint)
        return bmp
    }

    /** Sleek brushed silver & gold New Holland "007" bonnet side badge stripe */
    private fun buildHoodDecalBitmap(): Bitmap {
        val w = 512; val h = 160
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(5, 76, 178))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Diagonal white & gold speed stripes
        val whitePath = Path().apply {
            moveTo(20f, 38f); lineTo(490f, 24f); lineTo(482f, 56f); lineTo(20f, 64f); close()
        }
        p.color = Color.rgb(242, 246, 252)
        c.drawPath(whitePath, p)
        val goldPath = Path().apply {
            moveTo(20f, 68f); lineTo(476f, 60f); lineTo(470f, 76f); lineTo(20f, 82f); close()
        }
        p.color = Color.rgb(245, 190, 26)
        c.drawPath(goldPath, p)
        // Crisp "NEW HOLLAND 007" lettering
        p.color = Color.WHITE
        p.textSize = 46f
        p.isFakeBoldText = true
        p.letterSpacing = 0.08f
        c.drawText("NEW HOLLAND", 36f, 128f, p)
        p.color = Color.rgb(252, 200, 38)
        p.textSize = 52f
        c.drawText("007", 386f, 130f, p)
        return bmp
    }

    /** Black honeycomb front radiator grille texture */
    private fun buildGrilleBitmap(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(18, 20, 24))
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(65, 72, 82)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val step = 16
        for (y in 0..size step step) {
            for (x in 0..size step step) {
                c.drawRect(RectF(x + 2f, y + 2f, x + step - 2f, y + step - 2f), p)
            }
        }
        return bmp
    }

    /** Traditional Punjabi painted steel tractor trolley side panel with diamond folk borders */
    private fun buildPunjabiTrolleyBitmap(): Bitmap {
        val w = 512; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(24, 92, 48))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Horizontal steel ribs
        p.color = Color.rgb(18, 66, 36)
        c.drawRect(0f, 0f, w.toFloat(), 26f, p)
        c.drawRect(0f, h - 28f, w.toFloat(), h.toFloat(), p)
        p.color = Color.rgb(245, 192, 34)
        c.drawRect(0f, 26f, w.toFloat(), 36f, p)
        c.drawRect(0f, h - 38f, w.toFloat(), h - 28f, p)
        // Vertical stiffener panels & Punjabi folk diamonds
        for (i in 0 until 4) {
            val x0 = i * 128f
            p.color = Color.rgb(16, 58, 30)
            c.drawRect(x0, 0f, x0 + 10f, h.toFloat(), p)
            val cx = x0 + 68f
            val cy = h * 0.5f
            p.color = Color.rgb(218, 52, 38)
            val diamond = Path().apply {
                moveTo(cx, cy - 38f); lineTo(cx + 32f, cy); lineTo(cx, cy + 38f); lineTo(cx - 32f, cy); close()
            }
            c.drawPath(diamond, p)
            p.color = Color.rgb(248, 200, 44)
            c.drawCircle(cx, cy, 12f, p)
        }
        // Rear red/white safety chevron trim
        p.color = Color.rgb(230, 42, 36)
        for (x in 0 until w step 48) {
            c.drawRect(x.toFloat(), h - 18f, (x + 24).toFloat(), h - 6f, p)
        }
        return bmp
    }

    fun release() {
        val ids = intArrayOf(
            hdriSkyTex, soilAlbedoTex, grassAlbedoTex, canopyTex,
            hoodSideTex, grilleTex, trolleyTex, displacementTex, stateTex,
        )
        GLES30.glDeleteTextures(ids.size, ids, 0)
    }

    enum class WorkMode {
        ROTAVATOR,
        CULTIVATOR,
        PLOUGH,
        WATER,
    }
}
