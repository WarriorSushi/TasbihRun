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
import com.tasbihrun.dhikr.domain.SanctuaryAtmosphere
import com.tasbihrun.dhikr.domain.SanctuaryItemType
import com.tasbihrun.dhikr.domain.TravelerSilhouette
import com.tasbihrun.dhikr.domain.WorldZone
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class FilamentSceneMode {
    COURTYARD_PREVIEW,
    ACTIVE_RUN,
    PERSONAL_SANCTUARY
}

/**
 * Core Google Filament PBR 3D Engine driving:
 * 1. Drifting Zone 1 Twilight Courtyard backdrop on Home Hub
 * 2. Active Sunnah Run 4-Zone pooled endless track, leap physics, glowing Arabic/English medallions,
 *    and Plant-a-Garden dynamic oasis sprouting
 * 3. Interactive 3D Personal Sanctuary oasis viewer with touch orbit & zoom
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

    // Pooled track assets & instances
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

    // Sanctuary courtyard & prop pools
    private var sanctuaryBaseAsset: FilamentAsset? = null
    private var sanctuaryBaseInScene = false
    private val sanctuaryPropPools = mutableMapOf<SanctuaryItemType, AssetPool>()

    // Travelers (faceless male & female) wrapped in a parent Transform entity so glTF root scale/rot is NEVER clobbered!
    private val travelerWrapperEntity: Int = EntityManager.get().create()
    private var maleTravelerAsset: FilamentAsset? = null
    private var femaleTravelerAsset: FilamentAsset? = null
    private var maleInScene = false
    private var femaleInScene = false

    // 3D Medallion ring + billboard text/halo (+ distant upcoming horizon medallion matching reference!)
    private var medallionFrameAsset: FilamentAsset? = null
    private var medallionFrameInScene = false
    private var activeMedallionVisual: MedallionBillboardRenderer.MedallionVisualEntity? = null
    private var distantMedallionVisual: MedallionBillboardRenderer.MedallionVisualEntity? = null
    private var burstMedallionVisual: MedallionBillboardRenderer.MedallionVisualEntity? = null
    private var shockwaveVisual: MedallionBillboardRenderer.ShockwaveVisualEntity? = null

    // Live state
    private var sceneMode: FilamentSceneMode = FilamentSceneMode.COURTYARD_PREVIEW
    private var isRunningLoop = false
    private var lastFrameNanos = 0L
    private var smoothedDt = 1f / 60f
    private var elapsedTimeSec = 0f

    // Smooth cross-fading skeletal animation state (Quaternius CC0 UAL: Jog / Sprint / JumpStart / JumpAir / JumpLand / Idle!)
    private var curAnimIdx = -1
    private var curAnimTime = 0f
    private var prevAnimIdx = -1
    private var prevAnimTime = 0f
    private var animBlendTimer = 1f
    private val animBlendDuration = 0.20f
    private var landingAnimTimer = 0f

    // Runner physics, kinetic 3-lane carving (Subway Surfers / Temple Run agency!) & Noor-Flow momentum
    private var runnerX = 0f
    private var runnerZ = 0f
    private var runnerY = 0f
    private var runnerBankDeg = 0f
    private var manualLaneIndex = 0 // -1 left, 0 center, +1 right
    private var laneOverrideTimer = 0f
    private var smoothedFov = 48.0
    private var landingCamDip = 0f
    private var currentSpeed = 2.2f
    private var isJumping = false
    private var jumpTimer = 0f
    private var activeJumpDuration = 0.68f
    private var activeJumpPeakHeight = 1.06f
    private var jumpStartX = 0f
    private var jumpTargetX = 0f
    private var jumpCollectedThisArc = false

    private var medallionSequenceIdx = 0
    private var restingMedallionX = 0f
    private var restingMedallionY = 2.02f
    private var restingMedallionZ = -5.0f
    private var lockedTargetMedallionX = 0f
    private var lockedTargetMedallionY = 2.02f
    private var lockedTargetMedallionZ = -4.6f
    private var burstTimer = -1f
    private var burstX = 0f
    private var burstY = 1.9f
    private var burstZ = 0f
    private val burstDuration = 0.56f

    // Noor Flow momentum (builds with steady recitation -> unlocks cape trail, radiant glow & lively glide!)
    private var flowIntensity = 0.25f
    private var timeSinceLastSwipeSec = 0f
    private var collectFlash = 0f
    private var cameraShakePhase = 0f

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
    private var appliedPalette: RobePalette? = null
    private var appliedSilhouette: TravelerSilhouette? = null

    // Sanctuary orbit camera state, atmosphere & items
    private var plantedItems: List<PlantedSanctuaryItem> = emptyList()
    private var sanctuaryAtmosphere: SanctuaryAtmosphere = SanctuaryAtmosphere.GOLDEN_DAWN
    private var orbitYawRad = 0.24f
    private var orbitPitchRad = 0.38f
    private var orbitDistance = 15.2f

    // Preallocated scratch matrices (ZERO per-frame heap allocations -> butter-smooth 60fps with zero GC hitches!)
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

        // Warm filmic ACES tone mapping + subtle golden bloom for lanterns & dhikr medallions
        val colorGrading = ColorGrading.Builder()
            .toneMapping(ColorGrading.ToneMapping.ACES)
            .contrast(1.05f)
            .vibrance(1.06f)
            .build(engine)
        view.colorGrading = colorGrading

        // Disable Filament post-process bloom to prevent ANGLE/Vulkan green NaN tiles;
        // medallions & lanterns use crisp additive halo shaders directly for clean golden radiance!
        view.bloomOptions = view.bloomOptions.apply {
            enabled = false
        }
        view.antiAliasing = View.AntiAliasing.FXAA
        view.isPostProcessingEnabled = true
        // Standard mobile sunlight camera exposure (f/16, 1/125s, ISO 100) balanced with our lux values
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
                camera.setProjection(52.0, viewportAspect, 0.15, 165.0, Camera.Fov.VERTICAL)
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
        // Fix blown-out pure #FFFFFF lantern boxes -> rich warm amber candlelit glass matching concept art!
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
            // Skinned Mixamo meshes use 0.01 armature scale; disable per-primitive frustum culling so the 1.77m runner never culls!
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
        medallionFrameAsset = loadSingleAsset("models/dhikr_medallion.glb")
    }

    private fun setupMedallionEntities() {
        activeMedallionVisual = medallionRenderer.createMedallionVisual(
            currentDhikr,
            currentScript,
            showEnglishMeaning
        )
        distantMedallionVisual = medallionRenderer.createMedallionVisual(
            currentDhikr,
            currentScript,
            showEnglishMeaning
        )
        burstMedallionVisual = medallionRenderer.createMedallionVisual(
            currentDhikr,
            currentScript,
            showEnglishMeaning
        )
        shockwaveVisual = medallionRenderer.createShockwaveVisual()
    }

    // --- Public State & Interaction Hooks ---

    fun setSceneMode(mode: FilamentSceneMode) {
        if (sceneMode == mode) return
        sceneMode = mode
        if (mode == FilamentSceneMode.ACTIVE_RUN) {
            resetRunnerTrack()
        }
    }

    fun resetRunnerTrack() {
        runnerX = 0f
        runnerZ = 0f
        runnerY = 0f
        runnerBankDeg = 0f
        manualLaneIndex = 0
        laneOverrideTimer = 0f
        smoothedFov = 48.0
        landingCamDip = 0f
        currentSpeed = 2.2f
        isJumping = false
        jumpTimer = 0f
        jumpCollectedThisArc = false
        medallionSequenceIdx = 0
        restingMedallionX = 0f
        restingMedallionY = 2.04f
        restingMedallionZ = -5.0f
        burstTimer = -1f
        flowIntensity = 0.25f
        timeSinceLastSwipeSec = 0f
        collectFlash = 0f
        waterAndMotes.resetNoorOrbs()
    }

    /**
     * Subway Surfers / Temple Run direct 3-lane carving! Zero-fail & calm.
     */
    fun shiftLane(delta: Int) {
        if (sceneMode != FilamentSceneMode.ACTIVE_RUN) return
        manualLaneIndex = (manualLaneIndex + delta).coerceIn(-1, 1)
        laneOverrideTimer = 3.2f
        flowIntensity = (flowIntensity + 0.05f).coerceIn(0.20f, 1.0f)
    }

    private fun computeMedallionLaneX(seqIdx: Int): Float {
        // Rhythmic, organic 3-lane meditation weave across the wide marble promenade (never monotonous!)
        return when (seqIdx % 6) {
            0 -> 0.0f
            1 -> 0.78f
            2 -> -0.78f
            3 -> 0.0f
            4 -> -0.72f
            else -> 0.72f
        }
    }

    private fun computeMedallionHeightY(seqIdx: Int): Float {
        // Every 5th medallion is a soaring high-arc milestone coin for exhilarating leap variety!
        return if (seqIdx > 0 && seqIdx % 5 == 0) 2.52f else 2.02f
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
        showMeaning: Boolean
    ) {
        val scriptChanged = (script != currentScript || showMeaning != showEnglishMeaning)
        currentSilhouette = silhouette
        currentPalette = palette
        currentScript = script
        showEnglishMeaning = showMeaning

        if (scriptChanged) {
            refreshMedallionTextures()
        }
    }

    fun updateSanctuaryItems(items: List<PlantedSanctuaryItem>) {
        plantedItems = items
    }

    fun updateSanctuaryAtmosphere(atmosphere: SanctuaryAtmosphere) {
        sanctuaryAtmosphere = atmosphere
    }

    /**
     * Triggered when user flicks/slides the single tasbih bead upward on the vertical cord!
     */
    fun triggerBeadLeap() {
        if (sceneMode != FilamentSceneMode.ACTIVE_RUN) return
        isJumping = true
        jumpTimer = 0f
        jumpCollectedThisArc = false
        jumpStartX = runnerX
        jumpTargetX = restingMedallionX
        lockedTargetMedallionX = restingMedallionX
        lockedTargetMedallionY = restingMedallionY
        lockedTargetMedallionZ = restingMedallionZ
        val isHighArc = restingMedallionY > 2.30f
        activeJumpPeakHeight = if (isHighArc) 1.48f else 1.08f
        activeJumpDuration = if (isHighArc) 0.78f else 0.66f
        currentSpeed = if (isHighArc) 7.4f else 6.7f

        // Build Noor Flow momentum with rhythmic swipes!
        timeSinceLastSwipeSec = 0f
        flowIntensity = (flowIntensity + 0.16f).coerceIn(0.20f, 1.0f)
    }

    fun onSanctuaryOrbitDrag(dxPx: Float, dyPx: Float) {
        if (sceneMode != FilamentSceneMode.PERSONAL_SANCTUARY) return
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
        activeMedallionVisual?.let {
            medallionRenderer.updateMedallionText(it, currentDhikr, currentScript, showEnglishMeaning)
        }
        distantMedallionVisual?.let {
            medallionRenderer.updateMedallionText(it, currentDhikr, currentScript, showEnglishMeaning)
        }
        burstMedallionVisual?.let {
            medallionRenderer.updateMedallionText(it, currentDhikr, currentScript, showEnglishMeaning)
        }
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
        // Gentle low-pass delta smoothing absorbs host emulator jitter so pillars & stride glide silkily!
        smoothedDt = smoothedDt * 0.72f + rawDt * 0.28f
        val dt = smoothedDt

        if (!(sceneMode == FilamentSceneMode.ACTIVE_RUN && isRunPaused)) {
            elapsedTimeSec += dt
            stepSimulation(dt)
        } else {
            // Even while paused, keep camera & visuals coherent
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
            FilamentSceneMode.ACTIVE_RUN -> stepActiveRun(dt)
            FilamentSceneMode.PERSONAL_SANCTUARY -> stepPersonalSanctuary(dt)
        }
    }

    private fun stepCourtyardPreview(dt: Float) {
        hideSanctuaryOnlyEntities()
        hideMedallionsOnly()

        runnerZ -= 1.85f * dt
        skyAndLighting.applyAtmosphere(
            worldProgress = 0.08f,
            mistFactor = 0.0f,
            view = view,
            runnerZ = runnerZ
        )
        livingSky.update(
            timeSec = elapsedTimeSec,
            runnerZ = runnerZ,
            worldProgress = 0.08f,
            isSanctuary = false
        )
        layoutTrackBays(baseProgress = 0.06f, fixedZoneOnly = WorldZone.ZONE_1_TWILIGHT_COURTYARD)
        waterAndMotes.update(
            timeSec = elapsedTimeSec,
            dt = dt,
            runnerX = 0f,
            runnerY = 0f,
            runnerZ = runnerZ,
            worldProgress = 0.06f,
            flowIntensity = 0.35f,
            showWaterPools = true,
            isZone4Oasis = false,
            showMotes = true,
            showTrailAndDoves = false
        )
        waterAndMotes.updateLanternHalos(
            timeSec = elapsedTimeSec,
            runnerZ = runnerZ,
            worldProgress = 0.06f,
            showHalos = true
        )
        waterAndMotes.updateNoorOrbsAndGuide(
            timeSec = elapsedTimeSec,
            runnerX = 0f,
            runnerY = 0f,
            runnerZ = runnerZ,
            targetMedX = 0f,
            targetMedZ = runnerZ - 5f,
            active = false
        )

        // Showcase the player's live clothed 3D Traveler striding calmly through the moonlit courtyard!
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

        // Exact projective framing: puts the entire clothed 3D Wayfarer (head at ~14% -> boots at ~37% screen height)
        // squarely inside the crystal-clear open 3D vista window above the Home & Onboarding cards!
        val swayX = sin(elapsedTimeSec * 0.30f) * 0.24f
        camera.lookAt(
            swayX.toDouble(), 1.90, (runnerZ + 5.2f).toDouble(),
            (gentleWeaveX * 0.4f).toDouble(), -1.45, (runnerZ - 4.0f).toDouble(),
            0.0, 1.0, 0.0
        )
    }

    private fun stepActiveRun(dt: Float) {
        hideSanctuaryBaseOnly()

        // Decay rhythmic collect flash & gently relax Noor Flow if player pauses to breathe
        collectFlash = max(0f, collectFlash - dt * 2.4f)
        timeSinceLastSwipeSec += dt
        if (timeSinceLastSwipeSec > 4.2f) {
            flowIntensity = max(0.18f, flowIntensity - dt * 0.12f)
        }

        // 1. Kinetic zero-fail forward stride, smooth 3-lane lateral carving & varied leap arcs!
        if (isJumping) {
            jumpTimer += dt
            val t = (jumpTimer / activeJumpDuration).coerceIn(0f, 1f)
            val smoothT = t * t * (3f - 2f * t)
            // Graceful parabolic leap arc + smooth lateral curve into the medallion's lane!
            runnerY = sin(t * PI.toFloat()) * activeJumpPeakHeight
            val prevX = runnerX
            runnerX = jumpStartX + (jumpTargetX - jumpStartX) * smoothT
            val lateralVel = if (dt > 0.0001f) (runnerX - prevX) / dt else 0f
            runnerBankDeg += ((-lateralVel * 6.5f).coerceIn(-12f, 12f) - runnerBankDeg) * min(1f, dt * 10f)

            runnerZ -= currentSpeed * dt

            if (!jumpCollectedThisArc && (t >= 0.46f || runnerZ <= lockedTargetMedallionZ + 0.60f)) {
                jumpCollectedThisArc = true
                burstTimer = 0f
                burstX = lockedTargetMedallionX
                burstY = lockedTargetMedallionY
                burstZ = lockedTargetMedallionZ
                collectFlash = 1.0f
                waterAndMotes.triggerCollectBurst(burstX, burstY, burstZ)

                    // Advance to next sculpted weaving medallion lane & height!
                medallionSequenceIdx++
                restingMedallionX = computeMedallionLaneX(medallionSequenceIdx)
                restingMedallionY = computeMedallionHeightY(medallionSequenceIdx)
                restingMedallionZ = runnerZ - 7.8f
                onMedallionCollectedCallback()
            }

            if (t >= 1.0f) {
                isJumping = false
                runnerY = 0f
                landingAnimTimer = 0.24f
                landingCamDip = 0.14f
            }
        } else {
            runnerY = 0f
            landingAnimTimer = max(0f, landingAnimTimer - dt)
            laneOverrideTimer = max(0f, laneOverrideTimer - dt)
            // Ease speed smoothly into a calm, steady glide so pillars scroll continuously without jerks!
            val targetCruiseSpeed = 2.65f + flowIntensity * 0.72f
            currentSpeed += (targetCruiseSpeed - currentSpeed) * min(1f, dt * 2.4f)
            runnerZ -= currentSpeed * dt

            // Respect player's direct 3-lane carving swipe; otherwise gently weave toward the medallion!
            val desiredCruiseX = if (laneOverrideTimer > 0f) {
                manualLaneIndex * 1.05f
            } else {
                restingMedallionX * 0.35f
            }
            val prevX = runnerX
            runnerX += (desiredCruiseX - runnerX) * min(1f, dt * if (laneOverrideTimer > 0f) 7.5f else 1.8f)
            val lateralVel = if (dt > 0.0001f) (runnerX - prevX) / dt else 0f
            runnerBankDeg += ((-lateralVel * 6.0f).coerceIn(-13f, 13f) - runnerBankDeg) * min(1f, dt * 9f)

            val desiredMedallionZ = runnerZ - 4.95f
            if (restingMedallionZ > desiredMedallionZ) {
                restingMedallionZ = desiredMedallionZ
            } else {
                restingMedallionZ += (desiredMedallionZ - restingMedallionZ) * min(1f, dt * 3.2f)
            }
        }

        // 2. Dynamic twilight-to-dawn sky, 2048px 2-cascade shadows, brass lanterns & medallion floor glow pulse
        val activeMedX = if (isJumping && !jumpCollectedThisArc) lockedTargetMedallionX else restingMedallionX
        val activeMedZ = if (isJumping && !jumpCollectedThisArc) lockedTargetMedallionZ else restingMedallionZ
        skyAndLighting.applyAtmosphere(
            worldProgress = worldProgress,
            mistFactor = mistFactor,
            view = view,
            runnerZ = runnerZ,
            medallionX = activeMedX,
            medallionZ = activeMedZ,
            collectFlash = collectFlash
        )
        livingSky.update(
            timeSec = elapsedTimeSec,
            runnerZ = runnerZ,
            worldProgress = worldProgress,
            isSanctuary = false
        )

        // 3. Pooled 4-Zone architectural track layout + PBR mirror water + sparks/trail/doves + garden sprouts
        val activeZone = WorldZone.forProgress(worldProgress)
        layoutTrackBays(baseProgress = worldProgress, fixedZoneOnly = null)
        waterAndMotes.update(
            timeSec = elapsedTimeSec,
            dt = dt,
            runnerX = runnerX,
            runnerY = runnerY,
            runnerZ = runnerZ,
            worldProgress = worldProgress,
            flowIntensity = flowIntensity,
            showWaterPools = (activeZone == WorldZone.ZONE_1_TWILIGHT_COURTYARD || activeZone == WorldZone.ZONE_4_DAWN_OASIS),
            isZone4Oasis = (activeZone == WorldZone.ZONE_4_DAWN_OASIS),
            showMotes = true,
            showTrailAndDoves = true
        )
        waterAndMotes.updateLanternHalos(
            timeSec = elapsedTimeSec,
            runnerZ = runnerZ,
            worldProgress = worldProgress,
            showHalos = (activeZone == WorldZone.ZONE_1_TWILIGHT_COURTYARD || activeZone == WorldZone.ZONE_2_GARDEN_CLOISTER)
        )
        if (waterAndMotes.updateNoorOrbsAndGuide(
                timeSec = elapsedTimeSec,
                runnerX = runnerX,
                runnerY = runnerY,
                runnerZ = runnerZ,
                targetMedX = activeMedX,
                targetMedZ = activeMedZ,
                active = true
            )
        ) {
            collectFlash = max(collectFlash, 0.55f)
            onNoorOrbCollectedCallback()
        }
        layoutGardenSproutsInRun()

        // 4. Faceless Modest Quaternius UAL Wayfarer Traveler (with cross-faded Jog / Jump / Land animations!)
        updateTravelerInScene(
            dt = dt,
            posX = runnerX,
            posY = runnerY,
            posZ = runnerZ,
            yawDeg = runnerBankDeg * 0.75f,
            rollDeg = runnerBankDeg * 0.55f,
            isMoving = true,
            inLeap = isJumping
        )

        // 5. Larger, High-Contrast Bold Dhikr Medallions + Collect Radiance Burst
        updateMedallionsInRun(dt)

        // 6. Dynamic Subway Surfers / Alto's Odyssey camera juice: FOV speed-kick, gentle lane tracking & landing spring!
        val targetFov = 48.0 + flowIntensity * 3.8 + (if (isJumping) 2.1 else 0.0)
        smoothedFov += (targetFov - smoothedFov) * min(1.0, dt * 4.2)
        landingCamDip *= (1f - min(1f, dt * 7.5f))
        camera.setProjection(smoothedFov, viewportAspect, 0.15, 210.0, Camera.Fov.VERTICAL)

        val camFollowX = runnerX * 0.28f
        val camY = 3.24f + runnerY * 0.26f - landingCamDip
        val camZ = runnerZ + 9.95f + (if (isJumping) 0.45f else 0f)
        val lookY = 1.24f + runnerY * 0.22f
        val lookZ = runnerZ - 14.0f
        camera.lookAt(
            camFollowX.toDouble(), camY.toDouble(), camZ.toDouble(),
            (camFollowX * 0.45f).toDouble(), lookY.toDouble(), lookZ.toDouble(),
            0.0, 1.0, 0.0
        )
    }

    private fun stepPersonalSanctuary(dt: Float) {
        // Hide endless track bays & medallions, display interactive 360-degree Chahar-Bagh Sanctuary oasis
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

        // Place sanctuary base courtyard at origin (0, 0, 0)
        val base = sanctuaryBaseAsset
        if (base != null) {
            if (!sanctuaryBaseInScene) {
                scene.addEntities(base.entities)
                sanctuaryBaseInScene = true
            }
            setEntityTransform(base.root, 0f, 0f, 0f, 0f, 1f)
        } else {
            // Fallback: place 3 Zone 4 Oasis bays forming a serene oasis courtyard
            layoutTrackBays(baseProgress = 0.95f, fixedZoneOnly = WorldZone.ZONE_4_DAWN_OASIS)
        }

        // Place sunlit domed pavilion at North end of Sanctuary courtyard (z = -12.6m)
        zone4DomeAsset?.let { dome ->
            if (!domeInScene) {
                scene.addEntities(dome.entities)
                domeInScene = true
            }
            setEntityTransform(dome.root, 0f, 0f, -12.6f, 0f, 1.0f)
        }

        // Place faceless traveler standing peacefully on the central star-marble octagon (0, 0.04, 1.4m)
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

        // Populate all earned Personal Sanctuary trees, fountains, lanterns, and flower beds!
        layoutSanctuaryPlantedItems()
        waterAndMotes.updateSanctuaryWater(elapsedTimeSec, dt, atmProgress)
        waterAndMotes.updateLanternHalos(elapsedTimeSec, 0f, atmProgress, showHalos = false)
        waterAndMotes.updateNoorOrbsAndGuide(elapsedTimeSec, 0f, 0f, 0f, 0f, -5f, active = false)

        // Interactive orbit camera with subtle gentle breathing drift
        val autoDriftYaw = orbitYawRad + sin(elapsedTimeSec * 0.18f) * 0.04f
        val horizDist = orbitDistance * cos(orbitPitchRad)
        val camX = sin(autoDriftYaw) * horizDist
        val camZ = cos(autoDriftYaw) * horizDist
        val camY = 1.4f + sin(orbitPitchRad) * orbitDistance

        camera.lookAt(
            camX.toDouble(), camY.toDouble(), camZ.toDouble(),
            0.0, 1.45, -2.0,
            0.0, 1.0, 0.0
        )
    }

    // --- Track Pooling & Placement ---

    private fun layoutTrackBays(baseProgress: Float, fixedZoneOnly: WorldZone?) {
        // Mark all zone pool instances unused for this frame's assignment pass
        val usedCounts = IntArray(4)
        var portalUsed = 0
        var desertArchUsed = 0
        var showHorizonDome = false
        var horizonDomeZ = -60f

        val currentBayIdx = floor(runnerZ / BAY_LENGTH).toInt()
        // Progress lookahead per 12m bay so upcoming zone transitions & architectural vistas appear dramatically ahead!
        val progressPerBay = 1f / ((totalTargetCount ?: 100).coerceAtLeast(33) * 0.42f)

        // Place from 1 bay behind camera (currentBayIdx + 1) to VISIBLE_BAYS_AHEAD ahead (currentBayIdx - VISIBLE_BAYS_AHEAD)
        for (offset in -1..VISIBLE_BAYS_AHEAD) {
            val bayIdx = currentBayIdx - offset
            val bayCenterZ = bayIdx * BAY_LENGTH

            val zone = if (fixedZoneOnly != null) {
                fixedZoneOnly
            } else {
                val bayProgress = (baseProgress + max(0, offset) * progressPerBay).coerceIn(0f, 1f)
                WorldZone.forProgress(bayProgress)
            }

            // Break architectural monotony: alternate occasional Garden Cloister terrace bays inside Zone 1!
            val effectiveZoneIdx = if (fixedZoneOnly == null && zone == WorldZone.ZONE_1_TWILIGHT_COURTYARD && kotlin.math.abs(bayIdx) % 4 == 3) {
                WorldZone.ZONE_2_GARDEN_CLOISTER.index
            } else {
                zone.index
            }

            val poolIdx = if (zoneBayPools[effectiveZoneIdx] != null) effectiveZoneIdx else 0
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

            // Periodic architectural portals matching Concept Art!
            if (zone == WorldZone.ZONE_1_TWILIGHT_COURTYARD && kotlin.math.abs(bayIdx) % 3 == 2) {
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
            } else if (zone == WorldZone.ZONE_3_DESERT_BRIDGE && kotlin.math.abs(bayIdx) % 2 == 1) {
                val aPool = zone3ArchPool
                if (aPool != null && desertArchUsed < aPool.instances.size) {
                    val slot = desertArchUsed++
                    val inst = aPool.instances[slot]
                    if (!aPool.inScene[slot]) {
                        scene.addEntities(inst.entities)
                        aPool.inScene[slot] = true
                    }
                    setEntityTransform(inst.root, 0f, 0f, bayCenterZ, 0f, 1f)
                }
            } else if (zone == WorldZone.ZONE_4_DAWN_OASIS && offset == VISIBLE_BAYS_AHEAD - 1) {
                showHorizonDome = true
                horizonDomeZ = bayCenterZ
            }
        }

        // Remove unused instances from scene cleanly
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
        if (sproutedGardenCount <= 0) {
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
            val side = if (i % 2 == 0) -3.4f else 3.4f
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

    private fun layoutSanctuaryPlantedItems() {
        val usedByType = mutableMapOf<SanctuaryItemType, Int>()
        // Curated symmetric Andalusian courtyard garden ring slots around the reflecting channels
        val oasisSlots = arrayOf(
            floatArrayOf(-4.2f, -3.0f), floatArrayOf(4.2f, -3.0f),
            floatArrayOf(-4.2f, -7.2f), floatArrayOf(4.2f, -7.2f),
            floatArrayOf(-4.2f,  1.5f), floatArrayOf(4.2f,  1.5f),
            floatArrayOf(-7.6f, -5.0f), floatArrayOf(7.6f, -5.0f),
            floatArrayOf(-7.6f, -0.5f), floatArrayOf(7.6f, -0.5f),
            floatArrayOf(-6.2f, -9.2f), floatArrayOf(6.2f, -9.2f),
            floatArrayOf(-6.2f,  4.5f), floatArrayOf(6.2f,  4.5f),
            floatArrayOf(-2.8f, -9.5f), floatArrayOf(2.8f, -9.5f),
            floatArrayOf(-9.5f, -3.0f), floatArrayOf(9.5f, -3.0f)
        )

        // Always frame the Sanctuary with 2 starter oasis palms & 2 courtyard lanterns plus every earned user gift!
        val starterItems = listOf(
            SanctuaryItemType.DATE_PALM to 6,
            SanctuaryItemType.DATE_PALM to 7,
            SanctuaryItemType.BRASS_LANTERN to 4,
            SanctuaryItemType.BRASS_LANTERN to 5
        )
        val userItems = plantedItems.mapIndexed { idx, item ->
            val slot = item.slotIndex.coerceAtLeast(0).let { if (it < oasisSlots.size) it else idx % oasisSlots.size }
            item.itemType to slot
        }
        val itemsToDisplay: List<Pair<SanctuaryItemType, Int>> = starterItems + userItems

        val swayDeg = sin(elapsedTimeSec * 1.1f) * 1.6f
        for ((type, rawSlotIdx) in itemsToDisplay) {
            val pool = sanctuaryPropPools[type] ?: continue
            val used = usedByType.getOrDefault(type, 0)
            if (used >= pool.instances.size) continue
            usedByType[type] = used + 1

            val inst = pool.instances[used]
            if (!pool.inScene[used]) {
                scene.addEntities(inst.entities)
                pool.inScene[used] = true
            }
            val coords = oasisSlots[rawSlotIdx % oasisSlots.size]
            val rotY = (rawSlotIdx * 47f) + swayDeg
            setEntityTransform(inst.root, coords[0], 0f, coords[1], rotY, 1.0f)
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

    // --- Faceless Traveler & Palette Control ---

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

        // Re-apply robe palette whenever palette or silhouette changes
        if (appliedPalette != currentPalette || appliedSilhouette != currentSilhouette) {
            applyRobePaletteToAsset(activeAsset, currentPalette)
            appliedPalette = currentPalette
            appliedSilhouette = currentSilhouette
        }

        // Silky cross-faded skeletal animation (Quaternius CC0 UAL: Jog / Sprint / JumpStart / JumpAir / JumpLand / Idle!)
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

            val jumpPhase = if (inLeap) (jumpTimer / activeJumpDuration).coerceIn(0f, 1f) else 0f
            // Blend heroic Sprint forward-stride during leap instead of awkward penguin-arms JumpAir!
            val targetIdx = when {
                !isMoving -> findClip("idle")
                inLeap && jumpPhase < 0.25f -> findClip("jumpstart", "sprint", "jog")
                inLeap -> findClip("sprint", "jog", "run")
                landingAnimTimer > 0.02f -> findClip("jumpland", "jog", "run")
                currentSpeed > 4.4f -> findClip("sprint", "jog", "run")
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

            val rate = when {
                !isMoving -> 0.72f
                inLeap -> 1.0f
                landingAnimTimer > 0.02f -> 1.15f
                else -> (currentSpeed / 2.75f).coerceIn(0.85f, 1.38f)
            }
            val curDur = animator.getAnimationDuration(curAnimIdx).coerceAtLeast(0.1f)
            val isLooping = !inLeap && landingAnimTimer <= 0.02f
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

        val pitchForwardDeg = if (inLeap) -6f else if (isMoving) -2.5f else 0f

        Matrix.setIdentityM(tmpMat, 0)
        Matrix.translateM(tmpMat, 0, posX, posY, posZ)
        if (yawDeg != 0f) Matrix.rotateM(tmpMat, 0, yawDeg, 0f, 1f, 0f)
        if (rollDeg != 0f) Matrix.rotateM(tmpMat, 0, rollDeg, 0f, 0f, 1f)
        if (pitchForwardDeg != 0f) Matrix.rotateM(tmpMat, 0, pitchForwardDeg, 1f, 0f, 0f)
        val ti = engine.transformManager.getInstance(travelerWrapperEntity)
        if (ti != 0) engine.transformManager.setTransform(ti, tmpMat)
    }

    private fun applyRobePaletteToAsset(asset: FilamentAsset, palette: RobePalette) {
        // Harmonious Andalusian Wayfarer palette tinting (Twilight Sapphire / Ivory Dawn / Emerald Oasis / Pomegranate Dusk!)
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
            RobePalette.INDIGO_TWILIGHT -> floatArrayOf(0.28f, 0.36f, 0.56f)
            RobePalette.IVORY_DAWN -> floatArrayOf(0.88f, 0.83f, 0.74f)
            RobePalette.EMERALD_OASIS -> floatArrayOf(0.22f, 0.44f, 0.38f)
            RobePalette.CRIMSON_DUSK -> floatArrayOf(0.56f, 0.22f, 0.31f)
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

    // --- Medallion Positioning & Collect Burst ---

    private fun updateMedallionsInRun(dt: Float) {
        val mainVis = activeMedallionVisual ?: return
        ensureVisualInScene(mainVis, true)

        val approachProgress = if (isJumping && !jumpCollectedThisArc) {
            ((jumpTimer / activeJumpDuration) / 0.46f).coerceIn(0f, 1f)
        } else {
            0f
        }
        // Magnetic pull + anticipation swell & celebratory spin right as the traveler leaps into the circular medallion!
        val magnetPull = approachProgress * approachProgress * 0.42f
        val rawX = if (isJumping && !jumpCollectedThisArc) lockedTargetMedallionX else restingMedallionX
        val rawY = if (isJumping && !jumpCollectedThisArc) lockedTargetMedallionY else restingMedallionY
        val rawZ = if (isJumping && !jumpCollectedThisArc) lockedTargetMedallionZ else restingMedallionZ

        val targetX = rawX + (runnerX - rawX) * magnetPull
        val targetBaseY = rawY + ((runnerY + 1.15f) - rawY) * (magnetPull * 0.65f)
        val targetZ = rawZ + (runnerZ - rawZ) * (magnetPull * 0.55f)

        val hoverY = targetBaseY + sin(elapsedTimeSec * 2.2f) * 0.055f
        val gentleTiltDeg = sin(elapsedTimeSec * 1.3f) * 4.0f + approachProgress * 22.0f
        val isHighArc = rawY > 2.30f
        val anticipationSwell = 1.0f + 0.14f * sin(approachProgress * PI.toFloat() * 0.5f)
        val coinScale = (if (isHighArc) 1.36f else 1.25f) * anticipationSwell

        setEntityTransform(mainVis.rootEntity, targetX, hoverY, targetZ, gentleTiltDeg, coinScale)
        val pulseHalo = (if (isHighArc) 1.50f else 1.28f) + 0.18f * sin(elapsedTimeSec * 3.0f) + approachProgress * 0.65f
        mainVis.haloMatInstance.setParameter("intensity", pulseHalo)
        mainVis.frontMatInstance.setParameter("opacity", 1.0f)

        // Sculpted 3D metallic gold coin rim neatly behind our glowing calligraphy disc
        medallionFrameAsset?.let { frame ->
            if (!medallionFrameInScene) {
                scene.addEntities(frame.entities)
                medallionFrameInScene = true
            }
            setEntityTransform(frame.root, targetX, hoverY, targetZ - 0.03f, gentleTiltDeg, coinScale * 0.88f)
        }

        // Second upcoming distant golden medallion weaving ahead down the vanishing corridor!
        distantMedallionVisual?.let { distVis ->
            ensureVisualInScene(distVis, true)
            val nextX = computeMedallionLaneX(medallionSequenceIdx + 1)
            val nextBaseY = computeMedallionHeightY(medallionSequenceIdx + 1) + 0.34f
            val distHoverY = nextBaseY + sin(elapsedTimeSec * 2.2f + 1.4f) * 0.045f
            setEntityTransform(distVis.rootEntity, nextX, distHoverY, rawZ - 15.0f, 0f, 0.88f)
            distVis.haloMatInstance.setParameter("intensity", 1.12f)
            distVis.frontMatInstance.setParameter("opacity", 0.96f)
        }

        // Multi-layered Satisfying Circular Medallion Hit Celebration:
        // 1) Ascending luminous coin echo + 2) Expanding 16-point Andalusian golden starburst shockwave ring!
        val burstVis = burstMedallionVisual
        val swVis = shockwaveVisual
        if (burstVis != null) {
            if (burstTimer in 0f..burstDuration) {
                burstTimer += dt
                val bt = (burstTimer / burstDuration).coerceIn(0f, 1f)
                val easeOut = 1f - (1f - bt) * (1f - bt) * (1f - bt)
                ensureVisualInScene(burstVis, true)
                val burstScale = 1.15f + easeOut * 1.10f
                val alpha = ((1.0f - bt) * (1.0f - bt)).coerceIn(0f, 1f)
                setEntityTransform(burstVis.rootEntity, burstX, burstY + easeOut * 0.62f, burstZ, bt * 28f, burstScale)
                burstVis.frontMatInstance.setParameter("opacity", alpha * 0.88f)
                burstVis.haloMatInstance.setParameter("intensity", alpha * 2.4f)

                if (swVis != null) {
                    if (!scene.hasEntity(swVis.entity)) scene.addEntity(swVis.entity)
                    val ringScale = 0.95f + easeOut * 2.95f
                    val ringAlpha = (1.0f - bt).coerceIn(0f, 1f)
                    Matrix.setIdentityM(tmpMat, 0)
                    Matrix.translateM(tmpMat, 0, burstX, burstY, burstZ + 0.06f)
                    Matrix.rotateM(tmpMat, 0, bt * 54f, 0f, 0f, 1f)
                    Matrix.scaleM(tmpMat, 0, ringScale, ringScale, 1f)
                    engine.transformManager.setTransform(engine.transformManager.getInstance(swVis.entity), tmpMat)
                    swVis.matInstance.setParameter("intensity", 2.35f * ringAlpha * ringAlpha)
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
                scene.addEntity(vis.haloEntity)
            }
        } else {
            if (scene.hasEntity(vis.frontFaceEntity)) {
                scene.removeEntity(vis.frontFaceEntity)
                scene.removeEntity(vis.haloEntity)
            }
        }
    }

    // --- Visibility Helpers ---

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
        activeMedallionVisual?.let { ensureVisualInScene(it, false) }
        distantMedallionVisual?.let { ensureVisualInScene(it, false) }
        burstMedallionVisual?.let { ensureVisualInScene(it, false) }
        shockwaveVisual?.let { if (scene.hasEntity(it.entity)) scene.removeEntity(it.entity) }
        if (medallionFrameInScene) {
            medallionFrameAsset?.let { scene.removeEntities(it.entities) }
            medallionFrameInScene = false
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

        activeMedallionVisual?.let { medallionRenderer.destroyMedallionVisual(it) }
        distantMedallionVisual?.let { medallionRenderer.destroyMedallionVisual(it) }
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
        medallionFrameAsset?.let { assetLoader.destroyAsset(it) }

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
