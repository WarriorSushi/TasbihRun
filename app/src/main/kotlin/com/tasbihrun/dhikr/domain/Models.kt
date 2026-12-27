package com.tasbihrun.dhikr.domain

/**
 * Shared domain contracts for Tasbih Run: Mindful Dhikr.
 * Read-only shared contract across Audio/Haptics, Data/Compose UI, and Google Filament 3D Engine.
 */

enum class DhikrPhrase(
    val id: String,
    val arabic: String,
    val transliteration: String,
    val displayTitle: String,
    val englishMeaning: String,
    val reflection: String = "",
    val whenToRecite: String = "Anytime in calm remembrance"
) {
    SUBHANALLAH(
        id = "subhanallah",
        arabic = "سُبْحَانَ اللَّهِ",
        transliteration = "SUBHANALLAH",
        displayTitle = "SubhanAllah",
        englishMeaning = "Glory be to Allah, free from all imperfection",
        reflection = "Declare Allah’s absolute perfection above every worry, flaw, and limitation.",
        whenToRecite = "33× after every obligatory prayer & before sleep"
    ),
    ALHAMDULILLAH(
        id = "alhamdulillah",
        arabic = "الْحَمْدُ لِلَّهِ",
        transliteration = "ALHAMDULILLAH",
        displayTitle = "Alhamdulillah",
        englishMeaning = "All praise and gratitude belong to Allah",
        reflection = "Anchor your heart in thankfulness for every breath, blessing, and mercy.",
        whenToRecite = "33× after Salah, after meals & throughout the day"
    ),
    ALLAHU_AKBAR(
        id = "allahu_akbar",
        arabic = "اللَّهُ أَكْبَرُ",
        transliteration = "ALLAHU AKBAR",
        displayTitle = "Allahu Akbar",
        englishMeaning = "Allah is the Greatest, greater than all else",
        reflection = "Place every concern beneath the majesty and greatness of your Lord.",
        whenToRecite = "33 to 34 times after Salah & when beginning anew"
    ),
    ASTAGHFIRULLAH(
        id = "astaghfirullah",
        arabic = "أَسْتَغْفِرُ اللَّهَ",
        transliteration = "ASTAGHFIRULLAH",
        displayTitle = "Astaghfirullah",
        englishMeaning = "I seek forgiveness from Allah",
        reflection = "Turn back to Allah’s boundless mercy and let the mist of heaviness clear.",
        whenToRecite = "Morning, evening, after prayer & up to 100× daily"
    ),
    SUBHANALLAHI_WA_BIHAMDIHI(
        id = "subhanallahi_wa_bihamdihi",
        arabic = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
        transliteration = "SUBHANALLAHI WA BIHAMDIHI",
        displayTitle = "SubhanAllahi wa bihamdihi",
        englishMeaning = "Glory be to Allah and praise Him",
        reflection = "Light upon the tongue, heavy on the Scale, and among the most beloved words to Allah.",
        whenToRecite = "Morning & evening, or 100× daily"
    ),
    LA_ILAHA_ILLALLAH(
        id = "la_ilaha_illallah",
        arabic = "لَا إِلَٰهَ إِلَّا اللَّهُ",
        transliteration = "LA ILAHA ILLALLAH",
        displayTitle = "La ilaha illallah",
        englishMeaning = "There is no deity worthy of worship except Allah",
        reflection = "The purest testimony of tawhid, renewing calm certainty in the heart.",
        whenToRecite = "Anytime: morning, evening & quiet stillness"
    ),
    SALAWAT(
        id = "salawat",
        arabic = "اللَّهُمَّ صَلِّ عَلَىٰ مُحَمَّدٍ",
        transliteration = "ALLAHUMMA SALLI 'ALA MUHAMMAD",
        displayTitle = "Salawat",
        englishMeaning = "O Allah, send peace & blessings upon Muhammad ﷺ",
        reflection = "Honor the Prophet ﷺ; whoever sends one blessing, Allah blesses tenfold.",
        whenToRecite = "Especially on Fridays, morning & evening"
    );

    companion object {
        fun fromId(id: String): DhikrPhrase =
            entries.firstOrNull { it.id == id } ?: SUBHANALLAH
    }
}

