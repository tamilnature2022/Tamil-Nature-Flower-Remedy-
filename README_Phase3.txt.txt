ASTRO FLOWER REMEDY – PHASE 3
Conjunction remedy database

Files:
- ConjunctionRemedyDatabase.kt

Package:
com.tamilnature.ephemeratest.astrology.flowerremedy

Contents:
- User-supplied conjunction mappings, preserving source-graha section.
- Main remedies and special-example remedies stored separately.
- Repeated/reverse-order source entries retained rather than silently merged.
- 3.0 degree default orb constant.

Integration:
Copy the Kotlin file into:
app/src/main/java/com/tamilnature/ephemeratest/astrology/flowerremedy/

Then sync and build. This file is data-only and does not modify MainActivity or D1-D60 logic.

Important verification:
The database includes the 75 source rows as collated from the conversation. Some pairings occur in more than one source-graha section (for example Sun+Moon and Moon+Sun); these are deliberately preserved. The database does not yet include the separate 27 Nakshatra and 9 standalone Graha datasets.

Safety:
Astrology/remedy associations are conceptual user-supplied mappings, not medical diagnosis or clinically validated treatment.
