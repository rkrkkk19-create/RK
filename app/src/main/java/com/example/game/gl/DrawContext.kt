package com.example.game.gl

import android.opengl.GLES30
import android.opengl.Matrix

/**
 * Lightweight matrix stack and uniform binder shared across tractor, equipment, and world renderers.
 * Works identically for both the Shadow Depth pass and the main Cook-Torrance PBR pass.
 */
class DrawContext {
    private val stack = Array(20) { FloatArray(16) }
    private var top = 0
    private val normalMat = FloatArray(16)
    private val invMat = FloatArray(16)
    private val lightMvp = FloatArray(16)

    var shadowPass = false
    var lightSpaceMat = FloatArray(16)

    // Uniform locations for PBR shader
    var uModel = 0
    var uNormalMat = 0
    var uAlbedo = 0
    var uMetallic = 0
    var uRoughness = 0
    var uEmissive = 0
    var uClearcoat = 0
    var uUseTex = 0
    var uAlbedoTex = 0
    var uAlpha = 0

    // Uniform location for shadow shader
    var uLightMVP = 0

    init {
        Matrix.setIdentityM(stack[0], 0)
    }

    fun reset() {
        top = 0
        Matrix.setIdentityM(stack[0], 0)
    }

    fun push() {
        if (top + 1 < stack.size) {
            System.arraycopy(stack[top], 0, stack[top + 1], 0, 16)
            top++
        }
    }

    fun pop() {
        if (top > 0) top--
    }

    fun translate(x: Float, y: Float, z: Float) {
        Matrix.translateM(stack[top], 0, x, y, z)
    }

    fun rotateY(deg: Float) {
        Matrix.rotateM(stack[top], 0, deg, 0f, 1f, 0f)
    }

    fun rotateX(deg: Float) {
        Matrix.rotateM(stack[top], 0, deg, 1f, 0f, 0f)
    }

    fun rotateZ(deg: Float) {
        Matrix.rotateM(stack[top], 0, deg, 0f, 0f, 1f)
    }

    fun scale(x: Float, y: Float, z: Float) {
        Matrix.scaleM(stack[top], 0, x, y, z)
    }

    fun draw(mesh: Mesh, material: Material) {
        val m = stack[top]
        if (shadowPass) {
            if (material.alpha < 0.5f) return
            Matrix.multiplyMM(lightMvp, 0, lightSpaceMat, 0, m, 0)
            GLES30.glUniformMatrix4fv(uLightMVP, 1, false, lightMvp, 0)
            mesh.draw()
            return
        }

        GLES30.glUniformMatrix4fv(uModel, 1, false, m, 0)
        if (Matrix.invertM(invMat, 0, m, 0)) {
            Matrix.transposeM(normalMat, 0, invMat, 0)
        } else {
            System.arraycopy(m, 0, normalMat, 0, 16)
        }
        GLES30.glUniformMatrix4fv(uNormalMat, 1, false, normalMat, 0)
        GLES30.glUniform3f(uAlbedo, material.r, material.g, material.b)
        GLES30.glUniform1f(uMetallic, material.metallic)
        GLES30.glUniform1f(uRoughness, material.roughness)
        GLES30.glUniform3f(uEmissive, material.emissiveR, material.emissiveG, material.emissiveB)
        GLES30.glUniform1f(uClearcoat, material.clearcoat)
        GLES30.glUniform1f(uAlpha, material.alpha)

        if (material.textureId != 0) {
            GLES30.glActiveTexture(GLES30.GL_TEXTURE3)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, material.textureId)
            GLES30.glUniform1i(uAlbedoTex, 3)
            GLES30.glUniform1f(uUseTex, 1f)
        } else {
            GLES30.glUniform1f(uUseTex, 0f)
        }
        mesh.draw()
    }
}
