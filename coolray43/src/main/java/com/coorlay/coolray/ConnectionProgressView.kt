package com.coorlay.coolray

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.coorlay.UiText.tr

/**
 * Full-screen connection progress and actionable errors. It covers the home screen and blocks taps behind it.
 */
internal class ConnectionProgressView(context: Context) : FrameLayout(context) {
    private fun dp(value: Int) = CoorlayStyle.dp(context, value)
    private val title = label(25f, strong = true).apply { gravity = Gravity.CENTER }
    private val counter = label(13f).apply { gravity = Gravity.CENTER }
    /** How the iPhone joins: Wi-Fi Direct or the head-unit hotspot (the driver asked to see it, 2026-10-12). */
    private val modeLine = label(15f).apply { setTextColor(CoorlayStyle.BLUE); gravity = Gravity.CENTER }
    private val segments = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
    private val spinner = BusySpinner(context)
    private val failedMark = label(22f, strong = true).apply { text = "✕"; setTextColor(DANGER) }
    private val stepName = label(17f, strong = true)
    private val stepRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
    private val detail = label(16f).apply { gravity = Gravity.CENTER; setLineSpacing(0f, 1.15f) }
    private val buttons = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
    private val card = LinearLayout(context)
    private data class StepIndicator(val marker: View, val left: View, val right: View, val label: TextView)
    private val indicators = mutableListOf<StepIndicator>()
    private var steps = emptyList<String>()
    private var current = -1
    private var failedStep = -1
    /** What the head unit's Back key does now: the card's first button. */
    private var backAction: (() -> Unit)? = null

