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
import java.util.TimeZone

/**
 * Birth-time Panchanga panel for the natal D1 chart.
 * Uses the already-calculated Lahiri sidereal Sun and Moon longitudes.
 */
object BirthPanchangaDisplay {

    fun create(
        context: Context,
        planetPositions: Map<String, Double>,
        birthTimeMillis: Long
    ): LinearLayout {
        val sun = planetPositions["சூரியன்"]
            ?: throw IllegalArgumentException("ஜாதக சூரியன் நிலை கிடைக்கவில்லை")
        val moon = planetPositions["சந்திரன்"]
            ?: throw IllegalArgumentException("ஜாதக சந்திரன் நிலை கிடைக்கவில்லை")

        val engine = GocharamPanchangaEngine()
        val panchanga = engine.calculate(
            sunLongitude = sun,
            moonLongitude = moon,
            calculationTimeMillis = birthTimeMillis
        )

        val phase = ((moon - sun) % 360.0 + 360.0) % 360.0
        val tithiNumber = ((phase / 12.0).toInt() + 1).coerceIn(1, 30)
        val tithiInPaksha = if (tithiNumber > 15) tithiNumber - 15 else tithiNumber
        val tithiNames = listOf(
            "பிரதமை", "துவிதியை", "திருதியை", "சதுர்த்தி",
            "பஞ்சமி", "ஷஷ்டி", "சப்தமி", "அஷ்டமி",
            "நவமி", "தசமி", "ஏகாதசி", "துவாதசி",
            "திரயோதசி", "சதுர்த்தசி"
        )
        val tithiName = when (tithiNumber) {
            15 -> "பௌர்ணமி"
            30 -> "அமாவாசை"
            else -> tithiNames[(tithiInPaksha - 1).coerceIn(0, 13)]
        }
        val pakshaShort = if (tithiNumber <= 15) "வளர்" else "தேய்"

        // User-provided 16-entry tithi-lord reference.
        val tithiLord = when (tithiNumber) {
            15 -> "சனி"
            30 -> "ராகு"
            else -> listOf(
                "சூரியன்", "சந்திரன்", "செவ்வாய்", "புதன்",
                "குரு", "சுக்கிரன்", "சனி", "ராகு",
                "சூரியன்", "சந்திரன்", "செவ்வாய்", "புதன்",
                "குரு", "சுக்கிரன்"
            )[(tithiInPaksha - 1).coerceIn(0, 13)]
        }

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

        fun lineText(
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

        card.addView(
            lineText(
                "ஜாதகப் பஞ்சாங்கம்",
                15f,
                Color.rgb(0, 75, 54),
                true
            ).apply { gravity = Gravity.CENTER },
            LinearLayout.LayoutParams(-1, dp(27))
        )

        val indiaTimeZone = TimeZone.getTimeZone("Asia/Kolkata")
        val date = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).apply {
            timeZone = indiaTimeZone
        }.format(Date(birthTimeMillis))
        val time = SimpleDateFormat("hh:mm a", Locale.getDefault()).apply {
            timeZone = indiaTimeZone
        }.format(Date(birthTimeMillis))

        // Give the date more width so the complete DD-MM-YYYY remains visible.
        val dateRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(7), dp(3), dp(7), dp(3))
            background = GradientDrawable().apply {
                setColor(Color.rgb(255, 243, 220))
                cornerRadius = dp(8).toFloat()
            }
        }
        dateRow.addView(
            lineText("பிறந்த தேதி: $date", 9.5f, Color.rgb(90, 42, 20), true),
            LinearLayout.LayoutParams(0, dp(25), 1.55f)
        )
        dateRow.addView(
            lineText("நேரம்: $time", 9.5f, Color.rgb(90, 42, 20), true)
                .apply { gravity = Gravity.CENTER },
            LinearLayout.LayoutParams(0, dp(25), 0.85f)
        )
        card.addView(
            dateRow,
            LinearLayout.LayoutParams(-1, dp(31)).apply {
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
            row.addView(
                lineText("$icon $label", 10.5f, labelColor, true),
                LinearLayout.LayoutParams(0, dp(29), 1.05f)
            )
            row.addView(
                lineText(value, 10.5f, Color.rgb(20, 25, 35)),
                LinearLayout.LayoutParams(0, dp(29), 1.0f)
            )
            if (!authority.isNullOrBlank()) {
                row.addView(
                    lineText("|", 10f, Color.DKGRAY).apply {
                        gravity = Gravity.CENTER
                    },
                    LinearLayout.LayoutParams(dp(9), dp(29))
                )
                row.addView(
                    lineText("அதி: $authority", 10.5f, Color.rgb(35, 45, 85), true)
                        .apply { gravity = Gravity.CENTER },
                    LinearLayout.LayoutParams(0, dp(29), 1.0f)
                )
            }
            card.addView(
                row,
                LinearLayout.LayoutParams(-1, dp(34)).apply {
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
            "☾", "திதி:", "$tithiName($pakshaShort)",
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
