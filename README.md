# Tasbih Run: Mindful Dhikr

A serene, zero-fail 3D breath-paced dhikr journey for Android built with **Kotlin 2.3**, **Jetpack Compose**, and **Google Filament PBR 3D**.

> **Pure Ethos:** 100% free forever · Zero ads · Zero tracking · 100% offline (`INTERNET` permission omitted) · Zero musical instruments (pure tactile halal Foley audio) · Faceless modest Andalusian wayfarers.

---

## Highlights

- **4-Zone Twilight-to-Dawn PBR 3D World:** Journey through the *Twilight Reflecting Courtyard*, *Garden & Fountain Cloister*, *Desert Arch Causeway*, and *Golden Dawn Oasis* at 60–120 fps on Google Filament.
- **Tactile Single-Bead Tasbih Cord:** Slide, flick, or tap the single 3D-shaded bead (Dark Jade & Brass, Olive Wood, Matte Obsidian, Pearl Ceramic, Warm Amber) with natural acoustic Foley clicks and layered haptic detents.
- **Satisfying Circular Dhikr Medallions:** Magnetic leap arcs, 24k burnished-gold Islamic geometric medallions, 16-point starburst shockwave rings, 18 spiraling golden light embers, and synchronized HUD ripples.
- **Visual-First Onboarding & Guided First Run Coach:** Teaches purely through animated visual demonstrations and non-blocking live gesture cues rather than walls of text.
- **5 Sunnah Run Modes:** *Tasbih Fatimah (33·33·34)*, *100× Alhamdulillah*, *100× Istighfar* (clearing night mist into Fajr dawn), *Plant a Garden (33× / 100×)*, and *Endless Serenity* across 7 authentic adhkar.
- **Interactive 360° Personal Sanctuary:** Orbit and zoom around your private Chahar-Bagh oasis populated with earned date palms, olive trees, cypresses, tiered stone fountains, flower beds, and brass lanterns across 3 live atmospheres (*Golden Dawn*, *Fajr Sunrise*, *Starlit Night*).
- **Verified Authentic Hadith Library:** Bundled offline narrations exclusively from *Sahih al-Bukhari* and *Sahih Muslim* with clear English meanings and reflections.

---

## Build & Test

```bash
# Run unit tests and build debug APK
./gradlew testDebugUnitTest assembleDebug

# (Optional) Regenerate all 22 PBR .glb 3D assets via Blender
python3 tools/fetch_cc0_assets.py
/opt/homebrew/bin/blender --background --python tools/generate_assets.py
```

---

## Privacy & Ownership

- **Owner & Publisher:** Syed Irfan (Sole Proprietorship operating under trade name **AltCorp**)
- **Privacy Policy:** [docs/web/privacy.html](docs/web/privacy.html) · Hosted at [https://altcorp.in/tasbihrun/privacy.html](https://altcorp.in/tasbihrun/privacy.html)
- **Optional Support:** [https://buymeacoffee.com/warriorsushi](https://buymeacoffee.com/warriorsushi)
- **Third-Party CC0 Assets:** Documented in [THIRD_PARTY_ASSETS.md](THIRD_PARTY_ASSETS.md)
