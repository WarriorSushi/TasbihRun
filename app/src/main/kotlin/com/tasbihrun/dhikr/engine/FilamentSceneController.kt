package com.tasbihrun.dhikr.engine

import android.content.Context
import android.opengl.Matrix
import android.util.Log
import android.view.Choreographer
import android.view.Surface
import android.view.SurfaceView
import com.google.android.filament.Camera
import com.google.android.filament.ColorGrading
import com.google.android.filament.Colors
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.Renderer
import com.google.android.filament.Scene
import com.google.android.filament.SwapChain
import com.google.android.filament.View
import com.google.android.filament.Viewport
import com.google.android.filament.android.DisplayHelper
import com.google.android.filament.android.UiHelper
import com.google.android.filament.gltfio.AssetLoader
import com.google.android.filament.gltfio.FilamentAsset
import com.google.android.filament.gltfio.FilamentInstance
import com.google.android.filament.gltfio.ResourceLoader
import com.google.android.filament.gltfio.UbershaderProvider
import com.google.android.filament.utils.Utils
import com.tasbihrun.dhikr.domain.DhikrPhrase
import com.tasbihrun.dhikr.domain.MedallionScript
import com.tasbihrun.dhikr.domain.PlantedSanctuaryItem
import com.tasbihrun.dhikr.domain.RobePalette
import com.tasbihrun.dhikr.domain.RunEnvironmentChoice
import com.tasbihrun.dhikr.domain.RunWeatherMood
import com.tasbihrun.dhikr.domain.SanctuaryAtmosphere
import com.tasbihrun.dhikr.domain.SanctuaryItemType
import com.tasbihrun.dhikr.domain.TravelerSilhouette
import com.tasbihrun.dhikr.domain.WorldZone
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class FilamentSceneMode {
    COURTYARD_PREVIEW,
    ONBOARDING_STAGE,
    ACTIVE_RUN,
    PERSONAL_SANCTUARY
}

/**
 * Core Google Filament PBR 3D Engine driving:
 * 1. Drifting Zone 1 Twilight Courtyard with live Wayfarer & rippling water pools on Home Hub
 * 2. World-Anchored 3D Golden Globes + Thin Vertical Connectors + Crisp Hovering Arabic/English Cards:
 *    - Globes never teleport or pop in front of the runner; they sit anchored along the 3D promenade
 *      every 13.5m so the runner physically runs/sprints toward each globe!
 *    - Thumb speed on the tasbih bead directly drives runner speed (gentle slide = calm jog; fast flick = athletic sprint!).
 * 3. Interactive 360-degree Personal Oasis viewer with rippling Chahar-Bagh water channels & atmosphere switcher
 */
