package dev.tommy.tvlauncher

import android.app.Activity
import android.os.Bundle
import android.view.KeyEvent

class ScreensaverPreviewActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(ScreensaverView(this))
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        finish()
        return true
    }
}
