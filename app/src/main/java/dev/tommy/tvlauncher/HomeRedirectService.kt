package dev.tommy.tvlauncher

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent

private const val GOOGLE_TV_LAUNCHER_PACKAGE = "com.google.android.apps.tv.launcherx"
private const val HOME_ACTIVITY_SUFFIX = "HomeActivity"
private const val REDIRECT_COOLDOWN_MS = 1500L
private const val WAKE_LAUNCH_DELAY_MS = 700L

class HomeRedirectService : AccessibilityService() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val screenOnReceiver = ScreenOnReceiver(::scheduleLaunchAfterWake)
    private var lastRedirectAt = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        registerReceiver(screenOnReceiver, IntentFilter(Intent.ACTION_SCREEN_ON))
    }

    override fun onDestroy() {
        unregisterReceiver(screenOnReceiver)
        mainHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (isGoogleTvHome(event)) openLauncher()
    }

    override fun onInterrupt() = Unit

    private fun scheduleLaunchAfterWake() {
        mainHandler.postDelayed(::openLauncher, WAKE_LAUNCH_DELAY_MS)
    }

    private fun openLauncher() {
        val now = SystemClock.elapsedRealtime()
        if (now - lastRedirectAt < REDIRECT_COOLDOWN_MS) return
        lastRedirectAt = now
        startActivity(launcherIntent())
    }

    private fun isGoogleTvHome(event: AccessibilityEvent): Boolean {
        val isWindowChange = event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        val isGoogleTvLauncher = event.packageName == GOOGLE_TV_LAUNCHER_PACKAGE
        val isHomeScreen = event.className?.endsWith(HOME_ACTIVITY_SUFFIX) == true
        return isWindowChange && isGoogleTvLauncher && isHomeScreen
    }

    private fun launcherIntent() = Intent(this, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
}

private class ScreenOnReceiver(private val onScreenOn: () -> Unit) : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = onScreenOn()
}
