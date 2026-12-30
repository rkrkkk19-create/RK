package com.example.game.ui

import android.content.Context
import android.opengl.GLSurfaceView
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import com.example.game.gl.TractorGLRenderer

/**
 * Custom OpenGL ES 3.0 GLSurfaceView with built-in finger-controlled camera rotation
 * (360° drag orbit), pinch-to-zoom, and double-tap to reset angle.
 */
class TractorGLView(
    context: Context,
    private val renderer: TractorGLRenderer,
) : GLSurfaceView(context) {

    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var isDragging = false

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                renderer.userZoom = (renderer.userZoom - (detector.scaleFactor - 1f) * 6.5f).coerceIn(-3.0f, 8.0f)
                return true
            }
        },
    )

    private val tapDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onDoubleTap(e: MotionEvent): Boolean {
                renderer.resetCameraOrbit()
                return true
            }
        },
    )

    init {
        holder.setFormat(android.graphics.PixelFormat.OPAQUE)
        setEGLContextClientVersion(3)
        setEGLConfigChooser(8, 8, 8, 0, 16, 0)
        preserveEGLContextOnPause = true
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (renderer.isMenuShowcase || renderer.isPaused) return super.onTouchEvent(event)
        scaleDetector.onTouchEvent(event)
        tapDetector.onTouchEvent(event)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastTouchX = event.x
                lastTouchY = event.y
                isDragging = true
            }
            MotionEvent.ACTION_MOVE -> {
                if (isDragging && !scaleDetector.isInProgress && event.pointerCount == 1) {
                    val dx = event.x - lastTouchX
                    val dy = event.y - lastTouchY
                    renderer.userOrbitYaw -= dx * 0.0065f
                    renderer.userOrbitPitch = (renderer.userOrbitPitch + dy * 0.0045f).coerceIn(-0.22f, 0.72f)
                }
                lastTouchX = event.x
                lastTouchY = event.y
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isDragging = false
            }
        }
        return true
    }
}
