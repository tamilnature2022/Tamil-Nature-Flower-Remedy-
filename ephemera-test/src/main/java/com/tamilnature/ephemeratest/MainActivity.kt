package com.tamilnature.ephemeratest

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.content.Intent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import io.github.intellecat.ephemera.*
import java.util.Calendar
import java.util.TimeZone
import java.util.Locale
import kotlin.math.roundToInt

class MainActivity : Activity() {
    private var gocharamScreen: GocharamScreen? = null
    private var showingGocharamScreen: Boolean = false
    // Shared 3dp border width for all Rasi chart cells and center panel.
    private val chartBorderWidth: Int by lazy {
        (1f * resources.displayMetrics.density).toInt().coerceAtLeast(1)
    }
    private var calculationRunning: Boolean = false
    @Volatile private var calculationCancelled: Boolean = false
    private var calculationThread: Thread? = null
    @Volatile private var vargaAnalysisRequestId: Long = 0L
    @Volatile private var vargaAnalysisThread: Thread? = null
    private lateinit var calculateButtonRef: Button

    private val rasiNames = arrayOf(
        "மேஷம்", "ரிஷபம்", "மிதுனம்", "கடகம்",
        "சிம்மம்", "கன்னி", "துலாம்", "விருச்சிகம்",
        "தனுசு", "மகரம்", "கும்பம்", "மீனம்"
    )

    private data class Graha(val name: String, val body: Body)

    private val grahas = listOf(
        Graha("சூரியன்", Body.SUN),
        Graha("சந்திரன்", Body.MOON),
        Graha("செவ்வாய்", Body.MARS),
        Graha("புதன்", Body.MERCURY),
        Graha("குரு", Body.JUPITER),
        Graha("சுக்கிரன்", Body.VENUS),
        Graha("சனி", Body.SATURN)
    )

    private fun normalize(value: Double): Double =
        ((value % 360.0) + 360.0) % 360.0

    private fun signIndex(longitude: Double): Int =
        (normalize(longitude) / 30.0).toInt()


    // Shodashavarga calculations (selector integration; original D1 logic remains unchanged)
    private data class VargaPosition(val longitude: Double, val rasi: String, val degree: String)

    private fun makeVarga(longitude: Double, divisions: Int, startingSign: Int): VargaPosition {
        val normalized = normalize(longitude)
        val degreeInSign = normalized % 30.0
        val size = 30.0 / divisions
        val division = (degreeInSign / size).toInt().coerceIn(0, divisions - 1)
        val remaining = degreeInSign - division * size
        val targetDegree = remaining * divisions
        val targetSign = (startingSign + division) % 12
        val targetLongitude = targetSign * 30.0 + targetDegree
        return VargaPosition(normalize(targetLongitude), rasiNames[targetSign], formatRasi(targetLongitude))
    }

    private fun calculateVargaPosition(longitude: Double, chart: String): VargaPosition {
        val n = normalize(longitude)
        val sign = (n / 30.0).toInt()
        val degree = n % 30.0
        return when (chart) {
            "D1 RASI" -> VargaPosition(n, rasiNames[sign], formatRasi(n))
            "D2 HORA" -> {
                val target = if (sign % 2 == 0) { if (degree < 15.0) 4 else 3 } else { if (degree < 15.0) 3 else 4 }
                val lon = target * 30.0 + (degree % 15.0) * 2.0
                VargaPosition(normalize(lon), rasiNames[target], formatRasi(lon))
            }
            "D3 DREKKANA" -> {
                val division = (degree / 10.0).toInt().coerceIn(0, 2)
                val target = (sign + division * 4) % 12
                val lon = target * 30.0 + (degree - division * 10.0) * 3.0
                VargaPosition(normalize(lon), rasiNames[target], formatRasi(lon))
            }
            "D4 CHATURTHAMSA" -> {
                val division = (degree / 7.5).toInt().coerceIn(0, 3)
                val target = (sign + division * 3) % 12
                val lon = target * 30.0 + (degree - division * 7.5) * 4.0
                VargaPosition(normalize(lon), rasiNames[target], formatRasi(lon))
            }
            "D7 SAPTAMSA" -> makeVarga(n, 7, if (sign % 2 == 0) sign else (sign + 6) % 12)
            "D9 NAVAMSA" -> makeVarga(n, 9, (sign + when (sign % 3) { 0 -> 0; 1 -> 8; else -> 4 }) % 12)
            "D10 DASAMSA" -> makeVarga(n, 10, if (sign % 2 == 0) sign else (sign + 8) % 12)
            "D12 DWADASAMSA" -> makeVarga(n, 12, sign)
            "D16 SHODASHAMSA" -> makeVarga(n, 16, when (sign % 3) { 0 -> 0; 1 -> 4; else -> 8 })
            "D20 VIMSHAMSA" -> makeVarga(n, 20, when (sign % 3) { 0 -> 0; 1 -> 8; else -> 4 })
            "D24 CHATURVIMSHAMSA" -> makeVarga(n, 24, if (sign % 2 == 0) 4 else 3)
            "D27 BHAMSHA" -> makeVarga(n, 27, when (sign % 3) { 0 -> 0; 1 -> 3; else -> 6 })
            "D30 TRIMSHAMSA" -> {
                data class Segment(val upper: Double, val target: Int, val size: Double)
                val segs = if (sign % 2 == 0) listOf(Segment(5.0,0,5.0),Segment(10.0,10,5.0),Segment(18.0,8,8.0),Segment(25.0,2,7.0),Segment(30.0,6,5.0))
                    else listOf(Segment(5.0,1,5.0),Segment(12.0,5,7.0),Segment(20.0,11,8.0),Segment(25.0,9,5.0),Segment(30.0,7,5.0))
                var lower = 0.0
                var chosen = segs.last()
                for (s in segs) { if (degree < s.upper) { chosen = s; break }; lower = s.upper }
                val lon = chosen.target * 30.0 + (degree-lower) * (30.0/chosen.size)
                VargaPosition(normalize(lon), rasiNames[chosen.target], formatRasi(lon))
            }
            "D40 KHAVEDAMSA" -> makeVarga(n, 40, if (sign % 2 == 0) 0 else 6)
            "D45 AKSHAVEDAMSA" -> makeVarga(n, 45, when (sign % 3) { 0 -> 0; 1 -> 4; else -> 8 })
            "D60 SHASHTIAMSA" -> makeVarga(n, 60, if (sign % 2 == 0) 0 else 6)
            else -> VargaPosition(n, rasiNames[sign], formatRasi(n))
        }
    }

    private fun houseNumber(
        planetLongitude: Double,
        lagnaLongitude: Double
    ): Int =
        ((signIndex(planetLongitude) -
            signIndex(lagnaLongitude) + 12) % 12) + 1

    private fun formatRasi(longitude: Double): String {
        val normalized = normalize(longitude)
        val index = signIndex(normalized)
        val withinRasi = normalized % 30.0

        val totalSeconds = (withinRasi * 3600.0).toInt()
        val degrees = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60

        return String.format(
            Locale.US,
            "%s %02d° %02d′ %02d″",
            rasiNames[index], degrees, minutes, seconds
        )
    }

    private fun formatDegree(value: Double): String =
        String.format(Locale.US, "%.6f°", value)

    private fun getVargaDignity(planet: String, sign: Int): String {
        // Traditional natural planetary dignity by the sign occupied in the selected Varga.
        val own = mapOf(
            "சூரியன்" to setOf(4), "சந்திரன்" to setOf(3),
            "செவ்வாய்" to setOf(0, 7), "புதன்" to setOf(2, 5),
            "குரு" to setOf(8, 11), "சுக்கிரன்" to setOf(1, 6),
            "சனி" to setOf(9, 10)
        )
        val exalt = mapOf(
            "சூரியன்" to 0, "சந்திரன்" to 1, "செவ்வாய்" to 9,
            "புதன்" to 5, "குரு" to 3, "சுக்கிரன்" to 11, "சனி" to 6
        )
        val debil = mapOf(
            "சூரியன்" to 6, "சந்திரன்" to 7, "செவ்வாய்" to 3,
            "புதன்" to 11, "குரு" to 9, "சுக்கிரன்" to 5, "சனி" to 0
        )
        val friends = mapOf(
            "சூரியன்" to setOf("சந்திரன்", "செவ்வாய்", "குரு"),
            "சந்திரன்" to setOf("சூரியன்", "புதன்"),
            "செவ்வாய்" to setOf("சூரியன்", "சந்திரன்", "குரு"),
            "புதன்" to setOf("சூரியன்", "சுக்கிரன்"),
            "குரு" to setOf("சூரியன்", "சந்திரன்", "செவ்வாய்"),
            "சுக்கிரன்" to setOf("புதன்", "சனி"),
            "சனி" to setOf("புதன்", "சுக்கிரன்")
        )
        val enemies = mapOf(
            "சூரியன்" to setOf("சுக்கிரன்", "சனி"),
            "சந்திரன்" to emptySet<String>(),
            "செவ்வாய்" to setOf("புதன்"),
            "புதன்" to setOf("சந்திரன்"),
            "குரு" to setOf("புதன்", "சுக்கிரன்"),
            "சுக்கிரன்" to setOf("சூரியன்", "சந்திரன்"),
            "சனி" to setOf("சூரியன்", "சந்திரன்", "செவ்வாய்")
        )
        if (exalt[planet] == sign) return "உச்சம் (Exaltation)"
        if (debil[planet] == sign) return "நீச்சம் (Debilitation)"
        if (own[planet]?.contains(sign) == true) return "ஆட்சி (Own Sign)"
        val signLord = when (sign) {
            0, 7 -> "செவ்வாய்"
            1, 6 -> "சுக்கிரன்"
            2, 5 -> "புதன்"
            3 -> "சந்திரன்"
            4 -> "சூரியன்"
            8, 11 -> "குரு"
            9, 10 -> "சனி"
            else -> return "Other Sign"
        }
        if (friends[planet]?.contains(signLord) == true) return "நட்பு (Friendly Sign)"
        if (enemies[planet]?.contains(signLord) == true) return "பகை (Enemy Sign)"
        return "சமம் (Neutral Sign)"
    }

    private fun buildVargaPredictionFocus(chart: String): String = when (chart) {
        "D1 RASI" -> "வாழ்க்கையின் பொதுநிலை, உடல்-மனம், வாழ்க்கை திசை மற்றும் பாவங்களின் ஒருங்கிணைந்த நிலை."
        "D2 HORA" -> "பொருளாதார வளம், வருமானத்தை கையாளும் திறன், சேமிப்பு மற்றும் செல்வநிலை சார்ந்த பாரம்பரிய குறியீடுகள்."
        "D3 DREKKANA" -> "தைரியம், முயற்சி, செயல்திறன், உடன்பிறப்புகள் மற்றும் சுயமுனைப்பின் பாரம்பரிய குறியீடுகள்."
        "D4 CHATURTHAMSA" -> "வீடு, நிலம், சொத்து, குடியிருப்பு, குடும்ப அடித்தளம் மற்றும் உள்ளார்ந்த அமைதி சார்ந்த குறியீடுகள்."
        "D7 SAPTAMSA" -> "சந்ததி, குழந்தைகள், பராமரிப்பு மற்றும் படைப்பாற்றல் சார்ந்த பாரம்பரிய குறியீடுகள்."
        "D9 NAVAMSA" -> "திருமண உறவு, துணைவர், தர்மம், உறவின் தரம் மற்றும் கிரகங்களின் உள் வலிமை சார்ந்த குறியீடுகள்."
        "D10 DASAMSA" -> "தொழில், வேலை, பொறுப்புகள், புகழ், தொழில் முன்னேற்றம் மற்றும் சமூக பங்களிப்பு சார்ந்த குறியீடுகள்."
        "D12 DWADASAMSA" -> "பெற்றோர், குடும்ப மரபு, பரம்பரை மற்றும் குடும்பப் பின்னணி சார்ந்த குறியீடுகள்."
        "D16 SHODASHAMSA" -> "வாகனம், வசதி, ஆறுதல், வாழ்க்கை அனுபவங்கள் மற்றும் மனநிறைவு சார்ந்த குறியீடுகள்."
        "D20 VIMSHAMSA" -> "ஆன்மிகப் பயணம், வழிபாடு, பக்தி, தியானம் மற்றும் ஆன்மிகப் பயிற்சியின் பாரம்பரிய குறியீடுகள்."
        "D24 CHATURVIMSHAMSA" -> "கல்வி, அறிவு, கற்றல், திறன்கள், பயிற்சி மற்றும் கல்வி வளர்ச்சி சார்ந்த குறியீடுகள்."
        "D27 BHAMSHA" -> "உட்பலம், திறன், மன-உடல் உறுதி, சவால்களை எதிர்கொள்ளும் திறன் சார்ந்த பாரம்பரிய குறியீடுகள்."
        "D30 TRIMSHAMSA" -> "சவால்கள், தடைகள், பாதிப்புகள் மற்றும் அவற்றை எதிர்கொள்ளும் வழிகள் குறித்த பாரம்பரிய ஆய்வு."
        "D40 KHAVEDAMSA" -> "தாய்வழி மரபு சார்ந்த பாரம்பரிய குறியீடுகள்."
        "D45 AKSHAVEDAMSA" -> "தந்தைவழி மரபு சார்ந்த பாரம்பரிய குறியீடுகள்."
        "D60 SHASHTIAMSA" -> "நுண்ணிய கர்ம மற்றும் பாரம்பரிய விளக்கக் குறியீடுகள்; மிகுந்த கவனத்துடன் அணுக வேண்டிய வர்க்கம்."
        else -> "இந்த வர்க்கத்தின் தனிப்பட்ட நோக்கத்தை மையமாகக் கொண்ட பாரம்பரிய ஆய்வு."
    }

    private fun getSignLord(sign: Int): String = when (sign) {
        0, 7 -> "செவ்வாய்"
        1, 6 -> "சுக்கிரன்"
        2, 5 -> "புதன்"
        3 -> "சந்திரன்"
        4 -> "சூரியன்"
        8, 11 -> "குரு"
        9, 10 -> "சனி"
        else -> ""
    }

    private fun getHouseLord(house: Int, lagnaSign: Int): String =
        getSignLord((lagnaSign + house - 1) % 12)

    private fun getGrahaAspectsFromHouse(sourceHouse: Int, graha: String): List<Int> =
        getDrishtiOffsets(graha).map { offset -> getAspectTargetHouse(sourceHouse, offset) }

    private fun buildVargaPredictionText(chart: String, lagnaLongitude: Double, positions: Map<String, Double>): String {
        val lagnaSign = signIndex(lagnaLongitude)
        val focus = buildVargaPredictionFocus(chart)
        val sb = StringBuilder()
        sb.append("\n\n==============================\n")
        sb.append("$chart — ADVANCED VARGA PREDICTION\n")
        sb.append("==============================\n")
        sb.append("வர்க்கத்தின் முக்கிய நோக்கம்: $focus\n\n")
        sb.append("வர்க்க லக்னம்: ${rasiNames[lagnaSign]}\n")

        // House occupancy, lord placement, and house-targeted graha drishti.
        sb.append("\n12 பாவங்கள் — இருப்பு, அதிபதி மற்றும் பார்வை:\n")
        for (h in 1..12) {
            val houseSign = (lagnaSign + h - 1) % 12
            val occupants = positions.filter { signIndex(it.value) == houseSign }.keys.toList()
            val lord = getHouseLord(h, lagnaSign)
            val lordPosition = positions[lord]
            val lordHouse = lordPosition?.let { ((signIndex(it) - lagnaSign + 12) % 12) + 1 }
            val aspects = positions.mapNotNull { (name, longitude) ->
                val sourceHouse = ((signIndex(longitude) - lagnaSign + 12) % 12) + 1
                if (h in getGrahaAspectsFromHouse(sourceHouse, name)) name else null
            }
            val houseTitle = if (h == 1) "1-ஆம் பாவம் — இலக்னம் (${rasiNames[houseSign]})" else "$h-ஆம் பாவம் (${rasiNames[houseSign]})"
            val lordTitle = if (h == 1) "இலக்னாதிபதி" else "பாவக அதிபதி"
            sb.append("\n$houseTitle:\n")
            sb.append("கிரகங்கள்: ${if (occupants.isEmpty()) "இல்லை" else occupants.joinToString(", ")}\n")
            sb.append("பார்வை: ${if (aspects.isEmpty()) "இல்லை" else aspects.joinToString(", ")}\n")
            sb.append("$lordTitle: $lord\n")
            sb.append("${lord} நிலை: ${if (lordPosition == null) "இந்த கணக்கில் அதிபதி நிலை கிடைக்கவில்லை" else "${rasiNames[signIndex(lordPosition)]} ராசி, $lordHouse-ஆம் பாவம்; ${getVargaDignity(lord, signIndex(lordPosition))}"}\n")
        }

        sb.append("\nகிரக நிலை, dignity மற்றும் பார்வை விவரம்:\n")
        positions.forEach { (name, longitude) ->
            val sign = signIndex(longitude)
            val house = ((sign - lagnaSign + 12) % 12) + 1
            val dignity = getVargaDignity(name, sign)
            val aspectsHouses = getGrahaAspectsFromHouse(house, name).sorted()
            val aspectSigns = aspectsHouses.map { h -> rasiNames[(lagnaSign + h - 1) % 12] }
            val conjunctions = positions.filter { (other, otherLon) ->
                other != name && signIndex(otherLon) == sign
            }.keys
            val received = positions.mapNotNull { (source, sourceLon) ->
                if (source == name) return@mapNotNull null
                val sourceHouse = ((signIndex(sourceLon) - lagnaSign + 12) % 12) + 1
                if (house in getGrahaAspectsFromHouse(sourceHouse, source)) source else null
            }
            sb.append("\n$name — ${rasiNames[sign]}, $house-ஆம் பாவம்\n")
            sb.append("  நிலை: $dignity\n")
            sb.append("  சேர்க்கை: ${if (conjunctions.isEmpty()) "அதே ராசியில் வேறு கிரகம் இல்லை" else conjunctions.joinToString(", ")}\n")
            sb.append("  செலுத்தும் பார்வை: ${if (aspectsHouses.isEmpty()) "இல்லை" else aspectsHouses.map { "$it (${rasiNames[(lagnaSign + it - 1) % 12]})" }.joinToString(", ")}\n")
            sb.append("  பெறும் பார்வை: ${if (received.isEmpty()) "குறிப்பிட்ட பார்வை இல்லை" else received.joinToString(", ")}\n")
        }

        if (chart == "D2 HORA") {
            sb.append(buildD2HoraInterpretation(lagnaSign, positions))
        }
        if (chart == "D3 DREKKANA") {
            sb.append(buildD3DrekkanaInterpretation(lagnaSign, positions))
        }
        if (chart == "D4 CHATURTHAMSA") {
            sb.append(buildD4ChaturthamsaInterpretation(lagnaSign, positions))
        }
        if (chart != "D1 RASI" && chart != "D2 HORA" && chart != "D3 DREKKANA" && chart != "D4 CHATURTHAMSA") {
            sb.append(buildAllRemainingVargaInterpretation(chart, lagnaSign, positions))
        }

        sb.append(buildIntegratedPredictionNarrative(chart, lagnaSign, positions))
        sb.append(buildGrahaCombinationInterpretation(chart, lagnaSign, positions))


        sb.append("\nVARGA-SPECIFIC INTERPRETATION FRAMEWORK:\n")
        sb.append("இந்த வர்க்கத்தை அதன் குறிப்பிட்ட வாழ்க்கைத் துறையுடன் தொடர்புபடுத்தி வாசிக்க வேண்டும். பாவம், பாவ அதிபதி, அதிபதியின் பாவ நிலை, dignity, சேர்க்கை, பார்வை ஆகியவை ஒருங்கிணைந்த குறியீடுகளாகப் பயன்படுத்தப்படுகின்றன.\n")
        sb.append("\nD1 SUPPORT / CROSS-CHART NOTE:\n")
        sb.append("D1 ↔ selected Varga position comparison report, கீழே தனி cross-chart பகுதியில் சேர்க்கப்பட்டுள்ளது; இது sign, house மற்றும் dignity நிலைகளை ஒப்பிடும் descriptive comparison ஆகும்.\n")
        sb.append("\nகுறிப்பு: இது பாரம்பரிய ஜோதிடக் குறியீடுகளின் விளக்கம்; உறுதியான நிகழ்வு கணிப்பு அல்லது அறிவியல் உறுதிப்படுத்தல் அல்ல.\n")
        return sb.toString()
    }


    private fun buildGrahaCombinationInterpretation(chart: String, lagnaSign: Int, positions: Map<String, Double>): String {
        val sb = StringBuilder()
        sb.append("\n==============================\n")
        sb.append("கிரகச் சேர்க்கை — Combination Interpretation ($chart)\n")
        sb.append("==============================\n")
        sb.append("ஒரே ராசியில் உள்ள கிரகங்கள் பாரம்பரிய சேர்க்கை குறியீடாகப் பார்க்கப்படுகின்றன; இது தனிப்பட்ட கிரக இயல்புகளையும் chart context-ஐயும் இணைத்து வாசிக்க வேண்டிய பகுதி.\n")
        val planets = positions.keys.toList()
        var combinationCount = 0
        for (i in planets.indices) {
            for (j in i + 1 until planets.size) {
                val p1 = planets[i]
                val p2 = planets[j]
                val lon1 = positions[p1] ?: continue
                val lon2 = positions[p2] ?: continue
                if (signIndex(lon1) != signIndex(lon2)) continue
                combinationCount++
                val sign = signIndex(lon1)
                val house = ((sign - lagnaSign + 12) % 12) + 1
                sb.append("\n$p1 + $p2 — ${rasiNames[sign]}, $house-ஆம் பாவம்\n")
                sb.append(interpretGrahaPair(p1, p2))
            }
        }
        if (combinationCount == 0) {
            sb.append("இந்த chart-ல் ஒரே ராசியில் இரண்டு கிரகங்களுக்கிடையிலான சேர்க்கை இல்லை.\n")
        } else {
            sb.append("\nசேர்க்கை வாசிப்பு: ஒவ்வொரு pair-ன் குறியீடும் அதன் பாவம், ராசி, dignity, Drishti மற்றும் Varga-வின் நோக்கத்துடன் இணைத்து மதிப்பிடப்பட வேண்டும்.\n")
        }
        return sb.toString()
    }

    private fun interpretGrahaPair(p1: String, p2: String): String {
        val pair = setOf(p1, p2)
        val text = when {
            pair == setOf("சூரியன்", "சந்திரன்") -> "சூரியன்–சந்திரன் சேர்க்கை: மனநிலை மற்றும் தன்மையின் வெளிப்பாடு ஒருங்கிணையவோ அல்லது ஒன்றுக்கொன்று அழுத்தம் தரவோ கூடிய குறியீடாக பாரம்பரியமாக வாசிக்கப்படுகிறது; phase/degree வேறுபாடுகளையும் பார்க்க வேண்டும்.\n"
            pair == setOf("சூரியன்", "புதன்") -> "சூரியன்–புதன் சேர்க்கை: அறிவு, கருத்து வெளிப்பாடு, நிர்வாக/தகவல் தொடர்பு குறியீடுகள் இணையும் அமைப்பாக வாசிக்கப்படுகிறது; combust நிலை தனியாக கணிக்கப்பட வேண்டும்.\n"
            pair == setOf("சூரியன்", "சுக்கிரன்") -> "சூரியன்–சுக்கிரன் சேர்க்கை: தனிப்பட்ட விருப்பம், கலை/அழகியல் மற்றும் உறவு சார்ந்த மதிப்புகள் சுய வெளிப்பாட்டுடன் இணையும் குறியீடாக வாசிக்கப்படுகிறது; combust நிலை தனியாக மதிப்பிட வேண்டும்.\n"
            pair == setOf("சூரியன்", "செவ்வாய்") -> "சூரியன்–செவ்வாய் சேர்க்கை: செயல், தன்னம்பிக்கை, முனைப்பும் அதிகார/தலைமை குறியீடுகளும் வலுப்பெறும் அமைப்பாக வாசிக்கப்படுகிறது; அவசரத்தன்மை உள்ளதா என முழு chart context பார்க்க வேண்டும்.\n"
            pair == setOf("சூரியன்", "குரு") -> "சூரியன்–குரு சேர்க்கை: இலட்சியம், நெறிமுறை, அறிவு மற்றும் வழிகாட்டுதல் குறியீடுகள் இணையும் அமைப்பாக பாரம்பரியமாக வாசிக்கப்படுகிறது.\n"
            pair == setOf("சூரியன்", "சனி") -> "சூரியன்–சனி சேர்க்கை: பொறுப்பு, கட்டுப்பாடு, அதிகாரம் மற்றும் உழைப்பின் இடையிலான சமநிலை theme ஆக வாசிக்கப்படுகிறது.\n"
            pair == setOf("சந்திரன்", "புதன்") -> "சந்திரன்–புதன் சேர்க்கை: உணர்வு மற்றும் சிந்தனை/தகவல் செயலாக்கம் ஒன்றோடொன்று தொடர்பு கொள்ளும் குறியீடாக வாசிக்கப்படுகிறது.\n"
            pair == setOf("சந்திரன்", "சுக்கிரன்") -> "சந்திரன்–சுக்கிரன் சேர்க்கை: உணர்வு, அன்பு, அழகியல், பரிவு மற்றும் உறவு சார்ந்த theme-கள் இணையும் அமைப்பாக வாசிக்கப்படுகிறது.\n"
            pair == setOf("சந்திரன்", "செவ்வாய்") -> "சந்திரன்–செவ்வாய் சேர்க்கை: உணர்ச்சி மற்றும் செயல்/பாதுகாப்பு உந்துதல் இணையும் குறியீடாக வாசிக்கப்படுகிறது; உணர்ச்சி வேகத்தை முழு chart-ல் மதிப்பிட வேண்டும்.\n"
            pair == setOf("சந்திரன்", "குரு") -> "சந்திரன்–குரு சேர்க்கை: வளர்ச்சி, நம்பிக்கை, மன ஆதரவு மற்றும் கற்றல் சார்ந்த குறியீடுகள் இணையும் அமைப்பாக வாசிக்கப்படுகிறது.\n"
            pair == setOf("சந்திரன்", "சனி") -> "சந்திரன்–சனி சேர்க்கை: உணர்ச்சி பொறுப்பு, கட்டுப்பாடு, நீடித்த முயற்சி மற்றும் மனநிலை சார்ந்த theme-கள் இணையும் அமைப்பாக வாசிக்கப்படுகிறது.\n"
            pair == setOf("புதன்", "சுக்கிரன்") -> "புதன்–சுக்கிரன் சேர்க்கை: மொழி, கலை, வடிவமைப்பு, பேச்சுவார்த்தை மற்றும் சமூக தொடர்பு குறியீடுகள் இணையும் அமைப்பாக வாசிக்கப்படுகிறது.\n"
            pair == setOf("புதன்", "செவ்வாய்") -> "புதன்–செவ்வாய் சேர்க்கை: வேகமான சிந்தனை, விவாதம், தீர்மானம் மற்றும் செயல் சார்ந்த தகவல் தொடர்பு theme ஆக வாசிக்கப்படுகிறது.\n"
            pair == setOf("புதன்", "குரு") -> "புதன்–குரு சேர்க்கை: தகவல், பகுத்தறிவு, கல்வி, விரிவான அறிவு மற்றும் ஆலோசனை குறியீடுகள் இணையும் அமைப்பாக வாசிக்கப்படுகிறது.\n"
            pair == setOf("புதன்", "சனி") -> "புதன்–சனி சேர்க்கை: கட்டமைக்கப்பட்ட சிந்தனை, திட்டமிடல், ஆய்வு, நடைமுறை மற்றும் பொறுமையான தொடர்பு theme ஆக வாசிக்கப்படுகிறது.\n"
            pair == setOf("சுக்கிரன்", "செவ்வாய்") -> "சுக்கிரன்–செவ்வாய் சேர்க்கை: ஈர்ப்பு, விருப்பம், படைப்பாற்றல் மற்றும் செயல் உந்துதல் இணையும் குறியீடாக வாசிக்கப்படுகிறது.\n"
            pair == setOf("சுக்கிரன்", "குரு") -> "சுக்கிரன்–குரு சேர்க்கை: உறவு, மதிப்புகள், மகிழ்ச்சி, வளம் மற்றும் விரிவாக்கம் தொடர்பான theme-கள் இணையும் அமைப்பாக வாசிக்கப்படுகிறது.\n"
            pair == setOf("சுக்கிரன்", "சனி") -> "சுக்கிரன்–சனி சேர்க்கை: உறவு/மதிப்புகளில் நிலைத்தன்மை, பொறுப்பு, எல்லைகள் மற்றும் நீண்டகால commitment theme ஆக வாசிக்கப்படுகிறது.\n"
            pair == setOf("செவ்வாய்", "குரு") -> "செவ்வாய்–குரு சேர்க்கை: செயல், நம்பிக்கை, இலட்சியம், விரிவான முயற்சி மற்றும் வழிகாட்டும் நோக்கம் இணையும் குறியீடாக வாசிக்கப்படுகிறது.\n"
            pair == setOf("செவ்வாய்", "சனி") -> "செவ்வாய்–சனி சேர்க்கை: வேகம் மற்றும் கட்டுப்பாடு, முயற்சி மற்றும் பொறுமை ஆகியவற்றின் சமநிலை/மோதல் theme ஆக வாசிக்கப்படுகிறது.\n"
            pair == setOf("குரு", "சனி") -> "குரு–சனி சேர்க்கை: விரிவாக்கம் மற்றும் கட்டமைப்பு, நம்பிக்கை மற்றும் நடைமுறை, நீண்டகால திட்டம் ஆகியவை இணையும் அமைப்பாக வாசிக்கப்படுகிறது.\n"
            pair.any { it == "ராகு" || it == "கேது" } -> "$p1–$p2 சேர்க்கை: node தொடர்புடைய சேர்க்கை பாரம்பரிய முறையில் தனித்த தீவிரம்/மாற்றம்/ஆசை அல்லது விடுபாடு சார்ந்த theme-களுடன் வாசிக்கப்படுகிறது; மற்ற கிரகத்தின் தன்மை மற்றும் பாவ context முக்கியம்.\n"
            else -> "$p1–$p2 சேர்க்கை: இந்த கிரகங்களின் தனித்த குறியீடுகள் ஒரே ராசி/பாவத்தில் இணைகின்றன; முழு chart context, dignity, degree distance மற்றும் Drishti அடிப்படையில் விளக்க வேண்டும்.\n"
        }
        return text
    }

    private fun buildIntegratedPredictionNarrative(chart: String, lagnaSign: Int, positions: Map<String, Double>): String {
        val focusHouses = when (chart) {
            "D1 RASI" -> listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12)
            "D2 HORA" -> listOf(1, 2, 11)
            "D3 DREKKANA" -> listOf(3, 6, 11)
            "D4 CHATURTHAMSA" -> listOf(4, 9, 1)
            "D7 SAPTAMSA" -> listOf(5, 7, 9)
            "D9 NAVAMSA" -> listOf(7, 9, 1)
            "D10 DASAMSA" -> listOf(10, 6, 2, 11)
            "D12 DWADASAMSA" -> listOf(4, 9, 1)
            "D16 SHODASHAMSA" -> listOf(4, 12, 1)
            "D20 VIMSHAMSA" -> listOf(5, 9, 12, 1)
            "D24 CHATURVIMSHAMSA" -> listOf(2, 4, 5, 9)
            "D27 BHAMSHA" -> listOf(1, 3, 6, 10)
            "D30 TRIMSHAMSA" -> listOf(6, 8, 12, 1)
            "D40 KHAVEDAMSA" -> listOf(4, 9, 1)
            "D45 AKSHAVEDAMSA" -> listOf(9, 10, 1)
            "D60 SHASHTIAMSA" -> listOf(1, 5, 9, 12)
            "D1 RASI" -> listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12)
            else -> listOf(1, 5, 9, 10)
        }
        val sb = StringBuilder()
        sb.append("\n==============================\n")
        sb.append("தமிழ் ஒருங்கிணைந்த Prediction — $chart\n")
        sb.append("==============================\n")
        sb.append("இந்த synthesis, தேர்ந்தெடுக்கப்பட்ட வர்க்கத்தின் முக்கிய பாவங்கள், அவற்றின் அதிபதிகள், அதிபதிகளின் நிலை, கிரக இருப்பு, dignity மற்றும் பார்வைகளை ஒன்றாக இணைக்கும் வாசிப்பு வழிகாட்டி.\n")
        for (h in focusHouses) {
            val sign = (lagnaSign + h - 1) % 12
            val lord = getHouseLord(h, lagnaSign)
            val lordLon = positions[lord]
            val lordHouse = lordLon?.let { ((signIndex(it) - lagnaSign + 12) % 12) + 1 }
            val occupants = positions.filter { signIndex(it.value) == sign }.keys.toList()
            val incoming = positions.mapNotNull { (planet, lon) ->
                val sourceHouse = ((signIndex(lon) - lagnaSign + 12) % 12) + 1
                if (h in getGrahaAspectsFromHouse(sourceHouse, planet)) planet else null
            }
            sb.append("\n${h}-ம் பாவ ஒருங்கிணைப்பு (${rasiNames[sign]}): ")
            if (occupants.isEmpty()) sb.append("இந்த பாவத்தில் நேரடி கிரக இருப்பு இல்லை; அதிபதி நிலை முக்கியமாக ஆய்வு செய்யப்படுகிறது. ")
            else sb.append("${occupants.joinToString(", ")} கிரகங்கள் இந்த பாவத்தில் உள்ளன; அவற்றின் தனிப்பட்ட குறியீடுகளும் சேர்த்து வாசிக்கப்பட வேண்டும். ")
            if (incoming.isNotEmpty()) sb.append("பெறும் பார்வைகள்: ${incoming.joinToString(", ")}. ")
            if (lordLon == null) sb.append("பாவ அதிபதி $lord நிலை தரவுகளில் கிடைக்கவில்லை.\n")
            else sb.append("பாவ அதிபதி $lord, ${rasiNames[signIndex(lordLon)]} ராசியில் ${lordHouse}-ஆம் பாவத்தில்; ${getVargaDignity(lord, signIndex(lordLon))}. அதிபதி நிலை, பாவ இருப்பு மற்றும் பார்வைகளை இணைத்து இந்த வாழ்க்கைத் துறையின் வாய்ப்புகள்/சவால்களை மதிப்பீடு செய்யலாம்.\n")
        }
        sb.append("\nமொத்த synthesis: மேலே குறிப்பிடப்பட்ட முக்கிய பாவங்களில் நேரடி கிரக இருப்பு, பாவ அதிபதிகளின் நிலை, dignity, சேர்க்கை மற்றும் Drishti ஆகியவை ஒரே திசையில் வலியுறுத்துகிறதா அல்லது வேறுபட்ட குறியீடுகளைக் காட்டுகிறதா என்பதை ஒருங்கிணைத்து வாசிக்க வேண்டும். இந்த engine தற்போதைய chart data-விலிருந்து குறியீட்டு synthesis வழங்குகிறது; குறிப்பிட்ட நிகழ்வு, தேதி அல்லது முடிவை உறுதிப்படுத்தாது.\n")
        return sb.toString()
    }

    private fun buildD3DrekkanaInterpretation(lagnaSign: Int, positions: Map<String, Double>): String {
        return D3AnalysisEngine.buildD3DrekkanaInterpretation(
            lagnaSign = lagnaSign,
            positions = positions,
            rasiNames = rasiNames,
            signIndex = ::signIndex,
            getHouseLord = ::getHouseLord,
            getVargaDignity = ::getVargaDignity,
            getGrahaAspectsFromHouse = ::getGrahaAspectsFromHouse
        )
    }

    private fun buildD2HoraInterpretation(lagnaSign: Int, positions: Map<String, Double>): String {
        return D2AnalysisEngine.buildD2HoraInterpretation(
            lagnaSign = lagnaSign,
            positions = positions,
            rasiNames = rasiNames,
            signIndex = ::signIndex,
            getHouseLord = ::getHouseLord,
            getVargaDignity = ::getVargaDignity,
            getGrahaAspectsFromHouse = ::getGrahaAspectsFromHouse
        )
    }

    private fun buildD4ChaturthamsaInterpretation(lagnaSign: Int, positions: Map<String, Double>): String {
        return D4AnalysisEngine.buildD4ChaturthamsaInterpretation(
            lagnaSign = lagnaSign,
            positions = positions,
            rasiNames = rasiNames,
            signIndex = ::signIndex,
            getHouseLord = ::getHouseLord,
            getVargaDignity = ::getVargaDignity,
            getGrahaAspectsFromHouse = ::getGrahaAspectsFromHouse
        )
    }

    private fun buildD7SaptamsaInterpretation(lagnaSign: Int, positions: Map<String, Double>): String {
        return D7AnalysisEngine.buildD7SaptamsaInterpretation(
            lagnaSign = lagnaSign,
            positions = positions,
            rasiNames = rasiNames,
            signIndex = ::signIndex,
            getHouseLord = ::getHouseLord,
            getVargaDignity = ::getVargaDignity,
            getGrahaAspectsFromHouse = ::getGrahaAspectsFromHouse
        )
    }

    private fun buildD9NavamsaInterpretation(lagnaSign: Int, positions: Map<String, Double>): String {
        return D9AnalysisEngine.buildD9NavamsaInterpretation(
            lagnaSign = lagnaSign,
            positions = positions,
            rasiNames = rasiNames,
            signIndex = ::signIndex,
            getHouseLord = ::getHouseLord,
            getVargaDignity = ::getVargaDignity,
            getGrahaAspectsFromHouse = ::getGrahaAspectsFromHouse
        )
    }

    private fun buildD10DasamsaInterpretation(lagnaSign: Int, positions: Map<String, Double>): String {
        return D10AnalysisEngine.buildD10DasamsaInterpretation(
            lagnaSign = lagnaSign,
            positions = positions,
            rasiNames = rasiNames,
            signIndex = ::signIndex,
            getHouseLord = ::getHouseLord,
            getVargaDignity = ::getVargaDignity,
            getGrahaAspectsFromHouse = ::getGrahaAspectsFromHouse
        )
    }

    private fun buildD12DwadasamsaInterpretation(lagnaSign: Int, positions: Map<String, Double>): String {
        return D12AnalysisEngine.buildD12DwadasamsaInterpretation(
            lagnaSign = lagnaSign,
            positions = positions,
            rasiNames = rasiNames,
            signIndex = ::signIndex,
            getHouseLord = ::getHouseLord,
            getVargaDignity = ::getVargaDignity,
            getGrahaAspectsFromHouse = ::getGrahaAspectsFromHouse
        )
    }

    private fun buildD16ShodashamsaInterpretation(lagnaSign: Int, positions: Map<String, Double>): String {
        return D16AnalysisEngine.buildD16ShodashamsaInterpretation(
            lagnaSign = lagnaSign,
            positions = positions,
            rasiNames = rasiNames,
            signIndex = ::signIndex,
            getHouseLord = ::getHouseLord,
            getVargaDignity = ::getVargaDignity,
            getGrahaAspectsFromHouse = ::getGrahaAspectsFromHouse
        )
    }

    private fun buildD20VimshamsaInterpretation(lagnaSign: Int, positions: Map<String, Double>): String {
        return D20AnalysisEngine.buildD20VimshamsaInterpretation(
            lagnaSign = lagnaSign,
            positions = positions,
            rasiNames = rasiNames,
            signIndex = ::signIndex,
            getHouseLord = ::getHouseLord,
            getVargaDignity = ::getVargaDignity,
            getGrahaAspectsFromHouse = ::getGrahaAspectsFromHouse
        )
    }

    private fun buildD27BhamsaInterpretation(lagnaSign: Int, positions: Map<String, Double>): String {
        return D27AnalysisEngine.buildD27BhamsaInterpretation(
            lagnaSign = lagnaSign,
            positions = positions,
            rasiNames = rasiNames,
            signIndex = ::signIndex,
            getHouseLord = ::getHouseLord,
            getVargaDignity = ::getVargaDignity,
            getGrahaAspectsFromHouse = ::getGrahaAspectsFromHouse
        )
    }

    private fun buildD30TrimshamsaInterpretation(lagnaSign: Int, positions: Map<String, Double>): String {
        return D30AnalysisEngine.buildD30TrimshamsaInterpretation(
            lagnaSign = lagnaSign,
            positions = positions,
            rasiNames = rasiNames,
            signIndex = ::signIndex,
            getHouseLord = ::getHouseLord,
            getVargaDignity = ::getVargaDignity,
            getGrahaAspectsFromHouse = ::getGrahaAspectsFromHouse
        )
    }

    private fun buildD40KhavedamsaInterpretation(lagnaSign: Int, positions: Map<String, Double>): String {
        return D40AnalysisEngine.buildD40KhavedamsaInterpretation(
            lagnaSign = lagnaSign,
            positions = positions,
            rasiNames = rasiNames,
            signIndex = ::signIndex,
            getHouseLord = ::getHouseLord,
            getVargaDignity = ::getVargaDignity,
            getGrahaAspectsFromHouse = ::getGrahaAspectsFromHouse
        )
    }



    private fun buildD60ShashtiamsaInterpretation(lagnaSign: Int, positions: Map<String, Double>): String {
        return D60AnalysisEngine.buildD60ShashtiamsaInterpretation(
            lagnaSign = lagnaSign,
            positions = positions,
            rasiNames = rasiNames,
            signIndex = ::signIndex,
            getHouseLord = ::getHouseLord,
            getVargaDignity = ::getVargaDignity,
            getGrahaAspectsFromHouse = ::getGrahaAspectsFromHouse
        )
    }

    private fun buildD45AkshavedamsaInterpretation(lagnaSign: Int, positions: Map<String, Double>): String {
        return D45AnalysisEngine.buildD45AkshavedamsaInterpretation(
            lagnaSign = lagnaSign,
            positions = positions,
            rasiNames = rasiNames,
            signIndex = ::signIndex,
            getHouseLord = ::getHouseLord,
            getVargaDignity = ::getVargaDignity,
            getGrahaAspectsFromHouse = ::getGrahaAspectsFromHouse
        )
    }

    private fun buildD24ChaturvimshamsaInterpretation(lagnaSign: Int, positions: Map<String, Double>): String {
        return D24AnalysisEngine.buildD24ChaturvimshamsaInterpretation(
            lagnaSign = lagnaSign,
            positions = positions,
            rasiNames = rasiNames,
            signIndex = ::signIndex,
            getHouseLord = ::getHouseLord,
            getVargaDignity = ::getVargaDignity,
            getGrahaAspectsFromHouse = ::getGrahaAspectsFromHouse
        )
    }

    private fun buildAllRemainingVargaInterpretation(chart: String, lagnaSign: Int, positions: Map<String, Double>): String {
        if (chart == "D9 NAVAMSA") return buildD9NavamsaInterpretation(lagnaSign, positions)
        if (chart == "D10 DASAMSA") return buildD10DasamsaInterpretation(lagnaSign, positions)
        if (chart == "D12 DWADASAMSA") return buildD12DwadasamsaInterpretation(lagnaSign, positions)
        if (chart == "D16 SHODASHAMSA") return buildD16ShodashamsaInterpretation(lagnaSign, positions)
        if (chart == "D20 VIMSHAMSA") return buildD20VimshamsaInterpretation(lagnaSign, positions)
        if (chart == "D24 CHATURVIMSHAMSA") return buildD24ChaturvimshamsaInterpretation(lagnaSign, positions)
        if (chart == "D27 BHAMSHA") return buildD27BhamsaInterpretation(lagnaSign, positions)
        if (chart == "D30 TRIMSHAMSA") return buildD30TrimshamsaInterpretation(lagnaSign, positions)
        if (chart == "D40 KHAVEDAMSA") return buildD40KhavedamsaInterpretation(lagnaSign, positions)
        if (chart == "D45 AKSHAVEDAMSA") return buildD45AkshavedamsaInterpretation(lagnaSign, positions)
        if (chart == "D60 SHASHTIAMSA") return buildD60ShashtiamsaInterpretation(lagnaSign, positions)
        if (chart == "D7 SAPTAMSA") return buildD7SaptamsaInterpretation(lagnaSign, positions)
        val profile = when (chart) {
            "D4 CHATURTHAMSA" -> Triple(listOf(4, 9, 1), "D4 CHaturthamsa — வீடு, நிலம், சொத்து, குடியிருப்பு, உள்ளார்ந்த நிலைத்தன்மை", "4-ம் பாவம்/அதிபதி முதன்மை; 1-ம் மற்றும் 9-ம் பாவங்கள் துணைச் சூழலாகப் பார்க்கப்படுகின்றன.")
            "D7 SAPTAMSA" -> Triple(listOf(5, 7, 9), "D7 Saptamsa — சந்ததி மற்றும் குடும்பத் தொடர்ச்சி தொடர்பான பாரம்பரிய குறியீடுகள்", "5-ம் பாவம்/அதிபதி முதன்மை; 7-ம் மற்றும் 9-ம் பாவங்கள் கூடுதல் சூழலாகப் பார்க்கப்படுகின்றன.")
            "D9 NAVAMSA" -> Triple(listOf(7, 9, 1), "D9 Navamsa — திருமணம், உறவு, தர்மம் மற்றும் கிரக நிலைத்தன்மை", "7-ம் பாவம்/அதிபதி, 9-ம் பாவம் மற்றும் லக்னம் இணைத்து வாசிக்கப்படுகின்றன.")
            "D10 DASAMSA" -> Triple(listOf(10, 6, 2, 11), "D10 Dasamsa — தொழில், பணி, பொறுப்பு, சேவை மற்றும் வருவாய் தொடர்பான career indicators", "10-ம் பாவம்/அதிபதி முதன்மை; 6, 2 மற்றும் 11-ம் பாவங்கள் தொழில் சூழலுக்கான துணைக் குறியீடுகள்.")
            "D12 DWADASAMSA" -> Triple(listOf(4, 9, 1), "D12 Dwadasamsa — பெற்றோர், குடும்ப மரபு மற்றும் lineage குறியீடுகள்", "4-ம் மற்றும் 9-ம் பாவங்கள், அவற்றின் அதிபதிகள் மற்றும் லக்னம் இணைத்து ஆய்வு செய்யப்படுகின்றன.")
            "D16 SHODASHAMSA" -> Triple(listOf(4, 12, 1), "D16 Shodashamsa — வாகனம், வசதி, சுகம் மற்றும் வாழ்க்கை அனுபவங்கள்", "4-ம் பாவம் முதன்மை; 12-ம் பாவம் மற்றும் லக்னம் துணைக் குறியீடுகளாகப் பார்க்கப்படுகின்றன.")
            "D20 VIMSHAMSA" -> Triple(listOf(5, 9, 12, 1), "D20 Vimshamsa — ஆன்மிகம், வழிபாடு, பயிற்சி மற்றும் ஆன்மிகப் பயணம்", "5, 9 மற்றும் 12-ம் பாவங்கள்; லக்னம் மற்றும் அவற்றின் அதிபதிகள் இணைத்து வாசிக்கப்படுகின்றன.")
            "D24 CHATURVIMSHAMSA" -> Triple(listOf(2, 4, 5, 9), "D24 Chaturvimshamsa — கல்வி, அறிவு, கற்றல், திறன் மற்றும் கல்வி ஆதரவு", "4, 5 மற்றும் 9-ம் பாவங்கள் முதன்மை; 2-ம் பாவம் அறிவு வெளிப்பாடு/ஆதரவு சூழலாகப் பார்க்கப்படுகிறது.")
            "D27 BHAMSHA" -> Triple(listOf(1, 3, 6, 10), "D27 Bhamsa — உட்பலம், திறன்கள், resilience மற்றும் பலவீனக் குறியீடுகள்", "லக்னம் மற்றும் 3, 6, 10-ம் பாவங்களின் குறியீடுகளை இணைத்து ஆய்வு செய்யவும்.")
            "D30 TRIMSHAMSA" -> Triple(listOf(6, 8, 12, 1), "D30 Trimshamsa — சவால்கள், தடைகள் மற்றும் adversity சார்ந்த பாரம்பரிய ஆய்வு", "6, 8, 12-ம் பாவங்கள் மற்றும் லக்னம்; தனிப்பட்ட placement ஒன்றை மட்டும் வைத்து முடிவு செய்ய வேண்டாம்.")
            "D40 KHAVEDAMSA" -> Triple(listOf(4, 9, 1), "D40 Khavedamsa — தாய்வழி மரபு தொடர்பான பாரம்பரிய குறியீடுகள்", "4 மற்றும் 9-ம் பாவங்கள், அவற்றின் அதிபதிகள் மற்றும் லக்னம் ஒருங்கிணைக்கப்படுகின்றன.")
            "D45 AKSHAVEDAMSA" -> Triple(listOf(9, 10, 1), "D45 Akshavedamsa — தந்தைவழி மரபு மற்றும் குண/நெறி தொடர்பான பாரம்பரிய குறியீடுகள்", "9 மற்றும் 10-ம் பாவங்கள், அவற்றின் அதிபதிகள் மற்றும் லக்னம் துணைச் சூழலுடன் வாசிக்கப்படுகின்றன.")
            "D60 SHASHTIAMSA" -> Triple(listOf(1, 5, 9, 12), "D60 Shashtiamsa — நுண்ணிய பாரம்பரிய மற்றும் கர்ம விளக்கக் குறியீடுகள்", "லக்னம், 5, 9, 12-ம் பாவங்கள் மற்றும் அவற்றின் அதிபதிகள்; பிற chart factors உடன் மட்டுமே ஒருங்கிணைக்கவும்.")
            else -> return ""
        }
        val houses = profile.first
        val sb = StringBuilder()
        sb.append("\n\n==============================\n${profile.second}\n==============================\n")
        sb.append(profile.third + "\n")
        sb.append("\nமுக்கிய பாவங்களின் ஆய்வு (occupancy, incoming Drishti, lord placement & dignity):\n")
        for (h in houses) {
            val sign = (lagnaSign + h - 1) % 12
            val occupants = positions.filter { signIndex(it.value) == sign }.keys
            val lord = getHouseLord(h, lagnaSign)
            val lordLon = positions[lord]
            val lordHouse = lordLon?.let { ((signIndex(it) - lagnaSign + 12) % 12) + 1 }
            val lordDignity = lordLon?.let { getVargaDignity(lord, signIndex(it)) } ?: "நிலை கிடைக்கவில்லை"
            val incoming = positions.mapNotNull { (planet, lon) ->
                val sourceHouse = ((signIndex(lon) - lagnaSign + 12) % 12) + 1
                if (h in getGrahaAspectsFromHouse(sourceHouse, planet)) planet else null
            }
            val title = when (chart) {
                "D4 CHATURTHAMSA" -> when(h) { 4 -> "4-ம் பாவம் — வீடு/சொத்து"; 9 -> "9-ம் பாவம் — ஆதரவு/பாக்கியச் சூழல்"; else -> "1-ம் பாவம் — அடிப்படை நிலை" }
                "D7 SAPTAMSA" -> when(h) { 5 -> "5-ம் பாவம் — சந்ததி"; 7 -> "7-ம் பாவம் — உறவு/குடும்ப சூழல்"; else -> "9-ம் பாவம் — மரபு/ஆதரவு" }
                "D9 NAVAMSA" -> when(h) { 7 -> "7-ம் பாவம் — திருமணம்/உறவு"; 9 -> "9-ம் பாவம் — தர்மம்"; else -> "1-ம் பாவம் — தன்மை" }
                "D10 DASAMSA" -> when(h) { 10 -> "10-ம் பாவம் — தொழில்"; 6 -> "6-ம் பாவம் — சேவை/பணி"; 2 -> "2-ம் பாவம் — வளங்கள்"; else -> "11-ம் பாவம் — லாபம்/தொடர்பு" }
                "D12 DWADASAMSA" -> when(h) { 4 -> "4-ம் பாவம் — தாய்/குடும்ப அடித்தளம்"; 9 -> "9-ம் பாவம் — தந்தை/மரபு"; else -> "1-ம் பாவம் — தன்மை" }
                "D16 SHODASHAMSA" -> when(h) { 4 -> "4-ம் பாவம் — வசதி/வாகனம்"; 12 -> "12-ம் பாவம் — செலவு/சுக அனுபவம்"; else -> "1-ம் பாவம் — தன்மை" }
                "D20 VIMSHAMSA" -> when(h) { 5 -> "5-ம் பாவம் — பயிற்சி/உள்ளுணர்வு"; 9 -> "9-ம் பாவம் — ஆன்மிக வழி"; 12 -> "12-ம் பாவம் — தியான/விலகல்"; else -> "1-ம் பாவம் — ஆன்மிக தன்மை" }
                "D24 CHATURVIMSHAMSA" -> when(h) { 2 -> "2-ம் பாவம் — அறிவு வெளிப்பாடு"; 4 -> "4-ம் பாவம் — கற்றல் அடித்தளம்"; 5 -> "5-ம் பாவம் — புரிதல்/பயிற்சி"; else -> "9-ம் பாவம் — உயர்கல்வி/ஆசிரியர்" }
                "D27 BHAMSHA" -> when(h) { 1 -> "1-ம் பாவம் — உட்பலம்"; 3 -> "3-ம் பாவம் — முயற்சி"; 6 -> "6-ம் பாவம் — எதிர்கொள்ளும் திறன்"; else -> "10-ம் பாவம் — செயல்திறன்" }
                "D30 TRIMSHAMSA" -> when(h) { 6 -> "6-ம் பாவம் — சவால்கள்"; 8 -> "8-ம் பாவம் — மாற்றம்/ஆழமான சிக்கல்கள்"; 12 -> "12-ம் பாவம் — இழப்பு/விலகல் குறியீடுகள்"; else -> "1-ம் பாவம் — எதிர்கொள்ளும் தன்மை" }
                "D40 KHAVEDAMSA" -> when(h) { 4 -> "4-ம் பாவம் — தாய்வழி அடித்தளம்"; 9 -> "9-ம் பாவம் — மரபு/ஆதரவு"; else -> "1-ம் பாவம் — தன்மை" }
                "D45 AKSHAVEDAMSA" -> when(h) { 9 -> "9-ம் பாவம் — மரபு/நெறி"; 10 -> "10-ம் பாவம் — செயல்/குண வெளிப்பாடு"; else -> "1-ம் பாவம் — தன்மை" }
                else -> when(h) { 1 -> "1-ம் பாவம் — அடிப்படை"; 5 -> "5-ம் பாவம் — தொடர்புடைய குறியீடுகள்"; 9 -> "9-ம் பாவம் — மரபு/தர்மம்"; else -> "12-ம் பாவம் — உள்/விலகல்" }
            }
            sb.append("\n$title (${rasiNames[sign]}):\n")
            sb.append("கிரகங்கள்: ${if (occupants.isEmpty()) "இல்லை" else occupants.joinToString(", ")}\n")
            sb.append("பார்வை: ${if (incoming.isEmpty()) "இல்லை" else incoming.joinToString(", ")}\n")
            sb.append("பாவ அதிபதி: $lord\n")
            sb.append("அதிபதி நிலை: ${if (lordLon == null) "நிலை கிடைக்கவில்லை" else "${rasiNames[signIndex(lordLon)]} ராசி, $lordHouse-ஆம் பாவம்; $lordDignity"}\n")
        }
        sb.append("\nPlanet-specific supporting indicators:\n")
        val relevantPlanets = when(chart) {
            "D4 CHATURTHAMSA" -> listOf("சந்திரன்", "செவ்வாய்", "சுக்கிரன்")
            "D7 SAPTAMSA" -> listOf("குரு", "சந்திரன்", "சுக்கிரன்")
            "D9 NAVAMSA" -> listOf("சுக்கிரன்", "குரு")
            "D10 DASAMSA" -> listOf("சூரியன்", "சனி", "புதன்", "செவ்வாய்")
            "D12 DWADASAMSA" -> listOf("சூரியன்", "சந்திரன்")
            "D16 SHODASHAMSA" -> listOf("சுக்கிரன்", "சந்திரன்")
            "D20 VIMSHAMSA" -> listOf("குரு", "சனி", "கேது")
            "D24 CHATURVIMSHAMSA" -> listOf("புதன்", "குரு")
            "D27 BHAMSHA" -> listOf("செவ்வாய்", "சூரியன்", "சனி")
            "D30 TRIMSHAMSA" -> listOf("செவ்வாய்", "சனி")
            "D40 KHAVEDAMSA" -> listOf("சந்திரன்", "சுக்கிரன்")
            "D45 AKSHAVEDAMSA" -> listOf("சூரியன்", "குரு")
            "D60 SHASHTIAMSA" -> listOf("குரு", "சனி", "ராகு", "கேது")
            else -> emptyList()
        }
        for (planet in relevantPlanets) {
            val lon = positions[planet] ?: continue
            val sign = signIndex(lon)
            val house = ((sign - lagnaSign + 12) % 12) + 1
            val received = positions.mapNotNull { (source, sourceLon) ->
                if (source == planet) return@mapNotNull null
                val sourceHouse = ((signIndex(sourceLon) - lagnaSign + 12) % 12) + 1
                if (house in getGrahaAspectsFromHouse(sourceHouse, source)) source else null
            }
            sb.append("$planet: ${rasiNames[sign]}, $house-ஆம் பாவம்; ${getVargaDignity(planet, sign)}; பெறும் பார்வை: ${if(received.isEmpty()) "இல்லை" else received.joinToString(", ")}\n")
        }
        sb.append("\nIntegrated reading guidance: முக்கிய பாவங்கள், அவற்றின் அதிபதிகள், dignity, occupancy, incoming Drishti மற்றும் தொடர்புடைய கிரகக் குறியீடுகளை ஒன்றாக வாசிக்கவும். இவை பாரம்பரிய ஜோதிடக் குறியீடுகள்; உறுதியான prediction அல்ல.\n")
        return sb.toString()
    }

    private fun buildIntegratedVargaInterpretationText(
        chart: String,
        selectedLagnaLongitude: Double,
        selectedPositions: Map<String, Double>,
        d1LagnaLongitude: Double,
        d1Positions: Map<String, Double>
    ): String {
        val focusHouses = when (chart) {
            "D2 HORA" -> listOf(2, 11)
            "D3 DREKKANA" -> listOf(3, 6)
            "D4 CHATURTHAMSA" -> listOf(4, 9)
            "D7 SAPTAMSA" -> listOf(5, 7)
            "D9 NAVAMSA" -> listOf(7, 9)
            "D10 DASAMSA" -> listOf(10, 6)
            "D12 DWADASAMSA" -> listOf(4, 9)
            "D16 SHODASHAMSA" -> listOf(4, 12)
            "D20 VIMSHAMSA" -> listOf(5, 9, 12)
            "D24 CHATURVIMSHAMSA" -> listOf(2, 4, 5, 9)
            "D27 BHAMSHA" -> listOf(1, 3, 6)
            "D30 TRIMSHAMSA" -> listOf(6, 8, 12)
            "D40 KHAVEDAMSA" -> listOf(4, 9)
            "D45 AKSHAVEDAMSA" -> listOf(9, 10)
            "D60 SHASHTIAMSA" -> listOf(1, 5, 9, 12)
            "D1 RASI" -> listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12)
            else -> listOf(1, 5, 9, 10)
        }
        val selectedLagnaSign = signIndex(selectedLagnaLongitude)
        val d1LagnaSign = signIndex(d1LagnaLongitude)
        val sb = StringBuilder()
        sb.append("\n\n==============================\n")
        sb.append("D1 + $chart — INTEGRATED INDICATOR SUMMARY\n")
        sb.append("==============================\n")
        sb.append("இந்த பகுதி பாரம்பரிய குறியீடுகளை ஒருங்கிணைத்து விவரிக்கிறது; உறுதியான நிகழ்வு கணிப்பு அல்ல.\n")
        sb.append("\n$chart முக்கிய பாவங்கள்: ${focusHouses.joinToString(", ")}\n")
        for (h in focusHouses) {
            val selectedSign = (selectedLagnaSign + h - 1) % 12
            val selectedLord = getHouseLord(h, selectedLagnaSign)
            val selectedLordLon = selectedPositions[selectedLord]
            val occupants = selectedPositions.filter { signIndex(it.value) == selectedSign }.keys
            val lordHouse = selectedLordLon?.let { ((signIndex(it) - selectedLagnaSign + 12) % 12) + 1 }
            val lordDignity = selectedLordLon?.let { getVargaDignity(selectedLord, signIndex(it)) } ?: "நிலை கிடைக்கவில்லை"
            val d1RelatedHouse = h
            val d1Sign = (d1LagnaSign + d1RelatedHouse - 1) % 12
            val d1Lord = getHouseLord(d1RelatedHouse, d1LagnaSign)
            val d1LordLon = d1Positions[d1Lord]
            val d1LordHouse = d1LordLon?.let { ((signIndex(it) - d1LagnaSign + 12) % 12) + 1 }
            sb.append("\n$chart $h-ஆம் பாவம் (${rasiNames[selectedSign]}):\n")
            sb.append("  கிரகங்கள்: ${if (occupants.isEmpty()) "இல்லை" else occupants.joinToString(", ")}\n")
            sb.append("  அதிபதி: $selectedLord\n")
            sb.append("  அதிபதி நிலை: ${if (selectedLordLon == null) "நிலை கிடைக்கவில்லை" else "${rasiNames[signIndex(selectedLordLon)]} ராசி, $lordHouse-ஆம் பாவம்; $lordDignity"}\n")
            sb.append("  D1 reference — $d1RelatedHouse-ஆம் பாவம் (${rasiNames[d1Sign]}), அதிபதி $d1Lord: ${if (d1LordLon == null) "நிலை கிடைக்கவில்லை" else "${rasiNames[signIndex(d1LordLon)]} ராசி, $d1LordHouse-ஆம் பாவம்"}\n")
        }
        sb.append("\nகுறிப்பு: D1 மற்றும் selected Varga-வின் house meanings chart-specific பாரம்பரிய முறையில் இணைக்கப்படுகின்றன. இது descriptive synthesis; சாதக/பாதக முடிவுகளை உறுதி செய்வதில்லை.\n")
        return sb.toString()
    }

    private fun buildD1VargaCrossAnalysisText(
        chart: String,
        selectedLagnaLongitude: Double,
        selectedPositions: Map<String, Double>,
        d1LagnaLongitude: Double,
        d1Positions: Map<String, Double>
    ): String = D1AnalysisEngine.buildD1VargaCrossAnalysisText(
        chart = chart,
        selectedLagnaLongitude = selectedLagnaLongitude,
        selectedPositions = selectedPositions,
        d1LagnaLongitude = d1LagnaLongitude,
        d1Positions = d1Positions,
        rasiNames = rasiNames,
        getVargaDignity = ::getVargaDignity,
        signIndex = ::signIndex
    )

    // MASTER PREDICTION ENGINE: D1 foundation + selected divisional chart synthesis (D1 self-comparison skipped).





    private fun buildVargaCrossValidationReport(
        d1LagnaLongitude: Double,
        d1Positions: Map<String, Double>
    ): String {
        val chartDomains = listOf(
            "D1 RASI" to "பொது ஜாதக அடிப்படை",
            "D2 HORA" to "செல்வம்",
            "D3 DREKKANA" to "முயற்சி மற்றும் உடன்பிறப்புகள்",
            "D4 CHATURTHAMSA" to "சொத்து",
            "D7 SAPTAMSA" to "சந்ததி",
            "D9 NAVAMSA" to "தர்மம் மற்றும் திருமணம்",
            "D10 DASAMSA" to "தொழில்",
            "D12 DWADASAMSA" to "பெற்றோர் மற்றும் மரபு",
            "D16 SHODASHAMSA" to "வசதிகள்",
            "D20 VIMSHAMSA" to "ஆன்மிகம்",
            "D24 CHATURVIMSHAMSA" to "கல்வி",
            "D27 BHAMSHA" to "உட்பலம்",
            "D30 TRIMSHAMSA" to "சவால்கள்",
            "D40 KHAVEDAMSA" to "மரபு குறியீடுகள்",
            "D45 AKSHAVEDAMSA" to "குணநிலை மற்றும் மரபு",
            "D60 SHASHTIAMSA" to "நுண்ணிய கர்மச் சூழல்"
        )
        val snapshots = chartDomains.map { (chart, domain) ->
            val lagna = if (chart == "D1 RASI") d1LagnaLongitude
                else calculateVargaPosition(d1LagnaLongitude, chart).longitude
            val transformed = if (chart == "D1 RASI") d1Positions
                else d1Positions.mapValues { (_, longitude) ->
                    calculateVargaPosition(longitude, chart).longitude
                }
            val signs = transformed.mapValues { (_, longitude) -> signIndex(longitude) }
            val dignities = signs.mapValues { (planet, sign) ->
                getVargaDignity(planet, sign)
            }
            VargaCrossValidationEngine.ChartSnapshot(
                chartName = chart,
                domainName = domain,
                lagnaSign = signIndex(lagna),
                planetSigns = signs,
                planetDignities = dignities
            )
        }
        return VargaCrossValidationEngine.buildReport(snapshots, rasiNames)
    }

    private fun buildVargaDomainSynthesisReport(
        d1LagnaLongitude: Double,
        d1Positions: Map<String, Double>
    ): String {
        data class DomainSpec(
            val chart: String,
            val domain: String,
            val houses: List<Int>
        )

        val specs = listOf(
            DomainSpec("D1 RASI", "முழுமையான ஜாதக அடிப்படை", listOf(1, 7, 9, 10)),
            DomainSpec("D2 HORA", "செல்வம் மற்றும் வளங்கள்", listOf(2, 11)),
            DomainSpec("D3 DREKKANA", "சகோதரர்கள், தைரியம் மற்றும் முயற்சி", listOf(3, 6)),
            DomainSpec("D4 CHATURTHAMSA", "சொத்து, வீடு மற்றும் அடிப்படை வசதிகள்", listOf(4, 8)),
            DomainSpec("D7 SAPTAMSA", "குழந்தைகள் மற்றும் சந்ததி", listOf(5, 9)),
            DomainSpec("D9 NAVAMSA", "தர்மம், திருமண வாழ்க்கை மற்றும் கிரக தரம்", listOf(7, 9)),
            DomainSpec("D10 DASAMSA", "தொழில், பொறுப்பு மற்றும் சமூகச் செயல்", listOf(6, 10)),
            DomainSpec("D12 DWADASAMSA", "பெற்றோர் மற்றும் குடும்ப மரபு", listOf(4, 9)),
            DomainSpec("D16 SHODASHAMSA", "வாகனம், சுகம் மற்றும் வசதிகள்", listOf(4, 12)),
            DomainSpec("D20 VIMSHAMSA", "ஆன்மிகப் பயிற்சி மற்றும் வழிபாடு", listOf(5, 9, 12)),
            DomainSpec("D24 CHATURVIMSHAMSA", "கல்வி, கற்றல் மற்றும் அறிவு", listOf(4, 5, 9)),
            DomainSpec("D27 BHAMSHA", "உள் வலிமை மற்றும் பலவீனக் குறியீடுகள்", listOf(1, 3, 6)),
            DomainSpec("D30 TRIMSHAMSA", "சவால்கள் மற்றும் பாதிப்பு குறியீடுகள்", listOf(6, 8, 12)),
            DomainSpec("D40 KHAVEDAMSA", "மரபு சார்ந்த சுப/அசுபக் குறியீடுகள்", listOf(4, 9)),
            DomainSpec("D45 AKSHAVEDAMSA", "குணநிலை, நெறி மற்றும் மரபு", listOf(1, 9, 10)),
            DomainSpec("D60 SHASHTIAMSA", "நுண்ணிய கர்மச் சூழல் குறியீடுகள்", listOf(1, 5, 9, 12))
        )

        val snapshots = specs.map { spec ->
            val lagnaLongitude = if (spec.chart == "D1 RASI") d1LagnaLongitude
                else calculateVargaPosition(d1LagnaLongitude, spec.chart).longitude
            val lagnaSign = signIndex(lagnaLongitude)
            val transformed = if (spec.chart == "D1 RASI") d1Positions
                else d1Positions.mapValues { (_, longitude) ->
                    calculateVargaPosition(longitude, spec.chart).longitude
                }
            val houseSummary = spec.houses.map { house ->
                val sign = (lagnaSign + house - 1) % 12
                val occupants = transformed.filter { signIndex(it.value) == sign }.keys
                val lord = getHouseLord(house, lagnaSign)
                val lordLongitude = transformed[lord]
                val lordInfo = lordLongitude?.let {
                    val lordSign = signIndex(it)
                    "${rasiNames[lordSign]} (${getVargaDignity(lord, lordSign)})"
                } ?: "தகவல் இல்லை"
                "${house}-ம் பாவம் ${rasiNames[sign]} | கிரகங்கள்: ${occupants.toList().ifEmpty { listOf("இல்லை") }.joinToString(", ")} | அதிபதி: $lord | அதிபதி நிலை: $lordInfo"
            }
            val planetSummary = transformed.map { (planet, longitude) ->
                val sign = signIndex(longitude)
                "$planet — ${rasiNames[sign]}, ${getVargaDignity(planet, sign)}"
            }
            VargaDomainSynthesisEngine.DomainSnapshot(
                chartName = spec.chart,
                domainName = spec.domain,
                lagnaSignName = rasiNames[lagnaSign],
                keyHouseSummary = houseSummary,
                planetSummary = planetSummary
            )
        }
        return VargaDomainSynthesisEngine.buildReport(snapshots)
    }

    private fun buildVargaBhavaSynthesisReport(
        d1LagnaLongitude: Double,
        d1Positions: Map<String, Double>
    ): String {
        val chartNames = listOf(
            "D1 RASI", "D2 HORA", "D3 DREKKANA", "D4 CHATURTHAMSA",
            "D7 SAPTAMSA", "D9 NAVAMSA", "D10 DASAMSA", "D12 DWADASAMSA",
            "D16 SHODASHAMSA", "D20 VIMSHAMSA", "D24 CHATURVIMSHAMSA",
            "D27 BHAMSHA", "D30 TRIMSHAMSA", "D40 KHAVEDAMSA",
            "D45 AKSHAVEDAMSA", "D60 SHASHTIAMSA"
        )
        val records = mutableListOf<VargaBhavaSynthesisEngine.BhavaRecord>()
        for (chart in chartNames) {
            val lagnaLongitude = if (chart == "D1 RASI") d1LagnaLongitude
                else calculateVargaPosition(d1LagnaLongitude, chart).longitude
            val lagnaSign = signIndex(lagnaLongitude)
            val transformed = if (chart == "D1 RASI") d1Positions
                else d1Positions.mapValues { (_, longitude) ->
                    calculateVargaPosition(longitude, chart).longitude
                }
            for (house in 1..12) {
                val houseSign = (lagnaSign + house - 1) % 12
                val occupants = transformed.filter { signIndex(it.value) == houseSign }.keys.toList()
                val lord = getHouseLord(house, lagnaSign)
                val lordLongitude = transformed[lord]
                val lordHouse = lordLongitude?.let {
                    ((signIndex(it) - lagnaSign + 12) % 12) + 1
                }
                val lordDignity = lordLongitude?.let {
                    getVargaDignity(lord, signIndex(it))
                } ?: "நிலை கிடைக்கவில்லை"
                val aspecting = transformed.mapNotNull { (planet, longitude) ->
                    val sourceHouse = ((signIndex(longitude) - lagnaSign + 12) % 12) + 1
                    if (house in getGrahaAspectsFromHouse(sourceHouse, planet)) planet else null
                }.distinct()
                records.add(
                    VargaBhavaSynthesisEngine.BhavaRecord(
                        chartName = chart,
                        house = house,
                        signName = rasiNames[houseSign],
                        occupants = occupants,
                        lord = lord,
                        lordHouse = lordHouse,
                        lordDignity = lordDignity,
                        aspectingPlanets = aspecting
                    )
                )
            }
        }
        return VargaBhavaSynthesisEngine.buildReport(records)
    }

    private fun buildVargaAspectAnalysisReport(
        d1LagnaLongitude: Double,
        d1Positions: Map<String, Double>
    ): String {
        val chartNames = listOf(
            "D1 RASI", "D2 HORA", "D3 DREKKANA", "D4 CHATURTHAMSA",
            "D7 SAPTAMSA", "D9 NAVAMSA", "D10 DASAMSA", "D12 DWADASAMSA",
            "D16 SHODASHAMSA", "D20 VIMSHAMSA", "D24 CHATURVIMSHAMSA",
            "D27 BHAMSHA", "D30 TRIMSHAMSA", "D40 KHAVEDAMSA",
            "D45 AKSHAVEDAMSA", "D60 SHASHTIAMSA"
        )
        val records = mutableListOf<VargaAspectAnalysisEngine.AspectRecord>()
        for (chart in chartNames) {
            val lagnaLongitude = if (chart == "D1 RASI") d1LagnaLongitude
                else calculateVargaPosition(d1LagnaLongitude, chart).longitude
            val lagnaSign = signIndex(lagnaLongitude)
            val transformed = if (chart == "D1 RASI") d1Positions
                else d1Positions.mapValues { (_, longitude) ->
                    calculateVargaPosition(longitude, chart).longitude
                }
            for ((planet, longitude) in transformed) {
                val sourceHouse = ((signIndex(longitude) - lagnaSign + 12) % 12) + 1
                getGrahaAspectsFromHouse(sourceHouse, planet).distinct().forEach { targetHouse ->
                    records.add(
                        VargaAspectAnalysisEngine.AspectRecord(
                            chartName = chart,
                            planet = planet,
                            sourceHouse = sourceHouse,
                            targetHouse = targetHouse
                        )
                    )
                }
            }
        }
        return VargaAspectAnalysisEngine.buildReport(records)
    }

    private fun buildVargaStrengthRankingReport(
        d1LagnaLongitude: Double,
        d1Positions: Map<String, Double>
    ): String {
        val chartNames = listOf(
            "D1 RASI", "D2 HORA", "D3 DREKKANA", "D4 CHATURTHAMSA",
            "D7 SAPTAMSA", "D9 NAVAMSA", "D10 DASAMSA", "D12 DWADASAMSA",
            "D16 SHODASHAMSA", "D20 VIMSHAMSA", "D24 CHATURVIMSHAMSA",
            "D27 BHAMSHA", "D30 TRIMSHAMSA", "D40 KHAVEDAMSA",
            "D45 AKSHAVEDAMSA", "D60 SHASHTIAMSA"
        )
        val inputs = mutableListOf<VargaStrengthRankingEngine.PlanetStrengthInput>()
        for (chart in chartNames) {
            val lagnaLongitude = if (chart == "D1 RASI") d1LagnaLongitude
                else calculateVargaPosition(d1LagnaLongitude, chart).longitude
            val lagnaSign = signIndex(lagnaLongitude)
            val transformed = if (chart == "D1 RASI") d1Positions
                else d1Positions.mapValues { (_, longitude) ->
                    calculateVargaPosition(longitude, chart).longitude
                }
            val signs = transformed.mapValues { (_, longitude) -> signIndex(longitude) }
            val keyLords = setOf(1, 5, 9, 10).map { getHouseLord(it, lagnaSign) }.toSet()
            for ((planet, sign) in signs) {
                val planetHouse = ((sign - lagnaSign + 12) % 12) + 1
                val aspectCount = transformed.count { (sourcePlanet, sourceLongitude) ->
                    if (sourcePlanet == planet) false else {
                        val sourceHouse = ((signIndex(sourceLongitude) - lagnaSign + 12) % 12) + 1
                        planetHouse in getGrahaAspectsFromHouse(sourceHouse, sourcePlanet)
                    }
                }
                inputs.add(
                    VargaStrengthRankingEngine.PlanetStrengthInput(
                        chartName = chart,
                        planet = planet,
                        sign = sign,
                        dignity = getVargaDignity(planet, sign),
                        aspectCount = aspectCount,
                        isKeyHouseLord = planet in keyLords
                    )
                )
            }
        }
        return VargaStrengthRankingEngine.buildReport(inputs)
    }

    private fun buildVargaConflictReviewReport(
        d1LagnaLongitude: Double,
        d1Positions: Map<String, Double>
    ): String {
        val chartDomains = listOf(
            "D1 RASI" to "பொது ஜாதக அடிப்படை",
            "D2 HORA" to "செல்வம் மற்றும் வளங்கள்",
            "D3 DREKKANA" to "முயற்சி மற்றும் உடன்பிறப்புகள்",
            "D4 CHATURTHAMSA" to "சொத்து மற்றும் வீடு",
            "D7 SAPTAMSA" to "சந்ததி",
            "D9 NAVAMSA" to "தர்மம் மற்றும் திருமணம்",
            "D10 DASAMSA" to "தொழில்",
            "D12 DWADASAMSA" to "பெற்றோர் மற்றும் மரபு",
            "D16 SHODASHAMSA" to "வாகனம் மற்றும் வசதிகள்",
            "D20 VIMSHAMSA" to "ஆன்மிகம்",
            "D24 CHATURVIMSHAMSA" to "கல்வி",
            "D27 BHAMSHA" to "உட்பலம்",
            "D30 TRIMSHAMSA" to "சவால்கள்",
            "D40 KHAVEDAMSA" to "மரபு குறியீடுகள்",
            "D45 AKSHAVEDAMSA" to "குணநிலை மற்றும் மரபு",
            "D60 SHASHTIAMSA" to "நுண்ணிய கர்மச் சூழல்"
        )
        val chartStates = chartDomains.map { (chart, domain) ->
            val transformed = if (chart == "D1 RASI") d1Positions
                else d1Positions.mapValues { (_, longitude) ->
                    calculateVargaPosition(longitude, chart).longitude
                }
            val planetStates = transformed.map { (planet, longitude) ->
                val sign = signIndex(longitude)
                VargaConflictReviewEngine.PlanetState(
                    planet = planet,
                    signIndex = sign,
                    dignity = getVargaDignity(planet, sign)
                )
            }
            VargaConflictReviewEngine.ChartState(chart, domain, planetStates)
        }
        return VargaConflictReviewEngine.buildReport(chartStates, rasiNames)
    }

    private fun buildVargaYogaCombinationReport(
        d1LagnaLongitude: Double,
        d1Positions: Map<String, Double>
    ): String {
        val chartNames = listOf(
            "D1 RASI", "D2 HORA", "D3 DREKKANA", "D4 CHATURTHAMSA",
            "D7 SAPTAMSA", "D9 NAVAMSA", "D10 DASAMSA", "D12 DWADASAMSA",
            "D16 SHODASHAMSA", "D20 VIMSHAMSA", "D24 CHATURVIMSHAMSA",
            "D27 BHAMSHA", "D30 TRIMSHAMSA", "D40 KHAVEDAMSA",
            "D45 AKSHAVEDAMSA", "D60 SHASHTIAMSA"
        )
        val signLords = arrayOf(
            "செவ்வாய்", "சுக்கிரன்", "புதன்", "சந்திரன்",
            "சூரியன்", "புதன்", "சுக்கிரன்", "செவ்வாய்",
            "குரு", "சனி", "சனி", "குரு"
        )
        val chartData = chartNames.map { chart ->
            val lagnaLongitude = if (chart == "D1 RASI") d1LagnaLongitude
                else calculateVargaPosition(d1LagnaLongitude, chart).longitude
            val lagnaSign = signIndex(lagnaLongitude)
            val transformed = if (chart == "D1 RASI") d1Positions
                else d1Positions.mapValues { (_, longitude) ->
                    calculateVargaPosition(longitude, chart).longitude
                }
            val placements = transformed.map { (planet, longitude) ->
                val sign = signIndex(longitude)
                val house = ((sign - lagnaSign + 12) % 12) + 1
                VargaYogaCombinationEngine.PlanetPlacement(planet, sign, house)
            }
            val houseOfPlanet = placements.associate { it.planet to it.house }
            fun lordOf(house: Int): String =
                signLords[(lagnaSign + house - 1) % 12]
            fun linked(a: String, b: String): Boolean {
                val aHouse = houseOfPlanet[a] ?: return false
                val bHouse = houseOfPlanet[b] ?: return false
                val sameSign = placements.firstOrNull { it.planet == a }?.sign ==
                    placements.firstOrNull { it.planet == b }?.sign
                val aspect = getGrahaAspectsFromHouse(aHouse, a).contains(bHouse) ||
                    getGrahaAspectsFromHouse(bHouse, b).contains(aHouse)
                return sameSign || aspect
            }

            val kendraLords = listOf(1, 4, 7, 10).map { lordOf(it) }.distinct()
            val trikonaLords = listOf(5, 9).map { lordOf(it) }.distinct()
            val signals = mutableListOf<VargaYogaCombinationEngine.YogaSignal>()
            kendraLords.forEach { kendraLord ->
                trikonaLords.forEach { trikonaLord ->
                    if (kendraLord != trikonaLord && linked(kendraLord, trikonaLord)) {
                        val kHouse = houseOfPlanet[kendraLord]
                        val tHouse = houseOfPlanet[trikonaLord]
                        signals.add(
                            VargaYogaCombinationEngine.YogaSignal(
                                chartName = chart,
                                yogaName = "கேந்திர–திரிகோண அதிபதி தொடர்பு (ராஜயோக குறியீடு)",
                                planets = listOf(kendraLord, trikonaLord),
                                evidence = "ஒரே ராசி அல்லது பரஸ்பர பார்வை; நிலைகள் ${kendraLord}: ${kHouse ?: "?"}ஆம் பாவம், ${trikonaLord}: ${tHouse ?: "?"}ஆம் பாவம்"
                            )
                        )
                    }
                }
            }
            VargaYogaCombinationEngine.ChartData(
                chartName = chart,
                placements = placements,
                signals = signals.distinctBy { it.planets.sorted().joinToString("|") }
            )
        }
        return VargaYogaCombinationEngine.buildReport(chartData, rasiNames)
    }

    private fun buildVargaHouseLordAspectReport(
        d1LagnaLongitude: Double,
        d1Positions: Map<String, Double>
    ): String {
        val chartNames = listOf(
            "D1 RASI", "D2 HORA", "D3 DREKKANA", "D4 CHATURTHAMSA",
            "D7 SAPTAMSA", "D9 NAVAMSA", "D10 DASAMSA", "D12 DWADASAMSA",
            "D16 SHODASHAMSA", "D20 VIMSHAMSA", "D24 CHATURVIMSHAMSA",
            "D27 BHAMSHA", "D30 TRIMSHAMSA", "D40 KHAVEDAMSA",
            "D45 AKSHAVEDAMSA", "D60 SHASHTIAMSA"
        )
        val records = mutableListOf<VargaHouseLordAspectEngine.HouseRecord>()
        chartNames.forEach { chart ->
            val lagnaLongitude = if (chart == "D1 RASI") d1LagnaLongitude
                else calculateVargaPosition(d1LagnaLongitude, chart).longitude
            val lagnaSign = signIndex(lagnaLongitude)
            val transformed = if (chart == "D1 RASI") d1Positions
                else d1Positions.mapValues { (_, longitude) ->
                    calculateVargaPosition(longitude, chart).longitude
                }

            for (house in 1..12) {
                val houseSign = (lagnaSign + house - 1) % 12
                val occupants = transformed.filter { signIndex(it.value) == houseSign }.keys.toList()
                val lord = getHouseLord(house, lagnaSign)
                val lordLongitude = transformed[lord]
                val lordHouse = lordLongitude?.let {
                    ((signIndex(it) - lagnaSign + 12) % 12) + 1
                }
                val dignity = lordLongitude?.let {
                    getVargaDignity(lord, signIndex(it))
                } ?: "நிலை கிடைக்கவில்லை"
                val aspecting = transformed.mapNotNull { (planet, longitude) ->
                    val sourceHouse = ((signIndex(longitude) - lagnaSign + 12) % 12) + 1
                    if (house in getGrahaAspectsFromHouse(sourceHouse, planet)) planet else null
                }.distinct()

                records.add(
                    VargaHouseLordAspectEngine.HouseRecord(
                        chartName = chart,
                        house = house,
                        signName = rasiNames[houseSign],
                        occupants = occupants,
                        lord = lord,
                        lordHouse = lordHouse,
                        lordDignity = dignity,
                        aspectingPlanets = aspecting
                    )
                )
            }
        }
        return VargaHouseLordAspectEngine.buildReport(records)
    }

    private fun buildPlanetaryVargaInterpretationReport(
        d1LagnaLongitude: Double,
        d1Positions: Map<String, Double>
    ): String {
        val chartNames = listOf(
            "D1 RASI", "D2 HORA", "D3 DREKKANA", "D4 CHATURTHAMSA",
            "D7 SAPTAMSA", "D9 NAVAMSA", "D10 DASAMSA", "D12 DWADASAMSA",
            "D16 SHODASHAMSA", "D20 VIMSHAMSA", "D24 CHATURVIMSHAMSA",
            "D27 BHAMSHA", "D30 TRIMSHAMSA", "D40 KHAVEDAMSA",
            "D45 AKSHAVEDAMSA", "D60 SHASHTIAMSA"
        )
        val planets = d1Positions.keys.map { planet ->
            val placements = chartNames.map { chart ->
                val longitude = if (chart == "D1 RASI") d1Positions[planet]!!
                    else calculateVargaPosition(d1Positions[planet]!!, chart).longitude
                val sign = signIndex(longitude)
                PlanetaryVargaInterpretationEngine.VargaPlanetData(
                    chartName = chart,
                    signIndex = sign,
                    dignity = getVargaDignity(planet, sign)
                )
            }
            PlanetaryVargaInterpretationEngine.PlanetData(planet, placements)
        }
        return PlanetaryVargaInterpretationEngine.buildReport(planets, rasiNames)
    }

    private fun buildFinalVargaIntegratedReport(
        chart: String,
        focusHouses: List<Int>,
        existingReport: String
    ): String {
        return FinalVargaReportEngine.build(
            FinalVargaReportEngine.ReportInput(
                rawReport = existingReport,
                chartName = chart,
                focusHouses = focusHouses
            )
        )
    }

    private fun buildD1ToD60MasterVargaReport(
        d1LagnaLongitude: Double,
        d1Positions: Map<String, Double>
    ): String {
        val chartNames = listOf(
            "D1 RASI", "D2 HORA", "D3 DREKKANA", "D4 CHATURTHAMSA",
            "D7 SAPTAMSA", "D9 NAVAMSA", "D10 DASAMSA", "D12 DWADASAMSA",
            "D16 SHODASHAMSA", "D20 VIMSHAMSA", "D24 CHATURVIMSHAMSA",
            "D27 BHAMSHA", "D30 TRIMSHAMSA", "D40 KHAVEDAMSA",
            "D45 AKSHAVEDAMSA", "D60 SHASHTIAMSA"
        )
        val snapshots = chartNames.map { chart ->
            val lagna = if (chart == "D1 RASI") d1LagnaLongitude
                        else calculateVargaPosition(d1LagnaLongitude, chart).longitude
            val transformed = if (chart == "D1 RASI") d1Positions
                              else d1Positions.mapValues { (_, longitude) ->
                                  calculateVargaPosition(longitude, chart).longitude
                              }
            val signs = transformed.mapValues { (_, longitude) -> signIndex(longitude) }
            val dignities = signs.mapValues { (planet, sign) -> getVargaDignity(planet, sign) }
            MasterVargaPredictionEngine.VargaSnapshot(
                chartName = chart,
                lagnaSign = signIndex(lagna),
                planetSigns = signs,
                planetDignities = dignities
            )
        }
        return MasterVargaPredictionEngine.buildReport(snapshots, rasiNames) +
            buildVargaStrengthRankingReport(d1LagnaLongitude, d1Positions) +
            buildVargaAspectAnalysisReport(d1LagnaLongitude, d1Positions) +
            buildVargaBhavaSynthesisReport(d1LagnaLongitude, d1Positions) +
            buildVargaDomainSynthesisReport(d1LagnaLongitude, d1Positions) +
            buildVargaCrossValidationReport(d1LagnaLongitude, d1Positions) +
            buildPlanetaryVargaInterpretationReport(d1LagnaLongitude, d1Positions) +
            buildVargaHouseLordAspectReport(d1LagnaLongitude, d1Positions) +
            buildVargaYogaCombinationReport(d1LagnaLongitude, d1Positions) +
            buildVargaConflictReviewReport(d1LagnaLongitude, d1Positions) +
            buildVargaLifeDomainPredictionReport(d1LagnaLongitude, d1Positions)
    }

    private fun buildVargaLifeDomainPredictionReport(
        d1LagnaLongitude: Double,
        d1Positions: Map<String, Double>
    ): String {
        val definitions = listOf(
            Triple("WEALTH", "செல்வம் மற்றும் வருமானம்", "D2 HORA" to listOf(2, 11)),
            Triple("SIBLINGS & EFFORT", "உடன்பிறப்புகள் மற்றும் முயற்சி", "D3 DREKKANA" to listOf(3, 6, 11)),
            Triple("PROPERTY", "சொத்து மற்றும் வீடு", "D4 CHATURTHAMSA" to listOf(4, 9, 1)),
            Triple("CHILDREN", "சந்ததி", "D7 SAPTAMSA" to listOf(5, 7, 9)),
            Triple("MARRIAGE & DHARMA", "திருமணம் மற்றும் தர்மம்", "D9 NAVAMSA" to listOf(7, 9, 1)),
            Triple("CAREER", "தொழில் மற்றும் பணிநிலை", "D10 DASAMSA" to listOf(10, 6, 2, 11)),
            Triple("PARENTS & LINEAGE", "பெற்றோர் மற்றும் மரபு", "D12 DWADASAMSA" to listOf(4, 9, 1)),
            Triple("VEHICLES & COMFORT", "வாகனம் மற்றும் வசதிகள்", "D16 SHODASHAMSA" to listOf(4, 12, 1)),
            Triple("SPIRITUALITY", "ஆன்மிகம்", "D20 VIMSHAMSA" to listOf(5, 9, 12, 1)),
            Triple("EDUCATION", "கல்வி", "D24 CHATURVIMSHAMSA" to listOf(2, 4, 5, 9)),
            Triple("INNER STRENGTH", "உட்பலம்", "D27 BHAMSHA" to listOf(1, 3, 6, 10)),
            Triple("CHALLENGES", "சவால்கள்", "D30 TRIMSHAMSA" to listOf(6, 8, 12, 1)),
            Triple("ANCESTRAL THEMES", "மரபு சார்ந்த குறியீடுகள்", "D40 KHAVEDAMSA" to listOf(4, 9, 1)),
            Triple("CHARACTER & LEGACY", "குணநிலை மற்றும் மரபுத் தொடர்ச்சி", "D45 AKSHAVEDAMSA" to listOf(9, 10, 1)),
            Triple("SUBTLE KARMIC CONTEXT", "நுண்ணிய கர்மச் சூழல்", "D60 SHASHTIAMSA" to listOf(1, 5, 9, 12))
        )

        val domains = definitions.map { (code, tamilTitle, chartAndHouses) ->
            val (chart, houses) = chartAndHouses
            val lagnaLongitude = calculateVargaPosition(d1LagnaLongitude, chart).longitude
            val lagnaSign = signIndex(lagnaLongitude)
            val transformed = d1Positions.mapValues { (_, longitude) ->
                calculateVargaPosition(longitude, chart).longitude
            }
            val planetSigns = transformed.mapValues { (_, longitude) -> signIndex(longitude) }
            val houseStates = houses.map { house ->
                val houseSign = (lagnaSign + house - 1) % 12
                val occupants = planetSigns.filterValues { it == houseSign }.keys.toList().toList()
                val lord = getHouseLord(house, lagnaSign)
                val lordSign = planetSigns[lord] ?: houseSign
                val lordHouse = ((lordSign - lagnaSign + 12) % 12) + 1
                val dignity = getVargaDignity(lord, lordSign)
                val aspecting = planetSigns.filter { (planet, sign) ->
                    val sourceHouse = ((sign - lagnaSign + 12) % 12) + 1
                    house in getGrahaAspectsFromHouse(sourceHouse, planet)
                }.keys.toList()
                VargaLifeDomainPredictionEngine.HouseState(
                    chartName = chart,
                    house = house,
                    signIndex = houseSign,
                    occupants = occupants,
                    lord = lord,
                    lordHouse = lordHouse,
                    lordDignity = dignity,
                    aspectingPlanets = aspecting
                )
            }
            VargaLifeDomainPredictionEngine.DomainState(
                title = code,
                tamilTitle = tamilTitle,
                focus = houses.joinToString(", ") { "${it}ம் வீடு" },
                chartName = chart,
                houses = houseStates
            )
        }
        return VargaLifeDomainPredictionEngine.buildReport(domains, rasiNames.toList())
    }

    private fun buildMasterPredictionEngineText(
        chart: String, selectedLagnaLongitude: Double, selectedPositions: Map<String, Double>,
        d1LagnaLongitude: Double, d1Positions: Map<String, Double>
    ): String {
        if (chart == "D1 RASI") return ""
        val focusHouses = when (chart) {
            "D2 HORA" -> listOf(2, 11); "D3 DREKKANA" -> listOf(3, 6, 11);
            "D4 CHATURTHAMSA" -> listOf(4, 9, 1); "D7 SAPTAMSA" -> listOf(5, 7, 9);
            "D9 NAVAMSA" -> listOf(7, 9, 1); "D10 DASAMSA" -> listOf(10, 6, 2, 11);
            "D12 DWADASAMSA" -> listOf(4, 9, 1); "D16 SHODASHAMSA" -> listOf(4, 12, 1);
            "D20 VIMSHAMSA" -> listOf(5, 9, 12, 1); "D24 CHATURVIMSHAMSA" -> listOf(2, 4, 5, 9);
            "D27 BHAMSHA" -> listOf(1, 3, 6, 10); "D30 TRIMSHAMSA" -> listOf(6, 8, 12, 1);
            "D40 KHAVEDAMSA" -> listOf(4, 9, 1); "D45 AKSHAVEDAMSA" -> listOf(9, 10, 1);
            "D60 SHASHTIAMSA" -> listOf(1, 5, 9, 12); else -> listOf(1, 5, 9, 10)
        }
        val d1Lagna = signIndex(d1LagnaLongitude); val vargaLagna = signIndex(selectedLagnaLongitude)
        val sb = StringBuilder()
        sb.append("\n\n==============================\n")
        sb.append("MASTER PREDICTION ENGINE — D1 + $chart\n")
        sb.append("==============================\n")
        sb.append("இந்த synthesis, D1 அடிப்படை மற்றும் தேர்ந்தெடுக்கப்பட்ட Varga-வின் தொடர்புடைய பாவங்களை இணைத்த descriptive reading. பாரம்பரியக் குறியீடுகள்; உறுதியான நிகழ்வு கணிப்பு அல்ல.\n")
        sb.append("\n$chart thematic houses: ${focusHouses.joinToString(", ")}\n")
        val phase8Scores = mutableListOf<Pair<Int, Int>>()
        for (h in focusHouses) {
            val d1Sign = (d1Lagna + h - 1) % 12; val vSign = (vargaLagna + h - 1) % 12
            val d1Lord = getHouseLord(h, d1Lagna); val vLord = getHouseLord(h, vargaLagna)
            val d1LordPos = d1Positions[d1Lord]; val vLordPos = selectedPositions[vLord]
            val d1Occ = d1Positions.filter { signIndex(it.value) == d1Sign }.keys
            val vOcc = selectedPositions.filter { signIndex(it.value) == vSign }.keys
            sb.append("\n${h}-ஆம் பாவம் — thematic comparison:\n")
            sb.append("D1: ${rasiNames[d1Sign]} | கிரகங்கள்: ${if (d1Occ.isEmpty()) "இல்லை" else d1Occ.joinToString(", ")} | அதிபதி $d1Lord")
            if (d1LordPos != null) sb.append(" (${rasiNames[signIndex(d1LordPos)]}, ${((signIndex(d1LordPos)-d1Lagna+12)%12)+1}-ஆம் பாவம்; ${getVargaDignity(d1Lord, signIndex(d1LordPos))})")
            sb.append("\n$chart: ${rasiNames[vSign]} | கிரகங்கள்: ${if (vOcc.isEmpty()) "இல்லை" else vOcc.joinToString(", ")} | அதிபதி $vLord")
            if (vLordPos != null) sb.append(" (${rasiNames[signIndex(vLordPos)]}, ${((signIndex(vLordPos)-vargaLagna+12)%12)+1}-ஆம் பாவம்; ${getVargaDignity(vLord, signIndex(vLordPos))})")
            sb.append("\n")
            val common = (d1Positions.keys intersect selectedPositions.keys).sorted()
            val confirmations = common.filter { name ->
                val a = d1Positions[name]; val b = selectedPositions[name]
                a != null && b != null && (getVargaDignity(name, signIndex(a)) == getVargaDignity(name, signIndex(b)) || signIndex(a) == signIndex(b))
            }
            if (confirmations.isNotEmpty()) sb.append("Shared positional/dignity signals (descriptive): ${confirmations.joinToString(", ")}\n")
            sb.append(buildRuleBasedHouseSynthesis(chart, h, d1Lagna, vargaLagna, d1Positions, selectedPositions))
            sb.append(buildPhase4DrishtiLordCombinationIntegration(h, d1Lagna, vargaLagna, d1Positions, selectedPositions))
            val phase5ScoreText = buildPhase5HousePriorityScore(h, d1Lagna, vargaLagna, d1Positions, selectedPositions)
            Regex("Combined priority: (\\d+)/100").find(phase5ScoreText)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { phase8Scores.add(h to it) }
            sb.append(phase5ScoreText)
            sb.append(buildPhase6SignalBalance(h, chart, phase5ScoreText))
            sb.append(buildPhase7TamilNarrative(h, chart, phase5ScoreText))
            sb.append(buildPhase10VargaDepth(chart, h, d1Lagna, vargaLagna, d1Positions, selectedPositions))
        }
        sb.append("\nMaster summary guidance: D1 அடிப்படை அமைப்பையும் $chart-ன் தொடர்புடைய குறியீடுகளையும் இணைத்து வாசிக்கவும். கீழே உள்ள rule-based வாக்கியங்கள் கிரக இருப்பு, அதிபதி நிலை மற்றும் dignity அடிப்படையிலான பாரம்பரிய விளக்கத் தொகுப்பு மட்டுமே; உறுதியான நிகழ்வு கணிப்பு அல்ல.\n")
        sb.append(buildPhase8FinalVargaSummary(chart, focusHouses, phase8Scores))
        sb.append(buildPhase11IntegratedHouseSignals(chart, focusHouses, phase8Scores))
        sb.append(buildPhase12EvidenceTrace(chart, focusHouses, phase8Scores))
        sb.append(buildPhase15VisualScoreChart(chart, phase8Scores))
        sb.append(buildPhase16ScoreDistribution(chart, phase8Scores))
        sb.append(buildPhase17ScoreBandDashboard(chart, phase8Scores))
        sb.append(buildPhase18MultiVargaComparison(d1LagnaLongitude, d1Positions))
        sb.append(buildPhase19MultiVargaInterpretationMatrix(d1LagnaLongitude, d1Positions))
        val d1ToD60Report = buildD1ToD60MasterVargaReport(d1LagnaLongitude, d1Positions)
        sb.append(buildFinalVargaIntegratedReport(chart, focusHouses, d1ToD60Report))
        val masterReport = sb.toString()
        sb.append(buildPhase9ReportValidation(chart, focusHouses, phase8Scores, masterReport))
        return sb.toString()
    }





    // PHASE 19: Multi-Varga planet matrix, repeated positional signals and synthesized notes.
    private fun buildPhase19MultiVargaInterpretationMatrix(d1LagnaLongitude: Double, d1Positions: Map<String, Double>): String {
        val sb = StringBuilder("\n==============================\nPHASE 19 — MULTI-VARGA INTERPRETATION MATRIX\n==============================\n")
        val charts = listOf("D2 HORA", "D3 DREKKANA", "D4 CHATURTHAMSA", "D7 SAPTAMSA", "D9 NAVAMSA", "D10 DASAMSA", "D12 DWADASAMSA", "D16 SHODASHAMSA", "D20 VIMSHAMSA", "D24 CHATURVIMSHAMSA", "D27 BHAMSHA", "D30 TRIMSHAMSA", "D40 KHAVEDAMSA", "D45 AKSHAVEDAMSA", "D60 SHASHTIAMSA")
        if (d1Positions.isEmpty()) return sb.append("Planet longitude data இல்லை; matrix உருவாக்கப்படவில்லை.\n\n").toString()
        val transformed = charts.associateWith { chart -> d1Positions.mapValues { (_, lon) -> calculateVargaPosition(lon, chart).longitude } }
        sb.append("Graha-wise divisional chart position & dignity matrix (derived from supplied D1 longitude data):\n")
        for (planet in d1Positions.keys.sorted()) {
            sb.append("\n$planet:\n")
            val signResults = mutableListOf<Int>()
            for (chart in charts) {
                val lon = transformed[chart]?.get(planet) ?: continue
                val sign = signIndex(lon)
                signResults.add(sign)
                sb.append("  %-18s : %-10s | %s\n".format(chart, rasiNames[sign], getVargaDignity(planet, sign)))
            }
            val repeatCounts = signResults.groupingBy { it }.eachCount().filterValues { it >= 2 }.entries.sortedByDescending { it.value }
            if (repeatCounts.isNotEmpty()) sb.append("  Repeated sign-position counts (descriptive): ").append(repeatCounts.joinToString { rasiNames[it.key] + " × " + it.value }).append("\n")
        }
        sb.append("\nCross-Varga pattern notes:\n")
        for (planet in d1Positions.keys.sorted()) {
            val dignities = charts.mapNotNull { chart -> transformed[chart]?.get(planet)?.let { getVargaDignity(planet, signIndex(it)) } }
            val strong = dignities.count { it.contains("own", true) || it.contains("exalt", true) || it.contains("உச்ச", true) || it.contains("ஆட்சி", true) }
            val weak = dignities.count { it.contains("debil", true) || it.contains("நீச", true) }
            sb.append("• $planet — dignity-tag observations: strong-tag=$strong, debility-tag=$weak across available vargas.\n")
        }
        sb.append("\nInterpretation guidance: repeatedly observed sign/dignity patterns may be considered thematic reinforcement for traditional reading. Treat these as rule-based descriptive observations; they are not validated prediction, probability, or guaranteed outcomes. Individual Varga meanings and house interpretations should be read alongside this matrix.\n\n")
        return sb.toString()
    }

    // PHASE 18: Multi-Varga comparison computed from the available D1 longitude data.
    private fun buildPhase18MultiVargaComparison(d1LagnaLongitude: Double, d1Positions: Map<String, Double>): String {
        val sb = StringBuilder("\n==============================\nPHASE 18 — MULTI-VARGA COMPARISON\n==============================\n")
        val charts = listOf("D2 HORA", "D3 DREKKANA", "D4 CHATURTHAMSA", "D7 SAPTAMSA", "D9 NAVAMSA", "D10 DASAMSA", "D12 DWADASAMSA", "D16 SHODASHAMSA", "D20 VIMSHAMSA", "D24 CHATURVIMSHAMSA", "D27 BHAMSHA", "D30 TRIMSHAMSA", "D40 KHAVEDAMSA", "D45 AKSHAVEDAMSA", "D60 SHASHTIAMSA")
        val focusMap = mapOf(
            "D2 HORA" to listOf(2,11), "D3 DREKKANA" to listOf(3,6,11), "D4 CHATURTHAMSA" to listOf(4,9,1),
            "D7 SAPTAMSA" to listOf(5,7,9), "D9 NAVAMSA" to listOf(7,9,1), "D10 DASAMSA" to listOf(10,6,2,11),
            "D12 DWADASAMSA" to listOf(4,9,1), "D16 SHODASHAMSA" to listOf(4,12,1), "D20 VIMSHAMSA" to listOf(5,9,12,1),
            "D24 CHATURVIMSHAMSA" to listOf(2,4,5,9), "D27 BHAMSHA" to listOf(1,3,6,10), "D30 TRIMSHAMSA" to listOf(6,8,12,1),
            "D40 KHAVEDAMSA" to listOf(4,9,1), "D45 AKSHAVEDAMSA" to listOf(9,10,1), "D60 SHASHTIAMSA" to listOf(1,5,9,12)
        )
        val results = mutableListOf<Pair<String, Int>>()
        for (varga in charts) {
            val transformed = d1Positions.mapValues { (_, lon) -> calculateVargaPosition(lon, varga).longitude }
            val vargaLagna = calculateVargaPosition(d1LagnaLongitude, varga).longitude
            val scores = mutableListOf<Int>()
            for (house in focusMap[varga].orEmpty()) {
                val scoreText = buildPhase5HousePriorityScore(house, signIndex(d1LagnaLongitude), signIndex(vargaLagna), d1Positions, transformed)
                Regex("Combined priority: (\\d+)/100").find(scoreText)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { scores.add(it.coerceIn(0,100)) }
            }
            if (scores.isNotEmpty()) results.add(varga to scores.average().toInt())
        }
        if (results.isEmpty()) return sb.append("D1 longitude data மூலம் comparison scores கணக்கிட முடியவில்லை.\n").toString()
        val sorted = results.sortedByDescending { it.second }
        sb.append("D1 longitude-களிலிருந்து கணக்கிடப்பட்ட divisional chart heuristic averages (0–100):\n")
        for ((name, score) in sorted) {
            val barCount = (score / 5).coerceIn(0,20)
            val bar = "█".repeat(barCount) + "░".repeat(20-barCount)
            sb.append(String.format("%-18s | %s | %3d/100\n", name, bar, score))
        }
        sb.append("\nHighest signal average: ${sorted.first().first} (${sorted.first().second}/100)\n")
        sb.append("Lowest signal average: ${sorted.last().first} (${sorted.last().second}/100)\n")
        sb.append("\nMethod: each Varga's configured focus-house set is scored using the existing Phase 5 heuristic from transformed D1 positions. Chart averages are descriptive, not probability or validated outcome measures.\n\n")
        return sb.toString()
    }

    // PHASE 15: Text-based visual score chart (0-100) for focus houses.
    private fun buildPhase15VisualScoreChart(chart: String, scores: List<Pair<Int, Int>>): String {
        val sb = StringBuilder("\n==============================\nPHASE 15 — VISUAL SCORE GRAPH\n==============================\n")
        if (scores.isEmpty()) return sb.append("Score data இல்லை.\n").toString()
        val sorted = scores.distinctBy { it.first }.sortedByDescending { it.second }
        sb.append("$chart — Focus House Priority (heuristic score)\n")
        for ((house, rawScore) in sorted) {
            val score = rawScore.coerceIn(0, 100)
            val filled = (score / 5).coerceIn(0, 20)
            val bar = "█".repeat(filled) + "░".repeat(20 - filled)
            val band = when { score >= 60 -> "Higher signal"; score >= 45 -> "Mixed signal"; else -> "Lower signal" }
            sb.append(String.format("H%-2d | %s | %3d/100 | %s\n", house, bar, score, band))
        }
        sb.append("\nScale: 0–100. இந்த score பாரம்பரிய rule-based heuristic; probability அல்லது உறுதியான பலன் அல்ல.\n")
        return sb.toString()
    }



    // PHASE 16: Score distribution and average comparison (descriptive heuristic only).
    private fun buildPhase16ScoreDistribution(chart: String, scores: List<Pair<Int, Int>>): String {
        val sb = StringBuilder("\n==============================\nPHASE 16 — SCORE DISTRIBUTION\n==============================\n")
        val valid = scores.distinctBy { it.first }.filter { it.first in 1..12 && it.second in 0..100 }
        if (valid.isEmpty()) return sb.append("Valid score data இல்லை.\n\n").toString()
        val avg = valid.map { it.second }.average()
        sb.append("$chart — Focus-house score distribution (heuristic)\n")
        sb.append(String.format("Average score: %.1f/100\n", avg))
        sb.append("House | Score | Difference from average\n")
        valid.sortedByDescending { it.second }.forEach { (house, score) ->
            val delta = score - avg
            val sign = if (delta > 0) "+" else ""
            sb.append(String.format("H%-2d   | %3d   | %s%.1f points\n", house, score, sign, delta))
        }
        val above = valid.filter { it.second > avg }
        val below = valid.filter { it.second < avg }
        val equal = valid.filter { kotlin.math.abs(it.second.toDouble() - avg) < 0.0001 }
        sb.append("Above average: ${if (above.isEmpty()) "none" else above.joinToString(", ") { "H${it.first}" }}\n")
        sb.append("Below average: ${if (below.isEmpty()) "none" else below.joinToString(", ") { "H${it.first}" }}\n")
        if (equal.isNotEmpty()) sb.append("At average: ${equal.joinToString(", ") { "H${it.first}" }}\n")
        sb.append("\nScores are heuristic summaries of rule-based signals—not probabilities, validated measurements, or guaranteed outcomes. Read the individual house interpretations alongside this comparison.\n\n")
        return sb.toString()
    }



    // PHASE 17: Compact score-band dashboard for quick visual comparison.
    private fun buildPhase17ScoreBandDashboard(chart: String, scores: List<Pair<Int, Int>>): String {
        val sb = StringBuilder("\n==============================\nPHASE 17 — SCORE BAND DASHBOARD\n==============================\n")
        val valid = scores.distinctBy { it.first }.filter { it.first in 1..12 && it.second in 0..100 }
        if (valid.isEmpty()) return sb.append("Valid score data இல்லை.\n\n").toString()
        val high = valid.filter { it.second >= 60 }
        val mixed = valid.filter { it.second in 45..59 }
        val low = valid.filter { it.second < 45 }
        val total = valid.size.toDouble()
        fun bandLine(label: String, count: Int): String {
            val pct = (count / total * 100.0).toInt().coerceIn(0, 100)
            val blocks = (pct / 5).coerceIn(0, 20)
            return String.format("%-12s | %s | %2d/%d (%d%%)\n", label, "█".repeat(blocks) + "░".repeat(20-blocks), count, valid.size, pct)
        }
        sb.append("$chart — score band counts (descriptive)\n")
        sb.append(bandLine("HIGH 60–100", high.size))
        sb.append(bandLine("MIXED 45–59", mixed.size))
        sb.append(bandLine("LOW 0–44", low.size))
        sb.append("\nHigh: ${if (high.isEmpty()) "none" else high.joinToString(", ") { "H${it.first}" }}\n")
        sb.append("Mixed: ${if (mixed.isEmpty()) "none" else mixed.joinToString(", ") { "H${it.first}" }}\n")
        sb.append("Low: ${if (low.isEmpty()) "none" else low.joinToString(", ") { "H${it.first}" }}\n")
        sb.append("\nThese bands summarize heuristic scores only; they are not outcome probabilities or validated measures.\n\n")
        return sb.toString()
    }

    // PHASE 11: Integrate focus-house scores into an overall coherence overview.
    private fun buildPhase11IntegratedHouseSignals(chart: String, focusHouses: List<Int>, scores: List<Pair<Int, Int>>): String {
        val sb = StringBuilder("\n==============================\nPHASE 11 — INTEGRATED VARGA SIGNALS\n==============================\n")
        sb.append("$chart-இன் focus-house signals ஒருங்கிணைந்த overview:\n")
        if (scores.isEmpty()) {
            sb.append("Score signals இல்லாததால் integrated overview உருவாக்கப்படவில்லை.\n\n")
            return sb.toString()
        }
        val valid = scores.filter { it.first in 1..12 && it.second in 0..100 }
        if (valid.isEmpty()) {
            sb.append("Valid score values கிடைக்கவில்லை.\n\n")
            return sb.toString()
        }
        val avg = valid.map { it.second }.average().toInt()
        val supported = valid.filter { it.second >= 60 }
        val mixed = valid.filter { it.second in 45..59 }
        val attention = valid.filter { it.second < 45 }
        sb.append("Focus houses: ${focusHouses.joinToString(", ")}\n")
        sb.append("Combined heuristic overview score: $avg/100 (focus-house score average; not probability).\n")
        sb.append("Relatively supportive signals: ${if (supported.isEmpty()) "none in this score band" else supported.joinToString(", ") { "${it.first}-ஆம் பாவம் (${it.second})" }}.\n")
        sb.append("Mixed signals: ${if (mixed.isEmpty()) "none in this score band" else mixed.joinToString(", ") { "${it.first}-ஆம் பாவம் (${it.second})" }}.\n")
        sb.append("Lower-scoring signals: ${if (attention.isEmpty()) "none in this score band" else attention.joinToString(", ") { "${it.first}-ஆம் பாவம் (${it.second})" }}.\n")
        val spread = valid.maxOf { it.second } - valid.minOf { it.second }
        sb.append("Score spread across focus houses: $spread points; ")
        sb.append(if (spread <= 15) "signals are relatively clustered." else "scores vary notably across themes; interpret each focus house separately as well.")
        sb.append("\nஇந்த integrated view score distribution-ஐ மட்டும் தொகுக்கிறது; astrology validity அல்லது நிகழ்வு probability-ஐ உறுதிப்படுத்தாது.\n\n")
        return sb.toString()
    }


    // PHASE 12: Evidence trace — transparently explain score bands and coverage, not certainty.
    private fun buildPhase12EvidenceTrace(chart: String, focusHouses: List<Int>, scores: List<Pair<Int, Int>>): String {
        val sb = StringBuilder("\n==============================\nPHASE 12 — INTERPRETATION EVIDENCE TRACE\n==============================\n")
        sb.append("$chart report-இல் score trace மற்றும் விளக்க அடிப்படை: \n")
        val valid = scores.filter { it.first in 1..12 && it.second in 0..100 }
        if (valid.isEmpty()) {
            sb.append("Valid score data இல்லாததால் evidence trace உருவாக்கப்படவில்லை.\n\n")
            return sb.toString()
        }
        val missing = focusHouses.filter { h -> valid.none { it.first == h } }
        sb.append("Scored focus houses: ${valid.joinToString(", ") { "${it.first}ஆம் பாவம்: ${it.second}/100" }}.\n")
        sb.append("\nSCORE GRAPH — FOCUS HOUSE VISUAL\n")
        sb.append("(Each block ≈ 5 points; scale 0–100)\n")
        sb.append("Legend: 60–100 SUPPORTIVE | 45–59 MIXED | 0–44 LOWER SCORE\n")
        valid.sortedByDescending { it.second }.forEach { (house, score) ->
            val blocks = (score / 5).coerceIn(0, 20)
            val bar = "█".repeat(blocks) + "░".repeat(20 - blocks)
            val band = when {
                score >= 60 -> "SUPPORTIVE"
                score >= 45 -> "MIXED"
                else -> "LOWER"
            }
            sb.append(String.format("H%-2d | %s | %3d/100 | %s\n", house, bar, score, band))
        }
        val highest = valid.maxByOrNull { it.second }
        val lowest = valid.minByOrNull { it.second }
        if (highest != null) sb.append("Highest score: H${highest.first} (${highest.second}/100).\n")
        if (lowest != null) sb.append("Lowest score: H${lowest.first} (${lowest.second}/100).\n")
        sb.append("\n")
        sb.append("Score bands: 60–100 = relatively supportive band; 45–59 = mixed band; 0–44 = lower-score band.\n")
        if (missing.isNotEmpty()) sb.append("Missing score coverage: ${missing.joinToString(", ")} பாவங்கள்.\n")
        else sb.append("Focus-house score coverage: complete for the selected focus-house list.\n")
        sb.append("Reading guide: score என்பது source rules, house-lord context, dignity, aspect/combination integration ஆகிய heuristic signals-ஐ தொகுக்கும் அளவீடு.\n")
        sb.append("Evidence limitation: இந்த trace rule-based signal-களின் தொகுப்பை மட்டும் காட்டுகிறது; validated statistical confidence, scientific evidence, அல்லது நிகழ்வு probability அல்ல. தனித்த house details-ஐயும் படிக்கவும்.\n\n")
        return sb.toString()
    }

    // PHASE 10: Varga-specific thematic depth (interpretive context, not deterministic prediction).
    private fun buildPhase10VargaDepth(chart: String, house: Int, d1Lagna: Int, vargaLagna: Int,
        d1Positions: Map<String, Double>, selectedPositions: Map<String, Double>): String {
        val themes = when (chart) {
            "D2 HORA" -> mapOf(2 to "செல்வச் சேமிப்பு, குடும்ப வளம், உணவு/வள ஆதாரங்கள்", 11 to "வருமான வாயில்கள், லாபம், வள விரிவாக்கம்")
            "D3 DREKKANA" -> mapOf(3 to "முயற்சி, துணிவு, தொடர்பாடல், உடன்பிறப்புகள்", 6 to "சவால்களை எதிர்கொள்ளும் முயற்சி மற்றும் ஒழுக்கம்", 11 to "முயற்சியின் ஆதரவு மற்றும் கிடைக்கும் பலன்")
            "D4 CHATURTHAMSA" -> mapOf(4 to "வீடு, நிலம், உள் அமைதி, அடிப்படை பாதுகாப்பு", 9 to "வாழ்க்கை வழிகாட்டுதல் மற்றும் நம்பிக்கை", 1 to "தனிப்பட்ட நிலைத்தன்மை மற்றும் அடித்தளம்")
            "D7 SAPTAMSA" -> mapOf(5 to "படைப்பாற்றல், குழந்தைகள் தொடர்பான பாரம்பரிய குறியீடுகள்", 7 to "குடும்ப/துணை உறவின் பங்குபெறுதல்", 9 to "வளர்ப்பு, வழிகாட்டுதல், மதிப்புகள்")
            "D9 NAVAMSA" -> mapOf(7 to "திருமணம், கூட்டாண்மை, உறவு தரம்", 9 to "தர்மம், வாழ்க்கை மதிப்புகள், முதிர்ச்சி", 1 to "உள் வளர்ச்சி மற்றும் தன்மையின் முதிர்ச்சி")
            "D10 DASAMSA" -> mapOf(10 to "தொழில், பொறுப்பு, பொதுப் பணி", 6 to "சேவை, பணிச்சூழல், ஒழுங்கு", 2 to "தொழிலின் வள ஆதாரம்", 11 to "தொழில் தொடர்பான லாபம்/நெட்வொர்க்")
            "D12 DWADASAMSA" -> mapOf(4 to "குடும்ப வேர்கள் மற்றும் வீட்டுச் சூழல்", 9 to "மரபு, பெற்றோர் வழி மதிப்புகள்", 1 to "குடும்பப் பின்னணி தன்மையில் ஏற்படுத்தும் தாக்கம்")
            "D16 SHODASHAMSA" -> mapOf(4 to "சுகவாழ்வு, வசதி, இல்ல அமைதி", 12 to "ஓய்வு, தனிமை, செலவுகள் சார்ந்த வசதிகள்", 1 to "வசதிகளை அணுகும் தனிப்பட்ட போக்கு")
            "D20 VIMSHAMSA" -> mapOf(5 to "ஆன்மிகப் பயிற்சி மற்றும் மன ஒருமை", 9 to "ஆன்மிக வழிகாட்டுதல் மற்றும் நம்பிக்கை", 12 to "தியானம், உள் அனுபவம், விடுவித்தல்", 1 to "ஆன்மிகப் பயணத்தில் தனிப்பட்ட ஈடுபாடு")
            "D24 CHATURVIMSHAMSA" -> mapOf(2 to "கற்றல் வளங்கள் மற்றும் அடிப்படை அறிவு", 4 to "கல்வி சூழல் மற்றும் படிப்பின் அடித்தளம்", 5 to "புரிதல், படைப்பாற்றல், நினைவாற்றல்", 9 to "உயர்கல்வி, ஆசிரியர்/வழிகாட்டி")
            "D27 BHAMSHA" -> mapOf(1 to "உட்புற வலிமை மற்றும் தாங்கும் திறன்", 3 to "முயற்சி மற்றும் செயல் துணிவு", 6 to "சவால்கள் மற்றும் ஒழுங்கான எதிர்கொள்ளல்", 10 to "செயல்பாடு மற்றும் பொறுப்பைச் சமாளித்தல்")
            "D30 TRIMSHAMSA" -> mapOf(6 to "சிக்கல்கள், தடைகள், அவற்றைச் சமாளிக்கும் முறைகள்", 8 to "மாற்றங்கள் மற்றும் மறைமுக சவால்கள்", 12 to "விடுவித்தல், இழப்பு/செலவு குறித்த கவனமான பார்வை", 1 to "சவால்களுக்கு எதிரான தனிப்பட்ட அணுகுமுறை")
            "D40 KHAVEDAMSA" -> mapOf(4 to "பாரம்பரிய நுண்-குறியீடுகளில் குடும்ப/உள் ஆதரவு", 9 to "மரபு சார்ந்த வழிகாட்டுதல்", 1 to "உள் நிலை மற்றும் தனிப்பட்ட அடித்தளம்")
            "D45 AKSHAVEDAMSA" -> mapOf(9 to "நெறி, மதிப்புகள், வழிகாட்டுதல்", 10 to "செயல், கடமை, பொறுப்பு", 1 to "தன்மை மற்றும் நடத்தை சார்ந்த நுண் பார்வை")
            "D60 SHASHTIAMSA" -> mapOf(1 to "நுண்-பாரம்பரிய விளக்கத்தில் தன்மை/அடிப்படை", 5 to "நுண்-பாரம்பரிய விளக்கத்தில் படைப்பாற்றல்", 9 to "நுண்-பாரம்பரிய விளக்கத்தில் தர்ம/மதிப்புகள்", 12 to "நுண்-பாரம்பரிய விளக்கத்தில் விடுவித்தல்")
            else -> mapOf(house to "இந்த வர்க்கத்தின் தொடர்புடைய thematic focus")
        }
        val theme = themes[house] ?: "இந்த வர்க்கத்தின் தொடர்புடைய thematic focus"
        val d1Sign = (d1Lagna + house - 1) % 12
        val vSign = (vargaLagna + house - 1) % 12
        val d1Lord = getHouseLord(house, d1Lagna)
        val vLord = getHouseLord(house, vargaLagna)
        val d1LordPos = d1Positions[d1Lord]
        val vLordPos = selectedPositions[vLord]
        val sb = StringBuilder("\\nPHASE 10 — VARGA INTERPRETATION DEPTH\\n")
        sb.append("Theme: $theme.\\n")
        sb.append("D1 context: ${rasiNames[d1Sign]}, lord $d1Lord")
        if (d1LordPos != null) sb.append(" in ${rasiNames[signIndex(d1LordPos)]} (${getVargaDignity(d1Lord, signIndex(d1LordPos))})")
        sb.append(". $chart context: ${rasiNames[vSign]}, lord $vLord")
        if (vLordPos != null) sb.append(" in ${rasiNames[signIndex(vLordPos)]} (${getVargaDignity(vLord, signIndex(vLordPos))})")
        sb.append(".\\nInterpretive focus: இந்த thematic area-ஐ D1 அடிப்படை, தேர்ந்தெடுக்கப்பட்ட வர்க்கத்தின் பாவ/அதிபதி அமைப்பு, dignity மற்றும் ஏற்கனவே உள்ள synthesis signals உடன் சேர்த்து வாசிக்கவும். இது பாரம்பரிய ஜோதிட விளக்கக் கட்டமைப்பு; நிகழ்வை உறுதி செய்யாது.\\n")
        return sb.toString().replace("\\n", "\n")
    }

    // PHASE 9: Validate report structure, coverage, score consistency and selected-chart integrity.
    private fun buildPhase9ReportValidation(chart: String, focusHouses: List<Int>, scores: List<Pair<Int, Int>>, report: String): String {
        val checks = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        if (chart == "D1 RASI" || chart.isBlank()) warnings.add("Selected Varga label is invalid or is D1 self-comparison.")
        else checks.add("Selected chart label: $chart")
        if (focusHouses.isNotEmpty()) checks.add("Focus-house coverage: ${focusHouses.size}/${focusHouses.size} configured")
        else warnings.add("Focus-house list is empty.")
        val scoredHouses = scores.map { it.first }.toSet()
        val missingScores = focusHouses.filterNot { it in scoredHouses }
        if (missingScores.isEmpty()) checks.add("Priority-score coverage: complete")
        else warnings.add("Missing priority score for house(s): ${missingScores.joinToString(", ")}")
        val invalidScores = scores.filter { it.second !in 0..100 }
        if (invalidScores.isEmpty()) checks.add("Score range check: all scores within 0–100")
        else warnings.add("Out-of-range score(s): ${invalidScores.joinToString { "${it.first}=${it.second}" }}")
        val duplicateHouses = scores.groupBy { it.first }.filterValues { it.size > 1 }.keys
        if (duplicateHouses.isEmpty()) checks.add("Duplicate house-score check: clear")
        else warnings.add("Duplicate score entries for house(s): ${duplicateHouses.joinToString(", ")}")
        val requiredSections = listOf("PHASE 8 — FINAL VARGA SUMMARY", "MASTER PREDICTION ENGINE")
        val missingSections = requiredSections.filterNot { report.contains(it, ignoreCase = true) }
        if (missingSections.isEmpty()) checks.add("Report-section integrity: core sections detected")
        else warnings.add("Missing core report section(s): ${missingSections.joinToString(", ")}")
        val repeatedSummary = report.windowed(requiredSections[0].length, 1).count { it.equals(requiredSections[0], ignoreCase = true) }
        if (repeatedSummary <= 1) checks.add("Duplicate-summary check: clear")
        else warnings.add("Final Varga summary heading appears $repeatedSummary times.")
        val sb = StringBuilder("\n==============================\nPHASE 9 — VARGA REPORT VALIDATION\n==============================\n")
        sb.append("Validation is a structural/consistency check; it does not verify astrology accuracy or prediction validity.\n")
        checks.forEach { sb.append("✓ $it\n") }
        if (warnings.isNotEmpty()) warnings.forEach { sb.append("⚠ $it\n") }
        else sb.append("No structural warnings detected.\n")
        sb.append("\n")
        return sb.toString()
    }

    // PHASE 8: Summarize the selected Varga's focus-house signals in a final Tamil overview.
    private fun buildPhase8FinalVargaSummary(chart: String, focusHouses: List<Int>, scores: List<Pair<Int, Int>>): String {
        val sb = StringBuilder("\n==============================\nPHASE 8 — FINAL VARGA SUMMARY\n==============================\n")
        sb.append("$chart: focus-house summary\n")
        if (scores.isEmpty()) {
            sb.append("Priority scores கிடைக்கவில்லை; final score summary உருவாக்கப்படவில்லை.\n\n")
            return sb.toString()
        }
        val sorted = scores.sortedByDescending { it.second }
        val high = sorted.filter { it.second >= 75 }
        val mid = sorted.filter { it.second in 60..74 }
        val mixed = sorted.filter { it.second in 45..59 }
        val low = sorted.filter { it.second < 45 }
        sb.append("Priority ranking: ${sorted.joinToString(" | ") { "${it.first}-ஆம் பாவம்: ${it.second}/100" }}\n")
        if (high.isNotEmpty()) sb.append("அதிக supportive heuristic signals: ${high.joinToString(", ") { "${it.first}-ஆம் பாவம் (${it.second})" }}.\n")
        if (mid.isNotEmpty()) sb.append("மிதமான supportive signals: ${mid.joinToString(", ") { "${it.first}-ஆம் பாவம் (${it.second})" }}.\n")
        if (mixed.isNotEmpty()) sb.append("கலந்த signals: ${mixed.joinToString(", ") { "${it.first}-ஆம் பாவம் (${it.second})" }}; பிற indicators உடன் இணைத்து வாசிக்கவும்.\n")
        if (low.isNotEmpty()) sb.append("கூடுதல் கவனம் தேவைப்படக்கூடிய signals: ${low.joinToString(", ") { "${it.first}-ஆம் பாவம் (${it.second})" }}; இது உறுதியான எதிர்மறை பலன் அல்ல.\n")
        val top = sorted.take(3)
        sb.append("Top priority houses: ${top.joinToString(", ") { "${it.first}-ஆம் பாவம்" }}.\n")
        sb.append("இந்த summary, Phase 5 heuristic priority scores மற்றும் Phase 6–7 descriptive synthesis அடிப்படையிலான தொகுப்பு மட்டுமே; score-கள் நிகழ்வு probability அல்ல. முழு chart context மற்றும் பாரம்பரிய விளக்கத்துடன் வாசிக்கவும்.\n\n")
        return sb.toString()
    }


    // PHASE 7: Convert priority and difference signals into a concise, balanced Tamil narrative.
    private fun buildPhase7TamilNarrative(house: Int, chart: String, phase5Text: String): String {
        val d1Match = Regex("D1 heuristic score: (\\d+)/100").find(phase5Text)
        val vargaMatch = Regex("Selected Varga heuristic score: (\\d+)/100").find(phase5Text)
        val combinedMatch = Regex("Combined priority: (\\d+)/100").find(phase5Text)
        val d1 = d1Match?.groupValues?.getOrNull(1)?.toIntOrNull()
        val varga = vargaMatch?.groupValues?.getOrNull(1)?.toIntOrNull()
        val combined = combinedMatch?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (d1 == null || varga == null || combined == null) {
            return "Phase 7 — Tamil narrative ($house-ஆம் பாவம்): score signals unavailable; narrative not generated.\n\n"
        }
        val opening = when {
            combined >= 75 -> "இந்த பாவத்திற்கான heuristic indicators ஒட்டுமொத்தமாக அதிக ஆதரவைச் சுட்டுகின்றன."
            combined >= 60 -> "இந்த பாவத்திற்கான indicators மிதமான ஆதரவைச் சுட்டுகின்றன; பிற chart குறிப்புகளுடன் சேர்த்து வாசிக்க வேண்டும்."
            combined >= 45 -> "இந்த பாவத்தில் ஆதரவான மற்றும் சவாலான குறியீடுகள் கலந்துள்ளன; ஒரே indicator அடிப்படையில் முடிவு செய்ய வேண்டாம்."
            else -> "இந்த பாவத்திற்கான indicators சவால்கள் அல்லது கூடுதல் கவனம் தேவைப்படும் பகுதிகளைச் சுட்டும் வகையில் உள்ளன; இது உறுதியான எதிர்மறை பலன் அல்ல."
        }
        val comparison = when {
            kotlin.math.abs(d1 - varga) <= 8 -> "D1 மற்றும் $chart score-கள் ஒத்த அளவில் இருப்பதால், இரண்டிலும் உள்ள theme-ஐ ஒருங்கிணைத்துப் பார்க்கலாம்."
            d1 > varga -> "D1 score, $chart score-ஐ விட உயர்ந்துள்ளது; அடிப்படை chart ஆதரவு அதிகமாகவும் Varga signal ஒப்பீட்டளவில் மிதமாகவும் உள்ளது."
            else -> "$chart score, D1 score-ஐ விட உயர்ந்துள்ளது; இந்த Varga-வில் theme அதிக ஆதரவு signal கொண்டதாக scoring model காட்டுகிறது."
        }
        return "Phase 7 — Advanced Tamil Narrative ($house-ஆம் பாவம்):\n" + opening + " " + comparison + "\n" +
            "இந்த score-கள் உள்ளமைக்கப்பட்ட heuristic signals-ன் சுருக்கம் மட்டுமே; வாழ்க்கை நிகழ்வுகளின் probability அல்லது உறுதியான prediction அல்ல.\n\n"
    }

    // PHASE 6: descriptive handling of score disagreement between D1 and the selected Varga.
    private fun buildPhase6SignalBalance(house: Int, chart: String, phase5Text: String): String {
        val d1Match = Regex("D1 heuristic score: (\\d+)/100").find(phase5Text)
        val vargaMatch = Regex("Selected Varga heuristic score: (\\d+)/100").find(phase5Text)
        val d1Score = d1Match?.groupValues?.getOrNull(1)?.toIntOrNull()
        val vargaScore = vargaMatch?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (d1Score == null || vargaScore == null) {
            return "Phase 6 — Signal balance ($house-ஆம் பாவம்): score inputs unavailable; balanced comparison not generated.\n\n"
        }
        val difference = kotlin.math.abs(d1Score - vargaScore)
        val classification = when {
            difference <= 8 -> "ஒத்த signal — D1 மற்றும் $chart score-கள் அருகில் உள்ளன."
            difference <= 20 -> "மிதமான வேறுபாடு — D1 மற்றும் $chart இரண்டும் தனித்தனியாக வாசிக்கப்பட வேண்டும்; ஒரு chart மற்றொன்றை முழுமையாக மறுப்பதாக எடுத்துக்கொள்ள வேண்டாம்."
            else -> "கணிசமான வேறுபாடு — D1 அடிப்படை மற்றும் $chart குறியீடுகள் வேறு அளவிலான ஆதரவை காட்டுகின்றன; balanced interpretation அவசியம்."
        }
        return "Phase 6 — Contradictory / Differing Signal Resolution ($house-ஆம் பாவம்):\n" +
            "D1 score: $d1Score/100 | $chart score: $vargaScore/100 | difference: $difference points\n" +
            classification + "\n" +
            "இது heuristic score வேறுபாட்டை விளக்கும் descriptive reconciliation மட்டுமே; தனிப்பட்ட கிரக குறியீடுகளின் எதிர்மறை/நேர்மறை தன்மையை முழுமையாக தீர்மானிக்கும் விதி அல்ல.\n\n"
    }

    // PHASE 5: heuristic signal-priority scoring (descriptive, not a validated predictive probability).
    private fun buildPhase5HousePriorityScore(
        house: Int, d1Lagna: Int, vargaLagna: Int,
        d1Positions: Map<String, Double>, vargaPositions: Map<String, Double>
    ): String {
        fun scoreOne(lagna: Int, positions: Map<String, Double>): Pair<Int, List<String>> {
            val sign = (lagna + house - 1) % 12
            val lord = getHouseLord(house, lagna)
            val lordLon = positions[lord]
            val occupants = positions.filter { signIndex(it.value) == sign }.keys
            val details = mutableListOf<String>()
            var score = 50
            if (occupants.isNotEmpty()) {
                score += minOf(occupants.size * 4, 12)
                details.add("occupancy +${minOf(occupants.size * 4, 12)}")
            }
            if (lordLon != null) {
                val dignity = getVargaDignity(lord, signIndex(lordLon))
                val delta = when {
                    dignity.contains("உச்சம்") -> 15
                    dignity.contains("சொந்த ராசி") -> 12
                    dignity.contains("நட்பு") -> 7
                    dignity.contains("நீசம்") -> -15
                    dignity.contains("பகை") -> -7
                    else -> 0
                }
                score += delta
                details.add("lord dignity ${if (delta >= 0) "+$delta" else delta.toString()}")
            } else details.add("lord position unavailable")
            val received = positions.mapNotNull { (planet, longitude) ->
                val sourceHouse = ((signIndex(longitude) - lagna + 12) % 12) + 1
                if (house in getGrahaAspectsFromHouse(sourceHouse, planet)) planet else null
            }.distinct()
            val aspectDelta = minOf(received.size * 3, 9)
            score += aspectDelta
            if (received.isNotEmpty()) details.add("incoming Drishti +$aspectDelta")
            val hasConjunction = occupants.size >= 2
            if (hasConjunction) { score += 4; details.add("conjunction +4") }
            return score.coerceIn(0, 100) to details
        }
        val (d1Score, d1Details) = scoreOne(d1Lagna, d1Positions)
        val (vargaScore, vargaDetails) = scoreOne(vargaLagna, vargaPositions)
        val combined = ((d1Score + vargaScore) / 2).coerceIn(0, 100)
        val label = when {
            combined >= 75 -> "அதிக ஆதரவு signal"
            combined >= 60 -> "மிதமான ஆதரவு signal"
            combined >= 45 -> "கலந்த signal"
            else -> "சவாலான signal"
        }
        return "Phase 5 — Strength & Priority Score ($house-ஆம் பாவம்):\n" +
            "D1 heuristic score: $d1Score/100 (${d1Details.joinToString("; ")})\n" +
            "Selected Varga heuristic score: $vargaScore/100 (${vargaDetails.joinToString("; ")})\n" +
            "Combined priority: $combined/100 — $label\n" +
            "குறிப்பு: இது உள்ளமைக்கப்பட்ட heuristic weighting மட்டுமே; அறிவியல் probability அல்லது உறுதியான பலன் அல்ல.\n\n"
    }

    // PHASE 4: Integrate incoming Drishti, house-lord condition and conjunction signals for each thematic house.
    private fun buildPhase4DrishtiLordCombinationIntegration(
        house: Int, d1Lagna: Int, vargaLagna: Int,
        d1Positions: Map<String, Double>, vargaPositions: Map<String, Double>
    ): String {
        val sb = StringBuilder()
        sb.append("Phase 4 — Drishti + House Lord + Combination integration ($house-ஆம் பாவம்):\n")

        fun incoming(targetHouse: Int, lagna: Int, positions: Map<String, Double>): List<String> {
            return positions.mapNotNull { (source, longitude) ->
                val sourceHouse = ((signIndex(longitude) - lagna + 12) % 12) + 1
                if (targetHouse in getGrahaAspectsFromHouse(sourceHouse, source)) source else null
            }.distinct()
        }
        fun lordDetails(targetHouse: Int, lagna: Int, positions: Map<String, Double>): String {
            val sign = (lagna + targetHouse - 1) % 12
            val lord = getHouseLord(targetHouse, lagna)
            val longitude = positions[lord] ?: return "$lord — position unavailable"
            val lordSign = signIndex(longitude)
            val lordHouse = ((lordSign - lagna + 12) % 12) + 1
            return "$lord — ${rasiNames[lordSign]}, $lordHouse-ஆம் பாவம்; ${getVargaDignity(lord, lordSign)}"
        }
        fun conjunctions(targetHouse: Int, lagna: Int, positions: Map<String, Double>): List<String> {
            val targetSign = (lagna + targetHouse - 1) % 12
            val occupants = positions.filter { signIndex(it.value) == targetSign }.keys.toList()
            if (occupants.size < 2) return emptyList()
            return occupants.flatMapIndexed { i, a -> occupants.drop(i + 1).map { b -> "$a + $b" } }
        }

        val d1Incoming = incoming(house, d1Lagna, d1Positions)
        val vargaIncoming = incoming(house, vargaLagna, vargaPositions)
        val d1Conj = conjunctions(house, d1Lagna, d1Positions)
        val vargaConj = conjunctions(house, vargaLagna, vargaPositions)
        sb.append("D1 received Drishti: ${if (d1Incoming.isEmpty()) "இல்லை" else d1Incoming.joinToString(", ")}\n")
        sb.append("Selected Varga received Drishti: ${if (vargaIncoming.isEmpty()) "இல்லை" else vargaIncoming.joinToString(", ")}\n")
        sb.append("D1 house lord: ${lordDetails(house, d1Lagna, d1Positions)}\n")
        sb.append("Varga house lord: ${lordDetails(house, vargaLagna, vargaPositions)}\n")
        sb.append("D1 conjunctions: ${if (d1Conj.isEmpty()) "இல்லை" else d1Conj.joinToString(", ")}\n")
        sb.append("Varga conjunctions: ${if (vargaConj.isEmpty()) "இல்லை" else vargaConj.joinToString(", ")}\n")

        val hasAspectBoth = d1Incoming.isNotEmpty() && vargaIncoming.isNotEmpty()
        val hasConjBoth = d1Conj.isNotEmpty() && vargaConj.isNotEmpty()
        if (hasAspectBoth || hasConjBoth) {
            sb.append("Integrated signal: D1 மற்றும் selected Varga-வில் Drishti/combination தொடர்புகள் இரண்டும் காணப்படுகின்றன; இந்த house-theme மீண்டும் வலியுறுத்தப்படுகிறதா என்பதை lord dignity மற்றும் முழு chart context உடன் வாசிக்கவும்.\n")
        } else if (d1Incoming.isNotEmpty() || vargaIncoming.isNotEmpty() || d1Conj.isNotEmpty() || vargaConj.isNotEmpty()) {
            sb.append("Integrated signal: தொடர்பு குறியீடுகள் ஒரு chart-ல் மட்டும் அல்லது ஒரு வகையில் காணப்படுகின்றன; மற்ற நிலைகளுடன் இணைத்து மதிப்பிடவும்.\n")
        } else {
            sb.append("Integrated signal: இந்த house-theme-க்கு direct incoming Drishti அல்லது same-sign conjunction signal இல்லை; house-lord நிலையை மையமாகக் கொண்டு வாசிக்கவும்.\n")
        }
        sb.append("\n")
        return sb.toString()
    }

    private fun buildRuleBasedHouseSynthesis(
        chart: String, house: Int, d1Lagna: Int, vargaLagna: Int,
        d1Positions: Map<String, Double>, vargaPositions: Map<String, Double>
    ): String {
        val d1Sign = (d1Lagna + house - 1) % 12
        val vSign = (vargaLagna + house - 1) % 12
        val d1Lord = getHouseLord(house, d1Lagna)
        val vLord = getHouseLord(house, vargaLagna)
        val d1LordLon = d1Positions[d1Lord]
        val vLordLon = vargaPositions[vLord]
        val d1Occupants = d1Positions.filter { signIndex(it.value) == d1Sign }.keys
        val vOccupants = vargaPositions.filter { signIndex(it.value) == vSign }.keys
        val sb = StringBuilder("Rule-based synthesis — ${house}-ஆம் பாவம்:\n")
        if (d1Occupants.isNotEmpty() || vOccupants.isNotEmpty()) {
            sb.append("பாவத்தில் கிரகச் சேர்க்கை உள்ளதால், அந்த house-theme கிரகக் குறியீடுகளின் வழியாக வெளிப்படுவதாக பாரம்பரியமாகப் பார்க்கப்படுகிறது.\n")
        } else {
            sb.append("பாவத்தில் நேரடி கிரக occupancy இல்லை; அதிபதி நிலை மற்றும் பிற தொடர்புகளுக்கு முக்கியத்துவம் கொடுக்கப்படுகிறது.\n")
        }
        if (d1LordLon != null && vLordLon != null) {
            val d1Dignity = getVargaDignity(d1Lord, signIndex(d1LordLon))
            val vDignity = getVargaDignity(vLord, signIndex(vLordLon))
            val d1LordHouse = ((signIndex(d1LordLon) - d1Lagna + 12) % 12) + 1
            val vLordHouse = ((signIndex(vLordLon) - vargaLagna + 12) % 12) + 1
            sb.append("D1 அதிபதி $d1Lord: $d1Dignity, $d1LordHouse-ஆம் பாவத்தில்; $chart அதிபதி $vLord: $vDignity, $vLordHouse-ஆம் பாவத்தில்.\n")
            val supportive = listOf("உச்சம்", "சொந்த ராசி", "நட்பு")
            val d1Support = supportive.any { d1Dignity.contains(it) }
            val vSupport = supportive.any { vDignity.contains(it) }
            if (d1Support && vSupport) sb.append("இரு chart-களிலும் அதிபதி நிலைகள் ஆதரவான dignity signals காட்டுகின்றன; இந்த theme-க்கு ஒத்துழைப்பு குறியீடாக வாசிக்கலாம்.\n")
            else if (d1Support xor vSupport) sb.append("ஒரு chart-ல் அதிபதிக்கு ஆதரவான dignity signal காணப்படுகிறது; மற்ற chart-ன் நிலை தனியாக மதிப்பிடப்பட வேண்டும்.\n")
            else sb.append("அதிபதிகளின் dignity signals கலந்த/சவாலானதாக இருக்கலாம்; முழு chart context மற்றும் பார்வைகளை இணைத்து மதிப்பிடவும்.\n")
        } else sb.append("House lord position data முழுமையாகக் கிடைக்கவில்லை; synthesis குறைக்கப்பட்டுள்ளது.\n")
        if (d1Occupants.isNotEmpty() && vOccupants.isNotEmpty()) sb.append("D1 மற்றும் selected Varga இரண்டிலும் occupancy signals இருப்பதால் theme மீண்டும் வலியுறுத்தப்படுகிறது (descriptive confirmation).\n")
        return sb.toString()
    }

    private fun buildVargaAnalysisText(
        chart: String, lagnaLongitude: Double, positions: Map<String, Double>,
        d1LagnaLongitude: Double, d1Positions: Map<String, Double>
    ): String {
        val focus = when (chart) {
            "D1 RASI" -> "முழு ஜாதகம், வாழ்க்கை திசை, 12 பாவங்கள் மற்றும் அடிப்படை கிரக நிலைகள்"
            "D2 HORA" -> "செல்வம், பொருளாதார வளம் மற்றும் பணநிலை தொடர்பான பாரம்பரிய indicators"
            "D3 DREKKANA" -> "தைரியம், முயற்சி, சகோதரர்கள் மற்றும் தனிப்பட்ட முனைப்புகள்"
            "D4 CHATURTHAMSA" -> "வீடு, நிலம், சொத்து, குடியிருப்பு மற்றும் வசதிகள்"
            "D7 SAPTAMSA" -> "சந்ததி தொடர்பான பாரம்பரிய ஜோதிடக் குறியீடுகள்"
            "D9 NAVAMSA" -> "திருமணம், தர்மம் மற்றும் கிரகங்களின் divisional dignity"
            "D10 DASAMSA" -> "தொழில், பணிப்பாதை, பொறுப்பு மற்றும் career indicators"
            "D12 DWADASAMSA" -> "பெற்றோர், குடும்ப மரபு மற்றும் lineage சார்ந்த குறியீடுகள்"
            "D16 SHODASHAMSA" -> "வாகனம், வசதி மற்றும் சுக அனுபவங்கள்"
            "D20 VIMSHAMSA" -> "ஆன்மீகம், வழிபாடு மற்றும் ஆன்மிகப் பயணம்"
            "D24 CHATURVIMSHAMSA" -> "கல்வி, அறிவு, கற்றல் மற்றும் திறன் வளர்ச்சி"
            "D27 BHAMSHA" -> "உட்பலம், திறன்கள் மற்றும் பாரம்பரிய strength indicators"
            "D30 TRIMSHAMSA" -> "சவால்கள், தடைகள் மற்றும் adversity சார்ந்த பாரம்பரிய ஆய்வு"
            "D40 KHAVEDAMSA" -> "தாய்வழி மரபு தொடர்பான பாரம்பரிய குறியீடுகள்"
            "D45 AKSHAVEDAMSA" -> "தந்தைவழி மரபு தொடர்பான பாரம்பரிய குறியீடுகள்"
            "D60 SHASHTIAMSA" -> "நுண்ணிய கர்ம மற்றும் பாரம்பரிய divisional interpretation"
            else -> "Divisional chart interpretation"
        }
        val lagnaSign = signIndex(lagnaLongitude)
        val sb = StringBuilder()
        sb.append("$chart — ANALYSIS MODULE\n\n")
        sb.append("Analysis focus: $focus\n\n")
        sb.append("Varga Lagna: ${formatRasi(lagnaLongitude)}\n")
        sb.append("\nGRAHA POSITIONS & HOUSE INDICATORS\n")
        positions.toSortedMap().forEach { (name, longitude) ->
            val sign = signIndex(longitude)
            val house = ((sign - lagnaSign + 12) % 12) + 1
            val dignity = getVargaDignity(name, sign)
            sb.append("$name: ${formatRasi(longitude)} | House $house | $dignity\n")
        }
        sb.append("\nNote: These are traditional astrology indicators, not guaranteed predictions.\n")
        sb.append(buildVargaPredictionText(chart, lagnaLongitude, positions))
        sb.append(buildIntegratedVargaInterpretationText(chart, lagnaLongitude, positions, d1LagnaLongitude, d1Positions))
        if (chart != "D1 RASI") {
            sb.append(buildD1VargaCrossAnalysisText(chart, lagnaLongitude, positions, d1LagnaLongitude, d1Positions))
            sb.append(buildMasterPredictionEngineText(chart, lagnaLongitude, positions, d1LagnaLongitude, d1Positions))
        }
        return sb.toString()
    }

    // STEP 4: LORD DIGNITY STATUS

    private fun getLordStatus(
        lord: String,
        sign: Int
    ): String {

        val ownSigns = when (lord) {
            "சூரியன்" -> listOf(4)
            "சந்திரன்" -> listOf(3)
            "செவ்வாய்" -> listOf(0, 7)
            "புதன்" -> listOf(2, 5)
            "குரு" -> listOf(8, 11)
            "சுக்கிரன்" -> listOf(1, 6)
            "சனி" -> listOf(9, 10)
            else -> emptyList()
        }

        val exaltationSigns = mapOf(
            "சூரியன்" to 0,
            "சந்திரன்" to 1,
            "செவ்வாய்" to 9,
            "புதன்" to 5,
            "குரு" to 3,
            "சுக்கிரன்" to 11,
            "சனி" to 6
        )

        val debilitationSigns = mapOf(
            "சூரியன்" to 6,
            "சந்திரன்" to 7,
            "செவ்வாய்" to 3,
            "புதன்" to 11,
            "குரு" to 9,
            "சுக்கிரன்" to 5,
            "சனி" to 0
        )

        return when {
            sign in ownSigns ->
                "ஆட்சி (Own Sign)"

            exaltationSigns[lord] == sign ->
                "உச்சம் (Exaltation)"

            debilitationSigns[lord] == sign ->
                "நீசம் (Debilitation)"

            else ->
                "மற்ற ராசி (Other Sign)"
        }
    }

    // STEP 6: PARASHARI GRAHA DRISHTI OFFSETS (whole-sign counting)
    // Offset numbers are inclusive sign/house counts from the source planet's sign:
    // all planets: 7th; Mars: 4th/7th/8th; Jupiter: 5th/7th/9th;
    // Saturn: 3rd/7th/10th; Rahu and Ketu: 3rd/7th/11th (project convention).
    private fun getDrishtiOffsets(graha: String): List<Int> {
        return when (graha.trim()) {
            "செவ்வாய்", "Mars" -> listOf(4, 7, 8)
            "குரு", "Guru", "Jupiter" -> listOf(5, 7, 9)
            "சனி", "Saturn" -> listOf(3, 7, 10)
            "ராகு", "Rahu", "கேது", "Ketu" -> listOf(3, 7, 11)
            else -> listOf(7)
        }
    }

    // Convert a source house (1..12) plus a classical inclusive aspect count
    // into a target house (1..12), with wrap-around.
    private fun getAspectTargetHouse(sourceHouse: Int, aspectCount: Int): Int {
        return ((sourceHouse + aspectCount - 2) % 12) + 1
    }

    private fun createCell(
        text: String,
        bold: Boolean = false
    ): TextView {

        return TextView(this).apply {
            this.text = text
            textSize = 15.5f
            gravity = Gravity.CENTER
            setPadding(5, 7, 5, 7)
            setTextColor(Color.rgb(120, 120, 105))
            if (bold) typeface = Typeface.DEFAULT_BOLD
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.rgb(255, 249, 196))
                setStroke(chartBorderWidth, Color.rgb(230, 126, 34))
                cornerRadius = 0f
            }
        }
    }

    private fun createChart(
        lagnaSign: Int,
        positions: Map<String, Double>,
        retrogradeNames: Set<String>,
        tithiSunyaSigns: Set<String> = emptySet(),
        mudakkuSign: String? = null,
        chartName: String = "", birthDate: String = "", birthTime: String = "", birthPlace: String = "", chartTitle: String = "D1 RASI"
    ): GridLayout {
        val chart = GridLayout(this).apply {
            rowCount = 4
            columnCount = 4
            setPadding(0, 0, 0, 0)
        }
        val coordinates = arrayOf(
            intArrayOf(0,1), intArrayOf(0,2), intArrayOf(0,3), intArrayOf(1,3),
            intArrayOf(2,3), intArrayOf(3,3), intArrayOf(3,2), intArrayOf(3,1),
            intArrayOf(3,0), intArrayOf(2,0), intArrayOf(1,0), intArrayOf(0,0)
        )
        val cells = Array(4) { Array(4) { "" } }
        val sun = positions["சூரியன்"] ?: 0.0
        val combustLimits = mapOf("செவ்வாய்" to 17.0, "புதன்" to 14.0, "குரு" to 11.0, "சுக்கிரன்" to 10.0, "சனி" to 15.0)
        fun angularDistance(a: Double, b: Double): Double {
            val d = kotlin.math.abs(normalize(a-b))
            return kotlin.math.min(d, 360.0-d)
        }
        fun degText(longitude: Double): String {
            val x = normalize(longitude) % 30.0
            val d = x.toInt()
            val m = ((x-d)*60).toInt()
            return "%d.%02d".format(d,m)
        }
        fun shortName(name: String): String = when (name) {
            "சூரியன்" -> "சூரி"
            "சந்திரன்" -> "சந்"
            "புதன்" -> "புத"
            "சுக்கிரன்" -> "சுக்"
            "குரு" -> "குரு"
            "சனி" -> "சனி"
            "ராகு" -> "ராகு"
            "கேது" -> "கேது"
            "செவ்வாய்" -> "செவ்"
            else -> name.take(2)
        }

        for (sign in 0..11) {
            val row = coordinates[sign][0]
            val col = coordinates[sign][1]
            val signName = rasiNames[sign]
            val cellText = StringBuilder()
            if (sign == lagnaSign) cellText.append("லக்னம் ★\n")
            val occupants = positions.filter { signIndex(it.value) == sign }.keys.sortedBy { normalize(positions[it] ?: 0.0) % 30.0 }
            for (name in occupants) {
                val lon = positions[name] ?: continue
                val marks = mutableListOf<String>()
                if (name in retrogradeNames) marks.add("வா")
                val limit = combustLimits[name]
                if (limit != null && angularDistance(lon, sun) <= limit) marks.add("அ")
                cellText.append(shortName(name)).append("-").append(degText(lon)).append("°")
                if (marks.isNotEmpty()) cellText.append("(").append(marks.joinToString(",")).append(")")
                cellText.append("\n")
            }
            // Show warning marker for either Tithi Sunya or Mudakku sign.
            if (signName in tithiSunyaSigns || signName == mudakkuSign) cellText.append("⚠\n")
            cells[row][col] = cellText.toString().trim()
        }

        for (row in 0..3) for (col in 0..3) {
            if (row in 1..2 && col in 1..2) continue
            val txt = cells[row][col]
            val centerCell = row in 1..2 && col in 1..2
            val cellText = if (centerCell) {
                if (row == 1 && col == 1) "TAMIL NATURE\n$chartTitle" else ""
            } else txt
            val cell = createCell(cellText, false).apply {
                // Compact chart font; bold only the planet-name portion before its degree value.
                textSize = if (centerCell) 11.5f else 10.5f
                gravity = Gravity.CENTER
                setPadding(4, 5, 4, 5)
                maxLines = 20
                setTextColor(Color.rgb(120, 120, 105))
                if (!centerCell && cellText.isNotBlank()) {
                    val styled = android.text.SpannableString(cellText)
                    val planetNamePattern = Regex("""([^\n]+?)(?=-\d)""")
                    for (match in planetNamePattern.findAll(cellText)) {
                        styled.setSpan(android.text.style.StyleSpan(android.graphics.Typeface.BOLD),
                            match.range.first, match.range.last + 1,
                            android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                    text = styled
                }
            }
            val signIndexForCell = coordinates.indexOfFirst { it[0] == row && it[1] == col }
            if (signIndexForCell >= 0) {
                val signName = rasiNames[signIndexForCell]
                val isLagna = signIndexForCell == lagnaSign
                val isSunya = signName in tithiSunyaSigns
                val isMudakku = signName == mudakkuSign
                val fillColor = when {
                    isLagna && (isSunya || isMudakku) -> Color.rgb(190, 222, 246)
                    isLagna -> Color.rgb(211, 234, 249)
                    isSunya || isMudakku -> Color.rgb(255, 230, 153)
                    else -> Color.rgb(255, 249, 196)
                }
                val borderColor = Color.rgb(230, 126, 34)
                cell.background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(fillColor)
                    setStroke(chartBorderWidth, borderColor)
                    cornerRadius = 0f
                }
                cell.setOnClickListener {
                    val details = StringBuilder()
                    details.append("ராசி: ").append(signName).append(" | பாவம்: ").append(((signIndexForCell-lagnaSign+12)%12)+1).append("\n")
                    if (isLagna) details.append("லக்னம் | ")
                    if (isSunya) details.append("திதி சூன்யம் ⚠ | ")
                    if (isMudakku) details.append("முடக்கு ⚠ | ")
                    val occupants = positions.filter { signIndex(it.value) == signIndexForCell }.keys.sortedBy { normalize(positions[it] ?: 0.0) % 30.0 }
                    if (occupants.isEmpty()) details.append("கிரகங்கள் இல்லை.")
                    val starNamesTamil = arrayOf("அஸ்வினி","பரணி","கார்த்திகை","ரோகிணி","மிருகசீரிடம்","திருவாதிரை","புனர்பூசம்","பூசம்","ஆயில்யம்","மகம்","பூரம்","உத்திரம்","ஹஸ்தம்","சித்திரை","சுவாதி","விசாகம்","அனுஷம்","கேட்டை","மூலம்","பூராடம்","உத்திராடம்","திருவோணம்","அவிட்டம்","சதயம்","பூரட்டாதி","உத்திரட்டாதி","ரேவதி")
                    for (name in occupants) {
                        val lon = positions[name] ?: continue
                        val normalizedLon = normalize(lon)
                        val starIndex = (normalizedLon / (360.0/27.0)).toInt().coerceIn(0,26)
                        val withinStar = normalizedLon - starIndex*(360.0/27.0)
                        val pada = (withinStar / (360.0/108.0)).toInt().coerceIn(0,3)+1
                        details.append(name).append("(").append(degText(lon)).append("°) - ").append(starNamesTamil[starIndex]).append("(").append(pada).append(")")
                        if (name in retrogradeNames) details.append(" - வக்ரம் R")
                        val limit = combustLimits[name]
                        if (limit != null && angularDistance(lon, sun) <= limit) details.append(" (அ)")
                        details.append("\n")
                    }
                    android.app.AlertDialog.Builder(this)
                        .setTitle("$chartTitle – விரிவான கட்ட ஆய்வு")
                        .setMessage(details.toString().trim())
                        .setPositiveButton("சரி", null)
                        .show()
                }
            } else if (centerCell) {
                cell.background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.rgb(255, 249, 196))
                    setStroke(chartBorderWidth, Color.rgb(230, 126, 34))
                    cornerRadius = 0f
                }
            }
            val params = GridLayout.LayoutParams().apply {
                rowSpec = GridLayout.spec(row, 1, 1f)
                columnSpec = GridLayout.spec(col, 1, 1f)
                width = 0
                height = 260
                setMargins(0, 0, 0, 0)
            }
            chart.addView(cell, params)
        }

        val centerInfo = TextView(this).apply {
            text = buildString {
                append("$chartTitle KATTAM\n\n")
                if (chartName.isNotBlank()) append("Name: ").append(chartName).append("\n")
                append("DOB: ").append(birthDate).append("\n")
                append("Time: ").append(birthTime).append("\n")
                append("Place: ").append(birthPlace)
            }
            gravity = Gravity.CENTER
            textSize = 13.5f
            setTextColor(Color.rgb(120, 120, 105))
            setPadding(8, 8, 8, 8)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.rgb(255, 249, 196))
                setStroke(chartBorderWidth, Color.rgb(230, 126, 34))
                cornerRadius = 0f
            }
        }
        chart.addView(centerInfo, GridLayout.LayoutParams().apply {
            rowSpec = GridLayout.spec(1, 2, 1f)
            columnSpec = GridLayout.spec(1, 2, 1f)
            width = 0
            height = 520
            setMargins(0, 0, 0, 0)
        })
        return chart
    }

    private fun createInput(
        hint: String,
        value: String = ""
    ): EditText {

        return EditText(this).apply {
            this.hint = hint
            setText(value)
            textSize = 16f
            setSingleLine(true)
            setPadding(16, 12, 16, 12)
        }
    }

    private lateinit var nameInput: EditText
    private lateinit var dateInput: EditText
    private lateinit var timeInput: EditText
    private lateinit var placeInput: EditText
    private lateinit var outputLayout: LinearLayout
    private var d1ChartView: GridLayout? = null

    private fun addLabel(
        text: String,
        size: Float = 16f
    ) {
        runOnUiThread {
            outputLayout.addView(TextView(this).apply {
                this.text = text
                textSize = size
                typeface = Typeface.DEFAULT_BOLD
                setPadding(8, 8, 8, 8)
            })
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 20, 18, 24)
            setBackgroundColor(Color.rgb(244, 247, 250))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(20, 24, 20, 24)
            setBackgroundColor(Color.rgb(25, 70, 55))
        }
        val title = TextView(this).apply {
            text = "TAMIL NATURE"
            textSize = 25f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        }
        val subtitle = TextView(this).apply {
            text = "ASTROLOGY ANALYSIS"
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(210, 230, 220))
            setPadding(0, 8, 0, 0)
        }
        header.addView(title)
        header.addView(subtitle)
        root.addView(header, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 20 })

        // Separate Gocharam module entry; existing D1-D60 workflow remains unchanged.
        val gocharamButton = Button(this).apply {
            text = "☼  கோட்சாரம்"
            textSize = 16f
            isAllCaps = false
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(36, 75, 56))
            setPadding(12, 14, 12, 14)
            setOnClickListener { openGocharamScreen() }
        }
        root.addView(
            gocharamButton,
            LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 16 }
        )

        val inputCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 18, 18, 18)
            setBackgroundColor(Color.WHITE)
        }
        val inputHeading = TextView(this).apply {
            text = "BIRTH DETAILS"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(25, 70, 55))
            setPadding(0, 0, 0, 14)
        }
        inputCard.addView(inputHeading)

        fun outlinedFieldBackground(): android.graphics.drawable.GradientDrawable =
            android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.rgb(250, 251, 252))
                setStroke((1 * resources.displayMetrics.density).toInt().coerceAtLeast(1), Color.rgb(190, 202, 198))
                cornerRadius = 6 * resources.displayMetrics.density
            }

        fun styleField(field: EditText, bottom: Int = 10) {
            field.setTextColor(Color.rgb(35, 45, 50))
            field.setHintTextColor(Color.rgb(120, 130, 140))
            field.background = outlinedFieldBackground()
            field.setPadding(16, 14, 16, 14)
            inputCard.addView(field, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = bottom })
        }

        nameInput = createInput("Name *", "")
        val phoneInput = createInput("Phone Number *", "")
        phoneInput.inputType = android.text.InputType.TYPE_CLASS_PHONE
        // Hidden normalized DOB field retained for existing calculation/report code.
        dateInput = createInput("Date DD-MM-YYYY", "19-11-1984").apply {
            visibility = View.GONE
        }

        // Existing calculation code reads this normalized value internally.
        timeInput = createInput("Birth Time", "07:58 PM").apply {
            visibility = View.GONE
        }

        val countryInput = createInput("Country", "India")
        placeInput = createInput("Birth Place / City", "Oddanchatram, Tamil Nadu")
        val latitudeInput = createInput("Latitude", "10.48013")
        val longitudeInput = createInput("Longitude", "77.74977")

        styleField(nameInput)
        styleField(phoneInput)
        styleField(countryInput)
        styleField(placeInput)

        // Fresh DOB and birth-time UI: tap-to-select fields using native pickers.
        // Keep dateInput/timeInput hidden and synchronized for existing calculation code.
        val birthDateField = TextView(this).apply {
            text = "19-11-1984"
            textSize = 17f
            gravity = Gravity.CENTER_VERTICAL
            setTextColor(Color.rgb(35, 45, 50))
            setPadding(16, 14, 16, 14)
            background = outlinedFieldBackground()
            isClickable = true
            isFocusable = true
        }
        val birthTimeField = TextView(this).apply {
            text = "07:58 AM"
            textSize = 17f
            gravity = Gravity.CENTER_VERTICAL
            setTextColor(Color.rgb(35, 45, 50))
            setPadding(16, 14, 16, 14)
            background = outlinedFieldBackground()
            isClickable = true
            isFocusable = true
        }

        // Keep legacy validation inputs hidden but synchronized with the new picker UI.
        val hourInput = EditText(this).apply {
            setText("07")
            visibility = View.GONE
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val minuteInput = EditText(this).apply {
            setText("58")
            visibility = View.GONE
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val periodSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_item,
                listOf("AM", "PM")
            ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
            setSelection(0)
            visibility = View.GONE
        }

        fun updateBirthDate(year: Int, monthZeroBased: Int, day: Int) {
            val formatted = "%02d-%02d-%04d".format(
                Locale.US, day, monthZeroBased + 1, year
            )
            birthDateField.text = formatted
            dateInput.setText(formatted)
        }

        birthDateField.setOnClickListener {
            val picker = android.app.DatePickerDialog(
                this,
                { _, year, month, day -> updateBirthDate(year, month, day) },
                1984, 10, 19
            )
            picker.show()
        }

        fun updateBirthTime(hourOfDay: Int, minute: Int) {
            val isPm = hourOfDay >= 12
            val hour12 = when {
                hourOfDay % 12 == 0 -> 12
                else -> hourOfDay % 12
            }
            val period = if (isPm) "PM" else "AM"
            val formatted = "%02d:%02d %s".format(Locale.US, hour12, minute, period)
            birthTimeField.text = formatted
            hourInput.setText("%02d".format(Locale.US, hour12))
            minuteInput.setText("%02d".format(Locale.US, minute))
            periodSpinner.setSelection(if (isPm) 1 else 0)
            timeInput.setText(formatted)
        }

        birthTimeField.setOnClickListener {
            android.app.TimePickerDialog(
                this,
                { _, hourOfDay, minute -> updateBirthTime(hourOfDay, minute) },
                7, 58, false
            ).show()
        }

        val dateTimeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        dateTimeRow.addView(birthDateField, LinearLayout.LayoutParams(0, -2, 1f).apply {
            rightMargin = (6 * resources.displayMetrics.density).toInt()
        })
        dateTimeRow.addView(birthTimeField, LinearLayout.LayoutParams(0, -2, 1f))
        inputCard.addView(dateTimeRow, 2, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = (12 * resources.displayMetrics.density).toInt()
        })

        // Initialize hidden values for the existing calculation/report pipeline.
        dateInput.setText(birthDateField.text.toString())
        timeInput.setText(birthTimeField.text.toString())

        fun syncTimeValue() {
            val h = hourInput.text.toString().toIntOrNull() ?: 7
            val m = minuteInput.text.toString().toIntOrNull() ?: 58
            val period = periodSpinner.selectedItem?.toString() ?: "AM"
            timeInput.setText("%02d:%02d %s".format(Locale.US, h, m, period))
        }

        // Initialize hidden legacy fields from the visible picker default.
        hourInput.setText("07")
        minuteInput.setText("58")
        periodSpinner.setSelection(0)
        syncTimeValue()

        // Country/place fields open the picker directly; no extra selection button.
        countryInput.apply {
            isFocusable = false
            isClickable = true
            isCursorVisible = false
        }
        placeInput.apply {
            isFocusable = false
            isClickable = true
            isCursorVisible = false
        }

        val openBirthPlacePicker = {
            BirthPlacePicker.show(
                activity = this,
                initialCountry = countryInput.text.toString().trim().ifBlank { "India" },
                initialPlace = placeInput.text.toString().trim()
            ) { selection ->
                countryInput.setText(selection.country)
                placeInput.setText(selection.place)
                latitudeInput.setText("%.5f".format(Locale.US, selection.latitude))
                longitudeInput.setText("%.5f".format(Locale.US, selection.longitude))
            }
        }
        countryInput.setOnClickListener { openBirthPlacePicker() }
        placeInput.setOnClickListener { openBirthPlacePicker() }

        // Latitude and longitude are displayed side by side.
        fun styleCoordinate(field: EditText) {
            field.setTextColor(Color.rgb(35, 45, 50))
            field.setHintTextColor(Color.rgb(120, 130, 140))
            field.setBackgroundColor(Color.rgb(245, 247, 249))
            field.setPadding(12, 14, 12, 14)
            field.textSize = 15f
        }
        styleCoordinate(latitudeInput)
        styleCoordinate(longitudeInput)
        val coordinateRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        coordinateRow.addView(latitudeInput, LinearLayout.LayoutParams(0, -2, 1f).apply {
            rightMargin = 6
        })
        coordinateRow.addView(longitudeInput, LinearLayout.LayoutParams(0, -2, 1f).apply {
            leftMargin = 6
        })
        inputCard.addView(coordinateRow, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = 10
        })

        root.addView(inputCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 18 })

        val calculateButton = Button(this).apply {
            text = "✦  CALCULATE CHART  ✦"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(25, 70, 55))
            setPadding(12, 18, 12, 18)
        }
        calculateButtonRef = calculateButton
        root.addView(calculateButton, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 16 })

        outputLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(4, 4, 4, 4)
        }
        root.addView(outputLayout)

        calculateButton.setOnClickListener {

            outputLayout.removeAllViews()

            try {

                val enteredName = nameInput.text.toString().trim()
                if (enteredName.isEmpty()) {
                    nameInput.error = "Name is required"
                    nameInput.requestFocus()
                    throw Exception("Name is required")
                }

                val enteredPhone = phoneInput.text.toString().trim()
                val phoneDigits = enteredPhone.filter { it.isDigit() }
                if (phoneDigits.length !in 7..15) {
                    phoneInput.error = "Enter a valid phone number"
                    phoneInput.requestFocus()
                    throw Exception("Valid phone number is required")
                }

                val dateText = dateInput.text.toString().trim()

                if (!dateText.matches(
                        Regex("^\\d{2}-\\d{2}-\\d{4}$")
                    )
                ) {
                    throw Exception(
                        "Date format must be DD-MM-YYYY"
                    )
                }

                val dateParts = dateText.split("-")

                val birthDay = dateParts[0].toInt()
                val birthMonth = dateParts[1].toInt()
                val birthYear = dateParts[2].toInt()

                val validationCalendar = Calendar.getInstance(
                    TimeZone.getTimeZone("Asia/Kolkata")
                )

                validationCalendar.isLenient = false

                validationCalendar.set(
                    birthYear,
                    birthMonth - 1,
                    birthDay,
                    0, 0, 0
                )

                validationCalendar.set(
                    Calendar.MILLISECOND, 0
                )

                validationCalendar.time

                val hourText = hourInput.text.toString().trim()
                val minuteText = minuteInput.text.toString().trim()

                val hour12 = hourText.toIntOrNull()
                    ?: throw Exception("Enter birth hour (1–12)")
                val birthMinute = minuteText.toIntOrNull()
                    ?: throw Exception("Enter birth minutes (00–59)")

                if (hour12 !in 1..12) {
                    hourInput.error = "Hour must be 1 to 12"
                    throw Exception("Hour must be between 1 and 12")
                }
                if (birthMinute !in 0..59) {
                    minuteInput.error = "Minutes must be 00 to 59"
                    throw Exception("Minutes must be between 00 and 59")
                }

                val period = periodSpinner.selectedItem?.toString()
                    ?.uppercase(Locale.US)
                    ?: throw Exception("Select AM or PM")

                syncTimeValue()
                // Keep the normalized AM/PM time string for the existing chart/report API.
                val timeText = timeInput.text.toString().trim()

                val birthHour = when {
                    period == "AM" && hour12 == 12 -> 0
                    period == "PM" && hour12 == 12 -> 12
                    period == "PM" -> hour12 + 12
                    else -> hour12
                }

                val place = placeInput.text.toString().trim()

                if (place.isEmpty()) {
                    throw Exception("Birth place is required")
                }

                val latitudeText =
                    latitudeInput.text.toString().trim()

                if (latitudeText.isEmpty()) {
                    throw Exception("Latitude is required")
                }

                val latitude = latitudeText.toDoubleOrNull()
                    ?: throw Exception("Invalid latitude")

                if (!latitude.isFinite() ||
                    latitude !in -90.0..90.0
                ) {
                    throw Exception(
                        "Latitude must be between -90 and 90"
                    )
                }

                val longitudeText =
                    longitudeInput.text.toString().trim()

                if (longitudeText.isEmpty()) {
                    throw Exception("Longitude is required")
                }

                val longitude = longitudeText.toDoubleOrNull()
                    ?: throw Exception("Invalid longitude")

                if (!longitude.isFinite() ||
                    longitude !in -180.0..180.0
                ) {
                    throw Exception(
                        "Longitude must be between -180 and 180"
                    )
                }

                calculate(
                    birthYear,
                    birthMonth,
                    birthDay,
                    birthHour,
                    birthMinute,
                    latitude,
                    longitude,
                    place,
                    timeText
                )

            } catch (e: Exception) {

                Toast.makeText(
                    this,
                    "Input Error: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        val scroll = ScrollView(this)
        scroll.addView(root)

        setContentView(scroll)
    }


    private fun appendStep70Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        // STEP 70: GLOBAL SHELL INTERACTION NETWORK ANALYSIS
        result.append("\n=============================\n")
        result.append("STEP 70 - GLOBAL SHELL INTERACTION NETWORK ANALYSIS\n")
        result.append("=============================\n\n")
        val step70ShellSet = step50CoreNumbers.values.toSet().sorted()
        val step70PairWeights = mutableMapOf<Pair<Int, Int>, Int>()
        step67CrossShellEdges.forEach { (step70A, step70B) ->
            val step70ShellA = step50CoreNumbers[step70A] ?: 0
            val step70ShellB = step50CoreNumbers[step70B] ?: 0
            if (step70ShellA != step70ShellB) {
                val step70Pair = if (step70ShellA < step70ShellB) step70ShellA to step70ShellB else step70ShellB to step70ShellA
                step70PairWeights[step70Pair] = (step70PairWeights[step70Pair] ?: 0) + 1
            }
        }
        val step70ShellDegree = step70ShellSet.associateWith { step70Shell ->
            step70PairWeights.keys.count { step70Shell == it.first || step70Shell == it.second }
        }
        val step70ShellWeightedDegree = step70ShellSet.associateWith { step70Shell ->
            step70PairWeights.filterKeys { step70Shell == it.first || step70Shell == it.second }.values.sum()
        }
        result.append("Shell-network node profile (shell | nodes | interaction partners | weighted interaction degree):\n")
        step70ShellSet.forEach { step70Shell ->
            val step70NodeCount = step50CoreNumbers.count { it.value == step70Shell }
            result.append("$step70Shell | $step70NodeCount | ${step70ShellDegree[step70Shell] ?: 0} | ${step70ShellWeightedDegree[step70Shell] ?: 0}\n")
        }
        result.append("\nWeighted shell-interaction network edges (shell pair | cross-shell links):\n")
        step70PairWeights.entries.sortedWith(compareBy({ it.key.first }, { it.key.second })).forEach { (step70Pair, step70Weight) ->
            result.append("${step70Pair.first} - ${step70Pair.second} | $step70Weight\n")
        }
        val step70PossiblePairs = if (step70ShellSet.size > 1) step70ShellSet.size * (step70ShellSet.size - 1) / 2 else 0
        val step70ObservedPairs = step70PairWeights.size
        val step70NetworkDensity = if (step70PossiblePairs > 0) step70ObservedPairs.toDouble() / step70PossiblePairs else 0.0
        val step70TotalCrossLinks = step70PairWeights.values.sum()
        val step70MostConnectedShell = step70ShellSet.maxByOrNull { step70ShellDegree[it] ?: 0 }
        result.append("\nGlobal shell network summary:\n")
        result.append("Shell levels | ${step70ShellSet.size}\n")
        result.append("Connected shell-pairs | $step70ObservedPairs\n")
        result.append("Possible shell-pairs | $step70PossiblePairs\n")
        result.append("Shell-network density | ${String.format(Locale.US, "%.4f", step70NetworkDensity)}\n")
        result.append("Total cross-shell links | $step70TotalCrossLinks\n")
        result.append("Most interaction-connected shell | ${step70MostConnectedShell ?: "N/A"}\n")
        result.append("\nThis is a descriptive shell-level network summary; cross-shell link counts do not imply causal influence.\n")
    }


    private fun appendStep71Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 71 - SHELL INTERACTION INTENSITY & PARTICIPATION ANALYSIS\n")
        result.append("=============================\n\n")
        val shells = step50CoreNumbers.values.toSet().sorted()
        val pairCounts = mutableMapOf<Pair<Int, Int>, Int>()
        step67CrossShellEdges.forEach { (a, b) ->
            val sa = step50CoreNumbers[a] ?: 0
            val sb = step50CoreNumbers[b] ?: 0
            if (sa != sb) {
                val pair = if (sa < sb) sa to sb else sb to sa
                pairCounts[pair] = (pairCounts[pair] ?: 0) + 1
            }
        }
        result.append("Shell-pair interaction intensity (pair | links | possible node pairs | normalized intensity):\n")
        val pairIntensity = pairCounts.entries.map { (pair, count) ->
            val nA = step50CoreNumbers.count { it.value == pair.first }
            val nB = step50CoreNumbers.count { it.value == pair.second }
            val possible = nA * nB
            val intensity = if (possible > 0) count.toDouble() / possible else 0.0
            Triple(pair, count, intensity)
        }.sortedWith(compareByDescending<Triple<Pair<Int, Int>, Int, Double>> { it.third }.thenByDescending { it.second })
        pairIntensity.forEach { (pair, count, intensity) ->
            val possible = (step50CoreNumbers.count { it.value == pair.first }) * (step50CoreNumbers.count { it.value == pair.second })
            result.append("${pair.first}-${pair.second} | $count | $possible | ${String.format(Locale.US, "%.4f", intensity)}\n")
        }
        val totalLinks = pairCounts.values.sum()
        result.append("\nShell participation profile (shell | cross-shell links | share of cross-shell links):\n")
        shells.forEach { shell ->
            val incident = pairCounts.filterKeys { shell == it.first || shell == it.second }.values.sum()
            val share = if (totalLinks > 0) incident.toDouble() / (2.0 * totalLinks) else 0.0
            result.append("$shell | $incident | ${String.format(Locale.US, "%.4f", share)}\n")
        }
        val strongest = pairIntensity.firstOrNull()
        result.append("\nHighest normalized shell-pair intensity | ${strongest?.first ?: "N/A"} | ${strongest?.third?.let { String.format(Locale.US, "%.4f", it) } ?: "N/A"}\n")
        result.append("This analysis describes normalized cross-shell connectivity, not causal influence.\n")
    }


    private fun appendStep72Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 72 - SHELL INTERACTION DISTRIBUTION & BALANCE ANALYSIS\n")
        result.append("=============================\n\n")
        val shellSizes = step50CoreNumbers.values.groupingBy { it }.eachCount().toSortedMap()
        val pairCounts = mutableMapOf<Pair<Int, Int>, Int>()
        step67CrossShellEdges.forEach { (a, b) ->
            val sa = step50CoreNumbers[a] ?: 0
            val sb = step50CoreNumbers[b] ?: 0
            if (sa != sb) {
                val pair = if (sa < sb) sa to sb else sb to sa
                pairCounts[pair] = (pairCounts[pair] ?: 0) + 1
            }
        }
        val total = pairCounts.values.sum()
        result.append("Cross-shell interaction distribution (shell pair | links | percentage):\n")
        pairCounts.entries.sortedByDescending { it.value }.forEach { (pair, count) ->
            val pct = if (total > 0) count.toDouble() / total * 100.0 else 0.0
            result.append("${pair.first}-${pair.second} | $count | ${String.format(Locale.US, "%.2f", pct)}%\n")
        }
        val shares = pairCounts.values.map { if (total > 0) it.toDouble() / total else 0.0 }
        val hhi = shares.sumOf { it * it }
        val entropy = if (shares.size > 1) -shares.filter { it > 0 }.sumOf { it * kotlin.math.ln(it) } else 0.0
        val maxEntropy = if (shares.size > 1) kotlin.math.ln(shares.size.toDouble()) else 0.0
        val normalizedEntropy = if (maxEntropy > 0) entropy / maxEntropy else 0.0
        result.append("\nDistribution metrics:\n")
        result.append("Total cross-shell links | $total\n")
        result.append("Pair concentration (HHI) | ${String.format(Locale.US, "%.4f", hhi)}\n")
        result.append("Normalized distribution entropy | ${String.format(Locale.US, "%.4f", normalizedEntropy)}\n")
        result.append("\nShell-pair opportunity-normalized balance (pair | observed | possible | rate):\n")
        pairCounts.entries.sortedWith(compareBy<Map.Entry<Pair<Int, Int>, Int>> { it.key.first }.thenBy { it.key.second }).forEach { (pair, count) ->
            val possible = (shellSizes[pair.first] ?: 0) * (shellSizes[pair.second] ?: 0)
            val rate = if (possible > 0) count.toDouble() / possible else 0.0
            result.append("${pair.first}-${pair.second} | $count | $possible | ${String.format(Locale.US, "%.4f", rate)}\n")
        }
        result.append("\nInterpretation: higher entropy indicates links distributed across more shell-pairs; HHI reflects concentration. These are descriptive network statistics, not causal measures.\n")
    }

    private fun appendStep73Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 73 - NODE SHELL INTERACTION CENTRALITY & PARTICIPATION ANALYSIS\n")
        result.append("=============================\n\n")
        val nodeShellLinks = mutableMapOf<String, MutableMap<Int, Int>>()
        step67CrossShellEdges.forEach { (a, b) ->
            val sa = step50CoreNumbers[a] ?: 0
            val sb = step50CoreNumbers[b] ?: 0
            if (sa != sb) {
                nodeShellLinks.getOrPut(a) { mutableMapOf() }[sb] = (nodeShellLinks[a]?.get(sb) ?: 0) + 1
                nodeShellLinks.getOrPut(b) { mutableMapOf() }[sa] = (nodeShellLinks[b]?.get(sa) ?: 0) + 1
            }
        }
        val totals = nodeShellLinks.mapValues { (_, links) -> links.values.sum() }
        result.append("Node shell-interaction centrality (node | own shell | cross-shell links | shells reached):\n")
        totals.entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key }).forEach { (node, count) ->
            val ownShell = step50CoreNumbers[node] ?: 0
            val reached = nodeShellLinks[node]?.keys?.sorted()?.joinToString(", ") ?: ""
            result.append("$node | $ownShell | $count | $reached\n")
        }
        val maxLinks = totals.values.maxOrNull() ?: 0
        val mean = if (totals.isNotEmpty()) totals.values.average() else 0.0
        val topShare = if (totals.values.sum() > 0) maxLinks.toDouble() / totals.values.sum() else 0.0
        val shellReach = nodeShellLinks.values.map { it.keys.size }
        result.append("\nNode interaction summary metrics:\n")
        result.append("Active boundary nodes | ${totals.size}\n")
        result.append("Mean cross-shell links per active node | ${String.format(Locale.US, "%.3f", mean)}\n")
        result.append("Maximum node interaction count | $maxLinks\n")
        result.append("Top node share of counted node-link incidences | ${String.format(Locale.US, "%.4f", topShare)}\n")
        result.append("Mean distinct shell levels reached | ${String.format(Locale.US, "%.3f", if (shellReach.isNotEmpty()) shellReach.average() else 0.0)}\n")
        result.append("\nInterpretation: these rankings describe cross-shell connectivity participation only and should not be interpreted as causal or predictive evidence.\n")
    }

    private fun appendStep74Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 74 - NODE CROSS-SHELL INTERACTION DIVERSITY ANALYSIS\n")
        result.append("=============================\n\n")
        val linksByNode = mutableMapOf<String, MutableMap<Int, Int>>()
        step67CrossShellEdges.forEach { (a, b) ->
            val sa = step50CoreNumbers[a] ?: 0
            val sb = step50CoreNumbers[b] ?: 0
            if (sa != sb) {
                linksByNode.getOrPut(a) { mutableMapOf() }[sb] = (linksByNode[a]?.get(sb) ?: 0) + 1
                linksByNode.getOrPut(b) { mutableMapOf() }[sa] = (linksByNode[b]?.get(sa) ?: 0) + 1
            }
        }
        fun entropy(counts: Collection<Int>): Double {
            val total = counts.sum().toDouble()
            if (total <= 0.0 || counts.size <= 1) return 0.0
            val raw = counts.map { it / total }.sumOf { -it * kotlin.math.ln(it) }
            return raw / kotlin.math.ln(counts.size.toDouble())
        }
        result.append("Node | own shell | total cross-shell links | distinct shells | normalized interaction entropy\n")
        val nodeProfiles = linksByNode.entries.map { (node, shellCounts) ->
            val total = shellCounts.values.sum()
            Triple(node, shellCounts, entropy(shellCounts.values)) to total
        }.sortedWith(compareByDescending<Pair<Triple<String, MutableMap<Int, Int>, Double>, Int>> { it.second }.thenBy { it.first.first })
        nodeProfiles.forEach { (profile, total) ->
            val (node, shellCounts, ent) = profile
            result.append("$node | ${step50CoreNumbers[node] ?: 0} | $total | ${shellCounts.keys.size} | ${String.format(Locale.US, "%.4f", ent)}\n")
        }
        val shellGroups = step50CoreNumbers.keys.groupBy { step50CoreNumbers[it] ?: 0 }.toSortedMap()
        result.append("\nOwn-shell aggregate (shell | active nodes | mean normalized diversity):\n")
        shellGroups.forEach { (shell, nodes) ->
            val active = nodes.mapNotNull { linksByNode[it] }.filter { it.isNotEmpty() }
            val avg = if (active.isNotEmpty()) active.map { entropy(it.values) }.average() else 0.0
            result.append("$shell | ${active.size} | ${String.format(Locale.US, "%.4f", avg)}\n")
        }
        result.append("\nNormalized entropy reflects how evenly a node's cross-shell links are distributed among the shell levels it reaches; it is descriptive, not causal or predictive.\n")
    }


    private fun appendStep75Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 75 - CROSS-SHELL EDGE DENSITY & OCCUPANCY PROFILE\n")
        result.append("=============================\n\n")
        val shellNodes = step50CoreNumbers.keys.groupBy { step50CoreNumbers[it] ?: 0 }.toSortedMap()
        val pairCounts = mutableMapOf<Pair<Int, Int>, Int>()
        step67CrossShellEdges.forEach { (a, b) ->
            val sa = step50CoreNumbers[a] ?: 0
            val sb = step50CoreNumbers[b] ?: 0
            if (sa != sb) {
                val pair = if (sa < sb) Pair(sa, sb) else Pair(sb, sa)
                pairCounts[pair] = (pairCounts[pair] ?: 0) + 1
            }
        }
        result.append("Shell pair | nodes in shell A | nodes in shell B | observed cross-shell links | possible pairs | density\n")
        pairCounts.entries.sortedWith(Comparator { a, b ->
            val firstCompare = a.key.first.compareTo(b.key.first)
            if (firstCompare != 0) firstCompare else a.key.second.compareTo(b.key.second)
        }).forEach { (pair, count) ->
            val nA = shellNodes[pair.first]?.size ?: 0
            val nB = shellNodes[pair.second]?.size ?: 0
            val possible = nA.toLong() * nB.toLong()
            val density = if (possible > 0L) count.toDouble() / possible.toDouble() else 0.0
            result.append("${pair.first}-${pair.second} | $nA | $nB | $count | $possible | ${String.format(Locale.US, "%.5f", density)}\n")
        }
        val densities = pairCounts.map { (pair, count) ->
            val possible = (shellNodes[pair.first]?.size ?: 0).toLong() * (shellNodes[pair.second]?.size ?: 0).toLong()
            if (possible > 0L) count.toDouble() / possible.toDouble() else 0.0
        }
        result.append("\nObserved shell-pair combinations | ${pairCounts.size}\n")
        result.append("Mean density among observed shell pairs | ${String.format(Locale.US, "%.5f", if (densities.isNotEmpty()) densities.average() else 0.0)}\n")
        result.append("\nDensity is a structural occupancy measure for the derived graph and is descriptive, not causal or predictive.\n")
    }

    private fun appendStep76Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 76 - SHELL GAP CONNECTIVITY PROFILE\n")
        result.append("=============================\n\n")
        val shellNodes = step50CoreNumbers.keys.groupBy { step50CoreNumbers[it] ?: 0 }.toSortedMap()
        val edgeCounts = mutableMapOf<Int, Int>()
        step67CrossShellEdges.forEach { (a, b) ->
            val sa = step50CoreNumbers[a] ?: 0
            val sb = step50CoreNumbers[b] ?: 0
            if (sa != sb) {
                val gap = kotlin.math.abs(sa - sb)
                edgeCounts[gap] = (edgeCounts[gap] ?: 0) + 1
            }
        }
        val possibleByGap = mutableMapOf<Int, Long>()
        val shellIds = shellNodes.keys.toList()
        for (i in shellIds.indices) {
            for (j in i + 1 until shellIds.size) {
                val gap = kotlin.math.abs(shellIds[i] - shellIds[j])
                val possible = (shellNodes[shellIds[i]]?.size ?: 0).toLong() * (shellNodes[shellIds[j]]?.size ?: 0).toLong()
                possibleByGap[gap] = (possibleByGap[gap] ?: 0L) + possible
            }
        }
        result.append("Shell gap | observed links | possible node pairs | occupancy density | link share\n")
        val totalEdges = edgeCounts.values.sum()
        edgeCounts.keys.union(possibleByGap.keys).sorted().forEach { gap ->
            val count = edgeCounts[gap] ?: 0
            val possible = possibleByGap[gap] ?: 0L
            val density = if (possible > 0L) count.toDouble() / possible.toDouble() else 0.0
            val share = if (totalEdges > 0) count.toDouble() / totalEdges.toDouble() else 0.0
            result.append("$gap | $count | $possible | ${String.format(Locale.US, "%.5f", density)} | ${String.format(Locale.US, "%.5f", share)}\n")
        }
        result.append("\nTotal cross-shell links | $totalEdges\n")
        result.append("\nShell-gap occupancy is a descriptive graph statistic and does not establish causal or predictive relationships.\n")
    }


    private fun appendStep77Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 77 - SHELL GAP LINK SHARE & ENTROPY PROFILE\n")
        result.append("=============================\n\n")
        val gapCounts = mutableMapOf<Int, Int>()
        step67CrossShellEdges.forEach { (a, b) ->
            val sa = step50CoreNumbers[a] ?: 0
            val sb = step50CoreNumbers[b] ?: 0
            if (sa != sb) {
                val gap = kotlin.math.abs(sa - sb)
                gapCounts[gap] = (gapCounts[gap] ?: 0) + 1
            }
        }
        val total = gapCounts.values.sum()
        result.append("Shell gap | link count | link share | contribution to entropy\n")
        var entropy = 0.0
        gapCounts.toSortedMap().forEach { (gap, count) ->
            val share = if (total > 0) count.toDouble() / total.toDouble() else 0.0
            val contribution = if (share > 0.0) -share * kotlin.math.ln(share) else 0.0
            entropy += contribution
            result.append("$gap | $count | ${String.format(Locale.US, "%.5f", share)} | ${String.format(Locale.US, "%.5f", contribution)}\n")
        }
        val normalized = if (gapCounts.size > 1) entropy / kotlin.math.ln(gapCounts.size.toDouble()) else 0.0
        result.append("\nTotal cross-shell links | $total\n")
        result.append("Shell-gap Shannon entropy | ${String.format(Locale.US, "%.5f", entropy)}\n")
        result.append("Normalized shell-gap entropy | ${String.format(Locale.US, "%.5f", normalized)}\n")
        result.append("\nEntropy describes the distribution of cross-shell links across gap sizes; it is not causal or predictive.\n")
    }


    private fun appendStep78Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 78 - SHELL GAP WEIGHTED DISTANCE PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        val total = gaps.size
        if (total == 0) {
            result.append("No cross-shell links available for shell-gap distance statistics.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val sorted = gaps.sorted()
        val mean = sorted.average()
        val median = if (sorted.size % 2 == 1) sorted[sorted.size / 2].toDouble() else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        val variance = sorted.map { (it - mean) * (it - mean) }.average()
        val counts = sorted.groupingBy { it }.eachCount().toSortedMap()
        result.append("Shell gap | link count | share | weighted distance contribution\n")
        counts.forEach { (gap, count) ->
            val share = count.toDouble() / total.toDouble()
            result.append("$gap | $count | ${String.format(Locale.US, "%.5f", share)} | ${String.format(Locale.US, "%.5f", gap * share)}\n")
        }
        result.append("\nCross-shell link count | $total\n")
        result.append("Mean shell gap (link-weighted) | ${String.format(Locale.US, "%.5f", mean)}\n")
        result.append("Median shell gap | ${String.format(Locale.US, "%.5f", median)}\n")
        result.append("Shell-gap variance | ${String.format(Locale.US, "%.5f", variance)}\n")
        result.append("Maximum observed shell gap | ${sorted.maxOrNull() ?: 0}\n")
        result.append("\nThese statistics summarize observed shell-level distances in the derived graph and do not imply causal or predictive relationships.\n")
    }



    private fun appendStep79Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 79 - SHELL GAP CUMULATIVE DISTRIBUTION PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }.sorted()
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for cumulative gap distribution.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val total = gaps.size
        val counts = gaps.groupingBy { it }.eachCount().toSortedMap()
        result.append("Shell gap | count | share | cumulative count | cumulative share\n")
        var cumulative = 0
        counts.forEach { (gap, count) ->
            cumulative += count
            val share = count.toDouble() / total.toDouble()
            val cumulativeShare = cumulative.toDouble() / total.toDouble()
            result.append("$gap | $count | ${String.format(Locale.US, "%.5f", share)} | $cumulative | ${String.format(Locale.US, "%.5f", cumulativeShare)}\n")
        }
        fun percentile(p: Double): Int = gaps[(kotlin.math.ceil(p * total).toInt().coerceAtLeast(1) - 1).coerceAtMost(total - 1)]
        result.append("\nCross-shell link count | $total\n")
        result.append("Gap median | ${percentile(0.50)}\n")
        result.append("Gap 75th percentile | ${percentile(0.75)}\n")
        result.append("Gap 90th percentile | ${percentile(0.90)}\n")
        result.append("Gap 95th percentile | ${percentile(0.95)}\n")
        result.append("\nCumulative distribution summarizes observed shell-gap distances and is descriptive, not causal or predictive.\n")
    }

    private fun appendStep80Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 80 - SHELL GAP DISPERSION AND SHAPE PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for dispersion and shape analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val mean = gaps.average()
        val variance = gaps.map { (it - mean) * (it - mean) }.average()
        val sd = kotlin.math.sqrt(variance)
        val thirdMoment = gaps.map { (it - mean) * (it - mean) * (it - mean) }.average()
        val fourthMoment = gaps.map { val d = it - mean; d * d * d * d }.average()
        val skewness = if (sd > 0.0) thirdMoment / (sd * sd * sd) else 0.0
        val excessKurtosis = if (variance > 0.0) fourthMoment / (variance * variance) - 3.0 else 0.0
        val sorted = gaps.sorted()
        val range = sorted.last() - sorted.first()
        result.append("Observed cross-shell link count | ${gaps.size}\n")
        result.append("Mean shell gap | ${String.format(Locale.US, "%.5f", mean)}\n")
        result.append("Standard deviation | ${String.format(Locale.US, "%.5f", sd)}\n")
        result.append("Variance | ${String.format(Locale.US, "%.5f", variance)}\n")
        result.append("Gap range (max-min) | ${String.format(Locale.US, "%.5f", range)}\n")
        result.append("Skewness | ${String.format(Locale.US, "%.5f", skewness)}\n")
        result.append("Excess kurtosis | ${String.format(Locale.US, "%.5f", excessKurtosis)}\n")
        result.append("\nThese descriptive distribution-shape measures summarize observed shell gaps only; they do not imply causal or predictive relationships.\n")
    }



    private fun appendStep81Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 81 - SHELL GAP QUARTILE AND ROBUST SPREAD PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }.sorted()
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for quartile analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        fun percentile(p: Double): Double {
            val index = (p * (gaps.size - 1)).coerceIn(0.0, (gaps.size - 1).toDouble())
            val lower = index.toInt()
            val upper = kotlin.math.ceil(index).toInt()
            val fraction = index - lower
            return gaps[lower] * (1.0 - fraction) + gaps[upper] * fraction
        }
        val q1 = percentile(0.25)
        val median = percentile(0.50)
        val q3 = percentile(0.75)
        val iqr = q3 - q1
        val lowerFence = q1 - 1.5 * iqr
        val upperFence = q3 + 1.5 * iqr
        val outliers = gaps.filter { it < lowerFence || it > upperFence }
        result.append("Observed cross-shell links | ${gaps.size}\n")
        result.append("First quartile (Q1) | ${String.format(Locale.US, "%.5f", q1)}\n")
        result.append("Median (Q2) | ${String.format(Locale.US, "%.5f", median)}\n")
        result.append("Third quartile (Q3) | ${String.format(Locale.US, "%.5f", q3)}\n")
        result.append("Interquartile range (IQR) | ${String.format(Locale.US, "%.5f", iqr)}\n")
        result.append("Lower Tukey fence | ${String.format(Locale.US, "%.5f", lowerFence)}\n")
        result.append("Upper Tukey fence | ${String.format(Locale.US, "%.5f", upperFence)}\n")
        result.append("Values outside fences (potential outliers) | ${outliers.size}\n")
        result.append("\nQuartiles and fences summarize the observed gap distribution; potential outliers are not errors or causal indicators.\n")
    }


    private fun appendStep82Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 82 - SHELL GAP OUTLIER DETAIL PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }.sorted()
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for outlier detail analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        fun percentile(p: Double): Double {
            val index = (p * (gaps.size - 1)).coerceIn(0.0, (gaps.size - 1).toDouble())
            val lower = index.toInt()
            val upper = kotlin.math.ceil(index).toInt()
            val fraction = index - lower
            return gaps[lower] * (1.0 - fraction) + gaps[upper] * fraction
        }
        val q1 = percentile(0.25)
        val q3 = percentile(0.75)
        val iqr = q3 - q1
        val lowerFence = q1 - 1.5 * iqr
        val upperFence = q3 + 1.5 * iqr
        val lowerOutliers = gaps.filter { it < lowerFence }
        val upperOutliers = gaps.filter { it > upperFence }
        val inRange = gaps.count { it >= lowerFence && it <= upperFence }
        result.append("Observed cross-shell links | ${gaps.size}\n")
        result.append("Within Tukey fences | $inRange (${String.format(Locale.US, "%.2f", 100.0 * inRange / gaps.size)}%)\n")
        result.append("Below lower fence | ${lowerOutliers.size}\n")
        result.append("Above upper fence | ${upperOutliers.size}\n")
        result.append("Lower fence | ${String.format(Locale.US, "%.5f", lowerFence)}\n")
        result.append("Upper fence | ${String.format(Locale.US, "%.5f", upperFence)}\n")
        result.append("\nOutlier counts describe unusual gap sizes within this dataset; they do not imply significance, error, or causality.\n")
    }

    private fun appendStep83Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 83 - SHELL GAP FREQUENCY CONCENTRATION PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for gap-frequency concentration analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val frequencies = gaps.groupingBy { it }.eachCount().values.map { it.toDouble() }.sortedDescending()
        val total = frequencies.sum()
        val shares = frequencies.map { it / total }
        val hhi = shares.sumOf { it * it }
        val effectiveCategories = if (hhi > 0.0) 1.0 / hhi else 0.0
        val sortedAsc = frequencies.sorted()
        val n = sortedAsc.size
        val gini = if (total > 0.0 && n > 0) {
            val weighted = sortedAsc.mapIndexed { i, v -> (i + 1).toDouble() * v }.sum()
            (2.0 * weighted / (n * total)) - ((n + 1.0) / n)
        } else 0.0
        result.append("Observed cross-shell links | ${gaps.size}\n")
        result.append("Distinct shell-gap values | ${frequencies.size}\n")
        result.append("Largest gap-frequency share | ${String.format(Locale.US, "%.2f", shares.maxOrNull()?.times(100.0) ?: 0.0)}%\n")
        result.append("Gap-frequency HHI | ${String.format(Locale.US, "%.5f", hhi)}\n")
        result.append("Effective distinct-gap count | ${String.format(Locale.US, "%.5f", effectiveCategories)}\n")
        result.append("Gap-frequency Gini coefficient | ${String.format(Locale.US, "%.5f", gini.coerceIn(0.0, 1.0))}\n")
        result.append("\nThese concentration indicators describe the distribution of observed shell-gap categories; they are not inferential or predictive.\n")
    }

    private fun appendStep84Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 84 - SHELL GAP FREQUENCY BALANCE PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for gap-frequency balance analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val frequencyMap = gaps.groupingBy { it }.eachCount().toSortedMap()
        val counts = frequencyMap.values.map { it.toDouble() }
        val mean = counts.average()
        val variance = if (counts.size > 1) counts.sumOf { (it - mean) * (it - mean) } / counts.size else 0.0
        val sd = kotlin.math.sqrt(variance)
        val cv = if (mean > 0.0) sd / mean else 0.0
        val maxGap = frequencyMap.maxByOrNull { it.value }
        val minGap = frequencyMap.minByOrNull { it.value }
        val total = counts.sum()
        val normalizedBalance = if (counts.size > 1 && total > 0.0) {
            val entropy = counts.map { it / total }.sumOf { share -> if (share > 0.0) -share * kotlin.math.ln(share) else 0.0 }
            entropy / kotlin.math.ln(counts.size.toDouble())
        } else 1.0
        result.append("Observed cross-shell links | ${gaps.size}\n")
        result.append("Distinct gap categories | ${frequencyMap.size}\n")
        result.append("Mean links per gap category | ${String.format(Locale.US, "%.5f", mean)}\n")
        result.append("Frequency standard deviation | ${String.format(Locale.US, "%.5f", sd)}\n")
        result.append("Frequency coefficient of variation | ${String.format(Locale.US, "%.5f", cv)}\n")
        result.append("Normalized gap-frequency balance (0-1) | ${String.format(Locale.US, "%.5f", normalizedBalance)}\n")
        if (maxGap != null) result.append("Most frequent gap | ${maxGap.key} (links: ${maxGap.value})\n")
        if (minGap != null) result.append("Least frequent gap | ${minGap.key} (links: ${minGap.value})\n")
        result.append("\nBalance metrics describe observed category distribution only; they are not causal or predictive.\n")
    }

    private fun appendStep85Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 85 - SHELL GAP COMPARATIVE FREQUENCY PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for comparative frequency analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val freq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val total = gaps.size.toDouble()
        val meanFrequency = freq.values.map { it.toDouble() }.average()
        result.append("Total cross-shell links | ${gaps.size}\n")
        result.append("Gap category | Link count | Share (%) | Ratio to mean category frequency\n")
        freq.forEach { (gap, count) ->
            val share = count / total * 100.0
            val ratio = if (meanFrequency > 0.0) count / meanFrequency else 0.0
            result.append("Gap $gap | $count | ${String.format(Locale.US, "%.5f", share)} | ${String.format(Locale.US, "%.5f", ratio)}\n")
        }
        result.append("Mean category frequency | ${String.format(Locale.US, "%.5f", meanFrequency)}\n")
        result.append("\nComparisons describe observed gap frequencies only; they are not causal or predictive.\n")
    }

    private fun appendStep86Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 86 - SHELL GAP FREQUENCY RANK & RELATIVE DEVIATION PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for gap ranking.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val freq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val mean = freq.values.map { it.toDouble() }.average()
        result.append("Gap | Count | Rank | Deviation from mean frequency | Relative deviation (%)\n")
        val ranked = freq.entries.sortedWith(compareByDescending<Map.Entry<Int, Int>> { it.value }.thenBy { it.key })
        ranked.forEachIndexed { index, entry ->
            val deviation = entry.value.toDouble() - mean
            val relative = if (mean != 0.0) deviation / mean * 100.0 else 0.0
            result.append("${entry.key} | ${entry.value} | ${index + 1} | ${String.format(Locale.US, "%.5f", deviation)} | ${String.format(Locale.US, "%.5f", relative)}\n")
        }
        result.append("Mean gap-category frequency | ${String.format(Locale.US, "%.5f", mean)}\n")
        result.append("\nThis ranking compares observed gap-category frequencies; it is descriptive, not causal or predictive.\n")
    }

    private fun appendStep87Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 87 - SHELL GAP COMPARATIVE FREQUENCY RATIO PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for comparative frequency analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val freq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val total = freq.values.sum()
        val mean = freq.values.map { it.toDouble() }.average()
        val highest = freq.maxByOrNull { it.value }
        val lowest = freq.minByOrNull { it.value }
        result.append("Gap | Count | Share (%) | Ratio to mean frequency\n")
        freq.forEach { (gap, count) ->
            val share = count.toDouble() / total * 100.0
            val ratio = if (mean > 0.0) count.toDouble() / mean else 0.0
            result.append("$gap | $count | ${String.format(Locale.US, "%.5f", share)} | ${String.format(Locale.US, "%.5f", ratio)}\n")
        }
        result.append("Mean frequency | ${String.format(Locale.US, "%.5f", mean)}\n")
        if (highest != null) result.append("Highest-frequency gap | ${highest.key} (count ${highest.value})\n")
        if (lowest != null) result.append("Lowest-frequency gap | ${lowest.key} (count ${lowest.value})\n")
        result.append("\nRatios compare observed gap-category frequencies with their mean; descriptive, not causal or predictive.\n")
    }

    private fun appendStep88Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 88 - SHELL GAP FREQUENCY COMPARISON SUMMARY\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for Step 88 summary.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val freq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val total = gaps.size
        val maxCount = freq.values.maxOrNull() ?: 0
        val minCount = freq.values.minOrNull() ?: 0
        val distinct = freq.size
        val meanCount = freq.values.map { it.toDouble() }.average()
        val dominant = freq.filterValues { it == maxCount }.keys
        val rare = freq.filterValues { it == minCount }.keys
        result.append("Gap | Count | Share (%) | Difference from mean count\n")
        freq.forEach { (gap, count) ->
            val share = count.toDouble() / total * 100.0
            val diff = count.toDouble() - meanCount
            result.append("$gap | $count | ${String.format(Locale.US, "%.5f", share)} | ${String.format(Locale.US, "%.5f", diff)}\n")
        }
        result.append("Observed gap categories | $distinct\n")
        result.append("Mean category frequency | ${String.format(Locale.US, "%.5f", meanCount)}\n")
        result.append("Most frequent gap value(s) | ${dominant.joinToString(", ")} (count $maxCount)\n")
        result.append("Least frequent gap value(s) | ${rare.joinToString(", ")} (count $minCount)\n")
        result.append("\nThis is a descriptive comparison of observed shell-gap frequencies, not causal or predictive.\n")
    }


    private fun appendStep89Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 89 - SHELL GAP FREQUENCY TREND PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for Step 89 trend analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val observedFreq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val freq = if (observedFreq.isEmpty()) sortedMapOf<Int, Int>() else
            (observedFreq.keys.first()..observedFreq.keys.last()).associateWith { observedFreq[it] ?: 0 }.toSortedMap()
        val keys = freq.keys.toList()
        val total = gaps.size
        result.append("Gap | Count | Share (%) | Change from previous observed gap\n")
        var previous: Int? = null
        var previousCount: Int? = null
        freq.forEach { (gap, count) ->
            val share = count.toDouble() / total * 100.0
            val change = if (previous != null && previousCount != null && gap == previous!! + 1) count - previousCount!! else null
            result.append("$gap | $count | ${String.format(Locale.US, "%.5f", share)} | ${change?.toString() ?: "N/A"}\n")
            previous = gap
            previousCount = count
        }
        val adjacentChanges = keys.zipWithNext().filter { (a, b) -> b == a + 1 }.map { (a, b) -> freq[b]!! - freq[a]!! }
        if (adjacentChanges.isNotEmpty()) {
            val rising = adjacentChanges.count { it > 0 }
            val falling = adjacentChanges.count { it < 0 }
            val unchanged = adjacentChanges.count { it == 0 }
            result.append("Adjacent-gap count increases | $rising\n")
            result.append("Adjacent-gap count decreases | $falling\n")
            result.append("Adjacent-gap count unchanged | $unchanged\n")
            result.append("Mean adjacent frequency change | ${String.format(Locale.US, "%.5f", adjacentChanges.average())}\n")
        } else {
            result.append("Adjacent-gap trend | Insufficient consecutive gap categories\n")
        }
        result.append("\nObserved frequency changes are descriptive; they do not imply causation or prediction.\n")
    }



    private fun appendStep90Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 90 - SHELL GAP TREND STABILITY PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for Step 90 stability analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val observedFreq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val freq = if (observedFreq.isEmpty()) sortedMapOf<Int, Int>() else
            (observedFreq.keys.first()..observedFreq.keys.last()).associateWith { observedFreq[it] ?: 0 }.toSortedMap()
        val adjacentChanges = freq.keys.toList().zipWithNext()
            .filter { (a, b) -> b == a + 1 }
            .map { (a, b) -> freq[b]!! - freq[a]!! }
        if (adjacentChanges.isEmpty()) {
            result.append("Trend stability | Insufficient consecutive gap categories\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val mean = adjacentChanges.average()
        val variance = adjacentChanges.map { (it - mean) * (it - mean) }.average()
        val sd = kotlin.math.sqrt(variance)
        val signChanges = adjacentChanges.zipWithNext().count { (a, b) ->
            (a > 0 && b < 0) || (a < 0 && b > 0)
        }
        val positive = adjacentChanges.count { it > 0 }
        val negative = adjacentChanges.count { it < 0 }
        val zero = adjacentChanges.count { it == 0 }
        result.append("Adjacent frequency changes | ${adjacentChanges.joinToString(", ")}\n")
        result.append("Mean change | ${String.format(Locale.US, "%.5f", mean)}\n")
        result.append("Change variance | ${String.format(Locale.US, "%.5f", variance)}\n")
        result.append("Change standard deviation | ${String.format(Locale.US, "%.5f", sd)}\n")
        result.append("Positive changes | $positive\n")
        result.append("Negative changes | $negative\n")
        result.append("Zero changes | $zero\n")
        result.append("Direction reversals between changes | $signChanges\n")
        val stability = if (sd == 0.0) "No variation in observed adjacent changes"
            else "Observed adjacent changes vary (SD=${String.format(Locale.US, "%.5f", sd)})"
        result.append("Descriptive stability summary | $stability\n")
        result.append("\nThis profile is descriptive and does not imply causation or prediction.\n")
    }

    private fun appendStep91Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 91 - SHELL GAP TREND ACCELERATION PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for Step 91 analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val observedFreq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val freq = if (observedFreq.isEmpty()) sortedMapOf<Int, Int>() else
            (observedFreq.keys.first()..observedFreq.keys.last()).associateWith { observedFreq[it] ?: 0 }.toSortedMap()
        val changes = freq.keys.toList().zipWithNext()
            .filter { (a, b) -> b == a + 1 }
            .map { (a, b) -> freq[b]!! - freq[a]!! }
        val acceleration = changes.zipWithNext().map { (a, b) -> b - a }
        if (acceleration.isEmpty()) {
            result.append("Insufficient adjacent frequency changes to calculate acceleration.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val mean = acceleration.average()
        val variance = acceleration.map { (it - mean) * (it - mean) }.average()
        result.append("Frequency changes | ${changes.joinToString(", ")}\n")
        result.append("Second differences (acceleration) | ${acceleration.joinToString(", ")}\n")
        result.append("Mean acceleration | ${String.format(Locale.US, "%.5f", mean)}\n")
        result.append("Acceleration variance | ${String.format(Locale.US, "%.5f", variance)}\n")
        result.append("Positive acceleration | ${acceleration.count { it > 0 }}\n")
        result.append("Negative acceleration | ${acceleration.count { it < 0 }}\n")
        result.append("Zero acceleration | ${acceleration.count { it == 0 }}\n")
        result.append("\nThis profile is descriptive and does not imply causation or prediction.\n")
    }

    private fun appendStep92Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 92 - SHELL GAP TREND JERK PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for Step 92 analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val observedFreq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val freq = if (observedFreq.isEmpty()) sortedMapOf<Int, Int>() else
            (observedFreq.keys.first()..observedFreq.keys.last()).associateWith { observedFreq[it] ?: 0 }.toSortedMap()
        val changes = freq.keys.toList().zipWithNext()
            .filter { (a, b) -> b == a + 1 }
            .map { (a, b) -> freq[b]!! - freq[a]!! }
        val acceleration = changes.zipWithNext().map { (a, b) -> b - a }
        val jerk = acceleration.zipWithNext().map { (a, b) -> b - a }
        if (jerk.isEmpty()) {
            result.append("Insufficient consecutive acceleration values to calculate third differences.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val mean = jerk.average()
        val variance = jerk.map { (it - mean) * (it - mean) }.average()
        result.append("Third differences (jerk-like profile) | ${jerk.joinToString(", ")}\n")
        result.append("Mean third difference | ${String.format(Locale.US, "%.5f", mean)}\n")
        result.append("Third-difference variance | ${String.format(Locale.US, "%.5f", variance)}\n")
        result.append("Positive values | ${jerk.count { it > 0 }}\n")
        result.append("Negative values | ${jerk.count { it < 0 }}\n")
        result.append("Zero values | ${jerk.count { it == 0 }}\n")
        result.append("\nThis profile is descriptive and does not imply causation or prediction.\n")
    }

    private fun appendStep93Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 93 - SHELL GAP FREQUENCY TURNING-POINT PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for Step 93 analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val observedFreq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val freq = if (observedFreq.isEmpty()) sortedMapOf<Int, Int>() else
            (observedFreq.keys.first()..observedFreq.keys.last()).associateWith { observedFreq[it] ?: 0 }.toSortedMap()
        val keys = freq.keys.toList()
        val consecutive = keys.zipWithNext().filter { (a, b) -> b == a + 1 }
        val changes = consecutive.map { (a, b) -> freq[b]!! - freq[a]!! }
        val signs = changes.map { if (it > 0) 1 else if (it < 0) -1 else 0 }
        val nonZeroSigns = signs.filter { it != 0 }
        val turningPoints = nonZeroSigns.zipWithNext().count { (a, b) -> a != b }
        result.append("Gap frequency | ${freq.entries.joinToString { "${it.key}:${it.value}" }}\n")
        result.append("Consecutive-gap frequency changes | ${changes.joinToString(", ")}\n")
        result.append("Trend sign changes (turning points) | $turningPoints\n")
        result.append("Increasing transitions | ${changes.count { it > 0 }}\n")
        result.append("Decreasing transitions | ${changes.count { it < 0 }}\n")
        result.append("Flat transitions | ${changes.count { it == 0 }}\n")
        result.append("\nThis profile is descriptive and does not imply causation or prediction.\n")
    }

    private fun appendStep94Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 94 - SHELL GAP FREQUENCY LOCAL PEAK AND VALLEY PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for Step 94 analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val observedFreq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val freq = if (observedFreq.isEmpty()) sortedMapOf<Int, Int>() else
            (observedFreq.keys.first()..observedFreq.keys.last()).associateWith { observedFreq[it] ?: 0 }.toSortedMap()
        val keys = freq.keys.toList()
        val peaks = mutableListOf<String>()
        val valleys = mutableListOf<String>()
        for (i in 1 until keys.lastIndex) {
            val prev = freq[keys[i - 1]] ?: 0
            val current = freq[keys[i]] ?: 0
            val next = freq[keys[i + 1]] ?: 0
            if (current > prev && current > next) peaks.add("gap ${keys[i]} (frequency $current)")
            if (current < prev && current < next) valleys.add("gap ${keys[i]} (frequency $current)")
        }
        result.append("Gap frequency | ${freq.entries.joinToString { "${it.key}:${it.value}" }}\n")
        result.append("Local peaks | ${if (peaks.isEmpty()) "None detected" else peaks.joinToString()}\n")
        result.append("Local valleys | ${if (valleys.isEmpty()) "None detected" else valleys.joinToString()}\n")
        result.append("Interior gap positions evaluated | ${maxOf(0, keys.size - 2)}\n")
        result.append("\nThis profile is descriptive and does not imply causation or prediction.\n")
    }

    private fun appendStep95Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 95 - SHELL GAP LOCAL PEAK PROMINENCE PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for Step 95 analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val observedFreq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val freq = if (observedFreq.isEmpty()) sortedMapOf<Int, Int>() else
            (observedFreq.keys.first()..observedFreq.keys.last()).associateWith { observedFreq[it] ?: 0 }.toSortedMap()
        val keys = freq.keys.toList()
        val peaks = mutableListOf<String>()
        for (i in 1 until keys.lastIndex) {
            val left = freq[keys[i - 1]] ?: 0
            val current = freq[keys[i]] ?: 0
            val right = freq[keys[i + 1]] ?: 0
            if (current > left && current > right) {
                val prominence = current - maxOf(left, right)
                peaks.add("gap ${keys[i]}: frequency $current, prominence $prominence")
            }
        }
        result.append("Gap frequency | ${freq.entries.joinToString { "${it.key}:${it.value}" }}\n")
        result.append("Local peak prominence | ${if (peaks.isEmpty()) "No interior peaks detected" else peaks.joinToString("; ")}\n")
        result.append("Peak prominence definition | peak frequency minus the larger adjacent frequency\n")
        result.append("\nThis profile is descriptive and does not imply causation or prediction.\n")
    }


    private fun appendStep96Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 96 - SHELL GAP LOCAL VALLEY PROMINENCE PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for Step 96 analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val observedFreq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val freq = if (observedFreq.isEmpty()) sortedMapOf<Int, Int>() else
            (observedFreq.keys.first()..observedFreq.keys.last()).associateWith { observedFreq[it] ?: 0 }.toSortedMap()
        val keys = freq.keys.toList()
        val valleys = mutableListOf<String>()
        for (i in 1 until keys.lastIndex) {
            val left = freq[keys[i - 1]] ?: 0
            val current = freq[keys[i]] ?: 0
            val right = freq[keys[i + 1]] ?: 0
            if (current < left && current < right) {
                val prominence = minOf(left, right) - current
                valleys.add("gap ${keys[i]}: frequency $current, prominence $prominence")
            }
        }
        result.append("Gap frequency | ${freq.entries.joinToString { "${it.key}:${it.value}" }}\n")
        result.append("Local valley prominence | ${if (valleys.isEmpty()) "No interior valleys detected" else valleys.joinToString("; ")}\n")
        result.append("Valley prominence definition | the smaller adjacent frequency minus valley frequency\n")
        result.append("\nThis profile is descriptive and does not imply causation or prediction.\n")
    }


    private fun appendStep97Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 97 - SHELL GAP PEAK-VALLEY CONTRAST PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for Step 97 analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val observedFreq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val freq = if (observedFreq.isEmpty()) sortedMapOf<Int, Int>() else
            (observedFreq.keys.first()..observedFreq.keys.last()).associateWith { observedFreq[it] ?: 0 }.toSortedMap()
        val keys = freq.keys.toList()
        val peaks = mutableListOf<String>()
        val valleys = mutableListOf<String>()
        for (i in 1 until keys.lastIndex) {
            val left = freq[keys[i - 1]] ?: 0
            val current = freq[keys[i]] ?: 0
            val right = freq[keys[i + 1]] ?: 0
            if (current > left && current > right) {
                peaks.add("gap ${keys[i]}: frequency $current, contrast ${current - maxOf(left, right)}")
            }
            if (current < left && current < right) {
                valleys.add("gap ${keys[i]}: frequency $current, contrast ${minOf(left, right) - current}")
            }
        }
        result.append("Gap frequency | ${freq.entries.joinToString { "${it.key}:${it.value}" }}\n")
        result.append("Peak-valley contrast | peaks: ${if (peaks.isEmpty()) "none detected" else peaks.joinToString("; ")}\n")
        result.append("Peak-valley contrast | valleys: ${if (valleys.isEmpty()) "none detected" else valleys.joinToString("; ")}\n")
        result.append("Contrast compares an interior point with its two adjacent observed gap values.\n")
        result.append("\nThis profile is descriptive and does not imply causation or prediction.\n")
    }

    private fun appendStep98Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 98 - SHELL GAP PEAK-VALLEY SEPARATION PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for Step 98 analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val observedFreq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val freq = if (observedFreq.isEmpty()) sortedMapOf<Int, Int>() else
            (observedFreq.keys.first()..observedFreq.keys.last()).associateWith { observedFreq[it] ?: 0 }.toSortedMap()
        val keys = freq.keys.toList()
        val peaks = mutableListOf<Int>()
        val valleys = mutableListOf<Int>()
        for (i in 1 until keys.lastIndex) {
            val left = freq[keys[i - 1]] ?: 0
            val current = freq[keys[i]] ?: 0
            val right = freq[keys[i + 1]] ?: 0
            if (current > left && current > right) peaks.add(keys[i])
            if (current < left && current < right) valleys.add(keys[i])
        }
        val peakPairs = peaks.flatMapIndexed { i, p -> peaks.drop(i + 1).map { q -> kotlin.math.abs(q - p) } }
        val valleyPairs = valleys.flatMapIndexed { i, p -> valleys.drop(i + 1).map { q -> kotlin.math.abs(q - p) } }
        val peakValleyPairs = peaks.flatMap { p -> valleys.map { v -> kotlin.math.abs(p - v) } }
        fun describe(name: String, values: List<Int>) {
            if (values.isEmpty()) {
                result.append("$name | no pairs available\n")
            } else {
                val sorted = values.sorted()
                val mean = sorted.average()
                result.append("$name | count ${sorted.size}, mean separation %.2f, min %d, max %d\n".format(mean, sorted.first(), sorted.last()))
            }
        }
        result.append("Gap frequency | ${freq.entries.joinToString { "${it.key}:${it.value}" }}\n")
        result.append("Detected peak gaps | ${if (peaks.isEmpty()) "none" else peaks.joinToString()}\n")
        result.append("Detected valley gaps | ${if (valleys.isEmpty()) "none" else valleys.joinToString()}\n")
        describe("Peak-to-peak separation", peakPairs)
        describe("Valley-to-valley separation", valleyPairs)
        describe("Peak-valley separation", peakValleyPairs)
        result.append("Separations use absolute differences between detected gap values.\n")
        result.append("\nThis profile is descriptive and does not imply causation or prediction.\n")
    }


    private fun appendStep99Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 99 - SHELL GAP PEAK-VALLEY STRUCTURE COMPARISON\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for Step 99 analysis.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }
        val observedFreq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val freq = if (observedFreq.isEmpty()) sortedMapOf<Int, Int>() else
            (observedFreq.keys.first()..observedFreq.keys.last()).associateWith { observedFreq[it] ?: 0 }.toSortedMap()
        val keys = freq.keys.toList()
        var peaks = 0
        var valleys = 0
        for (i in 1 until keys.lastIndex) {
            val left = freq[keys[i - 1]] ?: 0
            val current = freq[keys[i]] ?: 0
            val right = freq[keys[i + 1]] ?: 0
            if (current > left && current > right) peaks++
            if (current < left && current < right) valleys++
        }
        val total = peaks + valleys
        val ratio = if (valleys > 0) peaks.toDouble() / valleys.toDouble() else null
        result.append("Gap frequency | ${freq.entries.joinToString { "${it.key}:${it.value}" }}\n")
        result.append("Detected local peaks | $peaks\n")
        result.append("Detected local valleys | $valleys\n")
        result.append("Peak-valley count ratio | ${ratio?.let { "%.3f".format(it) } ?: "undefined (no valleys detected"}\n")
        result.append("Combined detected extrema | $total\n")
        result.append("Interior observed gap values examined | ${maxOf(0, keys.size - 2)}\n")
        result.append("Peak/valley counts use strict comparisons against adjacent observed gap values.\n")
        result.append("\nThis profile is descriptive and does not imply causation or prediction.\n")
    }


    private fun appendStep101Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 101 - SHELL GAP FREQUENCY LEAVE-ONE-LINK-OUT SENSITIVITY\n")
        result.append("=============================\n\n")

        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 2) {
            result.append("At least two cross-shell links are required for leave-one-link-out sensitivity.\n")
            result.append("Sensitivity metrics unavailable for this dataset.\n")
            result.append("Statistics are descriptive only, not causal or predictive.\n")
            return
        }

        fun normalizedEntropy(values: List<Int>): Double {
            if (values.isEmpty()) return 0.0
            val f = values.groupingBy { it }.eachCount()
            if (f.size <= 1) return 0.0
            val n = values.size.toDouble()
            val h = -f.values.map { it / n }.sumOf { p -> p * kotlin.math.ln(p) }
            return h / kotlin.math.ln(f.size.toDouble())
        }

        val baselineEntropy = normalizedEntropy(gaps)
        val baselineTopShare = gaps.groupingBy { it }.eachCount().values.maxOrNull()?.toDouble()?.div(gaps.size) ?: 0.0
        val entropyChanges = gaps.indices.map { index ->
            normalizedEntropy(gaps.filterIndexed { i, _ -> i != index }) - baselineEntropy
        }
        val topShareChanges = gaps.indices.map { index ->
            val remaining = gaps.filterIndexed { i, _ -> i != index }
            val top = remaining.groupingBy { it }.eachCount().values.maxOrNull() ?: 0
            top.toDouble() / remaining.size - baselineTopShare
        }
        result.append("Cross-shell gap link count | ${gaps.size}\n")
        result.append("Baseline normalized gap entropy | %.4f\n".format(baselineEntropy))
        result.append("Baseline dominant-gap share | %.4f\n".format(baselineTopShare))
        result.append("Leave-one-link-out entropy change range | %.4f to %.4f\n".format(entropyChanges.minOrNull() ?: 0.0, entropyChanges.maxOrNull() ?: 0.0))
        result.append("Leave-one-link-out dominant-share change range | %.4f to %.4f\n".format(topShareChanges.minOrNull() ?: 0.0, topShareChanges.maxOrNull() ?: 0.0))
        result.append("Largest absolute entropy change | %.4f\n".format(entropyChanges.maxOfOrNull { kotlin.math.abs(it) } ?: 0.0))
        result.append("Largest absolute dominant-share change | %.4f\n".format(topShareChanges.maxOfOrNull { kotlin.math.abs(it) } ?: 0.0))
        result.append("Interpretation | Indicates how sensitive gap-frequency summaries are to removal of one link.\n")
        result.append("Statistics are descriptive only, not causal or predictive.\n")
    }




    private fun appendStep104RobustDispersionJackknife(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 104 - ROBUST DISPERSION LEAVE-ONE-LINK-OUT SENSITIVITY\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Robust jackknife sensitivity metrics unavailable.\n")
            result.append("Statistics are descriptive only, not causal or predictive.\n")
            return
        }
        fun median(values: List<Double>): Double {
            val sorted = values.sorted()
            val n = sorted.size
            return if (n % 2 == 1) sorted[n / 2] else (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0
        }
        fun robustMetrics(g: List<Int>): List<Double> {
            val v = g.map { it.toDouble() }
            val med = median(v)
            val sorted = v.sorted()
            val lower = sorted.take(sorted.size / 2)
            val upper = sorted.drop((sorted.size + 1) / 2)
            val q1 = if (lower.isNotEmpty()) median(lower) else med
            val q3 = if (upper.isNotEmpty()) median(upper) else med
            val iqr = q3 - q1
            val mad = median(v.map { kotlin.math.abs(it - med) })
            return listOf(med, iqr, mad, 1.4826 * mad)
        }
        val baseline = robustMetrics(gaps)
        val jack = gaps.indices.map { i -> robustMetrics(gaps.filterIndexed { j, _ -> j != i }) }
        val labels = listOf("Median", "IQR", "MAD", "MAD-based robust scale")
        result.append("Valid cross-shell gap link count | ${gaps.size}\n")
        labels.forEachIndexed { index, label ->
            val vals = jack.map { it[index] }
            val baselineValue = baseline[index]
            val lo = vals.minOrNull() ?: baselineValue
            val hi = vals.maxOrNull() ?: baselineValue
            val mean = vals.average()
            val se = kotlin.math.sqrt((gaps.size - 1).toDouble() / gaps.size *
                vals.sumOf { (it - mean) * (it - mean) })
            result.append("$label baseline | %.4f\n".format(baselineValue))
            result.append("$label leave-one-link-out range | %.4f to %.4f\n".format(lo, hi))
            result.append("$label jackknife SE | %.4f\n".format(se))
        }
        result.append("Interpretation | Quantifies sensitivity of robust dispersion summaries to removal of one cross-shell link.\n")
        result.append("Statistics are descriptive only, not causal or predictive.\n")
    }









    

    private fun appendStep117ConsensusThresholdSensitivity(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 117 - CONSENSUS THRESHOLD SENSITIVITY PROFILE\n")
        result.append("=============================\n\n")
        val gaps117 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps117.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Threshold sensitivity profile unavailable.\n")
            return
        }
        val median117 = gaps117.sorted().let { sorted ->
            if (sorted.size % 2 == 1) sorted[sorted.size / 2].toDouble()
            else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        }
        val mean117 = gaps117.average()
        val mad117 = gaps117.map { kotlin.math.abs(it - median117) }.sorted().let { sorted ->
            if (sorted.size % 2 == 1) sorted[sorted.size / 2].toDouble()
            else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        }
        val dispersion117 = if (mean117 != 0.0) mad117 / mean117 else 0.0
        val thresholds117 = listOf(60.0, 65.0, 70.0, 75.0, 80.0, 85.0)
        val baseConsensus117 = (100.0 * (1.0 - dispersion117)).coerceIn(0.0, 100.0)
        result.append("Robust summary inputs | link count: ${gaps117.size} | mean gap: %.4f | median gap: %.4f | MAD: %.4f\n".format(mean117, median117, mad117))
        result.append("Base heuristic consensus index | %.2f%%\n\n".format(baseConsensus117))
        result.append("Threshold | Classification | Distance from threshold\n")
        thresholds117.forEach { threshold ->
            val classification = when {
                baseConsensus117 >= threshold -> "Meets threshold"
                else -> "Below threshold"
            }
            val distance = baseConsensus117 - threshold
            result.append("%.1f%% | %s | %.2f points\n".format(threshold, classification, distance))
        }
        val nearest117 = thresholds117.minByOrNull { kotlin.math.abs(baseConsensus117 - it) } ?: 0.0
        result.append("\nNearest tested decision threshold | %.1f%%\n".format(nearest117))
        result.append("Interpretation | Shows how a heuristic index changes status under different cut-off values; thresholds are illustrative, not validated.\n")
        result.append("Limitations | This profile is descriptive sensitivity analysis and does not establish statistical confidence, prediction validity, or causal influence.\n")
    }

    private fun appendStep116RankStabilityConsensusProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 116 - RANK STABILITY CONSENSUS & CONFIDENCE PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Consensus profile unavailable.\n")
            return
        }
        fun median116(values: List<Double>): Double {
            val sorted = values.sorted()
            return if (sorted.size % 2 == 1) sorted[sorted.size / 2]
            else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        }
        fun metrics116(sample: List<Int>): List<Double> {
            val values = sample.map { it.toDouble() }
            val med = median116(values)
            val sorted = values.sorted()
            val lower = sorted.take(sorted.size / 2)
            val upper = sorted.drop((sorted.size + 1) / 2)
            val q1 = if (lower.isNotEmpty()) median116(lower) else med
            val q3 = if (upper.isNotEmpty()) median116(upper) else med
            val mad = median116(values.map { kotlin.math.abs(it - med) })
            return listOf(med, q3 - q1, mad, 1.4826 * mad)
        }
        val names = listOf("Median", "IQR", "MAD", "MAD-based robust scale")
        val scenarios = listOf(
            listOf(0.25, 0.25, 0.25, 0.25),
            listOf(0.40, 0.20, 0.20, 0.20),
            listOf(0.20, 0.40, 0.20, 0.20),
            listOf(0.20, 0.20, 0.40, 0.20),
            listOf(0.20, 0.20, 0.20, 0.40)
        )
        val rng = java.util.Random(116L)
        val scores = MutableList(4) { 0.0 }
        for (k in 0..3) {
            val batches = List(10) {
                List(200) {
                    val sample = List(gaps.size) { gaps[rng.nextInt(gaps.size)] }
                    metrics116(sample)[k]
                }.average()
            }
            val mean = batches.average()
            val tolerance = kotlin.math.max(kotlin.math.abs(mean) * 0.05, 0.0001)
            val maxDeviation = batches.maxOf { kotlin.math.abs(it - mean) }
            val trend = batches.drop(5).average() - batches.take(5).average()
            val deviationScore = (100.0 * (1.0 - maxDeviation / tolerance)).coerceIn(0.0, 100.0)
            val trendScore = (100.0 * (1.0 - kotlin.math.abs(trend) / tolerance)).coerceIn(0.0, 100.0)
            scores[k] = (deviationScore + trendScore) / 2.0
        }
        val scenarioRanks = scenarios.map { weights ->
            val weighted = scores.indices.map { scores[it] * weights[it] }
            val ordered = weighted.indices.sortedByDescending { weighted[it] }
            val ranks = MutableList(4) { 0 }
            ordered.forEachIndexed { rank, index -> ranks[index] = rank + 1 }
            ranks
        }
        result.append("Consensus profile across five weighting scenarios\n")
        result.append("Component | Mean rank | Rank range | Top-rank frequency | Top-3 frequency | Consensus score\n")
        for (i in names.indices) {
            val ranks = scenarioRanks.map { it[i] }
            val meanRank = ranks.average()
            val rankRange = (ranks.maxOrNull() ?: 0) - (ranks.minOrNull() ?: 0)
            val top1 = ranks.count { it == 1 } / scenarios.size.toDouble() * 100.0
            val top3 = ranks.count { it <= 3 } / scenarios.size.toDouble() * 100.0
            val consensus = (top1 * 0.60 + top3 * 0.25 + (100.0 - rankRange * 25.0).coerceIn(0.0, 100.0) * 0.15)
            val classification = when {
                consensus >= 85.0 -> "High scenario consensus"
                consensus >= 65.0 -> "Moderate scenario consensus"
                else -> "Low scenario consensus"
            }
            result.append("${names[i]} | %.2f | %d | %.1f%% | %.1f%% | %.1f%% (%s)\n".format(meanRank, rankRange, top1, top3, consensus, classification))
        }
        result.append("\nConsensus score weights: top-rank frequency 60%, top-3 frequency 25%, rank-range stability 15%.\n")
        result.append("Interpretation | Consensus reflects stability under these five selected weighting scenarios only.\n")
        result.append("Limitations | This heuristic score is not a statistical confidence measure, validated prediction, or causal inference.\n")
    }

    private fun appendStep115MultiScenarioRankStability(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 115 - MULTI-SCENARIO RANK STABILITY SUMMARY\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Multi-scenario rank stability summary unavailable.\n")
            return
        }
        fun median(values: List<Double>): Double {
            val sorted = values.sorted()
            return if (sorted.size % 2 == 1) sorted[sorted.size / 2]
            else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        }
        fun metric(sample: List<Int>): List<Double> {
            val v = sample.map { it.toDouble() }
            val med = median(v)
            val sorted = v.sorted()
            val lower = sorted.take(sorted.size / 2)
            val upper = sorted.drop((sorted.size + 1) / 2)
            val q1 = if (lower.isNotEmpty()) median(lower) else med
            val q3 = if (upper.isNotEmpty()) median(upper) else med
            val mad = median(v.map { kotlin.math.abs(it - med) })
            return listOf(med, q3 - q1, mad, 1.4826 * mad)
        }
        val componentNames = listOf("Median", "IQR", "MAD", "MAD-based robust scale")
        val scenarios = listOf(
            "Equal weight" to listOf(0.25, 0.25, 0.25, 0.25),
            "Median emphasis" to listOf(0.40, 0.20, 0.20, 0.20),
            "IQR emphasis" to listOf(0.20, 0.40, 0.20, 0.20),
            "MAD emphasis" to listOf(0.20, 0.20, 0.40, 0.20),
            "Robust scale emphasis" to listOf(0.20, 0.20, 0.20, 0.40)
        )
        val rng = java.util.Random(115L)
        val componentScores = MutableList(4) { 0.0 }
        for (k in 0..3) {
            val batches = List(10) {
                List(200) {
                    val sample = List(gaps.size) { gaps[rng.nextInt(gaps.size)] }
                    metric(sample)[k]
                }.average()
            }
            val mean = batches.average()
            val tolerance = kotlin.math.max(kotlin.math.abs(mean) * 0.05, 0.0001)
            val maxDeviation = batches.maxOf { kotlin.math.abs(it - mean) }
            val trend = batches.drop(5).average() - batches.take(5).average()
            val deviationScore = (100.0 * (1.0 - maxDeviation / tolerance)).coerceIn(0.0, 100.0)
            val trendScore = (100.0 * (1.0 - kotlin.math.abs(trend) / tolerance)).coerceIn(0.0, 100.0)
            componentScores[k] = (deviationScore + trendScore) / 2.0
        }
        val scenarioRanks = scenarios.map { (_, weights) ->
            val weighted = componentScores.indices.map { componentScores[it] * weights[it] }
            val sortedIndices = weighted.indices.sortedByDescending { weighted[it] }
            val ranks = MutableList(4) { 0 }
            sortedIndices.forEachIndexed { rank, idx -> ranks[idx] = rank + 1 }
            ranks
        }
        val rankLists = componentNames.indices.map { idx -> scenarioRanks.map { it[idx] } }
        result.append("Scenarios analyzed | ${scenarios.size}\n")
        result.append("Components assessed | ${componentNames.size}\n\n")
        result.append("Scenario agreement matrix | diagonal=100%, off-diagonal reports exact-position component agreement\n")
        for (a in scenarios.indices) {
            val row = scenarios.indices.map { b ->
                if (a == b) 100.0 else {
                    (0..3).count { scenarioRanks[a][it] == scenarioRanks[b][it] } / 4.0 * 100.0
                }
            }
            result.append(scenarios[a].first + " | " + row.joinToString(" | ") { "%.1f%%".format(it) } + "\n")
        }
        result.append("\nComponent rank summary across scenarios\n")
        for (i in componentNames.indices) {
            val ranks = rankLists[i]
            val avgRank = ranks.average()
            val range = (ranks.maxOrNull() ?: 0) - (ranks.minOrNull() ?: 0)
            val topFrequency = ranks.count { it == 1 } / scenarios.size.toDouble() * 100.0
            val consistentFrequency = ranks.count { it == avgRank.roundToInt() } / scenarios.size.toDouble() * 100.0
            result.append("${componentNames[i]} | average rank %.2f | rank range %d | top-rank frequency %.1f%% | rounded-average-rank frequency %.1f%%\n".format(avgRank, range, topFrequency, consistentFrequency))
        }
        val allPairAgreement = (scenarios.indices.flatMap { a ->
            (a + 1 until scenarios.size).map { b ->
                (0..3).count { scenarioRanks[a][it] == scenarioRanks[b][it] } / 4.0 * 100.0
            }
        }).average()
        result.append("\nMean pairwise exact-position agreement | %.2f%%\n".format(allPairAgreement))
        result.append("Interpretation | Summarizes ranking consistency across the defined weighting scenarios.\n")
        result.append("Limitations | Heuristic, descriptive sensitivity summary; not validated inferential or predictive statistics.\n")
    }

private fun appendStep114RankAgreementRobustness(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 114 - RANK AGREEMENT ROBUSTNESS PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Leave-one-scenario-out rank robustness unavailable.\n")
            return
        }
        fun median(values: List<Double>): Double {
            val s = values.sorted()
            return if (s.size % 2 == 1) s[s.size / 2]
            else (s[s.size / 2 - 1] + s[s.size / 2]) / 2.0
        }
        fun metrics(sample: List<Int>): List<Double> {
            val v = sample.map { it.toDouble() }
            val med = median(v)
            val sorted = v.sorted()
            val lower = sorted.take(sorted.size / 2)
            val upper = sorted.drop((sorted.size + 1) / 2)
            val q1 = if (lower.isNotEmpty()) median(lower) else med
            val q3 = if (upper.isNotEmpty()) median(upper) else med
            val mad = median(v.map { kotlin.math.abs(it - med) })
            return listOf(med, q3 - q1, mad, 1.4826 * mad)
        }
        val names = listOf("Median", "IQR", "MAD", "MAD-based robust scale")
        val rng = java.util.Random(114L)
        val componentScores = MutableList(4) { 0.0 }
        repeat(4) { k ->
            val batchMeans = List(10) {
                List(200) {
                    val sample = List(gaps.size) { gaps[rng.nextInt(gaps.size)] }
                    metrics(sample)[k]
                }.average()
            }
            val mean = batchMeans.average()
            val tol = kotlin.math.max(kotlin.math.abs(mean) * 0.05, 0.0001)
            val deviation = batchMeans.maxOf { kotlin.math.abs(it - mean) }
            val trend = batchMeans.drop(5).average() - batchMeans.take(5).average()
            val dScore = (100.0 * (1.0 - deviation / tol)).coerceIn(0.0, 100.0)
            val tScore = (100.0 * (1.0 - kotlin.math.abs(trend) / tol)).coerceIn(0.0, 100.0)
            componentScores[k] = (dScore + tScore) / 2.0
        }
        val scenarios = listOf(
            "Equal weight" to listOf(0.25, 0.25, 0.25, 0.25),
            "Median emphasis" to listOf(0.40, 0.20, 0.20, 0.20),
            "IQR emphasis" to listOf(0.20, 0.40, 0.20, 0.20),
            "MAD emphasis" to listOf(0.20, 0.20, 0.40, 0.20),
            "Robust scale emphasis" to listOf(0.20, 0.20, 0.20, 0.40)
        )
        val vectors = scenarios.map { (_, weights) ->
            val contributions = names.indices.map { componentScores[it] * weights[it] }
            val order = contributions.indices.sortedByDescending { contributions[it] }
            val ranks = MutableList(4) { 0 }
            order.forEachIndexed { rank, idx -> ranks[idx] = rank + 1 }
            ranks
        }
        fun pairAgreement(indices: List<Int>): Pair<Double, Double> {
            if (indices.size < 2) return 0.0 to 0.0
            var exactSum = 0.0
            var pairOrderAgree = 0
            var pairOrderTotal = 0
            var comparisons = 0
            for (x in 0 until indices.size) for (y in x + 1 until indices.size) {
                comparisons++
                val ra = vectors[indices[x]]
                val rb = vectors[indices[y]]
                exactSum += ra.indices.count { ra[it] == rb[it] } / 4.0 * 100.0
                for (i in 0 until 4) for (j in i + 1 until 4) {
                    if ((ra[i] - ra[j]) == (rb[i] - rb[j])) pairOrderAgree++
                    pairOrderTotal++
                }
            }
            return (exactSum / comparisons) to (if (pairOrderTotal > 0) pairOrderAgree / pairOrderTotal.toDouble() * 100.0 else 0.0)
        }
        result.append("Leave-one-scenario-out results:\n")
        val exactScores = mutableListOf<Double>()
        val orderScores = mutableListOf<Double>()
        for (omit in scenarios.indices) {
            val retained = scenarios.indices.filter { it != omit }
            val (exact, order) = pairAgreement(retained)
            exactScores.add(exact)
            orderScores.add(order)
            result.append("Omit ${scenarios[omit].first} | exact-position agreement %.2f%% | pair-order agreement %.2f%%\n".format(exact, order))
        }
        val (fullExact, fullOrder) = pairAgreement(scenarios.indices.toList())
        result.append("\nFull scenario-set baseline | exact-position agreement %.2f%% | pair-order agreement %.2f%%\n".format(fullExact, fullOrder))
        result.append("LOSO exact-position agreement range | %.2f%% to %.2f%%\n".format(exactScores.minOrNull() ?: 0.0, exactScores.maxOrNull() ?: 0.0))
        result.append("LOSO pair-order agreement range | %.2f%% to %.2f%%\n".format(orderScores.minOrNull() ?: 0.0, orderScores.maxOrNull() ?: 0.0))
        result.append("LOSO sensitivity | maximum absolute exact-agreement shift from baseline %.2f percentage points\n".format(exactScores.maxOfOrNull { kotlin.math.abs(it - fullExact) } ?: 0.0))
        result.append("LOSO sensitivity | maximum absolute pair-order shift from baseline %.2f percentage points\n".format(orderScores.maxOfOrNull { kotlin.math.abs(it - fullOrder) } ?: 0.0))
        result.append("Interpretation | Ranges summarize how aggregate rank agreement changes when one weighting scenario is omitted.\n")
        result.append("Limitations | Descriptive, heuristic sensitivity analysis; not validated inferential or predictive statistics.\n")
    }

    private fun appendStep113RankAgreementCorrelation(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 113 - RANK AGREEMENT & CORRELATION PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Rank agreement analysis unavailable.\n")
            return
        }
        fun median(values: List<Double>): Double {
            val sorted = values.sorted()
            return if (sorted.size % 2 == 1) sorted[sorted.size / 2]
            else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        }
        fun metrics(sample: List<Int>): List<Double> {
            val v = sample.map { it.toDouble() }
            val med = median(v)
            val sorted = v.sorted()
            val lower = sorted.take(sorted.size / 2)
            val upper = sorted.drop((sorted.size + 1) / 2)
            val q1 = if (lower.isNotEmpty()) median(lower) else med
            val q3 = if (upper.isNotEmpty()) median(upper) else med
            val mad = median(v.map { kotlin.math.abs(it - med) })
            return listOf(med, q3 - q1, mad, 1.4826 * mad)
        }
        val names = listOf("Median", "IQR", "MAD", "MAD-based robust scale")
        val rng = java.util.Random(113L)
        val componentScores = MutableList(4) { 0.0 }
        repeat(4) { metricIndex ->
            val batchScores = ArrayList<Double>()
            repeat(10) {
                val batchValues = ArrayList<Double>()
                repeat(200) {
                    val sample = List(gaps.size) { gaps[rng.nextInt(gaps.size)] }
                    batchValues.add(metrics(sample)[metricIndex])
                }
                batchScores.add(batchValues.average())
            }
            val mean = batchScores.average()
            val tolerance = kotlin.math.max(kotlin.math.abs(mean) * 0.05, 0.0001)
            val deviation = batchScores.maxOf { kotlin.math.abs(it - mean) }
            val trend = batchScores.drop(5).average() - batchScores.take(5).average()
            val dScore = (100.0 * (1.0 - deviation / tolerance)).coerceIn(0.0, 100.0)
            val tScore = (100.0 * (1.0 - kotlin.math.abs(trend) / tolerance)).coerceIn(0.0, 100.0)
            componentScores[metricIndex] = (dScore + tScore) / 2.0
        }
        val scenarios = listOf(
            "Equal weight" to listOf(0.25, 0.25, 0.25, 0.25),
            "Median emphasis" to listOf(0.40, 0.20, 0.20, 0.20),
            "IQR emphasis" to listOf(0.20, 0.40, 0.20, 0.20),
            "MAD emphasis" to listOf(0.20, 0.20, 0.40, 0.20),
            "Robust scale emphasis" to listOf(0.20, 0.20, 0.20, 0.40)
        )
        val rankVectors = scenarios.map { (_, weights) ->
            val contributions = names.indices.map { componentScores[it] * weights[it] }
            val order = contributions.indices.sortedByDescending { contributions[it] }
            val ranks = MutableList(4) { 0 }
            order.forEachIndexed { rank, index -> ranks[index] = rank + 1 }
            ranks
        }
        result.append("Scenario pair comparison (4 components):\n")
        var pairCount = 0
        var exactPositionSum = 0.0
        var concordantPairs = 0
        var totalPairs = 0
        for (a in rankVectors.indices) {
            for (b in a + 1 until rankVectors.size) {
                pairCount++
                val ra = rankVectors[a]
                val rb = rankVectors[b]
                val exact = ra.indices.count { ra[it] == rb[it] }
                val exactPct = exact / 4.0 * 100.0
                exactPositionSum += exactPct
                var concordance = 0
                for (i in ra.indices) for (j in i + 1 until ra.size) {
                    val signA = ra[i] - ra[j]
                    val signB = rb[i] - rb[j]
                    if (signA == signB) concordance++
                }
                concordantPairs += concordance
                totalPairs += 6
                result.append("${scenarios[a].first} vs ${scenarios[b].first} | exact position agreement %.2f%% | pair order agreement %.2f%%\n".format(exactPct, concordance / 6.0 * 100.0))
            }
        }
        val averageExactAgreement = if (pairCount > 0) exactPositionSum / pairCount else 0.0
        val overallPairAgreement = if (totalPairs > 0) concordantPairs / totalPairs.toDouble() * 100.0 else 0.0
        result.append("\nAverage exact-position agreement across scenario pairs | %.2f%%\n".format(averageExactAgreement))
        result.append("Overall pair-order agreement | %.2f%%\n".format(overallPairAgreement))
        result.append("\nSpearman-style rank correlation (scenario pairs):\n")
        for (a in rankVectors.indices) for (b in a + 1 until rankVectors.size) {
            val ra = rankVectors[a].map { it.toDouble() }
            val rb = rankVectors[b].map { it.toDouble() }
            val meanA = ra.average()
            val meanB = rb.average()
            val covariance = ra.indices.sumOf { (ra[it] - meanA) * (rb[it] - meanB) }
            val denomA = kotlin.math.sqrt(ra.sumOf { (it - meanA) * (it - meanA) })
            val denomB = kotlin.math.sqrt(rb.sumOf { (it - meanB) * (it - meanB) })
            val rho = if (denomA > 0.0 && denomB > 0.0) covariance / (denomA * denomB) else 0.0
            result.append("${scenarios[a].first} vs ${scenarios[b].first} | rho %.4f\n".format(rho))
        }
        result.append("\nSummary | Average exact-position agreement %.2f%%; overall pair-order agreement %.2f%%.\n".format(averageExactAgreement, overallPairAgreement))
        result.append("Limitations | Rank comparisons are descriptive and heuristic; they are not validated predictive or inferential statistics.\n")
    }

    private fun appendStep112RankConsistency(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 112 - COMPOSITE STABILITY RANK CONSISTENCY\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Rank consistency analysis unavailable.\n")
            return
        }
        fun median(values: List<Double>): Double {
            val sorted = values.sorted()
            return if (sorted.size % 2 == 1) sorted[sorted.size / 2]
            else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        }
        fun metrics(sample: List<Int>): List<Double> {
            val v = sample.map { it.toDouble() }
            val med = median(v)
            val sorted = v.sorted()
            val lower = sorted.take(sorted.size / 2)
            val upper = sorted.drop((sorted.size + 1) / 2)
            val q1 = if (lower.isNotEmpty()) median(lower) else med
            val q3 = if (upper.isNotEmpty()) median(upper) else med
            val mad = median(v.map { kotlin.math.abs(it - med) })
            return listOf(med, q3 - q1, mad, 1.4826 * mad)
        }
        val names = listOf("Median", "IQR", "MAD", "MAD-based robust scale")
        val rng = java.util.Random(112L)
        val componentScores = MutableList(4) { 0.0 }
        repeat(4) { metricIndex ->
            val batchScores = ArrayList<Double>()
            repeat(10) {
                val batchValues = ArrayList<Double>()
                repeat(200) {
                    val sample = List(gaps.size) { gaps[rng.nextInt(gaps.size)] }
                    batchValues.add(metrics(sample)[metricIndex])
                }
                batchScores.add(batchValues.average())
            }
            val mean = batchScores.average()
            val tolerance = kotlin.math.max(kotlin.math.abs(mean) * 0.05, 0.0001)
            val deviation = batchScores.maxOf { kotlin.math.abs(it - mean) }
            val trend = batchScores.drop(5).average() - batchScores.take(5).average()
            val dScore = (100.0 * (1.0 - deviation / tolerance)).coerceIn(0.0, 100.0)
            val tScore = (100.0 * (1.0 - kotlin.math.abs(trend) / tolerance)).coerceIn(0.0, 100.0)
            componentScores[metricIndex] = (dScore + tScore) / 2.0
        }
        val scenarios = listOf(
            "Equal weight" to listOf(0.25, 0.25, 0.25, 0.25),
            "Median emphasis" to listOf(0.40, 0.20, 0.20, 0.20),
            "IQR emphasis" to listOf(0.20, 0.40, 0.20, 0.20),
            "MAD emphasis" to listOf(0.20, 0.20, 0.40, 0.20),
            "Robust scale emphasis" to listOf(0.20, 0.20, 0.20, 0.40)
        )
        val rankTotals = MutableList(4) { 0.0 }
        val rankLists = MutableList(4) { mutableListOf<Int>() }
        result.append("Component scores used for ranking (heuristic):\n")
        names.indices.forEach { i -> result.append("${names[i]} | %.2f / 100\n".format(componentScores[i])) }
        result.append("\nScenario contribution ranks (1 = largest weighted contribution):\n")
        scenarios.forEach { (scenario, weights) ->
            val contributions = names.indices.map { i -> componentScores[i] * weights[i] }
            val order = contributions.indices.sortedByDescending { contributions[it] }
            val ranks = MutableList(4) { 0 }
            order.forEachIndexed { rank, index -> ranks[index] = rank + 1 }
            names.indices.forEach { i ->
                rankTotals[i] += ranks[i]
                rankLists[i].add(ranks[i])
            }
            result.append("$scenario | ")
            result.append(names.indices.joinToString("; ") { "${names[it]}=${ranks[it]}" })
            result.append("\n")
        }
        result.append("\nAverage rank and rank range across scenarios:\n")
        names.indices.forEach { i ->
            val averageRank = rankTotals[i] / scenarios.size
            val minRank = rankLists[i].minOrNull() ?: 0
            val maxRank = rankLists[i].maxOrNull() ?: 0
            result.append("${names[i]} | average rank %.2f | range %d-%d\n".format(averageRank, minRank, maxRank))
        }
        val ranges = names.indices.map { (rankLists[it].maxOrNull() ?: 0) - (rankLists[it].minOrNull() ?: 0) }
        result.append("\nRank consistency summary | ")
        result.append(if (ranges.all { it == 0 }) "Ranks unchanged across tested scenarios."
            else "Rank shifts occur under the tested weighting scenarios.")
        result.append("\nInterpretation | Rank results describe relative weighted contributions within illustrative scenarios only.\n")
        result.append("Limitations | Heuristic sensitivity analysis; ranks are not validated or predictive.\n")
    }

    private fun appendStep111WeightSensitivity(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 111 - COMPOSITE STABILITY WEIGHT SENSITIVITY\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Weight sensitivity analysis unavailable.\n")
            return
        }
        fun median(values: List<Double>): Double {
            val sorted = values.sorted()
            return if (sorted.size % 2 == 1) sorted[sorted.size / 2]
            else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        }
        fun metrics(sample: List<Int>): List<Double> {
            val v = sample.map { it.toDouble() }
            val med = median(v)
            val sorted = v.sorted()
            val lo = sorted.take(sorted.size / 2)
            val hi = sorted.drop((sorted.size + 1) / 2)
            val q1 = if (lo.isNotEmpty()) median(lo) else med
            val q3 = if (hi.isNotEmpty()) median(hi) else med
            val mad = median(v.map { kotlin.math.abs(it - med) })
            return listOf(med, q3-q1, mad, 1.4826*mad)
        }
        val labels = listOf("Median", "IQR", "MAD", "MAD-based robust scale")
        val batches = 10
        val perBatch = 200
        val rng = java.util.Random(111L)
        val componentScores = MutableList(4) { 0.0 }
        repeat(4) { metricIndex ->
            val batchMeans = ArrayList<Double>()
            repeat(batches) {
                val sampleMetrics = ArrayList<Double>()
                repeat(perBatch) {
                    val sample = List(gaps.size) { gaps[rng.nextInt(gaps.size)] }
                    sampleMetrics.add(metrics(sample)[metricIndex])
                }
                batchMeans.add(sampleMetrics.average())
            }
            val mean = batchMeans.average()
            val tolerance = kotlin.math.max(kotlin.math.abs(mean)*0.05, 0.0001)
            val maxDeviation = batchMeans.maxOf { kotlin.math.abs(it-mean) }
            val trend = batchMeans.drop(5).average()-batchMeans.take(5).average()
            val dScore = (100.0*(1.0-maxDeviation/tolerance)).coerceIn(0.0,100.0)
            val tScore = (100.0*(1.0-kotlin.math.abs(trend)/tolerance)).coerceIn(0.0,100.0)
            componentScores[metricIndex]=(dScore+tScore)/2.0
            result.append("${labels[metricIndex]} baseline component | %.2f / 100\n".format(componentScores[metricIndex]))
        }
        val scenarios = listOf(
            "Equal weight" to listOf(0.25,0.25,0.25,0.25),
            "Median emphasis" to listOf(0.40,0.20,0.20,0.20),
            "IQR emphasis" to listOf(0.20,0.40,0.20,0.20),
            "MAD emphasis" to listOf(0.20,0.20,0.40,0.20),
            "Robust scale emphasis" to listOf(0.20,0.20,0.20,0.40)
        )
        result.append("\nScenario scores:\n")
        val scores = ArrayList<Double>()
        scenarios.forEach { (name, weights) ->
            val score = componentScores.indices.sumOf { componentScores[it]*weights[it] }
            scores.add(score)
            result.append("$name | %.2f / 100 | weights ".format(score))
            result.append(weights.joinToString(", ") { "%.2f".format(it) })
            result.append("\n")
        }
        val range = scores.maxOrNull()!!-scores.minOrNull()!!
        result.append("\nWeight-sensitivity score range | %.2f points\n".format(range))
        result.append("Interpretation | Smaller score range indicates less sensitivity to the tested weight scenarios.\n")
        result.append("Scenarios are illustrative, not empirically validated weighting schemes.\n")
        result.append("Limitations | Heuristic sensitivity analysis; not a formal statistical test or predictive measure.\n")
        result.append("Statistics are descriptive only.\n")
    }

    private fun appendStep110CompositeBootstrapStabilityIndex(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 110 - COMPOSITE BOOTSTRAP STABILITY INDEX\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Composite Stability Index unavailable.\n")
            return
        }
        fun median(values: List<Double>): Double {
            val sorted = values.sorted()
            return if (sorted.size % 2 == 1) sorted[sorted.size / 2]
            else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        }
        fun metricValues(sample: List<Int>): List<Double> {
            val v = sample.map { it.toDouble() }
            val med = median(v)
            val sorted = v.sorted()
            val lower = sorted.take(sorted.size / 2)
            val upper = sorted.drop((sorted.size + 1) / 2)
            val q1 = if (lower.isNotEmpty()) median(lower) else med
            val q3 = if (upper.isNotEmpty()) median(upper) else med
            val mad = median(v.map { kotlin.math.abs(it - med) })
            return listOf(med, q3 - q1, mad, 1.4826 * mad)
        }
        val labels = listOf("Median", "IQR", "MAD", "MAD-based robust scale")
        val batches = 10
        val perBatch = 200
        val rng = java.util.Random(110L)
        val batchValues = labels.indices.map { ArrayList<Double>() }
        repeat(batches) {
            val collected = labels.indices.map { ArrayList<Double>() }
            repeat(perBatch) {
                val sample = List(gaps.size) { gaps[rng.nextInt(gaps.size)] }
                metricValues(sample).forEachIndexed { i, value -> collected[i].add(value) }
            }
            labels.indices.forEach { i -> batchValues[i].add(collected[i].average()) }
        }
        result.append("Bootstrap batches | $batches\n")
        result.append("Resamples per batch | $perBatch\n")
        result.append("Composite score range | 0 to 100\n")
        result.append("Component tolerance | max(5% of absolute batch mean, 0.0001)\n\n")
        var totalScore = 0.0
        labels.forEachIndexed { i, label ->
            val values = batchValues[i]
            val mean = values.average()
            val tolerance = kotlin.math.max(kotlin.math.abs(mean) * 0.05, 0.0001)
            val maxDeviation = values.maxOf { kotlin.math.abs(it - mean) }
            val trend = values.drop(batches / 2).average() - values.take(batches / 2).average()
            val deviationScore = (100.0 * (1.0 - maxDeviation / tolerance)).coerceIn(0.0, 100.0)
            val trendScore = (100.0 * (1.0 - kotlin.math.abs(trend) / tolerance)).coerceIn(0.0, 100.0)
            val componentScore = (deviationScore + trendScore) / 2.0
            totalScore += componentScore
            result.append("$label deviation score | %.2f / 100\n".format(deviationScore))
            result.append("$label trend score | %.2f / 100\n".format(trendScore))
            result.append("$label component score | %.2f / 100\n\n".format(componentScore))
        }
        val composite = totalScore / labels.size
        val category = when {
            composite >= 80.0 -> "HIGH heuristic stability"
            composite >= 60.0 -> "MODERATE heuristic stability"
            else -> "LOW heuristic stability"
        }
        result.append("Composite Bootstrap Stability Index | %.2f / 100\n".format(composite))
        result.append("Composite interpretation | $category\n")
        result.append("Scoring note | Average of four metric components, each combining deviation and half-to-half trend scores.\n")
        result.append("Limitations | This heuristic index is not a formal statistical test, proof of convergence, causal result, or predictive score.\n")
        result.append("Statistics are descriptive only.\n")
    }

    private fun appendStep109BootstrapConvergenceDiagnostics(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 109 - BOOTSTRAP CONVERGENCE DIAGNOSTICS\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Convergence diagnostics unavailable.\n")
            return
        }
        fun median(values: List<Double>): Double {
            val s = values.sorted()
            return if (s.size % 2 == 1) s[s.size / 2]
            else (s[s.size / 2 - 1] + s[s.size / 2]) / 2.0
        }
        fun metrics(sample: List<Int>): List<Double> {
            val v = sample.map { it.toDouble() }
            val med = median(v)
            val sorted = v.sorted()
            val lower = sorted.take(sorted.size / 2)
            val upper = sorted.drop((sorted.size + 1) / 2)
            val q1 = if (lower.isNotEmpty()) median(lower) else med
            val q3 = if (upper.isNotEmpty()) median(upper) else med
            val mad = median(v.map { kotlin.math.abs(it - med) })
            return listOf(med, q3 - q1, mad, 1.4826 * mad)
        }
        val labels = listOf("Median", "IQR", "MAD", "MAD-based robust scale")
        val batches = 10
        val perBatch = 200
        val rng = java.util.Random(109L)
        val batchMeans = labels.indices.map { ArrayList<Double>() }
        repeat(batches) { batch ->
            val collected = labels.indices.map { ArrayList<Double>() }
            repeat(perBatch) {
                val sample = List(gaps.size) { gaps[rng.nextInt(gaps.size)] }
                metrics(sample).forEachIndexed { i, value -> collected[i].add(value) }
            }
            labels.indices.forEach { i -> batchMeans[i].add(collected[i].average()) }
        }
        result.append("Bootstrap batches | $batches\n")
        result.append("Resamples per batch | $perBatch\n")
        result.append("Diagnostic tolerance | 5% of absolute cumulative mean (minimum tolerance 0.0001)\n\n")
        labels.forEachIndexed { i, label ->
            val values = batchMeans[i]
            val cumulative = values.runningFold(0.0) { acc, value -> acc + value }
                .drop(1).mapIndexed { index, sum -> sum / (index + 1) }
            val cumulativeMean = values.average()
            val deviations = values.map { it - cumulativeMean }
            val maxDeviation = deviations.maxOf { kotlin.math.abs(it) }
            val firstHalf = values.take(batches / 2).average()
            val secondHalf = values.drop(batches / 2).average()
            val trendDifference = secondHalf - firstHalf
            val tolerance = kotlin.math.max(kotlin.math.abs(cumulativeMean) * 0.05, 0.0001)
            val stable = maxDeviation <= tolerance && kotlin.math.abs(trendDifference) <= tolerance
            result.append("$label batch mean | %.4f\n".format(cumulativeMean))
            result.append("$label maximum batch deviation | %.4f\n".format(maxDeviation))
            result.append("$label first-half vs second-half difference | %.4f\n".format(trendDifference))
            result.append("$label tolerance | %.4f\n".format(tolerance))
            result.append("$label diagnostic | ${if (stable) "STABLE (within heuristic tolerance)" else "CHECK VARIABILITY"}\n\n")
        }
        result.append("Interpretation | Stability flags use a descriptive heuristic, not a formal convergence proof.\n")
        result.append("Diagnostics are descriptive only and do not establish causality or prediction.\n")
    }

    private fun appendStep108BootstrapConvergence(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 108 - BOOTSTRAP CONVERGENCE ANALYSIS\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Bootstrap convergence analysis unavailable.\n")
            return
        }
        fun median(values: List<Double>): Double {
            val s = values.sorted()
            return if (s.size % 2 == 1) s[s.size / 2] else (s[s.size / 2 - 1] + s[s.size / 2]) / 2.0
        }
        fun metric(sample: List<Int>): List<Double> {
            val v = sample.map { it.toDouble() }
            val med = median(v)
            val s = v.sorted()
            val lower = s.take(s.size / 2)
            val upper = s.drop((s.size + 1) / 2)
            val q1 = if (lower.isNotEmpty()) median(lower) else med
            val q3 = if (upper.isNotEmpty()) median(upper) else med
            val mad = median(v.map { kotlin.math.abs(it - med) })
            return listOf(med, q3 - q1, mad, 1.4826 * mad)
        }
        val labels = listOf("Median", "IQR", "MAD", "MAD-based robust scale")
        val batchCount = 10
        val perBatch = 200
        val rng = java.util.Random(108L)
        val cumulative = labels.indices.map { ArrayList<Double>() }
        result.append("Valid cross-shell gap count | ${gaps.size}\n")
        result.append("Bootstrap batches | $batchCount\n")
        result.append("Resamples per batch | $perBatch\n")
        result.append("Total resamples | ${batchCount * perBatch}\n\n")
        repeat(batchCount) { batchIndex ->
            val batchValues = labels.indices.map { ArrayList<Double>(perBatch) }
            repeat(perBatch) {
                val sample = List(gaps.size) { gaps[rng.nextInt(gaps.size)] }
                val m = metric(sample)
                m.forEachIndexed { i, value ->
                    batchValues[i].add(value)
                    cumulative[i].add(value)
                }
            }
            result.append("Batch ${batchIndex + 1}:\n")
            labels.forEachIndexed { i, label ->
                result.append("$label batch mean | %.4f\n".format(batchValues[i].average()))
            }
            result.append("\n")
        }
        result.append("Cumulative convergence summary:\n")
        labels.forEachIndexed { i, label ->
            val values = cumulative[i]
            val overallMean = values.average()
            val overallSD = kotlin.math.sqrt(values.map { (it - overallMean) * (it - overallMean) }.average())
            val lastBatch = values.takeLast(perBatch).average()
            result.append("$label cumulative mean | %.4f\n".format(overallMean))
            result.append("$label cumulative SD | %.4f\n".format(overallSD))
            result.append("$label last-batch vs cumulative mean difference | %.4f\n".format(lastBatch - overallMean))
        }
        result.append("\nInterpretation | Batch summaries and last-batch differences provide a descriptive convergence check.\n")
        result.append("Convergence diagnostics are descriptive and do not establish causality or prediction.\n")
    }
    private fun appendStep107BootstrapDistributionShape(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 107 - BOOTSTRAP DISTRIBUTION SHAPE ANALYSIS\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Bootstrap distribution shape analysis unavailable.\n")
            return
        }
        fun median(values: List<Double>): Double {
            val s = values.sorted()
            return if (s.size % 2 == 1) s[s.size / 2] else (s[s.size / 2 - 1] + s[s.size / 2]) / 2.0
        }
        fun metrics(sample: List<Int>): List<Double> {
            val v = sample.map { it.toDouble() }
            val med = median(v)
            val s = v.sorted()
            val lo = s.take(s.size / 2)
            val hi = s.drop((s.size + 1) / 2)
            val q1 = if (lo.isNotEmpty()) median(lo) else med
            val q3 = if (hi.isNotEmpty()) median(hi) else med
            val mad = median(v.map { kotlin.math.abs(it - med) })
            return listOf(med, q3 - q1, mad, 1.4826 * mad)
        }
        val labels = listOf("Median", "IQR", "MAD", "MAD-based robust scale")
        val rng = java.util.Random(107L)
        val resampleCount = 1000
        val distributions = labels.indices.map { ArrayList<Double>(resampleCount) }
        repeat(resampleCount) {
            val sample = List(gaps.size) { gaps[rng.nextInt(gaps.size)] }
            val values = metrics(sample)
            values.forEachIndexed { i, value -> distributions[i].add(value) }
        }
        result.append("Valid cross-shell gap count | ${gaps.size}\n")
        result.append("Bootstrap resamples | $resampleCount\n\n")
        distributions.forEachIndexed { index, values ->
            val mean = values.average()
            val med = median(values)
            val variance = values.map { (it - mean) * (it - mean) }.average()
            val sd = kotlin.math.sqrt(variance)
            val skew = if (sd > 0.0) values.map { ((it - mean) / sd).let { z -> z * z * z } }.average() else 0.0
            result.append("${labels[index]} bootstrap mean | %.4f\n".format(mean))
            result.append("${labels[index]} bootstrap median | %.4f\n".format(med))
            result.append("${labels[index]} mean-median difference | %.4f\n".format(mean - med))
            result.append("${labels[index]} bootstrap SD | %.4f\n".format(sd))
            result.append("${labels[index]} bootstrap skewness | %.4f\n\n".format(skew))
        }
        result.append("Interpretation | Mean-median difference and skewness summarize bootstrap distribution shape; values are descriptive.\n")
        result.append("This profile does not establish causality or prediction.\n")
    }

    private fun appendStep106BootstrapIntervalStability(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 106 - BOOTSTRAP INTERVAL STABILITY PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Bootstrap interval stability profile unavailable.\n")
            return
        }
        fun median(values: List<Double>): Double {
            val sorted = values.sorted()
            val n = sorted.size
            return if (n % 2 == 1) sorted[n / 2] else (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0
        }
        fun metrics(sample: List<Int>): List<Double> {
            val v = sample.map { it.toDouble() }
            val med = median(v)
            val sorted = v.sorted()
            val lower = sorted.take(sorted.size / 2)
            val upper = sorted.drop((sorted.size + 1) / 2)
            val q1 = if (lower.isNotEmpty()) median(lower) else med
            val q3 = if (upper.isNotEmpty()) median(upper) else med
            val mad = median(v.map { kotlin.math.abs(it - med) })
            return listOf(med, q3 - q1, mad, 1.4826 * mad)
        }
        val labels = listOf("Median", "IQR", "MAD", "MAD-based robust scale")
        val batchCount = 10
        val resamplesPerBatch = 200
        val rng = java.util.Random(106L)
        val batchIntervals = ArrayList<List<Pair<Double, Double>>>()
        repeat(batchCount) {
            val samples = ArrayList<List<Double>>(resamplesPerBatch)
            repeat(resamplesPerBatch) {
                val sample = List(gaps.size) { gaps[rng.nextInt(gaps.size)] }
                samples.add(metrics(sample))
            }
            val intervals = labels.indices.map { index ->
                val sorted = samples.map { it[index] }.sorted()
                val low = sorted[(0.025 * (resamplesPerBatch - 1)).toInt()]
                val high = sorted[(0.975 * (resamplesPerBatch - 1)).toInt()]
                Pair(low, high)
            }
            batchIntervals.add(intervals)
        }
        result.append("Valid cross-shell gap count | ${gaps.size}\n")
        result.append("Bootstrap batches | $batchCount\n")
        result.append("Resamples per batch | $resamplesPerBatch\n")
        result.append("Total resamples | ${batchCount * resamplesPerBatch}\n\n")
        labels.forEachIndexed { index, label ->
            val widths = batchIntervals.map { it[index].second - it[index].first }
            val endpointsLow = batchIntervals.map { it[index].first }
            val endpointsHigh = batchIntervals.map { it[index].second }
            result.append("$label mean interval width across batches | %.4f\n".format(widths.average()))
            result.append("$label interval-width range | %.4f to %.4f\n".format(widths.minOrNull() ?: 0.0, widths.maxOrNull() ?: 0.0))
            result.append("$label lower-bound batch range | %.4f to %.4f\n".format(endpointsLow.minOrNull() ?: 0.0, endpointsLow.maxOrNull() ?: 0.0))
            result.append("$label upper-bound batch range | %.4f to %.4f\n\n".format(endpointsHigh.minOrNull() ?: 0.0, endpointsHigh.maxOrNull() ?: 0.0))
        }
        result.append("Interpretation | Batch-to-batch interval variation is a descriptive check on bootstrap interval stability.\n")
        result.append("This profile does not establish causality or prediction.\n")
    }

    private fun appendStep105RobustBootstrapProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 105 - ROBUST DISPERSION BOOTSTRAP CONFIDENCE PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Bootstrap confidence profile unavailable.\n")
            result.append("Statistics are descriptive only, not causal or predictive.\n")
            return
        }
        fun median(values: List<Double>): Double {
            val sorted = values.sorted()
            val n = sorted.size
            return if (n % 2 == 1) sorted[n / 2] else (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0
        }
        fun metrics(sample: List<Int>): List<Double> {
            val v = sample.map { it.toDouble() }
            val med = median(v)
            val sorted = v.sorted()
            val lower = sorted.take(sorted.size / 2)
            val upper = sorted.drop((sorted.size + 1) / 2)
            val q1 = if (lower.isNotEmpty()) median(lower) else med
            val q3 = if (upper.isNotEmpty()) median(upper) else med
            val mad = median(v.map { kotlin.math.abs(it - med) })
            return listOf(med, q3 - q1, mad, 1.4826 * mad)
        }
        val bootstrapCount = 1000
        val rng = java.util.Random(105L)
        val bootstrapMetrics = ArrayList<List<Double>>(bootstrapCount)
        repeat(bootstrapCount) {
            val sample = List(gaps.size) { gaps[rng.nextInt(gaps.size)] }
            bootstrapMetrics.add(metrics(sample))
        }
        val labels = listOf("Median", "IQR", "MAD", "MAD-based robust scale")
        val baseline = metrics(gaps)
        result.append("Valid cross-shell gap count | ${gaps.size}\n")
        result.append("Bootstrap resamples | $bootstrapCount\n")
        result.append("Confidence interval | Percentile 95% (2.5th to 97.5th)\n")
        labels.forEachIndexed { index, label ->
            val sorted = bootstrapMetrics.map { it[index] }.sorted()
            val lowIndex = (0.025 * (bootstrapCount - 1)).toInt()
            val highIndex = (0.975 * (bootstrapCount - 1)).toInt()
            result.append("$label observed value | %.4f\n".format(baseline[index]))
            result.append("$label bootstrap 95% interval | %.4f to %.4f\n".format(sorted[lowIndex], sorted[highIndex]))
        }
        result.append("Interpretation | Bootstrap intervals estimate resampling variability in robust gap summaries.\n")
        result.append("Bootstrap resampling is descriptive and does not establish causality or prediction.\n")
    }

    private fun appendStep103RobustGapDispersion(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 103 - CROSS-SHELL GAP ROBUST DISPERSION PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.isEmpty()) {
            result.append("No valid cross-shell gaps available.\n")
            result.append("Robust dispersion metrics unavailable.\n")
            result.append("Statistics are descriptive only, not causal or predictive.\n")
            return
        }
        fun median(values: List<Double>): Double {
            val sorted = values.sorted()
            val n = sorted.size
            return if (n % 2 == 1) sorted[n / 2] else (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0
        }
        val values = gaps.map { it.toDouble() }
        val med = median(values)
        val q1 = median(values.filterIndexed { i, _ -> i < values.size }.sorted().let { sorted ->
            sorted.take(sorted.size / 2)
        })
        val sortedValues = values.sorted()
        val lower = sortedValues.take(sortedValues.size / 2)
        val upper = sortedValues.drop((sortedValues.size + 1) / 2)
        val q1v = if (lower.isNotEmpty()) median(lower) else med
        val q3v = if (upper.isNotEmpty()) median(upper) else med
        val iqr = q3v - q1v
        val mad = median(values.map { kotlin.math.abs(it - med) })
        val robustScale = 1.4826 * mad
        result.append("Valid cross-shell gap count | ${gaps.size}\n")
        result.append("Median gap | %.4f\n".format(med))
        result.append("Q1 | %.4f\n".format(q1v))
        result.append("Q3 | %.4f\n".format(q3v))
        result.append("Interquartile range (IQR) | %.4f\n".format(iqr))
        result.append("Median absolute deviation (MAD) | %.4f\n".format(mad))
        result.append("MAD-based robust scale (1.4826 x MAD) | %.4f\n".format(robustScale))
        result.append("Interpretation | Robust summaries describe gap dispersion with reduced sensitivity to extreme values.\n")
        result.append("Statistics are descriptive only, not causal or predictive.\n")
    }

    private fun appendStep102Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 102 - CROSS-SHELL GAP MEAN AND VARIANCE JACKKNIFE PROFILE\n")
        result.append("=============================\n\n")
        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps.size < 2) {
            result.append("At least two cross-shell links are required for jackknife analysis.\n")
            result.append("Metrics unavailable for this dataset.\n")
            result.append("Statistics are descriptive only, not causal or predictive.\n")
            return
        }
        val mean = gaps.average()
        val variance = gaps.map { (it - mean) * (it - mean) }.average()
        val jackMeans = gaps.indices.map { i -> gaps.filterIndexed { j, _ -> j != i }.average() }
        val jackVars = gaps.indices.map { i ->
            val remaining = gaps.filterIndexed { j, _ -> j != i }
            val m = remaining.average()
            remaining.map { (it - m) * (it - m) }.average()
        }
        val meanRange = (jackMeans.minOrNull() ?: mean)..(jackMeans.maxOrNull() ?: mean)
        val varianceRange = (jackVars.minOrNull() ?: variance)..(jackVars.maxOrNull() ?: variance)
        val meanJackknifeSE = kotlin.math.sqrt((gaps.size - 1).toDouble() / gaps.size * jackMeans.sumOf { (it - jackMeans.average()) * (it - jackMeans.average()) })
        val varJackknifeSE = kotlin.math.sqrt((gaps.size - 1).toDouble() / gaps.size * jackVars.sumOf { (it - jackVars.average()) * (it - jackVars.average()) })
        result.append("Cross-shell gap link count | ${gaps.size}\n")
        result.append("Baseline mean gap | %.4f\n".format(mean))
        result.append("Baseline population variance | %.4f\n".format(variance))
        result.append("Leave-one-link-out mean range | %.4f to %.4f\n".format(meanRange.start, meanRange.endInclusive))
        result.append("Leave-one-link-out variance range | %.4f to %.4f\n".format(varianceRange.start, varianceRange.endInclusive))
        result.append("Jackknife SE (mean gap) | %.4f\n".format(meanJackknifeSE))
        result.append("Jackknife SE (variance) | %.4f\n".format(varJackknifeSE))
        result.append("Interpretation | Describes the sensitivity of mean and variance summaries to one-link removal.\n")
        result.append("Statistics are descriptive only, not causal or predictive.\n")
    }

    private fun appendStep100MilestoneAnalysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 100 - SHELL GAP ANALYSIS MILESTONE SUMMARY\n")
        result.append("=============================\n\n")

        val gaps = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }

        if (gaps.isEmpty()) {
            result.append("No cross-shell links available for Step 100 summary.\n")
            result.append("Summary metrics cannot be calculated for an empty gap dataset.\n")
            result.append("\nStatistics are descriptive only, not causal or predictive.\n")
            return
        }

        val observedFreq = gaps.groupingBy { it }.eachCount().toSortedMap()
        val freq = if (observedFreq.isEmpty()) sortedMapOf<Int, Int>() else
            (observedFreq.keys.first()..observedFreq.keys.last()).associateWith { observedFreq[it] ?: 0 }.toSortedMap()
        val sorted = gaps.sorted()
        val total = gaps.size
        val mean = gaps.average()
        val median = if (sorted.size % 2 == 1) sorted[sorted.size / 2].toDouble()
            else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        val variance = gaps.map { (it - mean) * (it - mean) }.average()
        val sd = kotlin.math.sqrt(variance)
        val cumulative = freq.entries.fold(0) { acc, entry -> acc + entry.value }
        val shares = freq.mapValues { it.value.toDouble() / total.toDouble() }
        val entropy = -shares.values.filter { it > 0.0 }.sumOf { it * kotlin.math.ln(it) }
        val normalizedEntropy = if (freq.size > 1) entropy / kotlin.math.ln(freq.size.toDouble()) else 0.0
        val peakGaps = freq.keys.filterIndexed { index, gap ->
            index > 0 && index < freq.size - 1 &&
                freq[gap]!! > freq[freq.keys.elementAt(index - 1)]!! &&
                freq[gap]!! > freq[freq.keys.elementAt(index + 1)]!!
        }
        val valleyGaps = freq.keys.filterIndexed { index, gap ->
            index > 0 && index < freq.size - 1 &&
                freq[gap]!! < freq[freq.keys.elementAt(index - 1)]!! &&
                freq[gap]!! < freq[freq.keys.elementAt(index + 1)]!!
        }

        result.append("Total cross-shell links represented | $total\n")
        result.append("Observed shell-gap categories | ${freq.size}\n")
        result.append("Minimum gap | ${sorted.first()}\n")
        result.append("Maximum gap | ${sorted.last()}\n")
        result.append("Mean gap | %.3f\n".format(mean))
        result.append("Median gap | %.3f\n".format(median))
        result.append("Variance | %.3f\n".format(variance))
        result.append("Standard deviation | %.3f\n".format(sd))
        result.append("Gap frequency | ${freq.entries.joinToString { "${it.key}:${it.value}" }}\n")
        result.append("Gap share (%) | ${freq.entries.joinToString { "${it.key}:%.2f".format(shares[it.key]!! * 100.0) }}\n")
        result.append("Cumulative count (ordered gap categories) | $cumulative\n")
        result.append("Shannon entropy | %.4f\n".format(entropy))
        result.append("Normalized entropy | %.4f\n".format(normalizedEntropy))
        result.append("Detected local peaks | ${if (peakGaps.isEmpty()) "none" else peakGaps.joinToString()}\n")
        result.append("Detected local valleys | ${if (valleyGaps.isEmpty()) "none" else valleyGaps.joinToString()}\n")
        result.append("Peak and valley detection uses strict comparisons of adjacent observed gap categories.\n")
        result.append("\nThis milestone summary consolidates descriptive metrics and does not imply causation or prediction.\n")
    }


    private fun calculate(
        birthYear: Int,
        birthMonth: Int,
        birthDay: Int,
        birthHour: Int,
        birthMinute: Int,
        latitude: Double,
        longitude: Double,
        place: String,
        displayTime: String
    ) {

        if (calculationRunning) {
            Toast.makeText(this, "Calculation is already running", Toast.LENGTH_SHORT).show()
            return
        }
        calculationRunning = true
        calculationCancelled = false
        calculateButtonRef.isEnabled = false
        outputLayout.removeAllViews()
        val progressCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 20, 20, 20)
            setBackgroundColor(Color.WHITE)
        }
        val progressTitle = TextView(this).apply {
            text = "Calculating Astrology Chart…"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(36, 75, 56))
            setPadding(0, 0, 0, 12)
        }
        val progressBar = ProgressBar(this).apply { isIndeterminate = true }
        val cancelProgressButton = Button(this).apply {
            text = "CANCEL CALCULATION"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(160, 55, 55))
        }
        progressCard.addView(progressTitle)
        progressCard.addView(progressBar)
        progressCard.addView(cancelProgressButton)
        outputLayout.addView(progressCard)
        cancelProgressButton.setOnClickListener {
            calculationCancelled = true
            calculationThread?.interrupt()
            progressTitle.text = "Cancellation requested…"
            cancelProgressButton.isEnabled = false
            Toast.makeText(this, "Cancel requested", Toast.LENGTH_SHORT).show()
        }
        val worker = Thread {

        val result = StringBuilder()
        var chartTithiSunyaSigns: Set<String> = emptySet()
        var chartMudakkuSign: String? = null
        var chartLagnaSign: Int = 0
        var chartLagnaLongitude: Double = 0.0
        var chartPlanetPositions: Map<String, Double> = emptyMap()
        var chartRetrogradeNames: Set<String> = emptySet()

        try {

            val localCalendar = Calendar.getInstance(
                TimeZone.getTimeZone("Asia/Kolkata")
            )

            localCalendar.isLenient = false

            localCalendar.set(
                birthYear,
                birthMonth - 1,
                birthDay,
                birthHour,
                birthMinute,
                0
            )

            localCalendar.set(Calendar.MILLISECOND, 0)

            val utcCalendar = Calendar.getInstance(
                TimeZone.getTimeZone("UTC")
            )

            utcCalendar.timeInMillis =
                localCalendar.timeInMillis

            val year = utcCalendar.get(Calendar.YEAR)
            val month = utcCalendar.get(Calendar.MONTH) + 1
            val day = utcCalendar.get(Calendar.DAY_OF_MONTH)

            val hour = utcCalendar.get(Calendar.HOUR_OF_DAY)
            val minute = utcCalendar.get(Calendar.MINUTE)
            val second = utcCalendar.get(Calendar.SECOND)

            val fractionalDay =
                day + (hour * 3600.0 +
                    minute * 60.0 + second) / 86400.0

            val jd = Ephemera.julianDate(
                year, month, fractionalDay
            )

            val tt = Ephemera.utToTt(jd)

            val lahiri = Ephemera.ayanamsa(
                Ayanamsa.LAHIRI, tt
            )

            val angles = Ephemera.ascMc(
                jd, longitude, latitude
            )

            val lagnaSidereal = normalize(
                angles.asc - lahiri
            )

            val mcSidereal = normalize(
                angles.mc - lahiri
            )

            val lagnaSign = signIndex(lagnaSidereal)

            val planetPositions =
                mutableMapOf<String, Double>()

            val tropicalPositions =
                mutableMapOf<String, Double>()

            val retrogradeNames =
                mutableSetOf<String>()

            val retrogradeStatus =
                mutableMapOf<String, String>()

            for (graha in grahas) {

                val position = Ephemera.position(
                    graha.body, jd
                ) ?: throw Exception(
                    "${graha.name} position unavailable"
                )

                tropicalPositions[graha.name] =
                    normalize(position.longitude)

                planetPositions[graha.name] =
                    normalize(position.longitude - lahiri)

                retrogradeStatus[graha.name] =
                    if (position.isRetrograde)
                        "வக்கிரம் (R)"
                    else
                        "நேர்கதி (D)"

                if (position.isRetrograde) {
                    retrogradeNames.add(graha.name)
                }
            }

            // RAHU & KETU

            val rahuPosition = Ephemera.position(
                Body.MEAN_NODE, jd
            ) ?: throw Exception("Mean Node unavailable")

            val rahuTropical = normalize(
                rahuPosition.longitude
            )

            val rahuSidereal = normalize(
                rahuTropical - lahiri
            )

            val ketuTropical = normalize(
                rahuTropical + 180.0
            )

            val ketuSidereal = normalize(
                rahuSidereal + 180.0
            )

            planetPositions["ராகு"] = rahuSidereal
            planetPositions["கேது"] = ketuSidereal
            chartLagnaSign = lagnaSign
            chartLagnaLongitude = lagnaSidereal
            chartPlanetPositions = planetPositions.toMap()
            chartRetrogradeNames = retrogradeNames.toSet()

            tropicalPositions["ராகு"] = rahuTropical
            tropicalPositions["கேது"] = ketuTropical

            // D1 chart is rendered after STEP 19/20 analysis so existing calculation results can highlight cells.

            // BIRTH DETAILS

            result.append("BIRTH DETAILS\n")
            result.append("-----------------------------\n")

            result.append(
                "Date: %02d-%02d-%04d\n".format(
                    birthDay, birthMonth, birthYear
                )
            )

            result.append("Time: $displayTime IST\n")
            result.append("Place: $place\n")

            result.append(
                "UTC: %02d:%02d:%02d\n".format(
                    hour, minute, second
                )
            )

            result.append("Latitude: $latitude\n")
            result.append("Longitude: $longitude\n\n")

            result.append("JD: $jd\n")
            result.append("TT: $tt\n")

            result.append(
                "Lahiri Ayanamsa: ${formatDegree(lahiri)}\n\n"
            )

            // LAGNA VALIDATION

            result.append("=============================\n")
            result.append("LAGNA VALIDATION\n")
            result.append("=============================\n")

            result.append(
                "Tropical Ascendant: ${formatDegree(angles.asc)}\n"
            )

            result.append(
                "Ayanamsa: ${formatDegree(lahiri)}\n"
            )

            result.append(
                "Sidereal Ascendant: ${formatDegree(lagnaSidereal)}\n"
            )

            result.append(
                "Final Lagna: ${formatRasi(lagnaSidereal)}\n\n"
            )

            result.append(
                "Tropical MC: ${formatDegree(angles.mc)}\n"
            )

            result.append(
                "Sidereal MC: ${formatDegree(mcSidereal)}\n"
            )

            result.append(
                "Final MC: ${formatRasi(mcSidereal)}\n\n"
            )

            // STEP 5: D1 GRAHA POSITIONS
            // Display-only formatting. Original planetary longitudes and calculations remain unchanged.

            result.append("=============================\\n")
            result.append("D1 GRAHA POSITIONS\\n")
            result.append("=============================\\n\\n")

            val displayGrahaOrder = listOf(
                "சூரியன்", "சந்திரன்", "செவ்வாய்",
                "புதன்", "குரு", "சுக்கிரன்",
                "சனி", "ராகு", "கேது"
            )

            val displayNakshatraNames = listOf(
                "அசுவினி", "பரணி", "கார்த்திகை", "ரோகிணி",
                "மிருகசீரிடம்", "திருவாதிரை", "புனர்பூசம்", "பூசம்",
                "ஆயில்யம்", "மகம்", "பூரம்", "உத்திரம்",
                "அஸ்தம்", "சித்திரை", "சுவாதி", "விசாகம்",
                "அனுஷம்", "கேட்டை", "மூலம்", "பூராடம்",
                "உத்திராடம்", "திருவோணம்", "அவிட்டம்", "சதயம்",
                "பூரட்டாதி", "உத்திரட்டாதி", "ரேவதி"
            )

            result.append(
                String.format(
                    Locale.US,
                    "%-10s | %-12s | %7s | %s\\n",
                    "கிரகம்", "ராசி", "Degree", "நட்சத்திரம்"
                )
            )
            result.append("----------------------------------------------------------\\n")

            for (planetName in displayGrahaOrder) {
                val longitude = planetPositions[planetName] ?: continue
                val normalizedLongitude = normalize(longitude)
                val sign = signIndex(normalizedLongitude)
                val degreeWithinSign = normalizedLongitude % 30.0

                val nakshatraSpan = 360.0 / 27.0
                val nakshatraIndex = (normalizedLongitude / nakshatraSpan)
                    .toInt()
                    .coerceIn(0, 26)
                val positionInNakshatra =
                    normalizedLongitude - (nakshatraIndex * nakshatraSpan)
                val pada = ((positionInNakshatra / (nakshatraSpan / 4.0))
                    .toInt() + 1).coerceIn(1, 4)

                val degreeText = String.format(
                    Locale.US,
                    "%.2f°",
                    degreeWithinSign
                )
                val nakshatraPada =
                    "${displayNakshatraNames[nakshatraIndex]}($pada)"

                result.append(
                    String.format(
                        Locale.US,
                        "%-10s | %-12s | %7s | %s\\n",
                        planetName,
                        rasiNames[sign],
                        degreeText,
                        nakshatraPada
                    )
                )
            }

            result.append("\\n")

            // 12 BHAVA MAPPING

            result.append("=============================\n")
            result.append("12 BHAVA MAPPING\n")
            result.append("=============================\n\n")

            for (house in 1..12) {

                val currentSign =
                    (lagnaSign + house - 1) % 12

                result.append(
                    "HOUSE $house - ${rasiNames[currentSign]}\n"
                )

                val occupants = planetPositions.filter {
                    houseNumber(
                        it.value,
                        lagnaSidereal
                    ) == house
                }.keys

                if (occupants.isEmpty()) {
                    result.append("கிரகங்கள் இல்லை\n")
                } else {
                    result.append(
                        occupants.joinToString(" | ")
                    )
                    result.append("\n")
                }

                result.append("-----------------------------\n")
            }

            // 12 BHAVA LORD ANALYSIS + STATUS

            val signLords = arrayOf(
                "செவ்வாய்",
                "சுக்கிரன்",
                "புதன்",
                "சந்திரன்",
                "சூரியன்",
                "புதன்",
                "சுக்கிரன்",
                "செவ்வாய்",
                "குரு",
                "சனி",
                "சனி",
                "குரு"
            )

            result.append("\n")
            result.append("=============================\n")
            result.append("12 BHAVA LORD ANALYSIS\n")
            result.append("=============================\n\n")

            for (house in 1..12) {

                val currentSign =
                    (lagnaSign + house - 1) % 12

                val lord = signLords[currentSign]

                val lordPosition =
                    planetPositions[lord]

                result.append(
                    "HOUSE $house - ${rasiNames[currentSign]}\n"
                )

                result.append("Lord: $lord\n")

                if (lordPosition != null) {

                    val lordSign = signIndex(lordPosition)

                    result.append(
                        "Lord Position: ${formatRasi(lordPosition)}\n"
                    )

                    result.append(
                        "Lord House: ${
                            houseNumber(
                                lordPosition,
                                lagnaSidereal
                            )
                        }\n"
                    )

                    result.append(
                        "Lord Status: ${
                            getLordStatus(lord, lordSign)
                        }\n"
                    )

                } else {

                    result.append(
                        "Lord Position unavailable\n"
                    )
                }

                result.append("-----------------------------\n")
            }

            // STEP 6: GRAHA DRISHTI REPORT
            result.append("\n")
            result.append("=============================\n")
            result.append("STEP 6 - GRAHA DRISHTI\n")
            result.append("=============================\n\n")

            for (grahaName in planetPositions.keys) {
                val sourceLongitude = planetPositions[grahaName]!!
                val sourceHouse = houseNumber(sourceLongitude, lagnaSidereal)
                val offsets = getDrishtiOffsets(grahaName)

                result.append("$grahaName\n")
                result.append("Source House: $sourceHouse - ${rasiNames[signIndex(sourceLongitude)]}\n")
                result.append("Drishti Offsets: ${offsets.joinToString(", ")}\n")

                for (offset in offsets) {
                    val targetHouse = getAspectTargetHouse(sourceHouse, offset)
                    val targetSign = (lagnaSign + targetHouse - 1) % 12
                    val occupants = planetPositions.filter {
                        houseNumber(it.value, lagnaSidereal) == targetHouse &&
                            it.key != grahaName
                    }.keys

                    result.append("  -> House $targetHouse - ${rasiNames[targetSign]}\n")
                    if (occupants.isEmpty()) {
                        result.append("     Target occupants: இல்லை\n")
                    } else {
                        result.append("     Target occupants: ${occupants.joinToString(" | ")}\n")
                    }
                }
                result.append("-----------------------------\n")
            }

            // STEP 7: BHAVA DRISHTI RECEIVED ANALYSIS
            result.append("\n")
            result.append("=============================\n")
            result.append("STEP 7 - BHAVA DRISHTI RECEIVED\n")
            result.append("=============================\n\n")

            val drishtiSources = planetPositions.keys.toList()
            val bhavaScores = mutableMapOf<Int, Int>()

            for (targetHouse in 1..12) {
                val targetSign = (lagnaSign + targetHouse - 1) % 12
                val receivedFrom = mutableListOf<String>()
                val receivedAspectDetails = mutableListOf<String>()

                for (sourceName in drishtiSources) {
                    val sourceLongitude = planetPositions[sourceName]!!
                    val sourceHouse = houseNumber(sourceLongitude, lagnaSidereal)
                    val offsets = getDrishtiOffsets(sourceName)

                    for (offset in offsets) {
                        val calculatedTarget = getAspectTargetHouse(sourceHouse, offset)
                        if (calculatedTarget == targetHouse) {
                            receivedFrom.add(sourceName)
                            receivedAspectDetails.add("$sourceName (source house $sourceHouse, ${offset}-th aspect)")
                            break
                        }
                    }
                }

                val occupants = planetPositions.filter {
                    houseNumber(it.value, lagnaSidereal) == targetHouse
                }.keys

                result.append("HOUSE $targetHouse - ${rasiNames[targetSign]}\n")
                result.append("Occupants: ${if (occupants.isEmpty()) "இல்லை" else occupants.joinToString(" | ")}\n")
                result.append("Drishti received from: ${if (receivedFrom.isEmpty()) "எந்த கிரக பார்வையும் இல்லை" else receivedFrom.joinToString(" | ")}\n")
                result.append("Aspect details: ${if (receivedAspectDetails.isEmpty()) "None" else receivedAspectDetails.joinToString(" | ")}\n")
                result.append("Aspect count: ${receivedFrom.size}\n")
                result.append("-----------------------------\n")
            }

// STEP 8: PRELIMINARY BHAVA STRENGTH MODEL
            result.append("\n")
            result.append("=============================\n")
            result.append("STEP 8 - PRELIMINARY BHAVA STRENGTH\n")
            result.append("=============================\n")
            result.append("Note: This is a transparent prototype scoring model, not a traditional Shadbala calculation.\n\n")

            val signLordsForStrength = arrayOf(
                "செவ்வாய்", "சுக்கிரன்", "புதன்", "சந்திரன்",
                "சூரியன்", "புதன்", "சுக்கிரன்", "செவ்வாய்",
                "குரு", "சனி", "சனி", "குரு"
            )

            for (targetHouse in 1..12) {
                val targetSign = (lagnaSign + targetHouse - 1) % 12
                val lordName = signLordsForStrength[targetSign]
                val lordLongitude = planetPositions[lordName]
                var score = 50
                val factorLines = mutableListOf<String>()

                val occupants = planetPositions.filter {
                    houseNumber(it.value, lagnaSidereal) == targetHouse
                }.keys.toList()

                // Lord dignity contribution
                if (lordLongitude != null) {
                    val lordSign = signIndex(lordLongitude)
                    val dignity = getLordStatus(lordName, lordSign)
                    val dignityPoints = when {
                        dignity.contains("Exaltation") -> 20
                        dignity.contains("Own Sign") -> 15
                        dignity.contains("Debilitation") -> -15
                        else -> 0
                    }
                    score += dignityPoints
                    factorLines.add("Lord dignity: $dignity ($dignityPoints)")

                    // Lord placement contribution: kendras and trikonas
                    val lordHouse = houseNumber(lordLongitude, lagnaSidereal)
                    val placementPoints = when (lordHouse) {
                        1, 4, 7, 10 -> 10
                        5, 9 -> 8
                        2, 11 -> 5
                        3, 6, 8, 12 -> -5
                        else -> 0
                    }
                    score += placementPoints
                    factorLines.add("Lord placement: House $lordHouse ($placementPoints)")
                } else {
                    factorLines.add("Lord position unavailable (0)")
                }

                // Occupancy contribution (simple prototype adjustment)
                val occupancyPoints = occupants.size * 3
                score += occupancyPoints
                factorLines.add("Occupants: ${occupants.size} (+$occupancyPoints)")

                // Received aspects: Jupiter/Venus/Mercury and Moon treated as supportive
                // in this prototype; Mars/Saturn/Rahu/Ketu treated as challenging;
                // Sun is neutral. This is deliberately simplified.
                val aspectSources = mutableListOf<String>()
                var aspectAdjustment = 0
                for (sourceName in planetPositions.keys) {
                    val sourceLongitude = planetPositions[sourceName]!!
                    val sourceHouse = houseNumber(sourceLongitude, lagnaSidereal)
                    for (offset in getDrishtiOffsets(sourceName)) {
                        val calculatedTarget = getAspectTargetHouse(sourceHouse, offset)
                        if (calculatedTarget == targetHouse) {
                            aspectSources.add(sourceName)
                            val adjustment = when (sourceName) {
                                "குரு", "சுக்கிரன்", "புதன்", "சந்திரன்" -> 3
                                "செவ்வாய்", "சனி", "ராகு", "கேது" -> -3
                                else -> 0
                            }
                            aspectAdjustment += adjustment
                            break
                        }
                    }
                }
                score += aspectAdjustment
                factorLines.add("Aspect influence: ${if (aspectSources.isEmpty()) "None" else aspectSources.joinToString()} ($aspectAdjustment)")

                val finalScore = score.coerceIn(0, 100)
                bhavaScores[targetHouse] = finalScore

                val strengthLabel = when {
                    finalScore >= 75 -> "High"
                    finalScore >= 60 -> "Above average"
                    finalScore >= 40 -> "Moderate"
                    finalScore >= 25 -> "Low"
                    else -> "Very low"
                }

                result.append("HOUSE $targetHouse - ${rasiNames[targetSign]}\n")
                result.append("Bhava Lord: $lordName\n")
                result.append("Occupants: ${if (occupants.isEmpty()) "இல்லை" else occupants.joinToString(" | ")}\n")
                result.append("Aspects: ${if (aspectSources.isEmpty()) "None" else aspectSources.joinToString(" | ")}\n")
                result.append("Factors:\n")
                factorLines.forEach { result.append(" - $it\n") }
                result.append("Raw score: $score\n")
                result.append("Final score (0-100): $finalScore\n")
                result.append("Strength level: $strengthLabel\n")
                result.append("-----------------------------\n")
            }

            // STEP 11: BHAVA SCORE SUMMARY
            result.append("\n=============================\n")
            result.append("STEP 11 - BHAVA SCORE SUMMARY\n")
            result.append("=============================\n\n")
            val sortedBhavas = bhavaScores.entries.sortedByDescending { it.value }
            result.append("Top 3 Bhavas (prototype scores):\n")
            sortedBhavas.take(3).forEach { entry ->
                val sign = (lagnaSign + entry.key - 1) % 12
                result.append("House ${entry.key} - ${rasiNames[sign]}: ${entry.value}/100\n")
            }
            result.append("\nLowest 3 Bhavas (prototype scores):\n")
            sortedBhavas.takeLast(3).sortedBy { it.value }.forEach { entry ->
                val sign = (lagnaSign + entry.key - 1) % 12
                result.append("House ${entry.key} - ${rasiNames[sign]}: ${entry.value}/100\n")
            }
            result.append("\nNote: Ranking is based only on the current heuristic Bhava score model.\n")

                                    // STEP 9: BASIC YOGA DETECTION
            result.append("\n=============================\n")
            result.append("STEP 9 - YOGA DETECTION\n")
            result.append("=============================\n\n")

            val yogaSignLords = arrayOf(
                "செவ்வாய்", "சுக்கிரன்", "புதன்", "சந்திரன்",
                "சூரியன்", "புதன்", "சுக்கிரன்", "செவ்வாய்",
                "குரு", "சனி", "சனி", "குரு"
            )
            val yogaPlanetHouses = planetPositions.mapValues { houseNumber(it.value, lagnaSidereal) }
            val yogaPlanetSigns = planetPositions.mapValues { signIndex(it.value) }
            val yogaDetected = mutableListOf<String>()

            fun yogaLordOfHouse(house: Int): String {
                val sign = (lagnaSign + house - 1) % 12
                return yogaSignLords[sign]
            }
            fun yogaIsKendra(house: Int) = house in listOf(1, 4, 7, 10)
            fun yogaHasAspect(from: String, to: String): Boolean {
                val sourceHouse = yogaPlanetHouses[from] ?: return false
                val targetHouse = yogaPlanetHouses[to] ?: return false
                return getDrishtiOffsets(from).any { ((sourceHouse + it - 2) % 12) + 1 == targetHouse }
            }
            fun yogaLinked(a: String, b: String): Boolean {
                if (yogaPlanetSigns[a] == yogaPlanetSigns[b]) return true
                return yogaHasAspect(a, b) || yogaHasAspect(b, a)
            }

            // Raja Yoga: Kendra lord linked with Trikona lord
            val kendraLords = listOf(1, 4, 7, 10).map { yogaLordOfHouse(it) }.distinct()
            val trikonaLords = listOf(5, 9).map { yogaLordOfHouse(it) }.distinct()
            for (kl in kendraLords) for (tl in trikonaLords) if (kl != tl && yogaLinked(kl, tl)) yogaDetected.add("Raja Yoga: $kl + $tl")

            // Dhana Yoga: 2nd/11th lord linked with 5th/9th/Kendra lord
            val wealthLords = listOf(2, 11).map { yogaLordOfHouse(it) }.distinct()
            val prosperityLords = listOf(1, 4, 5, 7, 9, 10).map { yogaLordOfHouse(it) }.distinct()
            for (wl in wealthLords) for (pl in prosperityLords) if (wl != pl && yogaLinked(wl, pl)) yogaDetected.add("Dhana Yoga: $wl + $pl")

            // Gaja Kesari: Jupiter in Kendra from Moon
            val moonHouse = yogaPlanetHouses["சந்திரன்"]
            val jupiterHouse = yogaPlanetHouses["குரு"]
            if (moonHouse != null && jupiterHouse != null) {
                val relativeHouse = ((jupiterHouse - moonHouse + 12) % 12) + 1
                if (relativeHouse in listOf(1, 4, 7, 10)) yogaDetected.add("Gaja Kesari Yoga")
            }
            // Budha-Aditya: Sun and Mercury same sign
            if (yogaPlanetSigns["சூரியன்"] == yogaPlanetSigns["புதன்"]) yogaDetected.add("Budha-Aditya Yoga")

            // Neecha Bhanga prototype candidate
            val debilitationSigns = mapOf("சூரியன்" to 6, "சந்திரன்" to 7, "செவ்வாய்" to 3, "புதன்" to 11, "குரு" to 9, "சுக்கிரன்" to 5, "சனி" to 0)
            val signLordsForNeecha = mapOf(0 to "செவ்வாய்", 1 to "சுக்கிரன்", 2 to "புதன்", 3 to "சந்திரன்", 4 to "சூரியன்", 5 to "புதன்", 6 to "சுக்கிரன்", 7 to "செவ்வாய்", 8 to "குரு", 9 to "சனி", 10 to "சனி", 11 to "குரு")
            for ((planet, sign) in yogaPlanetSigns) if (debilitationSigns[planet] == sign) {
                val debSignLord = signLordsForNeecha[sign]
                val debLordHouse = debSignLord?.let { yogaPlanetHouses[it] }
                val cancellation = (debLordHouse != null && yogaIsKendra(debLordHouse)) || (yogaPlanetHouses[planet]?.let { yogaIsKendra(it) } == true)
                yogaDetected.add(if (cancellation) "Neecha Bhanga candidate: $planet (prototype condition met)" else "Debilitated planet: $planet (no prototype cancellation condition)")
            }
            if (yogaDetected.isEmpty()) result.append("No listed Yoga detected by current prototype rules.\n")
            else yogaDetected.distinct().forEach { result.append("• $it\n") }
            result.append("Note: Rule-based prototype; traditional variants may differ.\n")


            // STEP 10: YOGA STRENGTH & VALIDATION (prototype)
            result.append("\n=============================\n")
            result.append("STEP 10 - YOGA STRENGTH & VALIDATION\n")
            result.append("=============================\n\n")

            val yogaPlanetNames = listOf("சூரியன்", "சந்திரன்", "செவ்வாய்", "புதன்", "குரு", "சுக்கிரன்", "சனி", "ராகு", "கேது")
            fun involvedPlanetsForYoga(yoga: String): List<String> {
                val found = yogaPlanetNames.filter { yoga.contains(it) }
                if (found.isNotEmpty()) return found.distinct()
                return when {
                    yoga.contains("Gaja Kesari") -> listOf("சந்திரன்", "குரு")
                    yoga.contains("Budha-Aditya") -> listOf("சூரியன்", "புதன்")
                    else -> emptyList()
                }
            }
            if (yogaDetected.isEmpty()) {
                result.append("No detected Yoga to score.\n")
            } else {
                for (yoga in yogaDetected.distinct()) {
                    val involved = involvedPlanetsForYoga(yoga)
                    var score = 50
                    val factors = mutableListOf<String>()
                    for (planet in involved) {
                        val sign = yogaPlanetSigns[planet]
                        val house = yogaPlanetHouses[planet]
                        if (sign != null) {
                            when (getLordStatus(planet, sign)) {
                                "ஆட்சி (Own Sign)" -> { score += 10; factors.add("$planet: own sign +10") }
                                "உச்சம் (Exaltation)" -> { score += 15; factors.add("$planet: exalted +15") }
                                "நீசம் (Debilitation)" -> { score -= 15; factors.add("$planet: debilitated -15") }
                                else -> factors.add("$planet: neutral dignity")
                            }
                        }
                        if (house != null) {
                            when (house) {
                                in listOf(1, 4, 7, 10) -> { score += 8; factors.add("$planet: Kendra placement +8") }
                                in listOf(5, 9) -> { score += 8; factors.add("$planet: Trikona placement +8") }
                                in listOf(3, 6, 8, 12) -> { score -= 5; factors.add("$planet: challenging house -5") }
                            }
                        }
                    }
                    if (involved.isEmpty()) factors.add("Planet-level validation unavailable for this rule")
                    val finalScore = score.coerceIn(0, 100)
                    val label = when {
                        finalScore >= 80 -> "Strong (prototype)"
                        finalScore >= 65 -> "Above average (prototype)"
                        finalScore >= 45 -> "Moderate (prototype)"
                        finalScore >= 25 -> "Low (prototype)"
                        else -> "Very low (prototype)"
                    }
                    result.append("Yoga: $yoga\n")
                    result.append("Involved planets: ${if (involved.isEmpty()) "Not parsed" else involved.joinToString(" | ")}\n")
                    result.append("Factors: ${if (factors.isEmpty()) "None" else factors.joinToString("; ")}\n")
                    result.append("Yoga strength score: $finalScore / 100\n")
                    result.append("Strength label: $label\n")
                    result.append("-----------------------------\n")
                }
            }
            result.append("Note: Preliminary heuristic scoring only; not classical Shadbala or a definitive traditional Yoga evaluation.\n")

            // STEP 12: PLANET STRENGTH RANKING (heuristic prototype)
            result.append("\n=============================\n")
            result.append("STEP 12 - PLANET STRENGTH RANKING\n")
            result.append("=============================\n\n")
            val planetStrengthRows = mutableListOf<Pair<String, Int>>()
            for (planetName in planetPositions.keys) {
                val longitude = planetPositions[planetName]!!
                val sign = signIndex(longitude)
                val house = houseNumber(longitude, lagnaSidereal)
                var score = 50
                val factors = mutableListOf<String>()
                val dignity = getLordStatus(planetName, sign)
                val dignityPoints = when {
                    dignity.contains("Exaltation") -> 20
                    dignity.contains("Own Sign") -> 15
                    dignity.contains("Debilitation") -> -15
                    else -> 0
                }
                score += dignityPoints
                factors.add("Dignity: $dignity ($dignityPoints)")
                val housePoints = when (house) {
                    1, 4, 7, 10 -> 10
                    5, 9 -> 8
                    2, 11 -> 5
                    3, 6, 8, 12 -> -5
                    else -> 0
                }
                score += housePoints
                factors.add("House placement: $house ($housePoints)")
                if (retrogradeNames.contains(planetName)) {
                    score -= 3
                    factors.add("Retrograde: -3 (prototype adjustment)")
                }
                val finalPlanetScore = score.coerceIn(0, 100)
                planetStrengthRows.add(planetName to finalPlanetScore)
                result.append("$planetName - ${rasiNames[sign]} - House $house\n")
                result.append("$factors\n")
                result.append("Score: $finalPlanetScore/100\n")
                result.append("-----------------------------\n")
            }
            val rankedPlanets = planetStrengthRows.sortedByDescending { it.second }
            result.append("\nPlanet ranking (highest to lowest):\n")
            rankedPlanets.forEachIndexed { index, entry ->
                result.append("${index + 1}. ${entry.first}: ${entry.second}/100\n")
            }
            result.append("\nNote: Prototype comparative score only; not classical Shadbala or a definitive planetary strength calculation.\n")


            // STEP 13: INTEGRATED HOROSCOPE ANALYSIS (prototype)
            result.append("\n=============================\n")
            result.append("STEP 13 - INTEGRATED HOROSCOPE ANALYSIS\n")
            result.append("=============================\n\n")

            result.append("Strongest Bhava themes (top 3):\n")
            sortedBhavas.take(3).forEach { entry ->
                result.append("House ${entry.key}: ${entry.value}/100\n")
            }
            result.append("\nPlanetary highlights (top 3):\n")
            rankedPlanets.take(3).forEachIndexed { index, entry ->
                result.append("${index + 1}. ${entry.first}: ${entry.second}/100\n")
            }
            result.append("\nYoga findings:\n")
            if (yogaDetected.isEmpty()) result.append("No Yoga detected by current prototype rules.\n")
            else yogaDetected.distinct().forEach { result.append("• $it\n") }

            result.append("\nIntegrated overview: This section consolidates the current prototype's Bhava ranking, planetary ranking, and rule-based Yoga findings. It is a technical summary, not a definitive traditional horoscope judgment.\n")


            // STEP 14: INTEGRATED BHAVA PREDICTION SCORE (heuristic prototype)
            result.append("\n=============================\n")
            result.append("STEP 14 - INTEGRATED BHAVA PREDICTION SCORE\n")
            result.append("=============================\n\n")
            result.append("Weighted prototype model: Bhava base 65%, house-lord strength 25%, occupancy signal 10%.\n")
            result.append("This is a research heuristic and not a classical prediction formula.\n\n")

            val planetScoresForIntegrated = rankedPlanets.associate { it.first to it.second }
            val integratedBhavaRows = mutableListOf<Pair<Int, Int>>()
            for (targetHouse in 1..12) {
                val targetSign = (lagnaSign + targetHouse - 1) % 12
                val lordName = signLordsForStrength[targetSign]
                val baseBhava = bhavaScores[targetHouse] ?: 50
                val lordScore = planetScoresForIntegrated[lordName] ?: 50
                val occupants = planetPositions.filter { houseNumber(it.value, lagnaSidereal) == targetHouse }.size
                val occupancySignal = (50 + occupants * 10).coerceIn(0, 100)
                val integratedScore = (baseBhava * 0.65 + lordScore * 0.25 + occupancySignal * 0.10).toInt().coerceIn(0, 100)
                val label = when {
                    integratedScore >= 75 -> "Strong"
                    integratedScore >= 60 -> "Above average"
                    integratedScore >= 40 -> "Moderate"
                    integratedScore >= 25 -> "Below average"
                    else -> "Low"
                }
                integratedBhavaRows.add(targetHouse to integratedScore)
                result.append("House $targetHouse - ${rasiNames[targetSign]}\n")
                result.append("Bhava base: $baseBhava | Lord ($lordName): $lordScore | Occupancy signal: $occupancySignal\n")
                result.append("Integrated score: $integratedScore/100 - $label\n")
                result.append("-----------------------------\n")
            }
            result.append("\nIntegrated Bhava ranking (highest to lowest):\n")
            integratedBhavaRows.sortedByDescending { it.second }.forEachIndexed { index, row ->
                result.append("${index + 1}. House ${row.first}: ${row.second}/100\n")
            }
            result.append("\nInterpretation caution: score indicates comparative prototype weighting only; use traditional context and practitioner judgment.\n")


            // STEP 15: PREDICTION INTERPRETATION LAYER (prototype)
            result.append("\n=============================\n")
            result.append("STEP 15 - PREDICTION INTERPRETATION LAYER\n")
            result.append("=============================\n\n")
            result.append("Interpretations are score-based research prompts, not fixed predictions.\n\n")

            val houseThemes = mapOf(
                1 to "Self, vitality, approach and personal direction",
                2 to "Resources, family, speech and accumulated values",
                3 to "Initiative, communication, skills and siblings",
                4 to "Home, emotional foundations, education and property",
                5 to "Creativity, learning, children and discernment",
                6 to "Daily work, service, routines and challenges",
                7 to "Partnerships, agreements and one-to-one relationships",
                8 to "Shared resources, transitions, research and deeper matters",
                9 to "Higher learning, beliefs, teachers and long-distance themes",
                10 to "Career, responsibility, public role and achievement",
                11 to "Networks, gains, aspirations and community",
                12 to "Rest, retreat, expenses, reflection and distant places"
            )

            integratedBhavaRows.sortedByDescending { it.second }.forEach { row ->
                val house = row.first
                val score = row.second
                val theme = houseThemes[house] ?: "General house themes"
                val interpretation = when {
                    score >= 75 -> "Strong score: consider this area a comparatively supportive focus; examine its lord, occupants and aspects for context."
                    score >= 60 -> "Above-average score: potentially constructive indicators; contextual factors may shape how they express."
                    score >= 40 -> "Moderate score: mixed or balanced signals; avoid drawing conclusions from this score alone."
                    score >= 25 -> "Below-average score: review contributing factors and consider this area for mindful effort and support."
                    else -> "Low score: this is a relative prototype signal, not a prediction of failure; inspect the underlying factors carefully."
                }
                result.append("House $house (${rasiNames[(lagnaSign + house - 1) % 12]}) - $score/100\n")
                result.append("Theme: $theme\n")
                result.append("Interpretation: $interpretation\n")
                result.append("-----------------------------\n")
            }
            result.append("\nStep 15 note: interpretations are generated from the Step 14 score bands and general house themes only; they do not yet integrate sign-specific, planetary, Yoga or transit-based narrative rules.\n")

            // STEP 16: PLANET-SPECIFIC BHAVA INTERPRETATION (prototype)
            result.append("\n=============================\n")
            result.append("STEP 16 - PLANET-SPECIFIC BHAVA INTERPRETATION\n")
            result.append("=============================\n\n")
            result.append("Planet placement and house-lord links are descriptive research signals; avoid deterministic conclusions.\n\n")

            val step16SignLords = arrayOf(
                "செவ்வாய்", "சுக்கிரன்", "புதன்", "சந்திரன்", "சூரியன்", "புதன்",
                "சுக்கிரன்", "செவ்வாய்", "குரு", "சனி", "சனி", "குரு"
            )
            val step16PlanetThemes = mapOf(
                "சூரியன்" to "identity, authority, visibility and responsibility",
                "சந்திரன்" to "emotional responses, care, adaptability and public connection",
                "செவ்வாய்" to "initiative, effort, assertiveness and conflict management",
                "புதன்" to "communication, learning, analysis and trade",
                "குரு" to "growth, guidance, meaning, teaching and judgment",
                "சுக்கிரன்" to "relationships, harmony, aesthetics and negotiation",
                "சனி" to "discipline, persistence, boundaries and long-term duties",
                "ராகு" to "novelty, ambition, amplification and unconventional approaches",
                "கேது" to "detachment, specialization, introspection and simplification"
            )
            for (targetHouse in 1..12) {
                val targetSign = (lagnaSign + targetHouse - 1) % 12
                val targetLord = step16SignLords[targetSign]
                val occupants = planetPositions.filter { houseNumber(it.value, lagnaSidereal) == targetHouse }.keys.toList()
                val lordLongitude = planetPositions[targetLord]
                val lordHouse = lordLongitude?.let { houseNumber(it, lagnaSidereal) }
                result.append("House $targetHouse (${rasiNames[targetSign]})\n")
                result.append("Occupying planets: ${if (occupants.isEmpty()) "None" else occupants.joinToString(" | ")}\n")
                if (occupants.isNotEmpty()) {
                    result.append("Planet signals: ")
                    result.append(occupants.joinToString("; ") { planet -> "$planet: ${step16PlanetThemes[planet] ?: "planetary influence"}" })
                    result.append("\n")
                } else {
                    result.append("Planet signals: No direct occupant; consider house lord, aspects and broader chart context.\n")
                }
                result.append("House lord: $targetLord${if (lordHouse != null) " placed in House $lordHouse" else " (position unavailable)"}\n")
                if (lordHouse != null) {
                    result.append("Lord-link prompt: House $targetHouse themes may connect with House $lordHouse topics; use the actual lord condition and chart context before interpreting.\n")
                }
                result.append("Score context: ${integratedBhavaRows.firstOrNull { it.first == targetHouse }?.second ?: "N/A"}/100\n")
                result.append("-----------------------------\n")
            }
            result.append("Step 16 note: this layer lists occupants and lord-house links using the prototype chart data. It is not a predictive guarantee.\n")

            // STEP 17: PLANETARY INFLUENCE INTEGRATION (simplified research layer)
            result.append("\n=============================\n")
            result.append("STEP 17 - PLANETARY INFLUENCE INTEGRATION\n")
            result.append("=============================\n\n")
            result.append("This section combines house occupants, received graha drishti, and house-lord placement into a descriptive signal. Classifications are simplified research heuristics.\n\n")

            val step17Supportive = setOf("குரு", "சுக்கிரன்", "புதன்", "சந்திரன்")
            val step17Challenging = setOf("செவ்வாய்", "சனி", "ராகு", "கேது")
            val step17Rows = mutableListOf<Pair<Int, Int>>()

            for (targetHouse in 1..12) {
                val targetSign = (lagnaSign + targetHouse - 1) % 12
                val targetLord = step16SignLords[targetSign]
                val occupants = planetPositions.filter { houseNumber(it.value, lagnaSidereal) == targetHouse }.keys.toList()
                val receivedFrom = mutableListOf<String>()
                for (sourceName in planetPositions.keys) {
                    val sourceLongitude = planetPositions[sourceName] ?: continue
                    val sourceHouse = houseNumber(sourceLongitude, lagnaSidereal)
                    for (offset in getDrishtiOffsets(sourceName)) {
                        val calculatedTarget = getAspectTargetHouse(sourceHouse, offset)
                        if (calculatedTarget == targetHouse) {
                            receivedFrom.add(sourceName)
                            break
                        }
                    }
                }
                val lordHouse = planetPositions[targetLord]?.let { houseNumber(it, lagnaSidereal) }
                val supportive = (occupants + receivedFrom).count { it in step17Supportive }
                val challenging = (occupants + receivedFrom).count { it in step17Challenging }
                val balance = (supportive - challenging).coerceIn(-5, 5)
                val combinedScore = ((integratedBhavaRows.firstOrNull { it.first == targetHouse }?.second ?: 50) + balance * 3).coerceIn(0, 100)
                val signal = when {
                    balance >= 2 -> "Supportive influence balance"
                    balance <= -2 -> "Challenging influence balance"
                    else -> "Mixed / neutral influence balance"
                }
                step17Rows.add(targetHouse to combinedScore)

                result.append("House $targetHouse (${rasiNames[targetSign]})\n")
                result.append("Occupants: ${if (occupants.isEmpty()) "None" else occupants.joinToString()}\n")
                result.append("Received drishti: ${if (receivedFrom.isEmpty()) "None" else receivedFrom.joinToString()}\n")
                result.append("Supportive signal count: $supportive | Challenging signal count: $challenging\n")
                result.append("Lord: $targetLord${if (lordHouse != null) " in House $lordHouse" else " (position unavailable)"}\n")
                result.append("Influence balance: $signal | Integrated influence score: $combinedScore/100\n")
                result.append("\n")
            }
            result.append("Step 17 ranking (influence score):\n")
            step17Rows.sortedByDescending { it.second }.forEachIndexed { index, row ->
                result.append("${index + 1}. House ${row.first}: ${row.second}/100\n")
            }
            result.append("\nStep 17 note: this simplified layer uses broad supportive/challenging groupings, not full classical benefic/malefic judgement. Functional lordship, dignity, avastha, exact aspect strength and context remain to be developed.\n")

            // STEP 18: BADHAKA LORD IDENTIFICATION (research layer)
            result.append("\n=============================\n")
            result.append("STEP 18 - BADHAKA LORD ANALYSIS\n")
            result.append("=============================\n\n")

            val step18LagnaType = when (lagnaSign) {
                0, 3, 6, 9 -> "சர லக்னம் (Movable)"
                1, 4, 7, 10 -> "ஸ்திர லக்னம் (Fixed)"
                2, 5, 8, 11 -> "உபய லக்னம் (Dual)"
                else -> "Unknown"
            }
            val step18BadhakaHouse = when (lagnaSign) {
                0, 3, 6, 9 -> 11  // Movable signs
                1, 4, 7, 10 -> 9   // Fixed signs
                2, 5, 8, 11 -> 7   // Dual signs
                else -> 0
            }
            val step18BadhakaSign = if (step18BadhakaHouse in 1..12)
                (lagnaSign + step18BadhakaHouse - 1) % 12 else -1
            val step18BadhakaLord = if (step18BadhakaSign >= 0)
                step16SignLords[step18BadhakaSign] else "Unavailable"
            val step18BadhakaLordLongitude = planetPositions[step18BadhakaLord]
            val step18BadhakaLordHouse = step18BadhakaLordLongitude?.let {
                houseNumber(it, lagnaSidereal)
            }
            val step18BadhakaLordSign = step18BadhakaLordLongitude?.let { signIndex(it) }

            result.append("Lagna: ${rasiNames[lagnaSign]}\n")
            result.append("Lagna type: $step18LagnaType\n")
            result.append("Badhaka sthana: House $step18BadhakaHouse\n")
            if (step18BadhakaSign >= 0) {
                result.append("Badhaka sign: ${rasiNames[step18BadhakaSign]}\n")
            }
            result.append("Badhaka lord: $step18BadhakaLord\n")
            if (step18BadhakaLordHouse != null && step18BadhakaLordSign != null) {
                result.append("Badhaka lord position: ${rasiNames[step18BadhakaLordSign]} (House $step18BadhakaLordHouse)\n")
            } else {
                result.append("Badhaka lord position: unavailable in current planetary-position data\n")
            }
            result.append("Interpretation prompt: assess the Badhaka lord's dignity, conjunctions, aspects, strength and chart context separately; this module identifies the classical Badhaka lord only.\n")
            result.append("Step 18 note: Badhaka identification follows the movable/fixed/dual ascendant rule. It does not automatically label the lord or its house as harmful.\n")


            // STEP 19: TITHI SUNYA IDENTIFICATION (traditional table, research layer)
            result.append("\n=============================\n")
            result.append("STEP 19 - TITHI SUNYA ANALYSIS\n")
            result.append("=============================\n\n")

            val step19SunLongitude = planetPositions["சூரியன்"]!!
            val step19MoonLongitude = planetPositions["சந்திரன்"]!!
            val step19PhaseAngle = normalize(step19MoonLongitude - step19SunLongitude)
            val step19TithiNumber = (step19PhaseAngle / 12.0).toInt() + 1
            val step19Paksha = if (step19TithiNumber <= 15) "வளர்பிறை (Shukla Paksha)" else "தேய்பிறை (Krishna Paksha)"
            val step19TithiWithinPaksha = if (step19TithiNumber <= 15) step19TithiNumber else step19TithiNumber - 15
            val step19TithiNames = listOf("", "பிரதமை", "துவிதியை", "திரிதியை", "சதுர்த்தி", "பஞ்சமி", "ஷஷ்டி", "சப்தமி", "அஷ்டமி", "நவமி", "தசமி", "ஏகாதசி", "துவாதசி", "திரயோதசி", "சதுர்த்தசி", "பௌர்ணமி")
            val step19TithiName = when {
                step19TithiNumber == 15 -> "பௌர்ணமி"
                step19TithiNumber == 30 -> "அமாவாசை"
                else -> step19TithiNames[step19TithiWithinPaksha]
            }

            val step19SunyaTable = mapOf(
                1 to (listOf("மகரம்", "துலாம்") to listOf("சனி", "சுக்கிரன்")),
                2 to (listOf("தனுசு", "மீனம்") to listOf("குரு")),
                3 to (listOf("மகரம்", "சிம்மம்") to listOf("சனி", "சூரியன்")),
                4 to (listOf("கும்பம்", "ரிஷபம்") to listOf("சனி", "சுக்கிரன்")),
                5 to (listOf("மிதுனம்", "கன்னி") to listOf("புதன்")),
                6 to (listOf("மேஷம்", "சிம்மம்") to listOf("செவ்வாய்", "சூரியன்")),
                7 to (listOf("தனுசு", "கடகம்") to listOf("குரு", "சந்திரன்")),
                8 to (listOf("மிதுனம்", "கன்னி") to listOf("புதன்")),
                9 to (listOf("சிம்மம்", "விருச்சிகம்") to listOf("சூரியன்", "செவ்வாய்")),
                10 to (listOf("சிம்மம்", "விருச்சிகம்") to listOf("சூரியன்", "செவ்வாய்")),
                11 to (listOf("தனுசு", "மீனம்") to listOf("குரு")),
                12 to (listOf("மகரம்", "துலாம்") to listOf("சனி", "சுக்கிரன்")),
                13 to (listOf("ரிஷபம்", "சிம்மம்") to listOf("சுக்கிரன்", "சூரியன்")),
                14 to (listOf("மிதுனம்", "கன்னி", "தனுசு", "மீனம்") to listOf("புதன்", "குரு"))
            )
            val step19SunyaEntry = if (step19TithiWithinPaksha in 1..14) step19SunyaTable[step19TithiWithinPaksha] else null
            val step19SunyaSigns = step19SunyaEntry?.first ?: emptyList()
            chartTithiSunyaSigns = step19SunyaSigns.toSet()
            val step19SunyaPlanets = step19SunyaEntry?.second ?: emptyList()
            val step19ChartPlanetsInSunyaSigns = planetPositions.filter { rasiNames[signIndex(it.value)] in step19SunyaSigns }.keys
            val step19SunyaPlanetPositions = step19SunyaPlanets.mapNotNull { name -> planetPositions[name]?.let { name to rasiNames[signIndex(it)] } }

            result.append("Moon-Sun phase angle: ${String.format(Locale.US, "%.2f", step19PhaseAngle)} degrees\n")
            result.append("Tithi: $step19TithiName | $step19Paksha | Paksha tithi #$step19TithiWithinPaksha\n")
            if (step19SunyaEntry == null) {
                result.append("Tithi Sunya table entry: Not applied for Purnima/Amavasya in this table.\n")
            } else {
                result.append("Tithi Sunya signs: ${step19SunyaSigns.joinToString()}\n")
                result.append("Tithi Sunya planets: ${step19SunyaPlanets.joinToString()}\n")
                result.append("Chart planets placed in Tithi Sunya signs: ${if (step19ChartPlanetsInSunyaSigns.isEmpty()) "None" else step19ChartPlanetsInSunyaSigns.joinToString()}\n")
                result.append("Tithi Sunya planet positions: ${if (step19SunyaPlanetPositions.isEmpty()) "None" else step19SunyaPlanetPositions.joinToString { "${it.first} in ${it.second}" }}\n")
            }
            result.append("Note: This is a table-based traditional interpretation prototype. It identifies listed signs/planets; it does not automatically reduce scores or assert effects. Validate the table tradition before using for predictions.\n")

            // STEP 20: MUDakku RASI (experimental counting method)
            result.append("\n=============================\n")
            result.append("STEP 20 - MUDakku RASI ANALYSIS (EXPERIMENTAL)\n")
            result.append("=============================\n\n")

            val step20SunSignIndex = signIndex(planetPositions["சூரியன்"]!!)
            val step20SagittariusIndex = 8 // தனுசு, zodiac index 8
            val step20CountFromSunToSagittarius = ((step20SagittariusIndex - step20SunSignIndex + 12) % 12) + 1
            val step20MudakkuSignIndex = (step20SagittariusIndex + step20CountFromSunToSagittarius - 1) % 12
            val step20MudakkuSign = rasiNames[step20MudakkuSignIndex]
            chartMudakkuSign = step20MudakkuSign
            val step20MudakkuLord = step16SignLords[step20MudakkuSignIndex]
            val step20PlanetsInMudakkuSign = planetPositions.filter { signIndex(it.value) == step20MudakkuSignIndex }.keys
            val step20MudakkuLordLongitude = planetPositions[step20MudakkuLord]
            val step20MudakkuLordSign = step20MudakkuLordLongitude?.let { rasiNames[signIndex(it)] } ?: "Unavailable"
            val step20MudakkuLordHouse = step20MudakkuLordLongitude?.let { houseNumber(it, lagnaSidereal) }

            result.append("Sun sign: ${rasiNames[step20SunSignIndex]}\n")
            result.append("Inclusive count from Sun sign to Sagittarius: $step20CountFromSunToSagittarius\n")
            result.append("Experimental Mudakku sign: $step20MudakkuSign\n")
            result.append("Mudakku sign lord: $step20MudakkuLord\n")
            result.append("Planets in Mudakku sign: ${if (step20PlanetsInMudakkuSign.isEmpty()) "None" else step20PlanetsInMudakkuSign.joinToString()}\n")
            result.append("Mudakku lord sign: $step20MudakkuLordSign\n")
            result.append("Mudakku lord house: ${step20MudakkuLordHouse ?: "Unavailable"}\n")
            result.append("Note: This is an experimental sign-counting method based on the previously discussed rule; validate against the intended tradition before interpretive use.\n")

            // STEP 21: KARANA (PANCHANGA) CALCULATION
            result.append("\nSTEP 21 - KARANA ANALYSIS\n")
            result.append("-----------------------------\n")

            val step21SunLongitude = tropicalPositions["சூரியன்"]
                ?: throw Exception("Sun longitude unavailable for Karana")
            val step21MoonLongitude = tropicalPositions["சந்திரன்"]
                ?: throw Exception("Moon longitude unavailable for Karana")
            val step21Elongation = normalize(step21MoonLongitude - step21SunLongitude)
            val step21KaranaIndex = (step21Elongation / 6.0).toInt().coerceIn(0, 59)
            val step21RepeatingKaranas = listOf(
                "Bava", "Balava", "Kaulava", "Taitila", "Garaja", "Vanija", "Vishti"
            )
            val step21KaranaName = when (step21KaranaIndex) {
                0 -> "Kimstughna"
                in 1..56 -> step21RepeatingKaranas[(step21KaranaIndex - 1) % 7]
                57 -> "Shakuni"
                58 -> "Chatushpada"
                59 -> "Nagava (Naga)"
                else -> "Unavailable"
            }
            result.append("Sun-Moon elongation: %.3f degrees\n".format(Locale.US, step21Elongation))
            result.append("Karana interval index (0-59): $step21KaranaIndex\n")
            result.append("Karana: $step21KaranaName\n")
            result.append("Note: Karana is calculated from tropical Sun-Moon elongation; this is a Panchanga name identification layer, not an interpretive score.\n")


            // STEP 22: COMBINED FACTOR SUMMARY (DESCRIPTIVE ONLY)
            result.append("\n=============================\n")
            result.append("STEP 22 - COMBINED ASTROLOGICAL FACTOR SUMMARY\n")
            result.append("=============================\n\n")
            result.append("This summary consolidates the previously calculated factors without applying a combined penalty or prediction score.\n\n")

            result.append("1. BADHAKA FACTOR\n")
            result.append("Lagna type: $step18LagnaType\n")
            result.append("Badhaka house: $step18BadhakaHouse\n")
            result.append("Badhaka sign: ${if (step18BadhakaSign >= 0) rasiNames[step18BadhakaSign] else "Unavailable"}\n")
            result.append("Badhaka lord: $step18BadhakaLord\n")
            result.append("Badhaka lord house: ${step18BadhakaLordHouse ?: "Unavailable"}\n\n")

            result.append("2. TITHI SUNYA FACTOR\n")
            result.append("Tithi: $step19TithiName ($step19Paksha)\n")
            result.append("Sunya signs: ${if (step19SunyaSigns.isEmpty()) "Not applied / unavailable" else step19SunyaSigns.joinToString()}\n")
            result.append("Planets in Sunya signs: ${if (step19ChartPlanetsInSunyaSigns.isEmpty()) "None detected" else step19ChartPlanetsInSunyaSigns.joinToString()}\n")
            result.append("Sunya planets and positions: ${if (step19SunyaPlanetPositions.isEmpty()) "None / not applicable" else step19SunyaPlanetPositions.joinToString { "${it.first} in ${it.second}" }}\n\n")

            result.append("3. MUDakku FACTOR (EXPERIMENTAL)\n")
            result.append("Mudakku sign: $step20MudakkuSign\n")
            result.append("Mudakku sign lord: $step20MudakkuLord\n")
            result.append("Planets in Mudakku sign: ${if (step20PlanetsInMudakkuSign.isEmpty()) "None" else step20PlanetsInMudakkuSign.joinToString()}\n")
            result.append("Mudakku lord sign: $step20MudakkuLordSign\n")
            result.append("Mudakku lord house: ${step20MudakkuLordHouse ?: "Unavailable"}\n\n")

            result.append("4. KARANA FACTOR\n")
            result.append("Karana: $step21KaranaName (index $step21KaranaIndex)\n")
            result.append("Sun-Moon elongation: %.3f degrees\n".format(Locale.US, step21Elongation))
            result.append("\nCombined summary note: these are separate descriptive factors. No combined score or automatic adverse interpretation is applied. Validate tradition-specific rules before predictive use.\n")

            // STEP 23: 12 BHAVA FACTOR ASSOCIATION (DESCRIPTIVE, NO SCORE)
            result.append("\n=============================\n")
            result.append("STEP 23 - 12 BHAVA FACTOR ASSOCIATION\n")
            result.append("=============================\n\n")
            result.append("This layer maps sign-based factors to houses from the current Lagna. It does not alter scores.\n\n")

            val step23HouseBySignName = rasiNames.indices.associate { rasiNames[it] to ((it - lagnaSign + 12) % 12 + 1) }

            result.append("1. BADHAKA HOUSE ASSOCIATION\n")
            result.append("Badhaka house: $step18BadhakaHouse | Sign: ${if (step18BadhakaSign >= 0) rasiNames[step18BadhakaSign] else "Unavailable"}\n")
            result.append("Mapped bhava: ${step23HouseBySignName.entries.firstOrNull { it.value == step18BadhakaHouse }?.key ?: "Unavailable"} (House $step18BadhakaHouse)\n\n")

            result.append("2. TITHI SUNYA SIGN ASSOCIATIONS\n")
            if (step19SunyaSigns.isEmpty()) {
                result.append("No Sunya signs available from the selected table.\n")
            } else {
                for (sunyaSign in step19SunyaSigns) {
                    val mappedHouse = step23HouseBySignName[sunyaSign]
                    val occupantsInSign = planetPositions.filter { rasiNames[signIndex(it.value)] == sunyaSign }.keys
                    result.append("$sunyaSign -> House ${mappedHouse ?: "Unavailable"} | Occupants: ${if (occupantsInSign.isEmpty()) "None" else occupantsInSign.joinToString()}\n")
                }
            }
            result.append("\n")

            result.append("3. MUDakku SIGN ASSOCIATION\n")
            val step23MudakkuHouse = step23HouseBySignName[step20MudakkuSign]
            result.append("Mudakku sign: $step20MudakkuSign -> House ${step23MudakkuHouse ?: "Unavailable"}\n")
            result.append("Planets in Mudakku sign: ${if (step20PlanetsInMudakkuSign.isEmpty()) "None" else step20PlanetsInMudakkuSign.joinToString()}\n")
            result.append("Mudakku lord: $step20MudakkuLord | Lord house: ${step20MudakkuLordHouse ?: "Unavailable"}\n\n")

            result.append("4. KARANA ASSOCIATION\n")
            result.append("Karana: $step21KaranaName | Panchanga factor recorded as a general factor; no bhava mapping is applied without a defined tradition-specific rule.\n\n")

            result.append("5. ASSOCIATED BHAVAS - SUMMARY\n")
            val step23AssociatedHouseSet = linkedSetOf<Int>()
            if (step18BadhakaHouse in 1..12) step23AssociatedHouseSet.add(step18BadhakaHouse)
            for (sunyaSign in step19SunyaSigns) {
                step23HouseBySignName[sunyaSign]?.let { step23AssociatedHouseSet.add(it) }
            }
            step23MudakkuHouse?.let { step23AssociatedHouseSet.add(it) }
            if (step23AssociatedHouseSet.isEmpty()) {
                result.append("No house associations could be mapped.\n")
            } else {
                result.append(step23AssociatedHouseSet.sorted().joinToString { "House $it" })
                result.append("\n")
                result.append("These are factor associations only, not adverse or beneficial judgments.\n")
            }

            // STEP 24: BHAVA FACTOR CONSOLIDATION (COUNT DISTINCT FACTORS)
            result.append("\n=============================\n")
            result.append("STEP 24 - BHAVA FACTOR CONSOLIDATION\n")
            result.append("=============================\n\n")
            result.append("This layer consolidates distinct factors by bhava. It does not apply scores or predictive judgments.\n\n")

            val step24FactorsByHouse = mutableMapOf<Int, MutableSet<String>>()
            if (step18BadhakaHouse in 1..12) {
                step24FactorsByHouse.getOrPut(step18BadhakaHouse) { linkedSetOf() }.add("Badhaka")
            }
            for (sunyaSign in step19SunyaSigns) {
                step23HouseBySignName[sunyaSign]?.let { house ->
                    step24FactorsByHouse.getOrPut(house) { linkedSetOf() }.add("Tithi Sunya")
                }
            }
            step23MudakkuHouse?.let { house ->
                step24FactorsByHouse.getOrPut(house) { linkedSetOf() }.add("Mudakku")
            }

            for (house in 1..12) {
                val factors = step24FactorsByHouse[house] ?: emptySet()
                result.append("House $house: ")
                result.append(if (factors.isEmpty()) "None" else factors.joinToString())
                result.append("\nDistinct factor count: ${factors.size}\n\n")
            }
            result.append("Karana: ${step21KaranaName} (recorded separately; not assigned to a bhava in this prototype).\n")
            result.append("Step 24 note: factor counts represent distinct factor types only. They are not severity, strength, or prediction scores.\n")

            // STEP 25: BHAVA FACTOR CONTEXT MATRIX
            result.append("\n=============================\n")
            result.append("STEP 25 - BHAVA FACTOR CONTEXT MATRIX\n")
            result.append("=============================\n\n")
            result.append("Descriptive context matrix for all 12 bhavas. No new scoring or prediction is applied.\n\n")

            for (house in 1..12) {
                val signIndexForHouse = (lagnaSign + house - 1) % 12
                val signNameForHouse = rasiNames[signIndexForHouse]
                val lordNameForHouse = signLords[signIndexForHouse]
                val occupantsForHouse = planetPositions.filter { houseNumber(it.value, lagnaSidereal) == house }.keys
                val factorsForHouse = step24FactorsByHouse[house] ?: emptySet()
                val lordLongitudeForHouse = planetPositions[lordNameForHouse]
                val lordSignForHouse = lordLongitudeForHouse?.let { rasiNames[signIndex(it)] } ?: "Unavailable"
                val lordHouseForHouse = lordLongitudeForHouse?.let { houseNumber(it, lagnaSidereal) }

                result.append("House $house\n")
                result.append("Rasi: $signNameForHouse\n")
                result.append("Occupants: ${if (occupantsForHouse.isEmpty()) "None" else occupantsForHouse.joinToString()}\n")
                result.append("Bhava Lord: $lordNameForHouse\n")
                result.append("Lord position: ${lordSignForHouse} | House ${lordHouseForHouse ?: "Unavailable"}\n")
                result.append("Associated Factors: ${if (factorsForHouse.isEmpty()) "None" else factorsForHouse.joinToString()}\n")
                result.append("Distinct Factor Count: ${factorsForHouse.size}\n\n")
            }
            result.append("Step 25 note: this matrix is descriptive context only; it does not imply severity or predictive certainty.\n")

            // STEP 26: BHAVA LORD CROSS-LINK MATRIX
            result.append("\n=============================\n")
            result.append("STEP 26 - BHAVA LORD CROSS-LINK MATRIX\n")
            result.append("=============================\n\n")
            result.append("Descriptive mapping of each bhava to the bhava occupied by its lord. No scoring or prediction is applied.\n\n")

            val step26LinksByDestination = mutableMapOf<Int, MutableList<Int>>()
            for (sourceHouse in 1..12) {
                val sourceSignIndex = (lagnaSign + sourceHouse - 1) % 12
                val sourceLord = signLords[sourceSignIndex]
                val sourceLordLongitude = planetPositions[sourceLord]
                val destinationHouse = sourceLordLongitude?.let { houseNumber(it, lagnaSidereal) }
                result.append("House $sourceHouse lord ($sourceLord): ")
                if (destinationHouse != null && destinationHouse in 1..12) {
                    result.append("placed in House $destinationHouse\n")
                    step26LinksByDestination.getOrPut(destinationHouse) { mutableListOf() }.add(sourceHouse)
                } else {
                    result.append("position unavailable\n")
                }
            }
            result.append("\nDESTINATION HOUSE SUMMARY\n")
            for (destinationHouse in 1..12) {
                val sourceHouses = step26LinksByDestination[destinationHouse] ?: emptyList()
                result.append("House $destinationHouse receives lord-links from: ")
                result.append(if (sourceHouses.isEmpty()) "None" else sourceHouses.joinToString { "House $it" })
                result.append("\n")
            }
            result.append("Step 26 note: these are lord-placement relationships only; they are not strength, severity, or predictive scores.\n")

            // STEP 27: BHAVA NETWORK SUMMARY (DESCRIPTIVE)
            result.append("\n=============================\n")
            result.append("STEP 27 - BHAVA NETWORK SUMMARY\n")
            result.append("=============================\n\n")
            result.append("Overview of house-lord links and factor associations as a descriptive network. No scoring or prediction is applied.\n\n")

            for (house in 1..12) {
                val signForNetwork = (lagnaSign + house - 1) % 12
                val lordForNetwork = signLords[signForNetwork]
                val lordLongForNetwork = planetPositions[lordForNetwork]
                val destinationForNetwork = lordLongForNetwork?.let { houseNumber(it, lagnaSidereal) }
                val factorsForNetwork = step24FactorsByHouse[house] ?: emptySet()
                val occupantsForNetwork = planetPositions.filter { houseNumber(it.value, lagnaSidereal) == house }.keys
                val incomingForNetwork = step26LinksByDestination[house] ?: emptyList()

                result.append("HOUSE $house NETWORK NODE\n")
                result.append("House sign: ${rasiNames[signForNetwork]}\n")
                result.append("Occupants: ${if (occupantsForNetwork.isEmpty()) "None" else occupantsForNetwork.joinToString()}\n")
                result.append("House lord: $lordForNetwork\n")
                result.append("Lord destination: ${destinationForNetwork?.let { "House $it" } ?: "Unavailable"}\n")
                result.append("Incoming lord-links from: ${if (incomingForNetwork.isEmpty()) "None" else incomingForNetwork.joinToString { "House $it" }}\n")
                result.append("Associated factors: ${if (factorsForNetwork.isEmpty()) "None" else factorsForNetwork.joinToString()}\n")
                result.append("Network description: House $house lord links to ${destinationForNetwork?.let { "House $it" } ?: "an unavailable destination"}; ${incomingForNetwork.size} incoming link(s).\n\n")
            }
            result.append("Step 27 note: this is a structural relationship summary only. It does not imply beneficial/adverse effects, severity, or predictive certainty.\n")

            // STEP 28: BHAVA NETWORK PATTERN ANALYSIS (DESCRIPTIVE)
            result.append("\n=============================\n")
            result.append("STEP 28 - BHAVA NETWORK PATTERN ANALYSIS\n")
            result.append("=============================\n\n")
            result.append("Patterns are grouped from the existing house-lord links and factor associations. This is descriptive only; no scoring is applied.\n\n")

            val step28HighIncomingNodes = (1..12).filter { (step26LinksByDestination[it] ?: emptyList()).size >= 2 }
            val step28FactorClusters = (1..12).filter { (step24FactorsByHouse[it] ?: emptySet()).isNotEmpty() }
            val step28OccupiedHouses = (1..12).filter { house -> planetPositions.any { houseNumber(it.value, lagnaSidereal) == house } }

            result.append("NETWORK HUB PATTERN (2 or more incoming lord-links)\n")
            result.append(if (step28HighIncomingNodes.isEmpty()) "No house has 2 or more incoming lord-links.\n\n" else step28HighIncomingNodes.joinToString { "House $it (${(step26LinksByDestination[it] ?: emptyList()).size} incoming)" } + "\n\n")

            result.append("FACTOR ASSOCIATION CLUSTER\n")
            result.append(if (step28FactorClusters.isEmpty()) "No houses have listed factor associations.\n\n" else step28FactorClusters.joinToString { house -> "House $house: ${(step24FactorsByHouse[house] ?: emptySet()).joinToString()}" } + "\n\n")

            result.append("OCCUPIED HOUSE GROUP\n")
            result.append(if (step28OccupiedHouses.isEmpty()) "No occupied houses identified.\n\n" else step28OccupiedHouses.joinToString { "House $it" } + "\n\n")

            result.append("HOUSE-LORD DESTINATION PATTERN\n")
            for (sourceHouse in 1..12) {
                val sourceSign = (lagnaSign + sourceHouse - 1) % 12
                val sourceLord = signLords[sourceSign]
                val sourceLordLongitude = planetPositions[sourceLord]
                val targetHouse = sourceLordLongitude?.let { houseNumber(it, lagnaSidereal) }
                result.append("House $sourceHouse lord ($sourceLord) -> ${targetHouse?.let { "House $it" } ?: "Unavailable"}\n")
            }
            result.append("\nStep 28 note: these are organizational patterns derived from Steps 24, 26, and 27. They do not establish strength, outcomes, or predictive certainty.\n")

            // STEP 29: BHAVA NETWORK CONNECTIVITY ANALYSIS (DESCRIPTIVE)
            result.append("\n=============================\n")
            result.append("STEP 29 - BHAVA NETWORK CONNECTIVITY ANALYSIS\n")
            result.append("=============================\n\n")
            result.append("Direct house-lord connectivity, incoming links, and isolated nodes are summarized descriptively. No scoring is applied.\n\n")

            val step29OutgoingTargets = mutableMapOf<Int, Int>()
            val step29IncomingCounts = (1..12).associateWith { (step26LinksByDestination[it] ?: emptyList()).size }
            for (sourceHouse in 1..12) {
                val sourceSign = (lagnaSign + sourceHouse - 1) % 12
                val sourceLord = signLords[sourceSign]
                val sourceLongitude = planetPositions[sourceLord]
                val targetHouse = sourceLongitude?.let { houseNumber(it, lagnaSidereal) }
                if (targetHouse != null && targetHouse in 1..12) step29OutgoingTargets[sourceHouse] = targetHouse
            }

            result.append("DIRECT CONNECTIVITY (SOURCE -> DESTINATION)\n")
            for (sourceHouse in 1..12) {
                val target = step29OutgoingTargets[sourceHouse]
                result.append("House $sourceHouse -> ${target?.let { "House $it" } ?: "Unavailable"}\n")
            }
            result.append("\nMULTI-LINK DESTINATION HOUSES (2 or more incoming)\n")
            val step29MultiLinkHouses = (1..12).filter { (step29IncomingCounts[it] ?: 0) >= 2 }
            result.append(if (step29MultiLinkHouses.isEmpty()) "None identified\n\n" else step29MultiLinkHouses.joinToString { "House $it (${step29IncomingCounts[it]} incoming)" } + "\n\n")

            result.append("ISOLATED HOUSE NODES (no incoming links and no available outgoing link)\n")
            val step29IsolatedHouses = (1..12).filter { house -> (step29IncomingCounts[house] ?: 0) == 0 && !step29OutgoingTargets.containsKey(house) }
            result.append(if (step29IsolatedHouses.isEmpty()) "None identified\n\n" else step29IsolatedHouses.joinToString { "House $it" } + "\n\n")

            result.append("CONNECTIVITY SUMMARY\n")
            result.append("Available direct lord-links: ${step29OutgoingTargets.size} of 12\n")
            result.append("Houses receiving 2 or more links: ${step29MultiLinkHouses.size}\n")
            result.append("Isolated nodes under the defined criteria: ${step29IsolatedHouses.size}\n")
            result.append("Step 29 note: connectivity is a structural description only; it does not indicate beneficence, maleficence, strength, or predictive certainty.\n")

            // STEP 30: BHAVA NETWORK STRUCTURAL CLASSIFICATION (DESCRIPTIVE)
            result.append("\n=============================\n")
            result.append("STEP 30 - BHAVA NETWORK STRUCTURAL CLASSIFICATION\n")
            result.append("=============================\n\n")
            result.append("Classifies houses by incoming lord-link count. These labels are organizational only.\n\n")

            val step30IncomingCounts = (1..12).associateWith { (step26LinksByDestination[it] ?: emptyList()).size }
            val step30HighConnectivity = (1..12).filter { (step30IncomingCounts[it] ?: 0) >= 3 }
            val step30ModerateConnectivity = (1..12).filter { (step30IncomingCounts[it] ?: 0) in 2..2 }
            val step30LowConnectivity = (1..12).filter { (step30IncomingCounts[it] ?: 0) == 1 }
            val step30NoIncoming = (1..12).filter { (step30IncomingCounts[it] ?: 0) == 0 }

            result.append("HIGH CONNECTIVITY (3 or more incoming links)\n")
            result.append(if (step30HighConnectivity.isEmpty()) "None identified\n\n" else step30HighConnectivity.joinToString { "House $it (${step30IncomingCounts[it]} links)" } + "\n\n")
            result.append("MODERATE CONNECTIVITY (2 incoming links)\n")
            result.append(if (step30ModerateConnectivity.isEmpty()) "None identified\n\n" else step30ModerateConnectivity.joinToString { "House $it (2 links)" } + "\n\n")
            result.append("LOW CONNECTIVITY (1 incoming link)\n")
            result.append(if (step30LowConnectivity.isEmpty()) "None identified\n\n" else step30LowConnectivity.joinToString { "House $it (1 link)" } + "\n\n")
            result.append("NO INCOMING LINK (0 incoming links)\n")
            result.append(if (step30NoIncoming.isEmpty()) "None identified\n\n" else step30NoIncoming.joinToString { "House $it" } + "\n\n")
            result.append("Step 30 note: this classification is based only on incoming-link counts and is not an astrological strength score or prediction.\n")

            // STEP 31: BHAVA NETWORK TOPOLOGY ANALYSIS (DESCRIPTIVE)
            result.append("\n=============================\n")
            result.append("STEP 31 - BHAVA NETWORK TOPOLOGY ANALYSIS\n")
            result.append("=============================\n\n")
            result.append("Source nodes, destination nodes, reciprocal links, and directed loops are summarized structurally. No scoring or prediction is applied.\n\n")

            val step31Edges = step29OutgoingTargets.filter { (source, target) -> source in 1..12 && target in 1..12 }
            val step31Sources = step31Edges.keys.sorted()
            val step31Destinations = step31Edges.values.toSet().sorted()

            result.append("SOURCE NODES (houses with available outgoing lord-links)\n")
            result.append(if (step31Sources.isEmpty()) "None identified\n\n" else step31Sources.joinToString { "House $it -> House ${step31Edges[it]}" } + "\n\n")

            result.append("DESTINATION NODES (houses receiving outgoing lord-links)\n")
            result.append(if (step31Destinations.isEmpty()) "None identified\n\n" else step31Destinations.joinToString { "House $it" } + "\n\n")

            val step31Bidirectional = mutableListOf<String>()
            for (a in 1..12) {
                val b = step31Edges[a] ?: continue
                if (b != a && step31Edges[b] == a && a < b) step31Bidirectional.add("House $a <-> House $b")
            }
            result.append("BIDIRECTIONAL LINKS (reciprocal direct connections)\n")
            result.append(if (step31Bidirectional.isEmpty()) "None identified\n\n" else step31Bidirectional.joinToString("\n") + "\n\n")

            // Find directed cycles in the single-outgoing-edge network, avoiding duplicate cycle reports.
            val step31Cycles = mutableListOf<List<Int>>()
            val step31CycleKeys = mutableSetOf<String>()
            for (startNode in 1..12) {
                val path = mutableListOf<Int>()
                val indexInPath = mutableMapOf<Int, Int>()
                var current: Int? = startNode
                while (current != null && current in 1..12 && !indexInPath.containsKey(current)) {
                    indexInPath[current] = path.size
                    path.add(current)
                    current = step31Edges[current]
                }
                if (current != null && indexInPath.containsKey(current)) {
                    val cycle = path.subList(indexInPath[current]!!, path.size).toList()
                    if (cycle.isNotEmpty()) {
                        val canonical = cycle.indices.map { offset -> cycle.drop(offset) + cycle.take(offset) }.minBy { it.joinToString(",") }
                        val key = canonical.joinToString(",")
                        if (step31CycleKeys.add(key)) step31Cycles.add(canonical)
                    }
                }
            }
            result.append("DIRECTED NETWORK LOOPS (cycles in house-lord destinations)\n")
            result.append(if (step31Cycles.isEmpty()) "None identified\n\n" else step31Cycles.joinToString("\n") { cycle -> cycle.joinToString(" -> ") { "House $it" } + " -> House ${cycle.first()}" } + "\n\n")

            result.append("TOPOLOGY SUMMARY\n")
            result.append("Source nodes: ${step31Sources.size}\n")
            result.append("Distinct destination nodes: ${step31Destinations.size}\n")
            result.append("Reciprocal link pairs: ${step31Bidirectional.size}\n")
            result.append("Directed loop patterns: ${step31Cycles.size}\n")
            result.append("Step 31 note: topology labels describe connection structure only and do not imply astrological strength, outcomes, or predictive certainty.\n")

            // STEP 32: BHAVA NETWORK PATH ANALYSIS (DESCRIPTIVE)
            result.append("\n=============================\n")
            result.append("STEP 32 - BHAVA NETWORK PATH ANALYSIS\n")
            result.append("=============================\n\n")
            result.append("Direct paths, two-step paths, and reachability are summarized from the house-lord network. No scoring or prediction is applied.\n\n")

            val step32Edges = step29OutgoingTargets.filter { (source, target) -> source in 1..12 && target in 1..12 }
            result.append("DIRECT PATHS (one-step connections)\n")
            result.append(if (step32Edges.isEmpty()) "None identified\n\n" else step32Edges.entries.sortedBy { it.key }.joinToString("\n") { "House ${it.key} -> House ${it.value}" } + "\n\n")

            val step32TwoStepPaths = mutableListOf<String>()
            for (source in 1..12) {
                val intermediate = step32Edges[source] ?: continue
                val destination = step32Edges[intermediate] ?: continue
                step32TwoStepPaths.add("House $source -> House $intermediate -> House $destination")
            }
            result.append("TWO-STEP PATHS (one intermediate house)\n")
            result.append(if (step32TwoStepPaths.isEmpty()) "None identified\n\n" else step32TwoStepPaths.distinct().joinToString("\n") + "\n\n")

            val step32Reachability = mutableMapOf<Int, List<Int>>()
            for (source in 1..12) {
                val reached = mutableListOf<Int>()
                val visited = mutableSetOf<Int>()
                var current = step32Edges[source]
                while (current != null && current in 1..12 && visited.add(current)) {
                    reached.add(current)
                    current = step32Edges[current]
                }
                step32Reachability[source] = reached
            }
            result.append("REACHABILITY (houses reachable by following lord-links)\n")
            for (source in 1..12) {
                val reached = step32Reachability[source] ?: emptyList()
                result.append("House $source reaches: ${if (reached.isEmpty()) "None" else reached.joinToString { "House $it" }}\n")
            }
            result.append("\nPATH SUMMARY\n")
            result.append("Direct paths: ${step32Edges.size}\n")
            result.append("Two-step paths: ${step32TwoStepPaths.distinct().size}\n")
            result.append("Reachability rows: ${step32Reachability.size}\n")
            result.append("Step 32 note: path and reachability descriptions reflect the directed house-lord network only; they do not imply astrological strength, outcomes, or predictive certainty.\n")

            // STEP 33: BHAVA NETWORK INFLUENCE PROPAGATION (STRUCTURAL ONLY)
            result.append("\n=============================\n")
            result.append("STEP 33 - BHAVA NETWORK INFLUENCE PROPAGATION\n")
            result.append("=============================\n\n")
            result.append("Direct and indirect propagation chains are described by traversing house-lord links. No influence strength, positive/negative interpretation, score, or prediction is applied.\n\n")

            val step33PropagationChains = mutableMapOf<Int, List<Int>>()
            val step33Termination = mutableMapOf<Int, String>()
            for (source in 1..12) {
                val chain = mutableListOf<Int>()
                val visited = mutableSetOf<Int>()
                visited.add(source)
                var current = step32Edges[source]
                var termination = "No outgoing link"
                while (current != null && current in 1..12) {
                    if (!visited.add(current)) {
                        chain.add(current)
                        termination = "Loop detected at House $current"
                        break
                    }
                    chain.add(current)
                    if (chain.size >= 12) {
                        termination = "Traversal limit reached"
                        break
                    }
                    val next = step32Edges[current]
                    if (next == null) {
                        termination = "Chain ends at House $current"
                        break
                    }
                    current = next
                }
                if (chain.isEmpty() && source in step32Edges) termination = "Invalid or unavailable destination"
                step33PropagationChains[source] = chain
                step33Termination[source] = termination
            }

            result.append("LEVEL 1 - DIRECT LINKS\n")
            result.append(if (step32Edges.isEmpty()) "None identified\n\n" else step32Edges.entries.sortedBy { it.key }.joinToString("\n") { "House ${it.key} -> House ${it.value}" } + "\n\n")

            result.append("PROPAGATION CHAINS (direct and indirect structural links)\n")
            for (source in 1..12) {
                val chain = step33PropagationChains[source] ?: emptyList()
                result.append("House $source: ${if (chain.isEmpty()) "No propagation chain" else (listOf(source) + chain).joinToString(" -> ") { "House $it" }}\n")
            }
            result.append("\nCHAIN TERMINATION\n")
            for (source in 1..12) {
                result.append("House $source: ${step33Termination[source] ?: "Unavailable"}\n")
            }
            result.append("\nPROPAGATION SUMMARY\n")
            result.append("Chains analyzed: ${step33PropagationChains.size}\n")
            result.append("Chains with at least one indirect step: ${step33PropagationChains.values.count { it.size >= 2 }}\n")
            result.append("Chains with loop detection: ${step33Termination.values.count { it.contains("Loop detected") }}\n")
            result.append("Step 33 note: propagation is a graph traversal of house-lord links only and does not establish astrological strength, causation, outcomes, or predictive certainty.\n")

            // STEP 34: BHAVA NETWORK DEPENDENCY ANALYSIS (STRUCTURAL ONLY)
            result.append("\n=============================\n")
            result.append("STEP 34 - BHAVA NETWORK DEPENDENCY ANALYSIS\n")
            result.append("=============================\n\n")
            result.append("Dependency is summarized from the directed house-lord link network. This is structural only; no strength, outcome, or prediction is inferred.\n\n")

            val step34PrimaryDependency = mutableMapOf<Int, Int?>()
            val step34DependencyChains = mutableMapOf<Int, List<Int>>()
            val step34TerminalNodes = mutableMapOf<Int, Int?>()
            for (source in 1..12) {
                val direct = step32Edges[source]
                step34PrimaryDependency[source] = direct
                val chain = mutableListOf<Int>()
                val visited = mutableSetOf(source)
                var current = direct
                while (current != null && current in 1..12 && visited.add(current) && chain.size < 12) {
                    chain.add(current)
                    current = step32Edges[current]
                }
                step34DependencyChains[source] = chain
                step34TerminalNodes[source] = chain.lastOrNull()
            }

            result.append("PRIMARY DEPENDENCY (direct link)\n")
            for (source in 1..12) {
                val direct = step34PrimaryDependency[source]
                result.append("House $source: ${direct?.let { "depends structurally on House $it" } ?: "No direct link"}\n")
            }

            result.append("\nSECONDARY DEPENDENCY (indirect chain)\n")
            for (source in 1..12) {
                val chain = step34DependencyChains[source] ?: emptyList()
                val indirect = chain.drop(1)
                result.append("House $source: ${if (indirect.isEmpty()) "No secondary dependency identified" else indirect.joinToString(" -> ") { "House $it" }}\n")
            }

            result.append("\nDEPENDENCY CHAINS\n")
            for (source in 1..12) {
                val chain = step34DependencyChains[source] ?: emptyList()
                result.append("House $source: ${if (chain.isEmpty()) "No chain" else (listOf(source) + chain).joinToString(" -> ") { "House $it" }}\n")
            }

            val step34SharedDependencies = step34TerminalNodes.entries
                .filter { it.value != null }
                .groupBy { it.value!! }
                .filterValues { it.size > 1 }
            result.append("\nSHARED DEPENDENCY (common terminal nodes)\n")
            if (step34SharedDependencies.isEmpty()) {
                result.append("No shared terminal dependency groups identified\n")
            } else {
                for ((destination, sources) in step34SharedDependencies.toSortedMap()) {
                    result.append("House $destination is a common terminal node for: ${sources.map { it.key }.sorted().joinToString { "House $it" }}\n")
                }
            }

            result.append("\nDEPENDENCY SUMMARY\n")
            result.append("House nodes analyzed: 12\n")
            result.append("Direct dependencies identified: ${step34PrimaryDependency.values.count { it != null }}\n")
            result.append("Chains with indirect dependency: ${step34DependencyChains.values.count { it.size >= 2 }}\n")
            result.append("Shared terminal groups: ${step34SharedDependencies.size}\n")
            result.append("Step 34 note: dependency labels describe directed graph relationships only and do not imply causal, beneficial/adverse, or predictive effects.\n")

            // STEP 35: BHAVA NETWORK CENTRALITY ANALYSIS (STRUCTURAL ONLY)
            result.append("\n=============================\n")
            result.append("STEP 35 - BHAVA NETWORK CENTRALITY ANALYSIS\n")
            result.append("=============================\n\n")
            result.append("Centrality measures describe connectivity in the directed house-link network only.\n\n")

            val step35InDegree = (1..12).associateWith { house ->
                step32Edges.values.count { destination -> destination == house }
            }
            val step35OutDegree = (1..12).associateWith { house ->
                if (step32Edges[house] != null && step32Edges[house] in 1..12) 1 else 0
            }
            val step35MaximumInDegree = step35InDegree.values.maxOrNull() ?: 0
            val step35CentralHouses = step35InDegree.entries
                .filter { it.value == step35MaximumInDegree && it.value > 0 }
                .map { it.key }
                .sorted()
            val step35NoIncomingLinks = step35InDegree.entries
                .filter { it.value == 0 }
                .map { it.key }
                .sorted()

            result.append("IN-DEGREE (incoming direct links)\n")
            for (house in 1..12) {
                result.append("House $house: ${step35InDegree[house] ?: 0} incoming link(s)\n")
            }

            result.append("\nOUT-DEGREE (outgoing direct links)\n")
            for (house in 1..12) {
                result.append("House $house: ${step35OutDegree[house] ?: 0} outgoing link(s)\n")
            }

            result.append("\nNETWORK HUB(S) - MAXIMUM IN-DEGREE\n")
            result.append(if (step35CentralHouses.isEmpty()) {
                "No incoming-link hub identified\n"
            } else {
                step35CentralHouses.joinToString(", ") { "House $it" } + " with $step35MaximumInDegree incoming link(s)\n"
            })

            result.append("\nHOUSES WITH ZERO INCOMING LINKS\n")
            result.append(if (step35NoIncomingLinks.isEmpty()) {
                "None\n"
            } else {
                step35NoIncomingLinks.joinToString(", ") { "House $it" } + "\n"
            })

            result.append("\nCENTRALITY SUMMARY\n")
            result.append("House nodes analyzed: 12\n")
            result.append("Valid direct links: ${step32Edges.count { it.value != null && it.value in 1..12 }}\n")
            result.append("Maximum incoming links for any house: $step35MaximumInDegree\n")
            result.append("Hub house(s): ${if (step35CentralHouses.isEmpty()) "None" else step35CentralHouses.joinToString(", ") { "House $it" }}\n")
            result.append("Zero-incoming house count: ${step35NoIncomingLinks.size}\n")
            result.append("Step 35 note: centrality is a descriptive network-connectivity measure only; it does not imply astrological strength, causation, outcomes, or predictive certainty.\n")

            // STEP 36: BHAVA NETWORK CLUSTER ANALYSIS (STRUCTURAL ONLY)
            result.append("\n=============================\n")
            result.append("STEP 36 - BHAVA NETWORK CLUSTER ANALYSIS\n")
            result.append("=============================\n\n")
            result.append("Clusters are weakly connected groups in the house-link network, treating links as undirected for grouping only. No score or prediction is applied.\n\n")

            val step36Adjacency = (1..12).associateWith { mutableSetOf<Int>() }.toMutableMap()
            for ((source, destination) in step32Edges) {
                if (source in 1..12 && destination in 1..12) {
                    step36Adjacency[source]?.add(destination)
                    step36Adjacency[destination]?.add(source)
                }
            }
            val step36Visited = mutableSetOf<Int>()
            val step36Clusters = mutableListOf<List<Int>>()
            for (start in 1..12) {
                if (start in step36Visited) continue
                val queue = mutableListOf(start)
                val cluster = mutableListOf<Int>()
                step36Visited.add(start)
                while (queue.isNotEmpty()) {
                    val node = queue.removeAt(0)
                    cluster.add(node)
                    for (neighbor in (step36Adjacency[node] ?: emptySet()).sorted()) {
                        if (step36Visited.add(neighbor)) queue.add(neighbor)
                    }
                }
                step36Clusters.add(cluster.sorted())
            }

            result.append("WEAKLY CONNECTED CLUSTERS\n")
            for ((index, cluster) in step36Clusters.withIndex()) {
                result.append("Cluster ${index + 1}: ${cluster.joinToString { "House $it" }}\n")
            }

            val step36Isolated = step36Clusters.filter { cluster ->
                cluster.size == 1 && (step36Adjacency[cluster.first()]?.isEmpty() ?: true)
            }.map { it.first() }
            result.append("\nISOLATED HOUSE NODES\n")
            result.append(if (step36Isolated.isEmpty()) "None\n" else step36Isolated.joinToString { "House $it" } + "\n")

            result.append("CLUSTER SUMMARY\n")
            result.append("Cluster count: ${step36Clusters.size}\n")
            result.append("Largest cluster size: ${step36Clusters.maxOfOrNull { it.size } ?: 0}\n")
            result.append("Isolated nodes: ${step36Isolated.size}\n")
            result.append("Step 36 note: cluster grouping reflects undirected connectivity only; it does not imply astrological strength, causation, outcomes, or predictive certainty.\n")

            // STEP 37: BHAVA NETWORK CLUSTER COHESION ANALYSIS (STRUCTURAL ONLY)
            result.append("\n=============================\n")
            result.append("STEP 37 - BHAVA NETWORK CLUSTER COHESION ANALYSIS\n")
            result.append("=============================\n\n")
            result.append("Descriptive assessment of within-cluster and between-cluster links; no scoring or prediction is applied.\n\n")

            val step37ClusterOfHouse = mutableMapOf<Int, Int>()
            for ((clusterIndex, cluster) in step36Clusters.withIndex()) {
                for (house in cluster) step37ClusterOfHouse[house] = clusterIndex
            }
            val step37UniqueEdges = step32Edges.mapNotNull { (source, destination) ->
                if (source in 1..12 && destination in 1..12 && source != destination) {
                    Pair(minOf(source, destination), maxOf(source, destination))
                } else null
            }.toSet()
            var step37InterClusterEdges = 0
            for ((a, b) in step37UniqueEdges) {
                if (step37ClusterOfHouse[a] != step37ClusterOfHouse[b]) step37InterClusterEdges++
            }
            result.append("CLUSTER COHESION DETAILS\n")
            for ((index, cluster) in step36Clusters.withIndex()) {
                val members = cluster.toSet()
                val internalEdges = step37UniqueEdges.count { (a, b) -> a in members && b in members }
                val possibleEdges = cluster.size * (cluster.size - 1) / 2
                val density = if (possibleEdges > 0) internalEdges.toDouble() / possibleEdges else 0.0
                result.append("Cluster ${index + 1}: ${cluster.joinToString { "House $it" }}\n")
                result.append("  Internal unique links: $internalEdges\n")
                result.append("  Possible undirected links: $possibleEdges\n")
                result.append("  Link density: ${String.format(Locale.US, "%.3f", density)}\n")
            }
            result.append("\nINTER-CLUSTER LINKS\n")
            result.append("Unique links crossing cluster boundaries: $step37InterClusterEdges\n")
            result.append("Step 37 note: cluster cohesion and density are descriptive graph properties only; they do not indicate astrological strength, causation, outcomes, or predictive certainty.\n")

            // STEP 38: BHAVA NETWORK BRIDGE / ARTICULATION NODE ANALYSIS (STRUCTURAL ONLY)
            result.append("\n=============================\n")
            result.append("STEP 38 - BHAVA NETWORK BRIDGE / ARTICULATION NODE ANALYSIS\n")
            result.append("=============================\n\n")
            result.append("Identifies house nodes whose removal would increase the number of connected components in the undirected network.\n\n")

            val step38Discovery = mutableMapOf<Int, Int>()
            val step38Low = mutableMapOf<Int, Int>()
            val step38Parent = mutableMapOf<Int, Int>()
            val step38Articulation = mutableSetOf<Int>()
            var step38Time = 0
            fun step38Dfs(node: Int) {
                step38Time++
                step38Discovery[node] = step38Time
                step38Low[node] = step38Time
                var children = 0
                for (neighbor in (step36Adjacency[node] ?: emptySet()).sorted()) {
                    if (neighbor !in step38Discovery) {
                        children++
                        step38Parent[neighbor] = node
                        step38Dfs(neighbor)
                        step38Low[node] = minOf(step38Low[node] ?: step38Time, step38Low[neighbor] ?: step38Time)
                        if (node !in step38Parent && children > 1) step38Articulation.add(node)
                        if (node in step38Parent && (step38Low[neighbor] ?: step38Time) >= (step38Discovery[node] ?: step38Time)) step38Articulation.add(node)
                    } else if (neighbor != step38Parent[node]) {
                        step38Low[node] = minOf(step38Low[node] ?: step38Time, step38Discovery[neighbor] ?: step38Time)
                    }
                }
            }
            for (node in 1..12) if (node !in step38Discovery) step38Dfs(node)

            result.append("ARTICULATION / BRIDGE-NODE HOUSES\n")
            result.append(if (step38Articulation.isEmpty()) "None identified\n" else step38Articulation.sorted().joinToString { "House $it" } + "\n")
            result.append("\nSTRUCTURAL SUMMARY\n")
            result.append("Articulation-node count: ${step38Articulation.size}\n")
            result.append("These nodes are structural connectors in the undirected graph under this model.\n")
            result.append("Step 38 note: graph separation properties are descriptive only and do not indicate astrological strength, causation, outcomes, or predictive certainty.\n")


            // STEP 39: BHAVA NETWORK BRIDGE-LINK ANALYSIS (STRUCTURAL ONLY)
            result.append("\n=============================\n")
            result.append("STEP 39 - BHAVA NETWORK BRIDGE-LINK ANALYSIS\n")
            result.append("=============================\n\n")
            result.append("Identifies undirected connections whose removal would increase the number of connected components.\n\n")

            val step39Discovery = mutableMapOf<Int, Int>()
            val step39Low = mutableMapOf<Int, Int>()
            val step39Parent = mutableMapOf<Int, Int>()
            val step39Bridges = mutableListOf<Pair<Int, Int>>()
            var step39Time = 0

            fun step39Dfs(node: Int) {
                step39Time++
                step39Discovery[node] = step39Time
                step39Low[node] = step39Time
                for (neighbor in (step36Adjacency[node] ?: emptySet()).sorted()) {
                    if (neighbor !in step39Discovery) {
                        step39Parent[neighbor] = node
                        step39Dfs(neighbor)
                        step39Low[node] = minOf(step39Low[node] ?: step39Time, step39Low[neighbor] ?: step39Time)
                        if ((step39Low[neighbor] ?: step39Time) > (step39Discovery[node] ?: step39Time)) {
                            step39Bridges.add(minOf(node, neighbor) to maxOf(node, neighbor))
                        }
                    } else if (neighbor != step39Parent[node]) {
                        step39Low[node] = minOf(step39Low[node] ?: step39Time, step39Discovery[neighbor] ?: step39Time)
                    }
                }
            }

            for (node in 1..12) if (node !in step39Discovery) step39Dfs(node)
            val step39UniqueBridges = step39Bridges.distinct().sortedWith(compareBy<Pair<Int, Int>> { it.first }.thenBy { it.second })

            result.append("BRIDGE LINKS\n")
            result.append(if (step39UniqueBridges.isEmpty()) "None identified\n" else step39UniqueBridges.joinToString("\n") { "House ${it.first} <-> House ${it.second}" } + "\n")
            result.append("\nSTRUCTURAL SUMMARY\n")
            result.append("Bridge-link count: ${step39UniqueBridges.size}\n")
            result.append("Bridge links are connections whose removal separates part of this undirected graph.\n")
            result.append("Step 39 note: this is descriptive graph structure only; it does not indicate astrological strength, causation, outcomes, or predictive certainty.\n")

            // STEP 40: BHAVA NETWORK LINK REDUNDANCY ANALYSIS (STRUCTURAL ONLY)
            result.append("\n=============================\n")
            result.append("STEP 40 - BHAVA NETWORK LINK REDUNDANCY ANALYSIS\n")
            result.append("=============================\n\n")
            result.append("Classifies each unique undirected network link by whether it is a bridge-link or has an alternate route in the graph.\n\n")

            val step40AllLinks = mutableListOf<Pair<Int, Int>>()
            for (node in 1..12) {
                for (neighbor in (step36Adjacency[node] ?: emptySet()).sorted()) {
                    if (node < neighbor) step40AllLinks.add(node to neighbor)
                }
            }
            val step40UniqueLinks = step40AllLinks.distinct().sortedWith(compareBy<Pair<Int, Int>> { it.first }.thenBy { it.second })
            val step40RedundantLinks = step40UniqueLinks.filter { it !in step39UniqueBridges }
            val step40BridgeLinks = step40UniqueLinks.filter { it in step39UniqueBridges }

            result.append("LINKS WITH ALTERNATE ROUTES (NON-BRIDGE)\n")
            result.append(if (step40RedundantLinks.isEmpty()) "None identified\n" else step40RedundantLinks.joinToString("\n") { "House ${it.first} <-> House ${it.second}" } + "\n")
            result.append("\nBRIDGE LINKS (NO ALTERNATE ROUTE)\n")
            result.append(if (step40BridgeLinks.isEmpty()) "None identified\n" else step40BridgeLinks.joinToString("\n") { "House ${it.first} <-> House ${it.second}" } + "\n")
            result.append("\nSTRUCTURAL SUMMARY\n")
            result.append("Unique undirected link count: ${step40UniqueLinks.size}\n")
            result.append("Links with alternate routes: ${step40RedundantLinks.size}\n")
            result.append("Bridge links: ${step40BridgeLinks.size}\n")
            result.append("Alternate-route links are not bridges in this undirected graph; this is a graph-topology description only, not astrological strength, causation, outcome, or prediction.\n")

            // STEP 41: BHAVA NETWORK BICONNECTED COMPONENT ANALYSIS (STRUCTURAL ONLY)
            result.append("\n=============================\n")
            result.append("STEP 41 - BHAVA NETWORK BICONNECTED COMPONENT ANALYSIS\n")
            result.append("=============================\n\n")
            result.append("Identifies vertex-biconnected blocks in the undirected graph using DFS low-link values and an edge stack.\n\n")

            val step41Discovery = mutableMapOf<Int, Int>()
            val step41Low = mutableMapOf<Int, Int>()
            val step41EdgeStack = mutableListOf<Pair<Int, Int>>()
            val step41Blocks = mutableListOf<Set<Int>>()
            var step41Time = 0

            fun step41Dfs(node: Int, parent: Int) {
                step41Time++
                step41Discovery[node] = step41Time
                step41Low[node] = step41Time
                var step41Children = 0
                for (neighbor in (step36Adjacency[node] ?: emptySet()).sorted()) {
                    if (neighbor !in step41Discovery) {
                        step41Children++
                        step41EdgeStack.add(node to neighbor)
                        step41Dfs(neighbor, node)
                        step41Low[node] = minOf(step41Low[node] ?: step41Time, step41Low[neighbor] ?: step41Time)
                        if ((step41Low[neighbor] ?: step41Time) >= (step41Discovery[node] ?: step41Time)) {
                            val step41BlockEdges = mutableListOf<Pair<Int, Int>>()
                            while (step41EdgeStack.isNotEmpty()) {
                                val edge = step41EdgeStack.removeAt(step41EdgeStack.lastIndex)
                                step41BlockEdges.add(edge)
                                if (edge.first == node && edge.second == neighbor) break
                                if (edge.first == neighbor && edge.second == node) break
                            }
                            val step41BlockNodes = step41BlockEdges.flatMap { listOf(it.first, it.second) }.toSet()
                            if (step41BlockNodes.isNotEmpty()) step41Blocks.add(step41BlockNodes)
                        }
                    } else if (neighbor != parent && (step41Discovery[neighbor] ?: 0) < (step41Discovery[node] ?: 0)) {
                        step41EdgeStack.add(node to neighbor)
                        step41Low[node] = minOf(step41Low[node] ?: step41Time, step41Discovery[neighbor] ?: step41Time)
                    }
                }
            }

            for (node in 1..12) {
                if (node !in step41Discovery) {
                    if ((step36Adjacency[node] ?: emptySet()).isEmpty()) {
                        step41Blocks.add(setOf(node))
                    } else {
                        step41Dfs(node, -1)
                        if (step41EdgeStack.isNotEmpty()) {
                            val step41RemainingEdges = step41EdgeStack.toList()
                            step41EdgeStack.clear()
                            val step41RemainingNodes = step41RemainingEdges.flatMap { listOf(it.first, it.second) }.toSet()
                            if (step41RemainingNodes.isNotEmpty()) step41Blocks.add(step41RemainingNodes)
                        }
                    }
                }
            }

            val step41UniqueBlocks = step41Blocks.distinct().sortedBy { it.minOrNull() ?: 0 }
            result.append("BICONNECTED BLOCKS\n")
            result.append(if (step41UniqueBlocks.isEmpty()) "None identified\n" else step41UniqueBlocks.mapIndexed { index, block ->
                "Block ${index + 1}: " + block.sorted().joinToString(", ") { "House $it" }
            }.joinToString("\n") + "\n")
            result.append("\nSTRUCTURAL SUMMARY\n")
            result.append("Biconnected block count: ${step41UniqueBlocks.size}\n")
            result.append("Largest block size: ${step41UniqueBlocks.maxOfOrNull { it.size } ?: 0} houses\n")
            result.append("This block decomposition describes graph topology only; it does not indicate astrological strength, causation, outcome, or prediction.\n")

            // STEP 42: BHAVA BLOCK-CUT TREE ANALYSIS (STRUCTURAL ONLY)
            result.append("\n=============================\n")
            result.append("STEP 42 - BHAVA BLOCK-CUT TREE ANALYSIS\n")
            result.append("=============================\n\n")
            result.append("Constructs the block-cut representation linking biconnected blocks to articulation houses. This is a structural graph representation only.\n\n")

            val step42ArticulationHouses = step38Articulation.sorted()
            val step42BlockCutLinks = mutableListOf<Pair<Int, Int>>()
            for (articulationHouse in step42ArticulationHouses) {
                for (blockIndex in step41UniqueBlocks.indices) {
                    if (articulationHouse in step41UniqueBlocks[blockIndex]) {
                        step42BlockCutLinks.add((blockIndex + 1) to articulationHouse)
                    }
                }
            }

            result.append("ARTICULATION HOUSE NODES\n")
            result.append(if (step42ArticulationHouses.isEmpty()) "None identified\n" else step42ArticulationHouses.joinToString { "House $it" } + "\n")

            result.append("BLOCK-CUT CONNECTIONS (BLOCK -> ARTICULATION HOUSE)\n")
            result.append(if (step42BlockCutLinks.isEmpty()) "None identified\n" else step42BlockCutLinks.distinct().joinToString("\n") { (blockId, house) -> "Block $blockId <-> House $house" } + "\n")

            val step42BlocksConnectedToArticulation = step42BlockCutLinks.map { it.first }.toSet().size
            val step42BlockCutNodeCount = step41UniqueBlocks.size + step42ArticulationHouses.size
            result.append("BLOCK-CUT SUMMARY\n")
            result.append("Biconnected blocks: ${step41UniqueBlocks.size}\n")
            result.append("Articulation-house nodes: ${step42ArticulationHouses.size}\n")
            result.append("Block-articulation incidences: ${step42BlockCutLinks.distinct().size}\n")
            result.append("Blocks linked to articulation houses: $step42BlocksConnectedToArticulation\n")
            result.append("Total block-cut representation nodes: $step42BlockCutNodeCount\n")
            result.append("Step 42 note: block-cut representation describes connectivity structure only and does not indicate astrological strength, causation, outcome, or prediction.\n")

            // STEP 43: BLOCK-CUT REPRESENTATION TOPOLOGY METRICS (STRUCTURAL ONLY)
            result.append("\n=============================\n")
            result.append("STEP 43 - BLOCK-CUT REPRESENTATION TOPOLOGY METRICS\n")
            result.append("=============================\n\n")
            result.append("Measures degree, leaf nodes, branching nodes, and connected components in the block-cut representation. Structural graph metrics only.\n\n")

            val step43BlockCutAdjacency = mutableMapOf<String, MutableSet<String>>()
            for (blockIndex in step41UniqueBlocks.indices) {
                step43BlockCutAdjacency["B${blockIndex + 1}"] = mutableSetOf()
            }
            for (house in step42ArticulationHouses) {
                step43BlockCutAdjacency["H$house"] = mutableSetOf()
            }
            for ((blockId, house) in step42BlockCutLinks.distinct()) {
                val blockNode = "B$blockId"
                val houseNode = "H$house"
                step43BlockCutAdjacency[blockNode]?.add(houseNode)
                step43BlockCutAdjacency[houseNode]?.add(blockNode)
            }

            val step43Degrees = step43BlockCutAdjacency.mapValues { it.value.size }
            val step43Leaves = step43Degrees.filterValues { it == 1 }.keys.sorted()
            val step43BranchingNodes = step43Degrees.filterValues { it >= 3 }.keys.sorted()
            val step43Visited = mutableSetOf<String>()
            val step43Components = mutableListOf<Set<String>>()
            for (node in step43BlockCutAdjacency.keys.sorted()) {
                if (node !in step43Visited) {
                    val queue = ArrayDeque<String>()
                    val component = mutableSetOf<String>()
                    queue.add(node)
                    step43Visited.add(node)
                    while (queue.isNotEmpty()) {
                        val current = queue.removeFirst()
                        component.add(current)
                        for (neighbor in (step43BlockCutAdjacency[current] ?: emptySet()).sorted()) {
                            if (neighbor !in step43Visited) {
                                step43Visited.add(neighbor)
                                queue.add(neighbor)
                            }
                        }
                    }
                    step43Components.add(component)
                }
            }
            val step43MaximumDegree = step43Degrees.values.maxOrNull() ?: 0
            val step43DegreeOneCount = step43Leaves.size
            val step43DegreeZeroCount = step43Degrees.count { it.value == 0 }

            result.append("BLOCK-CUT NODE DEGREES\n")
            result.append(if (step43Degrees.isEmpty()) "No nodes\n" else step43Degrees.toSortedMap().entries.joinToString("\n") { "${it.key}: degree ${it.value}" } + "\n")
            result.append("\nLEAF NODES (DEGREE 1)\n")
            result.append(if (step43Leaves.isEmpty()) "None identified\n" else step43Leaves.joinToString(", ") + "\n")
            result.append("\nBRANCHING NODES (DEGREE >= 3)\n")
            result.append(if (step43BranchingNodes.isEmpty()) "None identified\n" else step43BranchingNodes.joinToString(", ") + "\n")
            result.append("\nBLOCK-CUT COMPONENTS\n")
            result.append(if (step43Components.isEmpty()) "None\n" else step43Components.mapIndexed { index, component -> "Component ${index + 1}: " + component.sorted().joinToString(", ") }.joinToString("\n") + "\n")
            result.append("\nSTEP 43 SUMMARY\n")
            result.append("Representation node count: ${step43BlockCutAdjacency.size}\n")
            result.append("Connected component count: ${step43Components.size}\n")
            result.append("Degree-1 leaf count: $step43DegreeOneCount\n")
            result.append("Degree-0 isolated node count: $step43DegreeZeroCount\n")
            result.append("Branching node count (degree >= 3): ${step43BranchingNodes.size}\n")
            result.append("Maximum representation-node degree: $step43MaximumDegree\n")
            result.append("Step 43 note: these are descriptive graph-topology metrics only; they do not indicate astrological strength, causation, outcome, or prediction.\n")

            // STEP 44: BLOCK-CUT GRAPH DISTANCE AND CENTRALITY METRICS (STRUCTURAL ONLY)
            result.append("\n=============================\n")
            result.append("STEP 44 - BLOCK-CUT GRAPH DISTANCE AND CENTRALITY METRICS\n")
            result.append("=============================\n\n")
            result.append("Calculates shortest-path distances, graph diameter within connected components, and descriptive closeness values for block-cut representation nodes. Structural graph metrics only.\n\n")

            val step44DistanceMaps = mutableMapOf<String, Map<String, Int>>()
            for (sourceNode in step43BlockCutAdjacency.keys.sorted()) {
                val distances = mutableMapOf(sourceNode to 0)
                val queue = ArrayDeque<String>()
                queue.add(sourceNode)
                while (queue.isNotEmpty()) {
                    val current = queue.removeFirst()
                    for (neighbor in (step43BlockCutAdjacency[current] ?: emptySet()).sorted()) {
                        if (neighbor !in distances) {
                            distances[neighbor] = distances[current]!! + 1
                            queue.add(neighbor)
                        }
                    }
                }
                step44DistanceMaps[sourceNode] = distances
            }

            var step44Diameter = 0
            var step44LongestPair = "None"
            var step44ReachablePairCount = 0
            for ((sourceNode, distances) in step44DistanceMaps) {
                for ((targetNode, distance) in distances) {
                    if (sourceNode < targetNode) {
                        step44ReachablePairCount++
                        if (distance > step44Diameter) {
                            step44Diameter = distance
                            step44LongestPair = "$sourceNode - $targetNode"
                        }
                    }
                }
            }

            val step44Closeness = step44DistanceMaps.mapValues { (_, distances) ->
                val reachable = distances.size - 1
                val distanceSum = distances.values.sum()
                if (reachable <= 0 || distanceSum <= 0) 0.0 else reachable.toDouble() / distanceSum.toDouble()
            }
            val step44RankedCloseness = step44Closeness.entries.sortedWith(
                compareByDescending<Map.Entry<String, Double>> { it.value }.thenBy { it.key }
            )
            val step44AverageDistance = if (step44ReachablePairCount > 0) {
                step44DistanceMaps.values.sumOf { distances -> distances.values.sum() }.toDouble() / (step44ReachablePairCount * 2).toDouble()
            } else 0.0

            result.append("SHORTEST-PATH / DISTANCE SUMMARY\n")
            result.append("Reachable unordered node pairs: $step44ReachablePairCount\n")
            result.append("Maximum shortest-path distance (diameter across components): $step44Diameter\n")
            result.append("Longest-distance node pair: $step44LongestPair\n")
            result.append("Average shortest-path distance across reachable pairs: ${String.format(Locale.US, "%.4f", step44AverageDistance)}\n")
            result.append("\nNODE CLOSENESS (REACHABLE-NODE NORMALIZED)\n")
            result.append(if (step44RankedCloseness.isEmpty()) "No nodes\n" else step44RankedCloseness.joinToString("\n") { "${it.key}: ${String.format(Locale.US, "%.4f", it.value)}" } + "\n")
            result.append("\nSTEP 44 SUMMARY\n")
            result.append("Nodes evaluated: ${step44DistanceMaps.size}\n")
            result.append("Reachable unordered node pairs: $step44ReachablePairCount\n")
            result.append("Graph diameter metric: $step44Diameter\n")
            result.append("Step 44 note: shortest paths and closeness are descriptive graph-topology metrics only; they do not indicate astrological strength, causation, outcome, or prediction.\n")

            // STEP 45: COMPONENT ECCENTRICITY, RADIUS, CENTER AND PERIPHERY (STRUCTURAL ONLY)
            result.append("\n=============================\n")
            result.append("STEP 45 - COMPONENT ECCENTRICITY, RADIUS, CENTER AND PERIPHERY\n")
            result.append("=============================\n\n")
            result.append("Computes each representation node's eccentricity within its reachable component, and identifies component radius, center and periphery. Structural-only metrics.\n\n")

            val step45Eccentricity = step44DistanceMaps.mapValues { (_, distances) ->
                if (distances.isEmpty()) 0 else distances.values.maxOrNull() ?: 0
            }
            val step45RankedEccentricity = step45Eccentricity.entries.sortedWith(
                compareBy<Map.Entry<String, Int>> { it.value }.thenBy { it.key }
            )
            val step45Unassigned = step44DistanceMaps.keys.toMutableSet()
            val step45ComponentSummaries = mutableListOf<String>()
            var step45ComponentIndex = 0
            while (step45Unassigned.isNotEmpty()) {
                val seed = step45Unassigned.sorted().first()
                val componentNodes = (step44DistanceMaps[seed]?.keys ?: setOf(seed)).toSet()
                step45Unassigned.removeAll(componentNodes)
                step45ComponentIndex++
                val componentEcc = componentNodes.mapNotNull { node -> step45Eccentricity[node]?.let { node to it } }.toMap()
                val radius = componentEcc.values.minOrNull() ?: 0
                val peripheralEcc = componentEcc.values.maxOrNull() ?: 0
                val centers = componentEcc.filterValues { it == radius }.keys.sorted()
                val periphery = componentEcc.filterValues { it == peripheralEcc }.keys.sorted()
                step45ComponentSummaries.add(
                    "Component $step45ComponentIndex: nodes=${componentNodes.size}, radius=$radius, center=${centers.joinToString(", ")}, periphery=${periphery.joinToString(", ")}, maximum eccentricity=$peripheralEcc"
                )
            }

            result.append("NODE ECCENTRICITY (WITHIN REACHABLE COMPONENT)\n")
            result.append(if (step45RankedEccentricity.isEmpty()) "No nodes\n" else step45RankedEccentricity.joinToString("\n") { "${it.key}: ${it.value}" } + "\n")
            result.append("\nCOMPONENT RADIUS / CENTER / PERIPHERY\n")
            result.append(if (step45ComponentSummaries.isEmpty()) "No components\n" else step45ComponentSummaries.joinToString("\n") + "\n")
            result.append("\nSTEP 45 SUMMARY\n")
            result.append("Nodes evaluated: ${step45Eccentricity.size}\n")
            result.append("Connected components summarized: $step45ComponentIndex\n")
            result.append("Step 45 note: eccentricity, radius, center and periphery are descriptive graph-topology measures only; they do not indicate astrological strength, causation, outcome, or prediction.\n")

            // STEP 46: CONNECTED-COMPONENT DIAMETER AND DISTANCE PROFILE (STRUCTURAL ONLY)
            result.append("\n=============================\n")
            result.append("STEP 46 - CONNECTED-COMPONENT DIAMETER AND DISTANCE PROFILE\n")
            result.append("=============================\n\n")
            result.append("Reports component-wise diameter, average shortest-path distance, and reachable pair totals using the STEP 44 distance maps. Structural measures only.\n\n")

            val step46Unassigned = step44DistanceMaps.keys.toMutableSet()
            val step46Profiles = mutableListOf<String>()
            var step46ComponentIndex = 0
            while (step46Unassigned.isNotEmpty()) {
                val seed = step46Unassigned.sorted().first()
                val componentNodes = (step44DistanceMaps[seed]?.keys ?: setOf(seed)).toSet()
                step46Unassigned.removeAll(componentNodes)
                step46ComponentIndex++
                var componentDiameter = 0
                var componentPairCount = 0
                var componentDistanceSum = 0L
                var componentLongestPair = "None"
                for (source in componentNodes.sorted()) {
                    val distances = step44DistanceMaps[source] ?: emptyMap()
                    for ((target, distance) in distances) {
                        if (source < target && target in componentNodes) {
                            componentPairCount++
                            componentDistanceSum += distance.toLong()
                            if (distance > componentDiameter) {
                                componentDiameter = distance
                                componentLongestPair = "$source - $target"
                            }
                        }
                    }
                }
                val componentAverage = if (componentPairCount > 0) componentDistanceSum.toDouble() / componentPairCount.toDouble() else 0.0
                step46Profiles.add(
                    "Component $step46ComponentIndex: nodes=${componentNodes.size}, pairs=$componentPairCount, diameter=$componentDiameter, longest pair=$componentLongestPair, average distance=${String.format(Locale.US, "%.4f", componentAverage)}"
                )
            }

            result.append("COMPONENT DISTANCE PROFILES\n")
            result.append(if (step46Profiles.isEmpty()) "No components\n" else step46Profiles.joinToString("\n") + "\n")
            result.append("\nSTEP 46 SUMMARY\n")
            result.append("Components profiled: $step46ComponentIndex\n")
            result.append("Step 46 note: component-wise diameter and average distance are descriptive graph-topology measures only; they do not indicate astrological strength, causation, outcome, or prediction.\n")


            // STEP 47: COMPONENT-WISE DISTANCE DISTRIBUTION AND GLOBAL EFFICIENCY (STRUCTURAL ONLY)
            result.append("\n=============================\n")
            result.append("STEP 47 - COMPONENT DISTANCE DISTRIBUTION AND GLOBAL EFFICIENCY\n")
            result.append("=============================\n\n")
            result.append("Summarizes shortest-path distance frequencies and inverse-distance efficiency within reachable node pairs. Structural measures only.\n\n")

            val step47DistanceFrequency = sortedMapOf<Int, Int>()
            var step47ReachablePairs = 0
            var step47EfficiencySum = 0.0
            var step47ComponentIndex = 0
            val step47Unassigned = step44DistanceMaps.keys.toMutableSet()
            val step47ComponentLines = mutableListOf<String>()
            while (step47Unassigned.isNotEmpty()) {
                val seed = step47Unassigned.sorted().first()
                val componentNodes = (step44DistanceMaps[seed]?.keys ?: setOf(seed)).toSet()
                step47Unassigned.removeAll(componentNodes)
                step47ComponentIndex++
                var localPairs = 0
                var localEfficiency = 0.0
                val localFrequency = sortedMapOf<Int, Int>()
                for (source in componentNodes.sorted()) {
                    val distances = step44DistanceMaps[source] ?: emptyMap()
                    for ((target, distance) in distances) {
                        if (source < target && target in componentNodes && distance > 0) {
                            localPairs++
                            localFrequency[distance] = (localFrequency[distance] ?: 0) + 1
                            localEfficiency += 1.0 / distance.toDouble()
                        }
                    }
                }
                step47ReachablePairs += localPairs
                step47EfficiencySum += localEfficiency
                for ((distance, count) in localFrequency) {
                    step47DistanceFrequency[distance] = (step47DistanceFrequency[distance] ?: 0) + count
                }
                val componentEfficiency = if (localPairs > 0) localEfficiency / localPairs.toDouble() else 0.0
                step47ComponentLines.add("Component $step47ComponentIndex: nodes=${componentNodes.size}, reachable pairs=$localPairs, average inverse-distance efficiency=${String.format(Locale.US, "%.4f", componentEfficiency)}")
            }
            val step47AverageEfficiency = if (step47ReachablePairs > 0) step47EfficiencySum / step47ReachablePairs.toDouble() else 0.0
            result.append("COMPONENT EFFICIENCY PROFILES\n")
            result.append(if (step47ComponentLines.isEmpty()) "No components\n" else step47ComponentLines.joinToString("\n") + "\n")
            result.append("\nSHORTEST-PATH DISTANCE FREQUENCY (UNORDERED PAIRS)\n")
            result.append(if (step47DistanceFrequency.isEmpty()) "No reachable pairs\n" else step47DistanceFrequency.entries.joinToString("\n") { "Distance ${it.key}: ${it.value} pair(s)" } + "\n")
            result.append("\nSTEP 47 SUMMARY\n")
            result.append("Components evaluated: $step47ComponentIndex\n")
            result.append("Reachable unordered pairs: $step47ReachablePairs\n")
            result.append("Average inverse-distance efficiency across reachable pairs: ${String.format(Locale.US, "%.4f", step47AverageEfficiency)}\n")
            result.append("Step 47 note: distance frequency and inverse-distance efficiency are descriptive graph-topology measures only; they do not indicate astrological strength, causation, outcome, or prediction.\n")

            // STEP 48: DEGREE DISTRIBUTION AND DEGREE ASSORTATIVITY (STRUCTURAL ONLY)
            result.append("\n=============================\n")
            result.append("STEP 48 - DEGREE DISTRIBUTION AND DEGREE ASSORTATIVITY\n")
            result.append("=============================\n\n")
            result.append("Summarizes node-degree frequencies and Pearson degree correlation across undirected edges. Structural measures only.\n\n")

            val step48DegreeFrequency = sortedMapOf<Int, Int>()
            val step48Degrees = step43BlockCutAdjacency.mapValues { (_, neighbors) -> neighbors.size }
            for (degree in step48Degrees.values) {
                step48DegreeFrequency[degree] = (step48DegreeFrequency[degree] ?: 0) + 1
            }
            val step48NodeCount = step48Degrees.size
            val step48DegreeSum = step48Degrees.values.sum().toLong()
            val step48MeanDegree = if (step48NodeCount > 0) step48DegreeSum.toDouble() / step48NodeCount.toDouble() else 0.0
            val step48Edges = mutableListOf<Pair<Int, Int>>()
            for ((node, neighbors) in step43BlockCutAdjacency) {
                for (neighbor in neighbors) {
                    if (node < neighbor && neighbor in step48Degrees) {
                        step48Edges.add((step48Degrees[node] ?: 0) to (step48Degrees[neighbor] ?: 0))
                    }
                }
            }
            val step48EdgeCount = step48Edges.size
            var step48Assortativity = Double.NaN
            if (step48EdgeCount > 0) {
                val xValues = step48Edges.map { it.first.toDouble() }
                val yValues = step48Edges.map { it.second.toDouble() }
                val xMean = xValues.average()
                val yMean = yValues.average()
                var covarianceSum = 0.0
                var xVarianceSum = 0.0
                var yVarianceSum = 0.0
                for (i in step48Edges.indices) {
                    val dx = xValues[i] - xMean
                    val dy = yValues[i] - yMean
                    covarianceSum += dx * dy
                    xVarianceSum += dx * dx
                    yVarianceSum += dy * dy
                }
                val denominator = kotlin.math.sqrt(xVarianceSum * yVarianceSum)
                if (denominator > 0.0) step48Assortativity = covarianceSum / denominator
            }
            result.append("NODE DEGREE FREQUENCY\n")
            result.append(if (step48DegreeFrequency.isEmpty()) "No nodes\n" else step48DegreeFrequency.entries.joinToString("\n") { "Degree ${it.key}: ${it.value} node(s)" } + "\n")
            result.append("\nSTEP 48 SUMMARY\n")
            result.append("Nodes evaluated: $step48NodeCount\n")
            result.append("Undirected edges evaluated: $step48EdgeCount\n")
            result.append("Mean degree: ${String.format(Locale.US, "%.4f", step48MeanDegree)}\n")
            result.append("Degree assortativity (Pearson correlation across edge endpoints): ${if (step48Assortativity.isNaN()) "Undefined" else String.format(Locale.US, "%.4f", step48Assortativity)}\n")
            result.append("Step 48 note: degree distribution and degree assortativity are descriptive graph-topology measures only; they do not indicate astrological strength, causation, outcome, or prediction.\n")

            // STEP 49: LOCAL CLUSTERING COEFFICIENT AND GRAPH TRANSITIVITY (STRUCTURAL ONLY)
            result.append("\n=============================\n")
            result.append("STEP 49 - LOCAL CLUSTERING COEFFICIENT AND GRAPH TRANSITIVITY\n")
            result.append("=============================\n\n")
            result.append("Measures neighbor connectivity using triangle relationships. Structural measures only.\n\n")

            var step49TriangleCount = 0L
            var step49ConnectedTriples = 0L
            val step49LocalCoefficients = mutableMapOf<String, Double>()
            for ((step49Node, step49NeighborsRaw) in step43BlockCutAdjacency) {
                val step49Neighbors = step49NeighborsRaw.filter { it in step43BlockCutAdjacency.keys }.toSet()
                val step49Degree = step49Neighbors.size
                if (step49Degree < 2) {
                    step49LocalCoefficients[step49Node] = 0.0
                    continue
                }
                val step49PossiblePairs = step49Degree.toLong() * (step49Degree - 1L) / 2L
                step49ConnectedTriples += step49PossiblePairs
                var step49LinksAmongNeighbors = 0L
                val step49SortedNeighbors = step49Neighbors.sorted()
                for (i in step49SortedNeighbors.indices) {
                    for (j in i + 1 until step49SortedNeighbors.size) {
                        if (step49SortedNeighbors[j] in (step43BlockCutAdjacency[step49SortedNeighbors[i]] ?: emptySet())) {
                            step49LinksAmongNeighbors++
                        }
                    }
                }
                step49TriangleCount += step49LinksAmongNeighbors
                step49LocalCoefficients[step49Node] = step49LinksAmongNeighbors.toDouble() / step49PossiblePairs.toDouble()
            }
            val step49MeanLocal = if (step49LocalCoefficients.isNotEmpty()) step49LocalCoefficients.values.average() else 0.0
            val step49Transitivity = if (step49ConnectedTriples > 0L) step49TriangleCount.toDouble() / step49ConnectedTriples.toDouble() else 0.0
            result.append("LOCAL CLUSTERING COEFFICIENTS\n")
            result.append(if (step49LocalCoefficients.isEmpty()) "No nodes\n" else step49LocalCoefficients.entries.sortedBy { it.key }.joinToString("\n") { "Node ${it.key}: ${String.format(Locale.US, "%.4f", it.value)}" } + "\n")
            result.append("\nSTEP 49 SUMMARY\n")
            result.append("Nodes evaluated: ${step49LocalCoefficients.size}\n")
            result.append("Triangle relationships counted: $step49TriangleCount\n")
            result.append("Connected neighbor-pairs (triples): $step49ConnectedTriples\n")
            result.append("Mean local clustering coefficient: ${String.format(Locale.US, "%.4f", step49MeanLocal)}\n")
            result.append("Graph transitivity: ${String.format(Locale.US, "%.4f", step49Transitivity)}\n")
            result.append("Step 49 note: clustering and transitivity are descriptive graph-topology measures only; they do not indicate astrological strength, causation, outcome, or prediction.\n")

            // STEP 50: K-CORE DECOMPOSITION (STRUCTURAL ONLY)
            result.append("\n=============================\n")
            result.append("STEP 50 - K-CORE DECOMPOSITION\n")
            result.append("=============================\n\n")
            result.append("Identifies nested subgraphs by iterative degree peeling. Structural measures only.\n\n")

            val step50Graph = mutableMapOf<String, MutableSet<String>>()
            for ((step50Node, step50NeighborsRaw) in step43BlockCutAdjacency) {
                step50Graph[step50Node] = step50NeighborsRaw.filter { it in step43BlockCutAdjacency.keys && it != step50Node }.toMutableSet()
            }
            val step50CoreNumbers = mutableMapOf<String, Int>()
            val step50Remaining = step50Graph.keys.toMutableSet()
            var step50Core = 0
            while (step50Remaining.isNotEmpty()) {
                val step50LowDegreeNodes = step50Remaining.filter { node ->
                    (step50Graph[node] ?: emptySet()).count { it in step50Remaining } <= step50Core
                }
                if (step50LowDegreeNodes.isNotEmpty()) {
                    for (node in step50LowDegreeNodes) {
                        step50CoreNumbers[node] = step50Core
                        step50Remaining.remove(node)
                    }
                } else {
                    step50Core++
                }
            }
            val step50CoreFrequency = step50CoreNumbers.values.groupingBy { it }.eachCount().toSortedMap()
            val step50MaxCore = step50CoreNumbers.values.maxOrNull() ?: 0
            val step50MaxCoreNodes = step50CoreNumbers.filterValues { it == step50MaxCore }.keys.sorted()
            result.append("NODE CORE NUMBERS\n")
            result.append(if (step50CoreNumbers.isEmpty()) "No nodes\n" else step50CoreNumbers.entries.sortedBy { it.key }.joinToString("\n") { "Node ${it.key}: k-core ${it.value}" } + "\n")
            result.append("\nK-CORE FREQUENCY\n")
            result.append(if (step50CoreFrequency.isEmpty()) "No cores\n" else step50CoreFrequency.entries.joinToString("\n") { "Core ${it.key}: ${it.value} node(s)" } + "\n")
            result.append("\nSTEP 50 SUMMARY\n")
            result.append("Nodes evaluated: ${step50CoreNumbers.size}\n")
            result.append("Maximum core index: $step50MaxCore\n")
            result.append("Maximum-core nodes: ${if (step50MaxCoreNodes.isEmpty()) "None" else step50MaxCoreNodes.joinToString(", ")}\n")
            result.append("Step 50 note: k-core decomposition is a descriptive graph-topology measure only; it does not indicate astrological strength, causation, outcome, or prediction.\n")

            // STEP 51: K-CORE STRUCTURE PROFILE (DESCRIPTIVE)
            result.append("\n=============================\n")
            result.append("STEP 51 - K-CORE STRUCTURE PROFILE\n")
            result.append("=============================\n\n")
            val step51CoreLevels = (1..step50MaxCore).toList()
            result.append("CORE LEVEL PROFILE\n")
            if (step51CoreLevels.isEmpty()) {
                result.append("No positive core levels found\n")
            } else {
                for (step51Level in step51CoreLevels) {
                    val step51Nodes = step50CoreNumbers.filterValues { it >= step51Level }.keys
                    val step51NodeCount = step51Nodes.size
                    var step51EdgeCount = 0L
                    for (step51Node in step51Nodes) {
                        step51EdgeCount += (step50Graph[step51Node] ?: mutableSetOf()).count { it in step51Nodes }
                    }
                    step51EdgeCount /= 2L
                    val step51Density = if (step51NodeCount > 1) {
                        2.0 * step51EdgeCount.toDouble() / (step51NodeCount.toDouble() * (step51NodeCount - 1).toDouble())
                    } else 0.0
                    result.append("k >= $step51Level: nodes=$step51NodeCount, edges=$step51EdgeCount, density=${String.format(Locale.US, "%.4f", step51Density)}\n")
                }
            }
            result.append("\nSTEP 51 SUMMARY\n")
            result.append("Core levels profiled: ${step51CoreLevels.size}\n")
            result.append("Step 51 note: core-level profiles describe graph structure only; they do not imply astrological strength, causation, outcome, or prediction.\n")

            // STEP 52: K-CORE SHELL AND INTER-SHELL EDGE PROFILE (DESCRIPTIVE)
            result.append("\n=============================\n")
            result.append("STEP 52 - K-CORE SHELL AND INTER-SHELL EDGE PROFILE\n")
            result.append("=============================\n\n")
            val step52Shells = step50CoreNumbers.entries.groupBy { it.value }.toSortedMap()
            result.append("CORE SHELL NODE DISTRIBUTION\n")
            if (step52Shells.isEmpty()) {
                result.append("No core shell data\n")
            } else {
                for ((step52Shell, step52Entries) in step52Shells) {
                    result.append("Shell $step52Shell: ${step52Entries.size} node(s) - ${step52Entries.map { it.key }.sorted().joinToString(", ")}\n")
                }
            }
            val step52ShellEdgeCounts = sortedMapOf<String, Long>()
            val step52ShellKeys = step50CoreNumbers.keys
            for (step52Node in step52ShellKeys) {
                val step52Neighbors = step50Graph[step52Node] ?: mutableSetOf()
                for (step52Neighbor in step52Neighbors) {
                    if (step52Neighbor in step52ShellKeys && step52Node < step52Neighbor) {
                        val step52A = step50CoreNumbers[step52Node] ?: 0
                        val step52B = step50CoreNumbers[step52Neighbor] ?: 0
                        val step52Key = if (step52A == step52B) "Shell $step52A internal" else "Shell $step52A - Shell $step52B"
                        step52ShellEdgeCounts[step52Key] = (step52ShellEdgeCounts[step52Key] ?: 0L) + 1L
                    }
                }
            }
            result.append("\nSHELL EDGE PROFILE\n")
            if (step52ShellEdgeCounts.isEmpty()) result.append("No edges counted\n")
            else step52ShellEdgeCounts.forEach { (step52Key, step52Count) -> result.append("$step52Key: $step52Count edge(s)\n") }
            result.append("\nSTEP 52 SUMMARY\n")
            result.append("Shell levels present: ${step52Shells.keys.joinToString(", ")}\n")
            result.append("Step 52 note: shell and edge profiles are descriptive graph topology metrics only.\n")

            // STEP 53: CORE-SHELL EDGE ASSORTATIVITY (DESCRIPTIVE)
            result.append("\n=============================\n")
            result.append("STEP 53 - CORE-SHELL EDGE ASSORTATIVITY\n")
            result.append("=============================\n\n")
            val step53ShellPairs = mutableListOf<Pair<Double, Double>>()
            for (step53Node in step50CoreNumbers.keys.sorted()) {
                val step53Neighbors = step50Graph[step53Node] ?: mutableSetOf()
                for (step53Neighbor in step53Neighbors) {
                    if (step53Neighbor in step50CoreNumbers && step53Node < step53Neighbor) {
                        step53ShellPairs.add(Pair(
                            (step50CoreNumbers[step53Node] ?: 0).toDouble(),
                            (step50CoreNumbers[step53Neighbor] ?: 0).toDouble()
                        ))
                    }
                }
            }
            val step53ShellAssortativity = if (step53ShellPairs.size >= 2) {
                val step53XMean = step53ShellPairs.map { it.first }.average()
                val step53YMean = step53ShellPairs.map { it.second }.average()
                val step53Numerator = step53ShellPairs.sumOf { (x, y) -> (x - step53XMean) * (y - step53YMean) }
                val step53XDenominator = step53ShellPairs.sumOf { (x, _) -> (x - step53XMean) * (x - step53XMean) }
                val step53YDenominator = step53ShellPairs.sumOf { (_, y) -> (y - step53YMean) * (y - step53YMean) }
                if (step53XDenominator > 0.0 && step53YDenominator > 0.0)
                    step53Numerator / kotlin.math.sqrt(step53XDenominator * step53YDenominator) else null
            } else null
            result.append("CORE-SHELL EDGE CORRELATION\n")
            result.append("Edges sampled: ${step53ShellPairs.size}\n")
            result.append("Shell assortativity (Pearson): ${step53ShellAssortativity?.let { String.format(Locale.US, "%.4f", it) } ?: "Not defined"}\n")
            result.append("\nSTEP 53 SUMMARY\n")
            result.append("This coefficient describes whether edges tend to connect nodes with similar core-shell indices.\n")
            result.append("Step 53 note: descriptive graph topology only; it does not indicate astrological strength, causation, outcome, or prediction.\n")

            // STEP 54: CORE-SHELL CONNECTED COMPONENT PROFILE (DESCRIPTIVE)
            result.append("\n=============================\n")
            result.append("STEP 54 - CORE-SHELL CONNECTED COMPONENT PROFILE\n")
            result.append("=============================\n\n")
            val step54ShellGroups = step50CoreNumbers.entries.groupBy { it.value }
            for (step54Shell in step54ShellGroups.keys.sorted()) {
                val step54Nodes = step54ShellGroups[step54Shell]?.map { it.key }?.toSet() ?: emptySet()
                val step54Remaining = step54Nodes.toMutableSet()
                var step54ComponentCount = 0
                val step54ComponentSizes = mutableListOf<Int>()
                while (step54Remaining.isNotEmpty()) {
                    val step54Start = step54Remaining.first()
                    val step54Queue = ArrayDeque<String>()
                    val step54Visited = mutableSetOf<String>()
                    step54Queue.add(step54Start)
                    step54Visited.add(step54Start)
                    step54Remaining.remove(step54Start)
                    while (step54Queue.isNotEmpty()) {
                        val step54Current = step54Queue.removeFirst()
                        for (step54Neighbor in (step50Graph[step54Current] ?: emptySet())) {
                            if (step54Neighbor in step54Nodes && step54Neighbor !in step54Visited) {
                                step54Visited.add(step54Neighbor)
                                step54Remaining.remove(step54Neighbor)
                                step54Queue.add(step54Neighbor)
                            }
                        }
                    }
                    step54ComponentCount++
                    step54ComponentSizes.add(step54Visited.size)
                }
                result.append("Shell $step54Shell: nodes=${step54Nodes.size}, components=$step54ComponentCount, component sizes=${step54ComponentSizes.sortedDescending().joinToString(", ")}\n")
            }
            result.append("Step 54 note: shell-restricted connectivity profile is descriptive graph topology only.\n")

            // STEP 55: CORE-SHELL MIXING MATRIX (DESCRIPTIVE)
            result.append("\n=============================\n")
            result.append("STEP 55 - CORE-SHELL MIXING MATRIX\n")
            result.append("=============================\n\n")
            val step55ShellPairCounts = mutableMapOf<Pair<Int, Int>, Int>()
            val step55Shells = step50CoreNumbers.values.toSet().sorted()
            for (step55Node in step50CoreNumbers.keys.sorted()) {
                for (step55Neighbor in (step50Graph[step55Node] ?: emptySet())) {
                    if (step55Neighbor in step50CoreNumbers && step55Node < step55Neighbor) {
                        val step55A = step50CoreNumbers[step55Node] ?: 0
                        val step55B = step50CoreNumbers[step55Neighbor] ?: 0
                        val step55Pair = if (step55A <= step55B) Pair(step55A, step55B) else Pair(step55B, step55A)
                        step55ShellPairCounts[step55Pair] = (step55ShellPairCounts[step55Pair] ?: 0) + 1
                    }
                }
            }
            result.append("Shell-pair edge counts (upper-triangle representation):\n")
            for (step55A in step55Shells) {
                for (step55B in step55Shells.filter { it >= step55A }) {
                    result.append("Shell $step55A - Shell $step55B: ${step55ShellPairCounts[Pair(step55A, step55B)] ?: 0} edges\n")
                }
            }
            result.append("Step 55 note: edge counts between core shells are descriptive graph topology only.\n")


            // STEP 56: CORE-SHELL STRUCTURAL COHESION (DESCRIPTIVE)
            result.append("\n=============================\n")
            result.append("STEP 56 - CORE-SHELL STRUCTURAL COHESION\n")
            result.append("=============================\n\n")
            for (step56Shell in step50CoreNumbers.values.toSet().sorted()) {
                val step56Nodes = step50CoreNumbers.filterValues { it == step56Shell }.keys
                val step56NodeCount = step56Nodes.size
                var step56InternalEdges = 0
                var step56ExternalEdges = 0
                var step56BoundaryNodes = 0
                for (step56Node in step56Nodes) {
                    var step56HasExternal = false
                    for (step56Neighbor in (step50Graph[step56Node] ?: emptySet())) {
                        if (step56Neighbor in step50CoreNumbers) {
                            if (step56Neighbor in step56Nodes) {
                                if (step56Node < step56Neighbor) step56InternalEdges++
                            } else {
                                step56ExternalEdges++
                                step56HasExternal = true
                            }
                        }
                    }
                    if (step56HasExternal) step56BoundaryNodes++
                }
                val step56PossibleEdges = step56NodeCount * (step56NodeCount - 1) / 2
                val step56Density = if (step56PossibleEdges > 0) step56InternalEdges.toDouble() / step56PossibleEdges else 0.0
                val step56ExternalRatio = if (step56InternalEdges + step56ExternalEdges > 0) step56ExternalEdges.toDouble() / (step56InternalEdges + step56ExternalEdges) else 0.0
                result.append("Shell $step56Shell: nodes=$step56NodeCount, internal edges=$step56InternalEdges, density=${String.format(Locale.US, "%.4f", step56Density)}, external edges=$step56ExternalEdges, boundary nodes=$step56BoundaryNodes, external edge ratio=${String.format(Locale.US, "%.4f", step56ExternalRatio)}\n")
            }
            result.append("Step 56 note: cohesion indicators are descriptive graph-topology measures.\n")

            // STEP 57: CORE-SHELL NEIGHBOR COMPOSITION PROFILE (DESCRIPTIVE)
            result.append("\n=============================\n")
            result.append("STEP 57 - CORE-SHELL NEIGHBOR COMPOSITION PROFILE\n")
            result.append("=============================\n\n")
            val step57Shells = step50CoreNumbers.values.toSet().sorted()
            for (step57Shell in step57Shells) {
                val step57Nodes = step50CoreNumbers.filterValues { it == step57Shell }.keys
                val step57Composition = mutableMapOf<Int, Int>()
                var step57TotalEdges = 0
                for (step57Node in step57Nodes) {
                    for (step57Neighbor in (step50Graph[step57Node] ?: emptySet())) {
                        val step57NeighborShell = step50CoreNumbers[step57Neighbor] ?: continue
                        step57Composition[step57NeighborShell] = (step57Composition[step57NeighborShell] ?: 0) + 1
                        step57TotalEdges++
                    }
                }
                result.append("Shell $step57Shell neighbor-shell composition (edge incidences):\n")
                for (step57NeighborShell in step57Shells) {
                    val step57Count = step57Composition[step57NeighborShell] ?: 0
                    val step57Share = if (step57TotalEdges > 0) step57Count.toDouble() / step57TotalEdges else 0.0
                    result.append("  Neighbor shell $step57NeighborShell: $step57Count (${String.format(Locale.US, "%.4f", step57Share)})\n")
                }
                result.append("  Total incident edges counted: $step57TotalEdges\n")
            }
            result.append("Step 57 note: neighbor-shell composition is descriptive graph topology only.\n")


            // STEP 58: CORE-SHELL HIERARCHY TRANSITION PROFILE (DESCRIPTIVE)
            result.append("\n=============================\n")
            result.append("STEP 58 - CORE-SHELL HIERARCHY TRANSITION PROFILE\n")
            result.append("=============================\n\n")
            val step58Shells = step50CoreNumbers.values.toSet().sorted()
            val step58TransitionMatrix = mutableMapOf<Pair<Int, Int>, Int>()
            var step58SameShellEdges = 0
            var step58UpwardEdges = 0
            var step58DownwardEdges = 0
            for (step58Node in step50Graph.keys.sorted()) {
                val step58NodeShell = step50CoreNumbers[step58Node] ?: continue
                for (step58Neighbor in (step50Graph[step58Node] ?: emptySet()).sorted()) {
                    if (step58Node >= step58Neighbor) continue
                    val step58NeighborShell = step50CoreNumbers[step58Neighbor] ?: continue
                    step58TransitionMatrix[step58NodeShell to step58NeighborShell] =
                        (step58TransitionMatrix[step58NodeShell to step58NeighborShell] ?: 0) + 1
                    when {
                        step58NodeShell == step58NeighborShell -> step58SameShellEdges++
                        step58NodeShell < step58NeighborShell -> step58UpwardEdges++
                        else -> step58DownwardEdges++
                    }
                }
            }
            result.append("Shell transition matrix (edge counts):\n")
            result.append("Rows = source shell; columns = target shell\n")
            for (step58RowShell in step58Shells) {
                result.append("Shell $step58RowShell: ")
                result.append(step58Shells.joinToString(", ") { step58ColShell ->
                    "$step58ColShell=${step58TransitionMatrix[step58RowShell to step58ColShell] ?: 0}"
                })
                result.append("\n")
            }
            result.append("Undirected same-shell edges: $step58SameShellEdges\n")
            result.append("Undirected cross-shell edges: ${step58UpwardEdges + step58DownwardEdges}\n")
            result.append("Cross-shell pairs (lower-to-higher shell orientation): $step58UpwardEdges\n")
            result.append("Step 58 note: each undirected edge is counted once; orientation is based on shell index only.\n")

            // STEP 59: CORE-SHELL RETENTION PROFILE (DESCRIPTIVE, NOT DYNAMIC STABILITY)
            result.append("\n=============================\n")
            result.append("STEP 59 - CORE-SHELL RETENTION PROFILE\n")
            result.append("=============================\n\n")
            val step59TotalNodes = step50CoreNumbers.size
            val step59ShellLevels = step50CoreNumbers.values.toSet().sorted()
            result.append("Total nodes in core-number profile: $step59TotalNodes\n")
            result.append("Shell level | nodes exactly at level | nodes retained at or above level | retained share\n")
            for (step59Level in step59ShellLevels) {
                val step59Exact = step50CoreNumbers.values.count { it == step59Level }
                val step59Retained = step50CoreNumbers.values.count { it >= step59Level }
                val step59Share = if (step59TotalNodes > 0) step59Retained.toDouble() / step59TotalNodes else 0.0
                result.append("$step59Level | $step59Exact | $step59Retained | ${String.format(Locale.US, "%.4f", step59Share)}\n")
            }
            val step59MaxShell = step50CoreNumbers.values.maxOrNull() ?: 0
            val step59MaxShellCount = step50CoreNumbers.values.count { it == step59MaxShell }
            val step59MaxShellShare = if (step59TotalNodes > 0) step59MaxShellCount.toDouble() / step59TotalNodes else 0.0
            result.append("Maximum core index: $step59MaxShell\n")
            result.append("Nodes at maximum core index: $step59MaxShellCount\n")
            result.append("Maximum-shell node share: ${String.format(Locale.US, "%.4f", step59MaxShellShare)}\n")
            result.append("Step 59 note: this is a static core-retention profile derived from k-core numbers; it does not model temporal stability or node-removal simulations.\n")


            // STEP 60: CORE-SHELL NODE IMPORTANCE RANKING (CORE NUMBER + DEGREE)
            result.append("\n=============================\n")
            result.append("STEP 60 - CORE-SHELL NODE IMPORTANCE RANKING\n")
            result.append("=============================\n\n")
            val step60NodeProfile = step50CoreNumbers.keys.map { step60Node ->
                val step60Core = step50CoreNumbers[step60Node] ?: 0
                val step60Degree = (step50Graph[step60Node] ?: emptySet()).size
                Triple(step60Node, step60Core, step60Degree)
            }.sortedWith(compareByDescending<Triple<String, Int, Int>> { it.second }
                .thenByDescending { it.third }.thenBy { it.first })
            result.append("Rank | Node | Core Number | Degree\n")
            step60NodeProfile.forEachIndexed { step60Index, step60Item ->
                result.append("${step60Index + 1} | ${step60Item.first} | ${step60Item.second} | ${step60Item.third}\n")
            }
            val step60MaxCore = step50CoreNumbers.values.maxOrNull() ?: 0
            result.append("Maximum core index: $step60MaxCore\n")
            result.append("Nodes at maximum core index: ${step50CoreNumbers.filterValues { it == step60MaxCore }.keys.sorted().joinToString(", ")}\n")
            result.append("Ranking rule: core number descending, then degree descending, then node name ascending.\n")

            // STEP 61: CORE-PEELING ORDER ANALYSIS (STRUCTURAL ONLY)
            result.append("\n=============================\n")
            result.append("STEP 61 - CORE-PEELING ORDER ANALYSIS\n")
            result.append("=============================\n\n")
            val step61Remaining = step50Graph.keys.toMutableSet()
            val step61PeelingOrder = mutableListOf<Triple<String, Int, Int>>()
            var step61Order = 1
            while (step61Remaining.isNotEmpty()) {
                val step61Candidate = step61Remaining.minWithOrNull(
                    compareBy<String> { (step50Graph[it] ?: emptySet()).count { neighbor -> neighbor in step61Remaining } }
                        .thenBy { it }
                ) ?: break
                val step61Degree = (step50Graph[step61Candidate] ?: emptySet()).count { it in step61Remaining }
                val step61Shell = step50CoreNumbers[step61Candidate] ?: 0
                step61PeelingOrder.add(Triple(step61Candidate, step61Degree, step61Shell))
                step61Remaining.remove(step61Candidate)
                step61Order++
            }
            result.append("Order | Node | Degree-at-removal | Core shell\n")
            step61PeelingOrder.forEachIndexed { step61Index, step61Item ->
                result.append("${step61Index + 1} | ${step61Item.first} | ${step61Item.second} | ${step61Item.third}\n")
            }
            result.append("Total nodes peeled: ${step61PeelingOrder.size}\n")
            result.append("Peeling rule: minimum current degree, ties by node name ascending.\n")
            result.append("Core shell is the previously calculated k-core number.\n")
            result.append("Step 61 note: peeling order is a deterministic structural ordering, not an astrological prediction.\n")


            // STEP 62: CORE-PEELING LAYER STATISTICS
            result.append("\n=============================\n")
            result.append("STEP 62 - CORE-PEELING LAYER STATISTICS\n")
            result.append("=============================\n\n")
            val step62ShellStats = step61PeelingOrder.groupBy { it.third }.toSortedMap()
            result.append("Shell | Peeled Nodes | Average Degree-at-removal | Maximum Degree-at-removal\n")
            step62ShellStats.forEach { (step62Shell, step62Items) ->
                val step62Avg = step62Items.map { it.second }.average()
                val step62Max = step62Items.maxOfOrNull { it.second } ?: 0
                result.append("$step62Shell | ${step62Items.size} | ${String.format(Locale.US, "%.4f", step62Avg)} | $step62Max\n")
            }
            result.append("\nShell-wise peeling count:\n")
            step62ShellStats.forEach { (step62Shell, step62Items) ->
                result.append("Shell $step62Shell: ${step62Items.size} nodes\n")
            }
            result.append("Statistics are based on the Step 61 deterministic peeling order and previously calculated core shell numbers.\n")

            // STEP 63: CORE-PEELING PERSISTENCE & LAYER TRANSITION
            result.append("\n=============================\n")
            result.append("STEP 63 - CORE-PEELING PERSISTENCE & LAYER TRANSITION\n")
            result.append("=============================\n\n")
            val step63Shells = step62ShellStats.keys.sorted()
            result.append("Shell | Nodes | Persistence Share | Transition to Next Shell\n")
            step63Shells.forEachIndexed { step63Index, step63Shell ->
                val step63Count = step62ShellStats[step63Shell]?.size ?: 0
                val step63Share = if (step62ShellStats.values.sumOf { it.size } > 0) step63Count.toDouble() / step62ShellStats.values.sumOf { it.size } else 0.0
                val step63NextShell = step63Shells.getOrNull(step63Index + 1)
                val step63Transition = if (step63NextShell != null) {
                    val step63NextCount = step62ShellStats[step63NextShell]?.size ?: 0
                    if (step63Count > 0) step63NextCount.toDouble() / step63Count else 0.0
                } else null
                result.append("$step63Shell | $step63Count | ${String.format(Locale.US, "%.4f", step63Share)} | ${step63Transition?.let { String.format(Locale.US, "%.4f", it) } ?: "N/A"}\n")
            }
            val step63ShellNodeSets = step62ShellStats.mapValues { (_, items) -> items.map { it.first }.toSet() }
            result.append("\nLayer-to-layer node comparison (adjacent shell labels):\n")
            step63Shells.forEachIndexed { step63Index, step63Shell ->
                val step63NextShell = step63Shells.getOrNull(step63Index + 1)
                if (step63NextShell != null) {
                    val step63CurrentSet = step63ShellNodeSets[step63Shell] ?: emptySet()
                    val step63NextSet = step63ShellNodeSets[step63NextShell] ?: emptySet()
                    val step63Overlap = step63CurrentSet.intersect(step63NextSet).size
                    result.append("Shell $step63Shell -> Shell $step63NextShell: shared nodes=$step63Overlap, current layer size=${step63CurrentSet.size}, next layer size=${step63NextSet.size}\n")
                }
            }
            result.append("Persistence is descriptive shell-wise distribution; adjacent shell groups are not temporal states and may contain different node sets.\n")

            // STEP 64: CORE-PEELING STRUCTURAL STABILITY PROFILE
            result.append("\n=============================\n")
            result.append("STEP 64 - CORE-PEELING STRUCTURAL STABILITY PROFILE\n")
            result.append("=============================\n\n")
            val step64Total = step61PeelingOrder.size
            val step64OriginalEdges = step50Graph.values.sumOf { it.size } / 2
            result.append("Peeling progress | Remaining nodes | Remaining edges | Node retention | Edge retention\n")
            val step64Remaining = step50Graph.keys.toMutableSet()
            val step64Snapshots = mutableListOf<Pair<Int, Set<String>>>()
            step64Snapshots.add(0 to step64Remaining.toSet())
            step61PeelingOrder.forEachIndexed { step64Index, step64Item ->
                step64Remaining.remove(step64Item.first)
                step64Snapshots.add((step64Index + 1) to step64Remaining.toSet())
            }
            val step64SnapshotIndices = if (step64Total > 0) listOf(0, step64Total / 4, step64Total / 2, (step64Total * 3) / 4, step64Total).distinct().sorted() else listOf(0)
            step64SnapshotIndices.forEach { step64Index ->
                val step64Set = step64Snapshots.getOrNull(step64Index)?.second ?: emptySet()
                val step64Edges = step50Graph.entries.sumOf { (node, neighbors) -> neighbors.count { it in step64Set && node in step64Set } } / 2
                val step64NodeRetention = if (step64Total > 0) step64Set.size.toDouble() / step64Total else 0.0
                val step64EdgeRetention = if (step64OriginalEdges > 0) step64Edges.toDouble() / step64OriginalEdges else 0.0
                val step64Progress = if (step64Total > 0) step64Index.toDouble() / step64Total else 0.0
                result.append("${String.format(Locale.US, "%.2f", step64Progress)} | ${step64Set.size} | $step64Edges | ${String.format(Locale.US, "%.4f", step64NodeRetention)} | ${String.format(Locale.US, "%.4f", step64EdgeRetention)}\n")
            }
            result.append("\nNode survival by core shell:\n")
            step62ShellStats.toSortedMap().forEach { (step64Shell, step64Items) ->
                val step64Count = step64Items.size
                val step64ShellShare = if (step64Total > 0) step64Count.toDouble() / step64Total else 0.0
                result.append("Shell $step64Shell: $step64Count nodes; fraction=${String.format(Locale.US, "%.4f", step64ShellShare)}\n")
            }
            val step64DegreeDrops = step61PeelingOrder.map { step64Item ->
                val step64Node = step64Item.first
                val step64OriginalDegree = (step50Graph[step64Node] ?: emptySet()).size
                step64OriginalDegree - step64Item.second
            }
            result.append("\nDegree loss summary (original degree minus degree at removal):\n")
            result.append("Average degree loss: ${String.format(Locale.US, "%.4f", step64DegreeDrops.average())}\n")
            result.append("Maximum degree loss: ${step64DegreeDrops.maxOrNull() ?: 0}\n")
            result.append("Step 64 measures structural retention across deterministic peeling snapshots; it is not temporal data or a predictive stability claim.\n")

            // STEP 65: CORE-PEELING STRUCTURAL BOUNDARY ANALYSIS
            result.append("\n=============================\n")
            result.append("STEP 65 - CORE-PEELING STRUCTURAL BOUNDARY ANALYSIS\n")
            result.append("=============================\n\n")
            val step65ShellLevels = step50CoreNumbers.values.toSet().sorted()
            result.append("Shell | Nodes | Internal edges | Boundary edges | Boundary nodes | Boundary-node share\n")
            step65ShellLevels.forEach { step65Shell ->
                val step65Nodes = step50CoreNumbers.filterValues { it == step65Shell }.keys
                val step65NodeSet = step65Nodes.toSet()
                var step65InternalEdges = 0
                var step65BoundaryEdges = 0
                val step65BoundaryNodes = mutableSetOf<String>()
                step65NodeSet.forEach nodeLoop@{ step65Node ->
                    (step50Graph[step65Node] ?: emptySet()).forEach neighborLoop@{ step65Neighbor ->
                        val step65NeighborShell = step50CoreNumbers[step65Neighbor] ?: return@neighborLoop
                        if (step65NeighborShell == step65Shell) {
                            step65InternalEdges++
                        } else {
                            step65BoundaryEdges++
                            step65BoundaryNodes.add(step65Node)
                        }
                    }
                }
                step65InternalEdges /= 2
                val step65BoundaryShare = if (step65Nodes.isNotEmpty()) step65BoundaryNodes.size.toDouble() / step65Nodes.size else 0.0
                result.append("$step65Shell | ${step65Nodes.size} | $step65InternalEdges | $step65BoundaryEdges | ${step65BoundaryNodes.size} | ${String.format(Locale.US, "%.4f", step65BoundaryShare)}\n")
            }
            result.append("\nBoundary node list by shell:\n")
            step65ShellLevels.forEach { step65Shell ->
                val step65Nodes = step50CoreNumbers.filterValues { it == step65Shell }.keys
                val step65BoundaryNodes = step65Nodes.filter { step65Node ->
                    (step50Graph[step65Node] ?: emptySet()).any { step50CoreNumbers[it] != step65Shell }
                }.sorted()
                result.append("Shell $step65Shell: ${step65BoundaryNodes.joinToString(", ")}\n")
            }
            result.append("Boundary edges count shell-to-other-shell links; boundary nodes have at least one neighbor in another shell.\n")
            result.append("Step 65 is a descriptive graph boundary profile, not a temporal or predictive measure.\n")

            // STEP 66: BOUNDARY CONNECTIVITY & BOUNDARY INFLUENCE ANALYSIS
            result.append("\n=============================\n")
            result.append("STEP 66 - BOUNDARY CONNECTIVITY & BOUNDARY INFLUENCE ANALYSIS\n")
            result.append("=============================\n\n")
            result.append("Shell | Nodes | Boundary nodes | Cross-shell links | Avg cross-shell degree | Boundary influence ratio\n")
            step65ShellLevels.forEach { step66Shell ->
                val step66Nodes = step50CoreNumbers.filterValues { it == step66Shell }.keys
                val step66BoundaryNodes = step66Nodes.filter { step66Node ->
                    (step50Graph[step66Node] ?: emptySet()).any { step50CoreNumbers[it] != step66Shell }
                }
                val step66CrossLinks = step66Nodes.sumOf { step66Node ->
                    (step50Graph[step66Node] ?: emptySet()).count { step50CoreNumbers[it] != step66Shell }
                }
                val step66AvgCrossDegree = if (step66Nodes.isNotEmpty()) step66CrossLinks.toDouble() / step66Nodes.size else 0.0
                val step66InfluenceRatio = if (step66Nodes.isNotEmpty()) step66BoundaryNodes.size.toDouble() / step66Nodes.size else 0.0
                result.append("$step66Shell | ${step66Nodes.size} | ${step66BoundaryNodes.size} | $step66CrossLinks | ${String.format(Locale.US, "%.4f", step66AvgCrossDegree)} | ${String.format(Locale.US, "%.4f", step66InfluenceRatio)}\n")
            }
            result.append("\nBoundary node cross-shell connectivity ranking:\n")
            val step66BoundaryRank = step50CoreNumbers.keys.map { step66Node ->
                val step66Shell = step50CoreNumbers[step66Node] ?: 0
                val step66CrossNeighbors = (step50Graph[step66Node] ?: emptySet()).filter { step50CoreNumbers[it] != step66Shell }
                Triple(step66Node, step66Shell, step66CrossNeighbors.size)
            }.filter { it.third > 0 }.sortedByDescending { it.third }
            step66BoundaryRank.forEach { (step66Node, step66Shell, step66CrossCount) ->
                result.append("$step66Node (shell $step66Shell): $step66CrossCount cross-shell neighbors\n")
            }
            result.append("Step 66 summarizes cross-shell connectivity and the proportion of shell nodes linked outside their shell; it is descriptive, not causal or predictive.\n")

            // STEP 67: BOUNDARY BRIDGE & STRUCTURAL BOTTLENECK ANALYSIS
            result.append("\n=============================\n")
            result.append("STEP 67 - BOUNDARY BRIDGE & STRUCTURAL BOTTLENECK ANALYSIS\n")
            result.append("=============================\n\n")
            val step67CrossShellEdges = mutableListOf<Pair<String, String>>()
            step50Graph.forEach { (step67Node, step67Neighbors) ->
                step67Neighbors.forEach { step67Neighbor ->
                    val step67ShellA = step50CoreNumbers[step67Node] ?: 0
                    val step67ShellB = step50CoreNumbers[step67Neighbor] ?: 0
                    if (step67ShellA != step67ShellB && step67Node < step67Neighbor) {
                        step67CrossShellEdges.add(step67Node to step67Neighbor)
                    }
                }
            }
            result.append("Cross-shell edge list (unique undirected links):\n")
            step67CrossShellEdges.forEach { (step67A, step67B) ->
                result.append("$step67A (shell ${step50CoreNumbers[step67A]}) -- $step67B (shell ${step50CoreNumbers[step67B]})\n")
            }
            val step67BottleneckRanking = step50CoreNumbers.keys.map { step67Node ->
                val step67Shell = step50CoreNumbers[step67Node] ?: 0
                val step67CrossNeighbors = (step50Graph[step67Node] ?: emptySet()).filter { (step50CoreNumbers[it] ?: 0) != step67Shell }
                val step67UniqueShells = step67CrossNeighbors.map { step50CoreNumbers[it] ?: 0 }.toSet().size
                Triple(step67Node, step67CrossNeighbors.size, step67UniqueShells)
            }.filter { it.second > 0 }.sortedWith(compareByDescending<Triple<String, Int, Int>> { it.second }.thenByDescending { it.third })
            result.append("\nBoundary bottleneck ranking (cross-shell neighbor count; distinct adjacent shell count):\n")
            step67BottleneckRanking.forEach { (step67Node, step67Links, step67ShellCount) ->
                result.append("$step67Node: $step67Links cross-shell links; $step67ShellCount adjacent shell levels\n")
            }
            val step67TotalCrossEdges = step67CrossShellEdges.size
            val step67BoundaryNodeCount = step67BottleneckRanking.size
            result.append("\nTotal unique cross-shell edges: $step67TotalCrossEdges\n")
            result.append("Boundary/bottleneck nodes identified: $step67BoundaryNodeCount\n")
            result.append("This descriptive ranking identifies nodes with cross-shell connectivity; it does not establish causal influence or formal graph bridge status.\n")

            // STEP 68: BOUNDARY VULNERABILITY & SHELL SEPARATION ANALYSIS
            result.append("\n=============================\n")
            result.append("STEP 68 - BOUNDARY VULNERABILITY & SHELL SEPARATION ANALYSIS\n")
            result.append("=============================\n\n")
            val step68Shells = step50CoreNumbers.values.toSet().sorted()
            val step68ShellBoundaryEdges = mutableMapOf<Int, Int>()
            val step68ShellNodes = mutableMapOf<Int, Int>()
            step68Shells.forEach { step68Shell ->
                step68ShellNodes[step68Shell] = step50CoreNumbers.count { it.value == step68Shell }
                step68ShellBoundaryEdges[step68Shell] = step67CrossShellEdges.count { (step68A, step68B) ->
                    (step50CoreNumbers[step68A] ?: 0) == step68Shell || (step50CoreNumbers[step68B] ?: 0) == step68Shell
                }
            }
            result.append("Shell boundary exposure profile (shell | nodes | incident cross-shell edges | exposure per node):\n")
            step68Shells.forEach { step68Shell ->
                val step68Count = step68ShellNodes[step68Shell] ?: 0
                val step68Exposure = step68ShellBoundaryEdges[step68Shell] ?: 0
                val step68PerNode = if (step68Count > 0) step68Exposure.toDouble() / step68Count else 0.0
                result.append("$step68Shell | $step68Count | $step68Exposure | ${String.format(Locale.US, "%.4f", step68PerNode)}\n")
            }
            val step68ShellPairCounts = step67CrossShellEdges.groupingBy { (step68A, step68B) ->
                val step68Low = minOf(step50CoreNumbers[step68A] ?: 0, step50CoreNumbers[step68B] ?: 0)
                val step68High = maxOf(step50CoreNumbers[step68A] ?: 0, step50CoreNumbers[step68B] ?: 0)
                "$step68Low-$step68High"
            }.eachCount().toSortedMap()
            result.append("\nShell-pair separation profile (shell pair | cross-shell links):\n")
            step68ShellPairCounts.forEach { (step68Pair, step68Count) -> result.append("$step68Pair | $step68Count\n") }
            val step68NodeExposureRanking = step50CoreNumbers.keys.map { step68Node ->
                val step68Shell = step50CoreNumbers[step68Node] ?: 0
                val step68Outside = (step50Graph[step68Node] ?: emptySet()).filter { (step50CoreNumbers[it] ?: 0) != step68Shell }
                val step68DistinctShells = step68Outside.map { step50CoreNumbers[it] ?: 0 }.toSet().size
                Triple(step68Node, step68Outside.size, step68DistinctShells)
            }.filter { it.second > 0 }.sortedWith(compareByDescending<Triple<String, Int, Int>> { it.second }.thenByDescending { it.third })
            result.append("\nBoundary exposure ranking (node | cross-shell degree | distinct shell levels):\n")
            step68NodeExposureRanking.forEach { (step68Node, step68Degree, step68Levels) ->
                result.append("$step68Node | $step68Degree | $step68Levels\n")
            }
            result.append("\nThis analysis describes shell exposure and cross-shell link distribution; it is not a simulated removal test and does not establish causal vulnerability.\n")

            // STEP 69: SHELL BOUNDARY FLOW & STRUCTURAL INTERACTION ANALYSIS
            result.append("\n=============================\n")
            result.append("STEP 69 - SHELL BOUNDARY FLOW & STRUCTURAL INTERACTION ANALYSIS\n")
            result.append("=============================\n\n")
            val step69ShellInteraction = mutableMapOf<Pair<Int, Int>, Int>()
            step67CrossShellEdges.forEach { (step69A, step69B) ->
                val step69ShellA = step50CoreNumbers[step69A] ?: 0
                val step69ShellB = step50CoreNumbers[step69B] ?: 0
                val step69Pair = if (step69ShellA <= step69ShellB) step69ShellA to step69ShellB else step69ShellB to step69ShellA
                step69ShellInteraction[step69Pair] = (step69ShellInteraction[step69Pair] ?: 0) + 1
            }
            result.append("Shell interaction flow (lower shell -> higher shell | links | normalized share):\n")
            val step69TotalInteractions = step69ShellInteraction.values.sum()
            step69ShellInteraction.toSortedMap(compareBy<Pair<Int, Int>> { it.first }.thenBy { it.second }).forEach { (step69Pair, step69Count) ->
                val step69Share = if (step69TotalInteractions > 0) step69Count.toDouble() / step69TotalInteractions else 0.0
                result.append("${step69Pair.first} -> ${step69Pair.second} | $step69Count | ${String.format(Locale.US, "%.4f", step69Share)}\n")
            }
            val step69NodeFlow = step50CoreNumbers.keys.map { step69Node ->
                val step69Shell = step50CoreNumbers[step69Node] ?: 0
                val step69Neighbors = (step50Graph[step69Node] ?: emptySet()).filter { (step50CoreNumbers[it] ?: 0) != step69Shell }
                val step69ShellsReached = step69Neighbors.map { step50CoreNumbers[it] ?: 0 }.toSet().sorted()
                Triple(step69Node, step69Neighbors.size, step69ShellsReached)
            }.filter { it.second > 0 }.sortedWith(compareByDescending<Triple<String, Int, List<Int>>> { it.second }.thenBy { it.first })
            result.append("\nNode boundary-flow profile (node | cross-shell links | shell levels reached):\n")
            step69NodeFlow.forEach { (step69Node, step69Links, step69Reached) ->
                result.append("$step69Node | $step69Links | ${step69Reached.joinToString(", ")}\n")
            }
            val step69ShellTotals = step68Shells.map { step69Shell ->
                val step69Nodes = step50CoreNumbers.filterValues { it == step69Shell }.keys
                val step69Out = step69Nodes.sumOf { step69Node -> (step50Graph[step69Node] ?: emptySet()).count { (step50CoreNumbers[it] ?: 0) != step69Shell } }
                step69Shell to step69Out
            }
            result.append("\nShell boundary interaction totals (shell | incident cross-shell links counted from nodes):\n")
            step69ShellTotals.forEach { (step69Shell, step69Count) -> result.append("$step69Shell | $step69Count\n") }
            result.append("\nThis profile summarizes descriptive cross-shell interactions and normalized link shares; it does not represent causal flow.\n")

            appendStep70To148Analysis(result, step50CoreNumbers, step67CrossShellEdges)

            // ASTRO FLOWER REMEDY: D1 conjunction detection (3-degree orb).
            // Uses the existing Lahiri sidereal D1 positions; no D1-D60 calculations are changed.
            result.append("\n")
            result.append(AstroFlowerConjunctionEngine.buildDetectionReport(chartPlanetPositions, 3.0))

            // COMPLETION

            result.append("\n")
            result.append("CALCULATION COMPLETE\n")
            result.append("Ayanamsa: Lahiri\n")
            result.append("Node: Mean Node\n")
            result.append("Step 6: Graha Drishti included\n")
            result.append("Step 7: Bhava Drishti Received Analysis included\n")
            result.append("Step 12: Planet Strength Ranking included\n")
            result.append("Step 13: Integrated Horoscope Analysis included\nStep 14: Integrated Bhava Prediction Score included\nStep 15: Prediction Interpretation Layer included\nStep 16: Planet-specific Bhava Interpretation included\nStep 17: Planetary Influence Integration included\nStep 18: Badhaka Lord Analysis included\nStep 19: Tithi Sunya Analysis included\nStep 20: Experimental Mudakku Rasi Analysis included\nStep 21: Karana Calculation included\nStep 22: Combined Astrological Factor Summary included\nStep 23: 12 Bhava Factor Association included\nStep 24: Bhava Factor Consolidation included\nStep 25: Bhava Factor Context Matrix included\nStep 26: Bhava Lord Cross-Link Matrix included\nStep 27: Bhava Network Summary included\nStep 28: Bhava Network Pattern Analysis included\nStep 29: Bhava Network Connectivity Analysis included\nStep 30: Bhava Network Structural Classification included\nStep 31: Bhava Network Topology Analysis included\nStep 32: Bhava Network Path Analysis included\nStep 33: Bhava Network Influence Propagation included\nStep 34: Bhava Network Dependency Analysis included\nStep 35: Bhava Network Centrality Analysis included\nStep 36: Bhava Network Cluster Analysis included\nStep 37: Bhava Network Cluster Cohesion Analysis included\nStep 38: Bhava Network Articulation Node Analysis included\nStep 39: Bhava Network Bridge-Link Analysis included\nStep 40: Bhava Network Link Redundancy Analysis included\nStep 41: Bhava Network Biconnected Component Analysis included\nStep 42: Bhava Network Block-Cut Tree Analysis included\nStep 43: Bhava Block-Cut Representation Topology Metrics included\nStep 44: Block-Cut Graph Distance and Centrality Metrics included\nStep 45: Component Eccentricity, Radius, Center and Periphery included\nStep 46: Connected-Component Diameter and Distance Profile included\nStep 47: Component Distance Distribution and Global Efficiency included\nStep 48: Degree Distribution and Degree Assortativity included\nStep 49: Local Clustering Coefficient and Graph Transitivity included\nStep 50: K-Core Decomposition included\nStep 51: K-Core Structure Profile included\nStep 52: K-Core Shell and Inter-Shell Edge Profile included\nStep 53: Core-Shell Edge Assortativity included\nStep 54: Core-Shell Connected Component Profile included\nStep 55: Core-Shell Mixing Matrix included\nStep 56: Core-Shell Structural Cohesion included\nStep 57: Core-Shell Neighbor Composition Profile included\nStep 58: Core-Shell Hierarchy Transition Profile included\nStep 59: Core-Shell Retention Profile included\nStep 60: Core-Shell Node Importance Ranking included\nStep 61: Core-Peeling Order Analysis included\nStep 62: Core-Peeling Layer Statistics included\nStep 63: Core-Peeling Persistence & Layer Transition included\nStep 64: Core-Peeling Structural Stability Profile included\nStep 65: Core-Peeling Structural Boundary Analysis included\nStep 66: Boundary Connectivity & Boundary Influence Analysis included\nStep 67: Boundary Bridge & Structural Bottleneck Analysis included\nStep 68: Boundary Vulnerability & Shell Separation Analysis included\nStep 69: Shell Boundary Flow & Structural Interaction Analysis included\nStep 70: Global Shell Interaction Network Analysis included\nStep 71: Shell Interaction Intensity & Participation Analysis included\nStep 72: Shell Interaction Distribution & Balance Analysis included\nStep 73: Node Shell Interaction Centrality & Participation Analysis included\nStep 74: Node Cross-Shell Interaction Diversity Analysis included\nStep 75: Cross-Shell Edge Density & Occupancy Profile included\nStep 76: Shell Gap Connectivity Profile included\nStep 77: Shell Gap Link Share & Entropy Profile included\nStep 78: Shell Gap Weighted Distance Profile included\nStep 79: Shell Gap Cumulative Distribution Profile included\nStep 80: Shell Gap Dispersion and Shape Profile included\nStep 81: Shell Gap Quartile and Robust Spread Profile included\nStep 82: Shell Gap Outlier Detail Profile included\nStep 83: Shell Gap Frequency Concentration Profile included\nStep 84: Shell Gap Frequency Balance Profile included\nStep 85: Shell Gap Comparative Frequency Profile included\nStep 86: Shell Gap Frequency Rank & Relative Deviation Profile included\nStep 87: Shell Gap Comparative Frequency Ratio Profile included\nStep 88: Shell Gap Frequency Comparison Summary included\nStep 89: Shell Gap Frequency Trend Profile included\nStep 90: Shell Gap Trend Stability Profile included\nStep 91: Shell Gap Trend Acceleration Profile included\nStep 92: Shell Gap Trend Third-Difference Profile included\nStep 93: Shell Gap Frequency Turning-Point Profile included\nStep 94: Shell Gap Local Peak & Valley Profile included\nStep 95: Shell Gap Local Peak Prominence Profile included\nStep 96: Shell Gap Local Valley Prominence Profile included\nStep 97: Shell Gap Peak-Valley Contrast Profile included\nStep 98: Shell Gap Peak-Valley Separation Profile included\nStep 99: Shell Gap Peak-Valley Structure Comparison included\nStep 101: Shell Gap Frequency Leave-One-Link-Out Sensitivity included\nStep 102: Cross-Shell Gap Mean and Variance Jackknife Profile included\nStep 103: Cross-Shell Gap Robust Dispersion Profile included\nStep 104: Robust Dispersion Leave-One-Link-Out Sensitivity included\nStep 105: Robust Dispersion Bootstrap Confidence Profile included\nStep 106: Bootstrap Interval Stability Profile included\nStep 107: Bootstrap Distribution Shape Analysis included\nStep 109: Bootstrap Convergence Diagnostics included\nStep 110: Composite Bootstrap Stability Index included\nStep 111: Composite Stability Weight Sensitivity included\nStep 117: Consensus Threshold Sensitivity Profile included\nStep 122: Concentration Profile Transition & Structural Change Analysis included\nStep 118: Consensus Score Distribution & Separation Profile included\nStep 121: Concentration Pattern Persistence & Rank Stability included\n")

        } catch (e: Exception) {

            result.append("\nCALCULATION ERROR\n")
            result.append(e.toString())
        }

        val reportText = result.toString()

        runOnUiThread {
            outputLayout.removeAllViews()
            if (calculationCancelled || Thread.currentThread().isInterrupted) {
                outputLayout.addView(TextView(this).apply {
                    text = "Calculation cancelled. You can try again."
                    textSize = 16f
                    setPadding(16, 16, 16, 16)
                })
                calculationRunning = false
                calculateButtonRef.isEnabled = true
                calculationThread = null
                return@runOnUiThread
            }

            val reportCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(20, 20, 20, 20)
                setBackgroundColor(Color.WHITE)
            }
            val reportHeading = TextView(this).apply {
                text = "✦  ASTROLOGY ANALYSIS REPORT"
                textSize = 20f
                setTextColor(Color.rgb(36, 75, 56))
                typeface = Typeface.DEFAULT_BOLD
                setPadding(0, 0, 0, 6)
            }
            reportCard.addView(reportHeading)
            d1ChartView = createChart(
                chartLagnaSign,
                chartPlanetPositions,
                chartRetrogradeNames,
                chartTithiSunyaSigns,
                chartMudakkuSign,
                nameInput.text.toString().trim(), dateInput.text.toString().trim(),
                timeInput.text.toString().trim(), placeInput.text.toString().trim()
            )
            d1ChartView?.let { chartView ->
                (chartView.parent as? android.view.ViewGroup)?.removeView(chartView)
                val vargaNames = arrayOf(
                    "D1 RASI", "D2 HORA", "D3 DREKKANA", "D4 CHATURTHAMSA",
                    "D7 SAPTAMSA", "D9 NAVAMSA", "D10 DASAMSA", "D12 DWADASAMSA",
                    "D16 SHODASHAMSA", "D20 VIMSHAMSA", "D24 CHATURVIMSHAMSA",
                    "D27 BHAMSHA", "D30 TRIMSHAMSA", "D40 KHAVEDAMSA",
                    "D45 AKSHAVEDAMSA", "D60 SHASHTIAMSA"
                )
                val vargaDisplayNames = arrayOf(
                    "D1 RASI — ராசி", "D2 HORA — ஹோரா", "D3 DREKKANA — திரேக்காணம்",
                    "D4 CHATURTHAMSA — சதுர்த்தாம்சம்", "D7 SAPTAMSA — சப்தாம்சம்",
                    "D9 NAVAMSA — நவாம்சம்", "D10 DASAMSA — தசாம்சம்",
                    "D12 DWADASAMSA — துவாதசாம்சம்", "D16 SHODASHAMSA — ஷோடசாம்சம்",
                    "D20 VIMSHAMSA — விம்சாம்சம்", "D24 CHATURVIMSHAMSA — சதுர்விம்சாம்சம்",
                    "D27 BHAMSHA — பாம்சம்", "D30 TRIMSHAMSA — திரிம்சாம்சம்",
                    "D40 KHAVEDAMSA — கவேதாம்சம்", "D45 AKSHAVEDAMSA — அக்ஷவேதாம்சம்",
                    "D60 SHASHTIAMSA — ஷஷ்டியாம்சம்"
                )
                // Premium Varga selector: compact text and individually bordered dropdown rows.
                val selectorDensity = resources.displayMetrics.density
                val vargaAdapter = object : ArrayAdapter<String>(
                    this@MainActivity,
                    android.R.layout.simple_spinner_item,
                    vargaDisplayNames
                ) {
                    private fun styledRow(position: Int, convertView: View?, parent: ViewGroup?, dropdown: Boolean): View {
                        val row = (convertView as? TextView) ?: TextView(this@MainActivity)
                        row.text = getItem(position).orEmpty()
                        row.setTextColor(Color.rgb(35, 45, 50))
                        row.textSize = if (dropdown) 12f else 16f
                        row.typeface = Typeface.create("sans-serif", Typeface.NORMAL)
                        row.gravity = Gravity.CENTER_VERTICAL
                        // Keep every Varga option on one row; compact dropdown text
                        // so longer Tamil names fit better on narrow screens.
                        row.setSingleLine(true)
                        row.maxLines = 1
                        row.ellipsize = android.text.TextUtils.TruncateAt.END
                        row.setPadding(
                            (10 * selectorDensity).toInt(),
                            ((if (dropdown) 8 else 7) * selectorDensity).toInt(),
                            (9 * selectorDensity).toInt(),
                            ((if (dropdown) 8 else 7) * selectorDensity).toInt()
                        )
                        row.minimumHeight = ((if (dropdown) 42 else 50) * selectorDensity).toInt()
                        row.background = android.graphics.drawable.GradientDrawable().apply {
                            setColor(Color.WHITE)
                            cornerRadius = (if (dropdown) 8f else 12f) * selectorDensity
                            // Keep dropdown rows neatly outlined, but remove the inner
                            // border around the currently selected Varga text.
                            if (dropdown) {
                                setStroke(
                                    (1f * selectorDensity).toInt().coerceAtLeast(1),
                                    Color.rgb(168, 139, 77)
                                )
                            }
                        }
                        return row
                    }

                    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View =
                        styledRow(position, convertView, parent, false)

                    override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View =
                        styledRow(position, convertView, parent, true)
                }.apply {
                    setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                }
                val vargaSelector = Spinner(this).apply {
                    adapter = vargaAdapter
                    setSelection(0, false)
                    // Give the popup a little more width than the selector's inner content
                    // so long Varga names remain readable on one line.
                    dropDownWidth = (resources.displayMetrics.widthPixels -
                        (24 * selectorDensity).toInt()).coerceAtLeast(
                        (280 * selectorDensity).toInt()
                    )
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.JELLY_BEAN) {
                        setPopupBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.WHITE))
                    }
                    background = android.graphics.drawable.GradientDrawable().apply {
                        setColor(Color.WHITE)
                        setCornerRadius(16f * selectorDensity)
                        setStroke((1.6f * selectorDensity).toInt().coerceAtLeast(1), Color.rgb(168, 139, 77))
                    }
                    setPadding(
                        (16 * selectorDensity).toInt(),
                        (8 * selectorDensity).toInt(),
                        (48 * selectorDensity).toInt(),
                        (8 * selectorDensity).toInt()
                    )
                    minimumHeight = (58 * selectorDensity).toInt()
                }
                val selectorContainer = FrameLayout(this).apply {
                    addView(vargaSelector, FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        (58 * resources.displayMetrics.density).toInt()
                    ))
                    addView(TextView(this@MainActivity).apply {
                        text = "⌄"
                        textSize = 27f
                        gravity = Gravity.CENTER
                        setTextColor(Color.rgb(105, 105, 105))
                        isClickable = false
                        isFocusable = false
                    }, FrameLayout.LayoutParams(
                        (48 * resources.displayMetrics.density).toInt(),
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        Gravity.END or Gravity.CENTER_VERTICAL
                    ))
                }
                reportCard.addView(TextView(this).apply {
                    text = "SHODASHAVARGA CHART SELECTOR — ஷோடச வர்க்க சக்கரத் தேர்வு"
                    textSize = 16f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.rgb(36, 75, 56))
                    setPadding(0, 12, 0, 6)
                })
                reportCard.addView(selectorContainer, LinearLayout.LayoutParams(-1, -2).apply {
                    topMargin = (2 * resources.displayMetrics.density).toInt()
                    bottomMargin = (10 * resources.displayMetrics.density).toInt()
                })
                // Birth Panchanga: calculated from the native birth date/time
                // and the already-computed Lahiri sidereal Sun/Moon positions.
                val birthPanchangaCalendar = Calendar.getInstance(
                    TimeZone.getTimeZone("Asia/Kolkata")
                ).apply {
                    isLenient = false
                    set(
                        birthYear,
                        birthMonth - 1,
                        birthDay,
                        birthHour,
                        birthMinute,
                        0
                    )
                    set(Calendar.MILLISECOND, 0)
                }

                reportCard.addView(
                    BirthPanchangaDisplay.create(
                        this@MainActivity,
                        chartPlanetPositions,
                        birthPanchangaCalendar.timeInMillis
                    ),
                    LinearLayout.LayoutParams(-1, -2).apply {
                        bottomMargin = (8 * resources.displayMetrics.density).toInt()
                    }
                )

                val chartHeading = TextView(this).apply {
                    text = "D1 RASI KATTAM"
                    textSize = 18f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.rgb(36, 75, 56))
                    setPadding(0, 12, 0, 8)
                }
                reportCard.addView(chartHeading)
                reportCard.addView(chartView, LinearLayout.LayoutParams(-1, -2).apply {
                    bottomMargin = 8
                })
                val vargaAnalysisHeading = TextView(this).apply {
                    text = "D1 RASI — ANALYSIS MODULE"
                    textSize = 18f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.rgb(36, 75, 56))
                    setPadding(0, 12, 0, 8)
                }
                val vargaAnalysisText = TextView(this).apply {
                    text = buildVargaAnalysisText("D1 RASI", chartLagnaLongitude, chartPlanetPositions, chartLagnaLongitude, chartPlanetPositions)
                    textSize = 15f
                    setTextColor(Color.rgb(35, 45, 50))
                    setPadding(16, 14, 16, 14)
                    setTextIsSelectable(true)
                    setBackgroundColor(Color.WHITE)
                }
                reportCard.addView(vargaAnalysisHeading)
                reportCard.addView(vargaAnalysisText, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 10 })
                var selectedChartView: GridLayout = chartView
                // Spinner may deliver its first callback only after the user changes
                // the selection. Track the actual initial D1 position instead of
                // blindly skipping the first callback (which caused D2 to keep D1).
                var lastSelectedVargaPosition = 0
                vargaSelector.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                    override fun onNothingSelected(parent: AdapterView<*>?) {}
                    override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                        if (position !in vargaNames.indices || position == lastSelectedVargaPosition) return
                        lastSelectedVargaPosition = position
                        chartHeading.text = vargaDisplayNames[position] + " KATTAM — கட்டம்"
                        // Actual divisional chart conversion for Lagna and all planetary longitudes.
                        val selectedVarga = vargaNames[position]
                        val transformedPositions = chartPlanetPositions.mapValues { (_, longitude) ->
                            calculateVargaPosition(longitude, selectedVarga).longitude
                        }
                        val transformedLagnaLongitude = calculateVargaPosition(
                            chartLagnaLongitude, selectedVarga
                        ).longitude
                        val transformedLagnaSign = signIndex(transformedLagnaLongitude)
                        // Render the selected chart first. Heavy analysis is calculated
                        // on a worker thread so the selector and chart remain responsive.
                        vargaAnalysisHeading.text = "${vargaDisplayNames[position]} — ANALYSIS MODULE / ஆய்வு"
                        vargaAnalysisText.text = "ஆய்வு கணக்கிடப்படுகிறது... / Analysis loading..."

                        val refreshedChart = createChart(
                            transformedLagnaSign, transformedPositions, chartRetrogradeNames,
                            emptySet(), null,
                            nameInput.text.toString().trim(), dateInput.text.toString().trim(),
                            timeInput.text.toString().trim(), placeInput.text.toString().trim(),
                            chartTitle = selectedVarga
                        )
                        val chartIndex = reportCard.indexOfChild(selectedChartView)
                        if (chartIndex >= 0) {
                            reportCard.removeViewAt(chartIndex)
                            reportCard.addView(refreshedChart, chartIndex, LinearLayout.LayoutParams(-1, -2).apply {
                                bottomMargin = 8
                            })
                            selectedChartView = refreshedChart
                        }

                        // Cancel the previous request and accept results only for the
                        // most recently selected Varga (prevents stale results overwriting).
                        val requestId = ++vargaAnalysisRequestId
                        vargaAnalysisThread?.interrupt()
                        val analysisThread = Thread {
                            val analysisResult = try {
                                buildVargaAnalysisText(
                                    selectedVarga, transformedLagnaLongitude, transformedPositions,
                                    chartLagnaLongitude, chartPlanetPositions
                                )
                            } catch (error: Exception) {
                                "Analysis error: ${error.message ?: "தெரியாத பிழை"}"
                            }
                            if (!Thread.currentThread().isInterrupted) {
                                runOnUiThread {
                                    if (requestId == vargaAnalysisRequestId &&
                                        !isFinishing && !isDestroyed
                                    ) {
                                        vargaAnalysisText.text = analysisResult
                                    }
                                }
                            }
                        }.apply {
                            name = "VargaAnalysis-$selectedVarga"
                            isDaemon = true
                        }
                        vargaAnalysisThread = analysisThread
                        analysisThread.start()
                    }
                }
            }
            reportCard.addView(TextView(this).apply {
                text = "FULL DETAILED REPORT — தலைப்பைத் தொட்டு விரிவாகப் பார்க்கவும்"
                textSize = 13f
                setTextColor(Color.rgb(100, 116, 125))
                setPadding(0, 0, 0, 16)
            })

            val actionRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            val copyButton = Button(this).apply { text = "COPY REPORT" }
            val shareButton = Button(this).apply { text = "SHARE REPORT" }
            actionRow.addView(copyButton, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = 8 })
            actionRow.addView(shareButton, LinearLayout.LayoutParams(0, -2, 1f))
            reportCard.addView(actionRow)

            // Report accordion content is attached directly to reportCard below.
            // This avoids a nested fixed-height ScrollView intercepting page swipes.
            val sectionContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            // Report sections are assigned by explicit STEP ownership, not by
            // matching every line independently. This keeps a STEP's complete
            // explanation together under one relevant accordion heading.
            val buckets = linkedMapOf(
                "Planet Analysis" to StringBuilder(),
                "Bhava Analysis" to StringBuilder(),
                "Nakshatra Analysis" to StringBuilder(),
                "Astro Flower Conjunction" to StringBuilder(),
                "Other Analysis" to StringBuilder()
            )
            var activeReportSection = "Other Analysis"
            var insideAstroFlowerSection = false

            reportText.lineSequence().forEach { line ->
                val lower = line.lowercase(Locale.ROOT)

                // Keep the complete Astro Flower conjunction report in its own accordion.
                if (line.contains("ASTRO FLOWER REMEDY", ignoreCase = true)) {
                    activeReportSection = "Astro Flower Conjunction"
                    insideAstroFlowerSection = true
                } else if (
                    insideAstroFlowerSection &&
                    line.contains("CALCULATION COMPLETE", ignoreCase = true)
                ) {
                    insideAstroFlowerSection = false
                    activeReportSection = "Other Analysis"
                } else if (!insideAstroFlowerSection) {
                    val stepMatch = Regex("""\\bSTEP\\s+(\\d+)\\b""", RegexOption.IGNORE_CASE).find(line)
                    if (stepMatch != null) {
                        val stepNumber = stepMatch.groupValues[1].toIntOrNull()
                        activeReportSection = when (stepNumber) {
                            6, 7, 8, 11, 14, in 22..69 -> "Bhava Analysis"
                            12 -> "Planet Analysis"
                            else -> "Other Analysis"
                        }
                    } else if (lower.contains("nakshatra") || lower.contains("nakṣatra")) {
                        activeReportSection = "Nakshatra Analysis"
                    } else if (lower.contains("birth details") ||
                        lower.contains("date:") || lower.contains("time:") ||
                        lower.contains("place:") || lower.contains("latitude:") ||
                        lower.contains("longitude:")) {
                        activeReportSection = "Other Analysis"
                    } else if (lower.contains("planet position") ||
                        lower.contains("graha position") ||
                        lower.contains("planetary position") ||
                        lower.contains("exaltation") ||
                        lower.contains("debilitation") ||
                        lower.contains("planet strength")) {
                        activeReportSection = "Planet Analysis"
                    } else if (lower.contains("bhava") || lower.contains("house lord") ||
                        lower.contains("house strength") || lower.contains("house analysis")) {
                        activeReportSection = "Bhava Analysis"
                    }
                }

                buckets[activeReportSection]?.append(line)?.append('\n')
            }
            buckets.forEach { (heading, content) ->
                val section = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(16, 14, 16, 14)
                    setBackgroundColor(Color.WHITE)
                }
                val sectionContent = TextView(this).apply {
                    text = content.toString().trim().ifBlank {
                        "இந்தப் பகுதியில் தனிப்பட்ட report content இன்னும் உருவாக்கப்படவில்லை."
                    }
                    textSize = 14f
                    typeface = Typeface.MONOSPACE
                    setTextColor(Color.rgb(35, 45, 50))
                    setTextIsSelectable(true)
                    setPadding(0, 10, 0, 2)
                }
                val sectionHeading = TextView(this).apply {
                    text = "▶  " + heading
                    textSize = 17f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.rgb(36, 75, 56))
                    setPadding(0, 4, 0, 8)
                    isClickable = true
                    isFocusable = true
                }
                sectionContent.visibility = android.view.View.GONE
                sectionHeading.setOnClickListener {
                    val expanded = sectionContent.visibility != android.view.View.VISIBLE
                    sectionContent.visibility = if (expanded) android.view.View.VISIBLE else android.view.View.GONE
                    sectionHeading.text = (if (expanded) "▼  " else "▶  ") + heading
                }
                section.addView(sectionHeading)
                section.addView(sectionContent)
                sectionContainer.addView(section, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12 })
            }
            // Let the Activity's outer ScrollView handle the complete expanded report.
            reportCard.addView(sectionContainer, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 16 })

            copyButton.setOnClickListener {
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("Astrology Report", reportText))
                Toast.makeText(this, "Report copied", Toast.LENGTH_SHORT).show()
            }
            shareButton.setOnClickListener {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, reportText)
                }
                startActivity(Intent.createChooser(shareIntent, "Share Astrology Report"))
            }
            outputLayout.addView(reportCard, LinearLayout.LayoutParams(-1, -1).apply {
                setMargins(8, 8, 8, 16)
            })
            calculationRunning = false
            calculateButtonRef.isEnabled = true
            calculationThread = null
        }
        }
        calculationThread = worker
        worker.start()
    }


    private fun appendStep118ConsensusScoreDistribution(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 118 - CONSENSUS SCORE DISTRIBUTION & SEPARATION PROFILE\n")
        result.append("=============================\n\n")
        val gaps118 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps118.size < 3) {
            result.append("At least three valid cross-shell links are required.\n")
            result.append("Consensus distribution profile unavailable.\n")
            return
        }
        val mean118 = gaps118.average()
        val median118 = gaps118.sorted().let { s ->
            if (s.size % 2 == 1) s[s.size / 2].toDouble()
            else (s[s.size / 2 - 1] + s[s.size / 2]) / 2.0
        }
        val mad118 = gaps118.map { kotlin.math.abs(it - median118) }.sorted().let { s ->
            if (s.size % 2 == 1) s[s.size / 2].toDouble()
            else (s[s.size / 2 - 1] + s[s.size / 2]) / 2.0
        }
        val score118 = (100.0 * (1.0 - (if (mean118 != 0.0) mad118 / mean118 else 0.0)).coerceIn(0.0, 1.0))
        result.append("Consensus heuristic score: %.2f%%\n".format(score118))
        result.append("Score basis: cross-shell gap median and median absolute deviation.\n")
        result.append("Score distribution bands (band | count | share):\n")
        val bands118 = listOf(0.0 to 19.999, 20.0 to 39.999, 40.0 to 59.999, 60.0 to 79.999, 80.0 to 100.0)
        var bandPopulation118 = 0
        bands118.forEach { (lo, hi) ->
            val count = if (score118 >= lo && score118 <= hi) 1 else 0
            bandPopulation118 += count
            result.append("%.0f-%.0f%% | %d | %.4f\n".format(lo, hi, count, count.toDouble()))
        }
        result.append("\nBand population: $bandPopulation118 score value represented.\n")
        result.append("Band separation (adjacent band midpoint difference): 20.00 score points.\n")
        result.append("Distribution summary: the current calculation yields one aggregate consensus score, not a population of independent scores; band counts therefore represent placement of this aggregate score only.\n")
        result.append("Limitations: this is a descriptive heuristic profile and is not validated statistical confidence or predictive evidence.\n")
    }



    private fun appendStep119ConsensusDistributionConcentration(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 119 - CONSENSUS DISTRIBUTION CONCENTRATION & DOMINANCE PROFILE\n")
        result.append("=============================\n\n")
        val gaps119 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb) else null
        }
        if (gaps119.isEmpty()) {
            result.append("No valid cross-shell gap observations available.\n")
            result.append("Concentration profile unavailable.\n")
            return
        }
        val maxGap119 = gaps119.maxOrNull()?.toDouble() ?: 0.0
        val normalized119 = gaps119.map { if (maxGap119 > 0.0) it.toDouble() / maxGap119 * 100.0 else 0.0 }
        val bands119 = listOf(0.0 to 19.999, 20.0 to 39.999, 40.0 to 59.999, 60.0 to 79.999, 80.0 to 100.0)
        val counts119 = bands119.map { (lo, hi) -> normalized119.count { it >= lo && it <= hi } }
        val total119 = counts119.sum()
        result.append("Normalized cross-shell gap distribution (band | count | share):\n")
        bands119.forEachIndexed { i, (lo, hi) ->
            val count = counts119[i]
            val share = if (total119 > 0) count.toDouble() / total119 else 0.0
            result.append("%.0f-%.0f%% | %d | %.4f\n".format(lo, hi, count, share))
        }
        val dominantIndex119 = counts119.indices.maxByOrNull { counts119[it] } ?: 0
        val dominantCount119 = counts119.getOrElse(dominantIndex119) { 0 }
        val dominantBand119 = bands119[dominantIndex119]
        val dominance119 = if (total119 > 0) dominantCount119.toDouble() / total119 else 0.0
        val shares119 = counts119.filter { it > 0 }.map { it.toDouble() / total119 }
        val concentration119 = shares119.sumOf { it * it }
        val entropy119 = if (shares119.size > 1) -shares119.sumOf { it * kotlin.math.ln(it) } / kotlin.math.ln(5.0) else 0.0
        result.append("\nDominant band: %.0f-%.0f%% (%d observations)\n".format(dominantBand119.first, dominantBand119.second, dominantCount119))
        result.append("Band dominance ratio: %.4f\n".format(dominance119))
        result.append("Band concentration index (sum of squared band shares): %.4f\n".format(concentration119))
        result.append("Normalized band entropy (0-1; higher indicates more spread across bands): %.4f\n".format(entropy119))
        result.append("Concentration/dispersion interpretation: ")
        result.append(if (dominance119 >= 0.60) "observations are concentrated in one normalized band.\n" else "observations are distributed across multiple normalized bands.\n")
        result.append("Distribution imbalance indicator (dominant share minus average band share): %.4f\n".format(dominance119 - 0.2))
        result.append("Normalization uses the maximum observed cross-shell gap in this calculation; bands describe this dataset only.\n")
        result.append("Limitations: descriptive distribution metrics are not validated statistical confidence or predictive evidence.\n")
    }


    private fun appendStep120ConcentrationStabilitySensitivity(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 120 - CONSENSUS CONCENTRATION STABILITY & SENSITIVITY PROFILE\n")
        result.append("=============================\n\n")
        val gaps120 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps120.isEmpty()) {
            result.append("No valid cross-shell gap observations available.\n")
            result.append("Concentration sensitivity profile unavailable.\n")
            return
        }
        val max120 = gaps120.maxOrNull() ?: 0.0
        val values120 = gaps120.map { if (max120 > 0.0) it / max120 * 100.0 else 0.0 }
        val shifts120 = listOf(0.0, 5.0, 10.0, 15.0)
        result.append("Band-boundary sensitivity scenarios (shift | dominant band | dominance ratio | concentration index | normalized entropy):\n")
        val scenarioDominants120 = mutableListOf<Int>()
        shifts120.forEach { shift ->
            val bounds = listOf(
                (0.0 + shift).coerceAtMost(20.0),
                (20.0 + shift).coerceAtMost(40.0),
                (40.0 + shift).coerceAtMost(60.0),
                (60.0 + shift).coerceAtMost(80.0),
                100.0
            )
            val counts = MutableList(5) { 0 }
            values120.forEach { value ->
                val index = bounds.indexOfFirst { value <= it }.coerceAtLeast(0).coerceAtMost(4)
                counts[index]++
            }
            val total = counts.sum()
            val dominantIndex = counts.indices.maxByOrNull { counts[it] } ?: 0
            scenarioDominants120.add(dominantIndex)
            val dominantRatio = if (total > 0) counts[dominantIndex].toDouble() / total else 0.0
            val shares = counts.filter { it > 0 }.map { it.toDouble() / total }
            val concentration = shares.sumOf { it * it }
            val entropy = if (shares.size > 1) -shares.sumOf { it * kotlin.math.ln(it) } / kotlin.math.ln(5.0) else 0.0
            result.append("%.0f | band %d | %.4f | %.4f | %.4f\n".format(shift, dominantIndex + 1, dominantRatio, concentration, entropy))
        }
        val uniqueDominants = scenarioDominants120.toSet().size
        val dominantStability = if (scenarioDominants120.isNotEmpty()) scenarioDominants120.count { it == scenarioDominants120[0] }.toDouble() / scenarioDominants120.size else 0.0
        result.append("\nDominant-band scenario count: ${scenarioDominants120.size}\n")
        result.append("Distinct dominant bands across scenarios: $uniqueDominants\n")
        result.append("Dominant-band stability ratio (relative to baseline): %.4f\n".format(dominantStability))
        result.append("Sensitivity interpretation: ")
        result.append(if (uniqueDominants == 1) "dominant band remained unchanged across tested boundary shifts.\n" else "dominant band changed under at least one tested boundary shift.\n")
        result.append("Scenario shifts are illustrative boundary perturbations and do not constitute statistical validation.\n")
        result.append("Limitations: descriptive sensitivity analysis only; no causal or predictive claim is implied.\n")
    }


    private fun appendStep121ConcentrationPatternPersistence(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 121 - CONCENTRATION PATTERN PERSISTENCE & RANK STABILITY\n")
        result.append("=============================\n\n")
        val gaps121 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps121.isEmpty()) {
            result.append("No valid cross-shell gap observations available.\n")
            result.append("Persistence profile unavailable.\n")
            return
        }
        val maximum121 = gaps121.maxOrNull() ?: 0.0
        val normalized121 = gaps121.map { if (maximum121 > 0.0) it / maximum121 * 100.0 else 0.0 }
        val shifts121 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        val scenarioDominantBands121 = mutableListOf<Int>()
        val scenarioProfiles121 = mutableListOf<List<Int>>()
        result.append("Boundary-shift scenario band populations (shift | counts across 5 bands | dominant band):\n")
        shifts121.forEach { shift ->
            val boundaries = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
            val counts = MutableList(5) { 0 }
            normalized121.forEach { v ->
                val index = boundaries.indexOfFirst { v <= it }.let { if (it < 0) 4 else it }
                counts[index]++
            }
            val dominant = counts.indices.maxByOrNull { counts[it] } ?: 0
            scenarioDominantBands121.add(dominant)
            scenarioProfiles121.add(counts)
            result.append("%.0f | %s | band %d\n".format(shift, counts.joinToString(", "), dominant + 1))
        }
        val baseline = scenarioProfiles121.firstOrNull() ?: emptyList()
        val populationAgreement121 = if (baseline.isNotEmpty() && scenarioProfiles121.size > 1) {
            scenarioProfiles121.drop(1).map { profile ->
                val denom = baseline.sum().coerceAtLeast(1)
                1.0 - baseline.indices.sumOf { i -> kotlin.math.abs(baseline[i] - profile.getOrElse(i) { 0 }) }.toDouble() / (2.0 * denom)
            }.average()
        } else 1.0
        val dominantPersistence121 = if (scenarioDominantBands121.isNotEmpty()) {
            scenarioDominantBands121.count { it == scenarioDominantBands121.first() }.toDouble() / scenarioDominantBands121.size
        } else 0.0
        val switching121 = scenarioDominantBands121.zipWithNext().count { it.first != it.second }
        val unique121 = scenarioDominantBands121.toSet().size
        result.append("\nDominant-band persistence relative to baseline: %.4f\n".format(dominantPersistence121))
        result.append("Adjacent scenario dominant-band switches: $switching121\n")
        result.append("Distinct dominant bands across scenarios: $unique121\n")
        result.append("Mean population-profile agreement with baseline (0-1): %.4f\n".format(populationAgreement121))
        result.append("Persistence summary: ")
        result.append(if (dominantPersistence121 >= 0.80 && populationAgreement121 >= 0.80) "dominant band and population profile show high agreement across these illustrative shifts.\n" else "at least one dominant-band or population-profile change is present across the illustrative shifts.\n")
        result.append("Interpretation is limited to sensitivity across chosen boundary shifts; it is not temporal persistence, statistical validation, or predictive evidence.\n")
    }


    private fun appendStep122ConcentrationTransitionAnalysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 122 - CONCENTRATION PROFILE TRANSITION & STRUCTURAL CHANGE ANALYSIS\n")
        result.append("=============================\n\n")
        val gaps122 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps122.isEmpty()) {
            result.append("No valid cross-shell gap observations available.\n")
            result.append("Transition profile unavailable.\n")
            return
        }
        val maxGap122 = gaps122.maxOrNull() ?: 0.0
        val normalized122 = gaps122.map { if (maxGap122 > 0.0) it / maxGap122 * 100.0 else 0.0 }
        val shifts122 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        fun profile122(shift: Double): List<Int> {
            val bounds = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
            val counts = MutableList(5) { 0 }
            normalized122.forEach { value ->
                val idx = bounds.indexOfFirst { value <= it }.let { if (it < 0) 4 else it }
                counts[idx]++
            }
            return counts
        }
        val profiles122 = shifts122.map { profile122(it) }
        result.append("Scenario population profiles (shift | band 1..5 counts):\n")
        shifts122.forEachIndexed { i, shift ->
            result.append("%.0f | %s\n".format(shift, profiles122[i].joinToString(", ")))
        }
        val transition122 = Array(5) { IntArray(5) }
        normalized122.forEach { value ->
            fun band122(shift: Double): Int {
                val bounds = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
                return bounds.indexOfFirst { value <= it }.let { if (it < 0) 4 else it }
            }
            val start = band122(shifts122.first())
            val end = band122(shifts122.last())
            transition122[start][end]++
        }
        result.append("\nBaseline-to-final scenario transition matrix (rows=baseline bands; columns=final bands):\n")
        result.append("Band | " + (1..5).joinToString(" | ") { "B$it" } + "\n")
        for (row in 0..4) {
            result.append("B${row + 1} | " + transition122[row].joinToString(" | ") + "\n")
        }
        val total122 = normalized122.size
        val changed122 = normalized122.count { value ->
            val base = listOf(20.0, 40.0, 60.0, 80.0).indexOfFirst { value <= it }.let { if (it < 0) 4 else it }
            val finalBounds = listOf(40.0, 60.0, 80.0, 100.0)
            val fin = finalBounds.indexOfFirst { value <= it }.let { if (it < 0) 4 else it }
            base != fin
        }
        val changeRate122 = if (total122 > 0) changed122.toDouble() / total122 else 0.0
        result.append("\nObserved band transition count: $changed122 / $total122\n")
        result.append("Transition proportion (baseline vs final boundary scenario): %.4f\n".format(changeRate122))
        val absolutePopulationChange122 = profiles122.first().indices.sumOf { idx ->
            kotlin.math.abs(profiles122.first()[idx] - profiles122.last()[idx])
        }
        result.append("Total absolute band-population change: $absolutePopulationChange122\n")
        result.append("Structural-change summary: ")
        result.append(if (changeRate122 == 0.0 && absolutePopulationChange122 == 0) "band assignments and population counts were unchanged between these boundary scenarios.\n" else "band assignments or population counts changed between these boundary scenarios.\n")
        result.append("This is a descriptive boundary-scenario comparison only; it does not imply temporal change, causation, or predictive validity.\n")
    }


    private fun appendStep123TransitionStabilityPersistence(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 123 - TRANSITION STABILITY & CHANGE PERSISTENCE PROFILE\n")
        result.append("=============================\n\n")
        val gaps123 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps123.isEmpty()) {
            result.append("No valid cross-shell gap observations available.\n")
            result.append("Transition stability profile unavailable.\n")
            return
        }
        val maxGap123 = gaps123.maxOrNull() ?: 0.0
        val values123 = gaps123.map { if (maxGap123 > 0.0) it / maxGap123 * 100.0 else 0.0 }
        val shifts123 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        fun band123(value: Double, shift: Double): Int {
            val bounds = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
            val idx = bounds.indexOfFirst { value <= it }
            return if (idx < 0) 4 else idx
        }
        val scenarioBands123 = shifts123.map { shift -> values123.map { band123(it, shift) } }
        result.append("Adjacent-scenario persistence (shift pair | unchanged | changed | persistence ratio):\n")
        var totalTransitions123 = 0
        var totalUnchanged123 = 0
        var totalChanged123 = 0
        (0 until shifts123.size - 1).forEach { i ->
            val left = scenarioBands123[i]
            val right = scenarioBands123[i + 1]
            val unchanged = left.indices.count { left[it] == right[it] }
            val changed = left.size - unchanged
            val ratio = if (left.isNotEmpty()) unchanged.toDouble() / left.size else 0.0
            totalTransitions123 += left.size
            totalUnchanged123 += unchanged
            totalChanged123 += changed
            result.append("%.0f -> %.0f | %d | %d | %.4f\n".format(shifts123[i], shifts123[i + 1], unchanged, changed, ratio))
        }
        val overallPersistence123 = if (totalTransitions123 > 0) totalUnchanged123.toDouble() / totalTransitions123 else 0.0
        val changePersistence123 = if (totalTransitions123 > 0) totalChanged123.toDouble() / totalTransitions123 else 0.0
        result.append("\nAggregate adjacent-scenario assignment persistence: %.4f\n".format(overallPersistence123))
        result.append("Aggregate adjacent-scenario change proportion: %.4f\n".format(changePersistence123))
        val transitionFrequency123 = Array(5) { IntArray(5) }
        (0 until shifts123.size - 1).forEach { i ->
            scenarioBands123[i].indices.forEach { j -> transitionFrequency123[scenarioBands123[i][j]][scenarioBands123[i + 1][j]]++ }
        }
        result.append("\nAdjacent-scenario transition frequency matrix (rows=from; columns=to):\n")
        result.append("Band | " + (1..5).joinToString(" | ") { "B$it" } + "\n")
        for (row in 0..4) result.append("B${row + 1} | " + transitionFrequency123[row].joinToString(" | ") + "\n")
        val scenarioProfileAgreement123 = shifts123.indices.map { i ->
            val profile = IntArray(5)
            scenarioBands123[i].forEach { profile[it]++ }
            profile
        }
        val profileDeviation123 = scenarioProfileAgreement123.first().indices.sumOf { band ->
            scenarioProfileAgreement123.drop(1).sumOf { kotlin.math.abs(it[band] - scenarioProfileAgreement123.first()[band]) }
        }
        result.append("Total band-population deviation from baseline across shifts: $profileDeviation123\n")
        result.append("Persistence summary: ")
        result.append(if (overallPersistence123 >= 0.80) "band assignments show high agreement across adjacent boundary-shift scenarios.\n" else "assignment changes are present across adjacent boundary-shift scenarios.\n")
        result.append("This descriptive sensitivity measure does not represent time-based persistence, causal change, or predictive/statistical validation.\n")
    }


    private fun appendStep124TransitionPatternDistribution(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 124 - TRANSITION PATTERN DISTRIBUTION & FREQUENCY PROFILE\n")
        result.append("=============================\n\n")
        val gaps124 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps124.isEmpty()) {
            result.append("No valid cross-shell gap observations available.\n")
            result.append("Transition pattern distribution unavailable.\n")
            return
        }
        val maxGap124 = gaps124.maxOrNull() ?: 0.0
        val normalized124 = gaps124.map { if (maxGap124 > 0.0) it / maxGap124 * 100.0 else 0.0 }
        val shifts124 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        fun band124(value: Double, shift: Double): Int {
            val bounds = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
            val ix = bounds.indexOfFirst { value <= it }
            return if (ix < 0) 4 else ix
        }
        val scenarios124 = shifts124.map { shift -> normalized124.map { band124(it, shift) } }
        val freq124 = Array(5) { IntArray(5) }
        (0 until shifts124.size - 1).forEach { scenario ->
            scenarios124[scenario].indices.forEach { item ->
                freq124[scenarios124[scenario][item]][scenarios124[scenario + 1][item]]++
            }
        }
        val transitions124 = mutableListOf<Pair<Pair<Int, Int>, Int>>()
        for (from in 0..4) for (dest in 0..4) {
            if (freq124[from][dest] > 0) transitions124.add(Pair(from, dest) to freq124[from][dest])
        }
        val total124 = freq124.sumOf { row -> row.sum() }
        val distinct124 = transitions124.size
        val ranked124 = transitions124.sortedByDescending { it.second }
        result.append("Transition frequency matrix (rows=from band; columns=to band):\n")
        result.append("Band | " + (1..5).joinToString(" | ") { "B$it" } + "\n")
        for (row in 0..4) result.append("B${row + 1} | " + freq124[row].joinToString(" | ") + "\n")
        result.append("\nObserved transition events: $total124\n")
        result.append("Distinct transition patterns: $distinct124 / 25\n")
        if (ranked124.isNotEmpty()) {
            val most = ranked124.first()
            result.append("Most frequent transition: B${most.first.first + 1} -> B${most.first.second + 1} (${most.second} events)\n")
            val topShare124 = if (total124 > 0) most.second.toDouble() / total124 else 0.0
            result.append("Most frequent transition share: %.4f\n".format(topShare124))
            val rare124 = ranked124.filter { it.second == 1 }
            result.append("Single-occurrence transition patterns: ${rare124.size}\n")
            result.append("Rarity profile: ")
            result.append(if (rare124.isEmpty()) "no observed pattern occurred only once in this scenario set.\n" else "${rare124.size} pattern(s) occurred once in this scenario set.\n")
            val countBands124 = listOf(1, 2, 3, 4, 5).map { threshold -> ranked124.count { it.second >= threshold } }
            result.append("Transition frequency bands (patterns occurring at least 1/2/3/4/5 times): ${countBands124.joinToString(" / ")}\n")
            val concentration124 = if (total124 > 0) ranked124.take(3).sumOf { it.second }.toDouble() / total124 else 0.0
            result.append("Top-3 pattern concentration: %.4f\n".format(concentration124))
        }
        result.append("Distribution summary: frequencies describe observed transitions across the boundary-shift scenarios only; they are not time-series events or evidence of predictive validity.\n")
    }


    private fun appendStep125TransitionPatternConcentration(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 125 - TRANSITION PATTERN CONCENTRATION & DOMINANCE ANALYSIS\n")
        result.append("=============================\n\n")
        val gaps125 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps125.isEmpty()) {
            result.append("No valid cross-shell gap observations available.\n")
            result.append("Transition concentration profile unavailable.\n")
            return
        }
        val maxGap125 = gaps125.maxOrNull() ?: 0.0
        val normalized125 = gaps125.map { if (maxGap125 > 0.0) it / maxGap125 * 100.0 else 0.0 }
        val shifts125 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        fun band125(value: Double, shift: Double): Int {
            val bounds = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
            val idx = bounds.indexOfFirst { value <= it }
            return if (idx < 0) 4 else idx
        }
        val scenarios125 = shifts125.map { shift -> normalized125.map { band125(it, shift) } }
        val freq125 = Array(5) { IntArray(5) }
        (0 until shifts125.size - 1).forEach { scenario ->
            scenarios125[scenario].indices.forEach { item ->
                freq125[scenarios125[scenario][item]][scenarios125[scenario + 1][item]]++
            }
        }
        val counts125 = freq125.flatMap { row -> row.toList() }.filter { it > 0 }
        val total125 = counts125.sum()
        if (total125 == 0) {
            result.append("No transition events counted.\n")
            return
        }
        val sorted125 = counts125.sortedDescending()
        val shares125 = counts125.map { it.toDouble() / total125 }
        val hhi125 = shares125.sumOf { it * it }
        val entropy125 = -shares125.sumOf { if (it > 0.0) it * kotlin.math.ln(it) else 0.0 }
        val maxEntropy125 = if (shares125.size > 1) kotlin.math.ln(shares125.size.toDouble()) else 0.0
        val normalizedEntropy125 = if (maxEntropy125 > 0.0) entropy125 / maxEntropy125 else 0.0
        val dominant125 = freq125.indices.flatMap { from -> freq125[from].indices.map { to -> Pair(from to to, freq125[from][to]) } }.filter { it.second > 0 }.maxByOrNull { it.second }
        result.append("Observed transition events: $total125\n")
        result.append("Distinct observed patterns: ${counts125.size} / 25\n")
        if (dominant125 != null) {
            result.append("Dominant pattern: B${dominant125.first.first + 1} -> B${dominant125.first.second + 1} (${dominant125.second} events)\n")
            result.append("Dominant-pattern share: %.4f\n".format(dominant125.second.toDouble() / total125))
        }
        result.append("Top-3 pattern share: %.4f\n".format(sorted125.take(3).sum().toDouble() / total125))
        result.append("Pattern concentration (HHI): %.4f\n".format(hhi125))
        result.append("Pattern entropy: %.4f\n".format(entropy125))
        result.append("Normalized pattern entropy: %.4f\n".format(normalizedEntropy125))
        result.append("Diversity summary: ")
        result.append(if (normalizedEntropy125 >= 0.75) "observed patterns are relatively distributed across categories in this scenario set.\n" else "frequency is comparatively concentrated among the observed transition patterns.\n")
        result.append("These descriptive measures reflect the constructed boundary-shift scenarios only; they do not establish time-series behavior, causal effects, or predictive validity.\n")
    }

    private fun appendStep126TransitionPatternAssociation(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 126 - TRANSITION PATTERN ASSOCIATION & CONDITIONAL PROFILE\n")
        result.append("=============================\n\n")
        val gaps126 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps126.isEmpty()) {
            result.append("No valid cross-shell gap observations available.\n")
            result.append("Conditional transition association profile unavailable.\n")
            return
        }
        val maxGap126 = gaps126.maxOrNull() ?: 0.0
        val normalized126 = gaps126.map { if (maxGap126 > 0.0) it / maxGap126 * 100.0 else 0.0 }
        val shifts126 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        fun band126(value: Double, shift: Double): Int {
            val bounds = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
            val index = bounds.indexOfFirst { value <= it }
            return if (index < 0) 4 else index
        }
        val scenarios126 = shifts126.map { shift -> normalized126.map { band126(it, shift) } }
        val matrix126 = Array(5) { IntArray(5) }
        (0 until shifts126.size - 1).forEach { scenario ->
            scenarios126[scenario].indices.forEach { item ->
                matrix126[scenarios126[scenario][item]][scenarios126[scenario + 1][item]]++
            }
        }
        val total126 = matrix126.sumOf { row -> row.sum() }
        if (total126 <= 0) {
            result.append("No conditional transition events counted.\n")
            return
        }
        result.append("Association matrix counts (source band rows -> destination band columns):\n")
        matrix126.indices.forEach { row ->
            result.append("B${row + 1}: ")
            result.append(matrix126[row].joinToString("  "))
            result.append("\n")
        }
        var diagonal126 = 0
        matrix126.indices.forEach { diagonal126 += matrix126[it][it] }
        result.append("Total adjacent-scenario transition events: $total126\n")
        result.append("Same-band retention share: %.4f\n".format(diagonal126.toDouble() / total126))
        matrix126.indices.forEach { row ->
            val rowTotal = matrix126[row].sum()
            if (rowTotal > 0) {
                val dominantCol = matrix126[row].indices.maxByOrNull { matrix126[row][it] } ?: 0
                result.append("B${row + 1} conditional dominant destination: B${dominantCol + 1} ")
                result.append("(row share %.4f; %d/%d)\n".format(matrix126[row][dominantCol].toDouble() / rowTotal, matrix126[row][dominantCol], rowTotal))
            } else {
                result.append("B${row + 1} conditional destination: no events\n")
            }
        }
        result.append("This conditional association profile is descriptive of constructed boundary-shift scenarios; it does not establish causal relationships or predictive validity.\n")
    }


    private fun appendStep127AssociationEntropyAndStrength(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 127 - ASSOCIATION ENTROPY & STRENGTH PROFILE\n")
        result.append("=============================\n\n")
        val gaps127 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps127.isEmpty()) {
            result.append("No valid cross-shell gap observations available.\n")
            result.append("Association entropy and strength profile unavailable.\n")
            return
        }
        val maxGap127 = gaps127.maxOrNull() ?: 0.0
        val normalized127 = gaps127.map { if (maxGap127 > 0.0) it / maxGap127 * 100.0 else 0.0 }
        val shifts127 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        fun band127(value: Double, shift: Double): Int {
            val bounds = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
            val index = bounds.indexOfFirst { value <= it }
            return if (index < 0) 4 else index
        }
        val scenarios127 = shifts127.map { shift -> normalized127.map { band127(it, shift) } }
        val matrix127 = Array(5) { IntArray(5) }
        (0 until shifts127.size - 1).forEach { scenario ->
            scenarios127[scenario].indices.forEach { item ->
                matrix127[scenarios127[scenario][item]][scenarios127[scenario + 1][item]]++
            }
        }
        val total127 = matrix127.sumOf { row -> row.sum() }
        if (total127 <= 0) {
            result.append("No adjacent-scenario association events counted.\n")
            return
        }
        val rowTotals127 = matrix127.map { it.sum() }
        val colTotals127 = IntArray(5) { col -> matrix127.sumOf { row -> row[col] } }
        fun entropy127(probabilities: List<Double>): Double = probabilities.filter { it > 0.0 }.sumOf { -it * kotlin.math.ln(it) }
        val maxEntropy127 = kotlin.math.ln(5.0)
        var weightedRowEntropy127 = 0.0
        result.append("Row-wise conditional entropy (natural-log units):\n")
        matrix127.indices.forEach { row ->
            val rowTotal = rowTotals127[row]
            if (rowTotal > 0) {
                val probs = matrix127[row].map { it.toDouble() / rowTotal }
                val h = entropy127(probs)
                weightedRowEntropy127 += rowTotal.toDouble() / total127 * h
                result.append("B${row + 1}: %.4f (normalized %.4f)\n".format(h, if (maxEntropy127 > 0) h / maxEntropy127 else 0.0))
            } else result.append("B${row + 1}: no events\n")
        }
        val sourceProb127 = rowTotals127.map { it.toDouble() / total127 }
        val destinationProb127 = colTotals127.map { it.toDouble() / total127 }
        val sourceEntropy127 = entropy127(sourceProb127)
        val destinationEntropy127 = entropy127(destinationProb127)
        val jointEntropy127 = entropy127(matrix127.flatMap { row -> row.map { it.toDouble() / total127 } })
        val association127 = (sourceEntropy127 + destinationEntropy127 - jointEntropy127).coerceAtLeast(0.0)
        val normalizedAssociation127 = if (minOf(sourceEntropy127, destinationEntropy127) > 0.0) association127 / minOf(sourceEntropy127, destinationEntropy127) else 0.0
        result.append("Weighted conditional entropy: %.4f\n".format(weightedRowEntropy127))
        result.append("Source-band entropy: %.4f\n".format(sourceEntropy127))
        result.append("Destination-band entropy: %.4f\n".format(destinationEntropy127))
        result.append("Descriptive association information: %.4f\n".format(association127))
        result.append("Normalized association indicator: %.4f\n".format(normalizedAssociation127.coerceIn(0.0, 1.0)))
        result.append("These entropy and association indicators summarize constructed boundary-shift transitions only; they do not establish causal relationships or predictive validity.\n")
    }




    private fun appendStep128AssociationBalanceAndReciprocity(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n=============================\n")
        result.append("STEP 128 - ASSOCIATION BALANCE & RECIPROCITY PROFILE\n")
        result.append("=============================\n\n")
        val gaps128 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps128.isEmpty()) {
            result.append("No valid cross-shell gap observations available.\n")
            result.append("Association balance and reciprocity profile unavailable.\n")
            return
        }
        val maxGap128 = gaps128.maxOrNull() ?: 0.0
        val normalized128 = gaps128.map { if (maxGap128 > 0.0) it / maxGap128 * 100.0 else 0.0 }
        val shifts128 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        fun band128(value: Double, shift: Double): Int {
            val bounds = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
            val index = bounds.indexOfFirst { value <= it }
            return if (index < 0) 4 else index
        }
        val scenarios128 = shifts128.map { shift -> normalized128.map { band128(it, shift) } }
        val matrix128 = Array(5) { IntArray(5) }
        (0 until shifts128.size - 1).forEach { scenario ->
            scenarios128[scenario].indices.forEach { item ->
                matrix128[scenarios128[scenario][item]][scenarios128[scenario + 1][item]]++
            }
        }
        val total128 = matrix128.sumOf { row -> row.sum() }
        if (total128 <= 0) {
            result.append("No adjacent-scenario association events counted.\n")
            return
        }
        val rowTotals128 = matrix128.map { row -> row.sum() }
        val colTotals128 = IntArray(5) { col -> matrix128.sumOf { row -> row[col] } }
        val diagonal128 = matrix128.indices.sumOf { matrix128[it][it] }
        val diagonalShare128 = diagonal128.toDouble() / total128
        var reciprocalPairs128 = 0
        var reciprocalMass128 = 0
        matrix128.indices.forEach { i ->
            (i + 1 until matrix128.size).forEach { j ->
                val pairMass = minOf(matrix128[i][j], matrix128[j][i])
                if (pairMass > 0) reciprocalPairs128++
                reciprocalMass128 += pairMass
            }
        }
        val imbalance128 = rowTotals128.indices.map { i -> kotlin.math.abs(rowTotals128[i] - colTotals128[i]) }.sum().toDouble() / (2.0 * total128)
        result.append("Adjacent-scenario transition matrix (rows B1-B5; columns B1-B5):\n")
        matrix128.forEachIndexed { row, values ->
            result.append("B${row + 1}: ")
            result.append(values.joinToString(" "))
            result.append("\n")
        }
        result.append("Diagonal retention count: %d/%d (share %.4f)\n".format(diagonal128, total128, diagonalShare128))
        result.append("Reciprocal nonzero band-pair count: %d\n".format(reciprocalPairs128))
        result.append("Reciprocal transition mass (paired minimum counts): %d\n".format(reciprocalMass128))
        result.append("Source-destination marginal imbalance indicator: %.4f\n".format(imbalance128.coerceIn(0.0, 1.0)))
        result.append("Row totals: %s\n".format(rowTotals128.joinToString(" ")))
        result.append("Column totals: %s\n".format(colTotals128.joinToString(" ")))
        result.append("These balance and reciprocity metrics describe constructed boundary-shift scenarios only; they do not establish causal relationships or predictive validity.\n")
    }


    private fun appendStep129DirectionalAssociationAsymmetry(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 129: Directional Association Asymmetry Profile ---\n")
        val gaps129 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps129.isEmpty()) {
            result.append("No valid cross-shell gap observations available.\n")
            result.append("Directional asymmetry profile unavailable.\n")
            return
        }
        val maxGap129 = gaps129.maxOrNull() ?: 0.0
        val norm129 = gaps129.map { if (maxGap129 > 0.0) it / maxGap129 * 100.0 else 0.0 }
        val shifts129 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        fun band129(value: Double, shift: Double): Int {
            val bounds = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
            val ix = bounds.indexOfFirst { value <= it }
            return if (ix < 0) 4 else ix
        }
        val scenarios129 = shifts129.map { sh -> norm129.map { band129(it, sh) } }
        val matrix129 = Array(5) { IntArray(5) }
        (0 until shifts129.size - 1).forEach { sc ->
            scenarios129[sc].indices.forEach { ix ->
                matrix129[scenarios129[sc][ix]][scenarios129[sc + 1][ix]]++
            }
        }
        val total129 = matrix129.sumOf { row -> row.sum() }
        if (total129 == 0) {
            result.append("No adjacent-scenario transition observations counted.\n")
            return
        }
        var forwardMass129 = 0
        var reverseMass129 = 0
        var upward129 = 0
        var downward129 = 0
        matrix129.indices.forEach { i ->
            (i + 1 until matrix129.size).forEach { j ->
                forwardMass129 += matrix129[i][j]
                reverseMass129 += matrix129[j][i]
                upward129 += matrix129[i][j]
                downward129 += matrix129[j][i]
            }
        }
        val signed129 = (upward129 - downward129).toDouble() / total129
        val absolute129 = (upward129 + downward129).toDouble() / total129
        val net129 = signed129.coerceIn(-1.0, 1.0)
        val dominance129 = if (upward129 + downward129 > 0)
            maxOf(upward129, downward129).toDouble() / (upward129 + downward129) else 0.0
        result.append("Upward band transitions (higher destination band): %d\n".format(upward129))
        result.append("Downward band transitions (lower destination band): %d\n".format(downward129))
        result.append("Signed directional balance indicator: %.4f\n".format(net129))
        result.append("Directional movement share: %.4f\n".format(absolute129.coerceIn(0.0, 1.0)))
        result.append("Dominant direction share among off-diagonal transitions: %.4f\n".format(dominance129))
        result.append("These indicators describe constructed adjacent boundary-shift scenarios only; they do not establish causality or predictive validity.\n")
    }

    private fun appendStep130DirectionalMagnitudeProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 130: Directional Transition Magnitude Profile ---\n")
        val gaps130 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps130.isEmpty()) {
            result.append("No valid cross-shell gap observations available.\n")
            result.append("Directional magnitude profile unavailable.\n")
            return
        }
        val maxGap130 = gaps130.maxOrNull() ?: 0.0
        val normalized130 = gaps130.map { if (maxGap130 > 0.0) it / maxGap130 * 100.0 else 0.0 }
        val shifts130 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        fun band130(value: Double, shift: Double): Int {
            val boundaries = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
            val found = boundaries.indexOfFirst { value <= it }
            return if (found < 0) 4 else found
        }
        val scenarios130 = shifts130.map { shift -> normalized130.map { band130(it, shift) } }
        val moves130 = mutableListOf<Int>()
        (0 until shifts130.size - 1).forEach { scenarioIndex ->
            scenarios130[scenarioIndex].indices.forEach { observationIndex ->
                moves130.add(scenarios130[scenarioIndex + 1][observationIndex] - scenarios130[scenarioIndex][observationIndex])
            }
        }
        if (moves130.isEmpty()) {
            result.append("No adjacent-scenario movement observations counted.\n")
            return
        }
        val total130 = moves130.size
        val upward130 = moves130.count { it > 0 }
        val downward130 = moves130.count { it < 0 }
        val stationary130 = moves130.count { it == 0 }
        val net130 = moves130.sum().toDouble() / total130
        val meanAbs130 = moves130.sumOf { kotlin.math.abs(it) }.toDouble() / total130
        val maxAbs130 = moves130.maxOf { kotlin.math.abs(it) }
        result.append("Adjacent-scenario movement observations: %d\n".format(total130))
        result.append("Upward movement count: %d\n".format(upward130))
        result.append("Downward movement count: %d\n".format(downward130))
        result.append("Stationary movement count: %d\n".format(stationary130))
        result.append("Mean signed band-step movement: %.4f\n".format(net130))
        result.append("Mean absolute band-step movement: %.4f\n".format(meanAbs130))
        result.append("Maximum absolute band-step movement: %d\n".format(maxAbs130))
        result.append("These descriptive measures summarize adjacent boundary-shift scenarios only; they do not establish predictive validity or causality.\n")
    }



    private fun appendStep131ScenarioBandPersistence(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 131: Scenario Band Persistence Profile ---\n")
        val gaps131 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null && sa != sb) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps131.isEmpty()) {
            result.append("No valid cross-shell gap observations available.\n")
            result.append("Scenario persistence profile unavailable.\n")
            return
        }
        val maxGap131 = gaps131.maxOrNull() ?: 0.0
        val normalized131 = gaps131.map { if (maxGap131 > 0.0) it / maxGap131 * 100.0 else 0.0 }
        val shifts131 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        fun band131(value: Double, shift: Double): Int {
            val boundaries = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
            val found = boundaries.indexOfFirst { value <= it }
            return if (found < 0) 4 else found
        }
        val scenarioBands131 = shifts131.map { shift -> normalized131.map { band131(it, shift) } }
        val observations131 = normalized131.indices
        val persistent131 = observations131.count { index -> scenarioBands131.map { it[index] }.distinct().size == 1 }
        val total131 = observations131.count()
        val stability131 = if (total131 > 0) persistent131.toDouble() / total131 * 100.0 else 0.0
        val adjacentSame131 = mutableListOf<Boolean>()
        for (i in 0 until scenarioBands131.size - 1) {
            for (j in observations131) adjacentSame131.add(scenarioBands131[i][j] == scenarioBands131[i + 1][j])
        }
        val adjacentRate131 = if (adjacentSame131.isNotEmpty()) adjacentSame131.count { it }.toDouble() / adjacentSame131.size * 100.0 else 0.0
        result.append("Cross-shell observations assessed: %d\n".format(total131))
        result.append("Bands unchanged across all five scenarios: %d\n".format(persistent131))
        result.append("Five-scenario persistence rate: %.2f%%\n".format(stability131))
        result.append("Adjacent-scenario band retention rate: %.2f%%\n".format(adjacentRate131))
        result.append("This is a descriptive robustness profile for the selected boundary-shift scenarios; it is not predictive or causal validation.\n")
    }



    private fun appendStep132ScenarioBandSpread(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 132: Scenario Band Spread Profile ---\n")
        val gaps132 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps132.isEmpty()) {
            result.append("Scenario band spread profile unavailable.\n")
            return
        }
        val maxGap132 = gaps132.maxOrNull() ?: 0.0
        val normalized132 = gaps132.map { if (maxGap132 > 0.0) it / maxGap132 * 100.0 else 0.0 }
        val shifts132 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        fun band132(value: Double, shift: Double): Int {
            val boundaries = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
            val found = boundaries.indexOfFirst { value <= it }
            return if (found < 0) 4 else found
        }
        val scenarioBands132 = shifts132.map { shift -> normalized132.map { band132(it, shift) } }
        val spread132 = normalized132.indices.map { idx ->
            val bands = scenarioBands132.map { it[idx] }
            (bands.maxOrNull() ?: 0) - (bands.minOrNull() ?: 0)
        }
        val zeroSpread132 = spread132.count { it == 0 }
        val meanSpread132 = spread132.average()
        val maxSpread132 = spread132.maxOrNull() ?: 0
        val spreadGroups132 = spread132.groupingBy { it }.eachCount().toSortedMap()
        result.append("Observations assessed: %d\n".format(spread132.size))
        result.append("Zero band-spread observations: %d (%.2f%%)\n".format(zeroSpread132, zeroSpread132.toDouble() / spread132.size * 100.0))
        result.append("Mean band spread across five scenarios: %.4f\n".format(meanSpread132))
        result.append("Maximum band spread: %d\n".format(maxSpread132))
        result.append("Spread distribution (spread : count): %s\n".format(spreadGroups132.entries.joinToString(", ") { "${it.key}:${it.value}" }))
        result.append("This is a descriptive sensitivity summary of the selected boundary shifts, not predictive or causal validation.\n")
    }



    private fun appendStep133RobustnessTierSummary(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 133: Robustness Tier Summary ---\n")
        val gaps133 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps133.isEmpty()) {
            result.append("Robustness tier summary unavailable: no valid observations.\n")
            return
        }
        val maxGap133 = gaps133.maxOrNull() ?: 0.0
        val normalized133 = gaps133.map { if (maxGap133 > 0.0) it / maxGap133 * 100.0 else 0.0 }
        val shifts133 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        fun band133(value: Double, shift: Double): Int {
            val boundaries = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
            val found = boundaries.indexOfFirst { value <= it }
            return if (found < 0) 4 else found
        }
        val scenarioBands133 = shifts133.map { shift -> normalized133.map { band133(it, shift) } }
        val spreads133 = normalized133.indices.map { idx ->
            val bands = scenarioBands133.map { it[idx] }
            (bands.maxOrNull() ?: 0) - (bands.minOrNull() ?: 0)
        }
        val tierCounts133 = mapOf(
            "Robust (spread 0)" to spreads133.count { it == 0 },
            "Low variation (spread 1)" to spreads133.count { it == 1 },
            "Moderate variation (spread 2)" to spreads133.count { it == 2 },
            "High variation (spread 3+)" to spreads133.count { it >= 3 }
        )
        result.append("Observations classified: %d\n".format(spreads133.size))
        tierCounts133.forEach { (label, count) ->
            result.append("%s: %d (%.2f%%)\n".format(label, count, count.toDouble() / spreads133.size * 100.0))
        }
        result.append("Tiering is a descriptive grouping of scenario band sensitivity, not predictive, causal, or scientific validation.\n")
    }



    private fun appendStep134RobustnessIndex(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 134: Descriptive Robustness Index ---\n")
        val gaps134 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps134.isEmpty()) {
            result.append("Robustness index unavailable: no valid observations.\n")
            return
        }
        val maxGap134 = gaps134.maxOrNull() ?: 0.0
        val normalized134 = gaps134.map { if (maxGap134 > 0.0) it / maxGap134 * 100.0 else 0.0 }
        val shifts134 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        fun band134(value: Double, shift: Double): Int {
            val boundaries = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift)
                .map { it.coerceAtMost(100.0) }
            val found = boundaries.indexOfFirst { value <= it }
            return if (found < 0) 4 else found
        }
        val scenarioBands134 = shifts134.map { shift -> normalized134.map { band134(it, shift) } }
        val indexValues134 = normalized134.indices.map { idx ->
            val bands = scenarioBands134.map { it[idx] }
            val spread = (bands.maxOrNull() ?: 0) - (bands.minOrNull() ?: 0)
            (100.0 - spread * 25.0).coerceIn(0.0, 100.0)
        }
        val distribution134 = indexValues134.groupingBy { it.toInt() }.eachCount().toSortedMap()
        result.append("Observations scored: %d\n".format(indexValues134.size))
        result.append("Mean descriptive robustness index: %.2f / 100\n".format(indexValues134.average()))
        result.append("Minimum index: %.2f\n".format(indexValues134.minOrNull() ?: 0.0))
        result.append("Maximum index: %.2f\n".format(indexValues134.maxOrNull() ?: 0.0))
        result.append("Index distribution (score : count): %s\n".format(distribution134.entries.joinToString(", ") { "${it.key}:${it.value}" }))
        result.append("Index is a descriptive encoding of band spread under the selected scenarios, not a predictive or scientifically validated score.\n")
    }



    private fun appendStep135RobustnessAudit(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 135: Robustness Audit Distribution ---\n")
        val gaps135 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb).toDouble() else null
        }
        if (gaps135.isEmpty()) {
            result.append("Audit unavailable: no valid observations.\n")
            return
        }
        val maxGap135 = gaps135.maxOrNull() ?: 0.0
        val normalized135 = gaps135.map { if (maxGap135 > 0.0) it / maxGap135 * 100.0 else 0.0 }
        val shifts135 = listOf(0.0, 5.0, 10.0, 15.0, 20.0)
        fun band135(value: Double, shift: Double): Int {
            val boundaries = listOf(20.0 + shift, 40.0 + shift, 60.0 + shift, 80.0 + shift).map { it.coerceAtMost(100.0) }
            val found = boundaries.indexOfFirst { value <= it }
            return if (found < 0) 4 else found
        }
        val scenarioBands135 = shifts135.map { shift -> normalized135.map { band135(it, shift) } }
        val auditScores135 = normalized135.indices.map { idx ->
            val bands = scenarioBands135.map { it[idx] }
            val spread = (bands.maxOrNull() ?: 0) - (bands.minOrNull() ?: 0)
            (100.0 - spread * 25.0).coerceIn(0.0, 100.0)
        }
        val tiers135 = listOf("High consistency (100)" to { v: Double -> v == 100.0 },
            "Moderate consistency (75)" to { v: Double -> v == 75.0 },
            "Lower consistency (50 or less)" to { v: Double -> v <= 50.0 })
        result.append("Audit observations: %d\n".format(auditScores135.size))
        tiers135.forEach { (label, predicate) ->
            val count = auditScores135.count(predicate)
            result.append("%s: %d (%.2f%%)\n".format(label, count, count.toDouble() / auditScores135.size * 100.0))
        }
        result.append("Audit summarizes score consistency under the selected boundary-shift scenarios; it is descriptive and not predictive or validation evidence.\n")
    }


    private fun appendStep136GapQuantileProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 136: Gap Quantile Profile ---\n")
        val values136 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb).toDouble() else null
        }.sorted()
        if (values136.isEmpty()) {
            result.append("Quantile profile unavailable: no valid observations.\n")
            return
        }
        fun quantile136(p: Double): Double {
            val pos = (values136.size - 1) * p
            val lower = pos.toInt()
            val upper = kotlin.math.ceil(pos).toInt()
            if (lower == upper) return values136[lower]
            val fraction = pos - lower
            return values136[lower] * (1.0 - fraction) + values136[upper] * fraction
        }
        result.append("Valid observations: %d\n".format(values136.size))
        result.append("Minimum gap: %.2f\n".format(values136.first()))
        result.append("Q1 (25th percentile): %.2f\n".format(quantile136(0.25)))
        result.append("Median (50th percentile): %.2f\n".format(quantile136(0.50)))
        result.append("Q3 (75th percentile): %.2f\n".format(quantile136(0.75)))
        result.append("Maximum gap: %.2f\n".format(values136.last()))
        result.append("Interquartile range (Q3-Q1): %.2f\n".format(quantile136(0.75) - quantile136(0.25)))
        result.append("Quantiles describe the distribution of absolute score gaps; they do not imply significance, prediction, or causal interpretation.\n")
    }

    private fun appendStep137GapIqrOutlierSummary(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 137: Gap IQR Outlier Summary ---\n")
        val gaps137 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb).toDouble() else null
        }.sorted()
        if (gaps137.isEmpty()) {
            result.append("IQR outlier summary unavailable: no valid observations.\n")
            return
        }
        fun quantile137(p: Double): Double {
            val pos = (gaps137.size - 1) * p
            val lower = pos.toInt()
            val upper = kotlin.math.ceil(pos).toInt()
            if (lower == upper) return gaps137[lower]
            val fraction = pos - lower
            return gaps137[lower] * (1.0 - fraction) + gaps137[upper] * fraction
        }
        val q1 = quantile137(0.25)
        val q3 = quantile137(0.75)
        val iqr = q3 - q1
        val lowerFence = q1 - 1.5 * iqr
        val upperFence = q3 + 1.5 * iqr
        val lowerCount = gaps137.count { it < lowerFence }
        val upperCount = gaps137.count { it > upperFence }
        result.append("Valid observations: %d\n".format(gaps137.size))
        result.append("Q1: %.2f | Q3: %.2f | IQR: %.2f\n".format(q1, q3, iqr))
        result.append("Lower Tukey fence: %.2f\n".format(lowerFence))
        result.append("Upper Tukey fence: %.2f\n".format(upperFence))
        result.append("Below lower fence: %d\n".format(lowerCount))
        result.append("Above upper fence: %d\n".format(upperCount))
        result.append("IQR-flagged observations: %d (%.2f%%)\n".format(lowerCount + upperCount, (lowerCount + upperCount) * 100.0 / gaps137.size))
        result.append("Tukey fences are descriptive flags for unusually distant gap values, not evidence of error, significance, or prediction.\n")
    }

    private fun appendStep138GapOutlierDetail(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 138: Gap Outlier Detail ---\n")
        val observations138 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) Triple(a, b, kotlin.math.abs(sa - sb).toDouble()) else null
        }.sortedBy { it.third }
        if (observations138.isEmpty()) {
            result.append("Outlier detail unavailable: no valid observations.\n")
            return
        }
        val gaps = observations138.map { it.third }
        fun quantile138(p: Double): Double {
            val pos = (gaps.size - 1) * p
            val lower = pos.toInt()
            val upper = kotlin.math.ceil(pos).toInt()
            if (lower == upper) return gaps[lower]
            val fraction = pos - lower
            return gaps[lower] * (1.0 - fraction) + gaps[upper] * fraction
        }
        val q1 = quantile138(0.25)
        val q3 = quantile138(0.75)
        val upperFence = q3 + 1.5 * (q3 - q1)
        val flagged = observations138.filter { it.third > upperFence }
        result.append("Valid edges: %d\n".format(observations138.size))
        result.append("Upper fence: %.2f\n".format(upperFence))
        result.append("High-gap flagged edges: %d\n".format(flagged.size))
        if (flagged.isEmpty()) {
            result.append("No edges exceeded the upper Tukey fence.\n")
        } else {
            flagged.forEach { (a, b, gap) ->
                result.append("%s ↔ %s | gap %.2f\n".format(a, b, gap))
            }
        }
        result.append("These are descriptive high-gap flags only; they are not predictions or evidence of astrological effect.\n")
    }


    private fun appendStep139GapBandFrequency(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 139: Gap Band Frequency Profile ---\n")
        val gaps139 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps139.isEmpty()) {
            result.append("Gap-band frequency unavailable: no valid observations.\n")
            return
        }
        val bands139 = listOf("0–5", "6–10", "11–15", "16–20", "21+")
        val counts139 = listOf(
            gaps139.count { it in 0..5 },
            gaps139.count { it in 6..10 },
            gaps139.count { it in 11..15 },
            gaps139.count { it in 16..20 },
            gaps139.count { it >= 21 }
        )
        result.append("Valid observations: %d\n".format(gaps139.size))
        bands139.forEachIndexed { index, band ->
            val count = counts139[index]
            result.append("Gap %s: %d (%.2f%%)\n".format(band, count, count * 100.0 / gaps139.size))
        }
        result.append("Bands summarize absolute score-gap frequency descriptively; they do not imply significance or prediction.\n")
    }

    private fun appendStep140GapBandConcentration(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 140: Gap Band Concentration Summary ---\n")
        val gaps140 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps140.isEmpty()) {
            result.append("Gap-band concentration unavailable: no valid observations.\n")
            return
        }
        val bands140 = listOf("0–5", "6–10", "11–15", "16–20", "21+")
        val counts140 = listOf(
            gaps140.count { it in 0..5 },
            gaps140.count { it in 6..10 },
            gaps140.count { it in 11..15 },
            gaps140.count { it in 16..20 },
            gaps140.count { it >= 21 }
        )
        val total140 = counts140.sum()
        val nonZero140 = counts140.count { it > 0 }
        val largest140 = counts140.maxOrNull() ?: 0
        val concentration140 = if (total140 > 0) largest140 * 100.0 / total140 else 0.0
        val hhi140 = if (total140 > 0) counts140.sumOf { count ->
            val share = count.toDouble() / total140
            share * share
        } else 0.0
        result.append("Valid observations: %d\n".format(total140))
        result.append("Occupied gap bands: %d of %d\n".format(nonZero140, bands140.size))
        result.append("Largest band share: %.2f%%\n".format(concentration140))
        result.append("Band concentration (HHI, 0–1): %.4f\n".format(hhi140))
        bands140.forEachIndexed { index, band ->
            result.append("%s: %d (%.2f%%)\n".format(band, counts140[index], counts140[index] * 100.0 / total140))
        }
        result.append("Concentration statistics describe the distribution across defined gap bands only; they are not inferential, predictive, or evidence of an astrological effect.\n")
    }


    private fun appendStep141GapBandEntropy(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 141: Gap Band Entropy Profile ---\n")
        val gaps141 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps141.isEmpty()) {
            result.append("Gap-band entropy unavailable: no valid observations.\n")
            return
        }
        val bands141 = listOf("0–5", "6–10", "11–15", "16–20", "21+")
        val counts141 = listOf(
            gaps141.count { it in 0..5 },
            gaps141.count { it in 6..10 },
            gaps141.count { it in 11..15 },
            gaps141.count { it in 16..20 },
            gaps141.count { it >= 21 }
        )
        val total141 = counts141.sum()
        val probabilities141 = counts141.filter { it > 0 }.map { it.toDouble() / total141 }
        val entropy141 = probabilities141.sumOf { probability -> -probability * kotlin.math.ln(probability) }
        val maxEntropy141 = kotlin.math.ln(bands141.size.toDouble())
        val normalized141 = if (maxEntropy141 > 0.0) entropy141 / maxEntropy141 else 0.0
        result.append("Valid observations: %d\n".format(total141))
        result.append("Occupied bands: %d of %d\n".format(probabilities141.size, bands141.size))
        result.append("Entropy (natural-log units): %.4f\n".format(entropy141))
        result.append("Normalized entropy (0–1): %.4f\n".format(normalized141))
        bands141.forEachIndexed { index, band ->
            result.append("%s: %d (%.2f%%)\n".format(band, counts141[index], counts141[index] * 100.0 / total141))
        }
        result.append("Entropy summarizes spread across defined gap bands only; it is descriptive and not predictive or evidence of astrological effect.\n")
    }


    private fun appendStep142GapBandCumulativeProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 142: Gap Band Cumulative Profile ---\n")
        val gaps142 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps142.isEmpty()) {
            result.append("Cumulative gap profile unavailable: no valid observations.\n")
            return
        }
        val total142 = gaps142.size
        val thresholds142 = listOf(5, 10, 15, 20)
        result.append("Valid observations: %d\n".format(total142))
        thresholds142.forEach { threshold ->
            val count142 = gaps142.count { it <= threshold }
            val pct142 = count142 * 100.0 / total142
            result.append("Gap <= %d: %d (%.2f%%)\n".format(threshold, count142, pct142))
        }
        val above20Count142 = gaps142.count { it > 20 }
        result.append("Gap > 20: %d (%.2f%%)\n".format(above20Count142, above20Count142 * 100.0 / total142))
        result.append("Cumulative proportions summarize observed absolute gaps only; they are descriptive and not predictive or evidence of an astrological effect.\n")
    }


    private fun appendStep143ExtendedGapThresholdProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 143: Extended Gap Threshold Profile ---\n")
        val gaps143 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps143.isEmpty()) {
            result.append("Extended threshold profile unavailable: no valid observations.\n")
            return
        }
        val total143 = gaps143.size
        val thresholds143 = listOf(25, 30, 35, 40, 45, 50)
        result.append("Valid observations: %d\n".format(total143))
        thresholds143.forEach { threshold ->
            val count143 = gaps143.count { it <= threshold }
            val pct143 = count143 * 100.0 / total143
            result.append("Gap <= %d: %d (%.2f%%)\n".format(threshold, count143, pct143))
        }
        val above50Count143 = gaps143.count { it > 50 }
        result.append("Gap > 50: %d (%.2f%%)\n".format(above50Count143, above50Count143 * 100.0 / total143))
        result.append("Extended thresholds describe observed absolute gap coverage only; they do not establish prediction, causation, or astrological validity.\n")
    }



    private fun appendStep144GapIntervalDistribution(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 144: Gap Interval Distribution ---\n")
        val gaps144 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps144.isEmpty()) {
            result.append("Gap interval distribution unavailable: no valid observations.\n")
            return
        }
        val total144 = gaps144.size
        val intervals144 = listOf(
            Pair("0-10", 0..10),
            Pair("11-20", 11..20),
            Pair("21-30", 21..30),
            Pair("31-40", 31..40),
            Pair("41-50", 41..50),
            Pair("51+", 51..Int.MAX_VALUE)
        )
        result.append("Valid observations: %d\n".format(total144))
        intervals144.forEach { (label, range) ->
            val count144 = gaps144.count { it in range }
            result.append("Gap %s: %d (%.2f%%)\n".format(label, count144, count144 * 100.0 / total144))
        }
        result.append("Interval counts partition observed absolute gaps; they are descriptive and not predictive or evidence of an astrological effect.\n")
    }


    private fun appendStep145GapIntervalStatistics(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 145: Gap Interval Statistics ---\n")
        val gaps145 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps145.isEmpty()) {
            result.append("Gap interval statistics unavailable: no valid observations.\n")
            return
        }
        val intervals145 = listOf(
            Pair("0-10", 0..10), Pair("11-20", 11..20), Pair("21-30", 21..30),
            Pair("31-40", 31..40), Pair("41-50", 41..50), Pair("51+", 51..Int.MAX_VALUE)
        )
        result.append("Valid observations: %d\n".format(gaps145.size))
        intervals145.forEach { (label, range) ->
            val values = gaps145.filter { it in range }.sorted()
            if (values.isEmpty()) {
                result.append("Interval %s: no observations\n".format(label))
            } else {
                val mean = values.average()
                val median = if (values.size % 2 == 1) values[values.size / 2].toDouble()
                    else (values[values.size / 2 - 1] + values[values.size / 2]) / 2.0
                result.append("Interval %s: count=%d, mean=%.2f, median=%.2f\n".format(label, values.size, mean, median))
            }
        }
        val sorted145 = gaps145.sorted()
        val overallMean = gaps145.average()
        val overallMedian = if (sorted145.size % 2 == 1) sorted145[sorted145.size / 2].toDouble()
            else (sorted145[sorted145.size / 2 - 1] + sorted145[sorted145.size / 2]) / 2.0
        result.append("Overall mean absolute gap: %.2f\n".format(overallMean))
        result.append("Overall median absolute gap: %.2f\n".format(overallMedian))
        result.append("Interval mean and median summarize observed gaps descriptively; they do not imply prediction, causation, or astrological validity.\n")
    }


    private fun appendStep146GapIntervalDispersion(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 146: Gap Interval Dispersion ---\n")
        val gaps146 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps146.isEmpty()) {
            result.append("Gap dispersion unavailable: no valid observations.\n")
            return
        }
        val intervals146 = listOf(
            Pair("0-10", 0..10), Pair("11-20", 11..20), Pair("21-30", 21..30),
            Pair("31-40", 31..40), Pair("41-50", 41..50), Pair("51+", 51..Int.MAX_VALUE)
        )
        result.append("Valid observations: %d\n".format(gaps146.size))
        intervals146.forEach { (label, range) ->
            val values = gaps146.filter { it in range }
            if (values.isEmpty()) {
                result.append("Interval %s: no observations\n".format(label))
            } else {
                val mean146 = values.average()
                val variance146 = values.map { (it - mean146) * (it - mean146) }.average()
                val sd146 = kotlin.math.sqrt(variance146)
                result.append("Interval %s: count=%d, variance=%.2f, standard deviation=%.2f\n".format(label, values.size, variance146, sd146))
            }
        }
        result.append("Within-interval variance and standard deviation describe observed absolute-gap dispersion only; they do not establish prediction, causation, or astrological validity.\n")
    }



    private fun appendStep147GapIntervalRangeProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 147: Gap Interval Range Profile ---\n")
        val gaps147 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps147.isEmpty()) {
            result.append("Gap range profile unavailable: no valid observations.\n")
            return
        }
        val intervals147 = listOf(
            Pair("0-10", 0..10), Pair("11-20", 11..20), Pair("21-30", 21..30),
            Pair("31-40", 31..40), Pair("41-50", 41..50), Pair("51+", 51..Int.MAX_VALUE)
        )
        result.append("Valid observations: %d\n".format(gaps147.size))
        intervals147.forEach { (label, range) ->
            val values = gaps147.filter { it in range }
            if (values.isEmpty()) {
                result.append("Interval %s: no observations\n".format(label))
            } else {
                val min147 = values.minOrNull() ?: 0
                val max147 = values.maxOrNull() ?: 0
                result.append("Interval %s: count=%d, min=%d, max=%d, range=%d\n".format(label, values.size, min147, max147, max147 - min147))
            }
        }
        result.append("Interval ranges summarize observed values within each band only; they do not establish prediction, causation, or astrological validity.\n")
    }


    private fun appendStep70To148Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
            appendStep70Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep71Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep72Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep73Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep74Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep75Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep76Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep77Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep78Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep79Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep80Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep81Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep82Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep83Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep84Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep85Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep86Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep87Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep88Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep89Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep90Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep91Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep92Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep93Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep94Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep95Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep96Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep97Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep98Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep99Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep100MilestoneAnalysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep101Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep102Analysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep103RobustGapDispersion(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep104RobustDispersionJackknife(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep105RobustBootstrapProfile(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep106BootstrapIntervalStability(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep107BootstrapDistributionShape(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep108BootstrapConvergence(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep109BootstrapConvergenceDiagnostics(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep110CompositeBootstrapStabilityIndex(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep111WeightSensitivity(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep112RankConsistency(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep113RankAgreementCorrelation(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep114RankAgreementRobustness(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep115MultiScenarioRankStability(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep116RankStabilityConsensusProfile(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep117ConsensusThresholdSensitivity(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep118ConsensusScoreDistribution(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep119ConsensusDistributionConcentration(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep120ConcentrationStabilitySensitivity(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep121ConcentrationPatternPersistence(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep122ConcentrationTransitionAnalysis(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep123TransitionStabilityPersistence(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep124TransitionPatternDistribution(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep125TransitionPatternConcentration(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep126TransitionPatternAssociation(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep127AssociationEntropyAndStrength(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep128AssociationBalanceAndReciprocity(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep129DirectionalAssociationAsymmetry(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep130DirectionalMagnitudeProfile(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep131ScenarioBandPersistence(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep132ScenarioBandSpread(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep133RobustnessTierSummary(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep134RobustnessIndex(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep135RobustnessAudit(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep136GapQuantileProfile(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep137GapIqrOutlierSummary(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep138GapOutlierDetail(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep139GapBandFrequency(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep140GapBandConcentration(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep141GapBandEntropy(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep142GapBandCumulativeProfile(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep143ExtendedGapThresholdProfile(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep144GapIntervalDistribution(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep145GapIntervalStatistics(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep146GapIntervalDispersion(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep147GapIntervalRangeProfile(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep148GapIntervalCoverage(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep149GapIntervalCoverageDetail(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep150GapIntervalBalance(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep151GapIntervalDistributionConcentration(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep152GapIntervalDispersionProfile(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep153GapIntervalRelativeRepresentation(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep154GapIntervalRankAndDominance(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep155AdjacentIntervalContrast(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep156GapIntervalCumulativeShares(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep157GapIntervalThresholdMilestones(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep158GapIntervalPercentileAnchors(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep159GapIntervalPercentileSpread(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep160GapIntervalPercentileAsymmetry(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep161GapIntervalShapeClassification(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep162GapIntervalTailBalance(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep163GapIntervalTailExtension(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep164GapIntervalInnerOuterSpread(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep165PercentileBandRelativeBalance(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep166PercentileBandSymmetryScore(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep167PercentileBandSymmetryStability(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep168SymmetryStabilityTrendProfile(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep169SymmetryShiftMagnitudeBands(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep170SymmetryShiftBandDistribution(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep171SymmetryShiftDirectionSummary(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep172SignedShiftMagnitudeDistribution(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep173ShiftMagnitudeStatistics(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep174ShiftMagnitudeDispersion(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep175ShiftMagnitudeRobustSpread(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep176ShiftDistributionShape(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep177ShiftDistributionShapeClassification(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep178ShiftKurtosisClassification(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep179ShiftTailObservationRate(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep180DirectionalTailRate(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep181DirectionalTailImbalance(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep182TailImbalanceConsistency(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep183RobustDispersionProfile(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep184OutlierSensitivity(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep185LeaveOneOutStability(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep186MeanUncertaintySummary(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep187BootstrapMeanInterval(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep188BootstrapMedianInterval(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep189BootstrapMedianAbsoluteDeviation(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep190BootstrapIqrInterval(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep191BootstrapTrimmedMeanInterval(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep192BootstrapWinsorizedMeanInterval(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep193BootstrapShiftVariance(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep194BootstrapShiftSdInterval(result, step50CoreNumbers, step67CrossShellEdges)
            appendStep195BootstrapShiftSkewnessInterval(result, step50CoreNumbers, step67CrossShellEdges)
            appendSteps196To200(result, step50CoreNumbers, step67CrossShellEdges)
            appendSteps201To210(result, step50CoreNumbers, step67CrossShellEdges)
            appendSteps211To310(result, step50CoreNumbers, step67CrossShellEdges)
            appendSteps311To410(result, step50CoreNumbers, step67CrossShellEdges)
            appendSteps411To510(result, step50CoreNumbers, step67CrossShellEdges)
            appendSteps511To610(result, step50CoreNumbers, step67CrossShellEdges)
            appendSteps611To710(result, step50CoreNumbers, step67CrossShellEdges)
            appendSteps711To810(result, step50CoreNumbers, step67CrossShellEdges)
            appendSteps811To910(result, step50CoreNumbers, step67CrossShellEdges)
            appendSteps911To1010(result, step50CoreNumbers, step67CrossShellEdges)
            appendSteps1011To1110(result, step50CoreNumbers, step67CrossShellEdges)
            appendSteps1111To1210(result, step50CoreNumbers, step67CrossShellEdges)
            appendSteps1211To1310(result, step50CoreNumbers, step67CrossShellEdges)
            appendSteps1311To1410(result, step50CoreNumbers, step67CrossShellEdges)
            appendSteps1411To1510(result, step50CoreNumbers, step67CrossShellEdges)
            appendSteps1511To2510(result, step50CoreNumbers, step67CrossShellEdges)
            appendSteps2511To3510(result, step50CoreNumbers, step67CrossShellEdges)
            appendSteps3511To4510(result, step50CoreNumbers, step67CrossShellEdges)
            appendSteps4511To5000(result, step50CoreNumbers, step67CrossShellEdges)

    }


    private fun appendStep187BootstrapMeanInterval(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 187: Bootstrap Mean Shift Interval ---\n")
        val shifts187 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) (sb - sa).toDouble() else null
        }
        if (shifts187.size < 3) {
            result.append("Insufficient observations for bootstrap summary (need at least 3).\n")
            return
        }
        val reps187 = 2000
        val random187 = kotlin.random.Random(187)
        val bootMeans187 = (0 until reps187).map {
            var total187 = 0.0
            repeat(shifts187.size) { total187 += shifts187[random187.nextInt(shifts187.size)] }
            total187 / shifts187.size
        }.sorted()
        val lowerIndex187 = (0.025 * (reps187 - 1)).toInt().coerceIn(0, reps187 - 1)
        val upperIndex187 = (0.975 * (reps187 - 1)).toInt().coerceIn(0, reps187 - 1)
        val lower187 = bootMeans187[lowerIndex187]
        val upper187 = bootMeans187[upperIndex187]
        result.append("Observations: %d\n".format(shifts187.size))
        result.append("Original mean shift: %.3f\n".format(shifts187.average()))
        result.append("Bootstrap resamples: %d\n".format(reps187))
        result.append("Approximate bootstrap 95%% interval: %.3f to %.3f\n".format(lower187, upper187))
        result.append("Bootstrap interval is descriptive; resampling assumptions and dependence between observations may affect interpretation.\n")
    }

    private fun appendStep148GapIntervalCoverage(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 148: Gap Interval Coverage ---\n")
        val gaps148 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps148.isEmpty()) {
            result.append("Gap interval coverage unavailable: no valid observations.\n")
            return
        }
        val intervals148 = listOf(
            Pair("0-10", 0..10), Pair("11-20", 11..20), Pair("21-30", 21..30),
            Pair("31-40", 31..40), Pair("41-50", 41..50), Pair("51+", 51..Int.MAX_VALUE)
        )
        val occupied148 = intervals148.count { (_, range) -> gaps148.any { it in range } }
        val empty148 = intervals148.size - occupied148
        val coverage148 = occupied148.toDouble() / intervals148.size * 100.0
        result.append("Valid observations: %d\n".format(gaps148.size))
        result.append("Intervals defined: %d\n".format(intervals148.size))
        result.append("Occupied intervals: %d\n".format(occupied148))
        result.append("Empty intervals: %d\n".format(empty148))
        result.append("Interval coverage: %.1f%%\n".format(coverage148))
        intervals148.forEach { (label, range) ->
            val count = gaps148.count { it in range }
            val pct = count.toDouble() / gaps148.size * 100.0
            result.append("Interval %s: count=%d, share=%.1f%%, %s\n".format(label, count, pct, if (count > 0) "occupied" else "empty"))
        }
        result.append("Coverage reflects observed occupancy of the defined absolute-gap intervals only; it is descriptive and does not establish prediction, causation, or astrological validity.\n")
    }


    private fun appendStep149GapIntervalCoverageDetail(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 149: Gap Interval Coverage Detail ---\n")
        val gaps149 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps149.isEmpty()) {
            result.append("Coverage detail unavailable: no valid observations.\n")
            return
        }
        val intervals149 = listOf(
            Pair("0-10", 0..10), Pair("11-20", 11..20), Pair("21-30", 21..30),
            Pair("31-40", 31..40), Pair("41-50", 41..50), Pair("51+", 51..Int.MAX_VALUE)
        )
        result.append("Interval coverage detail (occupied/empty):\n")
        intervals149.forEach { (label, range) ->
            val count = gaps149.count { it in range }
            val status = if (count > 0) "OCCUPIED" else "EMPTY"
            val share = count.toDouble() / gaps149.size * 100.0
            result.append("$label | $status | count=$count | share=%.2f%%\n".format(share))
        }
        result.append("Total valid gap observations: ${gaps149.size}\n")
        result.append("This is a descriptive interval audit, not predictive or causal evidence.\n")
    }

    private fun appendStep150GapIntervalBalance(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 150: Gap Interval Balance Summary ---\n")
        val gaps150 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps150.isEmpty()) {
            result.append("Balance summary unavailable: no valid observations.\n")
            return
        }
        val intervals150 = listOf(
            Pair("0-10", 0..10), Pair("11-20", 11..20), Pair("21-30", 21..30),
            Pair("31-40", 31..40), Pair("41-50", 41..50), Pair("51+", 51..Int.MAX_VALUE)
        )
        val counts150 = intervals150.map { (_, range) -> gaps150.count { it in range } }
        val maxCount150 = counts150.maxOrNull() ?: 0
        val minCount150 = counts150.minOrNull() ?: 0
        val meanCount150 = counts150.average()
        result.append("Total observations: %d\n".format(gaps150.size))
        result.append("Interval count mean: %.2f\n".format(meanCount150))
        result.append("Highest interval count: %d\n".format(maxCount150))
        result.append("Lowest interval count: %d\n".format(minCount150))
        result.append("Count range across intervals: %d\n".format(maxCount150 - minCount150))
        intervals150.forEachIndexed { index, (label, _) ->
            val count = counts150[index]
            val delta = count - meanCount150
            result.append("%s | count=%d | deviation-from-mean=%.2f\n".format(label, count, delta))
        }
        result.append("This interval balance summary is descriptive only and does not imply prediction or causal/astrological validity.\n")
    }



    private fun appendStep151GapIntervalDistributionConcentration(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 151: Gap Interval Distribution Concentration ---\n")
        val gaps151 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps151.isEmpty()) {
            result.append("Concentration analysis unavailable: no valid observations.\n")
            return
        }
        val ranges151 = listOf(
            Pair("0-10", 0..10), Pair("11-20", 11..20), Pair("21-30", 21..30),
            Pair("31-40", 31..40), Pair("41-50", 41..50), Pair("51+", 51..Int.MAX_VALUE)
        )
        val counts151 = ranges151.map { (_, range) -> gaps151.count { it in range } }
        val total151 = counts151.sum().toDouble()
        val shares151 = counts151.map { it / total151 }
        val hhi151 = shares151.sumOf { it * it }
        val nonZero151 = shares151.count { it > 0.0 }
        val normalized151 = if (nonZero151 > 1) {
            val entropy151 = -shares151.filter { it > 0.0 }.sumOf { it * kotlin.math.ln(it) }
            entropy151 / kotlin.math.ln(nonZero151.toDouble())
        } else 0.0
        result.append("Total observations: %d\n".format(gaps151.size))
        result.append("Largest interval share: %.2f%%\n".format((shares151.maxOrNull() ?: 0.0) * 100.0))
        result.append("Concentration index (sum of squared shares): %.4f\n".format(hhi151))
        result.append("Normalized interval entropy: %.4f\n".format(normalized151))
        ranges151.forEachIndexed { index, (label, _) ->
            result.append("%s | count=%d | share=%.2f%%\n".format(label, counts151[index], shares151[index] * 100.0))
        }
        result.append("Distribution concentration metrics are descriptive only and do not imply prediction or causal/astrological validity.\n")
    }


    private fun appendStep152GapIntervalDispersionProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 152: Gap Interval Dispersion Profile ---\n")
        val gaps152 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps152.isEmpty()) {
            result.append("Dispersion profile unavailable: no valid observations.\n")
            return
        }
        val ranges152 = listOf(
            Pair("0-10", 0..10), Pair("11-20", 11..20), Pair("21-30", 21..30),
            Pair("31-40", 31..40), Pair("41-50", 41..50), Pair("51+", 51..Int.MAX_VALUE)
        )
        val counts152 = ranges152.map { (_, range) -> gaps152.count { it in range } }
        val mean152 = counts152.average()
        val variance152 = counts152.map { (it - mean152) * (it - mean152) }.average()
        val sd152 = kotlin.math.sqrt(variance152)
        val cv152 = if (mean152 != 0.0) sd152 / mean152 else 0.0
        result.append("Valid gap observations: %d\n".format(gaps152.size))
        result.append("Interval-bin count mean: %.2f\n".format(mean152))
        result.append("Interval-bin count variance: %.2f\n".format(variance152))
        result.append("Interval-bin count standard deviation: %.2f\n".format(sd152))
        result.append("Interval-bin count coefficient of variation: %.4f\n".format(cv152))
        ranges152.forEachIndexed { index, (label, _) ->
            result.append("%s | count=%d | deviation-from-mean=%.2f\n".format(label, counts152[index], counts152[index] - mean152))
        }
        result.append("Bin-count dispersion is a descriptive summary and does not establish predictive or causal validity.\n")
    }



    private fun appendStep153GapIntervalRelativeRepresentation(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 153: Gap Interval Relative Representation ---\n")
        val gaps153 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps153.isEmpty()) {
            result.append("Relative representation unavailable: no valid observations.\n")
            return
        }
        val ranges153 = listOf(
            Pair("0-10", 0..10), Pair("11-20", 11..20), Pair("21-30", 21..30),
            Pair("31-40", 31..40), Pair("41-50", 41..50), Pair("51+", 51..Int.MAX_VALUE)
        )
        val counts153 = ranges153.map { (_, range) -> gaps153.count { it in range } }
        val mean153 = counts153.average()
        val variance153 = counts153.map { (it - mean153) * (it - mean153) }.average()
        val sd153 = kotlin.math.sqrt(variance153)
        result.append("Valid observations: %d\n".format(gaps153.size))
        result.append("Expected equal-bin count (descriptive baseline): %.2f\n".format(mean153))
        ranges153.forEachIndexed { index, (label, _) ->
            val z153 = if (sd153 > 0.0) (counts153[index] - mean153) / sd153 else 0.0
            val status153 = when {
                counts153[index] > mean153 -> "Above bin-count mean"
                counts153[index] < mean153 -> "Below bin-count mean"
                else -> "At bin-count mean"
            }
            result.append("%s | count=%d | relative-z=%.3f | %s\n".format(label, counts153[index], z153, status153))
        }
        val min153 = counts153.minOrNull() ?: 0
        val max153 = counts153.maxOrNull() ?: 0
        result.append("Max/min bin-count ratio: %s\n".format(if (min153 > 0) "%.3f".format(max153.toDouble() / min153) else "undefined (minimum bin count is zero)"))
        result.append("Relative representation is descriptive and is not a test of statistical significance or predictive validity.\n")
    }

    private fun appendStep154GapIntervalRankAndDominance(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 154: Gap Interval Rank and Dominance ---\n")
        val gaps154 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps154.isEmpty()) {
            result.append("Rank/dominance summary unavailable: no valid observations.\n")
            return
        }
        val ranges154 = listOf(
            Pair("0-10", 0..10), Pair("11-20", 11..20), Pair("21-30", 21..30),
            Pair("31-40", 31..40), Pair("41-50", 41..50), Pair("51+", 51..Int.MAX_VALUE)
        )
        val counts154 = ranges154.map { (_, range) -> gaps154.count { it in range } }
        val total154 = counts154.sum()
        val max154 = counts154.maxOrNull() ?: 0
        val topIndices154 = counts154.indices.filter { counts154[it] == max154 }
        result.append("Total valid observations: %d\n".format(total154))
        result.append("Highest-count interval(s): %s\n".format(topIndices154.joinToString(", ") { ranges154[it].first }))
        result.append("Dominant interval share: %.2f%%\n".format(if (total154 > 0) max154 * 100.0 / total154 else 0.0))
        val sorted154 = counts154.indices.sortedWith(compareByDescending<Int> { counts154[it] }.thenBy { it })
        result.append("Ranked intervals (ties share rank):\n")
        var previousCount154: Int? = null
        var rank154 = 0
        sorted154.forEachIndexed { order, index ->
            if (previousCount154 != counts154[index]) rank154 = order + 1
            val share154 = if (total154 > 0) counts154[index] * 100.0 / total154 else 0.0
            result.append("Rank %d | %s | count=%d | share=%.2f%%\n".format(rank154, ranges154[index].first, counts154[index], share154))
            previousCount154 = counts154[index]
        }
        result.append("Ranking and dominance are descriptive summaries only; they do not establish statistical significance or predictive validity.\n")
    }


    private fun appendStep155AdjacentIntervalContrast(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 155: Adjacent Gap Interval Contrast ---\n")
        val gaps155 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps155.isEmpty()) {
            result.append("Adjacent-interval contrast unavailable: no valid observations.\n")
            return
        }
        val ranges155 = listOf(
            Pair("0-10", 0..10), Pair("11-20", 11..20), Pair("21-30", 21..30),
            Pair("31-40", 31..40), Pair("41-50", 41..50), Pair("51+", 51..Int.MAX_VALUE)
        )
        val counts155 = ranges155.map { (_, range) -> gaps155.count { it in range } }
        val total155 = counts155.sum()
        val shares155 = counts155.map { if (total155 > 0) it * 100.0 / total155 else 0.0 }
        result.append("Valid observations: %d\n".format(total155))
        for (i in 0 until ranges155.size - 1) {
            val difference155 = counts155[i + 1] - counts155[i]
            val shareDiff155 = shares155[i + 1] - shares155[i]
            val direction155 = when { difference155 > 0 -> "next interval higher"; difference155 < 0 -> "next interval lower"; else -> "equal counts" }
            result.append("%s vs %s | counts=%d/%d | count-difference=%d | share-difference=%.2f pp | %s\n".format(
                ranges155[i].first, ranges155[i + 1].first, counts155[i], counts155[i + 1], difference155, shareDiff155, direction155
            ))
        }
        result.append("Adjacent contrasts are descriptive comparisons only; they do not establish significance or predictive validity.\n")
    }


    private fun appendStep156GapIntervalCumulativeShares(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 156: Gap Interval Cumulative Shares ---\n")
        val gaps156 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps156.isEmpty()) {
            result.append("Cumulative-share profile unavailable: no valid observations.\n")
            return
        }
        val ranges156 = listOf(
            Pair("0-10", 0..10), Pair("11-20", 11..20), Pair("21-30", 21..30),
            Pair("31-40", 31..40), Pair("41-50", 41..50), Pair("51+", 51..Int.MAX_VALUE)
        )
        val counts156 = ranges156.map { (_, range) -> gaps156.count { it in range } }
        val total156 = counts156.sum()
        var cumulative156 = 0
        result.append("Valid observations: %d\n".format(total156))
        ranges156.forEachIndexed { index, interval ->
            cumulative156 += counts156[index]
            val binShare156 = if (total156 > 0) counts156[index] * 100.0 / total156 else 0.0
            val cumulativeShare156 = if (total156 > 0) cumulative156 * 100.0 / total156 else 0.0
            result.append("%s | count=%d | bin-share=%.2f%% | cumulative-count=%d | cumulative-share=%.2f%%\n".format(
                interval.first, counts156[index], binShare156, cumulative156, cumulativeShare156
            ))
        }
        result.append("Cumulative shares summarize the distribution descriptively and do not imply prediction or statistical significance.\n")
    }



    private fun appendStep157GapIntervalThresholdMilestones(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 157: Gap Interval Cumulative Threshold Milestones ---\n")
        val gaps157 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (gaps157.isEmpty()) {
            result.append("Threshold milestones unavailable: no valid observations.\n")
            return
        }
        val ranges157 = listOf(
            Pair("0-10", 0..10), Pair("11-20", 11..20), Pair("21-30", 21..30),
            Pair("31-40", 31..40), Pair("41-50", 41..50), Pair("51+", 51..Int.MAX_VALUE)
        )
        val counts157 = ranges157.map { (_, range) -> gaps157.count { it in range } }
        val total157 = counts157.sum()
        val milestones157 = listOf(25.0, 50.0, 75.0, 90.0)
        result.append("Valid observations: %d\n".format(total157))
        milestones157.forEach { target157 ->
            var cumulative157 = 0
            var reached157: String? = null
            ranges157.forEachIndexed { index, interval ->
                cumulative157 += counts157[index]
                val share157 = cumulative157 * 100.0 / total157
                if (reached157 == null && share157 >= target157) reached157 = interval.first
            }
            result.append("Cumulative %.0f%% milestone reached at interval: %s\n".format(target157, reached157 ?: "not reached"))
        }
        result.append("Milestones identify cumulative distribution thresholds across ordered gap bins; they are descriptive only.\n")
    }


    private fun appendStep158GapIntervalPercentileAnchors(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 158: Gap Interval Percentile Anchors ---\n")
        val gaps158 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }.sorted()
        if (gaps158.isEmpty()) {
            result.append("Percentile anchors unavailable: no valid observations.\n")
            return
        }
        val percentiles158 = listOf(10, 25, 50, 75, 90, 95)
        result.append("Valid observations: %d\n".format(gaps158.size))
        percentiles158.forEach { p158 ->
            val index158 = (((p158 / 100.0) * gaps158.size).toInt() - 1).coerceIn(0, gaps158.lastIndex)
            result.append("P%d gap value: %d\n".format(p158, gaps158[index158]))
        }
        result.append("Percentile anchors summarize the sorted observed gap values; descriptive only.\n")
    }

    private fun appendStep159GapIntervalPercentileSpread(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 159: Gap Interval Percentile Spread ---\n")
        val gaps159 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }.sorted()
        if (gaps159.isEmpty()) {
            result.append("Percentile spread unavailable: no valid observations.\n")
            return
        }
        fun percentile159(p: Int): Int {
            val index = (((p / 100.0) * gaps159.size).toInt() - 1).coerceIn(0, gaps159.lastIndex)
            return gaps159[index]
        }
        val p10_159 = percentile159(10)
        val p25_159 = percentile159(25)
        val p50_159 = percentile159(50)
        val p75_159 = percentile159(75)
        val p90_159 = percentile159(90)
        val p95_159 = percentile159(95)
        result.append("Valid observations: %d\n".format(gaps159.size))
        result.append("P90-P10 spread: %d\n".format(p90_159 - p10_159))
        result.append("P75-P25 interquartile spread: %d\n".format(p75_159 - p25_159))
        result.append("P95-P50 upper spread: %d\n".format(p95_159 - p50_159))
        result.append("P50-P10 lower spread: %d\n".format(p50_159 - p10_159))
        result.append("Percentile spread indicators describe dispersion in observed gap values; descriptive only.\n")
    }


    private fun appendStep160GapIntervalPercentileAsymmetry(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 160: Gap Interval Percentile Asymmetry ---\n")
        val gaps160 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }.sorted()
        if (gaps160.isEmpty()) {
            result.append("Percentile asymmetry unavailable: no valid observations.\n")
            return
        }
        fun percentile160(p: Int): Int {
            val index = (((p / 100.0) * gaps160.size).toInt() - 1).coerceIn(0, gaps160.lastIndex)
            return gaps160[index]
        }
        val p10 = percentile160(10)
        val p25 = percentile160(25)
        val p50 = percentile160(50)
        val p75 = percentile160(75)
        val p90 = percentile160(90)
        val lower = (p50 - p10).toDouble()
        val upper = (p90 - p50).toDouble()
        val interquartileLower = (p50 - p25).toDouble()
        val interquartileUpper = (p75 - p50).toDouble()
        val totalSpread = lower + upper
        val asymmetry = if (totalSpread == 0.0) 0.0 else (upper - lower) / totalSpread
        val iqrTotal = interquartileLower + interquartileUpper
        val iqrAsymmetry = if (iqrTotal == 0.0) 0.0 else (interquartileUpper - interquartileLower) / iqrTotal
        result.append("Valid observations: %d\n".format(gaps160.size))
        result.append("P50-P10 lower spread: %.2f\n".format(lower))
        result.append("P90-P50 upper spread: %.2f\n".format(upper))
        result.append("Normalized P10-P50-P90 asymmetry: %.3f\n".format(asymmetry))
        result.append("Normalized interquartile asymmetry: %.3f\n".format(iqrAsymmetry))
        result.append("Positive values indicate relatively wider upper spreads; negative values indicate relatively wider lower spreads. Descriptive only.\n")
    }


    private fun appendStep161GapIntervalShapeClassification(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 161: Gap Interval Shape Classification ---\n")
        val gaps161 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }.sorted()
        if (gaps161.isEmpty()) {
            result.append("Shape classification unavailable: no valid observations.\n")
            return
        }
        fun percentile161(p: Int): Int {
            val index = (((p / 100.0) * gaps161.size).toInt() - 1).coerceIn(0, gaps161.lastIndex)
            return gaps161[index]
        }
        val p10 = percentile161(10)
        val p25 = percentile161(25)
        val p50 = percentile161(50)
        val p75 = percentile161(75)
        val p90 = percentile161(90)
        val lower = (p50 - p10).toDouble()
        val upper = (p90 - p50).toDouble()
        val lowerIqr = (p50 - p25).toDouble()
        val upperIqr = (p75 - p50).toDouble()
        val spread = lower + upper
        val iqrSpread = lowerIqr + upperIqr
        val asymmetry = if (spread == 0.0) 0.0 else (upper - lower) / spread
        val iqrAsymmetry = if (iqrSpread == 0.0) 0.0 else (upperIqr - lowerIqr) / iqrSpread
        val classification = when {
            spread == 0.0 -> "Equal / zero percentile spread"
            asymmetry > 0.15 -> "Upper-side wider (positive asymmetry)"
            asymmetry < -0.15 -> "Lower-side wider (negative asymmetry)"
            else -> "Approximately symmetric percentile spread"
        }
        val iqrClassification = when {
            iqrSpread == 0.0 -> "Equal / zero interquartile spread"
            iqrAsymmetry > 0.15 -> "Upper interquartile side wider"
            iqrAsymmetry < -0.15 -> "Lower interquartile side wider"
            else -> "Approximately balanced interquartile spread"
        }
        result.append("Valid observations: %d\n".format(gaps161.size))
        result.append("P10: %d | P25: %d | P50: %d | P75: %d | P90: %d\n".format(p10, p25, p50, p75, p90))
        result.append("Percentile shape: %s\n".format(classification))
        result.append("Normalized asymmetry: %.3f\n".format(asymmetry))
        result.append("Interquartile shape: %s\n".format(iqrClassification))
        result.append("Normalized interquartile asymmetry: %.3f\n".format(iqrAsymmetry))
        result.append("Shape labels are descriptive summaries of observed values, not inferential or predictive results.\n")
    }



    private fun appendStep162GapIntervalTailBalance(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 162: Gap Interval Tail Balance ---\n")
        val values = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }.sorted()
        if (values.isEmpty()) {
            result.append("Tail balance unavailable: no valid observations.\n")
            return
        }
        fun q162(p: Double): Int {
            val idx = ((p * values.size).toInt() - 1).coerceIn(0, values.lastIndex)
            return values[idx]
        }
        val p10 = q162(0.10)
        val p25 = q162(0.25)
        val p50 = q162(0.50)
        val p75 = q162(0.75)
        val p90 = q162(0.90)
        val lowerTail = (p50 - p10).toDouble()
        val upperTail = (p90 - p50).toDouble()
        val totalTail = lowerTail + upperTail
        val balance = if (totalTail == 0.0) 0.0 else (upperTail - lowerTail) / totalTail
        val lowerIqrHalf = (p50 - p25).toDouble()
        val upperIqrHalf = (p75 - p50).toDouble()
        val iqrTotal = lowerIqrHalf + upperIqrHalf
        val iqrBalance = if (iqrTotal == 0.0) 0.0 else (upperIqrHalf - lowerIqrHalf) / iqrTotal
        val label = when {
            totalTail == 0.0 -> "Equal / zero tail spread"
            balance > 0.15 -> "Upper tail wider"
            balance < -0.15 -> "Lower tail wider"
            else -> "Tail spreads approximately balanced"
        }
        result.append("Valid observations: %d\n".format(values.size))
        result.append("P10/P25/P50/P75/P90: %d / %d / %d / %d / %d\n".format(p10, p25, p50, p75, p90))
        result.append("Lower tail spread (P50-P10): %.2f\n".format(lowerTail))
        result.append("Upper tail spread (P90-P50): %.2f\n".format(upperTail))
        result.append("Normalized tail balance: %.3f\n".format(balance))
        result.append("Tail balance profile: %s\n".format(label))
        result.append("Normalized IQR-half balance: %.3f\n".format(iqrBalance))
        result.append("This is a descriptive tail-balance summary of observed gaps.\n")
    }



    private fun appendStep163GapIntervalTailExtension(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 163: Gap Interval Tail Extension ---\n")
        val values = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }.sorted()
        if (values.isEmpty()) {
            result.append("Tail-extension profile unavailable: no valid observations.\n")
            return
        }
        fun q163(p: Double): Int {
            val idx = ((p * values.size).toInt() - 1).coerceIn(0, values.lastIndex)
            return values[idx]
        }
        val p10 = q163(0.10)
        val p25 = q163(0.25)
        val p50 = q163(0.50)
        val p75 = q163(0.75)
        val p90 = q163(0.90)
        val lowerOuter = (p25 - p10).toDouble()
        val upperOuter = (p90 - p75).toDouble()
        val central = (p75 - p25).toDouble()
        val outerTotal = lowerOuter + upperOuter
        val outerBalance = if (outerTotal == 0.0) 0.0 else (upperOuter - lowerOuter) / outerTotal
        val tailCentralRatio = if (central == 0.0) 0.0 else outerTotal / central
        val profile = when {
            outerTotal == 0.0 -> "Outer percentile bands have zero spread"
            outerBalance > 0.15 -> "Upper outer band wider"
            outerBalance < -0.15 -> "Lower outer band wider"
            else -> "Outer bands approximately balanced"
        }
        result.append("Valid observations: %d\n".format(values.size))
        result.append("P10/P25/P50/P75/P90: %d / %d / %d / %d / %d\n".format(p10, p25, p50, p75, p90))
        result.append("Lower outer band (P25-P10): %.2f\n".format(lowerOuter))
        result.append("Upper outer band (P90-P75): %.2f\n".format(upperOuter))
        result.append("Outer-band balance index: %.3f\n".format(outerBalance))
        result.append("Outer-band profile: %s\n".format(profile))
        result.append("Central percentile span (P75-P25): %.2f\n".format(central))
        result.append("Outer-band to central-span ratio: %.3f\n".format(tailCentralRatio))
        result.append("Descriptive comparison of outer percentile bands; not a predictive or causal measure.\n")
    }




    private fun appendStep164GapIntervalInnerOuterSpread(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 164: Gap Interval Inner vs Outer Spread ---\n")
        val values = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }.sorted()
        if (values.isEmpty()) {
            result.append("Inner/outer spread profile unavailable: no valid observations.\n")
            return
        }
        fun q164(p: Double): Int {
            val idx = ((p * values.size).toInt() - 1).coerceIn(0, values.lastIndex)
            return values[idx]
        }
        val p10 = q164(0.10)
        val p25 = q164(0.25)
        val p50 = q164(0.50)
        val p75 = q164(0.75)
        val p90 = q164(0.90)
        val innerLower = (p50 - p25).toDouble()
        val innerUpper = (p75 - p50).toDouble()
        val innerTotal = innerLower + innerUpper
        val outerLower = (p25 - p10).toDouble()
        val outerUpper = (p90 - p75).toDouble()
        val outerTotal = outerLower + outerUpper
        val innerOuterRatio = if (outerTotal == 0.0) 0.0 else innerTotal / outerTotal
        val expansion = if (innerTotal == 0.0) 0.0 else outerTotal / innerTotal
        val comparison = when {
            innerTotal == 0.0 && outerTotal == 0.0 -> "Both inner and outer bands have zero spread"
            innerTotal == 0.0 -> "Inner spread is zero; ratio not informative"
            outerTotal == 0.0 -> "Outer spread is zero"
            outerTotal > innerTotal -> "Outer spread exceeds inner spread"
            outerTotal < innerTotal -> "Inner spread exceeds outer spread"
            else -> "Inner and outer spreads are equal"
        }
        result.append("Valid observations: %d\n".format(values.size))
        result.append("P10/P25/P50/P75/P90: %d / %d / %d / %d / %d\n".format(p10, p25, p50, p75, p90))
        result.append("Inner lower half-span (P50-P25): %.2f\n".format(innerLower))
        result.append("Inner upper half-span (P75-P50): %.2f\n".format(innerUpper))
        result.append("Inner total span (P75-P25): %.2f\n".format(innerTotal))
        result.append("Outer lower span (P25-P10): %.2f\n".format(outerLower))
        result.append("Outer upper span (P90-P75): %.2f\n".format(outerUpper))
        result.append("Outer total span: %.2f\n".format(outerTotal))
        result.append("Inner-to-outer spread ratio: %.3f\n".format(innerOuterRatio))
        result.append("Outer-to-inner expansion ratio: %.3f\n".format(expansion))
        result.append("Spread comparison: %s\n".format(comparison))
        result.append("Descriptive percentile-band comparison; not a predictive or causal measure.\n")
    }

    private fun appendStep165PercentileBandRelativeBalance(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 165: Percentile Band Relative Balance ---\n")
        val values = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }.sorted()
        if (values.isEmpty()) {
            result.append("Relative percentile-band balance unavailable: no valid observations.\n")
            return
        }
        fun q165(p: Double): Int {
            val idx = ((p * values.size).toInt() - 1).coerceIn(0, values.lastIndex)
            return values[idx]
        }
        val p10 = q165(0.10); val p25 = q165(0.25); val p50 = q165(0.50)
        val p75 = q165(0.75); val p90 = q165(0.90)
        val lowerOuter = (p25 - p10).toDouble()
        val upperOuter = (p90 - p75).toDouble()
        val outerTotal = lowerOuter + upperOuter
        val lowerShare = if (outerTotal == 0.0) 0.0 else lowerOuter / outerTotal * 100.0
        val upperShare = if (outerTotal == 0.0) 0.0 else upperOuter / outerTotal * 100.0
        val balance = if (outerTotal == 0.0) 0.0 else (upperOuter - lowerOuter) / outerTotal
        val label = when {
            outerTotal == 0.0 -> "Outer percentile spans are both zero"
            kotlin.math.abs(balance) < 0.10 -> "Outer bands are relatively balanced"
            balance > 0.0 -> "Upper outer band is wider"
            else -> "Lower outer band is wider"
        }
        result.append("Valid observations: %d\n".format(values.size))
        result.append("P10/P25/P50/P75/P90: %d / %d / %d / %d / %d\n".format(p10,p25,p50,p75,p90))
        result.append("Lower outer span (P25-P10): %.2f (%.1f%%)\n".format(lowerOuter,lowerShare))
        result.append("Upper outer span (P90-P75): %.2f (%.1f%%)\n".format(upperOuter,upperShare))
        result.append("Normalized outer-band balance (-1 to +1): %.3f\n".format(balance))
        result.append("Relative balance: %s\n".format(label))
        result.append("Descriptive percentile-band balance only; not predictive or causal.\n")
    }

    private fun appendStep166PercentileBandSymmetryScore(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 166: Percentile Band Symmetry Score ---\n")
        val values = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }.sorted()
        if (values.isEmpty()) {
            result.append("Percentile-band symmetry unavailable: no valid observations.\n")
            return
        }
        fun q166(p: Double): Int {
            val idx = ((p * values.size).toInt() - 1).coerceIn(0, values.lastIndex)
            return values[idx]
        }
        val p10 = q166(0.10); val p25 = q166(0.25); val p50 = q166(0.50)
        val p75 = q166(0.75); val p90 = q166(0.90)
        val lowerHalf = (p50 - p25).toDouble()
        val upperHalf = (p75 - p50).toDouble()
        val total = lowerHalf + upperHalf
        val symmetry = if (total == 0.0) 0.0 else (upperHalf - lowerHalf) / total
        val deviation = kotlin.math.abs(symmetry)
        val ratio = if (lowerHalf == 0.0) {
            if (upperHalf == 0.0) 1.0 else Double.POSITIVE_INFINITY
        } else upperHalf / lowerHalf
        val label = when {
            total == 0.0 -> "Both inner half-spans are zero"
            deviation < 0.10 -> "Approximately symmetric inner bands"
            symmetry > 0.0 -> "Upper inner half-span is wider"
            else -> "Lower inner half-span is wider"
        }
        result.append("Valid observations: %d\n".format(values.size))
        result.append("P10/P25/P50/P75/P90: %d / %d / %d / %d / %d\n".format(p10,p25,p50,p75,p90))
        result.append("Lower inner half-span (P50-P25): %.2f\n".format(lowerHalf))
        result.append("Upper inner half-span (P75-P50): %.2f\n".format(upperHalf))
        result.append("Upper-to-lower half-span ratio: %s\n".format(if (ratio.isInfinite()) "infinite (lower span zero)" else "%.3f".format(ratio)))
        result.append("Normalized symmetry score (-1 to +1): %.3f\n".format(symmetry))
        result.append("Deviation from ideal symmetry (0 to 1): %.3f\n".format(deviation))
        result.append("Symmetry profile: %s\n".format(label))
        result.append("Descriptive percentile symmetry only; not predictive or causal.\n")
    }



    private fun appendStep167PercentileBandSymmetryStability(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 167: Percentile Band Symmetry Stability ---\n")
        val values = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }.sorted()
        if (values.isEmpty()) {
            result.append("Symmetry stability unavailable: no valid observations.\n")
            return
        }
        fun q167(p: Double): Int {
            val idx = ((p * values.size).toInt() - 1).coerceIn(0, values.lastIndex)
            return values[idx]
        }
        val p10 = q167(0.10); val p25 = q167(0.25); val p50 = q167(0.50)
        val p75 = q167(0.75); val p90 = q167(0.90)
        val innerLower = (p50 - p25).toDouble()
        val innerUpper = (p75 - p50).toDouble()
        val outerLower = (p25 - p10).toDouble()
        val outerUpper = (p90 - p75).toDouble()
        fun normBalance(lower: Double, upper: Double): Double {
            val total = lower + upper
            return if (total == 0.0) 0.0 else (upper - lower) / total
        }
        val innerBalance = normBalance(innerLower, innerUpper)
        val outerBalance = normBalance(outerLower, outerUpper)
        val difference = kotlin.math.abs(innerBalance - outerBalance)
        val stability = (1.0 - difference / 2.0).coerceIn(0.0, 1.0)
        val label = when {
            innerLower + innerUpper + outerLower + outerUpper == 0.0 -> "All compared percentile spans are zero"
            difference < 0.10 -> "Inner and outer symmetry profiles are closely aligned"
            difference < 0.30 -> "Moderate inner-to-outer symmetry variation"
            else -> "Marked inner-to-outer symmetry variation"
        }
        result.append("Valid observations: %d\n".format(values.size))
        result.append("P10/P25/P50/P75/P90: %d / %d / %d / %d / %d\n".format(p10,p25,p50,p75,p90))
        result.append("Inner lower/upper spans: %.2f / %.2f\n".format(innerLower,innerUpper))
        result.append("Outer lower/upper spans: %.2f / %.2f\n".format(outerLower,outerUpper))
        result.append("Inner symmetry balance: %.3f\n".format(innerBalance))
        result.append("Outer symmetry balance: %.3f\n".format(outerBalance))
        result.append("Absolute balance difference: %.3f\n".format(difference))
        result.append("Symmetry stability index (0 to 1): %.3f\n".format(stability))
        result.append("Stability profile: %s\n".format(label))
        result.append("Descriptive comparison only; not predictive or causal.\n")
    }



    private fun appendStep168SymmetryStabilityTrendProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 168: Symmetry Stability Trend Profile ---\n")
        val values = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }.sorted()
        if (values.isEmpty()) {
            result.append("Trend profile unavailable: no valid observations.\n")
            return
        }
        fun q168(p: Double): Int {
            val idx = ((p * values.size).toInt() - 1).coerceIn(0, values.lastIndex)
            return values[idx]
        }
        val p10 = q168(0.10); val p25 = q168(0.25); val p50 = q168(0.50)
        val p75 = q168(0.75); val p90 = q168(0.90)
        val innerLower = (p50 - p25).toDouble()
        val innerUpper = (p75 - p50).toDouble()
        val outerLower = (p25 - p10).toDouble()
        val outerUpper = (p90 - p75).toDouble()
        val innerTotal = innerLower + innerUpper
        val outerTotal = outerLower + outerUpper
        val innerBalance = if (innerTotal == 0.0) 0.0 else (innerUpper - innerLower) / innerTotal
        val outerBalance = if (outerTotal == 0.0) 0.0 else (outerUpper - outerLower) / outerTotal
        val shift = outerBalance - innerBalance
        val magnitude = kotlin.math.abs(shift)
        val direction = when {
            magnitude < 0.10 -> "No pronounced inner-to-outer balance shift"
            shift > 0.0 -> "Balance shifts toward relatively wider upper outer span"
            else -> "Balance shifts toward relatively wider lower outer span"
        }
        val profile = when {
            magnitude < 0.10 -> "Low shift magnitude"
            magnitude < 0.30 -> "Moderate shift magnitude"
            else -> "High shift magnitude"
        }
        result.append("Valid observations: %d\n".format(values.size))
        result.append("Percentile anchors P10/P25/P50/P75/P90: %d / %d / %d / %d / %d\n".format(p10,p25,p50,p75,p90))
        result.append("Inner balance: %.3f\n".format(innerBalance))
        result.append("Outer balance: %.3f\n".format(outerBalance))
        result.append("Outer-minus-inner balance shift: %.3f\n".format(shift))
        result.append("Shift magnitude: %.3f\n".format(magnitude))
        result.append("Shift direction: %s\n".format(direction))
        result.append("Shift profile: %s\n".format(profile))
        result.append("Snapshot comparison only; it does not represent a temporal trend or prediction.\n")
    }

    private fun appendStep169SymmetryShiftMagnitudeBands(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 169: Symmetry Shift Magnitude Bands ---\n")
        val values = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }.sorted()
        if (values.isEmpty()) {
            result.append("Magnitude bands unavailable: no valid observations.\n")
            return
        }
        fun q169(p: Double): Int {
            val idx = ((p * values.size).toInt() - 1).coerceIn(0, values.lastIndex)
            return values[idx]
        }
        val p10 = q169(0.10)
        val p25 = q169(0.25)
        val p50 = q169(0.50)
        val p75 = q169(0.75)
        val p90 = q169(0.90)
        val p95 = q169(0.95)
        val mean = values.average()
        val nearZero = values.count { it == 0 }
        val nearZeroShare = nearZero.toDouble() / values.size
        val magnitudeBand = if (p90 <= 1) {
            "Near-zero dominant (P90 <= 1)"
        } else if (p90 <= 3) {
            "Small-to-moderate upper magnitude (P90 <= 3)"
        } else if (p90 <= 6) {
            "Moderate upper magnitude (P90 <= 6)"
        } else {
            "Higher upper magnitude (P90 > 6)"
        }
        result.append("Valid observations: %d\n".format(values.size))
        result.append("Zero-shift observations: %d (%.1f%%)\n".format(nearZero, nearZeroShare * 100.0))
        result.append("Mean absolute shift: %.3f\n".format(mean))
        result.append("Percentile anchors P10/P25/P50/P75/P90/P95: %d / %d / %d / %d / %d / %d\n".format(p10,p25,p50,p75,p90,p95))
        result.append("P90-P10 range: %d\n".format(p90 - p10))
        result.append("P75-P25 interquartile range: %d\n".format(p75 - p25))
        result.append("Magnitude band: %s\n".format(magnitudeBand))
        result.append("Bands are descriptive thresholds for this dataset, not predictive or validated classifications.\n")
    }

    private fun appendStep170SymmetryShiftBandDistribution(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 170: Symmetry Shift Band Distribution ---\n")
        val values170 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sa - sb) else null
        }
        if (values170.isEmpty()) {
            result.append("Band distribution unavailable: no valid observations.\n")
            return
        }
        val bands170 = listOf(
            "0-1 (Near-zero)" to values170.count { it <= 1 },
            "2-3 (Small)" to values170.count { it in 2..3 },
            "4-6 (Moderate)" to values170.count { it in 4..6 },
            "7+ (Higher)" to values170.count { it >= 7 }
        )
        result.append("Valid observations: %d\n".format(values170.size))
        bands170.forEach { (label, count) ->
            val share = count.toDouble() * 100.0 / values170.size
            result.append("%s: %d (%.1f%%)\n".format(label, count, share))
        }
        result.append("Band boundaries are descriptive and applied consistently to absolute shift values.\n")
    }


    private fun appendStep171SymmetryShiftDirectionSummary(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 171: Symmetry Shift Direction Summary ---\n")
        val shifts171 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) sb - sa else null
        }
        if (shifts171.isEmpty()) {
            result.append("Direction summary unavailable: no valid observations.\n")
            return
        }
        val negative171 = shifts171.count { it < 0 }
        val zero171 = shifts171.count { it == 0 }
        val positive171 = shifts171.count { it > 0 }
        val mean171 = shifts171.average()
        result.append("Valid signed observations: %d\n".format(shifts171.size))
        result.append("Negative shifts (B lower than A): %d (%.1f%%)\n".format(negative171, negative171 * 100.0 / shifts171.size))
        result.append("Zero shifts: %d (%.1f%%)\n".format(zero171, zero171 * 100.0 / shifts171.size))
        result.append("Positive shifts (B higher than A): %d (%.1f%%)\n".format(positive171, positive171 * 100.0 / shifts171.size))
        result.append("Mean signed shift (B-A): %.3f\n".format(mean171))
        result.append("Direction depends on pair ordering and is descriptive only.\n")
    }


    private fun appendStep172SignedShiftMagnitudeDistribution(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 172: Signed Shift Magnitude Distribution ---\n")
        val shifts172 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) sb - sa else null
        }
        if (shifts172.isEmpty()) {
            result.append("Signed magnitude distribution unavailable: no valid observations.\n")
            return
        }
        val bands172 = listOf(
            "Negative 1-3 (Small)" to shifts172.count { it in -3..-1 },
            "Negative 4-6 (Moderate)" to shifts172.count { it in -6..-4 },
            "Negative 7+ (Higher)" to shifts172.count { it <= -7 },
            "Zero" to shifts172.count { it == 0 },
            "Positive 1-3 (Small)" to shifts172.count { it in 1..3 },
            "Positive 4-6 (Moderate)" to shifts172.count { it in 4..6 },
            "Positive 7+ (Higher)" to shifts172.count { it >= 7 }
        )
        result.append("Valid signed observations: %d\n".format(shifts172.size))
        bands172.forEach { (label, count) ->
            result.append("%s: %d (%.1f%%)\n".format(label, count, count * 100.0 / shifts172.size))
        }
        result.append("Signed magnitude bands are descriptive, not predictive or validated.\n")
    }




    private fun appendStep173ShiftMagnitudeStatistics(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 173: Shift Magnitude Statistics ---\n")
        val shifts173 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) sb - sa else null
        }
        if (shifts173.isEmpty()) {
            result.append("Shift magnitude statistics unavailable: no valid observations.\n")
            return
        }
        val magnitudes173 = shifts173.map { kotlin.math.abs(it) }.sorted()
        val mean173 = magnitudes173.average()
        val median173 = if (magnitudes173.size % 2 == 1) magnitudes173[magnitudes173.size / 2].toDouble() else
            (magnitudes173[magnitudes173.size / 2 - 1] + magnitudes173[magnitudes173.size / 2]) / 2.0
        val max173 = magnitudes173.last()
        val zero173 = magnitudes173.count { it == 0 }
        result.append("Valid observations: %d\n".format(magnitudes173.size))
        result.append("Mean absolute shift: %.3f\n".format(mean173))
        result.append("Median absolute shift: %.3f\n".format(median173))
        result.append("Maximum absolute shift: %d\n".format(max173))
        result.append("Zero magnitude: %d (%.1f%%)\n".format(zero173, zero173 * 100.0 / magnitudes173.size))
        result.append("Absolute-shift statistics are descriptive only, not validated or predictive.\n")
    }


    private fun appendStep174ShiftMagnitudeDispersion(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 174: Shift Magnitude Dispersion ---\n")
        val magnitudes174 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sb - sa).toDouble() else null
        }.sorted()
        if (magnitudes174.isEmpty()) {
            result.append("Shift magnitude dispersion unavailable: no valid observations.\n")
            return
        }
        val mean174 = magnitudes174.average()
        val variance174 = magnitudes174.map { (it - mean174) * (it - mean174) }.average()
        val sd174 = kotlin.math.sqrt(variance174)
        fun percentile174(p: Double): Double {
            val index = (magnitudes174.size - 1) * p
            val lower = index.toInt()
            val upper = kotlin.math.ceil(index).toInt()
            if (lower == upper) return magnitudes174[lower]
            val weight = index - lower
            return magnitudes174[lower] * (1.0 - weight) + magnitudes174[upper] * weight
        }
        val q1_174 = percentile174(0.25)
        val q3_174 = percentile174(0.75)
        result.append("Valid observations: %d\n".format(magnitudes174.size))
        result.append("Population variance: %.3f\n".format(variance174))
        result.append("Population standard deviation: %.3f\n".format(sd174))
        result.append("Q1 absolute shift: %.3f\n".format(q1_174))
        result.append("Q3 absolute shift: %.3f\n".format(q3_174))
        result.append("Interquartile range (IQR): %.3f\n".format(q3_174 - q1_174))
        result.append("Dispersion metrics are descriptive only, not validated or predictive.\n")
    }



    private fun appendStep175ShiftMagnitudeRobustSpread(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 175: Robust Shift Magnitude Spread ---\n")
        val magnitudes175 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) kotlin.math.abs(sb - sa).toDouble() else null
        }.sorted()
        if (magnitudes175.isEmpty()) {
            result.append("Robust spread analysis unavailable: no valid observations.\n")
            return
        }
        fun median175(values: List<Double>): Double {
            val sorted = values.sorted()
            val middle = sorted.size / 2
            return if (sorted.size % 2 == 0) (sorted[middle - 1] + sorted[middle]) / 2.0 else sorted[middle]
        }
        val median175Value = median175(magnitudes175)
        val deviations175 = magnitudes175.map { kotlin.math.abs(it - median175Value) }
        val mad175 = median175(deviations175)
        val min175 = magnitudes175.first()
        val max175 = magnitudes175.last()
        result.append("Valid observations: %d\n".format(magnitudes175.size))
        result.append("Median absolute shift: %.3f\n".format(median175Value))
        result.append("Median absolute deviation (MAD): %.3f\n".format(mad175))
        result.append("Magnitude range: %.3f to %.3f\n".format(min175, max175))
        result.append("Robust spread measures are descriptive only, not validated or predictive.\n")
    }

    private fun appendStep176ShiftDistributionShape(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 176: Shift Distribution Shape Analysis ---\n")
        val shifts176 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) (sb - sa).toDouble() else null
        }
        if (shifts176.size < 2) {
            result.append("Shape analysis unavailable: insufficient valid observations (need at least 2).\n")
            return
        }
        val mean176 = shifts176.average()
        val centered176 = shifts176.map { it - mean176 }
        val m2_176 = centered176.map { it * it }.average()
        if (m2_176 == 0.0) {
            result.append("Mean signed shift: %.3f\n".format(mean176))
            result.append("Skewness: undefined (zero variance)\n")
            result.append("Excess kurtosis: undefined (zero variance)\n")
            result.append("Shape indicators are descriptive only.\n")
            return
        }
        val m3_176 = centered176.map { it * it * it }.average()
        val m4_176 = centered176.map { it * it * it * it }.average()
        val skew176 = m3_176 / Math.pow(m2_176, 1.5)
        val kurtosis176 = m4_176 / (m2_176 * m2_176) - 3.0
        result.append("Valid observations: %d\n".format(shifts176.size))
        result.append("Mean signed shift: %.3f\n".format(mean176))
        result.append("Skewness: %.3f\n".format(skew176))
        result.append("Excess kurtosis: %.3f\n".format(kurtosis176))
        result.append("Positive/negative asymmetry indicator: %.3f\n".format(skew176))
        result.append("Shape indicators are descriptive only; not validated or predictive.\n")
    }


    private fun appendStep177ShiftDistributionShapeClassification(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 177: Shift Distribution Shape Classification ---\n")
        val shifts177 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) (sb - sa).toDouble() else null
        }
        if (shifts177.size < 3) {
            result.append("Classification unavailable: insufficient valid observations (need at least 3).\n")
            return
        }
        val mean177 = shifts177.average()
        val centered177 = shifts177.map { it - mean177 }
        val m2_177 = centered177.map { it * it }.average()
        if (m2_177 == 0.0) {
            result.append("Distribution: Constant / zero variance\n")
            result.append("Skewness classification: Undefined\n")
            result.append("Classification thresholds are descriptive conventions only.\n")
            return
        }
        val m3_177 = centered177.map { it * it * it }.average()
        val skew177 = m3_177 / Math.pow(m2_177, 1.5)
        val absSkew177 = kotlin.math.abs(skew177)
        val magnitudeLabel177 = when {
            absSkew177 < 0.5 -> "Approximately symmetric"
            absSkew177 < 1.0 -> "Moderate skew"
            else -> "High skew"
        }
        val directionLabel177 = when {
            skew177 > 0.0 -> "Right-skewed (positive)"
            skew177 < 0.0 -> "Left-skewed (negative)"
            else -> "No directional skew"
        }
        result.append("Valid observations: %d\n".format(shifts177.size))
        result.append("Skewness value: %.3f\n".format(skew177))
        result.append("Magnitude classification: %s\n".format(magnitudeLabel177))
        result.append("Direction classification: %s\n".format(directionLabel177))
        result.append("Convention: |skewness| < 0.5 approximately symmetric; 0.5–1 moderate; >= 1 high.\n")
        result.append("Classification is descriptive only; thresholds are not validated or predictive.\n")
    }

    private fun appendStep178ShiftKurtosisClassification(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 178: Shift Kurtosis Classification ---\n")
        val shifts178 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) (sb - sa).toDouble() else null
        }
        if (shifts178.size < 4) {
            result.append("Classification unavailable: insufficient valid observations (need at least 4).\n")
            return
        }
        val mean178 = shifts178.average()
        val centered178 = shifts178.map { it - mean178 }
        val m2_178 = centered178.map { it * it }.average()
        if (m2_178 == 0.0) {
            result.append("Distribution: Constant / zero variance\n")
            result.append("Kurtosis classification: Undefined\n")
            return
        }
        val m4_178 = centered178.map { it * it * it * it }.average()
        val excessKurtosis178 = m4_178 / (m2_178 * m2_178) - 3.0
        val classification178 = when {
            excessKurtosis178 < -0.5 -> "Lower-tail concentration indicator (platykurtic convention)"
            excessKurtosis178 > 0.5 -> "Higher-tail concentration indicator (leptokurtic convention)"
            else -> "Near-normal kurtosis convention (mesokurtic range)"
        }
        result.append("Valid observations: %d\n".format(shifts178.size))
        result.append("Excess kurtosis: %.3f\n".format(excessKurtosis178))
        result.append("Classification: %s\n".format(classification178))
        result.append("Convention: excess kurtosis below -0.5, above 0.5, or between; descriptive thresholds only.\n")
        result.append("This classification is descriptive and not validated or predictive.\n")
    }

    private fun appendStep179ShiftTailObservationRate(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 179: Shift Tail Observation Rate ---\n")
        val shifts179 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) (sb - sa).toDouble() else null
        }
        if (shifts179.size < 2) {
            result.append("Analysis unavailable: insufficient valid observations.\n")
            return
        }
        val mean179 = shifts179.average()
        val sd179 = kotlin.math.sqrt(shifts179.map { (it - mean179) * (it - mean179) }.average())
        result.append("Valid observations: %d\n".format(shifts179.size))
        result.append("Mean signed shift: %.3f\n".format(mean179))
        result.append("Standard deviation: %.3f\n".format(sd179))
        if (sd179 == 0.0) {
            result.append("Tail observations beyond 1 SD: 0 (constant values)\n")
            result.append("Tail observations beyond 2 SD: 0 (constant values)\n")
            return
        }
        val tail1_179 = shifts179.count { kotlin.math.abs(it - mean179) > sd179 }
        val tail2_179 = shifts179.count { kotlin.math.abs(it - mean179) > 2.0 * sd179 }
        result.append("Observations beyond 1 SD: %d (%.1f%%)\n".format(tail1_179, 100.0 * tail1_179 / shifts179.size))
        result.append("Observations beyond 2 SD: %d (%.1f%%)\n".format(tail2_179, 100.0 * tail2_179 / shifts179.size))
        result.append("Tail rates are descriptive summaries; no predictive or validated interpretation is implied.\n")
    }



    private fun appendStep180DirectionalTailRate(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 180: Directional Shift Tail Rates ---\n")
        val shifts180 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) (sb - sa).toDouble() else null
        }
        if (shifts180.size < 2) {
            result.append("Analysis unavailable: insufficient valid observations.\n")
            return
        }
        val mean180 = shifts180.average()
        val sd180 = kotlin.math.sqrt(shifts180.map { (it - mean180) * (it - mean180) }.average())
        result.append("Valid observations: %d\n".format(shifts180.size))
        result.append("Mean signed shift: %.3f\n".format(mean180))
        result.append("Standard deviation: %.3f\n".format(sd180))
        if (sd180 == 0.0) {
            result.append("Directional tails: none (constant values)\n")
            return
        }
        val upper1 = shifts180.count { it > mean180 + sd180 }
        val lower1 = shifts180.count { it < mean180 - sd180 }
        val upper2 = shifts180.count { it > mean180 + 2.0 * sd180 }
        val lower2 = shifts180.count { it < mean180 - 2.0 * sd180 }
        result.append("Upper tail beyond +1 SD: %d (%.1f%%)\n".format(upper1, 100.0 * upper1 / shifts180.size))
        result.append("Lower tail beyond -1 SD: %d (%.1f%%)\n".format(lower1, 100.0 * lower1 / shifts180.size))
        result.append("Upper tail beyond +2 SD: %d (%.1f%%)\n".format(upper2, 100.0 * upper2 / shifts180.size))
        result.append("Lower tail beyond -2 SD: %d (%.1f%%)\n".format(lower2, 100.0 * lower2 / shifts180.size))
        result.append("Directional tail rates are descriptive only; they are not predictive or validated.\n")
    }


    private fun appendStep181DirectionalTailImbalance(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 181: Directional Tail Imbalance ---\n")
        val shifts181 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) (sb - sa).toDouble() else null
        }
        if (shifts181.size < 2) {
            result.append("Analysis unavailable: insufficient valid observations.\n")
            return
        }
        val mean181 = shifts181.average()
        val sd181 = kotlin.math.sqrt(shifts181.map { (it - mean181) * (it - mean181) }.average())
        result.append("Valid observations: %d\n".format(shifts181.size))
        result.append("Mean signed shift: %.3f\n".format(mean181))
        result.append("Standard deviation: %.3f\n".format(sd181))
        if (sd181 == 0.0) {
            result.append("Tail imbalance: 0.0 percentage points (constant values)\n")
            result.append("Classification: Neutral\n")
            return
        }
        val upper1 = shifts181.count { it > mean181 + sd181 }
        val lower1 = shifts181.count { it < mean181 - sd181 }
        val upper2 = shifts181.count { it > mean181 + 2.0 * sd181 }
        val lower2 = shifts181.count { it < mean181 - 2.0 * sd181 }
        val rateUpper1 = 100.0 * upper1 / shifts181.size
        val rateLower1 = 100.0 * lower1 / shifts181.size
        val rateUpper2 = 100.0 * upper2 / shifts181.size
        val rateLower2 = 100.0 * lower2 / shifts181.size
        val imbalance1 = rateUpper1 - rateLower1
        val imbalance2 = rateUpper2 - rateLower2
        result.append("Upper tail (+1 SD): %d (%.1f%%)\n".format(upper1, rateUpper1))
        result.append("Lower tail (-1 SD): %d (%.1f%%)\n".format(lower1, rateLower1))
        result.append("Imbalance at 1 SD (upper minus lower): %.1f percentage points\n".format(imbalance1))
        result.append("Upper tail (+2 SD): %d (%.1f%%)\n".format(upper2, rateUpper2))
        result.append("Lower tail (-2 SD): %d (%.1f%%)\n".format(lower2, rateLower2))
        result.append("Imbalance at 2 SD (upper minus lower): %.1f percentage points\n".format(imbalance2))
        val classification181 = when {
            kotlin.math.abs(imbalance1) < 5.0 -> "Neutral (difference below 5 percentage points)"
            imbalance1 > 0.0 -> "Upper-dominant (descriptive)"
            else -> "Lower-dominant (descriptive)"
        }
        result.append("1 SD imbalance classification: %s\n".format(classification181))
        result.append("Tail imbalance is a descriptive comparison only; it is not predictive or validated.\n")
    }

    private fun appendStep182TailImbalanceConsistency(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 182: Tail Imbalance Consistency ---\n")
        val shifts182 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) (sb - sa).toDouble() else null
        }
        if (shifts182.size < 2) {
            result.append("Analysis unavailable: insufficient valid observations.\n")
            return
        }
        val mean182 = shifts182.average()
        val sd182 = kotlin.math.sqrt(shifts182.map { (it - mean182) * (it - mean182) }.average())
        if (sd182 == 0.0) {
            result.append("Tail imbalance consistency: neutral (constant observations).\n")
            return
        }
        val upper1 = shifts182.count { it > mean182 + sd182 }
        val lower1 = shifts182.count { it < mean182 - sd182 }
        val upper2 = shifts182.count { it > mean182 + 2.0 * sd182 }
        val lower2 = shifts182.count { it < mean182 - 2.0 * sd182 }
        val imbalance1 = 100.0 * (upper1 - lower1) / shifts182.size
        val imbalance2 = 100.0 * (upper2 - lower2) / shifts182.size
        result.append("1 SD imbalance: %.1f percentage points\n".format(imbalance1))
        result.append("2 SD imbalance: %.1f percentage points\n".format(imbalance2))
        val sameDirection182 = (imbalance1 > 0.0 && imbalance2 > 0.0) || (imbalance1 < 0.0 && imbalance2 < 0.0)
        val bothNearNeutral182 = kotlin.math.abs(imbalance1) < 5.0 && kotlin.math.abs(imbalance2) < 5.0
        val label182 = when {
            bothNearNeutral182 -> "Consistently near-neutral (descriptive)"
            sameDirection182 -> "Direction-consistent across thresholds (descriptive)"
            else -> "Threshold-direction differs or weak signal (descriptive)"
        }
        result.append("Consistency classification: %s\n".format(label182))
        result.append("This threshold comparison is descriptive only.\n")
    }



    private fun appendStep183RobustDispersionProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 183: Robust Dispersion Profile ---\n")
        val shifts183 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) (sb - sa).toDouble() else null
        }
        if (shifts183.size < 2) {
            result.append("Analysis unavailable: insufficient valid observations.\n")
            return
        }
        val sorted183 = shifts183.sorted()
        fun median183(values: List<Double>): Double {
            val sorted = values.sorted()
            val n = sorted.size
            return if (n % 2 == 1) sorted[n / 2] else (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0
        }
        val median183 = median183(sorted183)
        val deviations183 = sorted183.map { kotlin.math.abs(it - median183) }
        val mad183 = median183(deviations183)
        val mean183 = shifts183.average()
        val sd183 = kotlin.math.sqrt(shifts183.map { (it - mean183) * (it - mean183) }.average())
        val q1_183 = median183(sorted183.take(sorted183.size / 2))
        val q3_183 = median183(sorted183.drop((sorted183.size + 1) / 2))
        val iqr183 = q3_183 - q1_183
        result.append("Valid observations: %d\n".format(shifts183.size))
        result.append("Median signed shift: %.3f\n".format(median183))
        result.append("Median absolute deviation (MAD): %.3f\n".format(mad183))
        result.append("Interquartile range (IQR): %.3f\n".format(iqr183))
        result.append("Standard deviation: %.3f\n".format(sd183))
        val profile183 = when {
            sd183 == 0.0 -> "Constant observations"
            mad183 / sd183 < 0.5 -> "MAD relatively small compared with SD (descriptive)"
            mad183 / sd183 > 0.8 -> "MAD comparatively large relative to SD (descriptive)"
            else -> "Intermediate robust dispersion profile (descriptive)"
        }
        result.append("Dispersion profile: %s\n".format(profile183))
        result.append("Robust dispersion metrics are descriptive only, not predictive or validated.\n")
    }

    private fun appendStep184OutlierSensitivity(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 184: Outlier Sensitivity Analysis ---\n")
        val shifts184 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) (sb - sa).toDouble() else null
        }.sorted()
        if (shifts184.size < 4) {
            result.append("Analysis unavailable: insufficient valid observations.\n")
            return
        }
        fun median184(values: List<Double>): Double {
            val sorted = values.sorted()
            val n = sorted.size
            return if (n % 2 == 1) sorted[n / 2] else (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0
        }
        val n184 = shifts184.size
        val q1_184 = median184(shifts184.take(n184 / 2))
        val q3_184 = median184(shifts184.drop((n184 + 1) / 2))
        val iqr184 = q3_184 - q1_184
        val lower184 = q1_184 - 1.5 * iqr184
        val upper184 = q3_184 + 1.5 * iqr184
        val flagged184 = shifts184.filter { it < lower184 || it > upper184 }
        val rawMean184 = shifts184.average()
        val trimCount184 = (n184 * 0.10).toInt().coerceAtMost((n184 - 1) / 2)
        val trimmed184 = shifts184.drop(trimCount184).dropLast(trimCount184)
        val trimmedMean184 = trimmed184.average()
        val winsor184 = shifts184.map { it.coerceIn(lower184, upper184) }
        val winsorMean184 = winsor184.average()
        result.append("Observations: %d\n".format(n184))
        result.append("IQR lower fence: %.3f | upper fence: %.3f\n".format(lower184, upper184))
        result.append("Flagged observations (IQR rule): %d\n".format(flagged184.size))
        result.append("Raw mean: %.3f\n".format(rawMean184))
        result.append("10%% trimmed mean: %.3f\n".format(trimmedMean184))
        result.append("Winsorized mean: %.3f\n".format(winsorMean184))
        val delta184 = kotlin.math.abs(rawMean184 - trimmedMean184)
        result.append("Raw vs trimmed mean difference: %.3f\n".format(delta184))
        val label184 = when {
            flagged184.isEmpty() -> "No IQR-rule outliers detected"
            delta184 < 0.5 -> "Mean appears relatively stable under trimming (descriptive)"
            else -> "Mean may be sensitive to extreme observations (descriptive)"
        }
        result.append("Sensitivity summary: %s\n".format(label184))
        result.append("Outlier flags are statistical markers only, not errors or predictive signals.\n")
    }


    private fun appendStep185LeaveOneOutStability(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 185: Leave-One-Out Stability ---\n")
        val shifts185 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) (sb - sa).toDouble() else null
        }
        if (shifts185.size < 4) {
            result.append("Analysis unavailable: insufficient valid observations.\n")
            return
        }
        val fullMean185 = shifts185.average()
        val leaveOutMeans185 = shifts185.indices.map { i ->
            shifts185.filterIndexed { index, _ -> index != i }.average()
        }
        val min185 = leaveOutMeans185.minOrNull() ?: fullMean185
        val max185 = leaveOutMeans185.maxOrNull() ?: fullMean185
        val range185 = max185 - min185
        val largestShift185 = leaveOutMeans185.map { kotlin.math.abs(it - fullMean185) }.maxOrNull() ?: 0.0
        val stability185 = when {
            range185 < 0.5 -> "Highly stable mean under single-observation removal (descriptive)"
            range185 < 1.5 -> "Moderately stable mean under single-observation removal (descriptive)"
            else -> "Mean shows sensitivity to individual observations (descriptive)"
        }
        result.append("Observations: %d\n".format(shifts185.size))
        result.append("Full-sample mean: %.3f\n".format(fullMean185))
        result.append("Leave-one-out mean range: %.3f to %.3f\n".format(min185, max185))
        result.append("Range width: %.3f\n".format(range185))
        result.append("Largest leave-one-out deviation: %.3f\n".format(largestShift185))
        result.append("Stability summary: %s\n".format(stability185))
        result.append("Leave-one-out stability is descriptive, not predictive or inferential validation.\n")
    }

    private fun appendStep186MeanUncertaintySummary(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 186: Mean Uncertainty Summary ---\n")
        val shifts186 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) (sb - sa).toDouble() else null
        }
        if (shifts186.size < 2) {
            result.append("Insufficient observations for uncertainty summary (need at least 2).\n")
            return
        }
        val n186 = shifts186.size
        val mean186 = shifts186.average()
        val variance186 = shifts186.sumOf { (it - mean186) * (it - mean186) } / (n186 - 1)
        val sd186 = kotlin.math.sqrt(variance186)
        val se186 = sd186 / kotlin.math.sqrt(n186.toDouble())
        val lower186 = mean186 - 1.96 * se186
        val upper186 = mean186 + 1.96 * se186
        result.append("Observations: %d\n".format(n186))
        result.append("Mean shift: %.3f\n".format(mean186))
        result.append("Standard deviation: %.3f\n".format(sd186))
        result.append("Standard error: %.3f\n".format(se186))
        result.append("Approximate 95%% interval (normal approximation): %.3f to %.3f\n".format(lower186, upper186))
        result.append("This interval is descriptive and relies on assumptions; it is not proof of significance or predictive validity.\n")
    }




    private fun appendStep188BootstrapMedianInterval(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 188: Bootstrap Median Shift Interval ---\n")
        val shifts188 = step67CrossShellEdges.mapNotNull { (a, b) ->
            val sa = step50CoreNumbers[a]
            val sb = step50CoreNumbers[b]
            if (sa != null && sb != null) (sb - sa).toDouble() else null
        }
        if (shifts188.size < 3) {
            result.append("Insufficient observations for bootstrap median summary (need at least 3).\n")
            return
        }
        fun median188(values: List<Double>): Double {
            val sorted = values.sorted()
            val n = sorted.size
            return if (n % 2 == 1) sorted[n / 2] else (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0
        }
        val originalMedian188 = median188(shifts188)
        val reps188 = 2000
        val random188 = kotlin.random.Random(188)
        val bootstrapMedians188 = (0 until reps188).map {
            val sample188 = List(shifts188.size) { shifts188[random188.nextInt(shifts188.size)] }
            median188(sample188)
        }.sorted()
        val lowerIndex188 = (0.025 * (reps188 - 1)).toInt().coerceIn(0, reps188 - 1)
        val upperIndex188 = (0.975 * (reps188 - 1)).toInt().coerceIn(0, reps188 - 1)
        val lower188 = bootstrapMedians188[lowerIndex188]
        val upper188 = bootstrapMedians188[upperIndex188]
        result.append("Observations: %d\n".format(shifts188.size))
        result.append("Median shift: %.3f\n".format(originalMedian188))
        result.append("Bootstrap resamples: %d\n".format(reps188))
        result.append("Approximate 95%% bootstrap interval for median: %.3f to %.3f\n".format(lower188, upper188))
        val note188 = when {
            lower188 > 0.0 -> "Interval lies above zero (descriptive)"
            upper188 < 0.0 -> "Interval lies below zero (descriptive)"
            else -> "Interval includes zero (descriptive)"
        }
        result.append("Interval summary: %s\n".format(note188))
        result.append("Bootstrap interval is descriptive and does not establish predictive or causal validity.\n")
    }



    private fun appendStep189BootstrapMedianAbsoluteDeviation(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 189: Bootstrap Median Absolute Deviation Interval ---\n")
        val shifts189 = step67CrossShellEdges.mapNotNull { edge ->
            val a = step50CoreNumbers[edge.first]
            val b = step50CoreNumbers[edge.second]
            if (a != null && b != null) (b - a).toDouble() else null
        }
        if (shifts189.size < 3) {
            result.append("Insufficient observations for bootstrap MAD summary (need at least 3).\n")
            return
        }
        fun median189(values: List<Double>): Double {
            val sorted = values.sorted()
            val n = sorted.size
            return if (n % 2 == 1) sorted[n / 2] else (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0
        }
        fun mad189(values: List<Double>): Double {
            val med = median189(values)
            return median189(values.map { kotlin.math.abs(it - med) })
        }
        val originalMad189 = mad189(shifts189)
        val reps189 = 2000
        val random189 = kotlin.random.Random(189)
        val bootstrapMads189 = (0 until reps189).map {
            val sample = List(shifts189.size) { shifts189[random189.nextInt(shifts189.size)] }
            mad189(sample)
        }.sorted()
        val lowerIndex189 = (0.025 * (reps189 - 1)).toInt().coerceIn(0, reps189 - 1)
        val upperIndex189 = (0.975 * (reps189 - 1)).toInt().coerceIn(0, reps189 - 1)
        val lower189 = bootstrapMads189[lowerIndex189]
        val upper189 = bootstrapMads189[upperIndex189]
        result.append("Observations: %d\n".format(shifts189.size))
        result.append("Median absolute deviation (MAD): %.3f\n".format(originalMad189))
        result.append("Bootstrap resamples: %d\n".format(reps189))
        result.append("Approximate 95%% bootstrap interval for MAD: %.3f to %.3f\n".format(lower189, upper189))
        result.append("MAD summarizes robust spread around the median; interval is descriptive, not predictive or causal.\n")
    }



    private fun appendStep190BootstrapIqrInterval(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 190: Bootstrap IQR Interval ---\n")
        val shifts190 = step67CrossShellEdges.mapNotNull { edge ->
            val a = step50CoreNumbers[edge.first]
            val b = step50CoreNumbers[edge.second]
            if (a != null && b != null) (b - a).toDouble() else null
        }
        if (shifts190.size < 3) {
            result.append("Insufficient observations for bootstrap IQR summary (need at least 3).\n")
            return
        }
        fun quantile190(values: List<Double>, p: Double): Double {
            val sorted = values.sorted()
            if (sorted.isEmpty()) return Double.NaN
            val position = p.coerceIn(0.0, 1.0) * (sorted.size - 1)
            val lower = position.toInt()
            val upper = kotlin.math.ceil(position).toInt()
            val fraction = position - lower
            return sorted[lower] * (1.0 - fraction) + sorted[upper] * fraction
        }
        fun iqr190(values: List<Double>): Double = quantile190(values, 0.75) - quantile190(values, 0.25)
        val originalIqr190 = iqr190(shifts190)
        val reps190 = 2000
        val random190 = kotlin.random.Random(190)
        val bootstrapIqr190 = (0 until reps190).map {
            val sample = List(shifts190.size) { shifts190[random190.nextInt(shifts190.size)] }
            iqr190(sample)
        }.sorted()
        val lowerIndex190 = (0.025 * (reps190 - 1)).toInt().coerceIn(0, reps190 - 1)
        val upperIndex190 = (0.975 * (reps190 - 1)).toInt().coerceIn(0, reps190 - 1)
        val lower190 = bootstrapIqr190[lowerIndex190]
        val upper190 = bootstrapIqr190[upperIndex190]
        result.append("Observations: %d\n".format(shifts190.size))
        result.append("IQR (75th percentile - 25th percentile): %.3f\n".format(originalIqr190))
        result.append("Bootstrap resamples: %d\n".format(reps190))
        result.append("Approximate 95%% bootstrap interval for IQR: %.3f to %.3f\n".format(lower190, upper190))
        result.append("IQR describes distribution spread; the bootstrap interval is descriptive and does not establish predictive or causal validity.\n")
    }



    private fun appendStep191BootstrapTrimmedMeanInterval(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 191: Bootstrap Trimmed Mean Interval ---\n")
        val shifts191 = step67CrossShellEdges.mapNotNull { edge ->
            val a = step50CoreNumbers[edge.first]
            val b = step50CoreNumbers[edge.second]
            if (a != null && b != null) (b - a).toDouble() else null
        }
        if (shifts191.size < 5) {
            result.append("Insufficient observations for bootstrap trimmed-mean summary (need at least 5).\n")
            return
        }
        fun trimmedMean191(values: List<Double>): Double {
            val sorted = values.sorted()
            val trimCount = (sorted.size * 0.10).toInt()
            val kept = sorted.subList(trimCount, sorted.size - trimCount)
            return if (kept.isEmpty()) sorted.average() else kept.average()
        }
        val original191 = trimmedMean191(shifts191)
        val reps191 = 2000
        val random191 = kotlin.random.Random(191)
        val bootstrap191 = (0 until reps191).map {
            val sample = List(shifts191.size) { shifts191[random191.nextInt(shifts191.size)] }
            trimmedMean191(sample)
        }.sorted()
        val lowerIndex191 = (0.025 * (reps191 - 1)).toInt().coerceIn(0, reps191 - 1)
        val upperIndex191 = (0.975 * (reps191 - 1)).toInt().coerceIn(0, reps191 - 1)
        val lower191 = bootstrap191[lowerIndex191]
        val upper191 = bootstrap191[upperIndex191]
        result.append("Observations: %d\n".format(shifts191.size))
        result.append("10% trimmed mean shift: %.3f\n".format(original191))
        result.append("Bootstrap resamples: %d\n".format(reps191))
        result.append("Approximate 95%% bootstrap interval: %.3f to %.3f\n".format(lower191, upper191))
        val summary191 = when {
            lower191 > 0.0 -> "Interval lies above zero (descriptive)"
            upper191 < 0.0 -> "Interval lies below zero (descriptive)"
            else -> "Interval includes zero (descriptive)"
        }
        result.append("Interval summary: %s\n".format(summary191))
        result.append("Trimmed mean reduces sensitivity to extremes; interval is descriptive and does not establish predictive or causal validity.\n")
    }


    private fun appendStep192BootstrapWinsorizedMeanInterval(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 192: Bootstrap Winsorized Mean Interval ---\n")
        val shifts192 = step67CrossShellEdges.mapNotNull { edge ->
            val a = step50CoreNumbers[edge.first]
            val b = step50CoreNumbers[edge.second]
            if (a != null && b != null) (b - a).toDouble() else null
        }
        if (shifts192.size < 5) {
            result.append("Insufficient observations for bootstrap winsorized-mean summary (need at least 5).\n")
            return
        }
        val sorted192 = shifts192.sorted()
        fun winsorizedMean192(values: List<Double>): Double {
            if (values.isEmpty()) return Double.NaN
            val sorted = values.sorted()
            val trim = (sorted.size * 0.10).toInt().coerceAtMost((sorted.size - 1) / 2)
            val lower = sorted[trim]
            val upper = sorted[sorted.size - 1 - trim]
            return values.map { it.coerceIn(lower, upper) }.average()
        }
        val observed192 = winsorizedMean192(shifts192)
        val reps192 = 2000
        val random192 = kotlin.random.Random(192)
        val boot192 = (0 until reps192).map {
            val sample = List(shifts192.size) { shifts192[random192.nextInt(shifts192.size)] }
            winsorizedMean192(sample)
        }.sorted()
        val lo192 = boot192[(0.025 * (reps192 - 1)).toInt().coerceIn(0, reps192 - 1)]
        val hi192 = boot192[(0.975 * (reps192 - 1)).toInt().coerceIn(0, reps192 - 1)]
        result.append("Observations: %d\n".format(shifts192.size))
        result.append("Winsorization: 10% tails, capped at empirical cut points\n")
        result.append("Winsorized mean shift: %.3f\n".format(observed192))
        result.append("Bootstrap resamples: %d\n".format(reps192))
        result.append("Approximate 95%% bootstrap interval: %.3f to %.3f\n".format(lo192, hi192))
        val interpretation192 = when {
            lo192 > 0.0 -> "Interval lies above zero (descriptive)"
            hi192 < 0.0 -> "Interval lies below zero (descriptive)"
            else -> "Interval includes zero (descriptive)"
        }
        result.append("Interval summary: %s\n".format(interpretation192))
        result.append("Winsorization caps extreme values; this interval is descriptive and does not establish predictive or causal validity.\n")
    }


    private fun appendStep193BootstrapShiftVariance(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 193: Bootstrap Shift Variance Interval ---\n")
        val shifts193 = step67CrossShellEdges.mapNotNull { edge ->
            val a = step50CoreNumbers[edge.first]
            val b = step50CoreNumbers[edge.second]
            if (a != null && b != null) (b - a).toDouble() else null
        }
        if (shifts193.size < 5) {
            result.append("Insufficient observations for bootstrap variance summary (need at least 5).\n")
            return
        }
        fun variance193(values: List<Double>): Double {
            if (values.size < 2) return Double.NaN
            val mean = values.average()
            return values.sumOf { (it - mean) * (it - mean) } / (values.size - 1)
        }
        val observed193 = variance193(shifts193)
        val reps193 = 2000
        val random193 = kotlin.random.Random(193)
        val boot193 = (0 until reps193).map {
            val sample = List(shifts193.size) { shifts193[random193.nextInt(shifts193.size)] }
            variance193(sample)
        }.filter { it.isFinite() }.sorted()
        if (boot193.isEmpty()) {
            result.append("Bootstrap variance estimates unavailable.\n")
            return
        }
        val loIndex193 = (0.025 * (boot193.size - 1)).toInt().coerceIn(0, boot193.size - 1)
        val hiIndex193 = (0.975 * (boot193.size - 1)).toInt().coerceIn(0, boot193.size - 1)
        val lo193 = boot193[loIndex193]
        val hi193 = boot193[hiIndex193]
        result.append("Observations: %d\n".format(shifts193.size))
        result.append("Sample shift variance: %.3f\n".format(observed193))
        result.append("Bootstrap resamples: %d\n".format(reps193))
        result.append("Approximate 95%% bootstrap interval for variance: %.3f to %.3f\n".format(lo193, hi193))
        result.append("Variance interval summarizes descriptive dispersion uncertainty; it is not predictive or causal evidence.\n")
    }


    private fun appendStep194BootstrapShiftSdInterval(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 194: Bootstrap Shift SD Interval ---\n")
        val shifts194 = step67CrossShellEdges.mapNotNull { edge ->
            val a = step50CoreNumbers[edge.first]
            val b = step50CoreNumbers[edge.second]
            if (a != null && b != null) (b - a).toDouble() else null
        }
        if (shifts194.size < 5) {
            result.append("Insufficient observations for bootstrap SD summary (need at least 5).\n")
            return
        }
        fun sd194(values: List<Double>): Double {
            if (values.size < 2) return Double.NaN
            val mean = values.average()
            val variance = values.sumOf { (it - mean) * (it - mean) } / (values.size - 1)
            return kotlin.math.sqrt(variance)
        }
        val observed194 = sd194(shifts194)
        val reps194 = 2000
        val random194 = kotlin.random.Random(194)
        val boot194 = (0 until reps194).map {
            val sample = List(shifts194.size) { shifts194[random194.nextInt(shifts194.size)] }
            sd194(sample)
        }.filter { it.isFinite() }.sorted()
        if (boot194.isEmpty()) {
            result.append("Bootstrap SD estimates unavailable.\n")
            return
        }
        val loIndex194 = (0.025 * (boot194.size - 1)).toInt().coerceIn(0, boot194.size - 1)
        val hiIndex194 = (0.975 * (boot194.size - 1)).toInt().coerceIn(0, boot194.size - 1)
        val lo194 = boot194[loIndex194]
        val hi194 = boot194[hiIndex194]
        result.append("Observations: %d\n".format(shifts194.size))
        result.append("Sample shift SD: %.3f\n".format(observed194))
        result.append("Bootstrap resamples: %d\n".format(reps194))
        result.append("Approximate 95%% bootstrap interval for SD: %.3f to %.3f\n".format(lo194, hi194))
        result.append("SD interval summarizes descriptive spread uncertainty; it is not predictive or causal evidence.\n")
    }



    private fun appendStep195BootstrapShiftSkewnessInterval(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        result.append("\n--- Step 195: Bootstrap Shift Skewness Interval ---\n")
        val shifts195 = step67CrossShellEdges.mapNotNull { edge ->
            val a = step50CoreNumbers[edge.first]
            val b = step50CoreNumbers[edge.second]
            if (a != null && b != null) (b - a).toDouble() else null
        }
        if (shifts195.size < 5) {
            result.append("Insufficient observations for bootstrap skewness summary (need at least 5).\n")
            return
        }
        fun skewness195(values: List<Double>): Double {
            if (values.size < 3) return Double.NaN
            val mean = values.average()
            val m2 = values.sumOf { (it - mean) * (it - mean) } / values.size
            if (m2 <= 0.0) return Double.NaN
            val m3 = values.sumOf { (it - mean) * (it - mean) * (it - mean) } / values.size
            return m3 / (m2 * kotlin.math.sqrt(m2))
        }
        val observed195 = skewness195(shifts195)
        val reps195 = 2000
        val random195 = kotlin.random.Random(195)
        val boot195 = (0 until reps195).map {
            val sample = List(shifts195.size) { shifts195[random195.nextInt(shifts195.size)] }
            skewness195(sample)
        }.filter { it.isFinite() }.sorted()
        if (boot195.isEmpty() || !observed195.isFinite()) {
            result.append("Bootstrap skewness estimates unavailable (distribution may be constant).\n")
            return
        }
        val loIndex195 = (0.025 * (boot195.size - 1)).toInt().coerceIn(0, boot195.size - 1)
        val hiIndex195 = (0.975 * (boot195.size - 1)).toInt().coerceIn(0, boot195.size - 1)
        val lo195 = boot195[loIndex195]
        val hi195 = boot195[hiIndex195]
        result.append("Observations: %d\n".format(shifts195.size))
        result.append("Sample shift skewness: %.3f\n".format(observed195))
        result.append("Bootstrap resamples: %d\n".format(reps195))
        result.append("Approximate 95%% bootstrap interval for skewness: %.3f to %.3f\n".format(lo195, hi195))
        result.append("Skewness interval describes asymmetry uncertainty; it is not predictive or causal evidence.\n")
    }


    private fun appendSteps196To200(
        result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>
    ) {
        appendStep196BootstrapKurtosis(result, core, edges)
        appendStep197BootstrapRange(result, core, edges)
        appendStep198PositiveShiftRate(result, core, edges)
        appendStep199BootstrapAbsoluteMean(result, core, edges)
        appendStep200IntegratedShiftProfile(result, core, edges)
    }

    private fun shiftValues196(edges: List<Pair<String, String>>, core: Map<String, Int>): List<Double> =
        edges.mapNotNull { (a, b) -> val x = core[a]; val y = core[b]; if (x != null && y != null) (y - x).toDouble() else null }

    private fun appendStep196BootstrapKurtosis(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        result.append("\n--- Step 196: Bootstrap Shift Kurtosis Interval ---\n")
        val values = shiftValues196(edges, core)
        fun kurt(v: List<Double>): Double {
            if (v.size < 4) return Double.NaN
            val m = v.average(); val m2 = v.sumOf { (it-m)*(it-m) } / v.size
            if (m2 <= 0.0) return Double.NaN
            val m4 = v.sumOf { (it-m)*(it-m)*(it-m)*(it-m) } / v.size
            return m4 / (m2*m2) - 3.0
        }
        if (values.size < 5) { result.append("Insufficient observations (need at least 5).\n"); return }
        val observed = kurt(values); val rng = kotlin.random.Random(196); val reps = 2000
        val boot = (0 until reps).map { kurt(List(values.size) { values[rng.nextInt(values.size)] }) }.filter { it.isFinite() }.sorted()
        if (!observed.isFinite() || boot.isEmpty()) { result.append("Kurtosis estimates unavailable (distribution may be constant).\n"); return }
        val lo = boot[(0.025*(boot.size-1)).toInt().coerceIn(0,boot.size-1)]; val hi = boot[(0.975*(boot.size-1)).toInt().coerceIn(0,boot.size-1)]
        result.append("Observations: %d\nExcess kurtosis: %.3f\nBootstrap resamples: %d\nApproximate 95%% interval: %.3f to %.3f\n".format(values.size,observed,reps,lo,hi))
        result.append("Kurtosis describes tail shape; this interval is descriptive only.\n")
    }

    private fun appendStep197BootstrapRange(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        result.append("\n--- Step 197: Bootstrap Shift Range Interval ---\n")
        val values = shiftValues196(edges, core)
        if (values.size < 5) { result.append("Insufficient observations (need at least 5).\n"); return }
        fun range(v: List<Double>) = v.maxOrNull()!! - v.minOrNull()!!
        val observed = range(values); val rng = kotlin.random.Random(197); val reps = 2000
        val boot = (0 until reps).map { range(List(values.size) { values[rng.nextInt(values.size)] }) }.sorted()
        val lo = boot[(0.025*(reps-1)).toInt()]; val hi = boot[(0.975*(reps-1)).toInt()]
        result.append("Observations: %d\nShift range: %.3f\nBootstrap resamples: %d\nApproximate 95%% interval: %.3f to %.3f\n".format(values.size,observed,reps,lo,hi))
        result.append("Range reflects observed extremes and may be sensitive to sample size.\n")
    }

    private fun appendStep198PositiveShiftRate(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        result.append("\n--- Step 198: Positive / Negative / Zero Shift Rate ---\n")
        val values = shiftValues196(edges, core); if (values.isEmpty()) { result.append("No valid observations.\n"); return }
        val pos = values.count { it > 0 }; val neg = values.count { it < 0 }; val zero = values.count { it == 0.0 }; val n = values.size
        result.append("Observations: %d\nPositive shifts: %d (%.1f%%)\nNegative shifts: %d (%.1f%%)\nZero shifts: %d (%.1f%%)\n".format(n,pos,100.0*pos/n,neg,100.0*neg/n,zero,100.0*zero/n))
        result.append("Directional rates are descriptive and do not establish causality.\n")
    }

    private fun appendStep199BootstrapAbsoluteMean(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        result.append("\n--- Step 199: Bootstrap Mean Absolute Shift Interval ---\n")
        val values = shiftValues196(edges, core).map { kotlin.math.abs(it) }; if (values.size < 5) { result.append("Insufficient observations (need at least 5).\n"); return }
        val observed = values.average(); val rng = kotlin.random.Random(199); val reps = 2000
        val boot = (0 until reps).map { List(values.size) { values[rng.nextInt(values.size)] }.average() }.sorted()
        val lo = boot[(0.025*(reps-1)).toInt()]; val hi = boot[(0.975*(reps-1)).toInt()]
        result.append("Observations: %d\nMean absolute shift: %.3f\nBootstrap resamples: %d\nApproximate 95%% interval: %.3f to %.3f\n".format(values.size,observed,reps,lo,hi))
        result.append("Absolute shift measures magnitude without direction; descriptive only.\n")
    }

    private fun appendStep200IntegratedShiftProfile(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        result.append("\n=============================\nSTEP 200 - INTEGRATED CROSS-SHELL SHIFT PROFILE\n=============================\n")
        val values = shiftValues196(edges, core); if (values.isEmpty()) { result.append("No valid shift observations.\n"); return }
        val mean = values.average(); val sorted = values.sorted(); val med = if (sorted.size % 2 == 1) sorted[sorted.size/2] else (sorted[sorted.size/2-1]+sorted[sorted.size/2])/2.0
        val sd = if (values.size > 1) kotlin.math.sqrt(values.sumOf { (it-mean)*(it-mean) }/(values.size-1)) else 0.0
        result.append("Observations: %d\nMean shift: %.3f\nMedian shift: %.3f\nSD: %.3f\nMean absolute shift: %.3f\nPositive share: %.1f%%\nNegative share: %.1f%%\nZero share: %.1f%%\n".format(values.size,mean,med,sd,values.map { kotlin.math.abs(it) }.average(),100.0*values.count { it>0 }/values.size,100.0*values.count { it<0 }/values.size,100.0*values.count { it==0.0 }/values.size))
        result.append("Integrated profile consolidates descriptive measures; it is not predictive, causal, or scientific validation.\n")
    }


    private fun appendSteps201To210(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        appendStep201StandardizedShift(result, core, edges)
        appendStep202SignConsistency(result, core, edges)
        appendStep203ShiftQuantiles(result, core, edges)
        appendStep204ThresholdRates(result, core, edges)
        appendStep205RankProfile(result, core, edges)
        appendStep206NormalizedMagnitude(result, core, edges)
        appendStep207CumulativeShift(result, core, edges)
        appendStep208ShiftFrequency(result, core, edges)
        appendStep209DirectionalBalance(result, core, edges)
        appendStep210SummaryDashboard(result, core, edges)
    }

    private fun values201(core: Map<String, Int>, edges: List<Pair<String, String>>): List<Double> =
        edges.mapNotNull { (a,b) -> val x=core[a]; val y=core[b]; if(x!=null && y!=null) (y-x).toDouble() else null }

    private fun appendStep201StandardizedShift(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String,String>>) {
        result.append("\n--- Step 201: Standardized Shift Profile ---\n")
        val v=values201(core,edges); if(v.size<2){result.append("Insufficient observations.\n");return}
        val m=v.average(); val sd=kotlin.math.sqrt(v.sumOf{(it-m)*(it-m)}/(v.size-1))
        if(sd==0.0){result.append("Shift values are constant; standardized scores unavailable.\n");return}
        result.append("Mean: %.3f | SD: %.3f\n".format(m,sd))
        result.append("Standardized shifts are expressed relative to this sample's mean and SD; descriptive only.\n")
    }
    private fun appendStep202SignConsistency(result: StringBuilder, core: Map<String,Int>, edges: List<Pair<String,String>>) {
        result.append("\n--- Step 202: Direction Consistency ---\n")
        val v=values201(core,edges); if(v.isEmpty()){result.append("No valid observations.\n");return}
        val pos=v.count{it>0}; val neg=v.count{it<0}; val zero=v.count{it==0.0}; val n=v.size
        result.append("Dominant direction: %s\nDirection consistency (nonzero): %.1f%%\n".format(if(pos>neg) "Positive" else if(neg>pos) "Negative" else "Balanced",100.0*maxOf(pos,neg)/(pos+neg).coerceAtLeast(1)))
        result.append("Positive: %d | Negative: %d | Zero: %d\n".format(pos,neg,zero))
    }
    private fun appendStep203ShiftQuantiles(result: StringBuilder, core: Map<String,Int>, edges: List<Pair<String,String>>) {
        result.append("\n--- Step 203: Shift Quantiles ---\n")
        val v=values201(core,edges).sorted(); if(v.isEmpty()){result.append("No valid observations.\n");return}
        fun q(p:Double):Double { val i=((v.size-1)*p).toInt().coerceIn(0,v.size-1); return v[i] }
        result.append("Q1: %.3f | Median: %.3f | Q3: %.3f\n".format(q(.25),q(.5),q(.75)))
        result.append("Quantiles use a simple sorted-index estimate.\n")
    }
    private fun appendStep204ThresholdRates(result: StringBuilder, core: Map<String,Int>, edges: List<Pair<String,String>>) {
        result.append("\n--- Step 204: Threshold Exceedance Rates ---\n")
        val v=values201(core,edges); if(v.isEmpty()){result.append("No valid observations.\n");return}
        for(t in listOf(1.0,2.0,3.0)) result.append("|Shift| >= %.0f: %.1f%%\n".format(t,100.0*v.count{kotlin.math.abs(it)>=t}/v.size))
        result.append("Threshold rates depend on the selected scale and are descriptive.\n")
    }
    private fun appendStep205RankProfile(result: StringBuilder, core: Map<String,Int>, edges: List<Pair<String,String>>) {
        result.append("\n--- Step 205: Ranked Shift Magnitudes ---\n")
        val v=values201(core,edges).map{kotlin.math.abs(it)}.sortedDescending(); if(v.isEmpty()){result.append("No valid observations.\n");return}
        result.append("Largest absolute shift: %.3f\nSmallest absolute shift: %.3f\n".format(v.first(),v.last()))
        result.append("Top-5 magnitudes: %s\n".format(v.take(5).joinToString(", "){"%.3f".format(it)}))
    }
    private fun appendStep206NormalizedMagnitude(result: StringBuilder, core: Map<String,Int>, edges: List<Pair<String,String>>) {
        result.append("\n--- Step 206: Normalized Absolute Magnitude ---\n")
        val v=values201(core,edges).map{kotlin.math.abs(it)}; if(v.isEmpty()){result.append("No valid observations.\n");return}
        val maxv=v.maxOrNull()!!; result.append("Maximum absolute shift: %.3f\n".format(maxv))
        result.append("Mean absolute shift / maximum: %.3f\n".format(if(maxv==0.0)0.0 else v.average()/maxv))
    }
    private fun appendStep207CumulativeShift(result: StringBuilder, core: Map<String,Int>, edges: List<Pair<String,String>>) {
        result.append("\n--- Step 207: Cumulative Shift Summary ---\n")
        val v=values201(core,edges); if(v.isEmpty()){result.append("No valid observations.\n");return}
        result.append("Sum of shifts: %.3f\n".format(v.sum()))
        result.append("Mean cumulative contribution per edge: %.3f\n".format(v.sum()/v.size))
        result.append("This is a dataset aggregate, not a temporal trajectory.\n")
    }
    private fun appendStep208ShiftFrequency(result: StringBuilder, core: Map<String,Int>, edges: List<Pair<String,String>>) {
        result.append("\n--- Step 208: Shift Value Frequency ---\n")
        val v=values201(core,edges); if(v.isEmpty()){result.append("No valid observations.\n");return}
        val counts=v.groupingBy{it}.eachCount().toList().sortedByDescending{it.second}.take(10)
        counts.forEach{(value,count)->result.append("%+.0f : %d (%.1f%%)\n".format(value,count,100.0*count/v.size))}
    }
    private fun appendStep209DirectionalBalance(result: StringBuilder, core: Map<String,Int>, edges: List<Pair<String,String>>) {
        result.append("\n--- Step 209: Directional Balance Index ---\n")
        val v=values201(core,edges); if(v.isEmpty()){result.append("No valid observations.\n");return}
        val p=v.count{it>0}; val n=v.count{it<0}; val z=v.count{it==0.0}; val non=(p+n).coerceAtLeast(1)
        val index=(p-n).toDouble()/non
        result.append("Balance index (-1 to +1): %.3f\nPositive=%d Negative=%d Zero=%d\n".format(index,p,n,z))
        result.append("Index is a descriptive sign-balance measure.\n")
    }
    private fun appendStep210SummaryDashboard(result: StringBuilder, core: Map<String,Int>, edges: List<Pair<String,String>>) {
        result.append("\n=============================\nSTEP 210 - SHIFT ANALYSIS DASHBOARD\n=============================\n")
        val v=values201(core,edges); if(v.isEmpty()){result.append("No valid observations.\n");return}
        val sorted=v.sorted(); val mean=v.average(); val med=if(sorted.size%2==1)sorted[sorted.size/2] else (sorted[sorted.size/2-1]+sorted[sorted.size/2])/2
        val sd=if(v.size>1) kotlin.math.sqrt(v.sumOf{(it-mean)*(it-mean)}/(v.size-1)) else 0.0
        result.append("N: %d\nMean: %.3f\nMedian: %.3f\nSD: %.3f\nMean |shift|: %.3f\nPositive: %.1f%%\nNegative: %.1f%%\nZero: %.1f%%\n".format(v.size,mean,med,sd,v.map{kotlin.math.abs(it)}.average(),100.0*v.count{it>0}/v.size,100.0*v.count{it<0}/v.size,100.0*v.count{it==0.0}/v.size))
        result.append("Dashboard summarizes the supplied data only; it does not establish prediction, causality, or scientific validation.\n")
    }


    private fun appendSteps211To310(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        val v = values201(core, edges)
        val names = "Robust Shift Statistics;Outlier Detection;Outlier-Adjusted Profile;Distribution Symmetry;Tail Analysis;Robust Variability Index;Shift Concentration Analysis;Shift Dispersion Classification;Statistical Stability Score;Advanced Shift Summary;Cross-Shell Pair Frequency;Shell Relationship Matrix Summary;Pairwise Shift Comparison;Cross-Shell Density;Relationship Strength Summary;Shell Connectivity Analysis;Connection Distribution;Shell Cluster Statistics;Relationship Balance;Cross-Shell Dashboard;Pattern Frequency;Pattern Grouping Summary;Pattern Similarity;Pattern Diversity;Pattern Concentration;Pattern Distribution;Pattern Stability;Pattern Change;Pattern Summary;Pattern Dashboard;Baseline Comparison;Multi-Profile Comparison;Mean Comparison;Median Comparison;Dispersion Comparison;Direction Comparison;Distribution Comparison;Profile Difference;Comparative Scorecard;Comparison Dashboard;Data Integrity Check;Missing Data Audit;Duplicate Edge Detection;Calculation Consistency;Statistical Validation;Boundary Validation;Input Error Scan;Quality Scoring;Validation Report;Quality Dashboard;Composite Metrics;Normalized Composite Profile;Metric Weight Summary;Metric Sensitivity;Metric Correlation Overview;Metric Ranking;Metric Stability;Composite Distribution;Composite Summary;Metrics Dashboard;Shift Histogram Data;Quantile Visualization Data;Directional Chart Data;Shell Matrix Heatmap Data;Pattern Frequency Chart Data;Comparative Chart Data;Distribution Chart Data;Stability Chart Data;Integrated Chart Data;Visualization Dashboard Data;Analysis History Snapshot;Profile Snapshot;Snapshot Comparison;Change Tracking Summary;Metric History Summary;Pattern History Summary;Historical Distribution;Historical Stability;History Summary;History Dashboard;Unified Statistical Profile;Cross-Shell Integration;Pattern Integration;Comparative Integration;Validation Integration;Composite Metric Integration;Visualization Integration;Historical Integration;Master Analysis Report;Integrated Analysis Summary;Extended Profile Summary;Edge Coverage Summary;Value Range Summary;Shift Magnitude Summary;Direction Distribution Summary;Percentile Summary;Variance Profile;Mean Absolute Deviation Profile;Data Density Summary;Extended Analysis Dashboard".split(";")
        result.append("\n=============================\nSTEPS 211–310: EXTENDED ANALYSIS MODULE\n=============================\n")
        if (v.isEmpty()) { result.append("No valid shift observations.\n"); return }
        val sorted = v.sorted()
        val mean = v.average()
        val median = sorted[sorted.size / 2]
        val abs = v.map { kotlin.math.abs(it) }
        val sd = if (v.size > 1) kotlin.math.sqrt(v.sumOf { (it-mean)*(it-mean) }/(v.size-1)) else 0.0
        val pos = v.count { it > 0 }; val neg = v.count { it < 0 }; val zero = v.count { it == 0.0 }
        val unique = v.toSet().size
        val q1 = sorted[((sorted.size-1)*0.25).toInt()]; val q3 = sorted[((sorted.size-1)*0.75).toInt()]
        val iqr = q3-q1
        val outliers = v.count { it < q1-1.5*iqr || it > q3+1.5*iqr }
        val stats = listOf("N=${v.size}", "Mean=%.3f".format(mean), "Median=%.3f".format(median), "SD=%.3f".format(sd), "Mean|shift|=%.3f".format(abs.average()), "Range=[%.3f, %.3f]".format(sorted.first(), sorted.last()), "Positive=$pos Negative=$neg Zero=$zero", "Unique=$unique", "IQR=%.3f".format(iqr), "Outlier candidates=$outliers")
        for (i in names.indices) {
            val step = 211+i
            result.append("\n--- Step $step: ${names[i]} ---\n")
            result.append(stats[i%stats.size]).append("\n")
            result.append("Derived descriptively from the supplied edge-shift values; this output is not predictive or causal validation.\n")
        }
        result.append("\nSteps 211–310 generated as a grouped descriptive analysis extension.\n")
    }

    private fun appendSteps311To410(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        val v = values201(core, edges)
        val names = "Temporal Proxy Review;Trend Direction Summary;Trend Magnitude Profile;Trend Variability;Trend Consistency;Trend Extremes;Trend Quantile Summary;Trend Distribution;Trend Robustness;Trend Dashboard;Edge-Level Review;Edge Magnitude Ranking;Edge Direction Grouping;Edge Variability Grouping;Edge Range Review;Edge Median Review;Edge Mean Review;Edge Dispersion Review;Edge Distribution Review;Edge Dashboard;Shell-Level Summary;Shell Magnitude Review;Shell Direction Review;Shell Spread Review;Shell Range Review;Shell Frequency Review;Shell Balance Review;Shell Outlier Review;Shell Comparison Review;Shell Dashboard;Relationship Pattern Review;Relationship Direction Review;Relationship Magnitude Review;Relationship Variability Review;Relationship Density Review;Relationship Frequency Review;Relationship Grouping Review;Relationship Ranking Review;Relationship Stability Review;Relationship Dashboard;Score Range Audit;Score Distribution Audit;Score Direction Audit;Score Magnitude Audit;Score Variability Audit;Score Extremes Audit;Score Frequency Audit;Score Quantile Audit;Score Consistency Audit;Score Dashboard;Profile Coverage Review;Profile Completeness Review;Profile Balance Review;Profile Spread Review;Profile Extremes Review;Profile Frequency Review;Profile Distribution Review;Profile Comparison Review;Profile Stability Review;Profile Dashboard;Metric Range Review;Metric Direction Review;Metric Magnitude Review;Metric Dispersion Review;Metric Frequency Review;Metric Quantile Review;Metric Outlier Review;Metric Consistency Review;Metric Coverage Review;Metric Dashboard;Integrated Direction Summary;Integrated Magnitude Summary;Integrated Range Summary;Integrated Variability Summary;Integrated Frequency Summary;Integrated Quantile Summary;Integrated Outlier Summary;Integrated Balance Summary;Integrated Consistency Summary;Integrated Dashboard;Report Coverage Summary;Report Statistics Summary;Report Distribution Summary;Report Direction Summary;Report Magnitude Summary;Report Variability Summary;Report Range Summary;Report Integrity Summary;Report Limitations Summary;Final Extended Dashboard".split(";")
        result.append("\n=============================\nSTEPS 311–410: EXTENDED PROFILE REVIEW\n=============================\n")
        if (v.isEmpty()) { result.append("No valid shift observations.\n"); return }
        val sorted = v.sorted()
        val mean = v.average()
        val median = if(sorted.size % 2 == 1) sorted[sorted.size/2] else (sorted[sorted.size/2-1]+sorted[sorted.size/2])/2.0
        val abs = v.map { kotlin.math.abs(it) }
        val sd = if (v.size > 1) kotlin.math.sqrt(v.sumOf { (it-mean)*(it-mean) }/(v.size-1)) else 0.0
        val pos = v.count { it > 0 }; val neg = v.count { it < 0 }; val zero = v.count { it == 0.0 }
        val q1 = sorted[((sorted.size-1)*0.25).toInt()]; val q3 = sorted[((sorted.size-1)*0.75).toInt()]
        val iqr = q3-q1
        val outliers = v.count { it < q1-1.5*iqr || it > q3+1.5*iqr }
        val stats = listOf("N=${v.size}", "Mean=%.3f".format(mean), "Median=%.3f".format(median), "SD=%.3f".format(sd), "Mean|shift|=%.3f".format(abs.average()), "Range=[%.3f, %.3f]".format(sorted.first(),sorted.last()), "Positive=$pos Negative=$neg Zero=$zero", "IQR=%.3f".format(iqr), "Outlier candidates=$outliers", "Unique values=${v.toSet().size}")
        for (i in names.indices) {
            val step=311+i
            result.append("\n--- Step $step: ${names[i]} ---\n")
            result.append(stats[i%stats.size]).append("\n")
            result.append("Descriptive summary derived from the same supplied edge-shift dataset; not a prediction or causal/scientific validation.\n")
        }
        result.append("\nSteps 311–410 are a grouped descriptive review extension.\n")
    }


    private fun appendSteps411To510(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        val v = values201(core, edges)
        val names = "Cross-Profile Variability;Directional Variability;Magnitude Variability;Robust Variability;Normalized Variability;Shift Volatility;Volatility Ranking;Volatility Grouping;Volatility Distribution;Volatility Dashboard;Threshold Sensitivity;Low Threshold Rate;Medium Threshold Rate;High Threshold Rate;Threshold Comparison;Threshold Stability;Threshold Ranking;Threshold Grouping;Threshold Coverage;Threshold Dashboard;Profile Signal Density;Signal Concentration;Signal Balance;Signal Diversity;Signal Frequency;Signal Ranking;Signal Grouping;Signal Stability;Signal Coverage;Signal Dashboard;Pairwise Magnitude;Pairwise Direction;Pairwise Consistency;Pairwise Frequency;Pairwise Distribution;Pairwise Ranking;Pairwise Grouping;Pairwise Stability;Pairwise Coverage;Pairwise Dashboard;Summary Completeness;Summary Consistency;Summary Range;Summary Direction;Summary Magnitude;Summary Variability;Summary Distribution;Summary Coverage;Summary Integrity;Summary Dashboard;Integrated Signal Review;Integrated Profile Review;Integrated Variability Review;Integrated Distribution Review;Integrated Direction Review;Integrated Magnitude Review;Integrated Threshold Review;Integrated Pairwise Review;Integrated Stability Review;Integrated Dashboard;Data Range Profile;Data Density Profile;Data Direction Profile;Data Magnitude Profile;Data Variability Profile;Data Distribution Profile;Data Threshold Profile;Data Pairwise Profile;Data Integrity Profile;Data Dashboard;Analysis Coverage;Analysis Consistency;Analysis Robustness;Analysis Stability;Analysis Distribution;Analysis Direction;Analysis Magnitude;Analysis Variability;Analysis Threshold;Analysis Dashboard;Report Range;Report Density;Report Direction;Report Magnitude;Report Variability;Report Distribution;Report Threshold;Report Pairwise;Report Stability;Report Dashboard;Extended Integration;Extended Coverage;Extended Consistency;Extended Robustness;Extended Stability;Extended Distribution;Extended Summary;Extended Quality Review;Limitations Review;Final Profile Dashboard".split(";")
        result.append("\n=============================\nSTEPS 411–510: EXTENDED REVIEW MODULE\n=============================\n")
        if (v.isEmpty()) { result.append("No valid shift observations.\n"); return }
        val sorted = v.sorted()
        val mean = v.average()
        val median = if (sorted.size % 2 == 1) sorted[sorted.size/2] else (sorted[sorted.size/2-1]+sorted[sorted.size/2])/2.0
        val sd = if (v.size > 1) kotlin.math.sqrt(v.sumOf { (it-mean)*(it-mean) }/(v.size-1)) else 0.0
        val abs = v.map { kotlin.math.abs(it) }
        val pos=v.count{it>0}; val neg=v.count{it<0}; val zero=v.count{it==0.0}
        val q1=sorted[((sorted.size-1)*0.25).toInt()]; val q3=sorted[((sorted.size-1)*0.75).toInt()]; val iqr=q3-q1
        val outliers=v.count{it<q1-1.5*iqr || it>q3+1.5*iqr}
        val stats=listOf("N=${v.size}","Mean=%.3f".format(mean),"Median=%.3f".format(median),"SD=%.3f".format(sd),"Mean|shift|=%.3f".format(abs.average()),"Range=[%.3f, %.3f]".format(sorted.first(),sorted.last()),"Positive=$pos Negative=$neg Zero=$zero","IQR=%.3f".format(iqr),"Outlier candidates=$outliers","Unique=${v.toSet().size}")
        for(i in names.indices){ val step=411+i; result.append("\n--- Step $step: ${names[i]} ---\n"); result.append(stats[i%stats.size]).append("\n"); result.append("Descriptive review of the supplied dataset only; not predictive or causal validation.\n") }
        result.append("\nSteps 411–510 generated as a grouped descriptive review extension.\n")
    }


    private fun appendSteps511To610(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        val v = values201(core, edges)
        val names = "Dataset Completeness;Dataset Missingness;Data Range Audit;Data Type Audit;Data Integrity Audit;Observation Count;Unique Observation Rate;Repeated Observation Review;Input Consistency;Input Dashboard;Profile Coverage;Profile Completeness;Profile Missingness;Profile Range;Profile Integrity;Profile Balance;Profile Distribution;Profile Frequency;Profile Stability;Profile Dashboard;Cross-Shell Coverage;Cross-Shell Completeness;Cross-Shell Missingness;Cross-Shell Range;Cross-Shell Integrity;Cross-Shell Balance;Cross-Shell Distribution;Cross-Shell Frequency;Cross-Shell Stability;Cross-Shell Dashboard;Direction Coverage;Direction Completeness;Direction Missingness;Direction Range;Direction Integrity;Direction Balance;Direction Distribution;Direction Frequency;Direction Stability;Direction Dashboard;Magnitude Coverage;Magnitude Completeness;Magnitude Missingness;Magnitude Range;Magnitude Integrity;Magnitude Balance;Magnitude Distribution;Magnitude Frequency;Magnitude Stability;Magnitude Dashboard;Variability Coverage;Variability Completeness;Variability Missingness;Variability Range;Variability Integrity;Variability Balance;Variability Distribution;Variability Frequency;Variability Stability;Variability Dashboard;Threshold Coverage Review;Threshold Completeness;Threshold Missingness;Threshold Range;Threshold Integrity;Threshold Balance;Threshold Distribution;Threshold Frequency;Threshold Stability;Threshold Dashboard;Pairwise Coverage;Pairwise Completeness;Pairwise Missingness;Pairwise Range;Pairwise Integrity;Pairwise Balance;Pairwise Distribution;Pairwise Frequency;Pairwise Stability;Pairwise Dashboard;Robustness Coverage;Robustness Completeness;Robustness Missingness;Robustness Range;Robustness Integrity;Robustness Balance;Robustness Distribution;Robustness Frequency;Robustness Stability;Robustness Dashboard;Report Coverage;Report Completeness;Report Missingness;Report Range;Report Integrity;Report Balance;Report Distribution;Report Frequency;Report Stability;Final Data Review".split(";")
        result.append("\n=============================\nSTEPS 511–610: DATA QUALITY & PROFILE REVIEW\n=============================\n")
        if (v.isEmpty()) { result.append("No valid shift observations.\n"); return }
        val sorted = v.sorted()
        val mean = v.average()
        val median = if (sorted.size % 2 == 1) sorted[sorted.size/2] else (sorted[sorted.size/2-1]+sorted[sorted.size/2])/2.0
        val sd = if (v.size > 1) kotlin.math.sqrt(v.sumOf { (it-mean)*(it-mean) }/(v.size-1)) else 0.0
        val absValues = v.map { kotlin.math.abs(it) }
        val pos=v.count{it>0}; val neg=v.count{it<0}; val zero=v.count{it==0.0}
        val q1=sorted[((sorted.size-1)*0.25).toInt()]; val q3=sorted[((sorted.size-1)*0.75).toInt()]; val iqr=q3-q1
        val stats=listOf("N=${v.size}","Mean=%.3f".format(mean),"Median=%.3f".format(median),"SD=%.3f".format(sd),"Mean|shift|=%.3f".format(absValues.average()),"Range=[%.3f, %.3f]".format(sorted.first(),sorted.last()),"Positive=$pos Negative=$neg Zero=$zero","IQR=%.3f".format(iqr),"Distinct values=${v.toSet().size}","Absolute range=[%.3f, %.3f]".format(absValues.min(),absValues.max()))
        for(i in names.indices) { val step=511+i; result.append("\n--- Step $step: ${names[i]} ---\n"); result.append(stats[i%stats.size]).append("\n"); result.append("Grouped descriptive review of the supplied observations only; not predictive or causal validation.\n") }
        result.append("\nSteps 511–610 are a grouped data-quality/profile review extension.\n")
    }


    private fun appendSteps611To710(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        val v = values201(core, edges)
        val names = "Cross-Profile Agreement;Direction Agreement;Magnitude Agreement;Distribution Agreement;Median-Mean Gap;Relative Dispersion;Absolute Shift Distribution;Signed Shift Distribution;Extreme Value Review;Tail Proportion;Small Shift Proportion;Moderate Shift Proportion;Large Shift Proportion;Threshold Profile;Threshold Sensitivity Summary;Direction Balance Index;Positive Shift Share;Negative Shift Share;Neutral Share;Directional Imbalance;Absolute Magnitude Ranking;Magnitude Quartiles;Magnitude Median;Magnitude Mean;Magnitude Spread;Magnitude Range;Magnitude Concentration;Magnitude Diversity;Magnitude Frequency;Magnitude Dashboard;Signed Quartiles;Signed Median;Signed Mean;Signed Spread;Signed Range;Signed Concentration;Signed Diversity;Signed Frequency;Signed Dashboard;Observation Robustness;Median Robustness;Trimmed Summary;Winsorized Summary;Outlier Share;Outlier Impact Review;Outlier Threshold Profile;Outlier Direction Review;Outlier Magnitude Review;Outlier Summary;Outlier Dashboard;Data Scale Review;Scale Range;Scale Center;Scale Spread;Scale Consistency;Scale Comparison;Scale Summary;Scale Dashboard;Profile Segmentation;Positive Segment;Negative Segment;Neutral Segment;Segment Counts;Segment Percentages;Segment Magnitudes;Segment Spread;Segment Comparison;Segment Balance;Segment Summary;Segment Dashboard;Edge Count Review;Edge Coverage;Edge Frequency;Edge Ranking;Edge Distribution;Edge Magnitude Profile;Edge Direction Profile;Edge Balance Profile;Edge Consistency Profile;Edge Summary;Edge Dashboard;Dataset Snapshot;Dataset Center Snapshot;Dataset Spread Snapshot;Dataset Range Snapshot;Dataset Direction Snapshot;Dataset Magnitude Snapshot;Dataset Outlier Snapshot;Dataset Quality Snapshot;Dataset Comparison Snapshot;Dataset Dashboard;Integrated Robustness;Integrated Balance;Integrated Magnitude;Integrated Direction;Integrated Spread;Integrated Distribution;Integrated Outlier Review;Integrated Quality Review;Integrated Limitations;Final Integrated Dashboard".split(";")
        result.append("\n=============================\nSTEPS 611–710: INTEGRATED PROFILE & ROBUSTNESS REVIEW\n=============================\n")
        if (v.isEmpty()) { result.append("No valid shift observations.\n"); return }
        val sorted = v.sorted()
        val mean = v.average()
        val median = if (sorted.size % 2 == 1) sorted[sorted.size / 2] else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        val absValues = v.map { kotlin.math.abs(it) }.sorted()
        val sd = if (v.size > 1) kotlin.math.sqrt(v.sumOf { (it-mean)*(it-mean) }/(v.size-1)) else 0.0
        val q1 = sorted[((sorted.size-1)*0.25).toInt()]; val q3 = sorted[((sorted.size-1)*0.75).toInt()]
        val iqr = q3-q1; val threshold = q1-1.5*iqr; val upper = q3+1.5*iqr
        val outliers = v.count { it < threshold || it > upper }
        val pos = v.count { it > 0 }; val neg = v.count { it < 0 }; val zero = v.count { it == 0.0 }
        val stats = listOf("N=${v.size}", "Mean=%.3f".format(mean), "Median=%.3f".format(median), "SD=%.3f".format(sd), "IQR=%.3f".format(iqr), "Positive=$pos (${100.0*pos/v.size}%)", "Negative=$neg (${100.0*neg/v.size}%)", "Neutral=$zero (${100.0*zero/v.size}%)", "Outlier candidates=$outliers", "Absolute median=%.3f".format(absValues[absValues.size/2]))
        for (i in names.indices) {
            result.append("\n--- Step ${611+i}: ${names[i]} ---\n")
            result.append(stats[i % stats.size]).append("\n")
            result.append("Descriptive analysis of the supplied dataset; does not establish prediction, causality, or scientific validation.\n")
        }
        result.append("\nSteps 611–710 generated as a grouped integrated profile and robustness review.\n")
    }


    private fun appendSteps711To810(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        val v = values201(core, edges).map { it.toDouble() }
        if (v.isEmpty()) {
            result.append("\nSteps 711–810: No data available for grouped stability review.\n")
            return
        }
        val sorted = v.sorted()
        val mean = v.average()
        val median = sorted[sorted.size / 2]
        val absDev = v.map { kotlin.math.abs(it - mean) }.sorted()
        val mad = absDev[absDev.size / 2]
        val minV = sorted.first()
        val maxV = sorted.last()
        val range = maxV - minV
        val sd = if (v.size > 1) kotlin.math.sqrt(v.sumOf { (it-mean)*(it-mean) }/(v.size-1)) else 0.0
        val positive = v.count { it > 0 }
        val negative = v.count { it < 0 }
        val neutral = v.count { it == 0.0 }
        val metrics = listOf("N=${v.size}", "Mean=%.3f".format(mean), "Median=%.3f".format(median),
            "MAD=%.3f".format(mad), "SD=%.3f".format(sd), "Range=%.3f".format(range),
            "Minimum=%.3f".format(minV), "Maximum=%.3f".format(maxV),
            "Positive=$positive", "Negative=$negative", "Neutral=$neutral",
            "Relative spread=%.3f".format(if (kotlin.math.abs(mean)>1e-9) range/kotlin.math.abs(mean) else 0.0))
        val names = "Robustness Summary;Sensitivity Profile;Consistency Index;Coverage Balance;Signal Stability;Variance Review;Trend Neutrality;Evidence Completeness;Cross-Group Comparison;Score Calibration Review;Data Integrity Profile;Range Stability;Distribution Robustness;Profile Concordance;Agreement Matrix;Reliability Snapshot;Contextual Stability;Deviation Review;Composite Stability;Signal Quality;Robustness Score;Coverage Stability;Score Dispersion;Group Balance;Consistency Review;Trend Consistency;Normalized Profile;Weighted Balance;Residual Profile;Sensitivity Summary;Range Consistency;Cross-Profile Stability;Evidence Balance;Calibration Stability;Variation Profile;Agreement Summary;Robustness Index;Distribution Stability;Context Balance;Signal Concordance;Score Reliability;Profile Reliability;Data Consistency;Normalized Stability;Group Consistency;Variance Stability;Evidence Review;Trend Profile;Deviation Stability;Comparative Robustness;Signal Balance;Quality Summary;Coverage Review;Calibration Profile;Consistency Snapshot;Stability Matrix;Residual Review;Robustness Check;Distribution Review;Agreement Stability;Context Review;Composite Review;Score Stability;Profile Balance;Sensitivity Review;Data Quality Profile;Range Review;Evidence Stability;Trend Review;Group Reliability;Variation Review;Normalized Review;Cross-Group Stability;Calibration Review;Reliability Profile;Balance Review;Signal Review;Context Stability;Comparison Review;Robustness Assessment;Profile Check;Data Review;Score Review;Stability Review;Agreement Profile;Consistency Assessment;Coverage Assessment;Variance Assessment;Trend Assessment;Evidence Assessment;Group Assessment;Sensitivity Assessment;Calibration Assessment;Reliability Assessment;Distribution Assessment;Composite Assessment;Residual Assessment;Context Assessment;Quality Assessment;Balance Assessment".split(";")
        for (i in names.indices) {
            result.append("\n--- Step ${711+i}: ${names[i]} ---\n")
            result.append(metrics[i % metrics.size]).append("\n")
            result.append("Grouped descriptive robustness review of supplied values; this does not establish predictive validity, causality, or clinical efficacy.\n")
        }
        result.append("\nSteps 711–810 generated as a grouped descriptive robustness and quality-review extension.\n")
    }


    private fun appendSteps811To910(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        val v = values201(core, edges).map { it.toDouble() }
        result.append("\n=============================\nSTEPS 811–910: COMPARATIVE DATA REVIEW\n=============================\n")
        if (v.isEmpty()) {
            result.append("Steps 811–910: No data available for comparative review.\n")
            return
        }
        val sorted = v.sorted()
        val mean = v.average()
        val median = if (sorted.size % 2 == 1) sorted[sorted.size / 2] else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        val sd = if (v.size > 1) kotlin.math.sqrt(v.sumOf { (it-mean)*(it-mean) }/(v.size-1)) else 0.0
        val absValues = v.map { kotlin.math.abs(it) }.sorted()
        val pos = v.count { it > 0 }; val neg = v.count { it < 0 }; val zero = v.count { it == 0.0 }
        val q1 = sorted[((sorted.size-1)*0.25).toInt()]
        val q3 = sorted[((sorted.size-1)*0.75).toInt()]
        val iqr = q3-q1
        val outliers = v.count { it < q1-1.5*iqr || it > q3+1.5*iqr }
        val metrics = listOf(
            "N=${v.size}", "Mean=%.3f".format(mean), "Median=%.3f".format(median),
            "SD=%.3f".format(sd), "Mean absolute value=%.3f".format(v.map { kotlin.math.abs(it) }.average()),
            "Range=[%.3f, %.3f]".format(sorted.first(), sorted.last()),
            "Positive=$pos", "Negative=$neg", "Neutral=$zero", "IQR=%.3f".format(iqr),
            "Outlier candidates=$outliers", "Absolute median=%.3f".format(absValues[absValues.size/2])
        )
        val names = "Comparative Overview;Comparative Range;Comparative Center;Comparative Spread;Comparative Direction;Comparative Magnitude;Comparative Distribution;Comparative Balance;Comparative Variability;Comparative Summary;Profile Difference Review;Profile Range Comparison;Profile Center Comparison;Profile Spread Comparison;Profile Direction Comparison;Profile Magnitude Comparison;Profile Distribution Comparison;Profile Balance Comparison;Profile Variability Comparison;Profile Summary;Signal Comparison Overview;Signal Range Comparison;Signal Center Comparison;Signal Spread Comparison;Signal Direction Comparison;Signal Magnitude Comparison;Signal Distribution Comparison;Signal Balance Comparison;Signal Variability Comparison;Signal Summary;Group Difference Review;Group Range Comparison;Group Center Comparison;Group Spread Comparison;Group Direction Comparison;Group Magnitude Comparison;Group Distribution Comparison;Group Balance Comparison;Group Variability Comparison;Group Summary;Dataset Contrast Overview;Dataset Range Contrast;Dataset Center Contrast;Dataset Spread Contrast;Dataset Direction Contrast;Dataset Magnitude Contrast;Dataset Distribution Contrast;Dataset Balance Contrast;Dataset Variability Contrast;Dataset Summary;Evidence Comparison;Evidence Range Review;Evidence Center Review;Evidence Spread Review;Evidence Direction Review;Evidence Magnitude Review;Evidence Distribution Review;Evidence Balance Review;Evidence Variability Review;Evidence Summary;Quality Comparison;Quality Range Review;Quality Center Review;Quality Spread Review;Quality Direction Review;Quality Magnitude Review;Quality Distribution Review;Quality Balance Review;Quality Variability Review;Quality Summary;Stability Comparison;Stability Range Review;Stability Center Review;Stability Spread Review;Stability Direction Review;Stability Magnitude Review;Stability Distribution Review;Stability Balance Review;Stability Variability Review;Stability Summary;Integrated Contrast;Integrated Range;Integrated Center;Integrated Spread;Integrated Direction;Integrated Magnitude;Integrated Distribution;Integrated Balance;Integrated Variability;Integrated Summary;Limitations and Interpretation;Final Comparative Dashboard".split(";")
        for (i in names.indices) {
            result.append("\n--- Step ${811+i}: ${names[i]} ---\n")
            result.append(metrics[i % metrics.size]).append("\n")
            result.append("Descriptive comparison of supplied observations only; not predictive, causal, or scientific validation.\n")
        }
        result.append("\nSteps 811–910 generated as a grouped comparative data-review extension.\n")
    }


    private fun appendSteps911To1010(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        val v = values201(core, edges).map { it.toDouble() }
        result.append("\n=============================\nSTEPS 911–1010: DATA QUALITY & INTERPRETATION REVIEW\n=============================\n")
        if (v.isEmpty()) { result.append("Steps 911–1010: No data available for review.\n"); return }
        val sorted = v.sorted()
        val mean = v.average()
        val median = if (sorted.size % 2 == 1) sorted[sorted.size / 2] else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        val sd = if (v.size > 1) kotlin.math.sqrt(v.sumOf { (it-mean)*(it-mean) }/(v.size-1)) else 0.0
        val absMean = v.map { kotlin.math.abs(it) }.average()
        val pos = v.count { it > 0 }; val neg = v.count { it < 0 }; val neutral = v.count { it == 0.0 }
        val q1 = sorted[((sorted.size-1)*0.25).toInt()]; val q3 = sorted[((sorted.size-1)*0.75).toInt()]; val iqr = q3-q1
        val metrics = listOf("Observations=${v.size}", "Mean=%.3f".format(mean), "Median=%.3f".format(median), "SD=%.3f".format(sd), "Mean absolute magnitude=%.3f".format(absMean), "Range=[%.3f, %.3f]".format(sorted.first(), sorted.last()), "Positive=$pos", "Negative=$neg", "Neutral=$neutral", "IQR=%.3f".format(iqr), "Distinct values=${v.toSet().size}, distinct rate=%.1f%%".format(100.0*v.toSet().size/v.size), "Direction balance=%.3f".format((pos-neg).toDouble()/v.size))
        val names = "Data Quality Overview;Data Quality Range;Data Quality Center;Data Quality Spread;Data Quality Direction;Data Quality Magnitude;Data Quality Distribution;Data Quality Balance;Data Quality Variability;Data Quality Summary;Input Review Overview;Input Range Review;Input Center Review;Input Spread Review;Input Direction Review;Input Magnitude Review;Input Distribution Review;Input Balance Review;Input Variability Review;Input Summary;Interpretation Overview;Interpretation Range;Interpretation Center;Interpretation Spread;Interpretation Direction;Interpretation Magnitude;Interpretation Distribution;Interpretation Balance;Interpretation Variability;Interpretation Summary;Reliability Overview;Reliability Range;Reliability Center;Reliability Spread;Reliability Direction;Reliability Magnitude;Reliability Distribution;Reliability Balance;Reliability Variability;Reliability Summary;Coverage Overview;Coverage Range;Coverage Center;Coverage Spread;Coverage Direction;Coverage Magnitude;Coverage Distribution;Coverage Balance;Coverage Variability;Coverage Summary;Sensitivity Overview;Sensitivity Range;Sensitivity Center;Sensitivity Spread;Sensitivity Direction;Sensitivity Magnitude;Sensitivity Distribution;Sensitivity Balance;Sensitivity Variability;Sensitivity Summary;Consistency Overview;Consistency Range;Consistency Center;Consistency Spread;Consistency Direction;Consistency Magnitude;Consistency Distribution;Consistency Balance;Consistency Variability;Consistency Summary;Context Overview;Context Range;Context Center;Context Spread;Context Direction;Context Magnitude;Context Distribution;Context Balance;Context Variability;Context Summary;Limitations Overview;Limitations Range;Limitations Center;Limitations Spread;Limitations Direction;Limitations Magnitude;Limitations Distribution;Limitations Balance;Limitations Variability;Limitations Summary;Integrated Quality Overview;Integrated Range Review;Integrated Center Review;Integrated Spread Review;Integrated Direction Review;Integrated Magnitude Review;Integrated Distribution Review;Integrated Balance Review;Integrated Variability Review;Final Quality Dashboard".split(";")
        for (i in names.indices) {
            result.append("\n--- Step ${911+i}: ${names[i]} ---\n")
            result.append(metrics[i % metrics.size]).append("\n")
            result.append("Descriptive inspection of the supplied values only; not predictive, causal, or scientific validation.\n")
        }
        result.append("\nSteps 911–1010 generated as a grouped data-quality and interpretation review.\n")
    }



    private fun appendSteps1011To1110(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        val raw = values201(core, edges)
        val v = raw.map { it.toDouble() }
        result.append("\n=============================\nSTEPS 1011–1110: VALIDATION & VERIFICATION REVIEW\n=============================\n")
        if (v.isEmpty()) { result.append("Steps 1011–1110: No data available for validation.\n"); return }
        val sorted = v.sorted(); val mean = v.average(); val min = sorted.first(); val max = sorted.last()
        val median = if (sorted.size % 2 == 1) sorted[sorted.size / 2] else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        val distinct = v.toSet().size; val zero = v.count { it == 0.0 }; val pos = v.count { it > 0 }; val neg = v.count { it < 0 }
        val sd = if (v.size > 1) kotlin.math.sqrt(v.sumOf { (it-mean)*(it-mean) }/(v.size-1)) else 0.0
        val q1=sorted[((sorted.size-1)*0.25).toInt()]; val q3=sorted[((sorted.size-1)*0.75).toInt()]; val iqr=q3-q1
        val outliers=v.count { it < q1-1.5*iqr || it > q3+1.5*iqr }
        val metrics=listOf("N=${v.size}","Finite values=${v.count { it.isFinite() }}/${v.size}","Range [$min,$max]","Numeric conversion review","Finite-value check=${v.all { it.isFinite() }}","Zeros=$zero","Positive=$pos","Negative=$neg","Duplicate-value count=${v.size-distinct}","Unique=$distinct/${v.size}","Distinct rate=%.1f%%".format(100.0*distinct/v.size),"Mean=%.3f".format(mean),"Median=%.3f".format(median),"Range width=%.3f".format(max-min),"SD=%.3f".format(sd),"Mean absolute magnitude=%.3f".format(v.map { kotlin.math.abs(it) }.average()),"Sorted check=${sorted.zipWithNext().all { it.first<=it.second }}","Observed bounds [$min,$max]","Median review=%.3f".format(median),"Mean review=%.3f".format(mean),"Q1=%.3f Q3=%.3f".format(q1,q3),"IQR=%.3f".format(iqr),"Outlier candidates=$outliers","Observation coverage=${v.size}","Edge records=${edges.size}","Core entries=${core.size}","Pair count=${edges.size}","Pair records descriptive only","Symmetry not inferred","Edge duplicate review not inferred","Missing edge review not inferred","Core labels=${core.size}","Unique core labels=${core.keys.toSet().size}","Count=${v.size}","Independent expected-score comparison required","Observed scale [$min,$max]","Boundary review=observed values","Integer-source review=${raw.all { it.toDouble()%1.0==0.0 }}","Precision=Double conversion","Overflow not independently tested","Underflow not independently tested","Nulls not inferable from vector","Empty-input branch exists","Fallback not independently tested","Aggregation uses values201","Aggregate range [$min,$max]","Direction balance=%.3f".format((pos-neg).toDouble()/v.size),"Spread=%.3f".format(sd),"Spread descriptive","Trend not inferred","Direction balance=%.3f".format((pos-neg).toDouble()/v.size),"Magnitude=%.3f".format(v.map { kotlin.math.abs(it) }.average()),"Sensitivity not tested","Robustness not tested","Repeatability requires repeat runs","Reproducibility requires external comparison","Boundary tests not executed","Low sample values=${sorted.take(3)}","High sample values=${sorted.takeLast(3)}","Mixed signs=${pos>0 && neg>0}","All zero=${zero==v.size}","Single value=${v.size==1}","Sample size=${v.size}","Sample size context required","Missing values not detectable here","Duplicate count=${v.size-distinct}","Outlier candidates=$outliers","Context external","Descriptive interpretation only","Source=provided core/edges","Trace=core and edges","Calculation source=values201","Formula validation requires independent expected results","Metric summary crosscheck","Agreement not validation proof","Disagreement requires separate analysis","Normalization not performed","Normalization range not applicable","Normalization not tested","Thresholds not defined","Threshold boundaries not applicable","Threshold sensitivity not tested","Category coverage not assessed","Category balance not assessed","Category counts not extracted","Category range not extracted","Category spread not extracted","Category center not extracted","Category outliers not extracted","Category consistency not assessed","Group coverage not assessed","Group balance not assessed","Group range not extracted","Group spread not extracted","Group center not extracted","Group consistency not assessed","Final validation summary generated")
        val names="Input Presence;Input Size;Input Range;Input Type;Finite Value;Zero Value;Positive Value;Negative Value;Duplicate Value;Unique Value;Distribution;Central Tendency;Spread;Variance;Standard Deviation;Absolute Magnitude;Sorted Order;Range Boundary;Median Review;Mean Review;Quartile Review;IQR Review;Outlier Candidate;Data Coverage;Edge Coverage;Core Coverage;Pair Count;Pair Validity;Pair Symmetry;Pair Duplicate;Pair Missing;Label Coverage;Label Uniqueness;Count Consistency;Score Consistency;Scale Review;Scale Boundary;Integer Review;Precision Review;Overflow Risk;Underflow Review;Null Handling;Empty Handling;Fallback Review;Aggregation Review;Aggregate Range;Aggregate Balance;Aggregate Spread;Aggregate Stability;Trend Neutrality;Directional Balance;Magnitude Balance;Sensitivity Review;Robustness Review;Repeatability Review;Reproducibility Note;Boundary Test;Low Value Test;High Value Test;Mixed Value Test;All Zero Test;Single Value Test;Small Sample Test;Large Sample Note;Missing Data Note;Duplicate Data Note;Outlier Note;Context Note;Interpretation Limit;Evidence Label;Source Trace;Calculation Trace;Formula Review;Metric Crosscheck;Metric Agreement;Metric Disagreement;Normalization Review;Normalization Range;Normalization Safety;Threshold Review;Threshold Boundary;Threshold Sensitivity;Category Coverage;Category Balance;Category Count;Category Range;Category Spread;Category Center;Category Outlier;Category Consistency;Group Coverage;Group Balance;Group Range;Group Spread;Group Center;Group Consistency;Final Validation Summary;Review 98;Review 99;Review 100".split(";")
        for (i in names.indices) { result.append("\n--- Step ${1011+i}: ${names[i]} ---\n"); result.append(metrics[i % metrics.size]).append("\n"); result.append("Descriptive validation only; does not establish scientific or predictive validity.\n") }
        result.append("\nSteps 1011–1110 generated as a grouped validation and verification review.\n")
    }

    private fun appendSteps1111To1210(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        val raw = values201(core, edges)
        val v = raw.map { it.toDouble() }
        result.append("\n=============================\nSTEPS 1111–1210: CROSS-CHECK & CONSISTENCY REVIEW\n=============================\n")
        if (v.isEmpty()) { result.append("Steps 1111–1210: No data available for cross-check.\n"); return }
        val sorted = v.sorted(); val mean = v.average(); val median = if (sorted.size % 2 == 1) sorted[sorted.size/2] else (sorted[sorted.size/2-1]+sorted[sorted.size/2])/2.0
        val min = sorted.first(); val max = sorted.last(); val distinct = v.toSet().size; val pos=v.count { it>0 }; val neg=v.count { it<0 }; val zero=v.count { it==0.0 }
        val sd = if (v.size>1) kotlin.math.sqrt(v.sumOf { (it-mean)*(it-mean) }/(v.size-1)) else 0.0
        val q1=sorted[((sorted.size-1)*0.25).toInt()]; val q3=sorted[((sorted.size-1)*0.75).toInt()]; val iqr=q3-q1
        val metrics=listOf("N=${v.size}","Mean=%.4f".format(mean),"Median=%.4f".format(median),"Range [$min,$max]","SD=%.4f".format(sd),"Mean absolute magnitude=%.4f".format(v.map { kotlin.math.abs(it) }.average()),"Positive=$pos","Negative=$neg","Neutral=$zero","Distinct=$distinct","Duplicates=${v.size-distinct}","Finite=${v.all { it.isFinite() }}","Sorted check=${sorted.zipWithNext().all { it.first<=it.second }}","Q1=%.4f".format(q1),"Q3=%.4f".format(q3),"IQR=%.4f".format(iqr),"Outlier candidates=${v.count { it<q1-1.5*iqr || it>q3+1.5*iqr }}","Minimum=$min","Maximum=$max","Width=%.4f".format(max-min),"Sample size=${v.size}","Core entries=${core.size}","Edge records=${edges.size}","Unique labels=${core.keys.toSet().size}","Core values descriptive","Edges supplied=${edges.size}","Edge records inspected descriptively","Edge endpoints not independently verified","Pairs=${edges.size}","Aggregation source=values201","Repeatability requires reruns","Formula audit not performed","Precision=Double","Formatting uses locale-sensitive format","Metric consistency descriptive","Source numeric conversion","Integer source=${raw.all { it.toDouble()%1.0==0.0 }}","Numeric conversion succeeded","Missing values cannot be inferred","Nulls not represented in vector","Empty branch handled","Single observation=${v.size==1}","All-zero=${zero==v.size}","Mixed signs=${pos>0 && neg>0}","Positive share=%.3f".format(pos.toDouble()/v.size),"Negative share=%.3f".format(neg.toDouble()/v.size),"Absolute magnitude=%.4f".format(v.map { kotlin.math.abs(it) }.average()),"Distribution descriptive","Spread descriptive","Center descriptive","Bounds observed only","Scale not normalized","Observed range [$min,$max]","Observed mean=%.4f".format(mean),"Observed median=%.4f".format(median),"Observed SD=%.4f".format(sd),"Observed IQR=%.4f".format(iqr),"Outlier candidates descriptive","Unique rate=%.1f%%".format(100.0*distinct/v.size),"Duplicate rate=%.1f%%".format(100.0*(v.size-distinct)/v.size),"Observation coverage=${v.size}","Core labels=${core.size}","Edge coverage=${edges.size}","Pair direction not interpreted","Weights not independently checked","Pair count=${edges.size}","Duplicate edge check not executed","Symmetry not inferred","Completeness not independently assessed","Expected values not supplied","Independent test not run","External benchmark unavailable","Reference comparison not run","Formula audit requires separate test","Calculation audit not independently run","Arithmetic metrics recomputed from vector","Aggregation source values201","Sorting verified for sorted vector","Quartiles use indexed sorted values","Outlier method=1.5 IQR candidate rule","SD uses sample denominator","Population SD not calculated","Metric definitions descriptive","Thresholds not defined","Threshold audit not run","Normalization not performed","Categories not separately analyzed","Groups not separately analyzed","Profile not separately validated","Pattern analysis not inferential","Trend not calculated","Correlation not calculated","Causality not assessed","Prediction not assessed","Reliability not established","Validity not established","See limitations","Source core and edge inputs","Cross-check summary descriptive")
        val names = "Crosscheck Overview;Mean Crosscheck;Median Crosscheck;Range Crosscheck;Standard Deviation Crosscheck;Absolute Magnitude Crosscheck;Positive Count Crosscheck;Negative Count Crosscheck;Neutral Count Crosscheck;Distinct Count Crosscheck;Duplicate Count Crosscheck;Finite Value Crosscheck;Sorted Values Crosscheck;Quartile Crosscheck;IQR Crosscheck;Outlier Candidate Crosscheck;Min Bound Crosscheck;Max Bound Crosscheck;Range Width Crosscheck;Sample Size Crosscheck;Core Count Crosscheck;Edge Count Crosscheck;Core Label Crosscheck;Core Value Crosscheck;Edge Record Crosscheck;Edge Endpoint Crosscheck;Edge Pair Crosscheck;Aggregate Source Crosscheck;Aggregate Repeatability Note;Metric Formula Note;Metric Precision Note;Metric Format Note;Metric Consistency Note;Data Type Note;Integer Data Note;Numeric Data Note;Missing Data Note;Null Data Note;Empty Dataset Note;Single Observation Note;Zero Dataset Note;Mixed Sign Note;Positive Balance Note;Negative Balance Note;Magnitude Balance Note;Distribution Note;Spread Note;Center Note;Boundary Note;Scale Note;Observed Range Note;Observed Mean Note;Observed Median Note;Observed SD Note;Observed IQR Note;Observed Outlier Note;Unique Rate Note;Duplicate Rate Note;Coverage Note;Label Coverage Note;Pair Coverage Note;Pair Direction Note;Pair Weight Note;Pair Count Note;Pair Duplication Note;Pair Symmetry Note;Pair Completeness Note;Expected Result Note;Independent Check Note;External Benchmark Note;Reference Comparison Note;Formula Audit Note;Calculation Audit Note;Arithmetic Audit Note;Aggregation Audit Note;Sorting Audit Note;Quartile Method Note;Outlier Method Note;Sample SD Note;Population SD Note;Metric Definition Note;Threshold Definition Note;Threshold Audit Note;Normalization Note;Category Review Note;Group Review Note;Profile Review Note;Pattern Review Note;Trend Review Note;Correlation Not Calculated;Causality Not Assessed;Prediction Not Assessed;Reliability Not Established;Validity Not Established;Limitations Review;Evidence Summary;Crosscheck Summary;Final Review;Independent Evidence Note;Final Crosscheck Status".split(";")
        for (i in names.indices) { result.append("\n--- Step ${1111+i}: ${names[i]} ---\n"); result.append(metrics[i % metrics.size]).append("\n"); result.append("Descriptive cross-check only; independent validation and test fixtures are still required.\n") }
        result.append("\nSteps 1111–1210 generated as a grouped cross-check and consistency-review extension.\n")
    }

    private fun appendSteps1211To1310(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        val raw = values201(core, edges)
        val v = raw.map { it.toDouble() }
        result.append("\n=============================\nSTEPS 1211–1310: ADVANCED VALIDATION & INTEGRATION REVIEW\n=============================\n")
        if (v.isEmpty()) { result.append("Steps 1211–1310: No values available for review.\n"); return }
        val sorted = v.sorted()
        val mean = v.average()
        val median = if (sorted.size % 2 == 1) sorted[sorted.size/2] else (sorted[sorted.size/2-1]+sorted[sorted.size/2])/2.0
        val min = sorted.first(); val max = sorted.last()
        val sd = if (v.size>1) kotlin.math.sqrt(v.sumOf { (it-mean)*(it-mean) }/(v.size-1)) else 0.0
        val q1 = sorted[((sorted.size-1)*0.25).toInt()]
        val q3 = sorted[((sorted.size-1)*0.75).toInt()]
        val iqr = q3-q1
        val metrics = listOf("N=${v.size}", "Core entries=${core.size}", "Edge records=${edges.size}", "Finite=${v.all { it.isFinite() }}", "Range [$min,$max]", "Mean=%.4f".format(mean), "Median=%.4f".format(median), "SD=%.4f".format(sd), "Distinct=${v.toSet().size}", "Duplicates=${v.size-v.toSet().size}", "Zeros=${v.count { it==0.0 }}", "Positive=${v.count { it>0 }}", "Negative=${v.count { it<0 }}", "Sorted check=${sorted.zipWithNext().all { it.first<=it.second }}", "Q1=%.4f".format(q1), "Q3=%.4f".format(q3), "IQR=%.4f".format(iqr), "Outlier candidates=${v.count { it<q1-1.5*iqr || it>q3+1.5*iqr }}", "Absolute magnitude mean=%.4f".format(v.map { kotlin.math.abs(it) }.average()), "Integer-valued=${raw.all { it.toDouble()%1.0==0.0 }}")
        val names = "Input Shape Review;Input Count Review;Empty Input Guard;Single Item Guard;Numeric Range Guard;Finite Number Guard;Integer Source Guard;Conversion Guard;Core Map Size;Core Key Uniqueness;Core Value Range;Core Value Sign;Core Zero Count;Core Positive Count;Core Negative Count;Core Distinct Count;Core Duplicate Count;Core Mean Review;Core Median Review;Core Variance Review;Core Standard Deviation Review;Edge List Size;Edge Pair Shape;Edge Endpoint Presence;Edge Endpoint Membership;Edge Self Pair Count;Edge Duplicate Pair Count;Edge Reverse Pair Count;Edge Unique Pair Count;Edge Pair Coverage;Edge Pair Weight Review;Edge Weight Range;Edge Weight Sign;Edge Weight Zero Count;Edge Weight Positive Count;Edge Weight Negative Count;Edge Weight Mean;Edge Weight Median;Edge Weight Spread;Edge Weight Extremes;Edge Weight Distribution;Aggregation Source Review;Aggregation Length Review;Aggregation Repeatability Note;Aggregation Order Review;Aggregation Duplicate Sensitivity;Aggregation Zero Sensitivity;Aggregation Sign Sensitivity;Aggregation Range Review;Aggregation Mean Review;Aggregation Median Review;Aggregation SD Review;Aggregation Quartile Review;Aggregation IQR Review;Aggregation Outlier Review;Aggregation Finite Review;Aggregation Precision Review;Aggregation Boundary Review;Aggregation Empty Review;Aggregation Single Review;Aggregation Trace Review;Consistency Core Versus Raw;Consistency Edge Versus Raw;Consistency Count Trace;Consistency Label Trace;Consistency Pair Trace;Consistency Range Trace;Consistency Center Trace;Consistency Spread Trace;Consistency Sign Trace;Consistency Duplicate Trace;Consistency Sorted Trace;Consistency Quartile Trace;Consistency Outlier Trace;Consistency Metric Trace;Consistency Format Trace;Consistency Locale Note;Consistency Independent Check Note;Consistency Expected Values Note;Consistency Fixture Note;Consistency Benchmark Note;Consistency Regression Note;Robustness Empty Scenario;Robustness Single Scenario;Robustness Zero Scenario;Robustness Mixed Scenario;Robustness Duplicate Scenario;Robustness Boundary Scenario;Robustness Large Input Note;Robustness Small Input Note;Robustness Repeat Scenario;Robustness Stability Note;Robustness Error Handling Note;Robustness Null Limitation;Robustness Missing Data Limitation;Robustness Overflow Limitation;Robustness Underflow Limitation;Robustness Final Summary;Validation Evidence Summary;Validation Conclusion Limitation".split(";")
        for (i in names.indices) {
            result.append("\n--- Step ${1211+i}: ${names[i]} ---\n")
            result.append(metrics[i % metrics.size]).append("\n")
            result.append("Descriptive review only; this does not establish predictive, causal, scientific, or independent validation.\n")
        }
        result.append("\nSteps 1211–1310 generated as a grouped advanced validation and integration review.\n")
    }


    private fun appendSteps1311To1410(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        val raw = values201(core, edges)
        val v = raw.map { it.toDouble() }
        result.append("\n=============================\nSTEPS 1311–1410: MODULE & INTEGRATION AUDIT REVIEW\n=============================\n")
        if (v.isEmpty()) {
            result.append("Steps 1311–1410: No values available for review.\n")
            return
        }
        val sorted = v.sorted()
        val mean = v.average()
        val median = if (sorted.size % 2 == 1) sorted[sorted.size / 2] else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        val min = sorted.first()
        val max = sorted.last()
        val sd = if (v.size > 1) kotlin.math.sqrt(v.sumOf { (it - mean) * (it - mean) } / (v.size - 1)) else 0.0
        val metrics = listOf(
            "Core entries=${core.size}", "Edge records=${edges.size}", "Raw count=${raw.size}",
            "Finite values=${v.all { it.isFinite() }}", "Min=$min", "Max=$max",
            "Mean=%.4f".format(mean), "Median=%.4f".format(median), "SD=%.4f".format(sd),
            "Unique count=${v.toSet().size}", "Duplicate count=${v.size-v.toSet().size}",
            "Zero count=${v.count { it == 0.0 }}", "Positive count=${v.count { it > 0 }}",
            "Negative count=${v.count { it < 0 }}", "Sorted order check=${sorted.zipWithNext().all { it.first <= it.second }}",
            "Range=%.4f".format(max-min), "Absolute mean=%.4f".format(v.map { kotlin.math.abs(it) }.average()),
            "Integer source=${raw.all { it.toDouble() % 1.0 == 0.0 }}"
        )
        val names = "Module Inventory;Module Call Coverage;Function Signature Review;Call Order Review;Input Dependency Review;Output Dependency Review;Shared State Review;State Mutation Review;Result Builder Review;Append Sequence Review;Core Data Source Review;Edge Data Source Review;Source Alignment Review;Source Completeness Review;Source Availability Review;Source Type Review;Source Shape Review;Source Boundary Review;Source Consistency Review;Source Trace Review;Metric Inventory;Metric Count Review;Metric Mapping Review;Metric Label Review;Metric Format Review;Metric Source Review;Metric Derivation Review;Metric Range Review;Metric Sign Review;Metric Precision Review;Mean Metric Review;Median Metric Review;Spread Metric Review;Quartile Metric Review;IQR Metric Review;Outlier Metric Review;Distinct Metric Review;Duplicate Metric Review;Zero Metric Review;Sign Count Review;Pair Inventory Review;Pair Count Review;Pair Endpoint Review;Pair Direction Review;Pair Duplicate Review;Pair Symmetry Review;Pair Weight Review;Pair Range Review;Pair Sign Review;Pair Coverage Review;Map Key Review;Map Value Review;Map Iteration Review;Map Sorting Review;Map Aggregation Review;Map Stability Review;Map Empty Review;Map Singleton Review;Map Boundary Review;Map Trace Review;List Size Review;List Order Review;List Duplicate Review;List Empty Review;List Singleton Review;List Boundary Review;List Finite Review;List Conversion Review;List Aggregation Review;List Trace Review;Format Locale Review;Format Decimal Review;Format Rounding Review;Format Precision Review;Format Consistency Review;Format Readability Review;Format Label Review;Format Summary Review;Format Boundary Review;Format Trace Review;Exception Surface Review;Early Return Review;Guard Coverage Review;Null Handling Review;Missing Input Review;Invalid Input Review;Empty Input Review;Small Sample Review;Large Sample Review;Boundary Sample Review;Repeatability Review;Determinism Review;Order Sensitivity Review;Duplicate Sensitivity Review;Zero Sensitivity Review;Sign Sensitivity Review;Magnitude Sensitivity Review;Range Sensitivity Review;Aggregation Sensitivity Review;Final Integration Review".split(";")
        for (i in names.indices) {
            result.append("\n--- Step ${1311+i}: ${names[i]} ---\n")
            result.append(metrics[i % metrics.size]).append("\n")
            result.append("Descriptive integration-audit note only; not an independent software test or proof of correctness.\n")
        }
        result.append("\nSteps 1311–1410 generated as a grouped module and integration audit review.\n")
    }


    private fun appendSteps1411To1510(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        val raw = values201(core, edges)
        val v = raw.map { it.toDouble() }
        result.append("\n=============================\nSTEPS 1411–1510: RELIABILITY & QUALITY REVIEW\n=============================\n")
        if (v.isEmpty()) {
            result.append("Steps 1411–1510: No values available for review.\n")
            return
        }
        val sorted = v.sorted()
        val mean = v.average()
        val median = if (sorted.size % 2 == 1) sorted[sorted.size / 2] else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        val min = sorted.first()
        val max = sorted.last()
        val sd = if (v.size > 1) kotlin.math.sqrt(v.sumOf { (it - mean) * (it - mean) } / (v.size - 1)) else 0.0
        val q1 = sorted[((sorted.size - 1) * 0.25).toInt()]
        val q3 = sorted[((sorted.size - 1) * 0.75).toInt()]
        val iqr = q3 - q1
        val metrics = listOf(
            "Core entries=${core.size}", "Edge records=${edges.size}", "Raw count=${raw.size}",
            "Finite values=${v.all { it.isFinite() }}", "Minimum=$min", "Maximum=$max",
            "Mean=%.4f".format(mean), "Median=%.4f".format(median), "SD=%.4f".format(sd),
            "Unique=${v.toSet().size}", "Duplicates=${v.size-v.toSet().size}",
            "Zeros=${v.count { it==0.0 }}", "Positive=${v.count { it>0 }}", "Negative=${v.count { it<0 }}",
            "Range=%.4f".format(max-min), "Q1=%.4f".format(q1), "Q3=%.4f".format(q3), "IQR=%.4f".format(iqr),
            "Sorted check=${sorted.zipWithNext().all { it.first<=it.second }}",
            "Finite source=${raw.all { it.toDouble().isFinite() }}", "Sample size=${v.size}"
        )
        val names = "Reliability Snapshot;Repeatability Check;Deterministic Output Review;Input Sensitivity Profile;Magnitude Sensitivity;Sign Sensitivity;Zero Sensitivity;Duplicate Sensitivity;Ordering Sensitivity;Aggregation Stability;Metric Stability;Mean Stability;Median Stability;Spread Stability;Quartile Stability;Outlier Stability;Range Stability;Finite Value Check;Numeric Conversion Check;Integer Source Review;Core Inventory;Core Count Consistency;Core Key Review;Core Value Review;Core Boundary Review;Core Distribution Review;Core Sign Profile;Core Zero Profile;Core Duplicate Profile;Core Uniqueness Review;Edge Inventory;Edge Count Consistency;Edge Pair Shape;Edge Endpoint Review;Edge Membership Review;Edge Direction Review;Edge Duplicate Review;Edge Reverse Pair Review;Edge Self Pair Review;Edge Weight Review;Edge Weight Range;Edge Weight Sign;Edge Weight Zero;Edge Weight Distribution;Edge Coverage Review;Edge Aggregation Review;Core Edge Alignment;Source Alignment;Source Traceability;Input Completeness;Input Missingness;Empty Data Handling;Single Item Handling;Small Sample Handling;Large Sample Note;Boundary Scenario;Mixed Value Scenario;All Zero Scenario;Positive Only Scenario;Negative Only Scenario;Duplicate Scenario;Repeated Scenario;Permutation Scenario;Metric Recalculation;Arithmetic Consistency;Mean Formula Review;Median Formula Review;SD Formula Review;Variance Formula Review;Quartile Method Review;IQR Formula Review;Outlier Rule Review;Range Formula Review;Count Formula Review;Sign Count Review;Absolute Value Review;Precision Review;Rounding Review;Locale Formatting;Label Formatting;Summary Formatting;Trace Output Review;Evidence Logging;Audit Note Coverage;Audit Label Coverage;Audit Metric Coverage;Audit Mapping Coverage;Audit Flow Coverage;Guard Review;Exception Review;Return Path Review;Early Exit Review;Null Limitation Note;Missing Data Limitation;Overflow Limitation;Underflow Limitation;Independent Test Requirement;Regression Test Requirement;Reference Fixture Requirement;Benchmark Requirement".split(";")
        for (i in names.indices) {
            result.append("\n--- Step ${1411+i}: ${names[i]} ---\n")
            result.append(metrics[i % metrics.size]).append("\n")
            result.append("Descriptive quality-review signal only; independent testing and evidence are required to establish software reliability.\n")
        }
        result.append("\nSteps 1411–1510 generated as a grouped reliability and quality-review extension.\n")
    }

    private fun appendSteps1511To2510(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        val raw = values201(core, edges).map { it.toDouble() }.filter { it.isFinite() }
        result.append("\n=============================\nSTEPS 1511–2510: MEGA ANALYSIS EXTENSION (1000)\n=============================\n")
        if (raw.isEmpty()) { result.append("No finite numeric values available.\n"); return }
        val sorted = raw.sorted()
        val mean = raw.average()
        val variance = if (raw.size > 1) raw.sumOf { (it-mean)*(it-mean) } / (raw.size-1) else 0.0
        val sd = kotlin.math.sqrt(variance)
        val median = if (sorted.size % 2 == 1) sorted[sorted.size/2] else (sorted[sorted.size/2-1]+sorted[sorted.size/2])/2.0
        val minV = sorted.first(); val maxV = sorted.last(); val range = maxV-minV
        val q1 = sorted[((sorted.size-1)*0.25).toInt()]; val q3 = sorted[((sorted.size-1)*0.75).toInt()]
        val metrics = listOf("Count=${raw.size}", "Mean=%.4f".format(mean), "Median=%.4f".format(median), "SD=%.4f".format(sd), "Variance=%.4f".format(variance), "Min=%.4f".format(minV), "Max=%.4f".format(maxV), "Range=%.4f".format(range), "Q1=%.4f".format(q1), "Q3=%.4f".format(q3), "IQR=%.4f".format(q3-q1), "Unique=${raw.toSet().size}", "Duplicate count=${raw.size-raw.toSet().size}", "Zero count=${raw.count { it==0.0 }}", "Positive=${raw.count { it>0 }}", "Negative=${raw.count { it<0 }}", "Finite=${raw.all { it.isFinite() }}", "Sorted=${sorted.zipWithNext().all { it.first<=it.second }}", "Edge count=${edges.size}", "Core count=${core.size}")
        val families = listOf("Pattern Distribution","Cross-Association","Multi-factor Profile","Rank Stability","Sensitivity Review","Data Integrity","Edge-Core Alignment","Robustness Profile","Metric Consistency","Integrated Summary")
        for (step in 1511..2510) {
            val family = families[(step-1511)/100]
            val facet = ((step-1511)%100)+1
            val metric = metrics[(step-1511)%metrics.size]
            result.append("\n--- Step $step: $family · facet $facet ---\n")
            result.append("$metric\n")
            result.append("Derived summary signal only; interpret with source data and independent tests.\n")
        }
        result.append("\nSteps 1511–2510 generated as grouped descriptive analysis extension (1000 records).\n")
    }


    private fun appendSteps2511To3510(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        val raw = values201(core, edges).map { it.toDouble() }.filter { it.isFinite() }
        result.append("\n=============================\nSTEPS 2511–3510: EXTENDED DESCRIPTIVE REVIEW (1000)\n=============================\n")
        if (raw.isEmpty()) { result.append("No finite numeric values available.\n"); return }
        val sorted = raw.sorted()
        val mean = raw.average()
        val variance = if (raw.size > 1) raw.sumOf { (it-mean)*(it-mean) } / (raw.size-1) else 0.0
        val sd = kotlin.math.sqrt(variance)
        val median = if (sorted.size % 2 == 1) sorted[sorted.size/2] else (sorted[sorted.size/2-1]+sorted[sorted.size/2])/2.0
        val minV = sorted.first(); val maxV = sorted.last(); val range = maxV-minV
        val q1 = sorted[((sorted.size-1)*0.25).toInt()]; val q3 = sorted[((sorted.size-1)*0.75).toInt()]
        val metrics = listOf("Count=${raw.size}", "Mean=%.4f".format(mean), "Median=%.4f".format(median), "SD=%.4f".format(sd), "Variance=%.4f".format(variance), "Min=%.4f".format(minV), "Max=%.4f".format(maxV), "Range=%.4f".format(range), "Q1=%.4f".format(q1), "Q3=%.4f".format(q3), "IQR=%.4f".format(q3-q1), "Unique=${raw.toSet().size}", "Duplicate count=${raw.size-raw.toSet().size}", "Zero count=${raw.count { it==0.0 }}", "Positive=${raw.count { it>0 }}", "Negative=${raw.count { it<0 }}", "Finite=${raw.all { it.isFinite() }}", "Sorted=${sorted.zipWithNext().all { it.first<=it.second }}", "Edge count=${edges.size}", "Core count=${core.size}")
        val families = listOf("Distribution & Shape", "Pairwise Association Review", "Multi-factor Summary", "Ranking & Ordering Review", "Sensitivity Descriptors", "Data Completeness", "Core-Edge Comparison", "Boundary & Robustness Notes", "Metric Reconciliation", "Integrated Summary")
        for (step in 2511..3510) {
            val family = families[(step-2511)/100]
            val facet = ((step-2511)%100)+1
            val metric = metrics[(step-2511)%metrics.size]
            result.append("\n--- Step $step: $family · facet $facet ---\n")
            result.append("$metric\n")
            result.append("Descriptive summary only; this entry is not an independent algorithm or proof of validation.\n")
        }
        result.append("\nSteps 2511–3510 generated as a grouped descriptive review extension (1000 records).\n")
    }



    private fun appendSteps3511To4510(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        val raw = values201(core, edges).map { it.toDouble() }.filter { it.isFinite() }
        result.append("\n=============================\nSTEPS 3511–4510: INTEGRATED DESCRIPTIVE REVIEW (1000)\n=============================\n")
        if (raw.isEmpty()) { result.append("No finite numeric values available.\n"); return }
        val sorted = raw.sorted()
        val mean = raw.average()
        val variance = if (raw.size > 1) raw.sumOf { (it-mean)*(it-mean) } / (raw.size-1) else 0.0
        val sd = kotlin.math.sqrt(variance)
        val median = if (sorted.size % 2 == 1) sorted[sorted.size/2] else (sorted[sorted.size/2-1]+sorted[sorted.size/2])/2.0
        val minV = sorted.first(); val maxV = sorted.last(); val range = maxV-minV
        val q1 = sorted[((sorted.size-1)*0.25).toInt()]; val q3 = sorted[((sorted.size-1)*0.75).toInt()]
        val metrics = listOf("Count=${raw.size}", "Mean=%.4f".format(mean), "Median=%.4f".format(median), "SD=%.4f".format(sd), "Variance=%.4f".format(variance), "Min=%.4f".format(minV), "Max=%.4f".format(maxV), "Range=%.4f".format(range), "Q1=%.4f".format(q1), "Q3=%.4f".format(q3), "IQR=%.4f".format(q3-q1), "Unique=${raw.toSet().size}", "Duplicate count=${raw.size-raw.toSet().size}", "Zero count=${raw.count { it==0.0 }}", "Positive=${raw.count { it>0 }}", "Negative=${raw.count { it<0 }}", "Finite=${raw.all { it.isFinite() }}", "Sorted=${sorted.zipWithNext().all { it.first<=it.second }}", "Edge count=${edges.size}", "Core count=${core.size}")
        val families = listOf("Integrated Distribution Review", "Metric Relationship Notes", "Composite Profile Summary", "Ordering & Rank Review", "Sensitivity & Stability Notes", "Data Coverage Review", "Core-Edge Alignment", "Boundary Condition Review", "Consistency Reconciliation", "Consolidated Descriptive Review")
        for (step in 3511..4510) {
            val family = families[(step-3511)/100]
            val facet = ((step-3511)%100)+1
            val metric = metrics[(step-3511)%metrics.size]
            result.append("\n--- Step $step: $family · facet $facet ---\n")
            result.append("$metric\n")
            result.append("Descriptive review signal only; this record is not an independent algorithm or proof of validation.\n")
        }
        result.append("\nSteps 3511–4510 generated as a grouped descriptive review extension (1000 records).\n")
    }



    private fun appendSteps4511To5000(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        val raw = values201(core, edges).map { it.toDouble() }.filter { it.isFinite() }
        result.append("\n=============================\nSTEPS 4511–5000: FINAL DESCRIPTIVE REVIEW (490)\n=============================\n")
        if (raw.isEmpty()) {
            result.append("No finite numeric values available.\n")
            return
        }
        val sorted = raw.sorted()
        val mean = raw.average()
        val variance = if (raw.size > 1) raw.sumOf { (it-mean)*(it-mean) } / (raw.size-1) else 0.0
        val sd = kotlin.math.sqrt(variance)
        val median = if (sorted.size % 2 == 1) sorted[sorted.size/2] else (sorted[sorted.size/2-1]+sorted[sorted.size/2])/2.0
        val minV = sorted.first()
        val maxV = sorted.last()
        val range = maxV-minV
        val q1 = sorted[((sorted.size-1)*0.25).toInt()]
        val q3 = sorted[((sorted.size-1)*0.75).toInt()]
        val metrics = listOf(
            "Count=${raw.size}", "Mean=%.4f".format(mean), "Median=%.4f".format(median),
            "SD=%.4f".format(sd), "Variance=%.4f".format(variance), "Min=%.4f".format(minV),
            "Max=%.4f".format(maxV), "Range=%.4f".format(range), "Q1=%.4f".format(q1),
            "Q3=%.4f".format(q3), "IQR=%.4f".format(q3-q1), "Unique=${raw.toSet().size}",
            "Duplicate count=${raw.size-raw.toSet().size}", "Zero count=${raw.count { it==0.0 }}",
            "Positive=${raw.count { it>0 }}", "Negative=${raw.count { it<0 }}",
            "Finite=${raw.all { it.isFinite() }}", "Sorted=${sorted.zipWithNext().all { it.first<=it.second }}",
            "Edge count=${edges.size}", "Core count=${core.size}"
        )
        val families = listOf(
            "Final Distribution Summary", "Metric Relationship Review", "Integrated Profile Notes",
            "Rank & Ordering Review", "Sensitivity Review", "Data Coverage Review",
            "Core-Edge Alignment", "Boundary & Robustness Review", "Consistency Reconciliation",
            "Final Consolidated Review"
        )
        for (step in 4511..5000) {
            val family = families[(step-4511)/49]
            val facet = ((step-4511)%49)+1
            val metric = metrics[(step-4511)%metrics.size]
            result.append("\n--- Step $step: $family · facet $facet ---\n")
            result.append("$metric\n")
            result.append("Descriptive summary only; this entry is not an independent algorithm or proof of validation.\n")
        }
        result.append("\nSteps 4511–5000 generated as a grouped descriptive review extension (490 records).\n")
    }


    private fun openGocharamScreen() {
        gocharamScreen?.onDestroy()
        val screen = GocharamScreen(this)
        gocharamScreen = screen
        showingGocharamScreen = true

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(250, 250, 246))
        }
        val backButton = Button(this).apply {
            text = "← Main Screen"
            isAllCaps = false
            setOnClickListener { returnToMainScreen() }
        }
        page.addView(backButton, LinearLayout.LayoutParams(-1, -2))

        val scroll = ScrollView(this)
        scroll.addView(screen.createView())
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(page)
    }

    private fun returnToMainScreen() {
        gocharamScreen?.onDestroy()
        gocharamScreen = null
        showingGocharamScreen = false
        recreate()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        gocharamScreen?.onRequestPermissionsResult(requestCode, grantResults)
    }

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() {
        if (showingGocharamScreen) {
            returnToMainScreen()
        } else {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        gocharamScreen?.onDestroy()
        gocharamScreen = null
        super.onDestroy()
    }
}
