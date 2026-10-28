package dev.tommy.tvlauncher

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.ResolveInfo
import android.media.tv.TvContract

private const val TV_SETTINGS_PACKAGE = "com.android.tv.settings"
private const val PHILIPS_EUM_PACKAGE = "org.droidtv.eum"
private const val PROJECTIVY_INPUT_MARKER = ".guidedActions.activities.input."
private const val PORT_KEY_PREFIX = "port:"
private val HIDDEN_PACKAGES = setOf(TV_SETTINGS_PACKAGE, PHILIPS_EUM_PACKAGE)

class AppRepository(
    private val context: Context,
    private val customization: Customization,
    private val artRepository: ArtRepository,
) {
    private val packageManager = context.packageManager
    private val portRepository = PortRepository(context)

    fun loadContent(): HomeContent {
        val leanbackActivities = queryVisibleActivities(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val leanbackKeys = leanbackActivities.map(::keyOf).toSet()
        val leanbackPackages = leanbackActivities.map { it.activityInfo.packageName }.toSet()
        val phoneOnlyActivities = queryVisibleActivities(Intent.CATEGORY_LAUNCHER)
            .filterNot { it.activityInfo.packageName in leanbackPackages }
        val appTiles = (leanbackActivities + phoneOnlyActivities).map(::toAppTile)
        val homeCandidates = appTiles.filter { it.key in leanbackKeys } + loadPortTiles()
        val hiddenKeys = customization.hiddenKeys()
        return HomeContent(
            homeTiles = ordered(homeCandidates.filterNot { it.key in hiddenKeys }),
            appTiles = ordered(appTiles.filterNot { it.key in hiddenKeys }),
            hiddenTiles = (homeCandidates + appTiles).distinctBy { it.key }.filter { it.key in hiddenKeys },
        )
    }

    private fun keyOf(resolveInfo: ResolveInfo) = "${resolveInfo.activityInfo.packageName}/${resolveInfo.activityInfo.name}"

    private fun isHidden(resolveInfo: ResolveInfo): Boolean {
        val activityInfo = resolveInfo.activityInfo
        val isOwnApp = activityInfo.packageName == context.packageName
        val isProjectivyInput = activityInfo.name.contains(PROJECTIVY_INPUT_MARKER)
        return isOwnApp || isProjectivyInput || activityInfo.packageName in HIDDEN_PACKAGES
    }

    @Suppress("DEPRECATION")
    private fun queryVisibleActivities(category: String): List<ResolveInfo> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(category)
        return packageManager.queryIntentActivities(intent, 0).filterNot(::isHidden)
    }

    private fun ordered(tiles: List<Tile>): List<Tile> {
        val positions = customization.order().withIndex().associate { it.value to it.index }
        return tiles.sortedWith(
            compareBy<Tile> { positions[it.key] ?: Int.MAX_VALUE }
                .thenBy { it.kind.ordinal }
                .thenBy { it.label.lowercase() },
        )
    }

    private fun toAppTile(resolveInfo: ResolveInfo): Tile {
        val activityInfo = resolveInfo.activityInfo
        val key = keyOf(resolveInfo)
        val artId = customization.artFor(key) ?: artRepository.defaultArtIdFor(activityInfo.packageName)
        val image = artId?.let(artRepository::load) ?: activityInfo.loadBanner(packageManager)
        val tileImage = image ?: resolveInfo.loadIcon(packageManager)
        val launchIntent = Intent(Intent.ACTION_MAIN)
            .setClassName(activityInfo.packageName, activityInfo.name)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return Tile(
            key = key,
            kind = TileKind.APP,
            label = customization.labelFor(key) ?: resolveInfo.loadLabel(packageManager).toString(),
            launchIntent = launchIntent,
            tileImage = tileImage,
            hasBanner = image != null,
            glowColor = glowColorOf(tileImage),
            packageName = activityInfo.packageName,
            canUninstall = isUserInstalled(activityInfo.applicationInfo),
        )
    }

    private fun isUserInstalled(applicationInfo: ApplicationInfo): Boolean {
        val isSystem = applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0
        val isUpdatedSystem = applicationInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP != 0
        return !isSystem || isUpdatedSystem
    }

    private fun loadPortTiles() = portRepository.loadPorts().map(::toPortTile)

    private fun toPortTile(port: PortInfo): Tile {
        val key = PORT_KEY_PREFIX + port.inputId
        val label = customization.labelFor(key) ?: defaultPortLabel(port)
        val artId = customization.artFor(key) ?: artRepository.detectArtId(port.deviceName)
        val passthroughUri = TvContract.buildChannelUriForPassthroughInput(port.inputId)
        val tileImage = artId?.let(artRepository::load) ?: PortArtFactory.create(context, label)
        return Tile(
            key = key,
            kind = TileKind.PORT,
            label = label,
            launchIntent = Intent(Intent.ACTION_VIEW, passthroughUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            tileImage = tileImage,
            hasBanner = true,
            glowColor = glowColorOf(tileImage),
        )
    }

    private fun defaultPortLabel(port: PortInfo): String {
        val portLabel = context.getString(R.string.port_label, port.number)
        val deviceName = port.deviceName?.takeIf { port.isConnected && it.isNotBlank() } ?: return portLabel
        return context.getString(R.string.port_device_label, port.number, deviceName)
    }
}
