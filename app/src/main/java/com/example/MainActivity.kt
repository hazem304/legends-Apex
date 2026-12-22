package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.SoundEngine
import com.example.core.configureAppCheck
import com.example.data.models.HypercarCatalog
import com.example.data.models.TrackCatalog
import com.example.data.repository.AiRaceEngineerRepository
import com.example.data.repository.PlayerRepository
import com.example.data.repository.signOutUser
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.HomeHubScreen
import com.example.ui.screens.RaceScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StoreScreen
import com.example.ui.theme.ApexDriftTheme
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TextMuted
import com.example.ui.viewmodel.GameViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private enum class AppTab(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    HOME("الرئيسية", Icons.Filled.Home),
    GARAGE("الجراج", Icons.Filled.DirectionsCar),
    STORE("المتجر", Icons.Filled.Store),
    AI("الذكاء", Icons.Filled.AutoAwesome),
    SETTINGS("الإعدادات", Icons.Filled.Settings)
}

class MainActivity : ComponentActivity() {
    private var isImmersive = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Mandatory Firebase App Check wiring with launch intent BEFORE Compose UI or ViewModels
        configureAppCheck(this, intent)

        // STEP 2: Edge-to-edge layout
        enableEdgeToEdge()

        setContent {
            ApexDriftTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = ObsidianBg) {
                    ApexDriftRoot(
                        onToggleFullscreen = { toggleFullscreen() }
                    )
                }
            }
        }
    }

    private fun toggleFullscreen() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (isImmersive) {
            controller.show(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        isImmersive = !isImmersive
    }
}

@Composable
private fun ApexDriftRoot(onToggleFullscreen: () -> Unit) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = currentUser!!.uid
        val email = currentUser!!.email
        key(uid) {
            AuthenticatedGameHost(
                currentUserId = uid,
                userEmail = email,
                onToggleFullscreen = onToggleFullscreen
            )
        }
    }
}

