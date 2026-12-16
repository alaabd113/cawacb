package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.PlanetTextureLoader
import com.example.data.SnapshotSaver
import com.example.domain.ActiveDrawer
import com.example.domain.CosmosMode
import com.example.engine.CosmosGlRenderer
import com.example.engine.CosmosGlSurfaceView
import com.example.sensors.SkyGyroscopeController
import com.example.ui.components.BlackHoleLabHudCard
import com.example.ui.components.NightObservatory
import com.example.ui.components.VoyageControls
import com.example.ui.components.CinemaControls
import com.example.ui.components.BottomControlDock
import com.example.ui.components.EarthSkyHudCard
import com.example.ui.components.HelicalVortexHudCard
import com.example.ui.components.LuxuryDrawerHost
import com.example.ui.components.ProjectedLabelsOverlay
import com.example.ui.components.SplashOverlay
import com.example.ui.components.TelemetryInfoCard
import com.example.ui.components.TopCommandBar
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.HairlineGold
import com.example.ui.theme.ObsidianSheet
import com.example.ui.theme.ObsidianVoid
import com.example.viewmodel.CosmosViewModel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

@Composable
fun CosmosScreen(
    viewModel: CosmosViewModel,
    enableGlSurface: Boolean = true
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val labels by viewModel.projectedLabels.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var glSurfaceRef by remember { mutableStateOf<CosmosGlSurfaceView?>(null) }

    var saving by remember { mutableStateOf(false) }

    fun captureScene() {
        if (saving) return
        val surface = glSurfaceRef ?: return
        saving = true
        SnapshotSaver.captureAndSave(context, surface) { ok ->
            saving = false
            val message = if (ok) R.string.toast_snapshot_saved else R.string.toast_snapshot_failed
            viewModel.showToast(context.getString(message))
        }
    }

    val renderer = remember {
        CosmosGlRenderer { bhTelemetry, projectedLabels, yawRad, skyAz, skyAlt ->
            viewModel.onRendererTelemetry(bhTelemetry, projectedLabels, yawRad, skyAz, skyAlt)
        }
    }

    val textureSession by renderer.textureSession.collectAsStateWithLifecycle()
    val detailReady = textureSession?.detailReady?.collectAsStateWithLifecycle()?.value == true

    val gyroController = remember(context) {
        SkyGyroscopeController(context) { az, alt ->
            renderer.applyGyroOrientation(az, alt)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.setGyroAvailability(gyroController.isAvailable)
    }

    LaunchedEffect(renderer, enableGlSurface) {
        if (!enableGlSurface) return@LaunchedEffect
        val loader = PlanetTextureLoader(context.cacheDir)
        renderer.textureSession.filterNotNull().collectLatest { session ->
            coroutineScope {
                launch { session.loaded.collect { viewModel.onTextureProgress(it) } }
                session.stream(loader)
            }
        }
    }

    androidx.compose.runtime.SideEffect { renderer.updateState(state) }
    LaunchedEffect(glSurfaceRef, state.nightPlannerOpen) {
        glSurfaceRef?.renderMode = if (state.nightPlannerOpen) {
            android.opengl.GLSurfaceView.RENDERMODE_WHEN_DIRTY
        } else android.opengl.GLSurfaceView.RENDERMODE_CONTINUOUSLY
    }

    val sensorsOn = state.gyroscopeEnabled && state.mode == CosmosMode.EARTH_SKY &&
        state.voyage == null && !state.nightPlannerOpen
    LaunchedEffect(sensorsOn) {
        gyroController.setActive(sensorsOn && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    DisposableEffect(lifecycleOwner, glSurfaceRef) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    glSurfaceRef?.onResume()
                    val current = viewModel.uiState.value
                    gyroController.setActive(current.gyroscopeEnabled && current.mode == CosmosMode.EARTH_SKY &&
                        !current.nightPlannerOpen && current.voyage == null)
                }
                Lifecycle.Event.ON_PAUSE -> {
                    viewModel.pauseVoyage()
                    glSurfaceRef?.onPause()
                    gyroController.setActive(false)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            gyroController.release()
        }
    }

    val exploring = state.voyage == null && !state.nightPlannerOpen
    BackHandler(enabled = state.nightPlannerOpen) { viewModel.openNightPlanner(false) }
    BackHandler(enabled = state.voyage != null) { viewModel.exitVoyage() }
    BackHandler(enabled = state.cinemaMode) {
        viewModel.toggleCinemaMode()
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .then(if (enableGlSurface) Modifier.background(ObsidianVoid) else Modifier)
        ) {
            val isWideScreen = maxWidth >= 700.dp || (maxWidth >= 560.dp && maxHeight < 500.dp)
            val isCompactWidth = maxWidth < 480.dp || maxHeight < 500.dp

            // Layer 1: Full-Bleed Hardware-Accelerated OpenGL ES 3.0 Relativistic Viewport
            if (enableGlSurface) {
                AndroidView(
                    factory = { ctx ->
                        CosmosGlSurfaceView(ctx, renderer).also { glSurfaceRef = it }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("cosmos_gl_viewport")
                )
            }

            // Layer 2: Dynamic Projected Astronomical Labels
            ProjectedLabelsOverlay(
                labels = labels,
                visible = state.settings.labels && !state.cinemaMode && exploring
            )

            // Layer 3 & 4: Luxury Top Command Bar + Floating Side HUDs (stacked cleanly without overlap)
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                AnimatedVisibility(
                    visible = !state.cinemaMode && exploring,
                    enter = fadeIn() + slideInVertically { -it / 2 },
                    exit = fadeOut() + slideOutVertically { -it / 2 }
                ) {
                    TopCommandBar(
                        state = state,
                        isWideScreen = isWideScreen,
                        isCompactWidth = isCompactWidth,
                        onSelectMode = viewModel::selectMode,
                        onToggleAudio8D = viewModel::toggleAudio8D,
                        onTakeSnapshot = ::captureScene,
                        onToggleCinema = viewModel::toggleCinemaMode
                    )
                }

                AnimatedVisibility(
                    visible = !state.cinemaMode && exploring && state.activeDrawer == ActiveDrawer.NONE,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp)
                ) {
                    if (isWideScreen) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            if (state.mode == CosmosMode.SPACE || state.mode == CosmosMode.GALAXY) {
                                TelemetryInfoCard(
                                    state = state,
                                    onToggleExpand = viewModel::toggleInfoExpanded
                                )
                            } else {
                                Spacer(Modifier.width(1.dp))
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (state.mode == CosmosMode.HELICAL) {
                                    HelicalVortexHudCard(state, viewModel::selectHelixShot, viewModel::toggleHelixGlow)
                                }
                                if (state.mode == CosmosMode.EARTH_SKY) {
                                    EarthSkyHudCard(
                                        state = state,
                                        onToggleGyro = {
                                            viewModel.toggleGyroscope { enable -> gyroController.setActive(enable) }
                                        }
                                    )
                                }
                                if (state.mode == CosmosMode.BLACK_HOLE) {
                                    BlackHoleLabHudCard(
                                        state = state,
                                        onSelectPreset = viewModel::selectBlackHolePreset,
                                        onToggleDive = viewModel::toggleDiveToHorizon,
                                        onOpenPhysicsSheet = { viewModel.openDrawer(ActiveDrawer.BLACK_HOLE) }
                                    )
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            when (state.mode) {
                                CosmosMode.HELICAL -> HelicalVortexHudCard(state, viewModel::selectHelixShot, viewModel::toggleHelixGlow)
                                CosmosMode.EARTH_SKY -> EarthSkyHudCard(
                                    state = state,
                                    onToggleGyro = {
                                        viewModel.toggleGyroscope { enable -> gyroController.setActive(enable) }
                                    }
                                )
                                CosmosMode.BLACK_HOLE -> BlackHoleLabHudCard(
                                    state = state,
                                    onSelectPreset = viewModel::selectBlackHolePreset,
                                    onToggleDive = viewModel::toggleDiveToHorizon,
                                    onOpenPhysicsSheet = { viewModel.openDrawer(ActiveDrawer.BLACK_HOLE) }
                                )
                                else -> TelemetryInfoCard(
                                    state = state,
                                    onToggleExpand = viewModel::toggleInfoExpanded
                                )
                            }
                        }
                    }
                }
            }

            // Layer 5: Floating Bottom Control Dock
            AnimatedVisibility(
                visible = !state.cinemaMode && exploring && state.activeDrawer == ActiveDrawer.NONE,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                BottomControlDock(
                    state = state,
                    onSelectBody = viewModel::selectBody,
                    onTogglePlay = viewModel::togglePlay,
                    onToggleReverse = viewModel::toggleReverse,
                    onResetNow = viewModel::resetToNow,
                    onSelectSpeed = viewModel::selectSpeed,
                    onVoyage = viewModel::startVoyage,
                    onNight = { viewModel.openNightPlanner(true) },
                    onOpenStudio = { viewModel.openDrawer(ActiveDrawer.STUDIO) },
                    onToggleSpacetime = viewModel::toggleSpacetimeGrid,
                    onOpenPlaces = { viewModel.openDrawer(ActiveDrawer.PLACES) },
                    onOpenSettings = { viewModel.openDrawer(ActiveDrawer.SETTINGS) }
                )
            }

            // Layer 6: Luxury Interactive Sheets (Studio, Places, Black Hole Physics, Settings)
            LuxuryDrawerHost(
                state = state,
                onClose = viewModel::closeDrawer,
                onApplyStudioPreset = viewModel::applyStudioPreset,
                onUpdateStudio = viewModel::updateStudio,
                onSelectCity = viewModel::selectCity,
                onFlyToCity = viewModel::flyToSelectedCity,
                onViewCitySky = viewModel::viewSelectedCitySky,
                onUpdateBlackHole = viewModel::updateBlackHole,
                onUpdateSettings = viewModel::updateSettings,
                onSelectQuality = viewModel::selectQuality,
                modifier = Modifier.align(if (isWideScreen) Alignment.BottomStart else Alignment.BottomCenter)
            )

            AnimatedVisibility(visible = state.cinemaMode, enter = fadeIn(), exit = fadeOut()) {
                CinemaControls(
                    state = state,
                    detailReady = detailReady,
                    saving = saving,
                    onCapture = ::captureScene,
                    onPlay = viewModel::togglePlay,
                    onLens = viewModel::cycleCinemaLens,
                    onOrbit = {
                        if (state.mode == CosmosMode.HELICAL) viewModel.selectHelixShot(!state.helixTunnel)
                        else viewModel.toggleCinemaOrbit()
                    },
                    onExposure = viewModel::cycleCinemaExposure,
                    onExit = viewModel::toggleCinemaMode
                )
            }

            if (state.nightPlannerOpen) {
                NightObservatory(state, viewModel::observe, viewModel::toggleObservation) {
                    viewModel.openNightPlanner(false)
                }
            }
            state.voyage?.let {
                VoyageControls(it, viewModel::toggleVoyage, viewModel::seekVoyage,
                    viewModel::exitVoyage, ::captureScene, saving)
            }

            // Layer 8: Luxury Champagne Toast Notification
            AnimatedVisibility(
                visible = state.toastMessage != null,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut() + slideOutVertically { -it },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = if (isWideScreen) 68.dp else 112.dp, start = 16.dp, end = 16.dp)
            ) {
                state.toastMessage?.let { msg ->
                    Box(
                        modifier = Modifier
                            .testTag("toast_banner")
                            .clip(RoundedCornerShape(999.dp))
                            .background(ObsidianSheet)
                            .border(0.9.dp, HairlineGold, RoundedCornerShape(999.dp))
                            .padding(horizontal = 18.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelMedium,
                            color = ChampagneGold
                        )
                    }
                }
            }

            // Layer 9: Animated Orbital Intro Splash
            SplashOverlay(visible = state.splashVisible)
        }
    }
}
