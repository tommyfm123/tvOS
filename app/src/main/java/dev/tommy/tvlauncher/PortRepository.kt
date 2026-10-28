package dev.tommy.tvlauncher

import android.content.Context
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager

data class PortInfo(
    val inputId: String,
    val number: Int,
    val deviceName: String?,
    val isConnected: Boolean,
)

class PortRepository(private val context: Context) {
    fun loadPorts(): List<PortInfo> {
        val inputManager = context.getSystemService(TvInputManager::class.java) ?: return emptyList()
        val hdmiInputs = inputManager.tvInputList.filter { it.type == TvInputInfo.TYPE_HDMI }
        val deviceNameByPort = hdmiInputs
            .mapNotNull { info -> info.parentId?.let { portId -> portId to info.loadLabel(context).toString() } }
            .toMap()
        return hdmiInputs
            .filter { it.isPassthroughInput && it.parentId == null }
            .sortedBy { it.id }
            .mapIndexed { index, info ->
                PortInfo(
                    inputId = info.id,
                    number = index + 1,
                    deviceName = deviceNameByPort[info.id],
                    isConnected = inputManager.getInputState(info.id) != TvInputManager.INPUT_STATE_DISCONNECTED,
                )
            }
    }
}
