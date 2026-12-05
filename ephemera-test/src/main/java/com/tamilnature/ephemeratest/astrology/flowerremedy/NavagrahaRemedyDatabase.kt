package com.tamilnature.ephemeratest.astrology.flowerremedy

/** User-supplied Navagraha qualities and Bach remedy associations. */
object NavagrahaRemedyDatabase {
    val records: List<GrahaRemedy> = listOf(
        GrahaRemedy("சூரியன்", "தன்னம்பிக்கை, வழிகாட்டுதல், ஒளி", "அகம்பாவம், கட்டுப்படுத்தும் போக்கு, தன்னம்பிக்கை குறைவு", listOf(FlowerRemedy("Vine"), FlowerRemedy("Vervain"), FlowerRemedy("Larch"))),
        GrahaRemedy("சந்திரன்", "பரிவு, உணர்வு", "உணர்ச்சி ஊசலாட்டம், பதட்டம், புலம்பல்", listOf(FlowerRemedy("Clematis"), FlowerRemedy("Agrimony"), FlowerRemedy("White Chestnut"))),
        GrahaRemedy("செவ்வாய்", "சக்தி, செயல்திறன்", "கோபம், சண்டை, பொறுமையின்மை", listOf(FlowerRemedy("Impatiens"), FlowerRemedy("Holly"), FlowerRemedy("Centaury"))),
        GrahaRemedy("புதன்", "புத்தி, பேச்சுத்திறன்", "குழப்பம், முடிவெடுக்க முடியாமை", listOf(FlowerRemedy("Cerato"), FlowerRemedy("Scleranthus"), FlowerRemedy("Chestnut Bud"))),
        GrahaRemedy("குரு", "ஞானம், நம்பிக்கை", "குறைந்த நம்பிக்கை, திசை தெரியாமை", listOf(FlowerRemedy("Wild Oat"), FlowerRemedy("Gentian"), FlowerRemedy("Larch"))),
        GrahaRemedy("சனி", "பொறுப்பு, ஒழுக்கம்", "தனிமை, பஞ்சம், துக்கம்", listOf(FlowerRemedy("Sweet Chestnut"), FlowerRemedy("Oak"), FlowerRemedy("Star of Bethlehem"), FlowerRemedy("Aspen"))),
        GrahaRemedy("ராகு", "சோதனை, வளர்ச்சி, புத்தாக்கம்", "மாயை, பயம், திசைதவறல்", listOf(FlowerRemedy("Aspen"), FlowerRemedy("Walnut"), FlowerRemedy("Chestnut Bud"))),
        GrahaRemedy("கேது", "முக்தி, ஆன்மிகம்", "தோல்வி உணர்வு, முடிவில்லாத துக்கம்", listOf(FlowerRemedy("Mustard"), FlowerRemedy("Wild Rose"), FlowerRemedy("Water Violet"))),
        GrahaRemedy("சுக்கிரன்", "அன்பு, கலை, இன்பம்", "ஆசை, உறவுகளில் கட்டுப்பாடு", listOf(FlowerRemedy("Chicory"), FlowerRemedy("Holly"), FlowerRemedy("Honeysuckle"), FlowerRemedy("Wild Rose"))),
    )

    fun find(planet: String): GrahaRemedy? =
        records.firstOrNull { it.planet == planet }
}