package com.umasankar.monsoon

import android.app.Activity
import android.content.Context
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.window.OnBackInvokedDispatcher
import com.umasankar.monsoon.core.Atlas
import com.umasankar.monsoon.core.Btn
import com.umasankar.monsoon.core.Game
import com.umasankar.monsoon.core.Img
import com.umasankar.monsoon.core.Mixer
import com.umasankar.monsoon.core.Platform

/** Hosts Monsoon full screen: one GL view, one sound stream, keys and game controllers. */
class MainActivity : Activity() {
    private lateinit var view: GameView
    private lateinit var audio: AudioOut
    private lateinit var game: Game
    private val mixer = Mixer()
    private var axisLeft = false
    private var axisRight = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val prefs = getSharedPreferences("monsoon", Context.MODE_PRIVATE)
        val pf = object : Platform {
            override fun load(key: String): String? = prefs.getString(key, null)
            override fun save(key: String, value: String?) { prefs.edit().apply { if (value == null) remove(key) else putString(key, value) }.apply() }
            override fun buzz(ms: Int) = vibrate(ms)
            override fun quit() = finish()
        }
        game = Game(pf, mixer, loadAtlas()) { n -> runCatching { assets.open("levels/$n.txt").bufferedReader().use { it.readText() } }.getOrNull() }
        audio = AudioOut(mixer)
        view = GameView(this, game)
        setContentView(view)
        if (Build.VERSION.SDK_INT >= 33) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT) { back() }
        }
    }

    private fun loadAtlas(): Atlas {
        val opts = BitmapFactory.Options().apply { inScaled = false; inPremultiplied = false }
        val bmp = assets.open("atlas.png").use { BitmapFactory.decodeStream(it, null, opts) }!!
        val px = IntArray(bmp.width * bmp.height)
        bmp.getPixels(px, 0, bmp.width, 0, 0, bmp.width, bmp.height)
        for (i in px.indices) if (px[i] ushr 24 != 255) px[i] = 0
        val text = assets.open("atlas.txt").bufferedReader().use { it.readText() }
        return Atlas.parse(Img(bmp.width, bmp.height, px), text).also { bmp.recycle() }
    }

    private fun back() {
        val stay = synchronized(game) { game.back() }
        if (!stay) finish()
    }

    @Deprecated("Android 12 and older")
    override fun onBackPressed() = back()

    override fun onResume() {
        super.onResume()
        hideBars()
        audio.start()
        view.onResume()
    }

    override fun onPause() {
        synchronized(game) { game.pause() }
        view.onPause()
        audio.stop()
        game.input.cancel()
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideBars()
    }

    private fun hideBars() {
        window.insetsController?.let {
            it.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
            it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    // ---------------------------------------------------------------- keyboards and game controllers

    private fun btnFor(code: Int): Btn? = when (code) {
        KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A -> Btn.LEFT
        KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D -> Btn.RIGHT
        KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_Z, KeyEvent.KEYCODE_K,
        KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER -> Btn.JUMP
        KeyEvent.KEYCODE_X, KeyEvent.KEYCODE_J, KeyEvent.KEYCODE_CTRL_LEFT, KeyEvent.KEYCODE_BUTTON_B,
        KeyEvent.KEYCODE_BUTTON_X, KeyEvent.KEYCODE_BUTTON_Y -> Btn.THROW
        KeyEvent.KEYCODE_BUTTON_START, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_P -> Btn.PAUSE
        else -> null
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val b = btnFor(keyCode) ?: return super.onKeyDown(keyCode, event)
        if (event.repeatCount == 0) game.input.key(b, true)
        return true
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        val b = btnFor(keyCode) ?: return super.onKeyUp(keyCode, event)
        game.input.key(b, false)
        return true
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (event.isFromSource(InputDevice.SOURCE_JOYSTICK) && event.action == MotionEvent.ACTION_MOVE) {
            val x = event.getAxisValue(MotionEvent.AXIS_X).let { if (kotlin.math.abs(it) > 0.4f) it else event.getAxisValue(MotionEvent.AXIS_HAT_X) }
            val l = x < -0.4f
            val r = x > 0.4f
            if (l != axisLeft) { axisLeft = l; game.input.key(Btn.LEFT, l) }
            if (r != axisRight) { axisRight = r; game.input.key(Btn.RIGHT, r) }
            return true
        }
        return super.onGenericMotionEvent(event)
    }

    private fun vibrate(ms: Int) {
        val v: Vibrator? = if (Build.VERSION.SDK_INT >= 31) getSystemService(VibratorManager::class.java)?.defaultVibrator
        else @Suppress("DEPRECATION") getSystemService(Vibrator::class.java)
        if (v == null || !v.hasVibrator()) return
        v.vibrate(VibrationEffect.createOneShot(ms.toLong(), if (ms < 30) 80 else 160))
    }
}
