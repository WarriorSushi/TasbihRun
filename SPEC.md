# Approved Product & Engineering Specification (Android Native v1)

> **Working Title:** Deen Run *(placeholder — replace with final chosen name & package ID before scaffolding)*  
> **Platform:** Android Native (Kotlin + Jetpack Compose + Google Filament PBR 3D)  
> **Ethos:** 100% free, zero ads, zero tracking, zero online database (`INTERNET` permission omitted), strictly halal visuals & audio.

---

## 1. Visual Direction (Locked: Direction B + 4-Zone Style 2 → Style 1 Progression)

Inspect all 4 approved target reference renders in `docs/concept_art/`:
1. `docs/concept_art/zone_1_twilight_courtyard_direction_b.jpg` — **Zone 1 (0–25%):** Twilight Reflecting Pool Courtyard (deep Fajr indigo sky, travertine horseshoe arch colonnades, warm glowing brass lanterns, mirror-like flanking pools, geometric marble floor).
2. `docs/concept_art/zone_2_garden_cloister.jpg` — **Zone 2 (25–55%):** Open Garden & Fountain Cloister (colonnade opens into balustrades, cypress/olive trees, tiered stone fountains, violet pre-dawn horizon).
3. `docs/concept_art/zone_3_desert_bridge.jpg` — **Zone 3 (55–80%):** Open Desert Arch Causeway (final courtyard arch opens onto elevated sandstone bridge across sunlit desert dunes with solitary monumental pointed arches framing Fajr sunrise).
4. `docs/concept_art/zone_4_dawn_oasis.jpg` — **Zone 4 (80–100%):** Golden Dawn Oasis Sanctuary Finale (warm golden sunrise, blooming date palms & garden beds, turquoise water channels, sunlit domed pavilion ahead).

### Strict Halal Visual & Audio Guardrails
- **Completely faceless stylized traveler** (seen from behind/3-quarter view in modest flowing cloak/robes). Provide selectable **Male Cloaked Traveler** and **Female Modest Abaya-Cloak Traveler** silhouettes + 3 robe palettes (*Indigo Twilight*, *Ivory Dawn*, *Emerald Oasis*).
- **Zero literal depictions of Jannah or Jahannam** — use symbolic twilight-to-dawn atmosphere and blooming gardens.
- **Zero musical instruments** — pure tactile Foley audio only (dull wooden/stone bead clacks, soft cushioned jump pops, calm breeze, subtle courtyard water ambience).
- **Zero public leaderboards** (avoiding *riya*). 100% private local streaks & Personal Sanctuary.

---

## 2. Signature Tactile Control: Single-Bead Tasbih Widget
- **Anchored cleanly on a vertical cord** at bottom-right by default; user-configurable in Settings to **Bottom-Left**, **Bottom-Center**, or **Bottom-Right**.
- Shows **ONE single prominent 3D tactile tasbih bead** on the vertical cord (never a full loop).
- **Primary gesture — Flick / Slide Up:** Pushing the bead upward gives subtle tactile resistance, glides off the top of the cord with a dull satisfying wooden/stone clack + crisp haptic detent, and smoothly brings the next bead up from the bottom.
- **Accessibility toggle:** Optional tap-on-bead to advance for tired thumbs.
- **Zero-fail breath-paced flow:** Each bead advance leaps the runner in a graceful arc through the glowing circular dhikr medallion. Configurable gentle recitation pace cooldown (*Unhurried ~1.5s* / *Natural ~1.0s* / *Brisk ~0.6s*). If the user pauses, the runner never fails or crashes — they smoothly slow to a calm stride and wait gracefully.

---

## 3. Android-Native Tech Stack
- **Language & UI:** Kotlin 2.x + Jetpack Compose (Material 3 customized to Andalusian Twilight Indigo / Warm Gold / Ivory palette), Min SDK 26, Target SDK 35, edge-to-edge.
- **3D PBR Engine:** **Google Filament** (`com.google.android.filament:filament-android`, `gltfio-android`, `filament-utils-android`) driven by `SurfaceView` + `Choreographer` at 60–120 fps.
- **3D Asset Pipeline (Hybrid: Real CC0 Assets First + Blender Customization):**
  - **Use real free CC0 assets wherever available** (never reinvent trees, textures, or rigs from scratch):
    - **PBR Textures (CC0):** Download real tileable marble, travertine, sandstone, and sand PBR maps from **ambientCG** / **Poly Haven** (resized/compressed for mobile).
    - **Nature & Props (CC0 `.glb`):** Pull low-poly date palms, cypress/olive trees, bushes, lanterns, and stone props from **Quaternius**, **Kenney.nl**, **Poly Pizza**, and **KhronosGroup/glTF-Sample-Assets** (`Lantern`).
    - **Animated Character Base (CC0 `.glb`):** Pull a clean CC0 rigged run/jump base (e.g., `mintdotgg/free-animated-3d-characters` or Quaternius) and fit a modest faceless male/female cloak over it in Blender.
  - **Use local Blender (`/opt/homebrew/bin/blender --background --python`)** specifically for the custom Islamic architectural pieces that aren't readily available in CC0 packs (Andalusian horseshoe & pointed arches, geometric marble walkway tiles, reflecting pool channels, desert bridge bays, glowing medallions, tasbih beads) AND to normalize scale, apply CC0 PBR textures, and export clean mobile-ready `.glb` files.
