package com.umasankar.twain

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View
import com.umasankar.twain.core.Twain

/** One full-screen view: draws Twain every display frame and hands every finger to it. */
@SuppressLint("ViewConstructor")
class TwainView(context: Context, private val app: Twain) : View(context), Choreographer.FrameCallback {
    private val gfx = AndroidGfx(context.assets)
    private var running = false
    private var lastNs = 0L

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) { if (w > 0 && h > 0) app.resize(w, h) }

    fun resume() { if (!running) { running = true; lastNs = 0L; Choreographer.getInstance().postFrameCallback(this) } }
    fun pause() { running = false; Choreographer.getInstance().removeFrameCallback(this); app.cancelTouches() }

    override fun doFrame(frameTimeNanos: Long) {
        if (!running) return
        val dt = if (lastNs == 0L) 16 else ((frameTimeNanos - lastNs) / 1_000_000L).toInt()
        lastNs = frameTimeNanos
        app.frame(dt)
        invalidate()
        Choreographer.getInstance().postFrameCallback(this)
    }

    override fun onDraw(canvas: Canvas) {
        gfx.canvas = canvas
        app.draw(gfx)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> { val i = e.actionIndex; app.down(e.getPointerId(i), e.getX(i), e.getY(i)) }
            MotionEvent.ACTION_MOVE -> for (i in 0 until e.pointerCount) app.move(e.getPointerId(i), e.getX(i), e.getY(i))
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> { val i = e.actionIndex; app.up(e.getPointerId(i), e.getX(i), e.getY(i)) }
            MotionEvent.ACTION_CANCEL -> app.cancelTouches()
        }
        return true
    }
}
