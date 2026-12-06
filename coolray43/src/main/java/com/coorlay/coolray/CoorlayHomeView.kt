// SPDX-License-Identifier: AGPL-3.0-only
// Cockpit layout and palette adapted from DiPlay/DiAuto; see docs/OKAVANGO-DEVELOPMENT.md.
package com.coorlay.coolray

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.coorlay.UiText.tr

/** E01 cockpit home; the connection actions remain owned by the activity. */
class CoorlayHomeView(context: Context, private val actions: List<() -> Unit>) : FrameLayout(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val status: TextView
    private val headline: TextView
    private val detail: TextView
    private val connect: Button
    private var runningWireless: Boolean? = null

    init {
        require(actions.size == 4)
        setWillNotDraw(false)
        val root = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        addView(root, LayoutParams(-1, -1))

        val rail = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(DOCK)
            setPadding(dp(8), dp(18), dp(8), dp(18))
        }
        root.addView(rail, LinearLayout.LayoutParams(dp(82), -1))
        rail.addView(ImageView(context).apply {
            setImageResource(R.mipmap.ic_carplay)
            contentDescription = "CarPlay"
        }, LinearLayout.LayoutParams(dp(42), dp(42)))
        rail.addView(View(context), LinearLayout.LayoutParams(1, 0, 1f))
        rail.addView(railButton(tr("Настройки", "Settings"), R.drawable.ic_rail_settings, actions[2]),
            LinearLayout.LayoutParams(-1, dp(54)))
        rail.addView(railButton(tr("Выход", "Exit"), R.drawable.ic_rail_exit, actions[3]),
            LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(8) })

        val content = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(20), dp(16), dp(20), dp(16))
        }
        root.addView(content, LinearLayout.LayoutParams(0, -1, 1f))
        val hero = column().apply {
            background = surface(CARD)
            setPadding(dp(26), dp(20), dp(26), dp(20))
        }
        content.addView(hero, LinearLayout.LayoutParams(0, -1, 3f).apply { rightMargin = dp(16) })
        status = label("", 13f, ACCENT, true).apply {
            background = surface(ACCENT_SOFT, 6)
            setPadding(dp(10), dp(4), dp(10), dp(4))
        }
        hero.addView(status, LinearLayout.LayoutParams(-2, -2))
        headline = label("", 28f, TEXT, true)
        hero.addView(headline, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        detail = label("", 15f, MUTED)
        hero.addView(detail, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(5) })
        hero.addView(FrameLayout(context).apply {
            addView(ImageView(context).apply {
                setImageResource(R.mipmap.ic_carplay)
                contentDescription = "CarPlay"
                scaleType = ImageView.ScaleType.FIT_CENTER
            }, LayoutParams(dp(90), dp(90), Gravity.CENTER))
        }, LinearLayout.LayoutParams(-1, 0, 1f))
        connect = button("", true) { actions[if (runningWireless == true) 0 else 1]() }
        hero.addView(connect, LinearLayout.LayoutParams(-1, dp(54)))
        if (BuildConfig.WIRELESS_ENABLED) {
            hero.addView(button(tr("Беспроводное подключение", "Wireless connection"), false, actions[0]),
                LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(8) })
        }

        val side = column()
        content.addView(side, LinearLayout.LayoutParams(0, -1, 2f))
        side.addView(quickCard(tr("Настройки", "Settings"),
            tr("Подключение и интеграция автомобиля", "Connection and vehicle integration"), actions[2]),
            LinearLayout.LayoutParams(-1, 0, 1f).apply { bottomMargin = dp(12) })
        side.addView(quickCard(tr("Выход", "Exit"),
            tr("Закрыть приложение", "Close the application"), actions[3]),
            LinearLayout.LayoutParams(-1, 0, 1f))
        side.addView(label(tr("Версия ${BuildConfig.VERSION_NAME}", "Version ${BuildConfig.VERSION_NAME}"), 12f, MUTED),
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        carPlayRunning(null)
    }

    fun carPlayRunning(wireless: Boolean?) {
        runningWireless = wireless
        val live = wireless != null
        status.text = if (live) tr("ПОДКЛЮЧЕНО", "CONNECTED") else tr("НЕ ПОДКЛЮЧЕНО", "NOT CONNECTED")
        headline.text = if (live) tr("CarPlay подключён", "CarPlay connected") else "CarPlay"
        detail.text = if (live) tr("Сеанс работает", "Your session is active")
            else if (BuildConfig.WIRELESS_ENABLED) tr("Подключите iPhone по USB или без кабеля",
                "Connect your iPhone over USB or wirelessly")
            else tr("Подключите iPhone по USB", "Connect your iPhone by USB")
        connect.text = if (live) tr("Вернуться в CarPlay", "Back to CarPlay")
            else tr("Подключить по USB", "Connect via USB")
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(SCREEN)
        val wallpaper = CoorlayStyle.wallpaper(context)
        if (CoorlayWallpaper.showingCustom && wallpaper != null && width > 0 && height > 0) {
            val scale = maxOf(width.toFloat() / wallpaper.width, height.toFloat() / wallpaper.height)
            val w = wallpaper.width * scale
            val h = wallpaper.height * scale
            canvas.drawBitmap(wallpaper, null, RectF((width - w) / 2, (height - h) / 2,
                (width + w) / 2, (height + h) / 2), paint)
        }
    }

    private fun quickCard(title: String, description: String, action: () -> Unit) = column().apply {
        gravity = Gravity.CENTER_VERTICAL
        background = pressable(CARD)
        setPadding(dp(24), dp(16), dp(24), dp(16))
        isClickable = true
        isFocusable = true
        contentDescription = "$title. $description"
        addView(label(title, 23f, TEXT, true))
        addView(label(description, 15f, MUTED), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        setOnClickListener { action() }
    }

    private fun railButton(text: String, icon: Int, action: () -> Unit) = column().apply {
        gravity = Gravity.CENTER
        background = pressable(CARD_INNER)
        isClickable = true
        isFocusable = true
        contentDescription = text
        addView(ImageView(context).apply { setImageResource(icon) },
            LinearLayout.LayoutParams(dp(26), dp(26)))
        setOnClickListener { action() }
    }

    private fun button(text: String, primary: Boolean, action: () -> Unit) = Button(context).apply {
        this.text = text
        textSize = 16f
        isAllCaps = false
        setTextColor(if (primary) Color.BLACK else TEXT)
        background = pressable(if (primary) TEXT else CARD_INNER)
        setOnClickListener { action() }
    }

    private fun label(text: String, size: Float, color: Int, strong: Boolean = false) = TextView(context).apply {
        this.text = text
        textSize = size
        setTextColor(color)
        if (strong) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }

    private fun column() = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun surface(color: Int, radius: Int = 16) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }
    private fun pressable(color: Int) = StateListDrawable().apply {
        val pressed = if (color == TEXT) 0xffcbd5e1.toInt() else 0xff2a3444.toInt()
        addState(intArrayOf(android.R.attr.state_pressed), surface(pressed))
        addState(intArrayOf(android.R.attr.state_focused), surface(pressed))
        addState(intArrayOf(), surface(color))
    }

    private companion object {
        const val SCREEN = 0xff0b0e14.toInt()
        const val DOCK = 0xff11141c.toInt()
        const val CARD = 0xff141923.toInt()
        const val CARD_INNER = 0xff1a202c.toInt()
        const val TEXT = 0xfff8fafc.toInt()
        const val MUTED = 0xff94a3b8.toInt()
        const val ACCENT = 0xff35d566.toInt()
        const val ACCENT_SOFT = 0x2d35d566
    }
}
