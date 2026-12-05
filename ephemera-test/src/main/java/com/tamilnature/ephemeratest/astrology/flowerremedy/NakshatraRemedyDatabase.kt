package com.tamilnature.ephemeratest.astrology.flowerremedy

/** User-supplied 27 Nakshatra nature and Bach remedy associations. */
object NakshatraRemedyDatabase {
    val records: List<NakshatraRemedy> = listOf(
        NakshatraRemedy("அசுவினி", "ஆற்றல் நிறைந்தவர், திடீரென முடிவெடுப்பவர்", FlowerRemedy("Impatiens")),
        NakshatraRemedy("பரணி", "கடமை உணர்ச்சி, உள் வேதனை", FlowerRemedy("Oak")),
        NakshatraRemedy("கார்த்திகை", "தீவிரம், உணர்ச்சி ஓட்டம்", FlowerRemedy("Vervain")),
        NakshatraRemedy("ரோகிணி", "கலை உணர்வு, ஆசை மிகுந்தவர்", FlowerRemedy("Chicory")),
        NakshatraRemedy("மிருகசீரிஷம்", "ஆராய்ச்சி மனோபாவம், சந்தேகம்", FlowerRemedy("Cerato")),
        NakshatraRemedy("திருவாதிரை", "சீரமைப்பு, ஆதரவு தேடும்", FlowerRemedy("Centaury")),
        NakshatraRemedy("புனர்பூசம்", "மூளைநிலை மாற்றம், இருமுனைத் தன்மை", FlowerRemedy("Scleranthus")),
        NakshatraRemedy("பூசம்", "உணர்ச்சி அடக்கம், தாய் தன்மை", FlowerRemedy("Agrimony")),
        NakshatraRemedy("ஆயில்யம்", "அடக்கமாக, உள்ளிருக்கும் ஆத்திரம்", FlowerRemedy("Willow")),
        NakshatraRemedy("மகம்", "ஆட்சி உணர்வு, கௌரவம் விரும்பும்", FlowerRemedy("Vine")),
        NakshatraRemedy("பூரம்", "கலைஞர், புகழ் விரும்புதல்", FlowerRemedy("Heather")),
        NakshatraRemedy("உத்திரம்", "ஒழுங்கு, நியாய உணர்வு", FlowerRemedy("Rock Water")),
        NakshatraRemedy("ஹஸ்தம்", "நுட்பம், உதவி விரும்புதல்", FlowerRemedy("Centaury")),
        NakshatraRemedy("சித்திரை", "அழகு, அர்த்தமுள்ள செயல்", FlowerRemedy("Crab Apple")),
        NakshatraRemedy("சுவாதி", "சுயாதீனம், மாற்றம் விரும்புவது", FlowerRemedy("Walnut")),
        NakshatraRemedy("விசாகம்", "இருமனப் பக்குவம், தீவிர எண்ணங்கள்", FlowerRemedy("Scleranthus")),
        NakshatraRemedy("அனுஷம்", "ஆழ்ந்த உணர்ச்சி, கண்ணியம்", FlowerRemedy("Holly")),
        NakshatraRemedy("கேட்டை", "நேர்மை, உள் பீடம்", FlowerRemedy("Pine")),
        NakshatraRemedy("மூலம்", "சீரழிதல், மீளச் சொல்வது", FlowerRemedy("Star of Bethlehem")),
        NakshatraRemedy("பூராடம்", "சிந்தனை ஆழம், கனவு காண்போர்", FlowerRemedy("Clematis")),
        NakshatraRemedy("உத்திராடம்", "பொறுப்பு உணர்வு, கடமை", FlowerRemedy("Elm")),
        NakshatraRemedy("திருவோணம்", "திட்டமிடல், திட்டவட்டம்", FlowerRemedy("Hornbeam")),
        NakshatraRemedy("அவிட்டம்", "விசாரணை, உயர்நிலை நோக்கம்", FlowerRemedy("Water Violet")),
        NakshatraRemedy("சதயம்", "சமுதாய உணர்வு, இனிய கனவுகள்", FlowerRemedy("Chicory")),
        NakshatraRemedy("பூரட்டாதி", "இரட்டை மனநிலை, தத்துவம்", FlowerRemedy("Wild Oat")),
        NakshatraRemedy("உத்திரட்டாதி", "அமைதி, ஆன்மிகம்", FlowerRemedy("Wild Rose")),
        NakshatraRemedy("ரேவதி", "கனிவு, பரிவானவர்", FlowerRemedy("Sweet Chestnut")),
    )

    fun find(nakshatra: String): NakshatraRemedy? =
        records.firstOrNull { it.nakshatra == nakshatra }
}