class FilamentSceneController(
    private val context: Context,
    private val onMedallionCollectedCallback: () -> Unit = {},
    private val onNoorOrbCollectedCallback: () -> Unit = {}
) : Choreographer.FrameCallback {

    companion object {
        private const val TAG = "FilamentSceneCtrl"
        private const val BAY_LENGTH = 12.0f
        private const val VISIBLE_BAYS_AHEAD = 11
        private const val POOL_PER_ZONE = 13

        // World-anchored golden globe spacing along -Z (no teleporting!)
        private const val FIRST_GLOBE_Z = -6.8f
        private const val GLOBE_SPACING_Z = 13.5f
        private const val VISIBLE_WORLD_GLOBES = 3

        // 12 Curated Chahar-Bagh Oasis Courtyard Garden Plots (symmetrical around the 4 water channels!)
        val OASIS_12_PLOTS = arrayOf(
            floatArrayOf(-4.2f, -4.4f), // 0: Inner NW
            floatArrayOf( 4.2f, -4.4f), // 1: Inner NE
            floatArrayOf(-7.6f, -4.4f), // 2: Outer NW
            floatArrayOf( 7.6f, -4.4f), // 3: Outer NE
            floatArrayOf(-4.2f,  4.2f), // 4: Inner SW
            floatArrayOf( 4.2f,  4.2f), // 5: Inner SE
            floatArrayOf(-7.6f,  4.2f), // 6: Outer SW
            floatArrayOf( 7.6f,  4.2f), // 7: Outer SE
            floatArrayOf(-3.2f, -8.8f), // 8: North Terrace Left
            floatArrayOf( 3.2f, -8.8f), // 9: North Terrace Right
            floatArrayOf(-8.8f,  0.0f), // 10: West Promenade
            floatArrayOf( 8.8f,  0.0f)  // 11: East Promenade
        )

        init {
            Utils.init()
        }
    }

    private val choreographer = Choreographer.getInstance()
    private val uiHelper = UiHelper(UiHelper.ContextErrorPolicy.DONT_CHECK)
    private lateinit var displayHelper: DisplayHelper

    private val engine: Engine = Engine.create()
    private val renderer: Renderer = engine.createRenderer()
    private val scene: Scene = engine.createScene()
    private val view: View = engine.createView()
    private val cameraEntity: Int = EntityManager.get().create()
    private val camera: Camera = engine.createCamera(cameraEntity)
    private var swapChain: SwapChain? = null

    private val materialProvider = UbershaderProvider(engine)
    private val assetLoader = AssetLoader(engine, materialProvider, EntityManager.get())
    private val resourceLoader = ResourceLoader(engine, true)

    private val skyAndLighting = ProceduralSkyAndLighting(engine, scene)
    private val livingSky = LivingSkyWeatherEngine(engine, scene)
    private val medallionRenderer = MedallionBillboardRenderer(engine)
    private val waterAndMotes = AnimatedWaterAndMotes(engine, scene)
    private var viewportAspect = 9.0 / 20.0

    private data class AssetPool(
        val primaryAsset: FilamentAsset,
        val instances: List<FilamentInstance>,
        val inScene: BooleanArray = BooleanArray(instances.size) { false }
    )

    private val zoneBayPools = arrayOfNulls<AssetPool>(4)
    private var zone1PortalPool: AssetPool? = null
    private var zone3ArchPool: AssetPool? = null
    private var zone4DomeAsset: FilamentAsset? = null
    private var domeInScene = false

    private var sanctuaryBaseAsset: FilamentAsset? = null
    private var sanctuaryBaseInScene = false
    private val sanctuaryPropPools = mutableMapOf<SanctuaryItemType, AssetPool>()

    private val travelerWrapperEntity: Int = EntityManager.get().create()
    private var maleTravelerAsset: FilamentAsset? = null
    private var femaleTravelerAsset: FilamentAsset? = null
    private var maleInScene = false
    private var femaleInScene = false

    // Pool of 3D Golden Spheres/Globes (`dhikr_medallion.glb`) + 3 World-Anchored Hovering Word Card Assemblies!
    private var globeMeshPool: AssetPool? = null
    private val worldGlobeVisuals = Array<MedallionBillboardRenderer.MedallionVisualEntity?>(VISIBLE_WORLD_GLOBES) { null }
    private var burstMedallionVisual: MedallionBillboardRenderer.MedallionVisualEntity? = null
    private var shockwaveVisual: MedallionBillboardRenderer.ShockwaveVisualEntity? = null

    // Per-bay water tracking buffers filled during layoutTrackBays
    private val waterBayCentersZ = FloatArray(AnimatedWaterAndMotes.MAX_WATER_BAYS)
    private val waterBayIsOasis = BooleanArray(AnimatedWaterAndMotes.MAX_WATER_BAYS)
    private var waterBayCount = 0
    private var smoothedCamX = 0f

    private var sceneMode: FilamentSceneMode = FilamentSceneMode.COURTYARD_PREVIEW
    private var isRunningLoop = false
    private var lastFrameNanos = 0L
    private var smoothedDt = 1f / 60f
    private var elapsedTimeSec = 0f

    // Smooth cross-fading skeletal animation state
    private var curAnimIdx = -1
    private var curAnimTime = 0f
    private var prevAnimIdx = -1
    private var prevAnimTime = 0f
    private var animBlendTimer = 1f
    private val animBlendDuration = 0.18f
    private var landingAnimTimer = 0f

    // Physical World-Anchored Runner Movement & Bead-Velocity Momentum!
    private var runnerX = 0f
    private var runnerZ = 0f
    private var runnerY = 0f
    private var runnerBankDeg = 0f
    private var currentSpeed = 0f
    private var desiredRunSpeed = 9.8f
    private var activeDragBoostSpeed = 0f
    private var dragBoostDecayTimer = 0f

    private var manualLaneIndex = 0 // -1 left, 0 center, +1 right
    private var laneOverrideTimer = 0f
    private var smoothedFov = 48.0
    private var landingCamDip = 0f

    // World-anchored globe sequence:
    // nextUncollectedGlobeIdx = index of the nearest golden globe ahead that hasn't been hit yet.
    // committedTargetGlobeIdx = highest globe index unlocked by user's bead swipes!
    private var nextUncollectedGlobeIdx = 0
    private var committedTargetGlobeIdx = -1
    private var inApproachLeap = false

    private var burstTimer = -1f
    private var burstX = 0f
    private var burstY = 1.35f
    private var burstZ = 0f
    private val burstDuration = 0.48f

    private var flowIntensity = 0.25f
    private var timeSinceLastSwipeSec = 0f
    private var collectFlash = 0f

    // Driven from ViewModel / Compose state
    private var worldProgress = 0f
    private var totalTargetCount: Int? = 100
    private var mistFactor = 0f
    private var sproutedGardenCount = 0
    private var isRunPaused = false

    private var currentDhikr = DhikrPhrase.SUBHANALLAH
    private var currentScript = MedallionScript.ARABIC_AND_TRANSLITERATION
    private var showEnglishMeaning = false
    private var currentSilhouette = TravelerSilhouette.MALE_CLOAKED
    private var currentPalette = RobePalette.INDIGO_TWILIGHT
    private var preferredEnvironment = RunEnvironmentChoice.AUTO_JOURNEY
    private var weatherMood = RunWeatherMood.DYNAMIC_DAWN
    private var hoveringCardScale = 1.08f
    private var isDarkCardTheme = false
    private var onboardingStep = 0
    private var onboardingAutoJumpTimer = 0f
    private var appliedPalette: RobePalette? = null
    private var appliedSilhouette: TravelerSilhouette? = null

    private var plantedItems: List<PlantedSanctuaryItem> = emptyList()
    private var sanctuaryAtmosphere: SanctuaryAtmosphere = SanctuaryAtmosphere.GOLDEN_DAWN
    private var orbitYawRad = 0.24f
    private var targetOrbitYawRad: Float? = null
    private var orbitPitchRad = 0.42f
    private var orbitDistance = 15.6f
    private var growingOasisSlot = -1
    private var oasisGrowTimer = 99f
    private val oasisGrowDuration = 1.40f

    private val tmpMat = FloatArray(16)
    private val tmpMat2 = FloatArray(16)
    private val rotMat = FloatArray(16)
    private val scaleMat = FloatArray(16)

    init {
        configureViewAndRenderer()
        loadAllAssets()
        setupMedallionEntities()
    }

    private fun configureViewAndRenderer() {
        view.scene = scene
        view.camera = camera

        val colorGrading = ColorGrading.Builder()
            .toneMapping(ColorGrading.ToneMapping.ACES)
            .contrast(1.05f)
            .vibrance(1.06f)
            .build(engine)
        view.colorGrading = colorGrading

        view.bloomOptions = view.bloomOptions.apply {
            enabled = false
        }
        view.antiAliasing = View.AntiAliasing.FXAA
        view.isPostProcessingEnabled = true
        camera.setExposure(16.0f, 1.0f / 125.0f, 100.0f)

        renderer.clearOptions = renderer.clearOptions.apply {
            clear = true
            clearColor = floatArrayOf(0.08f, 0.11f, 0.24f, 1.0f)
        }
    }

    fun attachToSurfaceView(surfaceView: SurfaceView) {
        displayHelper = DisplayHelper(surfaceView.context)
        uiHelper.renderCallback = object : UiHelper.RendererCallback {
            override fun onNativeWindowChanged(surface: Surface) {
                swapChain?.let { engine.destroySwapChain(it) }
                swapChain = engine.createSwapChain(surface, uiHelper.swapChainFlags)
                displayHelper.attach(renderer, surfaceView.display)
            }

            override fun onDetachedFromSurface() {
                displayHelper.detach()
                swapChain?.let {
                    engine.destroySwapChain(it)
                    engine.flushAndWait()
                    swapChain = null
                }
            }

            override fun onResized(width: Int, height: Int) {
                if (width <= 0 || height <= 0) return
                view.viewport = Viewport(0, 0, width, height)
                viewportAspect = width.toDouble() / height.toDouble()
                camera.setProjection(50.0, viewportAspect, 0.15, 190.0, Camera.Fov.VERTICAL)
            }
        }
        uiHelper.attachTo(surfaceView)
    }

    private fun loadAssetBuffer(assetPath: String): ByteBuffer? {
        return try {
            context.assets.open(assetPath).use { input ->
                val bytes = input.readBytes()
                ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder()).apply {
                    put(bytes)
                    rewind()
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Asset not yet available: $assetPath (${e.message})")
            null
        }
    }

    private fun enableShadowsOnEntities(entities: IntArray) {
        val rm = engine.renderableManager
        for (e in entities) {
            val ri = rm.getInstance(e)
            if (ri != 0) {
                rm.setCastShadows(ri, true)
                rm.setReceiveShadows(ri, true)
            }
        }
    }

    private fun patchLanternMaterials(instances: List<FilamentInstance>) {
        val baseLin = Colors.toLinear(Colors.RgbType.SRGB, 1.0f, 0.66f, 0.20f)
        val emissiveLin = Colors.toLinear(Colors.RgbType.SRGB, 1.0f, 0.56f, 0.14f)
        for (inst in instances) {
            for (mi in inst.materialInstances) {
                val n = mi.name.lowercase()
                if (n.contains("lanternglow") || n.contains("lantern_glow")) {
                    runCatching { mi.setParameter("baseColorFactor", baseLin[0], baseLin[1], baseLin[2], 1.0f) }
                    runCatching { mi.setParameter("emissiveFactor", emissiveLin[0] * 1.15f, emissiveLin[1] * 1.15f, emissiveLin[2] * 1.15f) }
                    runCatching { mi.setParameter("emissiveStrength", 1.25f) }
                    runCatching { mi.setParameter("roughnessFactor", 0.35f) }
                }
            }
        }
    }

    private fun loadInstancedPool(assetPath: String, count: Int): AssetPool? {
        val buf = loadAssetBuffer(assetPath) ?: return null
        val instancesArr = arrayOfNulls<FilamentInstance>(count)
        val asset = assetLoader.createInstancedAsset(buf, instancesArr) ?: return null
        resourceLoader.loadResources(asset)
        asset.releaseSourceData()
        val list = instancesArr.filterNotNull()
        list.forEach { enableShadowsOnEntities(it.entities) }
        patchLanternMaterials(list)
        return AssetPool(asset, list)
    }

    private fun loadSingleAsset(assetPath: String): FilamentAsset? {
        val buf = loadAssetBuffer(assetPath) ?: return null
        val asset = assetLoader.createAsset(buf) ?: return null
        resourceLoader.loadResources(asset)
        asset.releaseSourceData()
        enableShadowsOnEntities(asset.entities)
        return asset
    }

    private fun loadAllAssets() {
        zoneBayPools[0] = loadInstancedPool("models/zone1_courtyard_bay.glb", POOL_PER_ZONE)
        zoneBayPools[1] = loadInstancedPool("models/zone2_cloister_bay.glb", POOL_PER_ZONE)
        zoneBayPools[2] = loadInstancedPool("models/zone3_desert_bridge_bay.glb", POOL_PER_ZONE)
        zoneBayPools[3] = loadInstancedPool("models/zone4_oasis_bay.glb", POOL_PER_ZONE)

        zone1PortalPool = loadInstancedPool("models/zone1_portal_arch.glb", 4)
        zone3ArchPool = loadInstancedPool("models/zone3_monumental_arch.glb", 5)
        zone4DomeAsset = loadSingleAsset("models/zone4_domed_pavilion.glb")

        sanctuaryBaseAsset = loadSingleAsset("models/sanctuary_oasis_courtyard.glb")
        for (type in SanctuaryItemType.entries) {
            loadInstancedPool(type.glbAssetName, 12)?.let { pool ->
                sanctuaryPropPools[type] = pool
            }
        }

        engine.transformManager.create(travelerWrapperEntity)
        val wrapperTi = engine.transformManager.getInstance(travelerWrapperEntity)
        maleTravelerAsset = loadSingleAsset(TravelerSilhouette.MALE_CLOAKED.glbAssetName)?.also { asset ->
            val rootTi = engine.transformManager.getInstance(asset.root)
            if (rootTi != 0 && wrapperTi != 0) engine.transformManager.setParent(rootTi, wrapperTi)
            for (e in asset.entities) {
                val ri = engine.renderableManager.getInstance(e)
                if (ri != 0) engine.renderableManager.setCulling(ri, false)
            }
        }
        femaleTravelerAsset = loadSingleAsset(TravelerSilhouette.FEMALE_MODEST_ABAYA.glbAssetName)?.also { asset ->
            val rootTi = engine.transformManager.getInstance(asset.root)
            if (rootTi != 0 && wrapperTi != 0) engine.transformManager.setParent(rootTi, wrapperTi)
            for (e in asset.entities) {
                val ri = engine.renderableManager.getInstance(e)
                if (ri != 0) engine.renderableManager.setCulling(ri, false)
            }
        }

        // Instanced pool of 3D Polished 24k Golden Globes along the promenade!
        globeMeshPool = loadInstancedPool("models/dhikr_medallion.glb", VISIBLE_WORLD_GLOBES)?.also { pool ->
            patchGoldenGlobeMaterials(pool.instances)
        }
    }

    private fun patchGoldenGlobeMaterials(instances: List<FilamentInstance>) {
        val goldBaseLin = Colors.toLinear(Colors.RgbType.SRGB, 1.0f, 0.80f, 0.24f)
        val goldEmissiveLin = Colors.toLinear(Colors.RgbType.SRGB, 0.98f, 0.72f, 0.16f)
        for (inst in instances) {
            for (mi in inst.materialInstances) {
                runCatching { mi.setParameter("baseColorFactor", goldBaseLin[0], goldBaseLin[1], goldBaseLin[2], 1.0f) }
                runCatching { mi.setParameter("metallicFactor", 0.56f) }
                runCatching { mi.setParameter("roughnessFactor", 0.16f) }
                runCatching { mi.setParameter("emissiveFactor", goldEmissiveLin[0] * 0.42f, goldEmissiveLin[1] * 0.42f, goldEmissiveLin[2] * 0.42f) }
                runCatching { mi.setParameter("emissiveStrength", 1.15f) }
            }
        }
    }

    private fun setupMedallionEntities() {
        for (i in 0 until VISIBLE_WORLD_GLOBES) {
            worldGlobeVisuals[i] = medallionRenderer.createMedallionVisual(
                currentDhikr,
                currentScript,
                showEnglishMeaning
            )
        }
        burstMedallionVisual = medallionRenderer.createMedallionVisual(
            currentDhikr,
            currentScript,
            showEnglishMeaning
        )
        shockwaveVisual = medallionRenderer.createShockwaveVisual()
    }

    // --- Fixed World-Space Globe Coordinates (Never Teleports!) ---

    private fun globeWorldZ(seqIdx: Int): Float =
        FIRST_GLOBE_Z - seqIdx * GLOBE_SPACING_Z

    private fun globeWorldX(seqIdx: Int): Float = when (seqIdx % 6) {
        0 -> 0.0f
        1 -> 0.94f
        2 -> -0.94f
        3 -> 0.0f
        4 -> -0.88f
        else -> 0.88f
    }

    private fun globeWorldY(seqIdx: Int): Float =
        if (seqIdx > 0 && seqIdx % 4 == 2) 2.02f else 1.74f

    // --- Public State & Interaction Hooks ---

    fun setSceneMode(mode: FilamentSceneMode) {
        if (sceneMode == mode) return
        sceneMode = mode
        if (mode == FilamentSceneMode.ACTIVE_RUN || mode == FilamentSceneMode.ONBOARDING_STAGE) {
            resetRunnerTrack()
        }
    }

    fun setOnboardingStageStep(step: Int) {
        if (onboardingStep != step) {
            onboardingStep = step
            if (step == 3) {
                resetRunnerTrack()
                onboardingAutoJumpTimer = 0.9f
            }
        }
    }

    /**
     * Smoothly swings the 3D Oasis camera to frame [slotIndex] and triggers a live 3D sapling-to-full-grown
     * elastic sprout animation with a golden bloom burst at its roots!
     */
    fun triggerOasisSlotGrowAnimation(slotIndex: Int) {
        val cleanSlot = slotIndex.coerceIn(0, OASIS_12_PLOTS.lastIndex)
        growingOasisSlot = cleanSlot
        oasisGrowTimer = 0f
        val coords = OASIS_12_PLOTS[cleanSlot]
        waterAndMotes.triggerCollectBurst(coords[0], 0.35f, coords[1])
        // Swing camera gently so the newly planted plot is clearly visible in the upper 3D viewport!
        val desiredYaw = atan2(coords[0] * 0.45f, 14.0f)
        targetOrbitYawRad = desiredYaw
    }

    fun resetRunnerTrack() {
        runnerX = 0f
        runnerZ = 0f
        runnerY = 0f
        runnerBankDeg = 0f
        currentSpeed = 1.6f
        desiredRunSpeed = 9.8f
        activeDragBoostSpeed = 0f
        dragBoostDecayTimer = 0f
        manualLaneIndex = 0
        laneOverrideTimer = 0f
        smoothedFov = 51.0
        smoothedCamX = 0f
        landingCamDip = 0f
        nextUncollectedGlobeIdx = 0
        committedTargetGlobeIdx = -1
        inApproachLeap = false
        burstTimer = -1f
        flowIntensity = 0.25f
        timeSinceLastSwipeSec = 0f
        collectFlash = 0f
    }

    fun shiftLane(delta: Int) {
        if (sceneMode != FilamentSceneMode.ACTIVE_RUN && sceneMode != FilamentSceneMode.ONBOARDING_STAGE) return
        manualLaneIndex = (manualLaneIndex + delta).coerceIn(-1, 1)
        laneOverrideTimer = 2.6f
    }

    fun updateRunState(
        progress: Float,
        totalTarget: Int?,
        dhikr: DhikrPhrase,
        mist: Float,
        sproutedCount: Int,
        paused: Boolean
    ) {
        worldProgress = progress.coerceIn(0f, 1f)
        totalTargetCount = totalTarget
        mistFactor = mist.coerceIn(0f, 1f)
        sproutedGardenCount = sproutedCount
        isRunPaused = paused

        if (dhikr != currentDhikr) {
            currentDhikr = dhikr
            refreshMedallionTextures()
        }
    }

    fun updateAppearanceAndScript(
        silhouette: TravelerSilhouette,
        palette: RobePalette,
        script: MedallionScript,
        showMeaning: Boolean,
        environment: RunEnvironmentChoice = preferredEnvironment,
        weather: RunWeatherMood = weatherMood,
        cardScale: Float = hoveringCardScale,
        isDarkCard: Boolean = isDarkCardTheme
    ) {
        val texChanged = (script != currentScript || showMeaning != showEnglishMeaning || isDarkCard != isDarkCardTheme)
        val scaleChanged = abs(cardScale - hoveringCardScale) > 0.005f
        currentSilhouette = silhouette
        currentPalette = palette
        currentScript = script
        showEnglishMeaning = showMeaning
        preferredEnvironment = environment
        weatherMood = weather
        hoveringCardScale = cardScale.coerceIn(0.85f, 1.45f)
        isDarkCardTheme = isDarkCard

        if (texChanged) {
            refreshMedallionTextures()
        }
        if (scaleChanged || texChanged) {
            applyHoveringCardScaleToAll()
        }
    }

    fun updateSanctuaryItems(items: List<PlantedSanctuaryItem>) {
        plantedItems = items
    }

    fun updateSanctuaryAtmosphere(atmosphere: SanctuaryAtmosphere) {
        sanctuaryAtmosphere = atmosphere
    }

    /**
     * Live feedback while the player's thumb is actively sliding the bead upward:
     * pushing the bead fast immediately accelerates the runner forward toward the upcoming golden globe!
     */
    fun onBeadDragMotion(dragFraction: Float, velocityNorm: Float) {
        if (sceneMode != FilamentSceneMode.ACTIVE_RUN && sceneMode != FilamentSceneMode.ONBOARDING_STAGE) return
        activeDragBoostSpeed = (2.8f + velocityNorm.coerceIn(0f, 1f) * 8.5f) * dragFraction.coerceIn(0.15f, 1f)
        dragBoostDecayTimer = 0.22f
    }

    /**
     * Triggered when the user flicks/slides/taps the tasbih bead upward!
     */
    fun triggerBeadLeap(flickSpeedFactor: Float = 0.55f) {
        if (sceneMode != FilamentSceneMode.ACTIVE_RUN && sceneMode != FilamentSceneMode.ONBOARDING_STAGE) return
        onboardingAutoJumpTimer = 3.2f
        val speedNorm = flickSpeedFactor.coerceIn(0.08f, 1.0f)

        // Rapid back-to-back flicks build exhilarating sprint momentum!
        val rapidChainBonus = if (timeSinceLastSwipeSec < 0.65f) 0.25f else 0f
        val effectiveFactor = (speedNorm + rapidChainBonus).coerceIn(0.10f, 1.0f)

        committedTargetGlobeIdx += 1
        val queueBacklog = (committedTargetGlobeIdx - nextUncollectedGlobeIdx + 1).coerceAtLeast(1)

        // Map thumb speed directly to physical running speed (m/s):
        // Slow slide: ~8.0 m/s | Natural swipe: ~11.8 m/s | Fast flick / chained sprint: 16.5..21.5 m/s!
        val targetSpeed = 7.6f + effectiveFactor * 9.8f + (queueBacklog - 1).coerceAtMost(3) * 2.2f
        desiredRunSpeed = if (committedTargetGlobeIdx > nextUncollectedGlobeIdx) {
            max(desiredRunSpeed, targetSpeed)
        } else {
            targetSpeed
        }
        // Immediate responsive launch kick so fast bead movement feels instant!
        currentSpeed = max(currentSpeed, desiredRunSpeed * (0.68f + 0.24f * effectiveFactor))

        timeSinceLastSwipeSec = 0f
        flowIntensity = (flowIntensity * 0.5f + 0.35f + effectiveFactor * 0.45f).coerceIn(0.20f, 1.0f)
    }

    fun onSanctuaryOrbitDrag(dxPx: Float, dyPx: Float) {
        if (sceneMode != FilamentSceneMode.PERSONAL_SANCTUARY) return
        targetOrbitYawRad = null
        orbitYawRad -= dxPx * 0.0055f
        orbitPitchRad = (orbitPitchRad + dyPx * 0.0042f).coerceIn(0.16f, 0.92f)
    }

    fun onSanctuaryZoom(scaleFactor: Float) {
        if (sceneMode != FilamentSceneMode.PERSONAL_SANCTUARY) return
        if (scaleFactor > 0.01f) {
            orbitDistance = (orbitDistance / scaleFactor).coerceIn(6.5f, 23.0f)
        }
    }

    private fun refreshMedallionTextures() {
        for (vis in worldGlobeVisuals) {
            vis?.let {
                medallionRenderer.updateMedallionText(it, currentDhikr, currentScript, showEnglishMeaning, isDarkCardTheme)
                medallionRenderer.applyHoveringCardScale(it, hoveringCardScale)
            }
        }
        burstMedallionVisual?.let {
            medallionRenderer.updateMedallionText(it, currentDhikr, currentScript, showEnglishMeaning, isDarkCardTheme)
            medallionRenderer.applyHoveringCardScale(it, hoveringCardScale)
        }
    }

    private fun applyHoveringCardScaleToAll() {
        for (vis in worldGlobeVisuals) {
            vis?.let { medallionRenderer.applyHoveringCardScale(it, hoveringCardScale) }
        }
        burstMedallionVisual?.let { medallionRenderer.applyHoveringCardScale(it, hoveringCardScale) }
    }

    fun resume() {
        if (!isRunningLoop) {
            isRunningLoop = true
            lastFrameNanos = 0L
            choreographer.postFrameCallback(this)
        }
    }

    fun pause() {
        if (isRunningLoop) {
            isRunningLoop = false
            choreographer.removeFrameCallback(this)
        }
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!isRunningLoop) return
        choreographer.postFrameCallback(this)

        val rawDt = if (lastFrameNanos == 0L) {
            1f / 60f
        } else {
            ((frameTimeNanos - lastFrameNanos) / 1_000_000_000.0f).coerceIn(0.004f, 0.045f)
        }
        lastFrameNanos = frameTimeNanos
        smoothedDt = smoothedDt * 0.72f + rawDt * 0.28f
        val dt = smoothedDt

        if (!(sceneMode == FilamentSceneMode.ACTIVE_RUN && isRunPaused)) {
            elapsedTimeSec += dt
            stepSimulation(dt)
        } else {
            stepSimulation(0f)
        }

        resourceLoader.asyncUpdateLoad()

        val sc = swapChain
        if (uiHelper.isReadyToRender && sc != null) {
            if (renderer.beginFrame(sc, frameTimeNanos)) {
                renderer.render(view)
                renderer.endFrame()
            }
        }
    }

    private fun stepSimulation(dt: Float) {
        when (sceneMode) {
            FilamentSceneMode.COURTYARD_PREVIEW -> stepCourtyardPreview(dt)
            FilamentSceneMode.ONBOARDING_STAGE -> stepOnboardingStage(dt)
            FilamentSceneMode.ACTIVE_RUN -> stepActiveRun(dt)
            FilamentSceneMode.PERSONAL_SANCTUARY -> stepPersonalSanctuary(dt)
        }
    }

    private fun resolveEffectiveSkyProgress(baseProgress: Float): Float =
        (weatherMood.fixedSkyProgress ?: baseProgress).coerceIn(0f, 1f)

    private fun resolveWeatherMist(baseMist: Float): Float {
        val weatherExtra = when (weatherMood) {
            RunWeatherMood.GENTLE_RAIN -> 0.24f
            RunWeatherMood.CRISP_WINTER -> 0.18f
            else -> 0f
        }
        return max(baseMist, weatherExtra).coerceIn(0f, 1f)
    }

    private fun stepCourtyardPreview(dt: Float) {
        hideSanctuaryOnlyEntities()
        hideMedallionsOnly()

        val previewZone = preferredEnvironment.fixedZone ?: WorldZone.ZONE_1_TWILIGHT_COURTYARD
        val defaultSky = when (previewZone) {
            WorldZone.ZONE_1_TWILIGHT_COURTYARD -> 0.08f
            WorldZone.ZONE_3_DESERT_BRIDGE -> 0.36f
            WorldZone.ZONE_2_GARDEN_CLOISTER -> 0.62f
            WorldZone.ZONE_4_DAWN_OASIS -> 0.90f
        }
        val skyProg = weatherMood.fixedSkyProgress ?: defaultSky

        runnerZ -= 1.85f * dt
        skyAndLighting.applyAtmosphere(
            worldProgress = skyProg,
            mistFactor = resolveWeatherMist(0f),
            view = view,
            runnerZ = runnerZ
        )
        livingSky.update(
            timeSec = elapsedTimeSec,
            runnerZ = runnerZ,
            worldProgress = skyProg,
            isSanctuary = false,
            weatherMood = weatherMood
        )
        layoutTrackBays(baseProgress = skyProg, fixedZoneOnly = previewZone)
        waterAndMotes.updateBayWaterAndEffects(
            timeSec = elapsedTimeSec,
            dt = dt,
            runnerZ = runnerZ,
            worldProgress = skyProg,
            waterBayCentersZ = waterBayCentersZ,
            waterBayIsOasis = waterBayIsOasis,
            waterBayCount = waterBayCount,
            showDovesInSky = true
        )
        waterAndMotes.updateLanternHalos(
            timeSec = elapsedTimeSec,
            runnerZ = runnerZ,
            worldProgress = skyProg,
            showHalos = (previewZone == WorldZone.ZONE_1_TWILIGHT_COURTYARD)
        )

        val gentleWeaveX = sin(elapsedTimeSec * 0.42f) * 0.16f
        updateTravelerInScene(
            dt = dt,
            posX = gentleWeaveX,
            posY = 0f,
            posZ = runnerZ - 2.2f,
            yawDeg = cos(elapsedTimeSec * 0.42f) * 2.5f,
            rollDeg = 0f,
            isMoving = true,
            inLeap = false
        )

        val swayX = sin(elapsedTimeSec * 0.30f) * 0.24f
        camera.lookAt(
            swayX.toDouble(), 1.95, (runnerZ + 5.2f).toDouble(),
            (gentleWeaveX * 0.4f).toDouble(), -1.35, (runnerZ - 4.0f).toDouble(),
            0.0, 1.0, 0.0
        )
    }

    /**
     * Live 3D Onboarding Stage: renders real 3D environments, real 3D weather animations,
     * live 3D hovering card resizing, and real 3D mocap running & high-jumping into golden globes
     * cleanly framed in the upper half of the screen above the bottom onboarding sheet!
     */
    private fun stepOnboardingStage(dt: Float) {
        if (onboardingStep == 3) {
            // Step 3: Real 3D Mocap Running & High-Jump Tutorial!
            onboardingAutoJumpTimer -= dt
            if (onboardingAutoJumpTimer <= 0f && committedTargetGlobeIdx < nextUncollectedGlobeIdx) {
                triggerBeadLeap(0.75f)
                onboardingAutoJumpTimer = 2.6f
            }
            stepActiveRunInternal(dt, lookYOverride = 0.65f, camYOverride = 3.65f)
            return
        }

        hideSanctuaryOnlyEntities()

        val previewZone = preferredEnvironment.fixedZone ?: WorldZone.ZONE_1_TWILIGHT_COURTYARD
        val defaultSky = when (previewZone) {
            WorldZone.ZONE_1_TWILIGHT_COURTYARD -> 0.08f
            WorldZone.ZONE_3_DESERT_BRIDGE -> 0.36f
            WorldZone.ZONE_2_GARDEN_CLOISTER -> 0.62f
            WorldZone.ZONE_4_DAWN_OASIS -> 0.90f
        }
        val skyProg = weatherMood.fixedSkyProgress ?: defaultSky

        runnerZ -= 1.65f * dt
        skyAndLighting.applyAtmosphere(
            worldProgress = skyProg,
            mistFactor = resolveWeatherMist(0f),
            view = view,
            runnerZ = runnerZ
        )
        livingSky.update(
            timeSec = elapsedTimeSec,
            runnerZ = runnerZ,
            worldProgress = skyProg,
            isSanctuary = false,
            weatherMood = weatherMood
        )
        layoutTrackBays(baseProgress = skyProg, fixedZoneOnly = previewZone)
        waterAndMotes.updateBayWaterAndEffects(
            timeSec = elapsedTimeSec,
            dt = dt,
            runnerZ = runnerZ,
            worldProgress = skyProg,
            waterBayCentersZ = waterBayCentersZ,
            waterBayIsOasis = waterBayIsOasis,
            waterBayCount = waterBayCount,
            showDovesInSky = true
        )
        waterAndMotes.updateLanternHalos(
            timeSec = elapsedTimeSec,
            runnerZ = runnerZ,
            worldProgress = skyProg,
            showHalos = (previewZone == WorldZone.ZONE_1_TWILIGHT_COURTYARD)
        )

        updateTravelerInScene(
            dt = dt,
            posX = 0f,
            posY = 0f,
            posZ = runnerZ - 1.6f,
            yawDeg = 0f,
            rollDeg = 0f,
            isMoving = true,
            inLeap = false
        )

        if (onboardingStep == 2) {
            // Step 2: Show a real 3D Golden Globe + Thin Golden Stem + Live-Scaling Hovering Word Card!
            val gz = runnerZ - 7.0f
            val gy = 1.68f + sin(elapsedTimeSec * 2.0f) * 0.04f
            globeMeshPool?.let { gPool ->
                if (gPool.instances.isNotEmpty()) {
                    if (!gPool.inScene[0]) {
                        scene.addEntities(gPool.instances[0].entities)
                        gPool.inScene[0] = true
                    }
                    setEntityTransform(gPool.instances[0].root, 0f, gy, gz, (elapsedTimeSec * 40f) % 360f, 1f)
                    for (k in 1 until gPool.instances.size) {
                        if (gPool.inScene[k]) {
                            scene.removeEntities(gPool.instances[k].entities)
                            gPool.inScene[k] = false
                        }
                    }
                }
            }
            worldGlobeVisuals[0]?.let { vis ->
                ensureVisualInScene(vis, true)
                medallionRenderer.applyHoveringCardScale(vis, hoveringCardScale)
                setEntityTransform(vis.rootEntity, 0f, gy, gz, 0f, 1.0f)
                vis.frontMatInstance.setParameter("opacity", 1.0f)
                vis.stemMatInstance.setParameter("opacity", 1.0f)
                vis.haloMatInstance.setParameter("intensity", 0.85f)
            }
            for (k in 1 until VISIBLE_WORLD_GLOBES) {
                worldGlobeVisuals[k]?.let { ensureVisualInScene(it, false) }
            }
            camera.setProjection(51.0, viewportAspect, 0.15, 220.0, Camera.Fov.VERTICAL)
            camera.lookAt(
                0.0, 3.55, (runnerZ + 6.4f).toDouble(),
                0.0, 0.35, (runnerZ - 10.0f).toDouble(),
                0.0, 1.0, 0.0
            )
        } else {
            hideMedallionsOnly()
            camera.setProjection(50.0, viewportAspect, 0.15, 220.0, Camera.Fov.VERTICAL)
            camera.lookAt(
                0.0, 2.25, (runnerZ + 4.8f).toDouble(),
                0.0, -0.65, (runnerZ - 5.0f).toDouble(),
                0.0, 1.0, 0.0
            )
        }
    }

    private fun stepActiveRun(dt: Float) {
        stepActiveRunInternal(dt, lookYOverride = null, camYOverride = null)
    }

    private fun stepActiveRunInternal(dt: Float, lookYOverride: Float?, camYOverride: Float?) {
        hideSanctuaryBaseOnly()

        collectFlash = max(0f, collectFlash - dt * 2.4f)
        timeSinceLastSwipeSec += dt
        if (timeSinceLastSwipeSec > 2.5f) {
            flowIntensity = max(0.18f, flowIntensity - dt * 0.18f)
        }
        if (dragBoostDecayTimer > 0f) {
            dragBoostDecayTimer = max(0f, dragBoostDecayTimer - dt)
        } else {
            activeDragBoostSpeed = 0f
        }

        val targetIdx = nextUncollectedGlobeIdx
        val targetGlobeX = globeWorldX(targetIdx)
        val targetGlobeY = globeWorldY(targetIdx)
        val targetGlobeZ = globeWorldZ(targetIdx)
        val hasCommittedBead = committedTargetGlobeIdx >= targetIdx

        // 1. Physical World-Anchored Running Toward the Next Golden Globe!
        val distToTargetGlobe = runnerZ - targetGlobeZ // > 0 when runner is in front (+Z) of targetGlobeZ
        if (hasCommittedBead) {
            // Accelerate smoothly & responsively toward the player's bead-driven desiredRunSpeed!
            currentSpeed += (desiredRunSpeed - currentSpeed) * min(1f, dt * 8.5f)
            runnerZ -= currentSpeed * dt

            // Runner stays grounded running down the runway until entering the final 4.6m leap window to hit the higher globe!
            val updatedDist = runnerZ - targetGlobeZ
            val leapWindow = 4.6f
            if (updatedDist in -0.5f..leapWindow) {
                inApproachLeap = true
                val leapT = (1f - (updatedDist / leapWindow)).coerceIn(0f, 1f)
                val peakLift = (targetGlobeY - 0.96f).coerceAtLeast(0.76f)
                runnerY = sin(leapT * PI.toFloat()) * peakLift
            } else {
                inApproachLeap = false
                runnerY = max(0f, runnerY - dt * 4.8f)
            }

            // Carve smoothly into the golden globe's lane as we run/sprint up to it!
            val approachBlend = (1f - (updatedDist / GLOBE_SPACING_Z).coerceIn(0f, 1f))
            val steerRate = 4.5f + approachBlend * 7.5f
            val prevX = runnerX
            runnerX += (targetGlobeX - runnerX) * min(1f, dt * steerRate)
            val lateralVel = if (dt > 0.0001f) (runnerX - prevX) / dt else 0f
            runnerBankDeg += ((-lateralVel * 5.2f).coerceIn(-12f, 12f) - runnerBankDeg) * min(1f, dt * 10f)

            // Strike the 3D Golden Globe when the runner physically reaches it!
            if (updatedDist <= 0.30f) {
                burstTimer = 0f
                burstX = targetGlobeX
                burstY = targetGlobeY
                burstZ = targetGlobeZ
                collectFlash = 1.0f
                waterAndMotes.triggerCollectBurst(burstX, burstY, burstZ)

                nextUncollectedGlobeIdx += 1
                inApproachLeap = false
                landingAnimTimer = 0.22f
                landingCamDip = 0.09f
                onMedallionCollectedCallback()
            }
        } else {
            // No bead swipe queued yet: coast naturally down the promenade toward the upcoming golden globe,
            // smoothly easing to a calm waiting poise 4.2m in front of it so you NEVER miss a globe while resting!
            inApproachLeap = false
            runnerY = max(0f, runnerY - dt * 5.2f)
            landingAnimTimer = max(0f, landingAnimTimer - dt)
            laneOverrideTimer = max(0f, laneOverrideTimer - dt)

            val waitStopZ = targetGlobeZ + (if (activeDragBoostSpeed > 0.15f) 2.4f else 5.2f)
            val remainingCoastDist = (runnerZ - waitStopZ).coerceAtLeast(0f)
            val naturalCoastSpeed = when {
                remainingCoastDist > 5.5f -> 5.8f
                remainingCoastDist > 0.12f -> (remainingCoastDist * 1.05f).coerceIn(0.40f, 5.8f)
                else -> 0f
            }
            val targetCoast = max(naturalCoastSpeed, activeDragBoostSpeed * (remainingCoastDist / 1.8f).coerceIn(0f, 1f))
            currentSpeed += (targetCoast - currentSpeed) * min(1f, dt * 3.8f)
            runnerZ = max(waitStopZ, runnerZ - currentSpeed * dt)

            val desiredCruiseX = if (laneOverrideTimer > 0f) {
                manualLaneIndex * 0.95f
            } else {
                targetGlobeX * 0.55f
            }
            val prevX = runnerX
            runnerX += (desiredCruiseX - runnerX) * min(1f, dt * if (laneOverrideTimer > 0f) 7.5f else 2.4f)
            val lateralVel = if (dt > 0.0001f) (runnerX - prevX) / dt else 0f
            runnerBankDeg += ((-lateralVel * 5.0f).coerceIn(-11f, 11f) - runnerBankDeg) * min(1f, dt * 9f)
        }

        // 2. Dynamic Atmosphere, Chosen Environment & Animated Weather
        val currentFocusIdx = nextUncollectedGlobeIdx
        val focusGlobeX = globeWorldX(currentFocusIdx)
        val focusGlobeZ = globeWorldZ(currentFocusIdx)
        val fixedZone = preferredEnvironment.fixedZone
        val zoneDefaultProg = when (fixedZone) {
            WorldZone.ZONE_1_TWILIGHT_COURTYARD -> 0.08f
            WorldZone.ZONE_3_DESERT_BRIDGE -> 0.36f
            WorldZone.ZONE_2_GARDEN_CLOISTER -> 0.62f
            WorldZone.ZONE_4_DAWN_OASIS -> 0.90f
            null -> worldProgress
        }
        val effectiveSkyProg = resolveEffectiveSkyProgress(zoneDefaultProg)
        val effectiveMist = resolveWeatherMist(mistFactor)

        skyAndLighting.applyAtmosphere(
            worldProgress = effectiveSkyProg,
            mistFactor = effectiveMist,
            view = view,
            runnerZ = runnerZ,
            medallionX = focusGlobeX,
            medallionZ = focusGlobeZ,
            collectFlash = collectFlash
        )
        livingSky.update(
            timeSec = elapsedTimeSec,
            runnerZ = runnerZ,
            worldProgress = effectiveSkyProg,
            isSanctuary = false,
            weatherMood = weatherMood
        )

        // 3. Multi-Biome Track Architecture + Per-Bay Calm Liquid-Glass Water (vanishes cleanly in Desert & Meadow!)
        val activeZone = fixedZone ?: WorldZone.forProgress(worldProgress)
        layoutTrackBays(baseProgress = worldProgress, fixedZoneOnly = fixedZone)
        waterAndMotes.updateBayWaterAndEffects(
            timeSec = elapsedTimeSec,
            dt = dt,
            runnerZ = runnerZ,
            worldProgress = effectiveSkyProg,
            waterBayCentersZ = waterBayCentersZ,
            waterBayIsOasis = waterBayIsOasis,
            waterBayCount = waterBayCount,
            showDovesInSky = true
        )
        waterAndMotes.updateLanternHalos(
            timeSec = elapsedTimeSec,
            runnerZ = runnerZ,
            worldProgress = effectiveSkyProg,
            showHalos = (activeZone == WorldZone.ZONE_1_TWILIGHT_COURTYARD)
        )
        if (fixedZone == WorldZone.ZONE_3_DESERT_BRIDGE) {
            hideAllSanctuaryProps()
        } else {
            layoutGardenSproutsInRun()
        }

        // 4. Faceless Modest Wayfarer with speed-proportional Walk / Jog / Sprint mocap cadence!
        updateTravelerInScene(
            dt = dt,
            posX = runnerX,
            posY = runnerY,
            posZ = runnerZ,
            yawDeg = runnerBankDeg * 0.75f,
            rollDeg = runnerBankDeg * 0.55f,
            isMoving = currentSpeed > 0.25f,
            inLeap = inApproachLeap
        )

        // 5. Render the 3 Elevated World-Anchored Golden Globes + Long Thin Lines + High Hovering Word Cards
        updateWorldGlobesAndCards(dt)

        // 6. 100% Level, Rock-Steady Steadicam (ZERO pitch/yaw/dip/FOV tilting of the runway on any jump!)
        smoothedCamX += (runnerX * 0.14f - smoothedCamX) * min(1f, dt * 4.0f)
        camera.setProjection(51.0, viewportAspect, 0.15, 220.0, Camera.Fov.VERTICAL)

        val camY = camYOverride ?: 3.74f
        val camZ = runnerZ + 9.8f
        val lookY = lookYOverride ?: 2.22f
        val lookZ = runnerZ - 14.0f
        camera.lookAt(
            smoothedCamX.toDouble(), camY.toDouble(), camZ.toDouble(),
            smoothedCamX.toDouble(), lookY.toDouble(), lookZ.toDouble(),
            0.0, 1.0, 0.0
        )
    }

    private fun stepPersonalSanctuary(dt: Float) {
        hideAllTrackBays()
        hideMedallionsOnly()

        val atmProgress = sanctuaryAtmosphere.worldProgress
        skyAndLighting.applyAtmosphere(
            worldProgress = atmProgress,
            mistFactor = 0.0f,
            view = view,
            runnerZ = 0f
        )
        livingSky.update(
            timeSec = elapsedTimeSec,
            runnerZ = 0f,
            worldProgress = atmProgress,
            isSanctuary = true
        )

        val base = sanctuaryBaseAsset
        if (base != null) {
            if (!sanctuaryBaseInScene) {
                scene.addEntities(base.entities)
                sanctuaryBaseInScene = true
            }
            setEntityTransform(base.root, 0f, 0f, 0f, 0f, 1f)
        } else {
            layoutTrackBays(baseProgress = 0.95f, fixedZoneOnly = WorldZone.ZONE_4_DAWN_OASIS)
        }

        zone4DomeAsset?.let { dome ->
            if (!domeInScene) {
                scene.addEntities(dome.entities)
                domeInScene = true
            }
            setEntityTransform(dome.root, 0f, 0f, -12.6f, 0f, 1.0f)
        }

        updateTravelerInScene(
            dt = dt,
            posX = 0f,
            posY = 0.04f,
            posZ = 1.4f,
            yawDeg = 0f,
            rollDeg = 0f,
            isMoving = false,
            inLeap = false
        )

        layoutSanctuaryPlantedItems(dt)
        waterAndMotes.updateSanctuaryWater(elapsedTimeSec, dt, atmProgress)
        waterAndMotes.updateLanternHalos(elapsedTimeSec, 0f, atmProgress, showHalos = false)

        targetOrbitYawRad?.let { targetYaw ->
            val diff = targetYaw - orbitYawRad
            orbitYawRad += diff * min(1f, dt * 5.0f)
            if (abs(diff) < 0.01f) targetOrbitYawRad = null
        }

        val autoDriftYaw = orbitYawRad + sin(elapsedTimeSec * 0.18f) * 0.03f
        val horizDist = orbitDistance * cos(orbitPitchRad)
        val camX = sin(autoDriftYaw) * horizDist
        val camZ = cos(autoDriftYaw) * horizDist
        val camY = 1.6f + sin(orbitPitchRad) * orbitDistance

        camera.lookAt(
            camX.toDouble(), camY.toDouble(), camZ.toDouble(),
            0.0, 1.05, -2.2,
            0.0, 1.0, 0.0
        )
    }

    // --- Track Pooling & Placement ---

    private fun layoutTrackBays(baseProgress: Float, fixedZoneOnly: WorldZone?) {
        val usedCounts = IntArray(4)
        var portalUsed = 0
        val desertArchUsed = 0
        var showHorizonDome = false
        var horizonDomeZ = -60f
        waterBayCount = 0

        val currentBayIdx = floor(runnerZ / BAY_LENGTH).toInt()
        val progressPerBay = 1f / ((totalTargetCount ?: 70).coerceAtLeast(52) * 0.68f)

        for (offset in -1..VISIBLE_BAYS_AHEAD) {
            val bayIdx = currentBayIdx - offset
            val bayCenterZ = bayIdx * BAY_LENGTH

            val zone = if (fixedZoneOnly != null) {
                fixedZoneOnly
            } else {
                val bayProgress = (baseProgress + max(0, offset) * progressPerBay).coerceIn(0f, 1f)
                WorldZone.forProgress(bayProgress)
            }

            val poolIdx = if (zoneBayPools[zone.index] != null) zone.index else 0
            val pool = zoneBayPools[poolIdx]
            if (pool != null && usedCounts[poolIdx] < pool.instances.size) {
                val slot = usedCounts[poolIdx]++
                val inst = pool.instances[slot]
                if (!pool.inScene[slot]) {
                    scene.addEntities(inst.entities)
                    pool.inScene[slot] = true
                }
                setEntityTransform(inst.root, 0f, 0f, bayCenterZ, 0f, 1f)
            }

            // Record per-bay water tiles strictly for Courtyard & Dawn Oasis bays (never in Open Desert or Olive Meadow!)
            if ((zone == WorldZone.ZONE_1_TWILIGHT_COURTYARD || zone == WorldZone.ZONE_4_DAWN_OASIS) &&
                waterBayCount < AnimatedWaterAndMotes.MAX_WATER_BAYS
            ) {
                waterBayCentersZ[waterBayCount] = bayCenterZ
                waterBayIsOasis[waterBayCount] = (zone == WorldZone.ZONE_4_DAWN_OASIS)
                waterBayCount++
            }

            if (zone == WorldZone.ZONE_1_TWILIGHT_COURTYARD && abs(bayIdx) % 3 == 2) {
                val pPool = zone1PortalPool
                if (pPool != null && portalUsed < pPool.instances.size) {
                    val slot = portalUsed++
                    val inst = pPool.instances[slot]
                    if (!pPool.inScene[slot]) {
                        scene.addEntities(inst.entities)
                        pPool.inScene[slot] = true
                    }
                    setEntityTransform(inst.root, 0f, 0f, bayCenterZ - BAY_LENGTH * 0.5f, 0f, 1f)
                }
            } else if (zone == WorldZone.ZONE_4_DAWN_OASIS && offset == VISIBLE_BAYS_AHEAD - 1) {
                showHorizonDome = true
                horizonDomeZ = bayCenterZ
            }
        }

        for (z in 0 until 4) {
            val pool = zoneBayPools[z] ?: continue
            for (i in usedCounts[z] until pool.instances.size) {
                if (pool.inScene[i]) {
                    scene.removeEntities(pool.instances[i].entities)
                    pool.inScene[i] = false
                }
            }
        }
        zone1PortalPool?.let { pPool ->
            for (i in portalUsed until pPool.instances.size) {
                if (pPool.inScene[i]) {
                    scene.removeEntities(pPool.instances[i].entities)
                    pPool.inScene[i] = false
                }
            }
        }
        zone3ArchPool?.let { aPool ->
            for (i in desertArchUsed until aPool.instances.size) {
                if (aPool.inScene[i]) {
                    scene.removeEntities(aPool.instances[i].entities)
                    aPool.inScene[i] = false
                }
            }
        }

        zone4DomeAsset?.let { dome ->
            if (showHorizonDome) {
                if (!domeInScene) {
                    scene.addEntities(dome.entities)
                    domeInScene = true
                }
                setEntityTransform(dome.root, 0f, 0f, horizonDomeZ, 0f, 1f)
            } else if (domeInScene) {
                scene.removeEntities(dome.entities)
                domeInScene = false
            }
        }
    }

    private fun layoutGardenSproutsInRun() {
        if (sproutedGardenCount <= 0 || WorldZone.forProgress(worldProgress) == WorldZone.ZONE_3_DESERT_BRIDGE) {
            hideAllSanctuaryProps()
            return
        }
        val usedByType = mutableMapOf<SanctuaryItemType, Int>()
        val currentBayIdx = floor(runnerZ / BAY_LENGTH).toInt()
        val types = SanctuaryItemType.entries
        val visibleSprouts = min(sproutedGardenCount, 10)

        for (i in 0 until visibleSprouts) {
            val type = types[i % types.size]
            val pool = sanctuaryPropPools[type] ?: continue
            val slot = usedByType.getOrDefault(type, 0)
            if (slot >= pool.instances.size) continue
            usedByType[type] = slot + 1

            val inst = pool.instances[slot]
            if (!pool.inScene[slot]) {
                scene.addEntities(inst.entities)
                pool.inScene[slot] = true
            }
            val side = if (i % 2 == 0) -5.35f else 5.35f
            val zPos = (currentBayIdx - (i / 2) - 1) * (BAY_LENGTH * 0.65f)
            setEntityTransform(inst.root, side, 0f, zPos, if (side < 0) 25f else -25f, 1.0f)
        }

        for ((type, pool) in sanctuaryPropPools) {
            val used = usedByType.getOrDefault(type, 0)
            for (i in used until pool.instances.size) {
                if (pool.inScene[i]) {
                    scene.removeEntities(pool.instances[i].entities)
                    pool.inScene[i] = false
                }
            }
        }
    }

    private fun layoutSanctuaryPlantedItems(dt: Float) {
        if (oasisGrowTimer < oasisGrowDuration) {
            oasisGrowTimer += dt
        } else {
            growingOasisSlot = -1
        }

        val usedByType = mutableMapOf<SanctuaryItemType, Int>()
        val itemsBySlot = LinkedHashMap<Int, SanctuaryItemType>()
        for (item in plantedItems) {
            val slot = ((item.slotIndex % OASIS_12_PLOTS.size) + OASIS_12_PLOTS.size) % OASIS_12_PLOTS.size
            itemsBySlot[slot] = item.itemType
        }

        val swayDeg = sin(elapsedTimeSec * 1.1f) * 1.6f
        for ((slotIdx, type) in itemsBySlot) {
            val pool = sanctuaryPropPools[type] ?: continue
            val used = usedByType.getOrDefault(type, 0)
            if (used >= pool.instances.size) continue
            usedByType[type] = used + 1

            val inst = pool.instances[used]
            if (!pool.inScene[used]) {
                scene.addEntities(inst.entities)
                pool.inScene[used] = true
            }
            val coords = OASIS_12_PLOTS[slotIdx]
            val rotY = (slotIdx * 47f) + swayDeg

            // Smooth sapling-to-full-tree 3D sprout animation when newly planted!
            val growScale = if (slotIdx == growingOasisSlot && oasisGrowTimer < oasisGrowDuration) {
                val t = (oasisGrowTimer / oasisGrowDuration).coerceIn(0f, 1f)
                val springCurve = 1f - (1f - t) * (1f - t) * cos(t * PI.toFloat() * 1.45f)
                (0.05f + 0.95f * springCurve).coerceIn(0.05f, 1.14f)
            } else {
                1.0f
            }
            setEntityTransform(inst.root, coords[0], 0f, coords[1], rotY, growScale)
        }

        for ((type, pool) in sanctuaryPropPools) {
            val used = usedByType.getOrDefault(type, 0)
            for (i in used until pool.instances.size) {
                if (pool.inScene[i]) {
                    scene.removeEntities(pool.instances[i].entities)
                    pool.inScene[i] = false
                }
            }
        }
    }

    // --- Faceless Traveler & Speed-Proportional Locomotion ---

    private fun updateTravelerInScene(
        dt: Float,
        posX: Float,
        posY: Float,
        posZ: Float,
        yawDeg: Float,
        rollDeg: Float = 0f,
        isMoving: Boolean,
        inLeap: Boolean
    ) {
        val useFemale = currentSilhouette == TravelerSilhouette.FEMALE_MODEST_ABAYA
        val activeAsset = if (useFemale) (femaleTravelerAsset ?: maleTravelerAsset) else (maleTravelerAsset ?: femaleTravelerAsset)

        if (activeAsset === maleTravelerAsset) {
            if (femaleInScene) {
                femaleTravelerAsset?.let { scene.removeEntities(it.entities) }
                femaleInScene = false
                curAnimIdx = -1
            }
            if (maleTravelerAsset != null && !maleInScene) {
                scene.addEntities(maleTravelerAsset!!.entities)
                maleInScene = true
                curAnimIdx = -1
            }
        } else if (activeAsset === femaleTravelerAsset) {
            if (maleInScene) {
                maleTravelerAsset?.let { scene.removeEntities(it.entities) }
                maleInScene = false
                curAnimIdx = -1
            }
            if (femaleTravelerAsset != null && !femaleInScene) {
                scene.addEntities(femaleTravelerAsset!!.entities)
                femaleInScene = true
                curAnimIdx = -1
            }
        }

        if (activeAsset == null) return

        if (appliedPalette != currentPalette || appliedSilhouette != currentSilhouette) {
            applyRobePaletteToAsset(activeAsset, currentPalette)
            appliedPalette = currentPalette
            appliedSilhouette = currentSilhouette
        }

        val animator = activeAsset.instance.animator
        if (animator.animationCount > 0) {
            fun findClip(vararg keywords: String): Int {
                for (kw in keywords) {
                    for (i in 0 until animator.animationCount) {
                        if (animator.getAnimationName(i).lowercase().contains(kw)) return i
                    }
                }
                return 0
            }

            // Seamlessly switch between Idle -> Jog -> Full Sprint as bead speed drives runner velocity!
            val targetIdx = when {
                !isMoving -> findClip("idle")
                inLeap -> findClip("sprint", "jog", "run")
                landingAnimTimer > 0.02f && currentSpeed < 8.5f -> findClip("jumpland", "jog", "run")
                currentSpeed > 9.6f -> findClip("sprint", "jog", "run")
                else -> findClip("jog", "run", "walk")
            }

            if (curAnimIdx < 0) {
                curAnimIdx = targetIdx
                curAnimTime = 0f
                animBlendTimer = animBlendDuration
            } else if (targetIdx != curAnimIdx) {
                prevAnimIdx = curAnimIdx
                prevAnimTime = curAnimTime
                curAnimIdx = targetIdx
                curAnimTime = 0f
                animBlendTimer = 0f
            }

            // Scale stride frequency smoothly with physical running speed so slow bead = calm jog & fast bead = rapid athletic sprint!
            val rate = when {
                !isMoving -> 0.72f
                inLeap -> 1.05f
                currentSpeed > 9.6f -> (0.95f + (currentSpeed - 9.6f) * 0.055f).coerceIn(0.95f, 1.55f)
                else -> (0.72f + currentSpeed * 0.068f).coerceIn(0.68f, 1.32f)
            }
            val curDur = animator.getAnimationDuration(curAnimIdx).coerceAtLeast(0.1f)
            val isLooping = !(landingAnimTimer > 0.02f && currentSpeed < 8.5f && !inLeap)
            curAnimTime = if (isLooping) (curAnimTime + dt * rate) % curDur else min(curDur - 0.01f, curAnimTime + dt * rate)

            animator.applyAnimation(curAnimIdx, curAnimTime)

            if (prevAnimIdx >= 0 && animBlendTimer < animBlendDuration) {
                animBlendTimer += dt
                val prevDur = animator.getAnimationDuration(prevAnimIdx).coerceAtLeast(0.1f)
                prevAnimTime = (prevAnimTime + dt) % prevDur
                val alpha = (1f - (animBlendTimer / animBlendDuration)).coerceIn(0f, 1f)
                if (alpha > 0.01f) {
                    animator.applyCrossFade(prevAnimIdx, prevAnimTime, alpha)
                }
            }
            animator.updateBoneMatrices()
        }

        // Dynamic forward athletic lean increases naturally as the runner sprints faster!
        val speedLean = (currentSpeed * 0.42f).coerceIn(0f, 7.5f)
        val pitchForwardDeg = if (inLeap) -6.5f else if (isMoving) -speedLean else 0f

        Matrix.setIdentityM(tmpMat, 0)
        Matrix.translateM(tmpMat, 0, posX, posY, posZ)
        if (yawDeg != 0f) Matrix.rotateM(tmpMat, 0, yawDeg, 0f, 1f, 0f)
        if (rollDeg != 0f) Matrix.rotateM(tmpMat, 0, rollDeg, 0f, 0f, 1f)
        if (pitchForwardDeg != 0f) Matrix.rotateM(tmpMat, 0, pitchForwardDeg, 1f, 0f, 0f)
        val ti = engine.transformManager.getInstance(travelerWrapperEntity)
        if (ti != 0) engine.transformManager.setTransform(ti, tmpMat)
    }

    private fun applyRobePaletteToAsset(asset: FilamentAsset, palette: RobePalette) {
        val cloakSrgb = when (palette) {
            RobePalette.INDIGO_TWILIGHT -> floatArrayOf(0.14f, 0.26f, 0.50f)
            RobePalette.IVORY_DAWN -> floatArrayOf(0.84f, 0.77f, 0.64f)
            RobePalette.EMERALD_OASIS -> floatArrayOf(0.10f, 0.36f, 0.31f)
            RobePalette.CRIMSON_DUSK -> floatArrayOf(0.46f, 0.14f, 0.23f)
        }
        val tunicSrgb = when (palette) {
            RobePalette.INDIGO_TWILIGHT -> floatArrayOf(0.90f, 0.86f, 0.78f)
            RobePalette.IVORY_DAWN -> floatArrayOf(0.94f, 0.90f, 0.82f)
            RobePalette.EMERALD_OASIS -> floatArrayOf(0.89f, 0.85f, 0.77f)
            RobePalette.CRIMSON_DUSK -> floatArrayOf(0.92f, 0.87f, 0.79f)
        }
        val scarfSrgb = when (palette) {
            RobePalette.INDIGO_TWILIGHT -> floatArrayOf(0.14f, 0.26f, 0.50f)
            RobePalette.IVORY_DAWN -> floatArrayOf(0.84f, 0.77f, 0.64f)
            RobePalette.EMERALD_OASIS -> floatArrayOf(0.10f, 0.36f, 0.31f)
            RobePalette.CRIMSON_DUSK -> floatArrayOf(0.46f, 0.14f, 0.23f)
        }
        val trimSrgb = when (palette) {
            RobePalette.INDIGO_TWILIGHT -> floatArrayOf(0.92f, 0.74f, 0.32f)
            RobePalette.IVORY_DAWN -> floatArrayOf(0.86f, 0.66f, 0.26f)
            RobePalette.EMERALD_OASIS -> floatArrayOf(0.94f, 0.76f, 0.34f)
            RobePalette.CRIMSON_DUSK -> floatArrayOf(0.94f, 0.77f, 0.38f)
        }
        val cloakLin = Colors.toLinear(Colors.RgbType.SRGB, cloakSrgb[0], cloakSrgb[1], cloakSrgb[2])
        val tunicLin = Colors.toLinear(Colors.RgbType.SRGB, tunicSrgb[0], tunicSrgb[1], tunicSrgb[2])
        val scarfLin = Colors.toLinear(Colors.RgbType.SRGB, scarfSrgb[0], scarfSrgb[1], scarfSrgb[2])
        val trimLin = Colors.toLinear(Colors.RgbType.SRGB, trimSrgb[0], trimSrgb[1], trimSrgb[2])

        for (mi in asset.instance.materialInstances) {
            val matName = mi.name.lowercase()
            when {
                matName.contains("cloak") || matName.contains("hood") -> {
                    runCatching { mi.setParameter("baseColorFactor", cloakLin[0], cloakLin[1], cloakLin[2], 1.0f) }
                }
                matName.contains("scarf") -> {
                    runCatching { mi.setParameter("baseColorFactor", scarfLin[0], scarfLin[1], scarfLin[2], 1.0f) }
                }
                matName.contains("tunic") -> {
                    runCatching { mi.setParameter("baseColorFactor", tunicLin[0], tunicLin[1], tunicLin[2], 1.0f) }
                }
                matName.contains("trim") -> {
                    runCatching { mi.setParameter("baseColorFactor", trimLin[0], trimLin[1], trimLin[2], 1.0f) }
                }
            }
        }
    }

    // --- World-Anchored 3D Golden Globes + Thin Connector Lines + Hovering Word Cards ---

    private fun updateWorldGlobesAndCards(dt: Float) {
        val gPool = globeMeshPool
        for (slot in 0 until VISIBLE_WORLD_GLOBES) {
            val seqIdx = nextUncollectedGlobeIdx + slot
            // If finite run target exists, don't place extra globes past totalTargetCount!
            val targetLimit = totalTargetCount
            if (targetLimit != null && seqIdx >= targetLimit) {
                worldGlobeVisuals[slot]?.let { ensureVisualInScene(it, false) }
                if (gPool != null && slot < gPool.instances.size && gPool.inScene[slot]) {
                    scene.removeEntities(gPool.instances[slot].entities)
                    gPool.inScene[slot] = false
                }
                continue
            }

            val gx = globeWorldX(seqIdx)
            val baseGy = globeWorldY(seqIdx)
            val gz = globeWorldZ(seqIdx)
            val hoverY = baseGy + sin(elapsedTimeSec * 2.1f + seqIdx * 1.1f) * 0.045f

            // 1. Place the tiny 3D Polished 24k Golden Globe (`dhikr_medallion.glb`) rotating gently at (gx, hoverY, gz)
            if (gPool != null && slot < gPool.instances.size) {
                val inst = gPool.instances[slot]
                if (!gPool.inScene[slot]) {
                    scene.addEntities(inst.entities)
                    gPool.inScene[slot] = true
                }
                val spinDeg = (elapsedTimeSec * 42f + seqIdx * 55f) % 360f
                setEntityTransform(inst.root, gx, hoverY, gz, spinDeg, 1.0f)
            }

            // 2. Place the Thin Connecting Line + Hovering Solid Arabic/English Card directly above the globe!
            //    Active front globe (slot == 0) shows full crisp card; upcoming globes down the track show
            //    gleaming 3D golden globes & blossom their hovering card open smoothly as the runner approaches!
            val vis = worldGlobeVisuals[slot]
            if (vis != null) {
                ensureVisualInScene(vis, true)
                val distAhead = (runnerZ - gz).coerceAtLeast(0f)
                val cardOpacity = if (slot == 0) {
                    1.0f
                } else {
                    ((16.5f - distAhead) / 4.2f).coerceIn(0f, 1f)
                }
                val cardScale = if (slot == 0) 1.0f else (0.76f + 0.24f * cardOpacity)
                setEntityTransform(vis.rootEntity, gx, hoverY, gz, 0f, cardScale)
                vis.frontMatInstance.setParameter("opacity", cardOpacity)
                vis.stemMatInstance.setParameter("opacity", cardOpacity)
                val haloFade = (1f - ((distAhead - 30f) / 14f).coerceIn(0f, 1f)).coerceIn(0.32f, 1f)
                vis.haloMatInstance.setParameter("intensity", (0.78f + 0.14f * sin(elapsedTimeSec * 2.8f + seqIdx)) * haloFade)
            }
        }

        // 3. Clean Hit Celebration when the runner strikes a Golden Globe:
        //    - Tight expanding golden ripple ring at the globe
        //    - Hovering card & thin stem glide smoothly upward (+0.48m) and dissolve cleanly!
        val burstVis = burstMedallionVisual
        val swVis = shockwaveVisual
        if (burstVis != null) {
            if (burstTimer in 0f..burstDuration) {
                burstTimer += dt
                val bt = (burstTimer / burstDuration).coerceIn(0f, 1f)
                val easeOut = 1f - (1f - bt) * (1f - bt)
                ensureVisualInScene(burstVis, true)
                val alpha = ((1.0f - bt) * (1.0f - bt)).coerceIn(0f, 1f)
                setEntityTransform(burstVis.rootEntity, burstX, burstY + easeOut * 0.48f, burstZ, 0f, 1.0f + easeOut * 0.08f)
                burstVis.frontMatInstance.setParameter("opacity", alpha * 0.85f)
                burstVis.stemMatInstance.setParameter("opacity", alpha * 0.70f)
                burstVis.haloMatInstance.setParameter("intensity", alpha * 1.4f)

                if (swVis != null) {
                    if (!scene.hasEntity(swVis.entity)) scene.addEntity(swVis.entity)
                    val ringScale = 0.45f + easeOut * 1.55f
                    val ringAlpha = (1.0f - bt).coerceIn(0f, 1f)
                    Matrix.setIdentityM(tmpMat, 0)
                    Matrix.translateM(tmpMat, 0, burstX, burstY, burstZ + 0.05f)
                    Matrix.scaleM(tmpMat, 0, ringScale, ringScale, 1f)
                    engine.transformManager.setTransform(engine.transformManager.getInstance(swVis.entity), tmpMat)
                    swVis.matInstance.setParameter("intensity", 1.85f * ringAlpha * ringAlpha)
                }
            } else {
                burstTimer = -1f
                ensureVisualInScene(burstVis, false)
                if (swVis != null && scene.hasEntity(swVis.entity)) {
                    scene.removeEntity(swVis.entity)
                }
            }
        }
    }

    private fun ensureVisualInScene(vis: MedallionBillboardRenderer.MedallionVisualEntity, visible: Boolean) {
        if (visible) {
            if (!scene.hasEntity(vis.frontFaceEntity)) {
                scene.addEntity(vis.frontFaceEntity)
                scene.addEntity(vis.stemEntity)
                scene.addEntity(vis.haloEntity)
            }
        } else {
            if (scene.hasEntity(vis.frontFaceEntity)) {
                scene.removeEntity(vis.frontFaceEntity)
                scene.removeEntity(vis.stemEntity)
                scene.removeEntity(vis.haloEntity)
            }
        }
    }

    private fun hideAllTrackBays() {
        for (pool in zoneBayPools) {
            pool ?: continue
            for (i in pool.instances.indices) {
                if (pool.inScene[i]) {
                    scene.removeEntities(pool.instances[i].entities)
                    pool.inScene[i] = false
                }
            }
        }
        zone1PortalPool?.let { p ->
            for (i in p.instances.indices) if (p.inScene[i]) { scene.removeEntities(p.instances[i].entities); p.inScene[i] = false }
        }
        zone3ArchPool?.let { p ->
            for (i in p.instances.indices) if (p.inScene[i]) { scene.removeEntities(p.instances[i].entities); p.inScene[i] = false }
        }
    }

    private fun hideSanctuaryBaseOnly() {
        if (sanctuaryBaseInScene) {
            sanctuaryBaseAsset?.let { scene.removeEntities(it.entities) }
            sanctuaryBaseInScene = false
        }
    }

    private fun hideAllSanctuaryProps() {
        for ((_, pool) in sanctuaryPropPools) {
            for (i in pool.instances.indices) {
                if (pool.inScene[i]) {
                    scene.removeEntities(pool.instances[i].entities)
                    pool.inScene[i] = false
                }
            }
        }
    }

    private fun hideSanctuaryOnlyEntities() {
        hideSanctuaryBaseOnly()
        hideAllSanctuaryProps()
    }

    private fun hideMedallionsOnly() {
        for (vis in worldGlobeVisuals) {
            vis?.let { ensureVisualInScene(it, false) }
        }
        burstMedallionVisual?.let { ensureVisualInScene(it, false) }
        shockwaveVisual?.let { if (scene.hasEntity(it.entity)) scene.removeEntity(it.entity) }
        globeMeshPool?.let { gPool ->
            for (i in gPool.instances.indices) {
                if (gPool.inScene[i]) {
                    scene.removeEntities(gPool.instances[i].entities)
                    gPool.inScene[i] = false
                }
            }
        }
    }

    private fun hideTravelersAndMedallions() {
        hideMedallionsOnly()
        if (maleInScene) {
            maleTravelerAsset?.let { scene.removeEntities(it.entities) }
            maleInScene = false
        }
        if (femaleInScene) {
            femaleTravelerAsset?.let { scene.removeEntities(it.entities) }
            femaleInScene = false
        }
    }

    private fun setEntityTransform(entity: Int, x: Float, y: Float, z: Float, rotYDeg: Float, scale: Float) {
        val ti = engine.transformManager.getInstance(entity)
        if (ti == 0) return
        Matrix.setIdentityM(tmpMat, 0)
        Matrix.translateM(tmpMat, 0, x, y, z)
        if (rotYDeg != 0f) {
            Matrix.setRotateM(rotMat, 0, rotYDeg, 0f, 1f, 0f)
            System.arraycopy(tmpMat, 0, tmpMat2, 0, 16)
            Matrix.multiplyMM(tmpMat, 0, tmpMat2, 0, rotMat, 0)
        }
        if (scale != 1f) {
            Matrix.setIdentityM(scaleMat, 0)
            Matrix.scaleM(scaleMat, 0, scale, scale, scale)
            System.arraycopy(tmpMat, 0, tmpMat2, 0, 16)
            Matrix.multiplyMM(tmpMat, 0, tmpMat2, 0, scaleMat, 0)
        }
        engine.transformManager.setTransform(ti, tmpMat)
    }

    fun destroy() {
        pause()
        uiHelper.detach()

        hideAllTrackBays()
        hideSanctuaryOnlyEntities()
        hideTravelersAndMedallions()
        if (domeInScene) {
            zone4DomeAsset?.let { scene.removeEntities(it.entities) }
            domeInScene = false
        }

        for (vis in worldGlobeVisuals) {
            vis?.let { medallionRenderer.destroyMedallionVisual(it) }
        }
        burstMedallionVisual?.let { medallionRenderer.destroyMedallionVisual(it) }
        shockwaveVisual?.let { medallionRenderer.destroyShockwaveVisual(it) }
        medallionRenderer.destroy()
        waterAndMotes.destroy()
        livingSky.destroy()

        zoneBayPools.filterNotNull().forEach { assetLoader.destroyAsset(it.primaryAsset) }
        zone1PortalPool?.let { assetLoader.destroyAsset(it.primaryAsset) }
        zone3ArchPool?.let { assetLoader.destroyAsset(it.primaryAsset) }
        zone4DomeAsset?.let { assetLoader.destroyAsset(it) }
        sanctuaryBaseAsset?.let { assetLoader.destroyAsset(it) }
        sanctuaryPropPools.values.forEach { assetLoader.destroyAsset(it.primaryAsset) }
        maleTravelerAsset?.let { assetLoader.destroyAsset(it) }
        femaleTravelerAsset?.let { assetLoader.destroyAsset(it) }
        globeMeshPool?.let { assetLoader.destroyAsset(it.primaryAsset) }

        resourceLoader.evictResourceData()
        resourceLoader.destroy()
        assetLoader.destroy()
        materialProvider.destroyMaterials()
        materialProvider.destroy()

        skyAndLighting.destroy()

        view.colorGrading?.let { engine.destroyColorGrading(it) }
        engine.destroyRenderer(renderer)
        engine.destroyView(view)
        engine.destroyScene(scene)
        engine.destroyEntity(travelerWrapperEntity)
        EntityManager.get().destroy(travelerWrapperEntity)
        engine.destroyCameraComponent(cameraEntity)
        EntityManager.get().destroy(cameraEntity)
        swapChain?.let { engine.destroySwapChain(it) }
        swapChain = null
        engine.destroy()
    }
}
