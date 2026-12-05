package com.tamilnature.ephemeratest.astrology.flowerremedy

/**
 * Source-preserving conjunction mapping supplied by the user.
 * Reverse-order records are intentionally retained because they were supplied
 * under the corresponding planet sections. Special examples remain separate.
 *
 * This is an astrology-based conceptual mapping, not a medical diagnostic or
 * clinically validated treatment system.
 */
data class ConjunctionRemedyRecord(
    val sourceGraha: String,
    val planets: List<String>,
    val psychologicalDescription: String,
    val mainRemedies: List<String>,
    val specialExamples: List<List<String>> = emptyList()
)

object ConjunctionRemedyDatabase {
    const val DEFAULT_ORB_DEGREES = 3.0

    private fun record(
        source: String,
        planets: List<String>,
        description: String,
        remedies: String,
        special: List<String> = emptyList()
    ) = ConjunctionRemedyRecord(
        sourceGraha = source,
        planets = planets,
        psychologicalDescription = description,
        mainRemedies = remedies.split("|").map { it.trim() },
        specialExamples = special.map { it.split("|").map(String::trim) }
    )

    val records: List<ConjunctionRemedyRecord> = listOf(
        // SUN section (8)
        record("சூரியன்", listOf("சூரியன்","செவ்வாய்"), "கட்டுப்பாடில்லாத ஆண்மை, ஆணவம், கோபத்தில் தலைமைத் தன்மை", "Vine|Impatiens|Cherry Plum", listOf("Vine|Cherry Plum")),
        record("சூரியன்", listOf("சூரியன்","சந்திரன்"), "உள்ளுணர்வும் வெளிப்படையான தலைமைத் தன்மையும் எதிர்மறை ஒத்திசைவில்லாதது", "Larch|Gentian|Centaury", listOf("Larch|Gentian")),
        record("சூரியன்", listOf("சூரியன்","புதன்"), "அறிவாற்றலைத் தலைமைக்கு பயன்படுத்த முயற்சி; சுயம் vs தகவல் அறிவு", "Cerato|Elm|Scleranthus"),
        record("சூரியன்", listOf("சூரியன்","குரு"), "ஆணவம், தார்மீக ஈகோ, உயர் அபிமானம்", "Vervain|Beech|Vine"),
        record("சூரியன்", listOf("சூரியன்","சுக்கிரன்"), "தலைமை ஆசை + பாசம்; காதல்/காமத்தில் தலைமை ஆர்வம்", "Chicory|Heather|Walnut"),
        record("சூரியன்", listOf("சூரியன்","சனி"), "தந்தை–தலைமை பிணைப்பு, தன்னம்பிக்கை குறை, தண்டனை பயம்", "Larch|Willow|Star of Bethlehem"),
        record("சூரியன்", listOf("சூரியன்","ராகு"), "புகழ் ஆசை, பொய்யான வெளிப்படையான தன்மை, Image consciousness", "Agrimony|Water Violet|Walnut", listOf("Agrimony|Walnut|Water Violet")),
        record("சூரியன்", listOf("சூரியன்","கேது"), "விலகுதல், தலைமைக்குள் ஆன்ம வலிப்பு, ஆன்மபயம்/மரணபயம்", "Clematis|Rock Rose|Star of Bethlehem"),

        // MOON section (8 pairs + 1 triple)
        record("சந்திரன்", listOf("சந்திரன்","சூரியன்"), "உள்ளுணர்வு மற்றும் வெளிப்பாடு இடையே சிக்கல், தந்தை–தாய் கருத்து மோதல்", "Larch|Centaury|Gentian"),
        record("சந்திரன்", listOf("சந்திரன்","செவ்வாய்"), "உணர்ச்சி வெடிப்பு, சீறல், வீண் சண்டை, மன உளைச்சல்", "Impatiens|Cherry Plum|Holly", listOf("Cherry Plum|Holly|Impatiens")),
        record("சந்திரன்", listOf("சந்திரன்","புதன்"), "உணர்ச்சி–சிந்தனை சமநிலை இழப்பு, மன குழப்பம்", "Scleranthus|Cerato|White Chestnut", listOf("Scleranthus|Cerato")),
        record("சந்திரன்", listOf("சந்திரன்","குரு"), "உணர்ச்சி பரபரப்பு, தார்மீக உணர்ச்சி, பாச பிணைப்பு", "Vervain|Chicory|Agrimony"),
        record("சந்திரன்", listOf("சந்திரன்","சுக்கிரன்"), "காம ஆசை + பாசம் + பெண்–அன்பு–பாசக் குழப்பம்", "Heather|Red Chestnut|Chicory"),
        record("சந்திரன்", listOf("சந்திரன்","சனி"), "மன அழுத்தம், பழைய பிணைகள், தாய்மையின் குறைவு, தனிமை உணர்வு", "Sweet Chestnut|Mustard|Star of Bethlehem", listOf("Sweet Chestnut|Mustard")),
        record("சந்திரன்", listOf("சந்திரன்","ராகு"), "மறைபட்ட பயம், தூக்கமின்மை, பயங்கர கற்பனை, மன குழப்பம்", "Aspen|Rock Rose|White Chestnut|Walnut"),
        record("சந்திரன்", listOf("சந்திரன்","கேது"), "ஆன்ம வலிப்பு, பண்டைய நினைவுகள், தனிமைத் துயரம், “ஒழிகிறேன்” மனநிலை", "Clematis|Wild Rose|Star of Bethlehem|Mustard", listOf("Clematis|Mustard|Star of Bethlehem")),
        record("சந்திரன்", listOf("சந்திரன்","சூரியன்","சனி"), "Leader vs Mother vs Limitations – மனமும் நானும் ஒத்திசைவில்லாத உணர்வுப் போராட்டம்", "Larch|Sweet Chestnut|Willow"),

        // MARS section (8)
        record("செவ்வாய்", listOf("செவ்வாய்","சூரியன்"), "தன்னலமான ஆணவம், தலைமைக்கும் கோபத்துக்கும் இடையிலான மோதல்", "Vine|Cherry Plum|Impatiens"),
        record("செவ்வாய்", listOf("செவ்வாய்","சந்திரன்"), "திடீரான கோபம், மன வெடிப்பு, ஈர உணர்வுகள் மீது தாக்கம்", "Holly|Cherry Plum|Star of Bethlehem", listOf("Holly|Impatiens|Star of Bethlehem")),
        record("செவ்வாய்", listOf("செவ்வாய்","புதன்"), "வாதவாதம், வன்முறை பேச்சு, “நான் சொல்லுகிறதே சரி” என்ற பிடிவாதம்", "Beech|Impatiens|Vine"),
        record("செவ்வாய்", listOf("செவ்வாய்","குரு"), "நீதியில் தீவிரம், மற்றவர்கள் நம்பிக்கையை திணிப்பு", "Vervain|Vine|Rock Water"),
        record("செவ்வாய்", listOf("செவ்வாய்","சுக்கிரன்"), "காமத்திலும் தாக்கத்திலும் கலப்பு, காதல்–கோபம் பிணைப்பு", "Chicory|Heather|Holly", listOf("Chicory|Heather|Holly")),
        record("செவ்வாய்", listOf("செவ்வாய்","சனி"), "அடக்கப்பட்ட கோபம், guilt, anger turned inward", "Pine|Sweet Chestnut|Cherry Plum", listOf("Pine|Cherry Plum|Sweet Chestnut")),
        record("செவ்வாய்", listOf("செவ்வாய்","ராகு"), "கோபத்தில் ஆட்சி ஆசை, அவசர fame எண்ணம், எதையும் அடையவேண்டும் என்ற தீவிரம்", "Impatiens|Rock Rose|Agrimony"),
        record("செவ்வாய்", listOf("செவ்வாய்","கேது"), "ஆற்றல் விரயம், anger without direction", "Clematis|Wild Oat|Mustard|Holly"),

        // MERCURY section (8 pairs + 1 triple)
        record("புதன்", listOf("புதன்","சூரியன்"), "புத்திசாலித்தனத்துக்கு ஈகோ வந்து மாறுபட்ட அணுகுமுறை", "Vervain|Cerato|Vine"),
        record("புதன்", listOf("புதன்","சந்திரன்"), "உணர்ச்சி–புத்தி ஒத்திசைவு இல்லாமை, தயக்கம், மன குழப்பம்", "Scleranthus|White Chestnut|Cerato", listOf("Scleranthus|White Chestnut")),
        record("புதன்", listOf("புதன்","செவ்வாய்"), "வாதவாதம், பேசும் விதத்தில் தாக்கம், கோபத்தில் எழுத்துப் பிழை", "Holly|Impatiens|Beech"),
        record("புதன்", listOf("புதன்","குரு"), "அதிக விவரங்கள், அறிவுத்தடுப்புடன் ஊக்கம் அதிகம், தீர்வு இல்லாத அறிந்த கேள்விகள்", "Chestnut Bud|Elm|Wild Oat"),
        record("புதன்", listOf("புதன்","சுக்கிரன்"), "சுகம் தொடர்பான விஷயங்களை நுண்ணியமாக பேசுதல்; உணர்வுப்பூர்வ அறிவு", "Walnut|Chicory|Heather"),
        record("புதன்", listOf("புதன்","சனி"), "கவலையோடு சிந்தனை, மனதில் தடை, பேசும் போது பயம்", "Mimulus|Larch|Elm", listOf("Larch|Mimulus")),
        record("புதன்", listOf("புதன்","ராகு"), "மாயையான பேச்சு, பொய்யான அறிவுரைகள், தூண்டுதல்களை ஆராய்தல்", "Agrimony|White Chestnut|Crab Apple", listOf("Agrimony|White Chestnut")),
        record("புதன்", listOf("புதன்","கேது"), "நெகிழ்ச்சியுடன் சிந்தனை, பழைய நினைவுகளுடன் தகவல் பகிர்வு", "Honeysuckle|Clematis|Mustard"),
        record("புதன்", listOf("புதன்","சூரியன்","சனி"), "சுய நம்பிக்கை குறை, பேச்சு பயம், தந்தை சக்திக்கு உட்பட்ட அறிவு", "Larch|Mimulus|Elm"),

        // VENUS section (8)
        record("சுக்கிரன்", listOf("சுக்கிரன்","சூரியன்"), "காதலிலும் ஈகோ; “என்னை நேசி” என்று கட்டாயப்படுத்தும் அனுபவம்", "Chicory|Vine|Beech"),
        record("சுக்கிரன்", listOf("சுக்கிரன்","சந்திரன்"), "உணர்வுப்பூர்வமான உறவுகள், அதிகமான பாசம், ஒட்டிக்கொள்வது", "Chicory|Heather|Holly"),
        record("சுக்கிரன்", listOf("சுக்கிரன்","செவ்வாய்"), "உடல் இன்பமும் கோபமும் சேரும்; ஈர்ப்பு–தள்ளல் மாறுபாடுகள்", "Holly|Impatiens|Cherry Plum", listOf("Holly|Cherry Plum|Impatiens")),
        record("சுக்கிரன்", listOf("சுக்கிரன்","புதன்"), "மெல்லிய பேச்சில் மோகம்; காதலில் புத்திசாலித்தனமாக நடப்பது", "Heather|Walnut|Cerato"),
        record("சுக்கிரன்", listOf("சுக்கிரன்","குரு"), "இன்பம் மற்றும் ஆன்மீகத்தை கலப்பது; ஆசையோடு ஆன்மீகம் தேடுவது", "Wild Oat|Honeysuckle|Chestnut Bud"),
        record("சுக்கிரன்", listOf("சுக்கிரன்","சனி"), "தனிமை, பாசத்தில் தடைகள், அன்பை வெளிப்படுத்த முடியாமை", "Water Violet|Mimulus|Larch|Star of Bethlehem", listOf("Mimulus|Larch|Star of Bethlehem")),
        record("சுக்கிரன்", listOf("சுக்கிரன்","ராகு"), "தீவிரமான இன்பத் தேடல், உறவுகளைத் தவறாகப் புரிதல்", "Crab Apple|Agrimony|Cerato", listOf("Crab Apple|Agrimony|Cerato")),
        record("சுக்கிரன்", listOf("சுக்கிரன்","கேது"), "பிணைப்பு இல்லாத பாசம், பிரிவு, Detached Love, Past life attraction", "Clematis|Wild Rose|Mustard"),

        // KETU section (8)
        record("கேது", listOf("கேது","சூரியன்"), "தன்னம்பிக்கை குறைவு, “நான் யாரும் இல்லை” என்ற எண்ணம்", "Larch|Mustard|Star of Bethlehem"),
        record("கேது", listOf("கேது","சந்திரன்"), "மனநிலை நடுக்கம், ஆழமான நெஞ்சு வலி, தனிமை", "Sweet Chestnut|Clematis|Star of Bethlehem", listOf("Clematis|Sweet Chestnut|Wild Rose")),
        record("கேது", listOf("கேது","செவ்வாய்"), "தவம் + கோபம்; கட்டுப்பாடற்ற rage", "Cherry Plum|Impatiens|Rock Water"),
        record("கேது", listOf("கேது","புதன்"), "பேசாமை, மனதில் நிறைந்த எண்ணங்கள், பதில் சொல்லாமல் விலகுவது", "Water Violet|Mimulus|White Chestnut"),
        record("கேது", listOf("கேது","குரு"), "ஆன்மீகம் மீது தவறான அகந்தை, “எனக்கு யாரும் தேவையில்லை” என்ற தனிமை", "Vine|Clematis|Wild Oat", listOf("Wild Oat|Clematis|Vine")),
        record("கேது", listOf("கேது","சுக்கிரன்"), "உறவுகளில் பிணைப்பு இல்லாத பாசம், பிரிவு, Detached Love, Past life attraction", "Honeysuckle|Clematis|Wild Rose"),
        record("கேது", listOf("கேது","சனி"), "தவம் + பயம் + guilt; உலக வாழ்க்கையிலிருந்து முழு விலகல்", "Sweet Chestnut|Pine|Star of Bethlehem"),
        record("கேது", listOf("கேது","ராகு"), "மனதில் மாயையும் விலகலும் சேர்ந்து குழப்பம்", "Mustard|Wild Oat|Clematis|Scleranthus", listOf("Mustard|Scleranthus|Wild Oat")),

        // RAHU section (8)
        record("ராகு", listOf("ராகு","சூரியன்"), "புகழுக்காக தன்னலமான முயற்சி; பெரியவராகத் தோன்றவேண்டும் என்ற விருப்பு", "Vine|Agrimony|Centaury"),
        record("ராகு", listOf("ராகு","சந்திரன்"), "உணர்ச்சி மீது ஆசை; கற்பனை, illusion, emotional craving", "Honeysuckle|Chicory|Heather"),
        record("ராகு", listOf("ராகு","செவ்வாய்"), "ஆட்சி ஆசை, ஆணவ ஆசை; விரைவாக வெற்றி பெறவேண்டும்", "Impatiens|Rock Rose|Vervain", listOf("Impatiens|Rock Rose|Vervain")),
        record("ராகு", listOf("ராகு","புதன்"), "பேச்சில் சூழ்ச்சி; பொய் வாக்குறுதிகள், over-smart behavior", "Cerato|Larch|Scleranthus"),
        record("ராகு", listOf("ராகு","குரு"), "ஆன்மீக ஆசை, அடிப்படை இல்லாத fake guru syndrome", "Cerato|Wild Oat|Agrimony", listOf("Cerato|Agrimony|Wild Oat")),
        record("ராகு", listOf("ராகு","சுக்கிரன்"), "உறவுகளில் மாயை, ஆசை, கற்பனை காதல்", "Crab Apple|Heather|Honeysuckle", listOf("Heather|Crab Apple|Chicory")),
        record("ராகு", listOf("ராகு","சனி"), "பயத்துடனான வெற்றி ஆசை, guilt-லிருந்து வெளியே வர முடியாமை", "Pine|Sweet Chestnut|Mimulus"),
        record("ராகு", listOf("ராகு","கேது"), "Past life delusion, detachment vs desire குழப்பம்", "Clematis|Mustard|Wild Rose"),

        // SATURN section (8 pairs + 1 triple)
        record("சனி", listOf("சனி","சூரியன்"), "தந்தை/தலைமைப் பிரச்சனை, தன்னம்பிக்கை குறைவு, புற நிர்ணயத்தில் வாழ்தல்", "Larch|Willow|Star of Bethlehem"),
        record("சனி", listOf("சனி","சந்திரன்"), "மன அழுத்தம், தனிமை, பழைய பிணைகள், தாய்மையின் பற்றின்மை", "Sweet Chestnut|Mustard|Gentian", listOf("Sweet Chestnut|Mustard")),
        record("சனி", listOf("சனி","செவ்வாய்"), "கோபம் அடக்கப்படுதல், சீறல் உள்ளே போதல், உடல்/உணர்வு வலிப்பு", "Cherry Plum|Rock Water|Willow", listOf("Rock Water|Cherry Plum")),
        record("சனி", listOf("சனி","சூரியன்","செவ்வாய்"), "தனிமை + சீற்றம் + தற்காலிக தடைகள்; ஆணவம், தடுப்பு, வெளிப்பட முடியாத கோபம்", "Impatiens|Vine|Willow|Sweet Chestnut|Larch"),
        record("சனி", listOf("சனி","புதன்"), "குறைந்த அறிவு நம்பிக்கை, தீர்மானமின்மை, சிந்தனை ஊக்கம் இழப்பு", "Cerato|Scleranthus|Elm"),
        record("சனி", listOf("சனி","குரு"), "நம்பிக்கையின்மை, உயர்நோக்கு குறைபாடு, மதநம்பிக்கைகளில் குழப்பம்", "Gentian|Wild Oat|Walnut"),
        record("சனி", listOf("சனி","சுக்கிரன்"), "பாச பிணைப்பு, வலிமை இல்லாத உறவுகள், பாசத்தால் அடிமைப்பட்ட மனநிலை", "Chicory|Centaury|Red Chestnut"),
        record("சனி", listOf("சனி","ராகு"), "உளவியல் சிக்கல், திடீர் பயம், பழைய நினைவுகள் எழுதல், கட்டுப்பாடில்லாத பயம்", "Aspen|Cherry Plum|Crab Apple|Star of Bethlehem"),
        record("சனி", listOf("சனி","கேது"), "ஆன்ம வலிப்பு, ஏமாற்ற உணர்வு, பழைய தோல்விகளை மறக்க முடியாமை", "Sweet Chestnut|Star of Bethlehem|Honeysuckle|Wild Rose"),

        // JUPITER section (8)
        record("குரு", listOf("குரு","சூரியன்"), "மிக அதிகமான தன்னம்பிக்கை, “நான் பெரியவன்” என்ற ஈகோ", "Vervain|Vine|Rock Water"),
        record("குரு", listOf("குரு","சந்திரன்"), "உணர்வுகளில் ஆதாயம் தேடல், over-emotional optimism", "Agrimony|Chestnut Bud|Gentian"),
        record("குரு", listOf("குரு","செவ்வாய்"), "நீதி பற்றிய கோபம், நியாயத்தை வலுக்கட்டாயம் செய்யும் குணம்", "Vervain|Beech|Impatiens", listOf("Vervain|Beech|Holly")),
        record("குரு", listOf("குரு","புதன்"), "பெரிதாக பேசும் குணம், அறிவில் புடைசுருக்கு, ஆழமில்லாத idealism", "Chestnut Bud|Wild Oat|Cerato"),
        record("குரு", listOf("குரு","சுக்கிரன்"), "ஆசை, காமம், மகிழ்ச்சி மீது மிகை எதிர்பார்ப்பு", "Heather|Chicory|Honeysuckle"),
        record("குரு", listOf("குரு","சனி"), "ஆழமான ஆன்மீகக் குழப்பம், தடைப்பட்ட நம்பிக்கை, குழப்பமான தார்மீகம்", "Elm|Wild Oat|Mustard", listOf("Elm|Mustard|Wild Oat")),
        record("குரு", listOf("குரு","ராகு"), "பாசிட்டிவ் போலத் தெரியும் ஆசை, அடிப்படை இல்லாத ஆன்மீக அடையாளம்", "Agrimony|Crab Apple|Cerato", listOf("Cerato|Crab Apple|Vervain")),
        record("குரு", listOf("குரு","கேது"), "ஆன்மீக தவிப்பு, உலகத்தில் இருந்து விலகும் பிரமிப்பு", "Wild Rose|Clematis|Mustard|Star of Bethlehem")
    )

    /** Finds records for an observed conjunction without discarding source-section duplicates. */
    fun findForPlanets(planets: Set<String>): List<ConjunctionRemedyRecord> {
        val wanted = planets.toSet()
        return records.filter { it.planets.toSet() == wanted }
    }

    /** Returns distinct remedy names while retaining the full source records separately. */
    fun aggregateMainRemedies(matches: List<ConjunctionRemedyRecord>): List<String> =
        matches.flatMap { it.mainRemedies }.distinct()
}