enum class RunMode(
    val id: String,
    val title: String,
    val subtitle: String,
    val totalTarget: Int?, // null for Endless Serenity
    val plantsSanctuaryGift: Boolean
) {
    TASBIH_FATIMAH(
        id = "tasbih_fatimah",
        title = "Tasbih Fatimah",
        subtitle = "33× SubhanAllah · 33× Alhamdulillah · 34× Allahu Akbar",
        totalTarget = 100,
        plantsSanctuaryGift = true
    ),
    ALHAMDULILLAH_100(
        id = "alhamdulillah_100",
        title = "100× Alhamdulillah",
        subtitle = "Full 4-zone twilight-to-dawn journey of gratitude",
        totalTarget = 100,
        plantsSanctuaryGift = true
    ),
    ISTIGHFAR_100(
        id = "istighfar_100",
        title = "100× Istighfar",
        subtitle = "100× Astaghfirullah, night mist clearing into dawn light",
        totalTarget = 100,
        plantsSanctuaryGift = true
    ),
    PLANT_GARDEN_33(
        id = "plant_garden_33",
        title = "Plant a Garden · 33×",
        subtitle = "33× SubhanAllahi wa bihamdihi, earns +1 Oasis Seed",
        totalTarget = 33,
        plantsSanctuaryGift = true
    ),
    PLANT_GARDEN_100(
        id = "plant_garden_100",
        title = "Plant a Garden · 100×",
        subtitle = "100× SubhanAllahi wa bihamdihi, earns +2 Oasis Seeds",
        totalTarget = 100,
        plantsSanctuaryGift = true
    ),
    ENDLESS_SERENITY(
        id = "endless_serenity",
        title = "Endless Serenity",
        subtitle = "Open, unhurried remembrance with any chosen dhikr",
        totalTarget = null,
        plantsSanctuaryGift = false
    );

    companion object {
        fun fromId(id: String): RunMode =
            entries.firstOrNull { it.id == id } ?: TASBIH_FATIMAH
    }
}

enum class WorldZone(
    val index: Int,
    val title: String,
    val startProgress: Float,
    val endProgress: Float
) {
    ZONE_1_TWILIGHT_COURTYARD(0, "Twilight Courtyard", 0.00f, 0.22f),
    ZONE_3_DESERT_BRIDGE(2, "Open Desert Sands", 0.22f, 0.52f),
    ZONE_2_GARDEN_CLOISTER(1, "Wildflower & Olive Meadow", 0.52f, 0.76f),
    ZONE_4_DAWN_OASIS(3, "Golden Dawn Oasis", 0.76f, 1.00f);

    companion object {
        fun forProgress(progress: Float): WorldZone {
            val p = progress.coerceIn(0f, 1f)
            return when {
                p < 0.22f -> ZONE_1_TWILIGHT_COURTYARD
                p < 0.52f -> ZONE_3_DESERT_BRIDGE
                p < 0.76f -> ZONE_2_GARDEN_CLOISTER
                else -> ZONE_4_DAWN_OASIS
            }
        }
    }
}

enum class BeadPosition(val label: String, val defaultHorizontalBias: Float) {
    BOTTOM_LEFT("Bottom-Left", 0.14f),
    BOTTOM_CENTER("Bottom-Center", 0.50f),
    BOTTOM_RIGHT("Bottom-Right", 0.86f)
}

enum class AppThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("Auto")
}

enum class RunEnvironmentChoice(
    val label: String,
    val subtitle: String,
    val fixedZone: WorldZone?
) {
    AUTO_JOURNEY("All Scenes", "Travels from courtyard to desert, meadow & oasis", null),
    OPEN_DESERT("Open Desert", "Endless golden sand dunes · Zero pillars", WorldZone.ZONE_3_DESERT_BRIDGE),
    PALACE_COURTYARD("Courtyard", "Inlaid star-marble & calm reflecting pools", WorldZone.ZONE_1_TWILIGHT_COURTYARD),
    WILDFLOWER_MEADOW("Meadow", "Rolling green olive hills & terracotta path", WorldZone.ZONE_2_GARDEN_CLOISTER),
    PALM_OASIS("Palm Oasis", "Date palms & crystal turquoise water", WorldZone.ZONE_4_DAWN_OASIS)
}

