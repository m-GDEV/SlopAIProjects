package com.sleepfade.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import androidx.appcompat.view.ContextThemeWrapper
import com.google.android.material.color.MaterialColors

class VolumeHistogramView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    private var duration: Long = 0L
    private var elapsed: Long = 0L
    private var curveType: Int = FadeService.CURVE_LINEAR
    private var isDark = false

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        isDark = isDarkTheme(context)
        val base = if (isDark) 0xFF else 0x00
        val alpha = if (isDark) 0x20 else 0x12
        bgPaint.color = Color.argb(if (isDark) 20 else 8, base, base, base)
        gridPaint.color = Color.argb(if (isDark) 15 else 8, base, base, base)
        gridPaint.strokeWidth = 1f
        tickPaint.color = Color.argb(if (isDark) 80 else 40, 255 - base, 255 - base, 255 - base)
        tickPaint.strokeWidth = 2f
        labelPaint.color = Color.argb(if (isDark) 220 else 180, 255 - base, 255 - base, 255 - base)
        labelPaint.textSize = resources.displayMetrics.scaledDensity * 11f
        labelPaint.textAlign = Paint.Align.LEFT
    }

    private fun isDarkTheme(context: Context): Boolean {
        val c = context.applicationContext
        return when (c.resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK) {
            android.content.res.Configuration.UI_MODE_NIGHT_YES -> true
            else -> false
        }
    }

    fun setState(state: FadeState) {
        duration = state.duration
        elapsed = state.elapsed
        curveType = state.curveType
        postInvalidate()
    }

    fun reset() {
        duration = 0L
        elapsed = 0L
        postInvalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val gap = 2f
        val leftMargin = labelPaint.measureText("100%") + 14f
        val bottomMargin = labelPaint.textSize + 8f
        val topMargin = 4f
        val chartW = width.toFloat() - leftMargin
        val chartH = height.toFloat() - bottomMargin - topMargin

        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        if (duration <= 0L || elapsed <= 0L) {
            canvas.drawText("Start a fade to see volume graph",
                leftMargin, height / 2f, labelPaint)
            return
        }

        val progress = (elapsed.toDouble() / duration).coerceAtMost(1.0)
        val barCount = ((chartW / (gap * 3)).toInt()).coerceIn(10, 200)
        val barWidth = (chartW - gap * (barCount - 1)) / barCount

        // Y-axis
        val yLabels = intArrayOf(0, 25, 50, 75, 100)
        for (pct in yLabels) {
            val y = topMargin + chartH * (1f - pct / 100f)
            canvas.drawLine(leftMargin, y, width.toFloat(), y, gridPaint)
            tickPaint.color = Color.argb(if (isDark) 100 else 50, 0, 0, 0)
            canvas.drawLine(leftMargin - 6f, y, leftMargin, y, tickPaint)
            canvas.drawText("$pct%", 2f, y + labelPaint.textSize / 3f, labelPaint)
        }

        // X-axis
        canvas.drawText("0:00", leftMargin, height.toFloat() - 2f, labelPaint)
        val totalText = formatTime(duration)
        val totalW = labelPaint.measureText(totalText)
        canvas.drawText(totalText, width.toFloat() - totalW, height.toFloat() - 2f, labelPaint)
        val elapsedText = formatTime(elapsed)
        val elapsedW = labelPaint.measureText(elapsedText)
        val elapsedX = (leftMargin + chartW * progress.toFloat() - elapsedW / 2f)
            .coerceIn(leftMargin, width.toFloat() - elapsedW)
        canvas.drawText(elapsedText, elapsedX, height.toFloat() - 2f, labelPaint)

        // Bars
        for (i in 0 until barCount) {
            val barProgress = (i.toFloat() / barCount) * progress.toFloat()
            val volumePct = FadeService.calculatePercent(
                barProgress.toDouble().coerceAtMost(1.0), curveType
            )
            val barHeight = (volumePct / 100f) * chartH

            val fraction = volumePct / 100f
            val red = ((1f - fraction) * 255).toInt()
            val green = (fraction * 255).toInt()
            barPaint.color = Color.rgb(red, green.coerceIn(0, 255), 0)

            val left = leftMargin + i * (barWidth + gap)
            val top = topMargin + chartH - barHeight
            canvas.drawRect(left, top, left + barWidth, topMargin + chartH, barPaint)
        }
    }

    private fun formatTime(millis: Long): String {
        val totalSeconds = millis / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return "%d:%02d".format(minutes, seconds)
    }
}