    init {
        isClickable = true
        setBackgroundColor(0xff0b0e14.toInt())
        card.orientation = LinearLayout.VERTICAL
        card.gravity = Gravity.CENTER_HORIZONTAL
        card.setPadding(dp(20), dp(12), dp(20), dp(12))
        card.addView(ImageView(context).apply {
            setImageResource(R.mipmap.ic_carplay)
            contentDescription = "CarPlay"
        }, LinearLayout.LayoutParams(dp(48), dp(48)))
        card.addView(label(13f).apply { text = "CarPlay"; gravity = Gravity.CENTER },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        card.addView(title, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        card.addView(modeLine, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        stepRow.addView(spinner, LinearLayout.LayoutParams(dp(18), dp(18)).apply { rightMargin = dp(8) })
        stepRow.addView(failedMark, LinearLayout.LayoutParams(dp(22), -2).apply { rightMargin = dp(8) })
        stepRow.addView(stepName, LinearLayout.LayoutParams(-2, -2))
        card.addView(stepRow, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        card.addView(detail, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        card.addView(segments, LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(12) })
        card.addView(counter, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        card.addView(buttons, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        addView(card, LayoutParams(minOf(dp(820), resources.displayMetrics.widthPixels), -2, Gravity.CENTER))
        visibility = View.GONE
    }

    val showing get() = visibility == View.VISIBLE

    /** A new connection: every step still ahead, «Отмена» only. [mode] is the line under the title (none for USB). */
    fun start(heading: String, steps: List<String>, onCancel: () -> Unit, mode: String? = null) {
        this.steps = steps
        current = -1; failedStep = -1
        title.text = heading
        mode(mode)
        segments.visibility = View.VISIBLE; stepRow.visibility = View.VISIBLE
        segments.removeAllViews()
        indicators.clear()
        steps.indices.forEach { index ->
            val marker = View(context)
            val left = View(context).apply { if (index == 0) visibility = View.INVISIBLE }
            val right = View(context).apply { if (index == steps.lastIndex) visibility = View.INVISIBLE }
            val track = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                addView(left, LinearLayout.LayoutParams(0, dp(2), 1f))
                addView(marker, LinearLayout.LayoutParams(dp(14), dp(14)))
                addView(right, LinearLayout.LayoutParams(0, dp(2), 1f))
            }
            val stepLabel = label(13f, strong = true).apply {
                text = steps[index]
                gravity = Gravity.CENTER
                maxLines = 2
            }
            val item = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(track, LinearLayout.LayoutParams(-1, dp(14)))
                addView(stepLabel, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
            }
            indicators.add(StepIndicator(marker, left, right, stepLabel))
            segments.addView(item, LinearLayout.LayoutParams(0, -1, 1f))
        }
        show(0, tr("Подготовка…", "Preparing…"))
        setButtons(tr("Отмена", "Cancel") to onCancel)
        visibility = View.VISIBLE
    }

    /** The wireless mode of this attempt, e.g. «Режим: Wi-Fi Direct»; null hides the line. */
    fun mode(text: String?) {
        modeLine.text = text.orEmpty()
        modeLine.visibility = if (text.isNullOrEmpty()) View.GONE else View.VISIBLE
    }

    /** Step [index] runs now; the ones before it are done. Never goes back, so late status lines cannot undo progress. */
    fun step(index: Int, now: String) {
        if (!showing || failedStep >= 0 || index !in steps.indices) return
        if (index >= current) show(index, now) else detail.text = now
    }

    /** What happens within the current step (e.g. a quiet retry); the steps stay as they are. */
    fun note(now: String) { if (showing && failedStep < 0) detail.text = now }

    /** Only for problems the driver can act on: plain words, what to do, and the way on (the last button is the main one). */
    fun failed(message: String, vararg actions: Pair<String, () -> Unit>) {
        if (!showing) return
        title.text = tr("Не удалось подключиться", "Could not connect")
        failedStep = current.coerceAtLeast(0)
        paintSegments()
        spinner.visibility = View.GONE; failedMark.visibility = View.VISIBLE
        stepName.setTextColor(DANGER)
        detail.text = message
        setButtons(*actions)
    }

    /** A message without steps, e.g. «CarPlay отключён» after the picture went away; stays until a button is pressed. */
    fun message(heading: String, text: String, vararg actions: Pair<String, () -> Unit>) {
        steps = emptyList(); current = -1; failedStep = -1
        title.text = heading
        mode(null)
        counter.text = ""
        segments.visibility = View.GONE; stepRow.visibility = View.GONE
        spinner.visibility = View.GONE
        detail.text = text
        setButtons(*actions)
        visibility = View.VISIBLE
    }

    /** The head unit's Back key: the same as the card's first button. */
    fun back() { backAction?.invoke() }

    fun hide() { visibility = View.GONE }

    /** Back after a question asked over it (e.g. which phone), with the steps as they were. */
    fun show() { visibility = View.VISIBLE }

    private fun show(index: Int, now: String) {
        current = index
        counter.text = tr("Шаг ${index + 1} из ${steps.size}", "Step ${index + 1} of ${steps.size}")
        stepName.text = steps[index]
        stepName.setTextColor(CoorlayStyle.TEXT)
        spinner.visibility = View.VISIBLE; failedMark.visibility = View.GONE
        detail.text = now
        paintSegments()
    }

    private fun paintSegments() {
        indicators.forEachIndexed { index, indicator ->
            val color = when {
                index == failedStep -> DANGER
                index < current -> CoorlayStyle.TEXT
                index == current -> CoorlayStyle.BLUE
                else -> AHEAD
            }
            val upcoming = index > current && index != failedStep
            indicator.marker.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(if (upcoming) android.graphics.Color.TRANSPARENT else color)
                setStroke(dp(2), color)
            }
            indicator.left.setBackgroundColor(if (index <= current) CoorlayStyle.TEXT else AHEAD)
            indicator.right.setBackgroundColor(if (index < current) CoorlayStyle.TEXT else AHEAD)
            indicator.label.setTextColor(if (index > current) CoorlayStyle.MUTED else color)
            val state = when {
                index == failedStep -> tr("ошибка", "failed")
                index < current -> tr("завершено", "completed")
                index == current -> tr("в процессе", "in progress")
                else -> tr("ожидается", "upcoming")
            }
            indicator.label.contentDescription = "${steps[index]}, $state"
        }
    }

    private fun setButtons(vararg entries: Pair<String, () -> Unit>) {
        buttons.removeAllViews()
        backAction = entries.firstOrNull()?.second
        entries.forEachIndexed { index, (text, action) ->
            buttons.addView(Button(context).apply {
                this.text = text; textSize = 18f; isAllCaps = false; setSingleLine(true)
                setTextColor(CoorlayStyle.TEXT)
                background = CoorlayStyle.clickable(context, primary = index == entries.lastIndex && entries.size > 1)
                setPadding(dp(26), dp(8), dp(26), dp(8)); minimumHeight = dp(52)
                setOnClickListener { action() }
            }, LinearLayout.LayoutParams(-2, dp(54)).apply { leftMargin = dp(12) })
        }
    }

    private fun label(size: Float, strong: Boolean = false) = TextView(context).apply {
        textSize = size
        setTextColor(if (strong) CoorlayStyle.TEXT else CoorlayStyle.MUTED)
        if (strong) typeface = Typeface.create("sans-serif", Typeface.BOLD)
    }

    private companion object {
        const val DANGER = 0xffffaab6.toInt()
        const val AHEAD = 0xff465163.toInt()
    }
}

/** A turning arc in the coorlay blue: API 18 cannot tint the platform ProgressBar. */
internal class BusySpinner(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; color = CoorlayStyle.BLUE
    }
    private val bounds = RectF()

    override fun onDraw(canvas: Canvas) {
        paint.strokeWidth = width / 8f
        val inset = paint.strokeWidth / 2
        bounds.set(inset, inset, width - inset, height - inset)
        val angle = (SystemClock.uptimeMillis() % 1000L) * 360f / 1000f
        canvas.drawArc(bounds, angle, 270f, false, paint)
        // Only while it is on the screen: a hidden card must not keep the UI thread busy.
        if (isShown) postInvalidateOnAnimation()
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (isShown) invalidate()
    }
}
