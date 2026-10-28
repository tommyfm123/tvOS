package dev.tommy.tvlauncher

import android.service.dreams.DreamService

class ScreensaverService : DreamService() {
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true
        setContentView(ScreensaverView(this))
    }
}
