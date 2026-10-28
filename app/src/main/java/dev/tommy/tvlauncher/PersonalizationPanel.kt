package dev.tommy.tvlauncher

import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

private const val PANEL_ANIMATION_MS = 260L
private const val PANEL_ENTER_SCALE = 0.94f
private const val THUMB_FOCUS_SCALE = 1.06f
private const val THUMB_FOCUS_MS = 160L
private const val VISIBLE_ALPHA = 1f
private const val HIDDEN_ALPHA = 0f
private const val FULL_SCALE = 1f
private const val PANEL_FONT_FAMILY = "sans-serif-medium"
private const val WALLPAPER_TITLE_TAG = "wallpaper-title"
const val CITY_ROW_TAG = "city-row"
private const val SOUNDS_ROW_TAG = "sounds-row"

interface PersonalizationActions {
    fun onWallpaperSelected(id: String)
    fun onEditCity()
    fun onPreviewScreensaver()
    fun onOpenScreensaverSettings()
    fun onPreviewConsoleNotice()
}

class PersonalizationPanel(
    private val overlay: View,
    private val card: GlassFrameLayout,
    private val rows: LinearLayout,
    private val scroll: ScrollView,
    private val blockedContent: ViewGroup,
    private val customization: Customization,
    private val wallpaperRepository: WallpaperRepository,
    private val actions: PersonalizationActions,
) : View.OnFocusChangeListener {
    var isShowing = false
        private set

    private val context = overlay.context
    private val resources = overlay.resources
    private var returnFocus: View? = null
    private val thumbnails = mutableListOf<ImageView>()

    init {
        card.cornerRadius = resources.getDimension(R.dimen.menu_corner)
    }

    fun show() {
        returnFocus = overlay.rootView.findFocus()
        isShowing = true
        build()
        blockedContent.descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
        overlay.alpha = HIDDEN_ALPHA
        card.scaleX = PANEL_ENTER_SCALE
        card.scaleY = PANEL_ENTER_SCALE
        overlay.visibility = View.VISIBLE
        overlay.animate().alpha(VISIBLE_ALPHA).setDuration(PANEL_ANIMATION_MS).setInterpolator(appleEaseOut).start()
        card.animate().scaleX(FULL_SCALE).scaleY(FULL_SCALE).setDuration(PANEL_ANIMATION_MS).setInterpolator(appleEaseOut).start()
        focusSelectedWallpaper()
        UiSounds.play(UiSound.OPEN)
    }

    fun hide() {
        isShowing = false
        blockedContent.descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
        overlay.animate().alpha(HIDDEN_ALPHA).setDuration(PANEL_ANIMATION_MS).setInterpolator(appleEaseOut)
            .withEndAction { overlay.visibility = View.GONE }.start()
        returnFocus?.takeIf { it.isAttachedToWindow }?.requestFocus()
        UiSounds.play(UiSound.BACK)
    }

    fun refresh(focusTag: String) {
        build()
        rows.findViewWithTag<View>(focusTag)?.requestFocus()
    }

    override fun onFocusChange(view: View, hasFocus: Boolean) {
        if (hasFocus) UiSounds.play(UiSound.FOCUS)
        if (view !is ImageView) return
        val scale = if (hasFocus) THUMB_FOCUS_SCALE else FULL_SCALE
        view.animate().scaleX(scale).scaleY(scale).setDuration(THUMB_FOCUS_MS).setInterpolator(appleEaseOut).start()
    }

    private fun build() {
        rows.removeAllViews()
        thumbnails.clear()
        val selectedId = wallpaperRepository.resolveId(customization.wallpaperId())
        val options = wallpaperRepository.options()
        rows.addView(sectionTitle(wallpaperTitle(options, selectedId), WALLPAPER_TITLE_TAG))
        rows.addView(wallpaperStrip(options, selectedId))
        rows.addView(sectionTitle(context.getString(R.string.section_general)))
        rows.addView(switchRow(R.drawable.ic_row_sound, R.string.row_sounds, customization.soundsEnabled(), ::changeSounds, SOUNDS_ROW_TAG))
        rows.addView(switchRow(R.drawable.ic_row_console, R.string.row_console_notices, customization.consoleNoticesEnabled(), customization::setConsoleNoticesEnabled))
        rows.addView(actionRow(R.drawable.ic_row_play, R.string.row_preview_notice, null, actions::onPreviewConsoleNotice))
        rows.addView(sectionTitle(context.getString(R.string.section_screensaver)))
        rows.addView(switchRow(R.drawable.ic_weather_partly_day, R.string.row_weather, customization.weatherEnabled(), customization::setWeatherEnabled))
        rows.addView(actionRow(R.drawable.ic_row_pin, R.string.row_city, cityValue(), actions::onEditCity, CITY_ROW_TAG))
        rows.addView(actionRow(R.drawable.ic_row_play, R.string.row_preview_saver, null, actions::onPreviewScreensaver))
        rows.addView(actionRow(R.drawable.ic_settings, R.string.row_choose_saver, null, actions::onOpenScreensaverSettings))
        scroll.scrollTo(0, 0)
    }

    private fun changeSounds(enabled: Boolean) {
        customization.setSoundsEnabled(enabled)
        UiSounds.isEnabled = enabled
    }

    private fun cityValue() = customization.weatherCity().ifEmpty { context.getString(R.string.city_automatic) }

    private fun wallpaperTitle(options: List<WallpaperOption>, selectedId: String): String {
        val label = options.firstOrNull { it.id == selectedId }?.label.orEmpty()
        return context.getString(R.string.section_wallpaper, label)
    }

    private fun focusSelectedWallpaper() {
        val target = thumbnails.firstOrNull { it.isActivated } ?: thumbnails.firstOrNull()
        target?.requestFocus()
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
        setImageBitmap(wallpaperRepository.loadThumb(option.id))
        setBackgroundResource(R.drawable.tile_background_banner)
        foreground = context.getDrawable(R.drawable.thumb_border)
        clipToOutline = true
        isActivated = isSelected
        isFocusable = true
        isClickable = true
        contentDescription = option.label
        tag = option.id
        onFocusChangeListener = this@PersonalizationPanel
        setOnClickListener { selectWallpaper(option) }
        thumbnails.add(this)
    }

    private fun selectWallpaper(option: WallpaperOption) {
        UiSounds.play(UiSound.SELECT)
        customization.setWallpaperId(option.id)
        thumbnails.forEach { it.isActivated = it.tag == option.id }
        rows.findViewWithTag<TextView>(WALLPAPER_TITLE_TAG)?.text = context.getString(R.string.section_wallpaper, option.label)
        actions.onWallpaperSelected(option.id)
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
            onFocusChangeListener = this@PersonalizationPanel
            setOnClickListener {
                UiSounds.play(UiSound.SELECT)
                onClick()
            }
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
