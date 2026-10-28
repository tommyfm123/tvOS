package dev.tommy.tvlauncher

import android.content.Context
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.os.Handler
import android.os.Looper

private const val SETTLE_DELAY_MS = 2500L

class ConsoleWatcher(
    context: Context,
    private val onConnected: (PortInfo) -> Unit,
) : TvInputManager.TvInputCallback() {
    private val inputManager = context.getSystemService(TvInputManager::class.java)
    private val portRepository = PortRepository(context)
    private val handler = Handler(Looper.getMainLooper())
    private val announcedNames = mutableMapOf<String, String?>()
    private val checkTask = Runnable(::checkPorts)

    fun start() {
        portRepository.loadPorts().filter { it.isConnected }.forEach { announcedNames[it.inputId] = it.deviceName }
        inputManager?.registerCallback(this, handler)
    }

    fun stop() {
        inputManager?.unregisterCallback(this)
        handler.removeCallbacksAndMessages(null)
    }

    override fun onInputStateChanged(inputId: String, state: Int) = scheduleCheck()

    override fun onInputAdded(inputId: String) = scheduleCheck()

    override fun onInputRemoved(inputId: String) = scheduleCheck()

    override fun onInputUpdated(inputId: String) = scheduleCheck()

    override fun onTvInputInfoUpdated(inputInfo: TvInputInfo) = scheduleCheck()

    private fun scheduleCheck() {
        handler.removeCallbacks(checkTask)
        handler.postDelayed(checkTask, SETTLE_DELAY_MS)
    }

    private fun checkPorts() {
        val ports = portRepository.loadPorts()
        announcedNames.keys.retainAll(ports.filter { it.isConnected }.map { it.inputId }.toSet())
        ports.filter(::isNewlyIdentified).forEach { port ->
            announcedNames[port.inputId] = port.deviceName
            onConnected(port)
        }
    }

    private fun isNewlyIdentified(port: PortInfo): Boolean {
        if (!port.isConnected) return false
        if (!announcedNames.containsKey(port.inputId)) return true
        return announcedNames[port.inputId] == null && port.deviceName != null
    }
}
