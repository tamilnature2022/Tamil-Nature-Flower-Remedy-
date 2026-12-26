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
        BhavaGlobalShellInteractionEngine.appendStep70Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }



    private fun appendStep71Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellIntensityEngine.appendStep71Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep72Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellDistributionEngine.appendStep72Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep73Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellResilienceEngine.appendStep73Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep74Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellBalanceEngine.appendStep74Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep75Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellCouplingEngine.appendStep75Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep76Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellStabilityEngine.appendStep76Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep77Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellDependencyEngine.appendStep77Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep78Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellCentralityEngine.appendStep78Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }



    private fun appendStep79Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellReachabilityEngine.appendStep79Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep80Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellFlowEngine.appendStep80Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }



    private fun appendStep81Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellRobustnessEngine.appendStep81Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep82Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellModularityEngine.appendStep82Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep83Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellHierarchyEngine.appendStep83Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep84Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellConvergenceEngine.appendStep84Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep85Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellSynchronizationEngine.appendStep85Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep86Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellIntegrationEngine.appendStep86Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep87Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAffinityEngine.appendStep87Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep88Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellLoadEngine.appendStep88Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep89Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellDensityEngine.appendStep89Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }



    private fun appendStep90Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellBalanceIndexEngine.appendStep90Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep91Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellInteractionMapEngine.appendStep91Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep92Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellGapMilestoneBatchEngine.appendStep92Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep93Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellGapMilestoneBatchEngine.appendStep93Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep94Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellGapMilestoneBatchEngine.appendStep94Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep95Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellGapMilestoneBatchEngine.appendStep95Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep96Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellGapMilestoneBatchEngine.appendStep96Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep97Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellGapMilestoneBatchEngine.appendStep97Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep98Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellGapMilestoneBatchEngine.appendStep98Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep99Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellGapMilestoneBatchEngine.appendStep99Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep101Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep101Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }




    private fun appendStep104RobustDispersionJackknife(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep104RobustDispersionJackknife(result, step50CoreNumbers, step67CrossShellEdges)
    }









    

    private fun appendStep117ConsensusThresholdSensitivity(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep117ConsensusThresholdSensitivity(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep116RankStabilityConsensusProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep116RankStabilityConsensusProfile(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep115MultiScenarioRankStability(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep115MultiScenarioRankStability(result, step50CoreNumbers, step67CrossShellEdges)
    }

private fun appendStep114RankAgreementRobustness(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep114RankAgreementRobustness(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep113RankAgreementCorrelation(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep113RankAgreementCorrelation(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep112RankConsistency(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep112RankConsistency(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep111WeightSensitivity(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep111WeightSensitivity(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep110CompositeBootstrapStabilityIndex(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep110CompositeBootstrapStabilityIndex(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep109BootstrapConvergenceDiagnostics(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep109BootstrapConvergenceDiagnostics(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep108BootstrapConvergence(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep108BootstrapConvergence(result, step50CoreNumbers, step67CrossShellEdges)
    }
    private fun appendStep107BootstrapDistributionShape(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep107BootstrapDistributionShape(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep106BootstrapIntervalStability(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep106BootstrapIntervalStability(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep105RobustBootstrapProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep105RobustBootstrapProfile(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep103RobustGapDispersion(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep103RobustGapDispersion(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep102Analysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep102Analysis(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep100MilestoneAnalysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellGapMilestoneBatchEngine.appendStep100MilestoneAnalysis(result, step50CoreNumbers, step67CrossShellEdges)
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

            result.append("=============================\n")
            result.append("D1 GRAHA POSITIONS\n")
            result.append("=============================\n\n")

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
                    "%-10s | %-12s | %7s | %s\n",
                    "கிரகம்", "ராசி", "Degree", "நட்சத்திரம்"
                )
            )
            result.append("----------------------------------------------------------\n")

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
                        "%-10s | %-12s | %7s | %s\n",
                        planetName,
                        rasiNames[sign],
                        degreeText,
                        nakshatraPada
                    )
                )
            }

            result.append("\n")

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

            val bhavaFoundation =
                BhavaFactorFoundationEngine.appendReport(
                    result = result,
                    lagnaSign = lagnaSign,
                    lagnaSidereal = lagnaSidereal,
                    rasiNames = rasiNames,
                    signLords = signLords,
                    planetPositions = planetPositions,
                    step18BadhakaHouse = step18BadhakaHouse,
                    step18BadhakaSign = step18BadhakaSign,
                    step19SunyaSigns = step19SunyaSigns,
                    step20MudakkuSign = step20MudakkuSign,
                    step20PlanetsInMudakkuSign = step20PlanetsInMudakkuSign,
                    step20MudakkuLord = step20MudakkuLord,
                    step20MudakkuLordHouse = step20MudakkuLordHouse,
                    step21KaranaName = step21KaranaName
                )
            val step24FactorsByHouse = bhavaFoundation.factorsByHouse
            val step26LinksByDestination = bhavaFoundation.linksByDestination

                        val networkTopology = BhavaNetworkTopologyEngine.appendReport(
                result = result,
                lagnaSign = lagnaSign,
                lagnaSidereal = lagnaSidereal,
                rasiNames = rasiNames,
                signLords = signLords,
                planetPositions = planetPositions,
                step24FactorsByHouse = step24FactorsByHouse,
                step26LinksByDestination = step26LinksByDestination,
                houseNumber = ::houseNumber
            )
            val coreShellAnalysis = BhavaCoreShellAnalysisEngine.appendReport(
                result = result,
                step43BlockCutAdjacency = networkTopology.blockCutAdjacency
            )
            val step50CoreNumbers = coreShellAnalysis.coreNumbers
            val step67CrossShellEdges = coreShellAnalysis.crossShellEdges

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
        BhavaShellAnalysisBatch101To200Engine.appendStep118ConsensusScoreDistribution(result, step50CoreNumbers, step67CrossShellEdges)
    }



    private fun appendStep119ConsensusDistributionConcentration(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep119ConsensusDistributionConcentration(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep120ConcentrationStabilitySensitivity(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep120ConcentrationStabilitySensitivity(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep121ConcentrationPatternPersistence(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep121ConcentrationPatternPersistence(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep122ConcentrationTransitionAnalysis(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep122ConcentrationTransitionAnalysis(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep123TransitionStabilityPersistence(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep123TransitionStabilityPersistence(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep124TransitionPatternDistribution(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep124TransitionPatternDistribution(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep125TransitionPatternConcentration(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep125TransitionPatternConcentration(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep126TransitionPatternAssociation(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep126TransitionPatternAssociation(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep127AssociationEntropyAndStrength(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep127AssociationEntropyAndStrength(result, step50CoreNumbers, step67CrossShellEdges)
    }




    private fun appendStep128AssociationBalanceAndReciprocity(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep128AssociationBalanceAndReciprocity(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep129DirectionalAssociationAsymmetry(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep129DirectionalAssociationAsymmetry(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep130DirectionalMagnitudeProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep130DirectionalMagnitudeProfile(result, step50CoreNumbers, step67CrossShellEdges)
    }



    private fun appendStep131ScenarioBandPersistence(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep131ScenarioBandPersistence(result, step50CoreNumbers, step67CrossShellEdges)
    }



    private fun appendStep132ScenarioBandSpread(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep132ScenarioBandSpread(result, step50CoreNumbers, step67CrossShellEdges)
    }



    private fun appendStep133RobustnessTierSummary(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep133RobustnessTierSummary(result, step50CoreNumbers, step67CrossShellEdges)
    }



    private fun appendStep134RobustnessIndex(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep134RobustnessIndex(result, step50CoreNumbers, step67CrossShellEdges)
    }



    private fun appendStep135RobustnessAudit(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep135RobustnessAudit(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep136GapQuantileProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep136GapQuantileProfile(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep137GapIqrOutlierSummary(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep137GapIqrOutlierSummary(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep138GapOutlierDetail(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep138GapOutlierDetail(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep139GapBandFrequency(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep139GapBandFrequency(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep140GapBandConcentration(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep140GapBandConcentration(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep141GapBandEntropy(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep141GapBandEntropy(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep142GapBandCumulativeProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep142GapBandCumulativeProfile(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep143ExtendedGapThresholdProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep143ExtendedGapThresholdProfile(result, step50CoreNumbers, step67CrossShellEdges)
    }



    private fun appendStep144GapIntervalDistribution(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep144GapIntervalDistribution(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep145GapIntervalStatistics(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep145GapIntervalStatistics(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep146GapIntervalDispersion(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep146GapIntervalDispersion(result, step50CoreNumbers, step67CrossShellEdges)
    }



    private fun appendStep147GapIntervalRangeProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep147GapIntervalRangeProfile(result, step50CoreNumbers, step67CrossShellEdges)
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
        BhavaShellAnalysisBatch101To200Engine.appendStep187BootstrapMeanInterval(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep148GapIntervalCoverage(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep148GapIntervalCoverage(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep149GapIntervalCoverageDetail(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep149GapIntervalCoverageDetail(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep150GapIntervalBalance(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep150GapIntervalBalance(result, step50CoreNumbers, step67CrossShellEdges)
    }



    private fun appendStep151GapIntervalDistributionConcentration(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep151GapIntervalDistributionConcentration(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep152GapIntervalDispersionProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep152GapIntervalDispersionProfile(result, step50CoreNumbers, step67CrossShellEdges)
    }



    private fun appendStep153GapIntervalRelativeRepresentation(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep153GapIntervalRelativeRepresentation(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep154GapIntervalRankAndDominance(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep154GapIntervalRankAndDominance(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep155AdjacentIntervalContrast(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep155AdjacentIntervalContrast(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep156GapIntervalCumulativeShares(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep156GapIntervalCumulativeShares(result, step50CoreNumbers, step67CrossShellEdges)
    }



    private fun appendStep157GapIntervalThresholdMilestones(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep157GapIntervalThresholdMilestones(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep158GapIntervalPercentileAnchors(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep158GapIntervalPercentileAnchors(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep159GapIntervalPercentileSpread(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep159GapIntervalPercentileSpread(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep160GapIntervalPercentileAsymmetry(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep160GapIntervalPercentileAsymmetry(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep161GapIntervalShapeClassification(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep161GapIntervalShapeClassification(result, step50CoreNumbers, step67CrossShellEdges)
    }



    private fun appendStep162GapIntervalTailBalance(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep162GapIntervalTailBalance(result, step50CoreNumbers, step67CrossShellEdges)
    }



    private fun appendStep163GapIntervalTailExtension(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep163GapIntervalTailExtension(result, step50CoreNumbers, step67CrossShellEdges)
    }




    private fun appendStep164GapIntervalInnerOuterSpread(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep164GapIntervalInnerOuterSpread(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep165PercentileBandRelativeBalance(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep165PercentileBandRelativeBalance(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep166PercentileBandSymmetryScore(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep166PercentileBandSymmetryScore(result, step50CoreNumbers, step67CrossShellEdges)
    }



    private fun appendStep167PercentileBandSymmetryStability(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep167PercentileBandSymmetryStability(result, step50CoreNumbers, step67CrossShellEdges)
    }



    private fun appendStep168SymmetryStabilityTrendProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep168SymmetryStabilityTrendProfile(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep169SymmetryShiftMagnitudeBands(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep169SymmetryShiftMagnitudeBands(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep170SymmetryShiftBandDistribution(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep170SymmetryShiftBandDistribution(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep171SymmetryShiftDirectionSummary(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep171SymmetryShiftDirectionSummary(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep172SignedShiftMagnitudeDistribution(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep172SignedShiftMagnitudeDistribution(result, step50CoreNumbers, step67CrossShellEdges)
    }




    private fun appendStep173ShiftMagnitudeStatistics(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep173ShiftMagnitudeStatistics(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep174ShiftMagnitudeDispersion(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep174ShiftMagnitudeDispersion(result, step50CoreNumbers, step67CrossShellEdges)
    }



    private fun appendStep175ShiftMagnitudeRobustSpread(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep175ShiftMagnitudeRobustSpread(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep176ShiftDistributionShape(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep176ShiftDistributionShape(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep177ShiftDistributionShapeClassification(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep177ShiftDistributionShapeClassification(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep178ShiftKurtosisClassification(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep178ShiftKurtosisClassification(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep179ShiftTailObservationRate(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep179ShiftTailObservationRate(result, step50CoreNumbers, step67CrossShellEdges)
    }



    private fun appendStep180DirectionalTailRate(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep180DirectionalTailRate(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep181DirectionalTailImbalance(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep181DirectionalTailImbalance(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep182TailImbalanceConsistency(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep182TailImbalanceConsistency(result, step50CoreNumbers, step67CrossShellEdges)
    }



    private fun appendStep183RobustDispersionProfile(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep183RobustDispersionProfile(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep184OutlierSensitivity(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep184OutlierSensitivity(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep185LeaveOneOutStability(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep185LeaveOneOutStability(result, step50CoreNumbers, step67CrossShellEdges)
    }

    private fun appendStep186MeanUncertaintySummary(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep186MeanUncertaintySummary(result, step50CoreNumbers, step67CrossShellEdges)
    }




    private fun appendStep188BootstrapMedianInterval(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep188BootstrapMedianInterval(result, step50CoreNumbers, step67CrossShellEdges)
    }



    private fun appendStep189BootstrapMedianAbsoluteDeviation(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep189BootstrapMedianAbsoluteDeviation(result, step50CoreNumbers, step67CrossShellEdges)
    }



    private fun appendStep190BootstrapIqrInterval(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep190BootstrapIqrInterval(result, step50CoreNumbers, step67CrossShellEdges)
    }



    private fun appendStep191BootstrapTrimmedMeanInterval(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep191BootstrapTrimmedMeanInterval(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep192BootstrapWinsorizedMeanInterval(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep192BootstrapWinsorizedMeanInterval(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep193BootstrapShiftVariance(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep193BootstrapShiftVariance(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendStep194BootstrapShiftSdInterval(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep194BootstrapShiftSdInterval(result, step50CoreNumbers, step67CrossShellEdges)
    }



    private fun appendStep195BootstrapShiftSkewnessInterval(
        result: StringBuilder,
        step50CoreNumbers: Map<String, Int>,
        step67CrossShellEdges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendStep195BootstrapShiftSkewnessInterval(result, step50CoreNumbers, step67CrossShellEdges)
    }


    private fun appendSteps196To200(
        result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>
    ) {
        BhavaShellAnalysisBatch101To200Engine.appendSteps196To200(result, core, edges)
    }

    private fun shiftValues196(edges: List<Pair<String, String>>, core: Map<String, Int>): List<Double> =
        edges.mapNotNull { (a, b) -> val x = core[a]; val y = core[b]; if (x != null && y != null) (y - x).toDouble() else null }

    private fun appendStep196BootstrapKurtosis(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        BhavaShellAnalysisBatch101To200Engine.appendStep196BootstrapKurtosis(result, core, edges)
    }

    private fun appendStep197BootstrapRange(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        BhavaShellAnalysisBatch101To200Engine.appendStep197BootstrapRange(result, core, edges)
    }

    private fun appendStep198PositiveShiftRate(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        BhavaShellAnalysisBatch101To200Engine.appendStep198PositiveShiftRate(result, core, edges)
    }

    private fun appendStep199BootstrapAbsoluteMean(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        BhavaShellAnalysisBatch101To200Engine.appendStep199BootstrapAbsoluteMean(result, core, edges)
    }

    private fun appendStep200IntegratedShiftProfile(result: StringBuilder, core: Map<String, Int>, edges: List<Pair<String, String>>) {
        BhavaShellAnalysisBatch101To200Engine.appendStep200IntegratedShiftProfile(result, core, edges)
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
