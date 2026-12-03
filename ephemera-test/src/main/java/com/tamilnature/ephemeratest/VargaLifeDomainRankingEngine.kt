package com.tamilnature.ephemeratest

/**
 * Phase 49: Relative ranking of life domains using the indicators already
 * calculated by VargaLifeDomainPredictionEngine.
 *
 * This is a transparent comparison aid, not a deterministic prediction.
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
        val score: Int
    )

    private fun hasStrongDignity(dignity: String): Boolean {
        return dignity.contains("உச்ச") ||
            dignity.contains("சுய") ||
            dignity.contains("Own", ignoreCase = true) ||
            dignity.contains("Exalt", ignoreCase = true)
    }

    fun rankDomains(
        domains: List<VargaLifeDomainPredictionEngine.DomainState>
    ): List<DomainRank> {
        val scored = domains.map { domain ->
            val occupied = domain.houses.count { it.occupants.isNotEmpty() }
            val strong = domain.houses.count { hasStrongDignity(it.lordDignity) }

            // Transparent indicator score: 1 point per occupied relevant house
            // and 2 points per strong house-lord dignity indicator.
            val score = occupied + (strong * 2)

            DomainRank(
                rank = 0,
                title = domain.title,
                tamilTitle = domain.tamilTitle,
                chartName = domain.chartName,
                occupiedHouseCount = occupied,
                strongDignityCount = strong,
                totalRelevantHouses = domain.houses.size,
                score = score
            )
        }.sortedWith(
            compareByDescending<DomainRank> { it.score }
                .thenByDescending { it.strongDignityCount }
                .thenByDescending { it.occupiedHouseCount }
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
        sb.append("PHASE 49 – LIFE DOMAIN RANKING\\n")
        sb.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\\n")
        sb.append(
            "குறிப்பு: இது Phase 48-ல் கணக்கிடப்பட்ட குறியீடுகளை அடிப்படையாகக் கொண்ட ஒப்பீட்டு வரிசை. " +
                "இது தனியாக நிகழ்வு உறுதி அல்லது வாழ்க்கை வெற்றி/தோல்வி தீர்ப்பு அல்ல.\\n"
        )
        sb.append(
            "மதிப்பீடு: தொடர்புடைய வீட்டில் கிரக இருப்பு = 1 புள்ளி; " +
                "அதிபதியின் உச்சம்/சுயராசி dignity குறியீடு = 2 புள்ளிகள்.\\n"
        )
        sb.append("சம மதிப்பெண் வந்தால் அதே Rank வழங்கப்படும்.\\n\\n")

        ranked.forEach { item ->
            sb.append(
                "${item.rank}. ${item.tamilTitle} (${item.title})\\n"
            )
            sb.append("   வர்க்கம்: ${item.chartName}\\n")
            sb.append(
                "   Score: ${item.score} | " +
                    "கிரக இருப்புள்ள வீடுகள்: ${item.occupiedHouseCount}/${item.totalRelevantHouses} | " +
                    "வலுவான அதிபதி dignity: ${item.strongDignityCount}\\n"
            )
        }

        sb.append(
            "\\nவிளக்கம்: அதிக Score என்பது இந்த அறிக்கையில் பயன்படுத்திய இரண்டு குறியீடுகளின் " +
                "ஒப்பீட்டு எண்ணிக்கை மட்டுமே. D1, பார்வை, கிரக இயல்பு, தசா–புத்தி மற்றும் " +
                "முழு ஜாதகச் சூழலுடன் இணைத்தே இறுதி விளக்கம் செய்ய வேண்டும்.\\n"
        )

        return sb.toString()
    }
}
