package com.tamilnature.ephemeratest

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Reference-style compact Panchanga card.
 * Every Panchanga item is displayed in exactly one horizontal row.
 */
object GocharamPanchangaDisplay {

    fun create(
        context: Context,
        panchanga: GocharamPanchangaEngine.Result,
        tithiName: String,
        paksha: String,
        tithiLord: String,
        calculationTimeMillis: Long
    ): LinearLayout {
        val density = context.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(6), dp(5), dp(6), dp(6))
            background = GradientDrawable().apply {
                setColor(Color.rgb(220, 244, 233))
                cornerRadius = dp(12).toFloat()
            }
        }

        fun makeText(
            value: String,
            size: Float,
            color: Int,
            bold: Boolean = false
        ) = TextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
            maxLines = 1
            isSingleLine = true
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.CENTER_VERTICAL
        }

        val heading = makeText(
            "கோட்சாரம் - பிரசன்னம்", 17f,
            Color.rgb(0, 75, 54), true
        ).apply { gravity = Gravity.CENTER }
        card.addView(heading, LinearLayout.LayoutParams(-1, dp(31)))

        val date = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
            .format(Date(calculationTimeMillis))
        val time = SimpleDateFormat("hh:mm:ss a", Locale.getDefault())
            .format(Date(calculationTimeMillis))

        val dateRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(7), dp(4), dp(7), dp(4))
            background = GradientDrawable().apply {
                setColor(Color.rgb(255, 243, 220))
                cornerRadius = dp(8).toFloat()
                setStroke(dp(1), Color.WHITE)
            }
        }
        dateRow.addView(
            makeText("▦ தேதி: $date", 11f, Color.rgb(90, 42, 20), true),
            LinearLayout.LayoutParams(0, dp(27), 1f)
        )
        dateRow.addView(
            makeText("நேரம்: $time", 11f, Color.rgb(90, 42, 20), true)
                .apply { gravity = Gravity.CENTER },
            LinearLayout.LayoutParams(0, dp(27), 1f)
        )
        card.addView(
            dateRow,
            LinearLayout.LayoutParams(-1, dp(35)).apply {
                bottomMargin = dp(3)
            }
        )

        fun addRow(
            icon: String,
            label: String,
            value: String,
            authority: String? = null,
            backgroundColor: Int,
            labelColor: Int
        ) {
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(6), dp(2), dp(5), dp(2))
                background = GradientDrawable().apply {
                    setColor(backgroundColor)
                    cornerRadius = dp(8).toFloat()
                    setStroke(dp(1), Color.WHITE)
                }
            }

            val labelView = makeText(
                "$icon $label", 10.5f, labelColor, true
            )
            row.addView(
                labelView,
                LinearLayout.LayoutParams(0, dp(31), 1.05f)
            )

            val valueView = makeText(
                value, 10.5f, Color.rgb(20, 25, 35), false
            )
            row.addView(
                valueView,
                LinearLayout.LayoutParams(0, dp(31), 1.0f)
            )

            if (!authority.isNullOrBlank()) {
                val divider = makeText("|", 10f, Color.DKGRAY)
                    .apply { gravity = Gravity.CENTER }
                row.addView(
                    divider,
                    LinearLayout.LayoutParams(dp(10), dp(31))
                )
                val authorityView = makeText(
                    "அதி: $authority", 10.5f,
                    Color.rgb(35, 45, 85), true
                ).apply { gravity = Gravity.CENTER }
                row.addView(
                    authorityView,
                    LinearLayout.LayoutParams(0, dp(31), 1.0f)
                )
            }

            card.addView(
                row,
                LinearLayout.LayoutParams(-1, dp(36)).apply {
                    bottomMargin = dp(3)
                }
            )
        }

        addRow(
            "▦", "கிழமை:", panchanga.weekday,
            backgroundColor = Color.rgb(205, 239, 250),
            labelColor = Color.rgb(20, 55, 130)
        )
        addRow(
            "☆", "நட்சத்திரம்:", panchanga.nakshatra,
            authority = panchanga.nakshatraLord,
            backgroundColor = Color.rgb(226, 218, 248),
            labelColor = Color.rgb(75, 35, 125)
        )
        addRow(
            "☾", "திதி:", tithiName,
            authority = tithiLord,
            backgroundColor = Color.rgb(255, 240, 205),
            labelColor = Color.rgb(125, 75, 0)
        )
        addRow(
            "♧", "யோகம்:", panchanga.yoga,
            authority = panchanga.yogiPlanet,
            backgroundColor = Color.rgb(250, 220, 232),
            labelColor = Color.rgb(135, 25, 80)
        )
        addRow(
            "⚙", "கரணம்:", panchanga.karana,
            authority = panchanga.karanaLord,
            backgroundColor = Color.rgb(205, 241, 226),
            labelColor = Color.rgb(0, 75, 50)
        )

        return card
    }
}
