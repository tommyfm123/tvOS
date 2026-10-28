package dev.tommy.tvlauncher

import android.content.Intent
import android.animation.LayoutTransition
import android.graphics.Typeface
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import java.util.concurrent.Executor

private const val THUMB_FOCUS_SCALE = 1.06f
private const val THUMB_FOCUS_MS = 90L
private const val FULL_SCALE = 1f
private const val PANEL_FONT_FAMILY = "sans-serif-medium"
private const val WALLPAPER_TITLE_TAG = "wallpaper-title"
private const val LAYOUT_TRANSITION_MS = 160L
private val ROTATION_CHOICES = listOf(
    10 to R.string.rotation_10_minutes,
    DEFAULT_ROTATION_MINUTES to R.string.rotation_30_minutes,
    60 to R.string.rotation_1_hour,
)
const val CITY_ROW_TAG = "city-row"

interface SettingsActions {
    fun onWallpaperChanged()
    fun onEditCity()
    fun onWeatherChanged()
    fun onNavigationSoundsChanged()
    fun onStartIntent(intent: Intent)
    fun onUseAsScreensaver()
    fun onPreviewConsoleNotice()
    fun onShowHiddenItems()
}

class SettingsPanel(
    private val rows: LinearLayout,
    private val customization: Customization,
    private val wallpaperRepository: WallpaperRepository,
    private val actions: SettingsActions,
    private val decodeExecutor: Executor,
) : View.OnFocusChangeListener {
    private val context = rows.context
    private val resources = rows.resources
    private val thumbnails = mutableListOf<ImageView>()
    private val intervalChips = mutableListOf<TextView>()
    private val rowTransition = createRowTransition()
    private var intervalRow: View? = null

    init {
        build()
    }

    fun refresh(focusTag: String) {
        build()
        rows.findViewWithTag<View>(focusTag)?.requestFocus()
    }

    override fun onFocusChange(view: View, hasFocus: Boolean) {
        if (view !is ImageView) return
        val scale = if (hasFocus) THUMB_FOCUS_SCALE else FULL_SCALE
        view.animate().scaleX(scale).scaleY(scale).setDuration(THUMB_FOCUS_MS).setInterpolator(appleEaseOut).start()
    }

    private fun build() {
        rows.layoutTransition = null
        rows.removeAllViews()
        thumbnails.clear()
        intervalChips.clear()
        val selectedId = wallpaperRepository.resolveId(customization.wallpaperId())
        val options = wallpaperRepository.options()
        rows.addView(sectionTitle(wallpaperTitle(options, selectedId), WALLPAPER_TITLE_TAG))
        rows.addView(wallpaperStrip(options, selectedId))
        rows.addView(sectionTitle(context.getString(R.string.section_general)))
        rows.addView(switchRow(R.drawable.ic_row_palette, R.string.row_rotate, customization.rotationEnabled(), ::changeRotation))
        rows.addView(intervalRow().also { intervalRow = it })
        rows.addView(switchRow(R.drawable.ic_row_sound, R.string.row_navigation_sounds, customization.navigationSoundsEnabled(), ::changeNavigationSounds))
        rows.addView(switchRow(R.drawable.ic_row_console, R.string.row_console_notices, customization.consoleNoticesEnabled(), customization::setConsoleNoticesEnabled))
        rows.addView(actionRow(R.drawable.ic_row_play, R.string.row_preview_notice, null, actions::onPreviewConsoleNotice))
        rows.addView(switchRow(R.drawable.ic_weather_partly_day, R.string.row_weather, customization.weatherEnabled(), ::changeWeather))
        rows.addView(actionRow(R.drawable.ic_row_pin, R.string.row_city, cityValue(), actions::onEditCity, CITY_ROW_TAG))
        rows.addView(sectionTitle(context.getString(R.string.section_screensaver)))
        rows.addView(intentRow(R.drawable.ic_row_play, R.string.row_preview_saver, Intent(context, ScreensaverPreviewActivity::class.java)))
        rows.addView(actionRow(R.drawable.ic_settings, R.string.row_choose_saver, null, actions::onUseAsScreensaver))
        rows.addView(sectionTitle(context.getString(R.string.section_system)))
        rows.addView(intentRow(R.drawable.ic_card_network, R.string.shortcut_network, Intent(Settings.ACTION_WIFI_SETTINGS)))
        rows.addView(intentRow(R.drawable.ic_card_picture, R.string.shortcut_picture, Intent(Settings.ACTION_DISPLAY_SETTINGS)))
        rows.addView(intentRow(R.drawable.ic_card_startup, R.string.shortcut_startup, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)))
        rows.addView(actionRow(R.drawable.ic_card_hidden, R.string.shortcut_hidden, null, actions::onShowHiddenItems))
        rows.addView(intentRow(R.drawable.ic_card_settings, R.string.shortcut_all_settings, Intent(Settings.ACTION_SETTINGS)))
        rows.post { rows.layoutTransition = rowTransition }
    }

    private fun createRowTransition() = LayoutTransition().apply {
        setDuration(LAYOUT_TRANSITION_MS)
        setInterpolator(LayoutTransition.APPEARING, appleEaseOut)
        setInterpolator(LayoutTransition.DISAPPEARING, appleEaseOut)
        setInterpolator(LayoutTransition.CHANGING, appleEaseOut)
        setInterpolator(LayoutTransition.CHANGE_APPEARING, appleEaseOut)
        setInterpolator(LayoutTransition.CHANGE_DISAPPEARING, appleEaseOut)
        enableTransitionType(LayoutTransition.CHANGING)
    }

    private fun changeRotation(enabled: Boolean) {
        customization.setRotationEnabled(enabled)
        intervalRow?.visibility = if (enabled) View.VISIBLE else View.GONE
        refreshWallpaperHeading()
        actions.onWallpaperChanged()
    }

    private fun intervalRow(): View {
        val padding = resources.getDimensionPixelSize(R.dimen.menu_row_padding)
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = resources.getDimensionPixelSize(R.dimen.panel_row_height)
            setPadding(padding, 0, padding, 0)
            visibility = if (customization.rotationEnabled()) View.VISIBLE else View.GONE
        }
        row.addView(rowIcon(R.drawable.ic_row_clock, resources.getDimensionPixelSize(R.dimen.menu_icon_size)))
        row.addView(rowLabel(R.string.row_rotate_interval))
        ROTATION_CHOICES.forEach { (minutes, labelRes) -> row.addView(intervalChip(minutes, labelRes)) }
        return row
    }

    private fun intervalChip(minutes: Int, labelRes: Int) = TextView(context).apply {
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { marginStart = resources.getDimensionPixelSize(R.dimen.chip_gap) }
        setText(labelRes)
        setTextSize(TypedValue.COMPLEX_UNIT_PX, resources.getDimension(R.dimen.menu_title_text_size))
        setTextColor(context.getColorStateList(R.color.chip_text))
        typeface = Typeface.create(PANEL_FONT_FAMILY, Typeface.NORMAL)
        setPadding(
            resources.getDimensionPixelSize(R.dimen.chip_padding_horizontal),
            resources.getDimensionPixelSize(R.dimen.chip_padding_vertical),
            resources.getDimensionPixelSize(R.dimen.chip_padding_horizontal),
            resources.getDimensionPixelSize(R.dimen.chip_padding_vertical),
        )
        setBackgroundResource(R.drawable.chip_background)
        isFocusable = true
        isClickable = true
        isActivated = minutes == customization.rotationMinutes()
        tag = minutes
        setOnClickListener { selectInterval(minutes) }
        intervalChips.add(this)
    }

    private fun selectInterval(minutes: Int) {
        customization.setRotationMinutes(minutes)
        intervalChips.forEach { it.isActivated = it.tag == minutes }
        actions.onWallpaperChanged()
    }

    private fun refreshWallpaperHeading() {
        val options = wallpaperRepository.options()
        val selectedId = wallpaperRepository.resolveId(customization.wallpaperId())
        rows.findViewWithTag<TextView>(WALLPAPER_TITLE_TAG)?.text = wallpaperTitle(options, selectedId)
        thumbnails.forEach { it.isActivated = !customization.rotationEnabled() && it.tag == selectedId }
    }

    private fun changeNavigationSounds(enabled: Boolean) {
        customization.setNavigationSoundsEnabled(enabled)
        actions.onNavigationSoundsChanged()
    }

    private fun changeWeather(enabled: Boolean) {
        customization.setWeatherEnabled(enabled)
        actions.onWeatherChanged()
    }

    private fun intentRow(iconRes: Int, labelRes: Int, intent: Intent) =
        actionRow(iconRes, labelRes, null, onClick = { actions.onStartIntent(intent) })

    private fun cityValue() = customization.weatherCity().ifEmpty { context.getString(R.string.city_automatic) }

    private fun wallpaperTitle(options: List<WallpaperOption>, selectedId: String): String {
        val isRotating = customization.rotationEnabled()
        val label = if (isRotating) context.getString(R.string.rotation_automatic) else options.firstOrNull { it.id == selectedId }?.label.orEmpty()
        return context.getString(R.string.section_wallpaper, label)
    }

    private fun sectionTitle(text: String, tag: String? = null) = TextView(context).apply {
        this.text = text
        this.tag = tag
        setTextSize(TypedValue.COMPLEX_UNIT_PX, resources.getDimension(R.dimen.menu_title_text_size))
        setTextColor(context.getColor(R.color.text_secondary))
        typeface = Typeface.create(PANEL_FONT_FAMILY, Typeface.NORMAL)
        setPadding(
            resources.getDimensionPixelSize(R.dimen.menu_row_padding),
            resources.getDimensionPixelSize(R.dimen.panel_section_top),
            resources.getDimensionPixelSize(R.dimen.menu_row_padding),
            resources.getDimensionPixelSize(R.dimen.menu_title_padding_bottom),
        )
    }

    private fun wallpaperStrip(options: List<WallpaperOption>, selectedId: String): View {
        val strip = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        options.forEach { option -> strip.addView(thumbnail(option, option.id == selectedId)) }
        return HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            isHorizontalFadingEdgeEnabled = true
            setFadingEdgeLength(resources.getDimensionPixelSize(R.dimen.panel_fade_edge))
            overScrollMode = View.OVER_SCROLL_NEVER
            clipToPadding = false
            addView(strip)
        }
    }

    private fun thumbnail(option: WallpaperOption, isSelected: Boolean) = ImageView(context).apply {
        val margin = resources.getDimensionPixelSize(R.dimen.panel_thumb_margin)
        layoutParams = LinearLayout.LayoutParams(
            resources.getDimensionPixelSize(R.dimen.panel_thumb_width),
            resources.getDimensionPixelSize(R.dimen.panel_thumb_height),
        ).apply { setMargins(margin, margin, margin, margin) }
        scaleType = ImageView.ScaleType.CENTER_CROP
        decodeExecutor.execute { wallpaperRepository.loadThumb(option.id)?.let { bitmap -> post { setImageBitmap(bitmap) } } }
        setBackgroundResource(R.drawable.tile_background_banner)
        foreground = context.getDrawable(R.drawable.thumb_border)
        clipToOutline = true
        isActivated = isSelected
        isFocusable = true
        isClickable = true
        contentDescription = option.label
        tag = option.id
        onFocusChangeListener = this@SettingsPanel
        setOnClickListener { selectWallpaper(option) }
        thumbnails.add(this)
    }

    private fun selectWallpaper(option: WallpaperOption) {
        val wasRotating = customization.rotationEnabled()
        customization.setWallpaperId(option.id)
        customization.setRotationEnabled(false)
        actions.onWallpaperChanged()
        if (wasRotating) return refresh(option.id)
        thumbnails.forEach { it.isActivated = it.tag == option.id }
        rows.findViewWithTag<TextView>(WALLPAPER_TITLE_TAG)?.text = context.getString(R.string.section_wallpaper, option.label)
    }

    private fun switchRow(iconRes: Int, labelRes: Int, isChecked: Boolean, onChange: (Boolean) -> Unit, tag: String? = null): View {
        val toggle = Switch(context).apply {
            this.isChecked = isChecked
            isClickable = false
            isFocusable = false
            showText = false
            thumbDrawable = context.getDrawable(R.drawable.switch_thumb)
            trackDrawable = context.getDrawable(R.drawable.switch_track)
        }
        return createRow(iconRes, labelRes, toggle, tag) {
            toggle.toggle()
            onChange(toggle.isChecked)
        }
    }

    private fun actionRow(iconRes: Int, labelRes: Int, value: String?, onClick: () -> Unit, tag: String? = null): View {
        val valueView = value?.let { text ->
            TextView(context).apply {
                this.text = text
                setTextSize(TypedValue.COMPLEX_UNIT_PX, resources.getDimension(R.dimen.menu_text_size))
                setTextColor(context.getColor(R.color.text_secondary))
            }
        }
        return createRow(iconRes, labelRes, valueView, tag) { onClick() }
    }

    private fun createRow(iconRes: Int, labelRes: Int, trailing: View?, tag: String?, onClick: () -> Unit): View {
        val padding = resources.getDimensionPixelSize(R.dimen.menu_row_padding)
        val iconSize = resources.getDimensionPixelSize(R.dimen.menu_icon_size)
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = resources.getDimensionPixelSize(R.dimen.panel_row_height)
            setPadding(padding, 0, padding, 0)
            setBackgroundResource(R.drawable.panel_row_background)
            isFocusable = true
            isClickable = true
            this.tag = tag
            onFocusChangeListener = this@SettingsPanel
            setOnClickListener { onClick() }
        }
        row.addView(rowIcon(iconRes, iconSize))
        row.addView(rowLabel(labelRes))
        trailing?.let { row.addView(it) }
        return row
    }

    private fun rowIcon(iconRes: Int, size: Int) = ImageView(context).apply {
        layoutParams = LinearLayout.LayoutParams(size, size).apply { marginEnd = resources.getDimensionPixelSize(R.dimen.menu_icon_padding) }
        setImageResource(iconRes)
    }

    private fun rowLabel(labelRes: Int) = TextView(context).apply {
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        setText(labelRes)
        setTextSize(TypedValue.COMPLEX_UNIT_PX, resources.getDimension(R.dimen.menu_text_size))
        setTextColor(context.getColor(R.color.text_primary))
        typeface = Typeface.create(PANEL_FONT_FAMILY, Typeface.NORMAL)
        maxLines = 1
    }
}
