package com.tamilnature.ephemeratest

/**
 * Extracted descriptive Bhava foundation analysis (Steps 23–26).
 *
 * This helper keeps the existing mapping rules and report text separate from
 * MainActivity.calculate(). It does not apply scores or predictive judgments.
 */
object BhavaFactorFoundationEngine {

    data class Result(
        val factorsByHouse: MutableMap<Int, MutableSet<String>>,
        val linksByDestination: MutableMap<Int, MutableList<Int>>
    )

    fun appendReport(
        result: StringBuilder,
        lagnaSign: Int,
        lagnaSidereal: Double,
        rasiNames: Array<String>,
        signLords: Array<String>,
        planetPositions: Map<String, Double>,
        step18BadhakaHouse: Int,
        step18BadhakaSign: Int,
        step19SunyaSigns: List<String>,
        step20MudakkuSign: String,
        step20PlanetsInMudakkuSign: Collection<String>,
        step20MudakkuLord: String,
        step20MudakkuLordHouse: Int?,
        step21KaranaName: String
    ): Result {

        // STEP 23: 12 BHAVA FACTOR ASSOCIATION (DESCRIPTIVE, NO SCORE)
        result.append("\n=============================\n")
        result.append("STEP 23 - 12 BHAVA FACTOR ASSOCIATION\n")
        result.append("=============================\n\n")
        result.append("This layer maps sign-based factors to houses from the current Lagna. It does not alter scores.\n\n")

        val step23HouseBySignName =
            rasiNames.indices.associate { rasiNames[it] to ((it - lagnaSign + 12) % 12 + 1) }

        result.append("1. BADHAKA HOUSE ASSOCIATION\n")
        result.append("Badhaka house: $step18BadhakaHouse | Sign: ${if (step18BadhakaSign >= 0) rasiNames[step18BadhakaSign] else "Unavailable"}\n")
        result.append("Mapped bhava: ${step23HouseBySignName.entries.firstOrNull { it.value == step18BadhakaHouse }?.key ?: "Unavailable"} (House $step18BadhakaHouse)\n\n")

        result.append("2. TITHI SUNYA SIGN ASSOCIATIONS\n")
        if (step19SunyaSigns.isEmpty()) {
            result.append("No Sunya signs available from the selected table.\n")
        } else {
            for (sunyaSign in step19SunyaSigns) {
                val mappedHouse = step23HouseBySignName[sunyaSign]
                val occupantsInSign =
                    planetPositions.filter { rasiNames[signIndex(it.value)] == sunyaSign }.keys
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
            val occupantsForHouse =
                planetPositions.filter { houseNumber(it.value, lagnaSidereal, rasiNames) == house }.keys
            val factorsForHouse = step24FactorsByHouse[house] ?: emptySet()
            val lordLongitudeForHouse = planetPositions[lordNameForHouse]
            val lordSignForHouse =
                lordLongitudeForHouse?.let { rasiNames[signIndex(it)] } ?: "Unavailable"
            val lordHouseForHouse =
                lordLongitudeForHouse?.let { houseNumber(it, lagnaSidereal, rasiNames) }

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
            val destinationHouse =
                sourceLordLongitude?.let { houseNumber(it, lagnaSidereal, rasiNames) }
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

        return Result(step24FactorsByHouse, step26LinksByDestination)
    }

    private fun normalize(longitude: Double): Double =
        ((longitude % 360.0) + 360.0) % 360.0

    private fun signIndex(longitude: Double): Int =
        (normalize(longitude) / 30.0).toInt().coerceIn(0, 11)

    private fun houseNumber(
        planetLongitude: Double,
        lagnaLongitude: Double,
        rasiNames: Array<String>
    ): Int =
        ((signIndex(planetLongitude) - signIndex(lagnaLongitude) + 12) % 12) + 1
}
