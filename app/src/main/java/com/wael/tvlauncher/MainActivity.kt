package com.wael.tvlauncher

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.TextView
import com.wael.tvlauncher.home.HomeModule
import com.wael.tvlauncher.screensaver.ScreensaverModule
import com.wael.tvlauncher.shared.SharedModule

/**
 * Phase 1 shell only: proves the four modules compile and link together.
 * Feature work starts in Phase 2.
 */
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val label = TextView(this).apply {
            text = "Wael TV Launcher\nPhase 1: ${HomeModule.MODULE_NAME} / ${ScreensaverModule.MODULE_NAME} / ${SharedModule.MODULE_NAME}"
            textSize = 24f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xFF0A0E1C.toInt())
        }
        setContentView(label)
    }
}
