package com.umasankar.tonic

import android.app.Activity
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.window.OnBackInvokedDispatcher
import com.umasankar.duo.Duo
import com.umasankar.duoandroid.WifiDuo
import com.umasankar.tonic.core.Mixer
import com.umasankar.tonic.core.Platform
import com.umasankar.tonic.core.Tonic

/** Hosts the game full screen: one view that draws Tonic's pixels, one audio stream, the Wi-Fi link. */
class MainActivity : Activity() {
    private lateinit var view: GameView
    private lateinit var audio: AudioOut
    private lateinit var game: Tonic
    private lateinit var wifi: WifiDuo
    private val mixer = Mixer()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("tonic", Context.MODE_PRIVATE)
        val name = Settings.Global.getString(contentResolver, Settings.Global.DEVICE_NAME)?.takeIf { it.isNotBlank() } ?: Build.MODEL
        wifi = WifiDuo(this, "tonic", name)
        val pf = object : Platform {
            override fun load(key: String): String? = prefs.getString(key, null)
            override fun save(key: String, value: String?) { prefs.edit().apply { if (value == null) remove(key) else putString(key, value) }.apply() }
            override fun buzz(ms: Int) = vibrate(ms)
            override fun keepAwake(on: Boolean) {
                runOnUiThread { if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
            }
            override fun quit() = finish()
            override val duo: Duo get() = wifi
            override val phoneName: String get() = name
        }
        game = Tonic(pf, mixer)
        audio = AudioOut(mixer)
        view = GameView(this, game)
        setContentView(view)
        if (Build.VERSION.SDK_INT >= 33) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT) { if (!game.back()) finish() }
        }
    }

    @Deprecated("Android 12 and older")
    override fun onBackPressed() { if (!game.back()) finish() }

    override fun onResume() {
        super.onResume()
        hideBars()
        audio.start()
        view.resume()
    }

    override fun onPause() {
        game.pause()
        view.pause()
        audio.stop()
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideBars() else game.pause()
    }

    override fun onDestroy() {
        wifi.stop()
        super.onDestroy()
    }

    private fun hideBars() {
        window.insetsController?.let {
            it.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
            it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    private fun vibrate(ms: Int) {
        val v: Vibrator? = if (Build.VERSION.SDK_INT >= 31) (getSystemService(VibratorManager::class.java))?.defaultVibrator
        else @Suppress("DEPRECATION") getSystemService(Vibrator::class.java)
        if (v == null || !v.hasVibrator()) return
        v.vibrate(VibrationEffect.createOneShot(ms.toLong(), if (ms < 30) 90 else 180))
    }
}
