package com.umasankar.monsoon

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.view.MotionEvent
import android.view.WindowInsets
import com.umasankar.monsoon.core.Game
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

/**
 * Draws the game. The game paints a small picture in game pixels; this view puts it on the screen once a frame,
 * scaled up with "sharp bilinear" filtering: every game pixel stays a crisp square, with only a one-pixel soft
 * seam where the scale isn't a whole number, so nothing shimmers when the level scrolls.
 */
@SuppressLint("ViewConstructor")
class GameView(context: Context, private val game: Game) : GLSurfaceView(context), GLSurfaceView.Renderer {
    private var program = 0
    private var tex = 0
    private var bitmap: Bitmap? = null
    private var aPos = 0
    private var aUv = 0
    private var uTexSize = 0
    private var uScale = 0
    private val quad: FloatBuffer = ByteBuffer.allocateDirect(16 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
        // x, y, u, v
        put(floatArrayOf(-1f, -1f, 0f, 1f, 1f, -1f, 1f, 1f, -1f, 1f, 0f, 0f, 1f, 1f, 1f, 0f)); position(0)
    }
    private var lastNs = 0L
    private var acc = 0L
    private var screenW = 0
    private var screenH = 0
    @Volatile private var cutTop = 0
    @Volatile private var cutBottom = 0
    @Volatile private var needResize = false

    init {
        setEGLContextClientVersion(2)
        preserveEGLContextOnPause = true
        setRenderer(this)
        renderMode = RENDERMODE_CONTINUOUSLY
        isFocusable = true
    }

    override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
        val cut = insets.displayCutout
        val t = cut?.safeInsetTop ?: 0
        val b = cut?.safeInsetBottom ?: 0
        if (t != cutTop || b != cutBottom) { cutTop = t; cutBottom = b; needResize = true }
        return super.onApplyWindowInsets(insets)
    }

    // ---------------------------------------------------------------- GL thread

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        program = link(VERT, FRAG)
        aPos = GLES20.glGetAttribLocation(program, "aPos")
        aUv = GLES20.glGetAttribLocation(program, "aUv")
        uTexSize = GLES20.glGetUniformLocation(program, "uTexSize")
        uScale = GLES20.glGetUniformLocation(program, "uScale")
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        tex = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        bitmap = null
        GLES20.glClearColor(0.07f, 0.07f, 0.08f, 1f)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        screenW = width; screenH = height
        GLES20.glViewport(0, 0, width, height)
        resizeGame()
    }

    private fun resizeGame() {
        needResize = false
        synchronized(game) {
            game.resize(screenW, screenH, cutTop, cutBottom)
            game.draw()
        }
        val p = game.pix
        val b = bitmap
        if (b == null || b.width != p.w || b.height != p.h) {
            b?.recycle()
            bitmap = Bitmap.createBitmap(p.w, p.h, Bitmap.Config.ARGB_8888).also {
                it.setPixels(p.px, 0, p.w, 0, 0, p.w, p.h)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex)
                GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, it, 0)
            }
        }
        lastNs = 0L
    }

    override fun onDrawFrame(gl: GL10?) {
        if (needResize && screenW > 0) resizeGame()
        val now = System.nanoTime()
        if (lastNs == 0L) lastNs = now
        acc = minOf(acc + (now - lastNs), 250_000_000L)
        lastNs = now
        var ticked = false
        synchronized(game) {
            while (acc >= STEP) { game.tick(); acc -= STEP; ticked = true }
            if (ticked) game.draw()
        }
        val b = bitmap ?: return
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex)
        if (ticked) {
            val p = game.pix
            if (p.w == b.width && p.h == b.height) {
                b.setPixels(p.px, 0, p.w, 0, 0, p.w, p.h)
                GLUtils.texSubImage2D(GLES20.GL_TEXTURE_2D, 0, 0, 0, b)
            }
        }
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        GLES20.glUseProgram(program)
        GLES20.glUniform2f(uTexSize, b.width.toFloat(), b.height.toFloat())
        GLES20.glUniform2f(uScale, screenW / b.width.toFloat(), screenH / b.height.toFloat())
        quad.position(0)
        GLES20.glVertexAttribPointer(aPos, 2, GLES20.GL_FLOAT, false, 16, quad)
        GLES20.glEnableVertexAttribArray(aPos)
        quad.position(2)
        GLES20.glVertexAttribPointer(aUv, 2, GLES20.GL_FLOAT, false, 16, quad)
        GLES20.glEnableVertexAttribArray(aUv)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
    }

    // ---------------------------------------------------------------- touch (UI thread)

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val l = game.layout
        val sx = l.sx
        val sy = l.sy
        val input = game.input
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> { val i = e.actionIndex; input.down(e.getPointerId(i), e.getX(i) * sx, e.getY(i) * sy) }
            MotionEvent.ACTION_MOVE -> for (i in 0 until e.pointerCount) input.move(e.getPointerId(i), e.getX(i) * sx, e.getY(i) * sy)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> input.up(e.getPointerId(e.actionIndex))
            MotionEvent.ACTION_CANCEL -> input.cancel()
        }
        return true
    }

    private fun link(vs: String, fs: String): Int {
        fun shader(type: Int, src: String): Int {
            val s = GLES20.glCreateShader(type)
            GLES20.glShaderSource(s, src)
            GLES20.glCompileShader(s)
            val ok = IntArray(1)
            GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0)
            if (ok[0] == 0) throw RuntimeException("shader: " + GLES20.glGetShaderInfoLog(s))
            return s
        }
        val p = GLES20.glCreateProgram()
        GLES20.glAttachShader(p, shader(GLES20.GL_VERTEX_SHADER, vs))
        GLES20.glAttachShader(p, shader(GLES20.GL_FRAGMENT_SHADER, fs))
        GLES20.glLinkProgram(p)
        return p
    }

    companion object {
        private const val STEP = 1_000_000_000L / 60

        private const val VERT = """
attribute vec2 aPos;
attribute vec2 aUv;
varying vec2 vUv;
void main() { vUv = aUv; gl_Position = vec4(aPos, 0.0, 1.0); }
"""
        private const val FRAG = """
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
uniform sampler2D uTex;
uniform vec2 uTexSize;
uniform vec2 uScale;
varying vec2 vUv;
void main() {
    vec2 texel = vUv * uTexSize;
    vec2 base = floor(texel);
    vec2 c = fract(texel) - 0.5;
    vec2 range = 0.5 - 0.5 / uScale;
    vec2 m = (c - clamp(c, -range, range)) * uScale + 0.5;
    gl_FragColor = texture2D(uTex, (base + m) / uTexSize);
}
"""
    }
}