enum class RunWeatherMood(
    val label: String,
    val subtitle: String,
    val fixedSkyProgress: Float?
) {
    DYNAMIC_DAWN("Twilight to Dawn", "Stars gradually rise into golden sunrise", null),
    SUMMER_DAY("Summer Day", "Bright warm sunlit sky", 0.94f),
    STARLIT_NIGHT("Clear Night", "Crescent moon, stars & warm lanterns", 0.06f),
    GENTLE_RAIN("Rainy", "Soft falling silver rain & cool mist", 0.16f),
    WINDY_BREEZE("Windy", "Sweeping desert & courtyard breeze ribbons", 0.36f),
    SPRING_BLOSSOM("Spring", "Fresh morning light & drifting blossom petals", 0.64f),
    CRISP_WINTER("Winter", "Cool frost sky & gently drifting snow", 0.14f)
}

enum class BeadMaterial(
    val label: String,
    val primaryColorHex: Long,
    val secondaryColorHex: Long,
    val highlightColorHex: Long,
    val capMetalHex: Long,
    val glbAssetName: String
) {
    DARK_JADE_BRASS(
        label = "Dark Jade & Brass",
        primaryColorHex = 0xFF164A3BL,
        secondaryColorHex = 0xFF0A261EL,
        highlightColorHex = 0xFF6CC4A1L,
        capMetalHex = 0xFFD9AE5FL,
        glbAssetName = "models/tasbih_bead_jade.glb"
    ),
    OLIVE_WOOD(
        label = "Olive Wood",
        primaryColorHex = 0xFF7D5632L,
        secondaryColorHex = 0xFF472E17L,
        highlightColorHex = 0xFFC79A6BL,
        capMetalHex = 0xFFC69C53L,
        glbAssetName = "models/tasbih_bead_olive_wood.glb"
    ),
    MATTE_OBSIDIAN(
        label = "Matte Obsidian",
        primaryColorHex = 0xFF23262EL,
        secondaryColorHex = 0xFF101217L,
        highlightColorHex = 0xFF687086L,
        capMetalHex = 0xFFC8A668L,
        glbAssetName = "models/tasbih_bead_obsidian.glb"
    ),
    PEARL_CERAMIC(
        label = "Pearl Ceramic",
        primaryColorHex = 0xFFEAE2D3L,
        secondaryColorHex = 0xFFB8AC99L,
        highlightColorHex = 0xFFFFFFFFL,
        capMetalHex = 0xFFD7AF63L,
        glbAssetName = "models/tasbih_bead_pearl.glb"
    ),
    WARM_AMBER(
        label = "Warm Amber",
        primaryColorHex = 0xFFD4831FL,
        secondaryColorHex = 0xFF7D4107L,
        highlightColorHex = 0xFFFFDFA0L,
        capMetalHex = 0xFFE2B86BL,
        glbAssetName = "models/tasbih_bead_amber.glb"
    )
}

enum class TravelerSilhouette(
    val label: String,
    val glbAssetName: String
) {
    MALE_CLOAKED(
        label = "Male Cloaked Traveler",
        glbAssetName = "models/traveler_male.glb"
    ),
    FEMALE_MODEST_ABAYA(
        label = "Female Modest Abaya-Cloak",
        glbAssetName = "models/traveler_female.glb"
    )
}

