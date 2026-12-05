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
 * Reference-image style Panchanga card.
 * Keep calculation values supplied by GocharamPanchangaEngine and
 * GocharamAnalysisEngine; this class only renders them.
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
            setPadding(dp(5), dp(5), dp(5), dp(5))
            background = GradientDrawable().apply {
                setColor(Color.rgb(220, 244, 233))
                cornerRadius = dp(12).toFloat()
            }
        }

        val heading = TextView(context).apply {
            text = "கோட்சாரம் - பிரசன்னம்"
            textSize = 21f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(0, 75, 54))
            setPadding(dp(4), dp(3), dp(4), dp(7))
        }
        card.addView(heading)

        fun addRow(
            icon: String,
            label: String,
            value: String,
            rightLabel: String? = null,
            rightValue: String? = null,
            backgroundColor: Int,
            labelColor: Int
        ) {
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(9), dp(8), dp(9), dp(8))
                background = GradientDrawable().apply {
                    setColor(backgroundColor)
                    cornerRadius = dp(9).toFloat()
                    setStroke(dp(1), Color.WHITE)
                }
            }

            val left = TextView(context).apply {
                text = "$icon  $label"
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(labelColor)
            }
            row.addView(left, LinearLayout.LayoutParams(dp(132), -2))

            val mainValue = TextView(context).apply {
                text = value
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.BLACK)
            }
            row.addView(mainValue, LinearLayout.LayoutParams(0, -2, 1f))

            if (rightLabel != null && rightValue != null) {
                val divider = TextView(context).apply {
                    text = "|"
                    textSize = 15f
                    setTextColor(labelColor)
                    setPadding(dp(4), 0, dp(4), 0)
                }
                row.addView(divider)
                val right = TextView(context).apply {
                    text = "$rightLabel: $rightValue"
                    textSize = 14f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.rgb(30, 35, 70))
                }
                row.addView(right)
            }

            card.addView(row, LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(2)
            })
        }

        val date = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
            .format(Date(calculationTimeMillis))
        val time = SimpleDateFormat("hh:mm:ss a", Locale.getDefault())
            .format(Date(calculationTimeMillis))

        val dateRow = TextView(context).apply {
            text = "▦  தேதி: $date     |     நேரம்: $time"
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(90, 42, 20))
            setPadding(dp(8), dp(9), dp(8), dp(9))
            background = GradientDrawable().apply {
                setColor(Color.rgb(255, 243, 220))
                cornerRadius = dp(9).toFloat()
                setStroke(dp(1), Color.WHITE)
            }
        }
        card.addView(dateRow, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(3)
        })

        addRow("▦", "கிழமை:", panchanga.weekday,
            backgroundColor = Color.rgb(205, 239, 250),
            labelColor = Color.rgb(20, 55, 130))

        addRow("☆", "நட்சத்திரம்:", panchanga.nakshatra,
            "அதிபதி", panchanga.nakshatraLord,
            Color.rgb(226, 218, 248), Color.rgb(75, 35, 125))

        addRow("☾", "திதி:", "$tithiName ($paksha)",
            backgroundColor = Color.rgb(255, 240, 205),
            labelColor = Color.rgb(125, 75, 0))

        addRow("♧", "யோகம்:", panchanga.yoga,
            "அதிபதி", panchanga.yogiPlanet,
            Color.rgb(250, 220, 232), Color.rgb(135, 25, 80))

        addRow("⚙", "கரணம்:", panchanga.karana,
            "அதிபதி", panchanga.karanaLord,
            Color.rgb(205, 241, 226), Color.rgb(0, 75, 50))

        return card
    }
}
