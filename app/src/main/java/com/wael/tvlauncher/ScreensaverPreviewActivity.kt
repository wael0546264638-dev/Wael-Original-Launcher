package com.wael.tvlauncher

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.KeyEvent
import android.view.Window
import android.view.WindowManager
import com.wael.tvlauncher.screensaver.ScreensaverViewHost

class ScreensaverPreviewActivity : Activity() {
    private var host: ScreensaverViewHost? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        )
        window.decorView.setBackgroundColor(Color.rgb(11, 15, 23))

        val viewHost = ScreensaverViewHost(
            context = this,
            onRequestExit = { finish(); overridePendingTransition(0, 0) }
        )
        host = viewHost
        val v = viewHost.createView()
        setContentView(v)
        v.requestFocus()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        finish()
        overridePendingTransition(0, 0)
        return true
    }

    override fun onBackPressed() {
        finish()
        overridePendingTransition(0, 0)
    }

    override fun onDestroy() {
        host?.destroy()
        host = null
        super.onDestroy()
    }
}
