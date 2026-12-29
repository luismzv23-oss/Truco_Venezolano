package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Scoreboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Scoreboard
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.AuthScreen
import com.example.auth.findActivity
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOut
import com.example.data.AppSettings
import com.example.data.GuestLocalStore
import com.example.data.SettingsStore
import com.example.data.TrucoRepository
import com.example.notifications.TurnNotifier
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.PlayScreen
import com.example.ui.screens.RoomTableScreen
import com.example.ui.screens.RulesScreen
import com.example.ui.screens.ScoreboardScreen
import com.example.audio.TrucoSoundEffect
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.StoreScreen
import com.example.ui.theme.TrucoCriolloTheme
import com.example.viewmodel.TrucoViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

object AppRoutes {
    const val SCOREBOARD = "scoreboard"
    const val PLAY = "play"
    const val HISTORY = "history"
    const val STATS = "stats"
    const val SETTINGS = "settings"
    const val RULES = "rules"
    const val ROOM = "room"
    const val STORE = "store"
}

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val mainTabs = listOf(
    NavTab(AppRoutes.SCOREBOARD, R.string.nav_scoreboard, Icons.Rounded.Scoreboard, Icons.Outlined.Scoreboard, "nav_scoreboard"),
    NavTab(AppRoutes.PLAY, R.string.nav_play, Icons.Rounded.Casino, Icons.Outlined.Casino, "nav_play"),
    NavTab(AppRoutes.HISTORY, R.string.nav_history, Icons.Rounded.History, Icons.Outlined.History, "nav_history"),
    NavTab(AppRoutes.STATS, R.string.nav_stats, Icons.Rounded.Insights, Icons.Outlined.Insights, "nav_stats"),
    NavTab(AppRoutes.SETTINGS, R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        TurnNotifier.ensureChannel(this)
        setContent {
            val settingsStore = remember { SettingsStore(applicationContext) }
            val appSettings by settingsStore.settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettings())

            TrucoCriolloTheme(themeMode = appSettings.themeMode) {
                AppContent(settingsStore = settingsStore)
            }
        }
    }
}

@Composable
private fun AppContent(settingsStore: SettingsStore) {
    val context = LocalContext.current
    val isFirebaseReady = remember(context) { FirebaseApp.getApps(context).isNotEmpty() }
    var currentUser by remember {
        mutableStateOf(if (isFirebaseReady) Firebase.auth.currentUser else null)
    }
    var isGuestMode by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(isFirebaseReady) {
        if (!isFirebaseReady) return@DisposableEffect onDispose {}
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                isGuestMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    when {
        user != null -> {
            val uid = user.uid
            key(uid) {
                AuthenticatedApp(
                    currentUserId = uid,
                    userName = user.displayName ?: "Jugador Criollo",
                    userEmail = user.email ?: "",
                    isGuest = false,
                    settingsStore = settingsStore,
                    onExitGuest = {},
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                )
            }
        }
        isGuestMode -> {
            key("guest") {
                AuthenticatedApp(
                    currentUserId = "guest",
                    userName = "Invitado Criollo",
                    userEmail = "",
                    isGuest = true,
                    settingsStore = settingsStore,
                    onExitGuest = { isGuestMode = false },
                    onAuthSuccess = {
                        currentUser = Firebase.auth.currentUser
                        isGuestMode = false
                    }
                )
            }
        }
        else -> {
            AuthScreen(
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    isGuestMode = false
                },
                onContinueAsGuest = { isGuestMode = true }
            )
        }
    }
}

