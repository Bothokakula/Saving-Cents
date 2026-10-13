package com.example.android.ui.reports

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import kotlin.math.max

/**
 * A simple horizontal "budget band" gauge that visualises how the user's spend
 * for a period sits relative to their minimum and maximum goals.
 *
 *  - A grey track represents the full scale (0 .. a little past the largest of
 *    max-goal / spend).
 *  - A translucent green band marks the healthy zone between min and max.
 *  - A solid fill grows from the left to the current spend and is coloured by
 *    status: amber when below min, green when inside the band, red when over max.
 *  - Thin markers indicate the exact min and max positions.
 *
 * Call [setValues] to update; the view re-draws itself.
 */
class GoalProgressView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    enum class Status { UNDER, WITHIN, OVER, UNSET }

    private var minValue = 0f
    private var maxValue = 0f
    private var spentValue = 0f
    private var status = Status.UNSET

    private val density = resources.displayMetrics.density

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E0E6E2")
    }
    private val bandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#332E7D57")
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val markerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1B2A24")
        strokeWidth = 2f * density
    }

    private val colorUnder = Color.parseColor("#F2B705")
    private val colorWithin = Color.parseColor("#2E7D57")
    private val colorOver = Color.parseColor("#C62828")

    fun setValues(minCents: Long, maxCents: Long, spentCents: Long) {
        minValue = minCents / 100f
        maxValue = maxCents / 100f
        spentValue = spentCents / 100f
        status = when {
            maxValue <= 0f -> Status.UNSET
            spentValue < minValue -> Status.UNDER
            spentValue > maxValue -> Status.OVER
            else -> Status.WITHIN
        }
        invalidate()
    }

    fun currentStatus(): Status = status

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val radius = height / 2f
        val track = RectF(0f, 0f, width.toFloat(), height.toFloat())
        canvas.drawRoundRect(track, radius, radius, trackPaint)

        if (status == Status.UNSET) return

        val scaleMax = max(max(maxValue, spentValue), 1f) * 1.1f

        // Healthy band between min and max.
        val bandLeft = (minValue / scaleMax) * width
        val bandRight = (maxValue / scaleMax) * width
        canvas.drawRect(bandLeft, 0f, bandRight, height.toFloat(), bandPaint)

        // Fill up to the current spend.
        fillPaint.color = when (status) {
            Status.UNDER -> colorUnder
            Status.OVER -> colorOver
            else -> colorWithin
        }
        val fillRight = (spentValue / scaleMax) * width
        val fill = RectF(0f, 0f, fillRight, height.toFloat())
        canvas.drawRoundRect(fill, radius, radius, fillPaint)

        // Min / max markers.
        canvas.drawLine(bandLeft, 0f, bandLeft, height.toFloat(), markerPaint)
        canvas.drawLine(bandRight, 0f, bandRight, height.toFloat(), markerPaint)
    }
}
