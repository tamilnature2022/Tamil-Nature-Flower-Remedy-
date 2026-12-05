package com.tamilnature.ephemeratest

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Compact single-line Panchanga rows.
 * All values are supplied by the existing Panchanga/analysis engines.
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
            setPadding(dp(6), dp(5), dp(6), dp(6))
            background = GradientDrawable().apply {
                setColor(Color.rgb(220, 244, 233))
                cornerRadius = dp(12).toFloat()
            }
        }

        fun textView(
            textValue: String,
            size: Float,
            color: Int,
            bold: Boolean = false
        ) = TextView(context).apply {
            text = textValue
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
            maxLines = 1
            isSingleLine = true
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.CENTER_VERTICAL
        }

        val heading = textView(
            "கோட்சாரம் - பிரசன்னம்",
            17f,
            Color.rgb(0, 75, 54),
            true
        ).apply { gravity = Gravity.CENTER }
        card.addView(
            heading,
            LinearLayout.LayoutParams(-1, dp(31))
        )

        val date = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
            .format(Date(calculationTimeMillis))
        val time = SimpleDateFormat("hh:mm:ss a", Locale.getDefault())
            .format(Date(calculationTimeMillis))

        val dateRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(7), dp(5), dp(7), dp(5))
            background = GradientDrawable().apply {
                setColor(Color.rgb(255, 243, 220))
                cornerRadius = dp(8).toFloat()
                setStroke(dp(1), Color.WHITE)
            }
        }
        dateRow.addView(
            textView("▦ தேதி: $date", 11.5f, Color.rgb(90, 42, 20), true),
            LinearLayout.LayoutParams(0, dp(25), 1f)
        )
        dateRow.addView(
            textView("நேரம்: $time", 11.5f, Color.rgb(90, 42, 20), true).apply {
                gravity = Gravity.CENTER
            },
            LinearLayout.LayoutParams(0, dp(25), 1f)
        )
        card.addView(
            dateRow,
            LinearLayout.LayoutParams(-1, dp(37)).apply {
                bottomMargin = dp(3)
            }
        )

        fun addSingleLineRow(
            icon: String,
            label: String,
            value: String,
            authority: String? = null,
            bgColor: Int,
            labelColor: Int
        ) {
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(7), dp(3), dp(6), dp(3))
                background = GradientDrawable().apply {
                    setColor(bgColor)
                    cornerRadius = dp(8).toFloat()
                    setStroke(dp(1), Color.WHITE)
                }
            }

            val labelText = textView(
                "$icon $label",
                11.5f,
                labelColor,
                true
            )
            row.addView(
                labelText,
                LinearLayout.LayoutParams(0, dp(31), 0.95f)
            )

            val valueText = textView(
                value,
                11.5f,
                Color.rgb(20, 25, 35),
                true
            )
            row.addView(
                valueText,
                LinearLayout.LayoutParams(0, dp(31), 1.15f)
            )

            if (!authority.isNullOrBlank()) {
                val authorityText = textView(
                    "அதி: $authority",
                    10.5f,
                    Color.rgb(35, 45, 85),
                    true
                ).apply { gravity = Gravity.CENTER }
                row.addView(
                    authorityText,
                    LinearLayout.LayoutParams(0, dp(31), 0.95f)
                )
            }

            card.addView(
                row,
                LinearLayout.LayoutParams(-1, dp(37)).apply {
                    bottomMargin = dp(3)
                }
            )
        }

        addSingleLineRow(
            "▦", "கிழமை:", panchanga.weekday,
            bgColor = Color.rgb(205, 239, 250),
            labelColor = Color.rgb(20, 55, 130)
        )

        addSingleLineRow(
            "☆", "நட்சத்திரம்:", panchanga.nakshatra,
            authority = panchanga.nakshatraLord,
            bgColor = Color.rgb(226, 218, 248),
            labelColor = Color.rgb(75, 35, 125)
        )

        addSingleLineRow(
            "☾", "திதி:", "$tithiName ($paksha)",
            bgColor = Color.rgb(255, 240, 205),
            labelColor = Color.rgb(125, 75, 0)
        )

        addSingleLineRow(
            "♧", "யோகம்:", panchanga.yoga,
            authority = panchanga.yogiPlanet,
            bgColor = Color.rgb(250, 220, 232),
            labelColor = Color.rgb(135, 25, 80)
        )

        addSingleLineRow(
            "⚙", "கரணம்:", panchanga.karana,
            authority = panchanga.karanaLord,
            bgColor = Color.rgb(205, 241, 226),
            labelColor = Color.rgb(0, 75, 50)
        )

        return card
    }
}
