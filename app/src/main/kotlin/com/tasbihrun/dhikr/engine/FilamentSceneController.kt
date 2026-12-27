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
import com.tasbihrun.dhikr.domain.ConstructedOasisTile
import com.tasbihrun.dhikr.domain.DhikrPhrase
import com.tasbihrun.dhikr.domain.MedallionScript
import com.tasbihrun.dhikr.domain.OasisGridCell
import com.tasbihrun.dhikr.domain.OasisGroundType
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
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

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
    private val onNoorOrbCollectedCallback: () -> Unit = {},
    private val onOasisPlayerMovedCallback: (Float, Float) -> Unit = { _, _ -> },
    private val onOasisSandBoundaryCallback: () -> Unit = {}
) : Choreographer.FrameCallback {

    companion object {
        private const val TAG = "FilamentSceneCtrl"
        private const val BAY_LENGTH = 12.0f
        private const val VISIBLE_BAYS_AHEAD = 11
        private const val POOL_PER_ZONE = 13

        // World-anchored golden globe spacing & natural jump geometry along -Z:
        // Start at z = 0 -> Globe 0 at -7.6m (7.6m ahead).
        // 4.8m crisp 3-stride ground run to Takeoff (z_globe + 2.8m) -> symmetric 5.6m parabolic leap ->
        // Apex strike at z_globe -> Touchdown at z_globe - 2.8m -> 1.8m cushioned landing rollout to z_globe - 4.6m,
        // which leaves the runner centered & upright 7.6m in front of Globe 1 (-19.8m) every single time!
        private const val FIRST_GLOBE_Z = -7.6f
        private const val GLOBE_SPACING_Z = 12.2f
        private const val JUMP_HALF_SPAN_Z = 2.8f
        private const val POST_JUMP_REST_OFFSET_Z = 4.6f
        private const val VISIBLE_WORLD_GLOBES = 3

        // 12 Curated Chahar-Bagh Oasis Courtyard Garden Plots (legacy index compatibility)
        val OASIS_12_PLOTS = arrayOf(
            floatArrayOf(-4.6f, -4.6f),
            floatArrayOf( 4.6f, -4.6f),
            floatArrayOf(-8.6f, -4.6f),
            floatArrayOf( 8.6f, -4.6f),
            floatArrayOf(-4.6f,  4.6f),
            floatArrayOf( 4.6f,  4.6f),
            floatArrayOf(-8.6f,  4.6f),
            floatArrayOf( 8.6f,  4.6f),
            floatArrayOf(-4.6f, -8.6f),
            floatArrayOf( 4.6f, -8.6f),
            floatArrayOf(-8.6f, -8.6f),
            floatArrayOf( 8.6f, -8.6f)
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
    private var oasisMarbleTilePool: AssetPool? = null
    private var oasisGrassTilePool: AssetPool? = null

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
    private var smoothedCamZ = 9.5f

    private var sceneMode: FilamentSceneMode = FilamentSceneMode.COURTYARD_PREVIEW
    private var isRunningLoop = false
    private var lastFrameNanos = 0L
    private var smoothedDt = 1f / 60f
    private var elapsedTimeSec = 0f

    // Smooth cross-fading skeletal animation state
    private enum class JumpAnimPhase {
        NONE,
        TAKEOFF,
        AIRBORNE,
        LANDING
    }

    private enum class RunnerLocomotionPhase {
        GROUNDED_APPROACH,
        COMMITTED_RUN_TO_TAKEOFF,
        BALLISTIC_JUMP_ARC,
        POST_LANDING_ROLLOUT
    }

    private var curAnimIdx = -1
    private var curAnimTime = 0f
    private var prevAnimIdx = -1
    private var prevAnimTime = 0f
    private var animBlendTimer = 1f
    private val animBlendDuration = 0.14f
    private var landingAnimTimer = 0f
    private var smoothedPitchDeg = 0f

    // Natural Human Momentum, Ballistic Parabolic Jump & Centered Post-Jump Rollout State
    private var runnerPhase = RunnerLocomotionPhase.GROUNDED_APPROACH
    private var runnerX = 0f
    private var runnerZ = 0f
    private var runnerY = 0f
    private var runnerBankDeg = 0f
    private var currentSpeed = 0f
    private var desiredRunSpeed = 9.6f

    private var manualLaneIndex = 0 // -1 left, 0 center, +1 right
    private var laneOverrideTimer = 0f
    private var smoothedFov = 51.0

    private var nextUncollectedGlobeIdx = 0
    private var committedTargetGlobeIdx = -1
    private var beadGestureActive = false
    private var beadAnchorRunnerZ = 0f
    private var beadPeakFraction = 0f
    private var beadDragGoalZ = 0f

    // Active ballistic jump parameters (locked cleanly at takeoff for a smooth, uninterrupted gravity parabola!)
    private var jumpGlobeIdx = 0
    private var jumpTakeoffZ = -6.1f
    private var jumpGlobeX = 0f
    private var jumpGlobeY = 1.74f
    private var jumpGlobeZ = FIRST_GLOBE_Z
    private var jumpTouchdownZ = -12.3f
    private var jumpAirSpeed = 10.4f
    private var jumpNormalizedU = 0f
    private var jumpCollectedApex = false
    private var rolloutTargetZ = -14.0f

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
    private var constructedGroundTiles: Map<OasisGridCell, OasisGroundType> = emptyMap()
    private var sanctuaryAtmosphere: SanctuaryAtmosphere = SanctuaryAtmosphere.GOLDEN_DAWN
    private var orbitYawRad = 0.28f
    private var targetOrbitYawRad: Float? = null
    private var orbitPitchRad = 0.58f
    private var orbitDistance = 26.5f // Zoomed-out panoramic Oasis vista by default!
    private var growingOasisCell: OasisGridCell? = null
    private var oasisGrowTimer = 99f
    private val oasisGrowDuration = 1.25f

    // Walkable Oasis Player Character & Virtual Joystick State
    private var oasisPlayerX = 0f
    private var oasisPlayerZ = 3.8f
    private var oasisPlayerYawDeg = 0f
    private var oasisJoystickX = 0f
    private var oasisJoystickY = 0f
    private var oasisCamFocusX = 0f
    private var oasisCamFocusZ = 0f
    private var oasisBuildFocusOverrideX: Float? = null
    private var oasisBuildFocusOverrideZ: Float? = null
    private var oasisBuildFocusTimer = 0f
    private var sandBoundaryCooldownSec = 0f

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
        oasisMarbleTilePool = loadInstancedPool(OasisGroundType.MARBLE_FLOOR.glbAssetName, 72)
        oasisGrassTilePool = loadInstancedPool(OasisGroundType.GARDEN_GRASS.glbAssetName, 72)
        for (type in SanctuaryItemType.entries) {
            loadInstancedPool(type.glbAssetName, 24)?.let { pool ->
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
        // Rich, mirror-polished 24k burnished gold with crisp specular contrast between sunlit & shaded sides!
        val goldBaseLin = Colors.toLinear(Colors.RgbType.SRGB, 1.0f, 0.75f, 0.16f)
        val goldEmissiveLin = Colors.toLinear(Colors.RgbType.SRGB, 0.96f, 0.66f, 0.12f)
        for (inst in instances) {
            for (mi in inst.materialInstances) {
                runCatching { mi.setParameter("baseColorFactor", goldBaseLin[0], goldBaseLin[1], goldBaseLin[2], 1.0f) }
                runCatching { mi.setParameter("metallicFactor", 0.88f) }
                runCatching { mi.setParameter("roughnessFactor", 0.11f) }
                runCatching { mi.setParameter("emissiveFactor", goldEmissiveLin[0] * 0.30f, goldEmissiveLin[1] * 0.30f, goldEmissiveLin[2] * 0.30f) }
                runCatching { mi.setParameter("emissiveStrength", 1.10f) }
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
     * Smoothly pans the zoomed-out 3D Oasis camera to frame [cell] and plays an elastic 3D sprout/rise animation
     * for newly constructed Marble/Grass tiles or newly planted Trees/Fountains/Flowers!
     */
    fun triggerOasisCellGrowAnimation(cell: OasisGridCell) {
        growingOasisCell = cell
        oasisGrowTimer = 0f
        val wx = cell.propWorldX()
        val wz = cell.propWorldZ()
        waterAndMotes.triggerCollectBurst(wx, 0.35f, wz)
        oasisBuildFocusOverrideX = wx
        oasisBuildFocusOverrideZ = wz
        oasisBuildFocusTimer = 1.6f
    }

    fun triggerOasisSlotGrowAnimation(slotIndex: Int) {
        triggerOasisCellGrowAnimation(OasisGridCell.fromSlotIndex(slotIndex))
    }

    fun setOasisJoystick(joyX: Float, joyY: Float) {
        oasisJoystickX = joyX.coerceIn(-1f, 1f)
        oasisJoystickY = joyY.coerceIn(-1f, 1f)
    }

    fun zoomSanctuaryBy(multiplier: Float) {
        if (sceneMode != FilamentSceneMode.PERSONAL_SANCTUARY) return
        orbitDistance = (orbitDistance * multiplier).coerceIn(11.5f, 46.0f)
    }

    fun resetRunnerTrack() {
        runnerPhase = RunnerLocomotionPhase.GROUNDED_APPROACH
        runnerX = 0f
        runnerZ = 0f
        runnerY = 0f
        runnerBankDeg = 0f
        smoothedPitchDeg = 0f
        currentSpeed = 0f
        desiredRunSpeed = 9.6f
        manualLaneIndex = 0
        laneOverrideTimer = 0f
        smoothedFov = 51.0
        smoothedCamX = 0f
        smoothedCamZ = 9.5f
        landingAnimTimer = 0f
        nextUncollectedGlobeIdx = 0
        committedTargetGlobeIdx = -1
        beadGestureActive = false
        beadAnchorRunnerZ = 0f
        beadPeakFraction = 0f
        beadDragGoalZ = 0f
        jumpNormalizedU = 0f
        jumpCollectedApex = false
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

    fun updateConstructedOasisTiles(tiles: List<ConstructedOasisTile>) {
        constructedGroundTiles = tiles.associate { it.cell to it.groundType }
    }

    fun updateSanctuaryAtmosphere(atmosphere: SanctuaryAtmosphere) {
        sanctuaryAtmosphere = atmosphere
    }

    /**
     * Begins a grounded approach gesture when the player's thumb touches the tasbih bead.
     * While sliding the bead before completion, the runner jogs smoothly along the ground toward the takeoff mark!
     */
    fun onBeadDragStart() {
        if (sceneMode != FilamentSceneMode.ACTIVE_RUN && sceneMode != FilamentSceneMode.ONBOARDING_STAGE) return
        beadGestureActive = true
        beadPeakFraction = 0f
        if (runnerPhase == RunnerLocomotionPhase.POST_LANDING_ROLLOUT) {
            runnerPhase = RunnerLocomotionPhase.GROUNDED_APPROACH
        }
        val takeoffZ = globeWorldZ(nextUncollectedGlobeIdx) + JUMP_HALF_SPAN_Z
        beadAnchorRunnerZ = max(runnerZ, takeoffZ)
        beadDragGoalZ = runnerZ
    }

    /**
     * Smoothly advances the grounded runner toward the upcoming takeoff point as the user slides the bead up.
     * Uses human acceleration and capped speed (never raw pixel-delta spikes!) and never moves backward.
     */
    fun onBeadDragMotion(dragFraction: Float, velocityNorm: Float) {
        if (sceneMode != FilamentSceneMode.ACTIVE_RUN && sceneMode != FilamentSceneMode.ONBOARDING_STAGE) return
        if (!beadGestureActive) {
            onBeadDragStart()
        }
        val clamped = dragFraction.coerceIn(0f, 1f)
        if (clamped > beadPeakFraction) {
            val deltaFrac = clamped - beadPeakFraction
            beadPeakFraction = clamped
            val takeoffZ = globeWorldZ(nextUncollectedGlobeIdx) + JUMP_HALF_SPAN_Z
            if (beadAnchorRunnerZ > takeoffZ) {
                val approachFrac = (beadPeakFraction / 0.78f).coerceIn(0f, 1f)
                beadDragGoalZ = beadAnchorRunnerZ - approachFrac * (beadAnchorRunnerZ - takeoffZ)
            }
            // Immediate, natural ground stride response on the very first upward bead movement (zero sluggish lag!)
            if (runnerPhase == RunnerLocomotionPhase.GROUNDED_APPROACH && deltaFrac > 0.004f) {
                val thumbPace = (3.8f + velocityNorm.coerceIn(0f, 1f) * 5.2f).coerceIn(3.8f, 9.0f)
                currentSpeed = max(currentSpeed, thumbPace * 0.75f)
            }
        }
        timeSinceLastSwipeSec = 0f
        flowIntensity = max(flowIntensity, (0.28f + velocityNorm.coerceIn(0f, 1f) * 0.55f).coerceIn(0.22f, 1f))
    }

    fun onBeadCompletingProgress(completingFraction: Float) {
        // Ballistic jump & natural run speed are now smoothly self-driven once committed via triggerBeadLeap!
        if (completingFraction >= 0.99f) {
            beadGestureActive = false
        }
    }

    /**
     * If the user slides the bead partway and releases it back down without completing:
     * the grounded runner smoothly decelerates over 1 natural braking step and stops right where they are!
     */
    fun onBeadDragReleasedIncomplete() {
        beadGestureActive = false
        beadDragGoalZ = runnerZ
    }

    /**
     * Commits the runner to sprint smoothly to takeoff, soar through a true symmetric gravity-parabola jump
     * (hitting the golden globe at the weightless apex!), land cleanly 3.1m past the globe, and either chain
     * seamlessly into the next stride or roll out 2 smooth steps to a centered, poised stance!
     */
    fun triggerBeadLeap(flickSpeedFactor: Float = 0.55f) {
        if (sceneMode != FilamentSceneMode.ACTIVE_RUN && sceneMode != FilamentSceneMode.ONBOARDING_STAGE) return
        onboardingAutoJumpTimer = 2.5f
        beadGestureActive = false

        val speedNorm = flickSpeedFactor.coerceIn(0.10f, 1.0f)
        val rapidChainBonus = if (timeSinceLastSwipeSec < 0.75f) 0.18f else 0f
        val effective = (speedNorm + rapidChainBonus).coerceIn(0.12f, 1.0f)

        committedTargetGlobeIdx = max(committedTargetGlobeIdx + 1, nextUncollectedGlobeIdx)
        val queueBacklog = (committedTargetGlobeIdx - nextUncollectedGlobeIdx + 1).coerceAtLeast(1)

        // Realistic, graceful human athletic running envelope:
        // Gentle slide/tap: ~8.6 m/s | Natural rhythm: ~10.2 m/s | Fast chained sprint: ~11.8..12.6 m/s!
        val targetSpeed = (8.4f + effective * 3.2f + (queueBacklog - 1).coerceAtMost(2) * 0.6f).coerceIn(8.4f, 12.6f)
        desiredRunSpeed = if (runnerPhase == RunnerLocomotionPhase.COMMITTED_RUN_TO_TAKEOFF) {
            max(desiredRunSpeed, targetSpeed)
        } else {
            targetSpeed
        }

        if (runnerPhase == RunnerLocomotionPhase.GROUNDED_APPROACH ||
            runnerPhase == RunnerLocomotionPhase.POST_LANDING_ROLLOUT
        ) {
            runnerPhase = RunnerLocomotionPhase.COMMITTED_RUN_TO_TAKEOFF
            // Crisp, natural athletic push-off without teleporting!
            currentSpeed = max(currentSpeed, 4.8f + effective * 2.4f)
        }

        timeSinceLastSwipeSec = 0f
        flowIntensity = (flowIntensity * 0.5f + 0.35f + effective * 0.45f).coerceIn(0.22f, 1.0f)
    }

    fun onSanctuaryOrbitDrag(dxPx: Float, dyPx: Float) {
        if (sceneMode != FilamentSceneMode.PERSONAL_SANCTUARY) return
        targetOrbitYawRad = null
        orbitYawRad -= dxPx * 0.0055f
        orbitPitchRad = (orbitPitchRad + dyPx * 0.0042f).coerceIn(0.22f, 1.05f)
    }

    fun onSanctuaryZoom(scaleFactor: Float) {
        if (sceneMode != FilamentSceneMode.PERSONAL_SANCTUARY) return
        if (scaleFactor > 0.01f) {
            orbitDistance = (orbitDistance / scaleFactor).coerceIn(11.5f, 46.0f)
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
            isMoving = true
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
     * live 3D hovering card resizing, and real 3D mocap running & parabolic jumping into golden globes
     * cleanly framed in the upper half of the screen above the bottom onboarding sheet!
     */
    private fun stepOnboardingStage(dt: Float) {
        if (onboardingStep == 3) {
            onboardingAutoJumpTimer -= dt
            if (onboardingAutoJumpTimer <= 0f &&
                committedTargetGlobeIdx < nextUncollectedGlobeIdx &&
                runnerPhase == RunnerLocomotionPhase.GROUNDED_APPROACH
            ) {
                triggerBeadLeap(0.62f)
                onboardingAutoJumpTimer = 2.4f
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
            isMoving = true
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
                vis.haloMatInstance.setParameter("intensity", 0.90f)
                vis.rimSheenMatInstance.setParameter("opacity", 1.0f)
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

    private fun beginBallisticJumpForGlobe(globeIdx: Int) {
        runnerPhase = RunnerLocomotionPhase.BALLISTIC_JUMP_ARC
        jumpGlobeIdx = globeIdx
        jumpGlobeX = globeWorldX(globeIdx)
        jumpGlobeY = globeWorldY(globeIdx)
        jumpGlobeZ = globeWorldZ(globeIdx)
        // Guarantee a minimum 2.6m pre-apex span even if the player started close to the globe!
        jumpTakeoffZ = max(runnerZ, jumpGlobeZ + 2.6f)
        runnerZ = min(runnerZ, jumpTakeoffZ)
        jumpTouchdownZ = jumpGlobeZ - JUMP_HALF_SPAN_Z
        jumpAirSpeed = max(currentSpeed, desiredRunSpeed).coerceIn(9.4f, 11.8f)
        currentSpeed = jumpAirSpeed
        jumpNormalizedU = 0f
        jumpCollectedApex = false
    }

    private fun stepActiveRunInternal(dt: Float, lookYOverride: Float?, camYOverride: Float?) {
        hideSanctuaryBaseOnly()

        collectFlash = max(0f, collectFlash - dt * 2.4f)
        timeSinceLastSwipeSec += dt
        if (timeSinceLastSwipeSec > 2.5f) {
            flowIntensity = max(0.18f, flowIntensity - dt * 0.18f)
        }
        landingAnimTimer = max(0f, landingAnimTimer - dt)
        laneOverrideTimer = max(0f, laneOverrideTimer - dt)

        // Check if any committed bead is queued while grounded
        if ((runnerPhase == RunnerLocomotionPhase.GROUNDED_APPROACH ||
                runnerPhase == RunnerLocomotionPhase.POST_LANDING_ROLLOUT) &&
            committedTargetGlobeIdx >= nextUncollectedGlobeIdx
        ) {
            runnerPhase = RunnerLocomotionPhase.COMMITTED_RUN_TO_TAKEOFF
        }

        // 1. 4-Phase Natural Human Locomotion & Ballistic Gravity-Parabola Jump Engine!
        var activeJumpAnim = JumpAnimPhase.NONE
        var targetPitchDeg = 0f

        when (runnerPhase) {
            RunnerLocomotionPhase.GROUNDED_APPROACH -> {
                runnerY = max(0f, runnerY - dt * 7.5f)
                val nextIdx = nextUncollectedGlobeIdx
                val nextTakeoffZ = globeWorldZ(nextIdx) + JUMP_HALF_SPAN_Z

                if (beadGestureActive && beadPeakFraction > 0.01f) {
                    // Smoothly jog along the ground toward the takeoff mark as the user slides the bead up
                    val distToDragGoal = (runnerZ - max(beadDragGoalZ, nextTakeoffZ)).coerceAtLeast(0f)
                    val targetJogSpeed = (distToDragGoal * 6.4f).coerceIn(0f, 9.2f)
                    val maxDeltaV = (if (targetJogSpeed > currentSpeed) 32f else 22f) * dt
                    currentSpeed += (targetJogSpeed - currentSpeed).coerceIn(-maxDeltaV, maxDeltaV)
                    runnerZ = max(nextTakeoffZ, runnerZ - currentSpeed * dt)
                } else {
                    // Smooth natural grounded braking (1-2 footsteps to calm poised Idle; zero backward slide!)
                    currentSpeed = max(0f, currentSpeed - 22f * dt)
                    runnerZ = max(nextTakeoffZ, runnerZ - currentSpeed * dt)
                }

                val desiredLaneX = if (laneOverrideTimer > 0f) {
                    manualLaneIndex * 0.92f
                } else if (currentSpeed > 0.4f) {
                    globeWorldX(nextIdx) * 0.45f
                } else {
                    runnerX
                }
                val prevX = runnerX
                runnerX += (desiredLaneX - runnerX) * min(1f, dt * 6.0f)
                val latVel = if (dt > 0.0001f) (runnerX - prevX) / dt else 0f
                runnerBankDeg += ((-latVel * 3.2f).coerceIn(-7f, 7f) - runnerBankDeg) * min(1f, dt * 9f)
                targetPitchDeg = -(currentSpeed * 0.30f).coerceIn(0f, 3.2f)
            }

            RunnerLocomotionPhase.COMMITTED_RUN_TO_TAKEOFF -> {
                runnerY = 0f
                val targetIdx = nextUncollectedGlobeIdx
                val targetGlobeX = globeWorldX(targetIdx)
                val takeoffZ = globeWorldZ(targetIdx) + JUMP_HALF_SPAN_Z

                // Smooth athletic acceleration up to desiredRunSpeed (8.4..12.6 m/s)
                val accel = (if (desiredRunSpeed >= currentSpeed) 26f else 18f) * dt
                currentSpeed += (desiredRunSpeed - currentSpeed).coerceIn(-accel, accel)
                runnerZ -= currentSpeed * dt

                val distToTakeoff = (runnerZ - takeoffZ).coerceAtLeast(0f)
                val steerGoalX = if (laneOverrideTimer > 0f && distToTakeoff > 2.8f) {
                    manualLaneIndex * 0.92f
                } else {
                    targetGlobeX * 0.85f
                }
                val prevX = runnerX
                runnerX += (steerGoalX - runnerX) * min(1f, dt * 7.2f)
                val latVel = if (dt > 0.0001f) (runnerX - prevX) / dt else 0f
                runnerBankDeg += ((-latVel * 3.5f).coerceIn(-8f, 8f) - runnerBankDeg) * min(1f, dt * 10f)
                targetPitchDeg = -(currentSpeed * 0.32f).coerceIn(0f, 4.0f)

                if (runnerZ <= takeoffZ + 0.08f) {
                    beginBallisticJumpForGlobe(targetIdx)
                }
            }

            RunnerLocomotionPhase.BALLISTIC_JUMP_ARC -> {
                // Constant horizontal air momentum along a true symmetric gravity parabola y(u) = 4 * H * u * (1 - u)!
                currentSpeed = jumpAirSpeed
                runnerZ -= jumpAirSpeed * dt

                val totalJumpSpan = (jumpTakeoffZ - jumpTouchdownZ).coerceAtLeast(4.0f)
                val u = ((jumpTakeoffZ - runnerZ) / totalJumpSpan).coerceIn(0f, 1f)
                jumpNormalizedU = u

                val peakLift = (jumpGlobeY - 0.88f).coerceAtLeast(0.82f)
                runnerY = (4f * peakLift * u * (1f - u)).coerceAtLeast(0f)

                activeJumpAnim = when {
                    u < 0.17f -> JumpAnimPhase.TAKEOFF
                    u < 0.88f -> JumpAnimPhase.AIRBORNE
                    else -> JumpAnimPhase.LANDING
                }

                // Strike the golden globe cleanly at the weightless apex (u ~ 0.50, runnerZ <= jumpGlobeZ)
                // while continuing forward smoothly along the descent arc!
                if (!jumpCollectedApex && (runnerZ <= jumpGlobeZ + 0.14f || u >= 0.50f)) {
                    jumpCollectedApex = true
                    burstTimer = 0f
                    burstX = jumpGlobeX
                    burstY = jumpGlobeY
                    burstZ = jumpGlobeZ
                    collectFlash = 1.0f
                    waterAndMotes.triggerCollectBurst(burstX, burstY, burstZ)
                    if (nextUncollectedGlobeIdx == jumpGlobeIdx) {
                        nextUncollectedGlobeIdx += 1
                    }
                    onMedallionCollectedCallback()
                }

                // Ascent aligns smoothly onto the globe; descent glides back toward a balanced center/next-globe line!
                val lateralGoalX = if (u <= 0.52f) {
                    jumpGlobeX
                } else {
                    if (committedTargetGlobeIdx >= nextUncollectedGlobeIdx) {
                        globeWorldX(nextUncollectedGlobeIdx) * 0.35f
                    } else {
                        0f
                    }
                }
                val steerRate = if (u <= 0.52f) 11.0f else 5.5f
                val prevX = runnerX
                runnerX += (lateralGoalX - runnerX) * min(1f, dt * steerRate)
                val latVel = if (dt > 0.0001f) (runnerX - prevX) / dt else 0f
                runnerBankDeg += ((-latVel * 3.0f).coerceIn(-7f, 7f) - runnerBankDeg) * min(1f, dt * 9f)

                // Subtle upward chest lift on takeoff, level at apex, poised descent
                targetPitchDeg = if (u < 0.5f) {
                    3.2f * (1f - u * 2f)
                } else {
                    -2.2f * ((u - 0.5f) * 2f)
                }

                // Touchdown 3.1m PAST the globe!
                if (u >= 1.0f || runnerZ <= jumpTouchdownZ) {
                    runnerY = 0f
                    landingAnimTimer = 0.28f
                    if (committedTargetGlobeIdx >= nextUncollectedGlobeIdx) {
                        // Player already swiped another bead: chain seamlessly at full running stride!
                        runnerPhase = RunnerLocomotionPhase.COMMITTED_RUN_TO_TAKEOFF
                    } else {
                        // Roll out 1.7m (2 natural cushioned landing steps) to rest centered 9.2m before the next globe!
                        rolloutTargetZ = jumpGlobeZ - POST_JUMP_REST_OFFSET_Z
                        runnerPhase = RunnerLocomotionPhase.POST_LANDING_ROLLOUT
                    }
                }
            }

            RunnerLocomotionPhase.POST_LANDING_ROLLOUT -> {
                runnerY = 0f
                val remRoll = (runnerZ - rolloutTargetZ).coerceAtLeast(0f)
                // Smooth ease-out landing rollout over ~1.7m down to a poised centered stance
                val targetRollSpeed = if (remRoll > 0.06f) {
                    min(currentSpeed, (1.1f + remRoll * 4.8f).coerceAtMost(jumpAirSpeed))
                } else {
                    0f
                }
                currentSpeed += (targetRollSpeed - currentSpeed) * min(1f, dt * 14f)
                runnerZ = max(rolloutTargetZ, runnerZ - currentSpeed * dt)

                // Re-center gracefully on the middle of the runway so post-jump framing is always clean & balanced!
                val desiredCenter = if (laneOverrideTimer > 0f) manualLaneIndex * 0.90f else 0f
                runnerX += (desiredCenter - runnerX) * min(1f, dt * 5.8f)
                runnerBankDeg += (0f - runnerBankDeg) * min(1f, dt * 10f)
                targetPitchDeg = -(currentSpeed * 0.22f).coerceIn(0f, 2.2f)

                if (landingAnimTimer > 0.04f && remRoll > 0.35f) {
                    activeJumpAnim = JumpAnimPhase.LANDING
                }

                if (remRoll <= 0.05f && currentSpeed < 0.35f) {
                    currentSpeed = 0f
                    runnerPhase = RunnerLocomotionPhase.GROUNDED_APPROACH
                }
            }
        }

        smoothedPitchDeg += (targetPitchDeg - smoothedPitchDeg) * min(1f, dt * 12f)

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

        // 4. Faceless Modest Wayfarer with real JumpStart / JumpAir / JumpLand & stride-matched Jog / Sprint mocap!
        updateTravelerInScene(
            dt = dt,
            posX = runnerX,
            posY = runnerY,
            posZ = runnerZ,
            yawDeg = runnerBankDeg * 0.70f,
            rollDeg = runnerBankDeg * 0.50f,
            pitchDegOverride = smoothedPitchDeg,
            isMoving = currentSpeed > 0.30f || activeJumpAnim != JumpAnimPhase.NONE,
            jumpAnimPhase = activeJumpAnim
        )

        // 5. Render the 3 Elevated World-Anchored Golden Globes + Long Thin Lines + High Hovering Word Cards
        updateWorldGlobesAndCards(dt)

        // 6. 100% Level, Spring-Damped Steadicam (absorbs speed changes smoothly while keeping horizon 100% level!)
        smoothedCamX += (runnerX * 0.18f - smoothedCamX) * min(1f, dt * 4.5f)
        val targetCamZ = runnerZ + 9.4f
        if (abs(targetCamZ - smoothedCamZ) > 18f) {
            smoothedCamZ = targetCamZ
        } else {
            smoothedCamZ += (targetCamZ - smoothedCamZ) * min(1f, dt * 11.0f)
        }
        camera.setProjection(51.0, viewportAspect, 0.15, 220.0, Camera.Fov.VERTICAL)

        val camY = camYOverride ?: 3.74f
        val lookY = lookYOverride ?: 2.20f
        val lookZ = smoothedCamZ - 23.4f
        camera.lookAt(
            smoothedCamX.toDouble(), camY.toDouble(), smoothedCamZ.toDouble(),
            smoothedCamX.toDouble(), lookY.toDouble(), lookZ.toDouble(),
            0.0, 1.0, 0.0
        )
    }

    private fun isOasisWorldPointWalkable(wx: Float, wz: Float): Boolean {
        val margin = 0.36f
        val testOffsets = arrayOf(
            floatArrayOf(-margin, -margin),
            floatArrayOf( margin, -margin),
            floatArrayOf(-margin,  margin),
            floatArrayOf( margin,  margin)
        )
        for (off in testOffsets) {
            val px = wx + off[0]
            val pz = wz + off[1]
            // Avoid clipping through the solid back wall of the North Dome pavilion or wading into the 4 recessed water basins
            if (abs(px) < 3.1f && pz in -13.6f..-10.6f) return false
            if ((abs(px) < 1.02f && abs(pz) in 3.0f..11.3f) || (abs(pz) < 1.02f && abs(px) in 3.0f..11.3f)) return false
            val gx = (px / OasisGridCell.CELL_SIZE_METERS).roundToInt()
            val gz = (pz / OasisGridCell.CELL_SIZE_METERS).roundToInt()
            if (gx !in -OasisGridCell.GRID_RADIUS..OasisGridCell.GRID_RADIUS ||
                gz !in -OasisGridCell.GRID_RADIUS..OasisGridCell.GRID_RADIUS
            ) {
                return false
            }
            val cell = OasisGridCell(gx, gz)
            if (!cell.isStarterCourtyard && !constructedGroundTiles.containsKey(cell)) {
                return false
            }
        }
        return true
    }

    private fun stepPersonalSanctuary(dt: Float) {
        hideAllTrackBays()
        hideMedallionsOnly()

        val atmProgress = sanctuaryAtmosphere.worldProgress
        skyAndLighting.applyAtmosphere(
            worldProgress = atmProgress,
            mistFactor = 0.0f,
            view = view,
            runnerZ = oasisPlayerZ
        )
        livingSky.update(
            timeSec = elapsedTimeSec,
            runnerZ = oasisPlayerZ,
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

        // Virtual Joystick 360-degree Oasis Walking (restricted strictly to constructed Courtyard, Marble, or Grass tiles!)
        sandBoundaryCooldownSec = max(0f, sandBoundaryCooldownSec - dt)
        val joyMag = sqrt(oasisJoystickX * oasisJoystickX + oasisJoystickY * oasisJoystickY).coerceIn(0f, 1f)
        val isPlayerWalking: Boolean
        if (joyMag > 0.08f) {
            // If user starts walking, immediately return camera focus to following the player!
            oasisBuildFocusTimer = 0f
            val fwdX = -sin(orbitYawRad)
            val fwdZ = -cos(orbitYawRad)
            val rightX = cos(orbitYawRad)
            val rightZ = -sin(orbitYawRad)
            val normX = oasisJoystickX / joyMag
            val normY = oasisJoystickY / joyMag
            val worldDirX = rightX * normX + fwdX * normY
            val worldDirZ = rightZ * normX + fwdZ * normY

            val walkSpeed = (2.2f + 4.4f * joyMag)
            currentSpeed = walkSpeed
            val stepX = worldDirX * walkSpeed * dt
            val stepZ = worldDirZ * walkSpeed * dt

            var movedAny = false
            var blockedBySand = false
            if (isOasisWorldPointWalkable(oasisPlayerX + stepX, oasisPlayerZ + stepZ)) {
                oasisPlayerX += stepX
                oasisPlayerZ += stepZ
                movedAny = true
            } else {
                blockedBySand = true
                if (abs(stepX) > 0.0001f && isOasisWorldPointWalkable(oasisPlayerX + stepX, oasisPlayerZ)) {
                    oasisPlayerX += stepX
                    movedAny = true
                }
                if (abs(stepZ) > 0.0001f && isOasisWorldPointWalkable(oasisPlayerX, oasisPlayerZ + stepZ)) {
                    oasisPlayerZ += stepZ
                    movedAny = true
                }
            }

            if (blockedBySand && !movedAny && sandBoundaryCooldownSec <= 0f) {
                sandBoundaryCooldownSec = 1.8f
                onOasisSandBoundaryCallback()
            }

            // Remember traveler mesh faces -Z at yaw = 0 deg
            val desiredYaw = (atan2(-worldDirX.toDouble(), -worldDirZ.toDouble()) * 180.0 / PI).toFloat()
            var yawDelta = (desiredYaw - oasisPlayerYawDeg) % 360f
            if (yawDelta > 180f) yawDelta -= 360f
            if (yawDelta < -180f) yawDelta += 360f
            oasisPlayerYawDeg += yawDelta * min(1f, dt * 12f)
            isPlayerWalking = movedAny
            if (movedAny) {
                onOasisPlayerMovedCallback(oasisPlayerX, oasisPlayerZ)
            }
        } else {
            currentSpeed = 0f
            isPlayerWalking = false
            // Ensure player stays on valid ground if they just deleted the tile beneath their feet!
            if (!isOasisWorldPointWalkable(oasisPlayerX, oasisPlayerZ)) {
                oasisPlayerX = 0f
                oasisPlayerZ = 3.8f
                onOasisPlayerMovedCallback(oasisPlayerX, oasisPlayerZ)
            }
        }

        updateTravelerInScene(
            dt = dt,
            posX = oasisPlayerX,
            posY = 0.05f,
            posZ = oasisPlayerZ,
            yawDeg = oasisPlayerYawDeg,
            rollDeg = 0f,
            isMoving = isPlayerWalking
        )

        layoutSanctuaryGroundAndPlantedItems(dt)
        waterAndMotes.updateSanctuaryWater(elapsedTimeSec, dt, atmProgress)
        waterAndMotes.updateLanternHalos(elapsedTimeSec, 0f, atmProgress, showHalos = false)

        targetOrbitYawRad?.let { targetYaw ->
            val diff = targetYaw - orbitYawRad
            orbitYawRad += diff * min(1f, dt * 5.0f)
            if (abs(diff) < 0.01f) targetOrbitYawRad = null
        }

        if (oasisBuildFocusTimer > 0f) {
            oasisBuildFocusTimer = max(0f, oasisBuildFocusTimer - dt)
        }
        val goalFocusX = if (oasisBuildFocusTimer > 0f) (oasisBuildFocusOverrideX ?: oasisPlayerX) else oasisPlayerX
        val goalFocusZ = if (oasisBuildFocusTimer > 0f) (oasisBuildFocusOverrideZ ?: (oasisPlayerZ - 1.5f)) else (oasisPlayerZ - 1.2f)
        oasisCamFocusX += (goalFocusX - oasisCamFocusX) * min(1f, dt * 4.5f)
        oasisCamFocusZ += (goalFocusZ - oasisCamFocusZ) * min(1f, dt * 4.5f)

        val autoDriftYaw = orbitYawRad + if (isPlayerWalking) 0f else sin(elapsedTimeSec * 0.16f) * 0.02f
        val horizDist = orbitDistance * cos(orbitPitchRad)
        val camX = oasisCamFocusX + sin(autoDriftYaw) * horizDist
        val camZ = oasisCamFocusZ + cos(autoDriftYaw) * horizDist
        val camY = 1.6f + sin(orbitPitchRad) * orbitDistance

        camera.setProjection(52.0, viewportAspect, 0.2, 260.0, Camera.Fov.VERTICAL)
        camera.lookAt(
            camX.toDouble(), camY.toDouble(), camZ.toDouble(),
            oasisCamFocusX.toDouble(), 0.85, oasisCamFocusZ.toDouble(),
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

    private fun layoutSanctuaryGroundAndPlantedItems(dt: Float) {
        if (oasisGrowTimer < oasisGrowDuration) {
            oasisGrowTimer += dt
        } else {
            growingOasisCell = null
        }

        val growAnimScale: Float = if (growingOasisCell != null && oasisGrowTimer < oasisGrowDuration) {
            val t = (oasisGrowTimer / oasisGrowDuration).coerceIn(0f, 1f)
            val springCurve = 1f - (1f - t) * (1f - t) * cos(t * PI.toFloat() * 1.4f)
            (0.08f + 0.92f * springCurve).coerceIn(0.08f, 1.12f)
        } else {
            1.0f
        }

        // 1. Render all player-constructed Expandable Desert Sand Ground Tiles (Marble Flooring & Lush Garden Grass!)
        var marbleUsed = 0
        var grassUsed = 0
        for ((cell, groundType) in constructedGroundTiles) {
            if (cell.isStarterCourtyard) continue
            val pool = when (groundType) {
                OasisGroundType.MARBLE_FLOOR -> oasisMarbleTilePool
                OasisGroundType.GARDEN_GRASS -> oasisGrassTilePool
            } ?: continue
            val idx = if (groundType == OasisGroundType.MARBLE_FLOOR) marbleUsed++ else grassUsed++
            if (idx >= pool.instances.size) continue

            val inst = pool.instances[idx]
            if (!pool.inScene[idx]) {
                scene.addEntities(inst.entities)
                pool.inScene[idx] = true
            }
            val tileScale = if (cell == growingOasisCell) growAnimScale.coerceAtMost(1.04f) else 1.0f
            val tileY = if (cell == growingOasisCell) -(1f - tileScale.coerceAtMost(1f)) * 0.35f else 0f
            setEntityTransform(inst.root, cell.worldCenterX(), tileY, cell.worldCenterZ(), 0f, tileScale)
        }
        oasisMarbleTilePool?.let { pool ->
            for (i in marbleUsed until pool.instances.size) {
                if (pool.inScene[i]) {
                    scene.removeEntities(pool.instances[i].entities)
                    pool.inScene[i] = false
                }
            }
        }
        oasisGrassTilePool?.let { pool ->
            for (i in grassUsed until pool.instances.size) {
                if (pool.inScene[i]) {
                    scene.removeEntities(pool.instances[i].entities)
                    pool.inScene[i] = false
                }
            }
        }

        // 2. Render all Planted Trees / Fountains / Lanterns / Flower Beds across Starter Courtyard + Expanded Sand Tiles!
        val usedByType = mutableMapOf<SanctuaryItemType, Int>()
        val itemsByCell = LinkedHashMap<OasisGridCell, SanctuaryItemType>()
        for (item in plantedItems) {
            val cell = OasisGridCell.fromSlotIndex(item.slotIndex)
            if (cell.isStarterCourtyard || constructedGroundTiles.containsKey(cell)) {
                itemsByCell[cell] = item.itemType
            }
        }

        val swayDeg = sin(elapsedTimeSec * 1.1f) * 1.5f
        for ((cell, type) in itemsByCell) {
            val pool = sanctuaryPropPools[type] ?: continue
            val used = usedByType.getOrDefault(type, 0)
            if (used >= pool.instances.size) continue
            usedByType[type] = used + 1

            val inst = pool.instances[used]
            if (!pool.inScene[used]) {
                scene.addEntities(inst.entities)
                pool.inScene[used] = true
            }
            val rotY = ((cell.gx * 37 + cell.gz * 53) * 19f) + swayDeg
            val propScale = if (cell == growingOasisCell) growAnimScale else 1.0f
            val baseHeight = if (cell.isStarterCourtyard) 0f else 0.04f
            setEntityTransform(inst.root, cell.propWorldX(), baseHeight, cell.propWorldZ(), rotY, propScale)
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
        pitchDegOverride: Float? = null,
        isMoving: Boolean,
        jumpAnimPhase: JumpAnimPhase = JumpAnimPhase.NONE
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

            // Real Mocap Locomotion & Jump State Selection:
            // Uses dedicated JumpStart -> JumpAir -> JumpLand mocap clips during jumps (ZERO mid-air leg pedaling!)
            // and stride-matched Idle -> Jog -> Sprint clips on the ground!
            val targetIdx = when (jumpAnimPhase) {
                JumpAnimPhase.TAKEOFF -> findClip("jumpstart", "jumpair", "jog")
                JumpAnimPhase.AIRBORNE -> findClip("jumpair", "jump", "jog")
                JumpAnimPhase.LANDING -> findClip("jumpland", "jog", "run")
                JumpAnimPhase.NONE -> when {
                    !isMoving -> findClip("idle")
                    landingAnimTimer > 0.04f && currentSpeed < 6.8f -> findClip("jumpland", "jog")
                    currentSpeed > 9.1f -> findClip("sprint", "jog", "run")
                    else -> findClip("jog", "run", "walk")
                }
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

            // Lock playback cadence naturally to ground stride speed so feet never slip or cartoon-pedal!
            val rate = when (jumpAnimPhase) {
                JumpAnimPhase.TAKEOFF -> 1.18f
                JumpAnimPhase.AIRBORNE -> 0.72f
                JumpAnimPhase.LANDING -> 1.15f
                JumpAnimPhase.NONE -> when {
                    !isMoving -> 0.80f
                    currentSpeed > 9.1f -> (currentSpeed / 10.2f).coerceIn(0.88f, 1.24f)
                    else -> (currentSpeed / 5.6f).coerceIn(0.65f, 1.34f)
                }
            }
            val curDur = animator.getAnimationDuration(curAnimIdx).coerceAtLeast(0.1f)
            val isOneShot = (jumpAnimPhase == JumpAnimPhase.TAKEOFF || jumpAnimPhase == JumpAnimPhase.LANDING) ||
                (jumpAnimPhase == JumpAnimPhase.NONE && landingAnimTimer > 0.04f && currentSpeed < 6.8f)
            curAnimTime = if (!isOneShot) {
                (curAnimTime + dt * rate) % curDur
            } else {
                min(curDur - 0.01f, curAnimTime + dt * rate)
            }

            animator.applyAnimation(curAnimIdx, curAnimTime)

            if (prevAnimIdx >= 0 && animBlendTimer < animBlendDuration) {
                animBlendTimer += dt
                val prevDur = animator.getAnimationDuration(prevAnimIdx).coerceAtLeast(0.1f)
                prevAnimTime = (prevAnimTime + dt * 0.85f) % prevDur
                val alpha = (1f - (animBlendTimer / animBlendDuration)).coerceIn(0f, 1f)
                if (alpha > 0.01f) {
                    animator.applyCrossFade(prevAnimIdx, prevAnimTime, alpha)
                }
            }
            animator.updateBoneMatrices()
        }

        val pitchForwardDeg = pitchDegOverride ?: if (isMoving) -(currentSpeed * 0.30f).coerceIn(0f, 3.8f) else 0f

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
                vis.haloMatInstance.setParameter("intensity", (0.82f + 0.14f * sin(elapsedTimeSec * 2.8f + seqIdx)) * haloFade)
                vis.rimSheenMatInstance.setParameter("opacity", haloFade.coerceIn(0.55f, 1.0f))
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
                burstVis.rimSheenMatInstance.setParameter("opacity", alpha * 0.65f)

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
                scene.addEntity(vis.rimSheenEntity)
            }
        } else {
            if (scene.hasEntity(vis.frontFaceEntity)) {
                scene.removeEntity(vis.frontFaceEntity)
                scene.removeEntity(vis.stemEntity)
                scene.removeEntity(vis.haloEntity)
                scene.removeEntity(vis.rimSheenEntity)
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
        oasisMarbleTilePool?.let { pool ->
            for (i in pool.instances.indices) {
                if (pool.inScene[i]) {
                    scene.removeEntities(pool.instances[i].entities)
                    pool.inScene[i] = false
                }
            }
        }
        oasisGrassTilePool?.let { pool ->
            for (i in pool.instances.indices) {
                if (pool.inScene[i]) {
                    scene.removeEntities(pool.instances[i].entities)
                    pool.inScene[i] = false
                }
            }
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
        oasisMarbleTilePool?.let { assetLoader.destroyAsset(it.primaryAsset) }
        oasisGrassTilePool?.let { assetLoader.destroyAsset(it.primaryAsset) }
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