enum class RobePalette(
    val label: String,
    val cloakRgb: FloatArray,
    val tunicRgb: FloatArray,
    val trimRgb: FloatArray,
    val previewColorHex: Long
) {
    INDIGO_TWILIGHT(
        label = "Indigo Twilight",
        cloakRgb = floatArrayOf(0.23f, 0.31f, 0.50f),
        tunicRgb = floatArrayOf(0.90f, 0.85f, 0.76f),
        trimRgb = floatArrayOf(0.90f, 0.74f, 0.40f),
        previewColorHex = 0xFF334978L
    ),
    IVORY_DAWN(
        label = "Ivory Dawn",
        cloakRgb = floatArrayOf(0.91f, 0.87f, 0.79f),
        tunicRgb = floatArrayOf(0.79f, 0.73f, 0.63f),
        trimRgb = floatArrayOf(0.86f, 0.69f, 0.35f),
        previewColorHex = 0xFFE8DEC9L
    ),
    EMERALD_OASIS(
        label = "Emerald Oasis",
        cloakRgb = floatArrayOf(0.12f, 0.30f, 0.25f),
        tunicRgb = floatArrayOf(0.87f, 0.83f, 0.75f),
        trimRgb = floatArrayOf(0.84f, 0.67f, 0.36f),
        previewColorHex = 0xFF1F4D40L
    ),
    CRIMSON_DUSK(
        label = "Pomegranate Dusk",
        cloakRgb = floatArrayOf(0.44f, 0.14f, 0.22f),
        tunicRgb = floatArrayOf(0.92f, 0.87f, 0.79f),
        trimRgb = floatArrayOf(0.93f, 0.76f, 0.38f),
        previewColorHex = 0xFF702438L
    )
}

enum class SanctuaryAtmosphere(
    val label: String,
    val worldProgress: Float
) {
    GOLDEN_DAWN("Golden Dawn", 0.94f),
    FAJR_SUNRISE("Fajr Sunrise", 0.36f),
    STARLIT_TWILIGHT("Starlit Night", 0.08f)
}

enum class MedallionScript(val label: String) {
    ARABIC_AND_TRANSLITERATION("Arabic + Transliteration"),
    ARABIC_ONLY("Arabic Only"),
    ENGLISH_ONLY("English Transliteration Only")
}

enum class RecitationPace(
    val label: String,
    val subtitle: String,
    val cooldownMs: Long
) {
    UNHURRIED("Calm", "Gentle pace", 1500L),
    NATURAL("Natural", "Responsive flow", 360L),
    BRISK("Fast", "Quick sprint", 180L)
}

enum class OasisGroundType(
    val id: String,
    val label: String,
    val glbAssetName: String
) {
    MARBLE_FLOOR(
        id = "ground_marble",
        label = "Marble Floor",
        glbAssetName = "models/oasis_tile_marble.glb"
    ),
    GARDEN_GRASS(
        id = "ground_grass",
        label = "Garden Grass",
        glbAssetName = "models/oasis_tile_grass.glb"
    );

    companion object {
        fun fromIdOrNull(id: String): OasisGroundType? =
            entries.firstOrNull { it.id == id }
    }
}

data class OasisGridCell(val gx: Int, val gz: Int) {
    val isStarterCourtyard: Boolean
        get() = gx in -STARTER_RADIUS..STARTER_RADIUS && gz in -STARTER_RADIUS..STARTER_RADIUS

    val isWaterChannelInStarter: Boolean
        get() = isStarterCourtyard && ((gx == 0 && gz != 0) || (gz == 0 && gx != 0))

    val isCentralPavilion: Boolean
        get() = gx == 0 && gz == 0

    fun toPropSlotIndex(): Int =
        PROP_SLOT_BASE + (gz + GRID_RADIUS) * GRID_SPAN + (gx + GRID_RADIUS)

    fun toGroundSlotIndex(): Int =
        GROUND_SLOT_BASE + (gz + GRID_RADIUS) * GRID_SPAN + (gx + GRID_RADIUS)

    fun worldCenterX(): Float = gx * CELL_SIZE_METERS
    fun worldCenterZ(): Float = gz * CELL_SIZE_METERS

    fun propWorldX(): Float = when {
        !isStarterCourtyard -> worldCenterX()
        gx == -2 -> -8.6f
        gx == 2 -> 8.6f
        gx == -1 -> -4.6f
        gx == 1 -> 4.6f
        else -> 0f
    }

    fun propWorldZ(): Float = when {
        !isStarterCourtyard -> worldCenterZ()
        gz == -2 -> -8.6f
        gz == 2 -> 8.6f
        gz == -1 -> -4.6f
        gz == 1 -> 4.6f
        else -> 0f
    }