- **Audio:** Android `SoundPool` (zero-latency dull bead clacks & soft pops) + `MediaPlayer` (subtle toggleable breeze/water ambience). Source real **CC0** Foley audio from **Kenney Audio** / **Freesound (CC0)** / **OpenGameArt (CC0)** (or cleanly synthesized organic Foley fallback only if a specific sound isn't downloadable).
- **Haptics:** Native `VibratorManager` / `VibrationEffect` (micro-tick on drag, woody detent on bead pass, soft shimmer on medallion collect, warm double-pulse at 33 / 66 / 100 milestones).
- **Persistence:** Jetpack **Room** (run logs, daily streaks, planted Personal Sanctuary items) + **Preferences DataStore** (bead position, bead material, traveler silhouette, medallion script, pace, audio/haptics).

---

## 4. Complete Feature Set (v1)
- **5 Sunnah Run Modes:**
  1. **Tasbih Fatimah (33–33–34):** 33× *SubhanAllah* → 33× *Alhamdulillah* → 34× *Allahu Akbar* (3-stage lighting progression).
  2. **100× Alhamdulillah Run:** Full 4-zone twilight-to-dawn journey.
  3. **100× Istighfar Run:** 100× *Astaghfirullah* (night mist clearing to dawn).
  4. **Plant a Garden Run (33× or 100×):** *SubhanAllahi wa bihamdihi* — visibly sprouts garden elements and permanently plants a date palm, olive tree, cypress, fountain, or lantern into the **Personal Sanctuary**.
  5. **Endless Serenity Mode:** Any chosen dhikr (*SubhanAllah*, *Alhamdulillah*, *Allahu Akbar*, *Astaghfirullah*, *La ilaha illallah*, *SubhanAllahi wa bihamdihi*, *Salawat*) with smoothly cycling zones.
- **Screens:**
  1. **Home / Courtyard Hub** (live drifting 3D twilight courtyard backdrop, today's quiet summary, streak badge, 5 run mode cards, bottom nav).
  2. **Active Run Viewport** (edge-to-edge 3D Filament scene, minimal top counter + dhikr label + pause, glowing medallion with Arabic + English transliteration default & Settings toggles, single-bead tasbih widget).
  3. **Calm Completion Reflection** (total adhkar, time spent, newly planted Sanctuary item, short authentic hadith reminder).
  4. **Personal Sanctuary** (interactive 3D oasis viewer showcasing all trees, fountains, and lanterns earned from completed runs).
  5. **Progress & Streaks** (private offline daily streak, calendar, lifetime totals by dhikr).
  6. **Settings** (bead position L/C/R, 5 bead materials: Dark Jade & Brass / Olive Wood / Matte Obsidian / Pearl Ceramic / Warm Amber, male/female traveler + 3 robe palettes, medallion script: Arabic / English / Both + optional translation, pace control, independent SFX / Ambience / Haptics controls).

---

## 5. Phased Execution Roadmap
- **Phase 1 (Foundation & Playable 3D Core):** Verify/install JDK & Android SDK packages via `/opt/homebrew/bin/android sdk`, scaffold Kotlin + Compose + Filament project, build `tools/generate_assets.py` for modular `.glb` assets, wire up Filament PBR Zone 1 courtyard + pooled endless track + runner jump physics + single-bead vertical swipe widget + layered haptics, build & visually verify on Android Emulator (`android run` + `android screen`).
- **Phase 2 (4-Zone World, Sunnah Modes & Halal Audio):** Add Zones 2–4 modular bays + smooth twilight-to-dawn sky/sun/fog/lantern interpolation, implement all 5 Sunnah Run modes, Arabic/English glowing medallions, and halal Foley `SoundPool` audio.
- **Phase 3 (Personal Sanctuary, Streaks, Settings & Polish):** Implement Room + DataStore persistence, interactive 3D Personal Sanctuary oasis, male/female traveler & 5 bead materials, full Settings screen, unit tests (`./gradlew testDebugUnitTest`), offline manifest check, and visual QA across all screens on Android Emulator.
