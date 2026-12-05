package com.tamilnature.ephemeratest

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Compact, readable Panchanga card.
 * Calculation values are supplied by the existing engines.
 */
object GocharamPanchangaDisplay {

    fun create(
        context: Context,
        panchanga: GocharamPanchangaEngine.Result,
        tithiName: String,
        paksha: String,
        calculationTimeMillis: Long
    ): LinearLayout {
        val density = context.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(7), dp(6), dp(7), dp(7))
            background = GradientDrawable().apply {
                setColor(Color.rgb(220, 244, 233))
                cornerRadius = dp(13).toFloat()
            }
        }

        val heading = TextView(context).apply {
            text = "கோட்சாரம் - பிரசன்னம்"
            textSize = 19f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(0, 75, 54))
            setPadding(dp(4), dp(3), dp(4), dp(7))
        }
        card.addView(heading, LinearLayout.LayoutParams(-1, -2))

        fun makeText(
            value: String,
            size: Float,
            color: Int,
            bold: Boolean = true
        ) = TextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = true
        }

        fun addRow(
            icon: String,
            label: String,
            value: String,
            backgroundColor: Int,
            labelColor: Int,
            authority: String? = null
        ) {
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(11), dp(7), dp(11), dp(7))
                background = GradientDrawable().apply {
                    setColor(backgroundColor)
                    cornerRadius = dp(9).toFloat()
                    setStroke(dp(1), Color.WHITE)
                }
            }

            val labelView = makeText(
                "$icon  $label",
                13f,
                labelColor
            )
            row.addView(labelView, LinearLayout.LayoutParams(-1, -2))

            val valueView = makeText(
                value,
                14f,
                Color.rgb(20, 25, 35)
            ).apply {
                setPadding(dp(25), dp(2), 0, 0)
                gravity = Gravity.START
            }
            row.addView(valueView, LinearLayout.LayoutParams(-1, -2))

            if (!authority.isNullOrBlank()) {
                val authorityView = makeText(
                    "அதிபதி: $authority",
                    13f,
                    Color.rgb(35, 45, 85)
                ).apply {
                    setPadding(dp(25), dp(1), 0, 0)
                }
                row.addView(authorityView, LinearLayout.LayoutParams(-1, -2))
            }

            card.addView(
                row,
                LinearLayout.LayoutParams(-1, -2).apply {
                    bottomMargin = dp(3)
                }
            )
        }

        val date = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
            .format(Date(calculationTimeMillis))
        val time = SimpleDateFormat("hh:mm:ss a", Locale.getDefault())
            .format(Date(calculationTimeMillis))

        val dateRow = TextView(context).apply {
            text = "▦  தேதி: $date     |     நேரம்: $time"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(90, 42, 20))
            setPadding(dp(7), dp(9), dp(7), dp(9))
            background = GradientDrawable().apply {
                setColor(Color.rgb(255, 243, 220))
                cornerRadius = dp(9).toFloat()
                setStroke(dp(1), Color.WHITE)
            }
        }
        card.addView(
            dateRow,
            LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(3)
            }
        )

        addRow(
            "▦", "கிழமை:", panchanga.weekday,
            Color.rgb(205, 239, 250),
            Color.rgb(20, 55, 130)
        )

        addRow(
            "☆", "நட்சத்திரம்:", panchanga.nakshatra,
            Color.rgb(226, 218, 248),
            Color.rgb(75, 35, 125),
            panchanga.nakshatraLord
        )

        addRow(
            "☾", "திதி:", "$tithiName ($paksha)",
            Color.rgb(255, 240, 205),
            Color.rgb(125, 75, 0)
        )

        addRow(
            "♧", "யோகம்:", panchanga.yoga,
            Color.rgb(250, 220, 232),
            Color.rgb(135, 25, 80),
            panchanga.yogiPlanet
        )

        addRow(
            "⚙", "கரணம்:", panchanga.karana,
            Color.rgb(205, 241, 226),
            Color.rgb(0, 75, 50),
            panchanga.karanaLord
        )

        return card
    }
}
