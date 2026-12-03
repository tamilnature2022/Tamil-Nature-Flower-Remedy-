package com.tamilnature.ephemeratest

/**
 * D1–D60 Graha Drishti comparison layer.
 * Receives aspect targets from the app's existing aspect rules; does not redefine them.
 */
object VargaAspectAnalysisEngine {
    data class AspectRecord(
        val chartName: String,
        val planet: String,
        val sourceHouse: Int,
        val targetHouse: Int
    )

    fun buildReport(records: List<AspectRecord>): String {
        val sb = StringBuilder()
        sb.append("\n\n==============================================\n")
        sb.append("PHASE 39 — VARGA ASPECT ANALYSIS\n")
        sb.append("==============================================\n")
        if (records.isEmpty()) {
            sb.append("Aspect data கிடைக்கவில்லை.\n")
            return sb.toString()
        }

        sb.append("இந்த அறிக்கை MainActivity-யின் ஏற்கனவே உள்ள Graha Drishti விதிகளிலிருந்து பெறப்பட்ட தகவல்களை மட்டுமே ஒப்பிடுகிறது.\n")

        sb.append("\n1. வர்க்கம் வாரியான கிரக பார்வைகள்:\n")
        records.groupBy { it.chartName }.forEach { (chart, chartRecords) ->
            sb.append("\n$chart:\n")
            chartRecords.groupBy { it.planet }.toSortedMap().forEach { (planet, aspects) ->
                val targets = aspects.map { it.targetHouse }.distinct().sorted()
                sb.append("$planet: ${aspects.first().sourceHouse}-ம் பாவத்திலிருந்து ${targets.joinToString(", ")}-ம் பாவங்களைப் பார்க்கிறது\n")
            }
        }

        sb.append("\n2. பல வர்க்கங்களில் மீண்டும் வரும் பார்வை இலக்குகள்:\n")
        records.groupBy { it.planet }.toSortedMap().forEach { (planet, planetRecords) ->
            val recurring = planetRecords.groupBy { it.targetHouse }
                .filterValues { rows -> rows.map { it.chartName }.distinct().size >= 2 }
                .entries.sortedByDescending { it.value.map { row -> row.chartName }.distinct().size }
            if (recurring.isNotEmpty()) {
                sb.append("$planet: ")
                sb.append(recurring.joinToString("; ") { (house, rows) ->
                    "$house-ம் பாவம் (${rows.map { it.chartName }.distinct().size} வர்க்கங்களில்)"
                })
                sb.append("\n")
            }
        }

        sb.append("\n3. முக்கிய பாவங்களுக்கு வரும் பார்வைகள்:\n")
        val keyHouses = setOf(1, 5, 7, 9, 10)
        records.filter { it.targetHouse in keyHouses }
            .groupBy { it.chartName to it.targetHouse }
            .forEach { (key, rows) ->
                sb.append("${key.first} — ${key.second}-ம் பாவம்: ${rows.map { it.planet }.distinct().joinToString(", ")}\n")
            }

        sb.append("\n4. விளக்கக் குறிப்புகள்:\n")
        sb.append("• பார்வை இருப்பது மட்டும் நன்மை அல்லது தீமை எனப் பொருளல்ல; பார்வையிடும் கிரகம், பாவம், அதிபதி, dignity மற்றும் chart context ஆகியவை சேர்த்து வாசிக்கப்பட வேண்டும்.\n")
        sb.append("• ஒரே பாவம் பல வர்க்கங்களில் பார்வை பெறுவது ஒப்பீட்டுக்கான குறியீடு மட்டுமே; தனியாக பலன் உறுதி செய்யாது.\n")
        sb.append("• இந்த அறிக்கை பார்வை இலக்குகளைப் பட்டியலிடுகிறது; பார்வையின் வலிமை அல்லது சுப/பாப வகைப்பாட்டைத் தனியாக மதிப்பிடவில்லை.\n")
        sb.append("• D1 முதன்மைச் சட்டகமாகவும், ஒவ்வொரு வர்க்கமும் அதன் தனிப்பட்ட பொருளுக்கேற்பவும் வாசிக்கப்பட வேண்டும்.\n")
        return sb.toString()
    }
}
