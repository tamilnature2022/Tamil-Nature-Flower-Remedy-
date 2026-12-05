package com.tamilnature.ephemeratest

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Reference-style single Yoga row.
 * Yoga authority is the Yogi planet from the supplied NKV table.
 * Yogi and Avayogi detail rows are intentionally not displayed.
 */
object GocharamNkvYogaDisplay {

    fun create(
        context: Context,
        panchanga: GocharamPanchangaEngine.Result
    ): LinearLayout {
        val density = context.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()

        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = GradientDrawable().apply {
                setColor(Color.rgb(250, 224, 234))
                cornerRadius = dp(10).toFloat()
                setStroke(dp(1), Color.WHITE)
            }
        }

        val icon = TextView(context).apply {
            text = "♧"
            textSize = 19f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(137, 24, 82))
        }
        row.addView(icon, LinearLayout.LayoutParams(dp(38), -2))

        val label = TextView(context).apply {
            text = "யோகம்:"
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(137, 24, 82))
        }
        row.addView(label, LinearLayout.LayoutParams(dp(94), -2))

        val value = TextView(context).apply {
            text = panchanga.yoga
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.BLACK)
        }
        row.addView(value, LinearLayout.LayoutParams(0, -2, 1f))

        val separator = TextView(context).apply {
            text = "|"
            textSize = 16f
            setTextColor(Color.rgb(137, 24, 82))
            setPadding(dp(5), 0, dp(5), 0)
        }
        row.addView(separator)

        val lord = TextView(context).apply {
            text = "அதிபதி: ${panchanga.yogiPlanet}"
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(30, 35, 70))
        }
        row.addView(lord)

        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(3), dp(4), dp(3))
            addView(row, LinearLayout.LayoutParams(-1, -2))
        }
    }
}
