package com.tamilnature.ephemeratest

/**
 * Phase 49: Integrated D1 + Varga life-domain ranking.
 *
 * Scores are transparent comparison indicators, not deterministic
 * predictions or an assessment of life success/failure.
 */
object VargaLifeDomainRankingEngine {

    data class DomainRank(
        val rank: Int,
        val title: String,
        val tamilTitle: String,
        val chartName: String,
        val occupiedHouseCount: Int,
        val strongDignityCount: Int,
        val totalRelevantHouses: Int,
        val d1OccupiedHouseCount: Int,
        val d1StrongDignityCount: Int,
        val commonOccupantHouseCount: Int,
        val sameLordCount: Int,
        val commonAspectHouseCount: Int,
        val vargaScore: Int,
        val d1Score: Int,
        val concordanceScore: Int,
        val score: Int
    )

    private fun hasStrongDignity(dignity: String): Boolean {
        return dignity.contains("உச்ச") ||
            dignity.contains("சுய") ||
            dignity.contains("Own", ignoreCase = true) ||
            dignity.contains("Exalt", ignoreCase = true)
    }

    private fun intersectionIsNotEmpty(
        first: List<String>,
        second: List<String>
    ): Boolean {
        return first.toSet().intersect(second.toSet()).isNotEmpty()
    }

    fun rankDomains(
        domains: List<VargaLifeDomainPredictionEngine.DomainState>
    ): List<DomainRank> {
        val scored = domains.map { domain ->
            val vargaOccupied = domain.houses.count {
                it.occupants.isNotEmpty()
            }
            val vargaStrong = domain.houses.count {
                hasStrongDignity(it.lordDignity)
            }

            val d1ByHouse = domain.d1Houses.associateBy { it.house }
            val comparablePairs = domain.houses.mapNotNull { vargaHouse ->
                d1ByHouse[vargaHouse.house]?.let { d1House ->
                    d1House to vargaHouse
                }
            }

            val d1Occupied = comparablePairs.count { (d1, _) ->
                d1.occupants.isNotEmpty()
            }
            val d1Strong = comparablePairs.count { (d1, _) ->
                hasStrongDignity(d1.lordDignity)
            }

            val commonOccupants = comparablePairs.count { (d1, varga) ->
                intersectionIsNotEmpty(d1.occupants, varga.occupants)
            }
            val sameLord = comparablePairs.count { (d1, varga) ->
                d1.lord == varga.lord
            }
            val commonAspects = comparablePairs.count { (d1, varga) ->
                intersectionIsNotEmpty(
                    d1.aspectingPlanets,
                    varga.aspectingPlanets
                )
            }

            // Transparent weights:
            // Varga: occupied house = 1, strong lord dignity = 2.
            // D1: occupied house = 1, strong lord dignity = 2.
            // Concordance: shared occupant, same lord, shared aspect = 1 each.
            val vargaScore = vargaOccupied + (vargaStrong * 2)
            val d1Score = d1Occupied + (d1Strong * 2)
            val concordanceScore =
                commonOccupants + sameLord + commonAspects
            val combinedScore = vargaScore + d1Score + concordanceScore

            DomainRank(
                rank = 0,
                title = domain.title,
                tamilTitle = domain.tamilTitle,
                chartName = domain.chartName,
                occupiedHouseCount = vargaOccupied,
                strongDignityCount = vargaStrong,
                totalRelevantHouses = domain.houses.size,
                d1OccupiedHouseCount = d1Occupied,
                d1StrongDignityCount = d1Strong,
                commonOccupantHouseCount = commonOccupants,
                sameLordCount = sameLord,
                commonAspectHouseCount = commonAspects,
                vargaScore = vargaScore,
                d1Score = d1Score,
                concordanceScore = concordanceScore,
                score = combinedScore
            )
        }.sortedWith(
            compareByDescending<DomainRank> { it.score }
                .thenByDescending { it.concordanceScore }
                .thenByDescending { it.vargaScore }
                .thenByDescending { it.d1Score }
        )

        var previousScore: Int? = null
        var currentRank = 0

        return scored.mapIndexed { index, item ->
            if (previousScore == null || item.score != previousScore) {
                currentRank = index + 1
                previousScore = item.score
            }
            item.copy(rank = currentRank)
        }
    }

    fun buildReport(
        domains: List<VargaLifeDomainPredictionEngine.DomainState>
    ): String {
        val ranked = rankDomains(domains)
        val sb = StringBuilder()

        sb.append("\\n\\n━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\\n")
        sb.append("PHASE 49 – D1 + VARGA LIFE DOMAIN RANKING\\n")
        sb.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\\n")
        sb.append(
            "குறிப்பு: இது D1, தொடர்புடைய Varga மற்றும் அவற்றின் ஒத்திசைவு " +
                "குறியீடுகளின் அடிப்படையிலான ஒப்பீட்டு வரிசை மட்டுமே. " +
                "உறுதியான நிகழ்வு கணிப்போ வாழ்க்கை வெற்றி/தோல்வி தீர்ப்போ அல்ல.\\n"
        )
        sb.append(
            "மதிப்பீட்டு முறை: Varga-வில் கிரக இருப்பு = 1; " +
                "Varga அதிபதி உச்சம்/சுயராசி = 2; " +
                "D1-ல் கிரக இருப்பு = 1; D1 அதிபதி உச்சம்/சுயராசி = 2; " +
                "பொதுக் கிரக இருப்பு / ஒரே அதிபதி / பொதுப் பார்வை = தலா 1.\\n"
        )
        sb.append(
            "D1 மற்றும் Varga-வில் ஒரே வீட்டு எண் உள்ள தகவல்கள் மட்டுமே " +
                "ஒத்திசைவு கணக்கில் ஒப்பிடப்படும்.\\n"
        )
        sb.append("சம Combined Score வந்தால் அதே Rank வழங்கப்படும்.\\n\\n")

        ranked.forEach { item ->
            sb.append("${item.rank}. ${item.tamilTitle} (${item.title})\\n")
            sb.append("   Varga: ${item.chartName}\\n")
            sb.append(
                "   Varga Score: ${item.vargaScore} " +
                    "(கிரக இருப்பு ${item.occupiedHouseCount}/" +
                    "${item.totalRelevantHouses}, " +
                    "வலுவான dignity ${item.strongDignityCount})\\n"
            )
            sb.append(
                "   D1 Score: ${item.d1Score} " +
                    "(கிரக இருப்பு ${item.d1OccupiedHouseCount}, " +
                    "வலுவான dignity ${item.d1StrongDignityCount})\\n"
            )
            sb.append(
                "   ஒத்திசைவு Score: ${item.concordanceScore} " +
                    "(பொதுக் கிரக இருப்பு ${item.commonOccupantHouseCount}, " +
                    "ஒரே அதிபதி ${item.sameLordCount}, " +
                    "பொதுப் பார்வை ${item.commonAspectHouseCount})\\n"
            )
            sb.append("   Combined Score: ${item.score}\\n")
        }

        sb.append(
            "\\nவிளக்கம்: அதிக Score என்பது இங்கு வரையறுக்கப்பட்ட " +
                "குறியீடுகளின் எண்ணிக்கை/எடையை மட்டுமே பிரதிபலிக்கிறது. " +
                "கிரக இயல்பு, பாவத் தன்மை, பார்வை வலிமை, தசா–புத்தி, " +
                "யோகங்கள் மற்றும் முழு ஜாதகச் சூழலை இணைத்தே விளக்க வேண்டும்.\\n"
        )

        return sb.toString()
    }
}
