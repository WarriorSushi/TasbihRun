package com.tasbihrun.dhikr.engine

import android.view.SurfaceView
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tasbihrun.dhikr.domain.DhikrPhrase
import com.tasbihrun.dhikr.domain.MedallionScript
import com.tasbihrun.dhikr.domain.PlantedSanctuaryItem
import com.tasbihrun.dhikr.domain.RobePalette
import com.tasbihrun.dhikr.domain.SanctuaryAtmosphere
import com.tasbihrun.dhikr.domain.TravelerSilhouette

/**
 * Edge-to-edge Jetpack Compose viewport hosting Google Filament's SurfaceView
 * across Courtyard Hub, Active Sunnah Run, and interactive 3D Personal Sanctuary.
 */
@Composable
fun FilamentViewport(
    controller: FilamentSceneController,
    sceneMode: FilamentSceneMode,
    worldProgress: Float,
    totalTarget: Int?,
    currentDhikr: DhikrPhrase,
    mistFactor: Float,
    sproutedCount: Int,
    isRunPaused: Boolean,
    travelerSilhouette: TravelerSilhouette,
    robePalette: RobePalette,
    medallionScript: MedallionScript,
    showEnglishMeaning: Boolean,
    sanctuaryAtmosphere: SanctuaryAtmosphere,
    plantedSanctuaryItems: List<PlantedSanctuaryItem>,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(sceneMode) {
        controller.setSceneMode(sceneMode)
    }

    LaunchedEffect(worldProgress, totalTarget, currentDhikr, mistFactor, sproutedCount, isRunPaused) {
        controller.updateRunState(
            progress = worldProgress,
            totalTarget = totalTarget,
            dhikr = currentDhikr,
            mist = mistFactor,
            sproutedCount = sproutedCount,
            paused = isRunPaused
        )
    }

    LaunchedEffect(travelerSilhouette, robePalette, medallionScript, showEnglishMeaning) {
        controller.updateAppearanceAndScript(
            silhouette = travelerSilhouette,
            palette = robePalette,
            script = medallionScript,
            showMeaning = showEnglishMeaning
        )
    }

    LaunchedEffect(plantedSanctuaryItems, sanctuaryAtmosphere) {
        controller.updateSanctuaryItems(plantedSanctuaryItems)
        controller.updateSanctuaryAtmosphere(sanctuaryAtmosphere)
    }

    DisposableEffect(lifecycleOwner, controller) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> controller.resume()
                Lifecycle.Event.ON_PAUSE -> controller.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        controller.resume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            controller.pause()
        }
    }

    val gestureModifier = if (sceneMode == FilamentSceneMode.PERSONAL_SANCTUARY) {
        modifier
            .fillMaxSize()
            .pointerInput(sceneMode) {
                detectTransformGestures { _, pan, zoom, _ ->
                    if (pan.x != 0f || pan.y != 0f) {
                        controller.onSanctuaryOrbitDrag(pan.x, pan.y)
                    }
                    if (zoom != 1f) {
                        controller.onSanctuaryZoom(zoom)
                    }
                }
            }
    } else {
        modifier.fillMaxSize()
    }

    AndroidView(
        factory = { ctx ->
            SurfaceView(ctx).apply {
                controller.attachToSurfaceView(this)
            }
        },
        modifier = gestureModifier
    )
}