    companion object {
        const val GRID_RADIUS = 6 // -6..+6 -> 13x13 expandable desert grid (70.2m x 70.2m)
        const val STARTER_RADIUS = 2 // -2..+2 -> central 5x5 courtyard (-13.5m..+13.5m)
        const val GRID_SPAN = GRID_RADIUS * 2 + 1 // 13
        const val CELL_SIZE_METERS = 5.4f
        const val PROP_SLOT_BASE = 1000
        const val GROUND_SLOT_BASE = 2000

        private val LEGACY_12_CELLS = arrayOf(
            OasisGridCell(-1, -1), OasisGridCell(1, -1),
            OasisGridCell(-2, -1), OasisGridCell(2, -1),
            OasisGridCell(-1,  1), OasisGridCell(1,  1),
            OasisGridCell(-2,  1), OasisGridCell(2,  1),
            OasisGridCell(-1, -2), OasisGridCell(1, -2),
            OasisGridCell(-2, -2), OasisGridCell(2, -2)
        )

        fun fromSlotIndex(slotIndex: Int): OasisGridCell {
            return when {
                slotIndex in GROUND_SLOT_BASE until (GROUND_SLOT_BASE + GRID_SPAN * GRID_SPAN) -> {
                    val idx = slotIndex - GROUND_SLOT_BASE
                    OasisGridCell((idx % GRID_SPAN) - GRID_RADIUS, (idx / GRID_SPAN) - GRID_RADIUS)
                }
                slotIndex in PROP_SLOT_BASE until (PROP_SLOT_BASE + GRID_SPAN * GRID_SPAN) -> {
                    val idx = slotIndex - PROP_SLOT_BASE
                    OasisGridCell((idx % GRID_SPAN) - GRID_RADIUS, (idx / GRID_SPAN) - GRID_RADIUS)
                }
                else -> {
                    val leg = ((slotIndex % LEGACY_12_CELLS.size) + LEGACY_12_CELLS.size) % LEGACY_12_CELLS.size
                    LEGACY_12_CELLS[leg]
                }
            }
        }
    }
}

data class ConstructedOasisTile(
    val cell: OasisGridCell,
    val groundType: OasisGroundType
)

enum class SanctuaryItemType(
    val id: String,
    val label: String,
    val description: String,
    val glbAssetName: String
) {
    DATE_PALM(
        id = "date_palm",
        label = "Date Palm",
        description = "Tall arching oasis palm swaying in golden dawn light",
        glbAssetName = "models/prop_date_palm.glb"
    ),
    OLIVE_TREE(
        id = "olive_tree",
        label = "Olive Tree",
        description = "Blessed silver-leafed olive tree rooted beside the cloister",
        glbAssetName = "models/prop_olive_tree.glb"
    ),
    CYPRESS_TREE(
        id = "cypress_tree",
        label = "Andalusian Cypress",
        description = "Slender evergreen courtyard cypress pointing skyward",
        glbAssetName = "models/prop_cypress_tree.glb"
    ),
    TIERED_FOUNTAIN(
        id = "tiered_fountain",
        label = "Tiered Stone Fountain",
        description = "Carved travertine basin brimming with clear oasis water",
        glbAssetName = "models/prop_tiered_fountain.glb"
    ),
    BRASS_LANTERN(
        id = "brass_lantern",
        label = "Warm Brass Lantern",
        description = "Hand-pierced brass lantern casting warm amber stillness",
        glbAssetName = "models/prop_brass_lantern.glb"
    ),
    FLOWER_BED(
        id = "flower_bed",
        label = "Blooming Garden Bed",
        description = "Fragrant white and rose oasis blossoms along the water channel",
        glbAssetName = "models/prop_flower_bed.glb"
    );

    companion object {
        fun fromId(id: String): SanctuaryItemType =
            entries.firstOrNull { it.id == id } ?: DATE_PALM
    }
}

