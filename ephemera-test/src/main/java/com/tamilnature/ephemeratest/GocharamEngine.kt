package com.tamilnature.ephemeratest

import io.github.intellecat.ephemera.*
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.floor

/**
 * Current-time Gocharam calculations.
 *
 * Uses the same Ephemera + Lahiri approach already present in MainActivity.
 * Location must be the CURRENT observer location, not the birth location.
 */
class GocharamEngine {

    data class PlanetTransit(
        val name: String,
        val siderealLongitude: Double,
        val signIndex: Int,
        val degreeInSign: Double,
        val isRetrograde: Boolean
    )

    data class GocharamResult(
        val julianDayUt: Double,
        val calculationTimeMillis: Long,
        val ayanamsa: Double,
        val latitude: Double,
        val longitude: Double,
        val lagna: PlanetTransit,
        val planets: List<PlanetTransit>
    )

    private data class GrahaDefinition(
        val tamilName: String,
        val body: Body
    )

    private val grahas = listOf(
        GrahaDefinition("சூரியன்", Body.SUN),
        GrahaDefinition("சந்திரன்", Body.MOON),
        GrahaDefinition("செவ்வாய்", Body.MARS),
        GrahaDefinition("புதன்", Body.MERCURY),
        GrahaDefinition("குரு", Body.JUPITER),
        GrahaDefinition("சுக்கிரன்", Body.VENUS),
        GrahaDefinition("சனி", Body.SATURN)
    )

    private fun normalize(value: Double): Double =
        ((value % 360.0) + 360.0) % 360.0

    private fun toTransit(
        name: String,
        longitude: Double,
        retrograde: Boolean
    ): PlanetTransit {
        val normalized = normalize(longitude)
        return PlanetTransit(
            name = name,
            siderealLongitude = normalized,
            signIndex = floor(normalized / 30.0).toInt().coerceIn(0, 11),
            degreeInSign = normalized % 30.0,
            isRetrograde = retrograde
        )
    }

    /**
     * Calculates sidereal transit positions for the supplied location
     * and selected date/time. Defaults to the device's current time.
     */
    fun calculateCurrent(
        latitude: Double,
        longitude: Double,
        calculationTimeMillis: Long = System.currentTimeMillis()
    ): GocharamResult {
        require(latitude.isFinite() && latitude in -90.0..90.0) {
            "Latitude must be between -90 and 90"
        }
        require(longitude.isFinite() && longitude in -180.0..180.0) {
            "Longitude must be between -180 and 180"
        }

        val utcCalendar = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = calculationTimeMillis
        }

        val year = utcCalendar.get(Calendar.YEAR)
        val month = utcCalendar.get(Calendar.MONTH) + 1
        val day = utcCalendar.get(Calendar.DAY_OF_MONTH)
        val hour = utcCalendar.get(Calendar.HOUR_OF_DAY)
        val minute = utcCalendar.get(Calendar.MINUTE)
        val second = utcCalendar.get(Calendar.SECOND)

        val fractionalDay = day +
            (hour * 3600.0 + minute * 60.0 + second) / 86400.0

        val jd = Ephemera.julianDate(year, month, fractionalDay)
        val tt = Ephemera.utToTt(jd)
        val lahiri = Ephemera.ayanamsa(Ayanamsa.LAHIRI, tt)

        val angles = Ephemera.ascMc(jd, longitude, latitude)
        val siderealLagna = normalize(angles.asc - lahiri)

        val transits = mutableListOf<PlanetTransit>()

        for (graha in grahas) {
            val position = Ephemera.position(graha.body, jd)
                ?: throw IllegalStateException("${graha.tamilName} position unavailable")

            transits += toTransit(
                graha.tamilName,
                position.longitude - lahiri,
                position.isRetrograde
            )
        }

        val rahuPosition = Ephemera.position(Body.MEAN_NODE, jd)
            ?: throw IllegalStateException("Rahu position unavailable")

        val rahuSidereal = normalize(rahuPosition.longitude - lahiri)
        val ketuSidereal = normalize(rahuSidereal + 180.0)

        transits += toTransit("ராகு", rahuSidereal, false)
        transits += toTransit("கேது", ketuSidereal, false)

        return GocharamResult(
            julianDayUt = jd,
            calculationTimeMillis = calculationTimeMillis,
            ayanamsa = lahiri,
            latitude = latitude,
            longitude = longitude,
            lagna = toTransit("லக்னம்", siderealLagna, false),
            planets = transits
        )
    }
}
