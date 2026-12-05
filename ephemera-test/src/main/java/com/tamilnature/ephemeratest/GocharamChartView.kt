package com.tamilnature.ephemeratest

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.SpannableString
import android.text.Spanned
import android.text.style.StyleSpan
import android.view.Gravity
import android.widget.GridLayout
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.min

/**
 * South Indian 4x4 Gocharam chart.
 * This view only renders supplied transit data; it does not calculate positions.
 */
class GocharamChartView(
    private val activity: Activity
) {
    private val rasiNames = arrayOf(
        "மேஷம்", "ரிஷபம்", "மிதுனம்", "கடகம்",
        "சிம்மம்", "கன்னி", "துலாம்", "விருச்சிகம்",
        "தனுசு", "மகரம்", "கும்பம்", "மீனம்"
    )

    private fun normalize(value: Double): Double =
        ((value % 360.0) + 360.0) % 360.0

    private fun signIndex(longitude: Double): Int =
        (normalize(longitude) / 30.0).toInt().coerceIn(0, 11)

    private fun degreeText(longitude: Double): String {
        val withinSign = normalize(longitude) % 30.0
        val degrees = withinSign.toInt()
        val minutes = ((withinSign - degrees) * 60.0).toInt()
        return "%02d.%02d".format(degrees, minutes)
    }

    private fun shortName(name: String): String = when (name) {
        "சூரியன்" -> "சூரி"
        "சந்திரன்" -> "சந்"
        "செவ்வாய்" -> "செவ்"
        "புதன்" -> "புத"
        "குரு" -> "குரு"
        "சுக்கிரன்" -> "சுக்"
        "சனி" -> "சனி"
        "ராகு" -> "ராகு"
        "கேது" -> "கேது"
        else -> name.take(3)
    }

    private fun makeCell(text: CharSequence, fill: Int): TextView =
        TextView(activity).apply {
            this.text = text
            gravity = Gravity.CENTER
            textSize = 10.5f
            maxLines = 20
            setPadding(4, 5, 4, 5)
            setTextColor(Color.rgb(120, 120, 105))
            background = GradientDrawable().apply {
                setColor(fill)
                setStroke(dp(1), Color.rgb(230, 126, 34))
                cornerRadius = 0f
            }
        }

    private fun dp(value: Int): Int =
        (value * activity.resources.displayMetrics.density).toInt()

    /**
     * @param result current transit result from GocharamEngine
     * @param tithiSunyaSigns Tamil rasi names marked as Tithi Sunya
     * @param mudakkuSign Tamil rasi name marked as Mudakku, if any
     * @param dateTimeText current local date/time to show in the chart center
     * @param placeText selected GPS/City label to show in the chart center
     */
    fun create(
        result: GocharamEngine.GocharamResult,
        tithiSunyaSigns: Set<String> = emptySet(),
        mudakkuSign: String? = null,
        dateTimeText: String,
        placeText: String
    ): GridLayout {
        val grid = GridLayout(activity).apply {
            rowCount = 4
            columnCount = 4
            setPadding(0, 0, 0, 0)
        }

        val ringCoordinates = arrayOf(
            intArrayOf(0, 1), intArrayOf(0, 2), intArrayOf(0, 3), intArrayOf(1, 3),
            intArrayOf(2, 3), intArrayOf(3, 3), intArrayOf(3, 2), intArrayOf(3, 1),
            intArrayOf(3, 0), intArrayOf(2, 0), intArrayOf(1, 0), intArrayOf(0, 0)
        )

        val positions = linkedMapOf<String, Double>()
        result.planets.forEach { positions[it.name] = it.siderealLongitude }

        val cells = Array(4) { Array(4) { "" } }
        for (sign in 0..11) {
            val (row, col) = ringCoordinates[sign]
            val content = StringBuilder()
            if (sign == result.lagna.signIndex) content.append("லக்னம் ★\n")

            val occupants = result.planets
                .filter { it.signIndex == sign }
                .sortedBy { it.degreeInSign }

            occupants.forEach { transit ->
                content.append(shortName(transit.name))
                    .append("-")
                    .append(degreeText(transit.siderealLongitude))
                    .append("°")
                if (transit.isRetrograde) content.append("(வா)")
                content.append("\n")
            }

            val signName = rasiNames[sign]
            if (signName in tithiSunyaSigns) {
                content.append("திதி சூன்யம் ⚠\n")
            }
            if (signName == mudakkuSign) {
                content.append("முடக்கு ⚠\n")
            }
            cells[row][col] = content.toString().trim()
        }

        for (row in 0..3) for (col in 0..3) {
            if (row in 1..2 && col in 1..2) continue

            val sign = ringCoordinates.indexOfFirst { it[0] == row && it[1] == col }
            val signName = rasiNames[sign]
            val isLagna = sign == result.lagna.signIndex
            val isSunya = signName in tithiSunyaSigns
            val isMudakku = signName == mudakkuSign

            val fill = when {
                isLagna && (isSunya || isMudakku) -> Color.rgb(190, 222, 246)
                isLagna -> Color.rgb(211, 234, 249)
                isSunya || isMudakku -> Color.rgb(255, 230, 153)
                else -> Color.rgb(255, 249, 196)
            }

            val raw = cells[row][col]
            val styled = SpannableString(raw)
            val pattern = Regex("""([^\n]+?)(?=-\d)""")
            pattern.findAll(raw).forEach { match ->
                styled.setSpan(
                    StyleSpan(Typeface.BOLD),
                    match.range.first,
                    match.range.last + 1,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }

            val cell = makeCell(styled, fill)
            cell.setOnClickListener {
                val detail = buildString {
                    append("ராசி: ").append(signName).append("\n")
                    if (isLagna) append("தற்போதைய லக்னம்\n")
                    if (isSunya) append("திதி சூன்யம் ⚠\n")
                    if (isMudakku) append("முடக்கு ⚠\n")
                    val occupants = result.planets.filter { it.signIndex == sign }
                    if (occupants.isEmpty()) append("கிரகங்கள் இல்லை")
                    occupants.forEach {
                        append(it.name).append(" – ")
                            .append(degreeText(it.siderealLongitude)).append("°")
                        if (it.isRetrograde) append(" – வக்ரம்")
                        append("\n")
                    }
                }
                android.app.AlertDialog.Builder(activity)
                    .setTitle("கோட்சாரம் – $signName")
                    .setMessage(detail.trim())
                    .setPositiveButton("சரி", null)
                    .show()
            }

            grid.addView(cell, GridLayout.LayoutParams().apply {
                rowSpec = GridLayout.spec(row, 1, 1f)
                columnSpec = GridLayout.spec(col, 1, 1f)
                width = 0
                height = dp(130)
                setMargins(0, 0, 0, 0)
            })
        }

        // Keep the same central information layout style as the existing app chart.
        val centerInfo = TextView(activity).apply {
            text = buildString {
                append("TAMIL NATURE\nகோட்சார கட்டம்\n\n")
                append("தேதி / நேரம்: ").append(dateTimeText).append("\n")
                append("இடம்: ").append(placeText).append("\n")
                append("லக்னம்: ").append(rasiNames[result.lagna.signIndex])
                    .append(" ").append(degreeText(result.lagna.siderealLongitude)).append("°")
            }
            gravity = Gravity.CENTER
            textSize = 13.5f
            setTextColor(Color.rgb(120, 120, 105))
            setPadding(8, 8, 8, 8)
            background = GradientDrawable().apply {
                setColor(Color.rgb(255, 249, 196))
                setStroke(dp(1), Color.rgb(230, 126, 34))
                cornerRadius = 0f
            }
        }

        grid.addView(centerInfo, GridLayout.LayoutParams().apply {
            rowSpec = GridLayout.spec(1, 2, 1f)
            columnSpec = GridLayout.spec(1, 2, 1f)
            width = 0
            height = dp(260)
            setMargins(0, 0, 0, 0)
        })

        return grid
    }
}