@Composable
private fun AuthenticatedApp(
    currentUserId: String,
    userName: String,
    userEmail: String,
    isGuest: Boolean,
    settingsStore: SettingsStore,
    onExitGuest: () -> Unit,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    val credentialManager = remember(activity, context) { CredentialManager.create(activity ?: context) }
    val snackbarHostState = remember { SnackbarHostState() }
    var isGoogleSignInInFlight by remember { mutableStateOf(false) }

    val trucoVm: TrucoViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val repo = if (isGuest) {
                    null
                } else {
                    val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                    TrucoRepository(db)
                }
                TrucoViewModel(
                    repository = repo,
                    guestStore = GuestLocalStore(app.applicationContext),
                    settingsStore = settingsStore,
                    appContext = app.applicationContext,
                    currentUserId = currentUserId,
                    currentUserName = userName,
                    isGuest = isGuest
                )
            }
        }
    )

    val requestGoogleSignIn: () -> Unit = {
        if (!isGoogleSignInInFlight) {
            isGoogleSignInInFlight = true
            onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    isGoogleSignInInFlight = false
                    onAuthSuccess()
                },
                onAuthError = { msg ->
                    isGoogleSignInInFlight = false
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            message = msg,
                            duration = SnackbarDuration.Long
                        )
                    }
                },
                scope = scope,
                onAuthCancelled = {
                    isGoogleSignInInFlight = false
                }
            )
        }
    }

    val settings by trucoVm.settings.collectAsStateWithLifecycle()
    val botMemory by trucoVm.botMemory.collectAsStateWithLifecycle()
    val economy by trucoVm.economy.collectAsStateWithLifecycle()
    val isAdPreviewLoading by trucoVm.isAdPreviewLoading.collectAsStateWithLifecycle()
    val scoreboard by trucoVm.scoreboard.collectAsStateWithLifecycle()
    val botGame by trucoVm.botGame.collectAsStateWithLifecycle()
    val profileState by trucoVm.profileState.collectAsStateWithLifecycle()
    val matchesState by trucoVm.matchesState.collectAsStateWithLifecycle()
    val playersState by trucoVm.playersState.collectAsStateWithLifecycle()
    val waitingRoomsState by trucoVm.waitingRoomsState.collectAsStateWithLifecycle()
    val myRoomsState by trucoVm.myRoomsState.collectAsStateWithLifecycle()
    val activeRoom by trucoVm.activeRoom.collectAsStateWithLifecycle()
    val myOnlineHand by trucoVm.myOnlineHand.collectAsStateWithLifecycle()
    val roomMessages by trucoVm.roomMessages.collectAsStateWithLifecycle()
    val teamSignals by trucoVm.teamSignals.collectAsStateWithLifecycle()
    val toastMessage by trucoVm.toastMessage.collectAsStateWithLifecycle()

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            trucoVm.clearToast()
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppRoutes.SCOREBOARD
    val showTopLevelNav = mainTabs.any { it.route == currentRoute }
    var storeInitialTab by rememberSaveable { androidx.compose.runtime.mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val onTableRoute = currentRoute == AppRoutes.PLAY || currentRoute == AppRoutes.ROOM

    LaunchedEffect(onTableRoute, settings.soundEnabled, settings.ambienceEnabled) {
        trucoVm.updateAmbiencePlaying(onTableRoute)
    }

    DisposableEffect(lifecycleOwner, onTableRoute) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> trucoVm.updateAmbiencePlaying(onTableRoute)
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> trucoVm.updateAmbiencePlaying(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showTopLevelNav && !useRail) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        navController.navigate(tab.route) {
                                            popUpTo(AppRoutes.SCOREBOARD) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (showTopLevelNav && useRail) {
                    NavigationRail {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        navController.navigate(tab.route) {
                                            popUpTo(AppRoutes.SCOREBOARD) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = AppRoutes.SCOREBOARD
                    ) {
                        composable(AppRoutes.SCOREBOARD) {
                            ScoreboardScreen(
                                state = scoreboard,
                                hapticsEnabled = settings.hapticsEnabled,
                                onAddPoints = trucoVm::addPoints,
                                onAddFaltaEnvido = trucoVm::addFaltaEnvido,
                                onUndo = trucoVm::undoLastScore,
                                onReset = trucoVm::resetScoreboard,
                                onSaveMatch = trucoVm::saveCurrentScoreboardMatch,
                                onUpdateConfig = trucoVm::updateScoreboardConfig,
                                onOpenRules = { navController.navigate(AppRoutes.RULES) }
                            )
                        }
                        composable(AppRoutes.PLAY) {
                            PlayScreen(
                                botGame = botGame,
                                waitingRoomsState = waitingRoomsState,
                                myRoomsState = myRoomsState,
                                currentUserId = currentUserId,
                                isGuest = isGuest,
                                defaultPlayerCount = settings.defaultPlayerCount,
                                defaultTargetScore = settings.defaultTargetScore,
                                defaultWithFlor = settings.withFlor,
                                soundEnabled = settings.soundEnabled,
                                hapticsEnabled = settings.hapticsEnabled,
                                goldBalance = economy.gold,
                                hasStoreReward = economy.hasClaimableReward,
                                isVip = economy.vipActive,
                                tournamentsWon = economy.tournamentsWon,
                                activeTournament = economy.activeTournament,
                                tableSkin = economy.tableSkin,
                                equippedPhrases = economy.equippedPhrases,
                                onOpenStore = {
                                    storeInitialTab = 0
                                    navController.navigate(AppRoutes.STORE)
                                },
                                onOpenVip = {
                                    storeInitialTab = 1
                                    navController.navigate(AppRoutes.STORE)
                                },
                                onStartTournament = trucoVm::startTournament,
                                onDismissTournament = trucoVm::dismissTournament,
                                onToggleSound = trucoVm::toggleSound,
                                onPlayCard = trucoVm::userPlayCard,
                                onCallChant = trucoVm::userCallChant,
                                onRespondBotCall = trucoVm::userRespondBotCall,
                                onRaiseBotCall = trucoVm::userRaiseBotCall,
                                onSendBotSignal = trucoVm::userSendBotSignal,
                                onSendBotReaction = trucoVm::userSendBotReaction,
                                onFoldBotHand = trucoVm::userFoldBotHand,
                                onNextBotHand = trucoVm::dealNextBotHand,
                                onNewBotMatch = { trucoVm.startNewBotMatch() },
                                onSaveBotMatch = trucoVm::saveBotMatch,
                                onCreateRoom = { maxP, target, flor ->
                                    trucoVm.createOnlineRoom(maxP, target, flor) {
                                        navController.navigate(AppRoutes.ROOM)
                                    }
                                },
                                onJoinRoom = { room ->
                                    trucoVm.joinOnlineRoom(room) {
                                        navController.navigate(AppRoutes.ROOM)
                                    }
                                },
                                onJoinByCode = { code ->
                                    trucoVm.joinOnlineRoomByCode(code) {
                                        navController.navigate(AppRoutes.ROOM)
                                    }
                                },
                                onOpenRoom = { roomId ->
                                    trucoVm.openRoom(roomId)
                                    navController.navigate(AppRoutes.ROOM)
                                },
                                onRequestGoogleSignIn = requestGoogleSignIn,
                                onOpenRules = { navController.navigate(AppRoutes.RULES) }
                            )
                        }
                        composable(AppRoutes.HISTORY) {
                            HistoryScreen(
                                matchesState = matchesState,
                                onDeleteMatch = trucoVm::deleteMatch
                            )
                        }
                        composable(AppRoutes.STATS) {
                            StatsScreen(
                                profileState = profileState,
                                matchesState = matchesState,
                                playersState = playersState
                            )
                        }
                        composable(AppRoutes.SETTINGS) {
                            SettingsScreen(
                                settings = settings,
                                botMemory = botMemory,
                                userName = userName,
                                userEmail = userEmail,
                                isGuest = isGuest,
                                onThemeModeChange = trucoVm::setThemeMode,
                                onDefaultTargetChange = trucoVm::setDefaultTargetScore,
                                onDefaultPlayersChange = trucoVm::setDefaultPlayerCount,
                                onWithFlorChange = trucoVm::setWithFlor,
                                onNotificationsChange = trucoVm::setNotificationsEnabled,
                                onHapticsChange = trucoVm::setHapticsEnabled,
                                onSoundChange = trucoVm::setSoundEnabled,
                                onAmbienceChange = trucoVm::setAmbienceEnabled,
                                onTestSound = trucoVm::testSound,
                                onResetBotMemory = trucoVm::resetBotMemory,
                                goldBalance = economy.gold,
                                passLevel = economy.passLevel,
                                hasStoreReward = economy.hasClaimableReward,
                                isVip = economy.vipActive,
                                vipBonusReady = economy.canClaimVipDailyBonus(),
                                onOpenStore = {
                                    storeInitialTab = 0
                                    navController.navigate(AppRoutes.STORE)
                                },
                                onOpenVip = {
                                    storeInitialTab = 1
                                    navController.navigate(AppRoutes.STORE)
                                },
                                onOpenRules = { navController.navigate(AppRoutes.RULES) },
                                onRequestGoogleSignIn = requestGoogleSignIn,
                                onSignOut = {
                                    trucoVm.closeRoom()
                                    if (isGuest) {
                                        onExitGuest()
                                    } else {
                                        signOut(credentialManager, scope)
                                    }
                                }
                            )
                        }
                        composable(AppRoutes.RULES) {
                            RulesScreen(onBack = { navController.popBackStack() })
                        }
                        composable(AppRoutes.STORE) {
                            StoreScreen(
                                economy = economy,
                                billingCatalog = trucoVm.billingCatalog,
                                isBillingSandbox = trucoVm.isBillingSandbox,
                                isAdLoading = isAdPreviewLoading,
                                onBuyOrEquip = trucoVm::buyOrEquipCosmetic,
                                onSpinRoulette = trucoVm::spinRoulette,
                                onClaimBonusChest = trucoVm::claimBonusGoldChest,
                                onClaimStreak = trucoVm::claimDailyStreak,
                                onClaimMission = trucoVm::claimMission,
                                onClaimPassReward = trucoVm::claimPassReward,
                                onClaimVipDailyBonus = trucoVm::claimVipDailyBonus,
                                onPurchaseProduct = trucoVm::purchaseStoreProduct,
                                onSectorTick = { trucoVm.playSound(TrucoSoundEffect.TIMER_TICK) },
                                onWinSound = { trucoVm.playSound(TrucoSoundEffect.MATCH_WIN) },
                                onBack = { navController.popBackStack() },
                                initialTab = storeInitialTab
                            )
                        }
                        composable(AppRoutes.ROOM) {
                            RoomTableScreen(
                                room = activeRoom,
                                myHand = myOnlineHand,
                                messages = roomMessages,
                                teamSignals = teamSignals,
                                currentUserId = currentUserId,
                                soundEnabled = settings.soundEnabled,
                                tableSkin = economy.tableSkin,
                                equippedPhrases = economy.equippedPhrases,
                                onToggleSound = trucoVm::toggleSound,
                                onTimerTick = { trucoVm.playSound(TrucoSoundEffect.TIMER_TICK) },
                                onDealHand = trucoVm::dealOnlineHand,
                                onPlayCard = trucoVm::playOnlineCard,
                                onCallChant = trucoVm::sendOnlineChant,
                                onRespondChant = trucoVm::respondOnlineChant,
                                onRaiseChant = trucoVm::raiseOnlineChant,
                                onRetryShowdown = trucoVm::retryOnlineShowdown,
                                onFold = trucoVm::foldOnlineHand,
                                onSendChat = trucoVm::sendChat,
                                onSendQuickReaction = trucoVm::sendQuickReaction,
                                onSendTeamSignal = trucoVm::sendTeamSignal,
                                onTurnTimeout = trucoVm::handleOnlineTurnTimeout,
                                onBack = {
                                    trucoVm.closeRoom()
                                    navController.popBackStack()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
