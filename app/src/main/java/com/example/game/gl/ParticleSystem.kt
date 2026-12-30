package com.example.game.gl

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.random.Random

/**
 * Lightweight GPU billboard particle pool for diesel exhaust smoke, dry Punjab dust,
 * soil clods kicked up by rotavator/plough/cultivator, and water tanker spray mist.
 */
class ParticleSystem(private val maxCapacity: Int = 400) {

    private val px = FloatArray(maxCapacity)
    private val py = FloatArray(maxCapacity)
    private val pz = FloatArray(maxCapacity)
    private val vx = FloatArray(maxCapacity)
    private val vy = FloatArray(maxCapacity)
    private val vz = FloatArray(maxCapacity)
    private val cr = FloatArray(maxCapacity)
    private val cg = FloatArray(maxCapacity)
    private val cb = FloatArray(maxCapacity)
    private val ca = FloatArray(maxCapacity)
    private val size = FloatArray(maxCapacity)
    private val life = FloatArray(maxCapacity)
    private val maxLife = FloatArray(maxCapacity)
    private val gravity = FloatArray(maxCapacity)
    private val growRate = FloatArray(maxCapacity)
    private var cursor = 0

    // Packed buffer: pos(3) + color(4) + size(1) = 8 floats per particle
    private val packed = FloatArray(maxCapacity * 8)
    private val glBuffer: FloatBuffer = ByteBuffer.allocateDirect(packed.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
    private var vao = 0
    private var vbo = 0
    private var activeCount = 0

    fun initGL() {
        val vaoArr = IntArray(1)
        GLES30.glGenVertexArrays(1, vaoArr, 0)
        vao = vaoArr[0]
        GLES30.glBindVertexArray(vao)

        val vboArr = IntArray(1)
        GLES30.glGenBuffers(1, vboArr, 0)
        vbo = vboArr[0]
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, packed.size * 4, null, GLES30.GL_DYNAMIC_DRAW)

        val stride = 8 * 4
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 4, GLES30.GL_FLOAT, false, stride, 3 * 4)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 1, GLES30.GL_FLOAT, false, stride, 7 * 4)
        GLES30.glBindVertexArray(0)
    }

    fun emit(
        x: Float, y: Float, z: Float,
        velX: Float, velY: Float, velZ: Float,
        r: Float, g: Float, b: Float, a: Float,
        initSize: Float,
        lifetime: Float,
        grav: Float = 0f,
        grow: Float = 1.6f,
    ) {
        val i = cursor
        cursor = (cursor + 1) % maxCapacity
        px[i] = x; py[i] = y; pz[i] = z
        vx[i] = velX; vy[i] = velY; vz[i] = velZ
        cr[i] = r; cg[i] = g; cb[i] = b; ca[i] = a
        size[i] = initSize
        life[i] = lifetime
        maxLife[i] = lifetime
        gravity[i] = grav
        growRate[i] = grow
    }

    fun emitExhaust(x: Float, y: Float, z: Float, load: Float, windX: Float) {
        val darkness = 0.56f - load * 0.44f
        val alpha = 0.16f + load * 0.34f
        emit(
            x = x + (Random.nextFloat() - 0.5f) * 0.05f,
            y = y,
            z = z + (Random.nextFloat() - 0.5f) * 0.05f,
            velX = windX + (Random.nextFloat() - 0.5f) * 0.28f,
            velY = 1.6f + load * 1.9f + Random.nextFloat() * 0.4f,
            velZ = (Random.nextFloat() - 0.5f) * 0.28f,
            r = darkness, g = darkness * 0.98f, b = darkness * 0.95f, a = alpha,
            initSize = 0.18f + load * 0.14f,
            lifetime = 0.85f + Random.nextFloat() * 0.45f,
            grav = -0.3f,
            grow = 1.9f,
        )
    }

    fun emitSoilDust(x: Float, y: Float, z: Float, dark: Boolean) {
        val shade = if (dark) 0.36f else 0.58f
        emit(
            x = x + (Random.nextFloat() - 0.5f) * 0.4f,
            y = y + Random.nextFloat() * 0.15f,
            z = z + (Random.nextFloat() - 0.5f) * 0.4f,
            velX = (Random.nextFloat() - 0.5f) * 1.4f,
            velY = 0.8f + Random.nextFloat() * 1.5f,
            velZ = (Random.nextFloat() - 0.5f) * 1.4f,
            r = shade * 1.05f, g = shade * 0.86f, b = shade * 0.62f, a = 0.44f,
            initSize = 0.28f + Random.nextFloat() * 0.25f,
            lifetime = 0.75f + Random.nextFloat() * 0.55f,
            grav = 1.8f,
            grow = 2.2f,
        )
    }

    fun emitWaterSpray(x: Float, y: Float, z: Float, backX: Float, backZ: Float, rightX: Float, rightZ: Float) {
        val spread = (Random.nextFloat() - 0.5f) * 2.4f
        emit(
            x = x + rightX * spread,
            y = y,
            z = z + rightZ * spread,
            velX = backX * 2.8f + rightX * spread * 0.75f,
            velY = 0.45f + Random.nextFloat() * 0.65f,
            velZ = backZ * 2.8f + rightZ * spread * 0.75f,
            r = 0.78f, g = 0.89f, b = 0.96f, a = 0.42f,
            initSize = 0.22f + Random.nextFloat() * 0.18f,
            lifetime = 0.50f + Random.nextFloat() * 0.25f,
            grav = 4.6f,
            grow = 1.8f,
        )
    }

    fun update(dt: Float, qualityLimit: Int) {
        var ptr = 0
        var count = 0
        val cap = qualityLimit.coerceAtMost(maxCapacity)
        for (i in 0 until maxCapacity) {
            if (life[i] <= 0f) continue
            life[i] -= dt
            if (life[i] <= 0f) continue
            vy[i] -= gravity[i] * dt
            px[i] += vx[i] * dt
            py[i] += vy[i] * dt
            pz[i] += vz[i] * dt
            size[i] += growRate[i] * dt * 0.35f
            if (py[i] < 0.05f) { py[i] = 0.05f; vy[i] = 0f }

            if (count < cap) {
                val fade = (life[i] / maxLife[i]).coerceIn(0f, 1f)
                packed[ptr++] = px[i]
                packed[ptr++] = py[i]
                packed[ptr++] = pz[i]
                packed[ptr++] = cr[i]
                packed[ptr++] = cg[i]
                packed[ptr++] = cb[i]
                packed[ptr++] = ca[i] * fade
                packed[ptr++] = size[i]
                count++
            }
        }
        activeCount = count
    }

    fun draw(program: Int, viewProjLoc: Int, pixelScaleLoc: Int, viewProj: FloatArray, screenHeight: Int) {
        if (activeCount == 0 || vao == 0) return
        GLES30.glUseProgram(program)
        GLES30.glUniformMatrix4fv(viewProjLoc, 1, false, viewProj, 0)
        GLES30.glUniform1f(pixelScaleLoc, screenHeight * 1.15f)

        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glDepthMask(false)

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        glBuffer.position(0)
        glBuffer.put(packed, 0, activeCount * 8)
        glBuffer.position(0)
        GLES30.glBufferSubData(GLES30.GL_ARRAY_BUFFER, 0, activeCount * 8 * 4, glBuffer)

        GLES30.glBindVertexArray(vao)
        GLES30.glDrawArrays(GLES30.GL_POINTS, 0, activeCount)
        GLES30.glBindVertexArray(0)

        GLES30.glDepthMask(true)
        GLES30.glDisable(GLES30.GL_BLEND)
    }

    fun release() {
        if (vao != 0) GLES30.glDeleteVertexArrays(1, intArrayOf(vao), 0)
        if (vbo != 0) GLES30.glDeleteBuffers(1, intArrayOf(vbo), 0)
    }
}