data class UserSettings(
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val beadPosition: BeadPosition = BeadPosition.BOTTOM_RIGHT,
    val beadHorizontalBias: Float = 0.86f, // 0.0 = left .. 0.5 = center .. 1.0 = right
    val beadVerticalOffset: Float = 0.38f, // 0.0 = lower .. 1.0 = higher up screen (0.38 = comfortable elevated default!)
    val beadMaterial: BeadMaterial = BeadMaterial.DARK_JADE_BRASS,
    val tapToAdvanceEnabled: Boolean = true,
    val travelerSilhouette: TravelerSilhouette = TravelerSilhouette.MALE_CLOAKED,
    val robePalette: RobePalette = RobePalette.INDIGO_TWILIGHT,
    val preferredEnvironment: RunEnvironmentChoice = RunEnvironmentChoice.AUTO_JOURNEY,
    val weatherMood: RunWeatherMood = RunWeatherMood.DYNAMIC_DAWN,
    val uiAndCardScale: Float = 1.08f, // 0.85f .. 1.45f live font & 3D hovering card scale
    val medallionScript: MedallionScript = MedallionScript.ARABIC_AND_TRANSLITERATION,
    val showEnglishMeaning: Boolean = true,
    val recitationPace: RecitationPace = RecitationPace.NATURAL,
    val endlessChosenDhikr: DhikrPhrase = DhikrPhrase.SUBHANALLAH,
    val sanctuaryAtmosphere: SanctuaryAtmosphere = SanctuaryAtmosphere.GOLDEN_DAWN,
    val sfxVolume: Float = 0.85f,
    val ambienceVolume: Float = 0.55f,
    val hapticsEnabled: Boolean = true,
    val hasCompletedOnboarding: Boolean = false,
    val hasCompletedGuidedTour: Boolean = false,
    val firstLaunchEpochMillis: Long = 0L,
    val lastSupportPromptEpochMillis: Long = 0L
)

data class HadithReminder(
    val textEnglish: String,
    val attribution: String,
    val relatedMode: RunMode? = null,
    val relatedPhrase: DhikrPhrase? = null,
    val title: String = "",
    val virtueHighlight: String = ""
)

data class ActiveRunSnapshot(
    val mode: RunMode,
    val currentDhikr: DhikrPhrase,
    val stageCount: Int,
    val stageTarget: Int?, // e.g., 33 in Tasbih Fatimah stage 1, 100 in 100x runs, null in Endless
    val totalCount: Int,
    val totalTarget: Int?, // e.g., 100 in Tasbih Fatimah, 33 in Plant Garden 33, null in Endless
    val stageIndex: Int,   // 0, 1, 2 for Tasbih Fatimah; 0 otherwise
    val totalStages: Int,  // 3 for Tasbih Fatimah; 1 otherwise
    val worldProgress: Float, // 0.0f..1.0f across 4 zones (cycles smoothly in Endless mode)
    val currentZone: WorldZone,
    val mistFactor: Float, // Special night mist clearing factor (1.0 -> 0.0) for 100x Istighfar
    val sproutedCount: Int, // Garden sprouts earned so far during Plant a Garden runs
    val isCompleted: Boolean,
    val isPaused: Boolean,
    val elapsedSeconds: Int
)

data class RunCompletionSummary(
    val mode: RunMode,
    val totalAdhkar: Int,
    val durationSeconds: Int,
    val phraseBreakdown: Map<DhikrPhrase, Int>,
    val newlyPlantedItem: SanctuaryItemType?,
    val hadithReminder: HadithReminder
)

data class PlantedSanctuaryItem(
    val id: Long,
    val itemType: SanctuaryItemType,
    val slotIndex: Int,
    val plantedEpochMillis: Long,
    val sourceRunMode: RunMode
)

data class DailyProgressSummary(
    val currentStreakDays: Int,
    val longestStreakDays: Int,
    val todayAdhkarCount: Int,
    val todayCompletedRuns: Int,
    val lifetimeTotalAdhkar: Int,
    val lifetimeByPhrase: Map<DhikrPhrase, Int>,
    val activeEpochDaysLast30: Set<Long>, // LocalDate.toEpochDay() values with >=1 completed run or >=33 adhkar
    val plantedItemsCount: Int,
    val totalEarnedOasisSeeds: Int = 5
)

enum class AppDestination {
    HOME_HUB,
    ACTIVE_RUN,
    COMPLETION_REFLECTION,
    PERSONAL_SANCTUARY,
    PROGRESS_STREAKS,
    SETTINGS
}
