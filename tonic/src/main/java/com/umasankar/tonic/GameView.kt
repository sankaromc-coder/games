package com.umasankar.tonic

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View
import com.umasankar.tonic.core.Art
import com.umasankar.tonic.core.Tonic

/**
 * Draws Tonic's small pixel frame scaled up by a whole number with no smoothing, so every art pixel stays square,
 * and passes touches back in frame pixels. Runs the game clock from the display's frame callback.
 */
@SuppressLint("ViewConstructor")
class GameView(context: Context, private val game: Tonic) : View(context), Choreographer.FrameCallback {
    private var scale = 1
    private var offX = 0
    private var offY = 0
    private var bmp: Bitmap? = null
    private val paint = Paint().apply { isFilterBitmap = false; isAntiAlias = false; isDither = false }
    private val src = Rect()
    private val dst = Rect()
    private var running = false
    private var lastNs = 0L

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        if (w <= 0 || h <= 0) return
        // At least 216 x 480 art pixels (108 x 240 layout units); as big a whole-number scale as fits.
        scale = maxOf(1, minOf(w / 216, h / 480))
        game.resize(w / scale, h / scale)
        val vw = game.frame.w; val vh = game.frame.h
        offX = (w - vw * scale) / 2; offY = (h - vh * scale) / 2
        bmp = Bitmap.createBitmap(vw, vh, Bitmap.Config.ARGB_8888)
    }

    fun resume() { if (!running) { running = true; lastNs = 0L; Choreographer.getInstance().postFrameCallback(this) } }
    fun pause() { running = false; Choreographer.getInstance().removeFrameCallback(this); game.cancelTouches() }

    override fun doFrame(frameTimeNanos: Long) {
        if (!running) return
        val dt = if (lastNs == 0L) 16 else ((frameTimeNanos - lastNs) / 1_000_000L).toInt()
        lastNs = frameTimeNanos
        game.tick(dt)
        invalidate()
        Choreographer.getInstance().postFrameCallback(this)
    }

    override fun onDraw(canvas: Canvas) {
        val b = bmp ?: return
        val f = game.draw()
        if (f.w != b.width || f.h != b.height) return
        b.setPixels(f.px, 0, f.w, 0, 0, f.w, f.h)
        canvas.drawColor(Art.INK)
        src.set(0, 0, f.w, f.h)
        dst.set(offX, offY, offX + f.w * scale, offY + f.h * scale)
        canvas.drawBitmap(b, src, dst, paint)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        // Touches go to the game in layout units.
        val unit = scale * game.U
        fun vx(i: Int) = ((e.getX(i) - offX) / unit).toInt()
        fun vy(i: Int) = ((e.getY(i) - offY) / unit).toInt()
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> { val i = e.actionIndex; game.down(e.getPointerId(i), vx(i), vy(i)) }
            MotionEvent.ACTION_MOVE -> for (i in 0 until e.pointerCount) game.move(e.getPointerId(i), vx(i), vy(i))
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> { val i = e.actionIndex; game.up(e.getPointerId(i), vx(i), vy(i)) }
            MotionEvent.ACTION_CANCEL -> game.cancelTouches()
        }
        return true
    }
}
