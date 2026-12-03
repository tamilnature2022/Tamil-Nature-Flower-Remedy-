package com.tamilnature.ephemeratest

/**
 * Phase 43: Final integrated D1–D60 report composer.
 * This is a report-organization and completeness layer; it does not invent predictions.
 */
object FinalVargaReportEngine {
    data class ReportInput(
        val rawReport: String,
        val chartName: String,
        val focusHouses: List<Int>
    )

    fun build(input: ReportInput): String {
        val report = input.rawReport.trim()
        val sb = StringBuilder()
        sb.append("\n\n==================================================\n")
        sb.append("PHASE 43 — FINAL INTEGRATED VARGA REPORT\n")
        sb.append("==================================================\n")
        sb.append("தற்போதைய ஆய்வு வர்க்கம்: ${input.chartName}\n")
        sb.append("கவன பாவங்கள்: ${input.focusHouses.distinct().sorted().joinToString(", ").ifBlank { "குறிப்பிடப்படவில்லை" }}\n")

        val requiredSections = listOf(
            "MASTER VARGA",
            "STRENGTH",
            "ASPECT",
            "BHAVA",
            "DOMAIN",
            "CROSS-VARGA"
        )
        val present = requiredSections.filter { key ->
            report.contains(key, ignoreCase = true)
        }
        val missing = requiredSections - present.toSet()

        sb.append("\nஒருங்கிணைந்த ஆய்வு நிலை:\n")
        sb.append("• கண்டறியப்பட்ட ஆய்வு பகுதிகள்: ${present.size}/${requiredSections.size}\n")
        present.forEach { sb.append("  ✓ $it\n") }
        if (missing.isNotEmpty()) {
            sb.append("• அறிக்கையில் தெளிவாகக் கண்டறியப்படாத பகுதிகள்:\n")
            missing.forEach { sb.append("  ! $it\n") }
        } else {
            sb.append("• முக்கிய ஆய்வு பகுதிகள் அனைத்தும் அறிக்கையில் உள்ளன.\n")
        }

        sb.append("\nபலன் வாசிக்கும் வரிசை:\n")
        sb.append("1. D1 அடிப்படை நிலை மற்றும் தொடர்புடைய பாவங்களை முதலில் மதிப்பிடவும்.\n")
        sb.append("2. வாழ்க்கைத் துறைக்கு பொருத்தமான வர்க்கத்தைத் தேர்ந்தெடுத்து அதன் பாவம், அதிபதி, கிரக நிலையைப் பார்க்கவும்.\n")
        sb.append("3. Varga Strength, Aspect, Bhava மற்றும் Domain முடிவுகளை ஒன்றாக ஒப்பிடவும்.\n")
        sb.append("4. Cross-Varga பகுதியில் மீண்டும் வரும் அமைப்புகளையும் முரண்பாடுகளையும் சரிபார்க்கவும்.\n")
        sb.append("5. முரண்பாடு இருந்தால் அதை மறைக்காமல் இறுதி குறிப்பில் பதிவு செய்யவும்.\n")

        sb.append("\nதரவு மற்றும் வரம்புகள்:\n")
        sb.append("• இந்த அறிக்கை உள்ளீட்டுக் கணக்கீடுகள் மற்றும் ஏற்கனவே உருவாக்கப்பட்ட Engine முடிவுகளை ஒழுங்குபடுத்துகிறது.\n")
        sb.append("• இது தனியாக புதிய கிரக பலம், சுப/பாப தீர்ப்பு, நிகழ்வு தேதி அல்லது நிகழ்வு உறுதியை கணக்கிடாது.\n")
        sb.append("• பிறந்த நேரத் துல்லியம், அயனாம்சம், கிரக நீளவியல் மற்றும் வர்க்கக் கணக்கீட்டு முறையை உறுதிப்படுத்த வேண்டும்.\n")
        sb.append("• ஜோதிட விளக்கத்தை ஆய்வு/பாரம்பரியக் கருத்தாகவே அணுகவும்; உறுதியான அறிவியல் கணிப்பு எனக் கருத வேண்டாம்.\n")
        sb.append("\n---------------- EXISTING D1–D60 ANALYSIS ----------------\n")
        sb.append(report)
        sb.append("\n---------------- END OF FINAL REPORT ----------------\n")
        return sb.toString()
    }
}
