package dev.tommy.tvlauncher

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.tv.TvContract
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

private const val GOOGLE_TV_LAUNCHER_PACKAGE = "com.google.android.apps.tv.launcherx"
private const val HOME_ACTIVITY_SUFFIX = "HomeActivity"
private const val REDIRECT_COOLDOWN_MS = 1500L
private const val WAKE_LAUNCH_DELAY_MS = 700L
private const val PREVIEW_PORT_NUMBER = 2
private const val PREVIEW_DEVICE_NAME = "PlayStation 5"
private val CONFIRM_KEY_CODES = setOf(KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER)

class HomeRedirectService : AccessibilityService() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val screenOnReceiver = ScreenOnReceiver(::scheduleLaunchAfterWake)
    private val openLauncherTask = Runnable(::openLauncher)
    private var customization: Customization? = null
    private var artRepository: ArtRepository? = null
    private var consoleNotice: ConsoleNotice? = null
    private var consoleWatcher: ConsoleWatcher? = null
    private var noticePort: PortInfo? = null
    private var lastRedirectAt = 0L
    private var isReceiverRegistered = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        customization = Customization(this)
        artRepository = ArtRepository(this)
        consoleNotice = ConsoleNotice(this)
        consoleWatcher = ConsoleWatcher(this, ::announceConsole).also { it.start() }
        registerReceiver(screenOnReceiver, IntentFilter(Intent.ACTION_SCREEN_ON))
        isReceiverRegistered = true
    }

    override fun onDestroy() {
        instance = null
        consoleWatcher?.stop()
        consoleNotice?.release()
        if (isReceiverRegistered) unregisterReceiver(screenOnReceiver)
        mainHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (isGoogleTvHome(event)) openLauncher()
    }

    override fun onInterrupt() = Unit

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val isConfirmKey = event.keyCode in CONFIRM_KEY_CODES
        if (!isConfirmKey || consoleNotice?.isVisible != true) return false
        if (event.action == KeyEvent.ACTION_DOWN) openAnnouncedPort()
        return true
    }

    fun previewConsoleNotice() {
        val port = PortInfo("", PREVIEW_PORT_NUMBER, PREVIEW_DEVICE_NAME, true)
        showNotice(port)
    }

    private fun announceConsole(port: PortInfo) {
        if (customization?.consoleNoticesEnabled() == true) showNotice(port)
    }

    private fun openAnnouncedPort() {
        val port = noticePort
        consoleNotice?.hide()
        if (port == null || port.inputId.isEmpty()) return
        val passthroughUri = TvContract.buildChannelUriForPassthroughInput(port.inputId)
        startActivity(Intent(Intent.ACTION_VIEW, passthroughUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun showNotice(port: PortInfo) {
        noticePort = port
        val portLabel = getString(R.string.port_label, port.number)
        val title = port.deviceName?.let { getString(R.string.console_title, it, portLabel) } ?: getString(R.string.port_connected, portLabel)
        val repository = artRepository ?: return
        val art = repository.detectArtId(port.deviceName)?.let(repository::load) ?: PortArtFactory.create(this, portLabel)
        consoleNotice?.show(title, getString(R.string.notice_hint), art)
    }

    private fun scheduleLaunchAfterWake() {
        mainHandler.postDelayed(openLauncherTask, WAKE_LAUNCH_DELAY_MS)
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

    companion object {
        var instance: HomeRedirectService? = null
            private set
    }
}

private class ScreenOnReceiver(private val onScreenOn: () -> Unit) : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = onScreenOn()
}