@Composable
private fun AuthenticatedGameHost(
    currentUserId: String,
    userEmail: String?,
    onToggleFullscreen: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val soundEngine = remember { SoundEngine(context.applicationContext) }
    DisposableEffect(Unit) {
        onDispose { soundEngine.release() }
    }

    val vm: GameViewModel = viewModel(
        key = currentUserId,
        factory = GameViewModel.provideFactory(
            playerRepo = PlayerRepository(context.applicationContext),
            aiRepo = AiRaceEngineerRepository()
        )
    )

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val carsState by vm.carsState.collectAsStateWithLifecycle()
    val aiNotesState by vm.aiNotesState.collectAsStateWithLifecycle()
    val selectedTrackId by vm.selectedTrackId.collectAsStateWithLifecycle()
    val selectedEventMode by vm.selectedEventMode.collectAsStateWithLifecycle()
    val toastMsg by vm.toastMessage.collectAsStateWithLifecycle()
    val aiTextState by vm.aiTextState.collectAsStateWithLifecycle()
    val aiImageState by vm.aiImageState.collectAsStateWithLifecycle()
    val radioTip by vm.radioTip.collectAsStateWithLifecycle()
    val lastCrateReward by vm.lastCrateReward.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var racing by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMsg) {
        toastMsg?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearToast()
        }
    }

    when (val pState = profileState) {
        UiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = NeonCyan)
            }
        }
        is UiState.Error -> {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(text = pState.message, fontFamily = CairoFontFamily, color = Color.White)
            }
        }
        is UiState.Success -> {
            val profile = pState.data
            val ownedMap = (carsState as? UiState.Success)?.data?.associateBy { it.carId } ?: emptyMap()
            val savedNotes = (aiNotesState as? UiState.Success)?.data ?: emptyList()

            // Keep sound settings synchronized
            LaunchedEffect(profile.soundEnabled, profile.musicEnabled, profile.hapticsEnabled) {
                soundEngine.soundEnabled = profile.soundEnabled
                soundEngine.musicEnabled = profile.musicEnabled
                soundEngine.hapticsEnabled = profile.hapticsEnabled
            }

            if (racing) {
                val trackSpec = TrackCatalog.byId(selectedTrackId)
                val carSpec = HypercarCatalog.byId(profile.selectedCarId)
                RaceScreen(
                    track = trackSpec,
                    eventMode = selectedEventMode,
                    playerSpec = carSpec,
                    ownedCar = ownedMap[carSpec.id],
                    profile = profile,
                    ghostTimeMs = vm.bestGhostTimeForTrack(trackSpec.id),
                    soundEngine = soundEngine,
                    onToggleFullscreen = onToggleFullscreen,
                    onFinishRace = { snap ->
                        vm.recordFinishedRace(
                            trackId = trackSpec.id,
                            eventMode = selectedEventMode,
                            carId = carSpec.id,
                            position = snap.position,
                            timeMs = snap.elapsedMs,
                            topSpeedKmh = snap.topSpeedKmh,
                            takedowns = snap.takedowns,
                            driftMeters = snap.totalDriftMeters,
                            airTimeMs = snap.airTimeMs,
                            coinsEarned = snap.coinsReward
                        )
                    },
                    onExitRace = { racing = false }
                )
            } else {
                Scaffold(
                    containerColor = ObsidianBg,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        NavigationBar(
                            containerColor = CarbonSurface,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = tab == currentTab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        soundEngine.triggerClick()
                                        currentTab = tab
                                    },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = {
                                        Text(tab.label, fontFamily = CairoFontFamily, maxLines = 1)
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ObsidianBg,
                                        selectedTextColor = NeonCyan,
                                        indicatorColor = NeonCyan,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    )
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (currentTab) {
                            AppTab.HOME -> HomeHubScreen(
                                profile = profile,
                                ownedCars = ownedMap,
                                selectedTrackId = selectedTrackId,
                                selectedEventMode = selectedEventMode,
                                radioTip = radioTip,
                                onSelectTrack = { vm.selectTrack(it) },
                                onSelectEvent = { vm.selectEventMode(it) },
                                onStartRace = { racing = true },
                                onSpinWheel = { vm.spinDailyWheel() },
                                onRequestRadioTip = { vm.fetchQuickRadioTip() },
                                onOpenGarage = { currentTab = AppTab.GARAGE }
                            )
                            AppTab.GARAGE -> GarageScreen(
                                profile = profile,
                                ownedCars = ownedMap,
                                soundEngine = soundEngine,
                                onSelectCar = { vm.selectActiveCar(it) },
                                onBuyCar = { vm.purchaseCar(it) },
                                onUpgrade = { spec, stat -> vm.upgradeCarStat(spec, stat) },
                                onCustomize = { spec, paint, fin, glow, glowOn, rim, cal, wing, wide, ex ->
                                    vm.customizeCar(spec, paint, fin, glow, glowOn, rim, cal, wing, wide, ex)
                                }
                            )
                            AppTab.STORE -> StoreScreen(
                                profile = profile,
                                lastReward = lastCrateReward,
                                onOpenCrate = { cost, tier -> vm.openCrate(cost, tier) },
                                onDismissReward = { vm.clearCrateReward() }
                            )
                            AppTab.AI -> AiStudioScreen(
                                activeCar = HypercarCatalog.byId(profile.selectedCarId),
                                activeTrack = TrackCatalog.byId(selectedTrackId),
                                aiTextState = aiTextState,
                                aiImageState = aiImageState,
                                savedNotes = savedNotes,
                                onAskEngineer = { p, deep, save, carId -> vm.askRaceEngineer(p, deep, save, carId) },
                                onGenerateConcept = { p, res -> vm.generateConceptCar(p, res) },
                                onDeleteNote = { vm.deleteSavedNote(it) }
                            )
                            AppTab.SETTINGS -> SettingsScreen(
                                profile = profile,
                                userEmail = userEmail,
                                onUpdateControlMode = { vm.updateSettings(controlMode = it) },
                                onUpdateScale = { vm.updateSettings(controlScale = it) },
                                onUpdateOpacity = { vm.updateSettings(controlOpacity = it) },
                                onToggleSound = { vm.updateSettings(soundEnabled = it) },
                                onToggleMusic = { vm.updateSettings(musicEnabled = it) },
                                onToggleHaptics = { vm.updateSettings(hapticsEnabled = it) },
                                onToggleFullscreen = onToggleFullscreen,
                                onSignOut = { signOutUser(credentialManager, scope) }
                            )
                        }
                    }
                }
            }
        }
    }
}
