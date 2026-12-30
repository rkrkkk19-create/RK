package com.example.game.gl

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.IntBuffer

/**
 * Holds an interleaved OpenGL ES 3.0 VAO/VBO/IBO mesh:
 * position(3) + normal(3) + uv(2) = 8 floats per vertex.
 */
class Mesh(
    vertices: FloatArray,
    indices: IntArray,
) {
    val vao: Int
    private val vbo: Int
    private val ibo: Int
    val indexCount: Int = indices.size

    init {
        val vaoArr = IntArray(1)
        GLES30.glGenVertexArrays(1, vaoArr, 0)
        vao = vaoArr[0]
        GLES30.glBindVertexArray(vao)

        val bufArr = IntArray(2)
        GLES30.glGenBuffers(2, bufArr, 0)
        vbo = bufArr[0]
        ibo = bufArr[1]

        val vBuf: FloatBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(vertices)
        vBuf.position(0)

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vertices.size * 4, vBuf, GLES30.GL_STATIC_DRAW)

        val iBuf: IntBuffer = ByteBuffer.allocateDirect(indices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asIntBuffer()
            .put(indices)
        iBuf.position(0)

        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, ibo)
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, indices.size * 4, iBuf, GLES30.GL_STATIC_DRAW)

        val stride = 8 * 4
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, stride, 6 * 4)

        GLES30.glBindVertexArray(0)
    }

    fun draw() {
        GLES30.glBindVertexArray(vao)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, indexCount, GLES30.GL_UNSIGNED_INT, 0)
    }

    fun release() {
        GLES30.glDeleteVertexArrays(1, intArrayOf(vao), 0)
        GLES30.glDeleteBuffers(2, intArrayOf(vbo, ibo), 0)
    }
}

data class Material(
    val r: Float,
    val g: Float,
    val b: Float,
    val metallic: Float = 0f,
    val roughness: Float = 0.5f,
    val clearcoat: Float = 0f,
    val emissiveR: Float = 0f,
    val emissiveG: Float = 0f,
    val emissiveB: Float = 0f,
    val alpha: Float = 1f,
    val textureId: Int = 0,
) {
    companion object {
        // Authentic New Holland Punjab palette
        val NH_BLUE = Material(0.02f, 0.31f, 0.72f, metallic = 0.42f, roughness = 0.24f, clearcoat = 0.95f)
        val NH_BLUE_DARK = Material(0.01f, 0.19f, 0.48f, metallic = 0.35f, roughness = 0.32f, clearcoat = 0.80f)
        val NH_STRIPE_WHITE = Material(0.92f, 0.94f, 0.97f, metallic = 0.1f, roughness = 0.28f, clearcoat = 0.5f)
        val NH_GOLD = Material(0.94f, 0.73f, 0.12f, metallic = 0.65f, roughness = 0.28f, clearcoat = 0.6f)
        val CHROME = Material(0.88f, 0.90f, 0.93f, metallic = 0.96f, roughness = 0.10f, clearcoat = 0.8f)
        val STEEL = Material(0.55f, 0.58f, 0.62f, metallic = 0.85f, roughness = 0.38f)
        val CAST_IRON = Material(0.11f, 0.12f, 0.14f, metallic = 0.55f, roughness = 0.68f)
        val GRILLE_BLACK = Material(0.06f, 0.06f, 0.07f, metallic = 0.25f, roughness = 0.55f)
        val RUBBER_TYRE = Material(0.09f, 0.09f, 0.095f, metallic = 0.02f, roughness = 0.88f)
        val LEATHER_SEAT = Material(0.12f, 0.10f, 0.09f, metallic = 0.04f, roughness = 0.62f)
        val MIRROR_GLASS = Material(0.82f, 0.90f, 0.96f, metallic = 0.98f, roughness = 0.04f)
        val RIM_WHITE = Material(0.90f, 0.90f, 0.86f, metallic = 0.32f, roughness = 0.34f, clearcoat = 0.5f)
        val IMPLEMENT_RED = Material(0.76f, 0.14f, 0.10f, metallic = 0.25f, roughness = 0.42f, clearcoat = 0.35f)
        val IMPLEMENT_ORANGE = Material(0.88f, 0.36f, 0.06f, metallic = 0.22f, roughness = 0.44f, clearcoat = 0.30f)
        val IMPLEMENT_YELLOW = Material(0.92f, 0.72f, 0.08f, metallic = 0.20f, roughness = 0.40f, clearcoat = 0.35f)
        val TROLLEY_GREEN = Material(0.10f, 0.42f, 0.22f, metallic = 0.22f, roughness = 0.46f, clearcoat = 0.25f)
        val TANKER_SILVER = Material(0.80f, 0.83f, 0.86f, metallic = 0.82f, roughness = 0.24f, clearcoat = 0.70f)
        val TRUNK_BARK = Material(0.28f, 0.20f, 0.13f, metallic = 0.0f, roughness = 0.94f)
        val FOLIAGE_DEEP = Material(0.15f, 0.34f, 0.12f, metallic = 0.0f, roughness = 0.82f)
        val FOLIAGE_WARM = Material(0.22f, 0.42f, 0.14f, metallic = 0.0f, roughness = 0.78f)
        val BRICK_WALL = Material(0.58f, 0.29f, 0.20f, metallic = 0.0f, roughness = 0.92f)
        val WHITEWASH = Material(0.85f, 0.82f, 0.74f, metallic = 0.0f, roughness = 0.90f)
        val HAY_GOLD = Material(0.76f, 0.62f, 0.26f, metallic = 0.0f, roughness = 0.94f)
        val WOOD_POST = Material(0.36f, 0.24f, 0.15f, metallic = 0.0f, roughness = 0.92f)
        val HEADLIGHT_OFF = Material(0.88f, 0.90f, 0.92f, metallic = 0.5f, roughness = 0.08f, clearcoat = 1f)
        val HEADLIGHT_ON = Material(1.0f, 0.96f, 0.84f, metallic = 0.1f, roughness = 0.06f, emissiveR = 6.5f, emissiveG = 5.8f, emissiveB = 4.2f)
        val TAILLIGHT_OFF = Material(0.45f, 0.05f, 0.04f, metallic = 0.1f, roughness = 0.18f, clearcoat = 0.8f)
        val TAILLIGHT_ON = Material(0.95f, 0.10f, 0.08f, metallic = 0.1f, roughness = 0.12f, emissiveR = 5.0f, emissiveG = 0.35f, emissiveB = 0.2f)
        val BLINKER_OFF = Material(0.68f, 0.40f, 0.05f, metallic = 0.1f, roughness = 0.22f)
        val BLINKER_ON = Material(1.0f, 0.68f, 0.08f, metallic = 0.1f, roughness = 0.12f, emissiveR = 5.2f, emissiveG = 2.8f, emissiveB = 0.2f)
        val SPEAKER_CONE = Material(0.07f, 0.07f, 0.08f, metallic = 0.15f, roughness = 0.52f)
        val LED_BLUE_ON = Material(0.15f, 0.65f, 1.0f, metallic = 0.0f, roughness = 0.15f, emissiveR = 0.6f, emissiveG = 2.6f, emissiveB = 5.5f)
        val LED_BLUE_OFF = Material(0.08f, 0.20f, 0.38f, metallic = 0.2f, roughness = 0.35f)
        val TASSEL_RED = Material(0.84f, 0.12f, 0.14f, metallic = 0.0f, roughness = 0.82f)
        val WATER_BLUE = Material(0.14f, 0.48f, 0.70f, metallic = 0.1f, roughness = 0.08f, clearcoat = 0.9f, alpha = 0.88f)
    }
}
