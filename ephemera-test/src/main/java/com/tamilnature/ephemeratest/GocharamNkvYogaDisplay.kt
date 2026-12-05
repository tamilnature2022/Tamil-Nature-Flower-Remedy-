package com.tamilnature.ephemeratest

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Colored NKV Yoga / Yogi / Avayogi display rows.
 * Add create(context, panchangaResult) to GocharamScreen's resultArea.
 */
object GocharamNkvYogaDisplay {

    fun create(
        context: Context,
        panchanga: GocharamPanchangaEngine.Result
    ): LinearLayout {
        val density = context.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(4), dp(4), dp(8))
        }

        fun addRow(
            icon: String,
            label: String,
            value: String,
            backgroundColor: Int,
            labelColor: Int
        ) {
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(10), dp(9), dp(10), dp(9))
                background = GradientDrawable().apply {
                    setColor(backgroundColor)
                    cornerRadius = dp(12).toFloat()
                    setStroke(dp(1), Color.WHITE)
                }
            }

            val iconView = TextView(context).apply {
                text = icon
                textSize = 18f
                gravity = Gravity.CENTER
                setTextColor(labelColor)
            }
            row.addView(iconView, LinearLayout.LayoutParams(dp(34), -2))

            val labelView = TextView(context).apply {
                text = label
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(labelColor)
            }
            row.addView(labelView, LinearLayout.LayoutParams(dp(112), -2))

            val valueView = TextView(context).apply {
                text = value
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.rgb(35, 35, 35))
                gravity = Gravity.CENTER_VERTICAL
            }
            row.addView(
                valueView,
                LinearLayout.LayoutParams(0, -2, 1f)
            )

            val params = LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(4)
            }
            container.addView(row, params)
        }

        addRow(
            "✦",
            "யோகம்:",
            panchanga.yoga,
            Color.rgb(255, 232, 238),
            Color.rgb(145, 25, 80)
        )
        addRow(
            "☆",
            "யோகி:",
            "${panchanga.yogiNakshatra} | ${panchanga.yogiPlanet}",
            Color.rgb(225, 239, 255),
            Color.rgb(20, 65, 135)
        )
        addRow(
            "⚠",
            "அவயோகி:",
            "${panchanga.avayogiNakshatra} | ${panchanga.avayogiPlanet}",
            Color.rgb(255, 235, 215),
            Color.rgb(160, 55, 20)
        )

        return container
    }
}
