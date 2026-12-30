package com.example

import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Resources
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.core.ai.VisionMode
import com.example.core.common.UiState
import com.example.core.common.createLocalizedContext
import com.example.core.common.isCurrentlyOnline
import com.example.core.common.observeNetworkOnline
import com.example.core.database.OFFLINE_LOCAL_USER_ID
import com.example.core.database.PreferencesManager
import com.example.core.database.UserSettingsState
import com.example.core.database.defaultOfflineGuestProfile
import com.example.core.designsystem.BasketMotionTheme
import com.example.core.designsystem.CarbonSurface
import com.example.core.designsystem.CharcoalElevated
import com.example.core.designsystem.CourtGold
import com.example.core.designsystem.ErrorBanner
import com.example.core.designsystem.ObsidianBg
import com.example.core.designsystem.OfflineCloudUnavailableCard
import com.example.core.designsystem.OfflineModeBanner
import com.example.core.designsystem.TextPrimary
import com.example.core.designsystem.TextSecondary
import com.example.core.navigation.AppRoute
import com.example.core.security.configureAppCheck
import com.example.data.repository.AiCoachRepository
import com.example.data.repository.AuthManager
import com.example.data.repository.PlayerRepository
import com.example.data.repository.SocialRepository
import com.example.data.repository.TrainingRepository
import com.example.data.repository.authStateFlow
import com.example.domain.model.PlayerProfile
import com.example.feature.auth.AuthProfileViewModel
import com.example.feature.auth.LoginScreen
import com.example.feature.auth.OnboardingScreen
import com.example.feature.auth.RegistrationProfileScreen
import com.example.feature.auth.SplashScreen
import com.example.core.camera.PoseReplayStore
import com.example.feature.camera.AiCameraScreen
import com.example.feature.camera.FrameScrubberScreen
import com.example.feature.camera.VisionViewModel
import com.example.data.repository.SkillCoachMode
import com.example.feature.coach.AiCoachScreen
import com.example.feature.coach.AiCoachViewModel
import com.example.feature.coach.SkillCoachScreen
import com.example.feature.coach.SkillCoachViewModel
import com.example.feature.dashboard.DashboardBundle
import com.example.feature.dashboard.DashboardViewModel
import com.example.feature.dashboard.HomeDashboardScreen
import com.example.feature.dribbling.DribblingAnalysisScreen
import com.example.feature.moves.AdvancedMovesScreen
import com.example.feature.profile.PlayerProfileScreen
import com.example.feature.settings.SettingsScreen
import com.example.feature.settings.SettingsViewModel
import com.example.feature.shooting.ShootingAnalysisScreen
import com.example.feature.shooting.ShootingCoachScreen
import com.example.feature.shooting.ShootingCoachViewModel
import com.example.core.social.resolveContestPlayerName
import com.example.feature.social.ChallengesScreen
import com.example.feature.social.CompeteHubScreen
import com.example.feature.social.FriendsScreen
import com.example.feature.social.HeadToHeadArenaScreen
import com.example.feature.social.LeaderboardsScreen
import com.example.feature.social.SocialViewModel
import com.example.feature.social.TeamsScreen
import com.example.feature.statistics.StatisticsScreen
import com.example.feature.training.ElitePlayersScreen
import com.example.feature.training.PersonalTrainScreen
import com.example.feature.training.PersonalTrainViewModel
import com.example.feature.training.TrainingDashboardScreen
import com.example.feature.training.TrainingProgramsScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

private class LocalizedActivityContext(
    baseActivity: Context,
    private val localizedResources: Resources
) : ContextWrapper(baseActivity) {
    override fun getResources(): Resources = localizedResources
    override fun getAssets(): AssetManager = localizedResources.assets
}

private data class NavTabItem(
    val route: AppRoute,
    val labelRes: Int,
    val icon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must configure Firebase App Check before Firebase.ai / Firestore calls.
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            BasketMotionTheme {
                val appContext = applicationContext
                val preferencesManager = remember(appContext) { PreferencesManager(appContext) }
                val playerRepository = remember(appContext) { PlayerRepository(appContext) }
                val trainingRepository = remember(appContext) { TrainingRepository(appContext) }
                val socialRepository = remember(appContext) { SocialRepository(appContext) }
                val aiCoachRepository = remember { AiCoachRepository() }

                val settingsViewModel: SettingsViewModel = viewModel(
                    key = "global_settings",
                    factory = viewModelFactory {
                        initializer { SettingsViewModel(preferencesManager, playerRepository) }
                    }
                )
                val settings by settingsViewModel.settingsState.collectAsStateWithLifecycle()
                val settingsStatus by settingsViewModel.statusMessage.collectAsStateWithLifecycle()

                val localizedResContext = remember(settings.language) {
                    this@MainActivity.createLocalizedContext(settings.language)
                }
                val localizedActivityContext = remember(localizedResContext) {
                    LocalizedActivityContext(this@MainActivity, localizedResContext.resources)
                }

                CompositionLocalProvider(
                    LocalContext provides localizedActivityContext,
                    LocalConfiguration provides localizedResContext.resources.configuration,
                    LocalLayoutDirection provides settings.language.layoutDirection
                ) {
                    BasketMotionRootApp(
                        settings = settings,
                        settingsStatus = settingsStatus,
                        settingsViewModel = settingsViewModel,
                        playerRepository = playerRepository,
                        trainingRepository = trainingRepository,
                        socialRepository = socialRepository,
                        aiCoachRepository = aiCoachRepository
                    )
                }
            }
        }
    }
}

@Composable
private fun BasketMotionRootApp(
    settings: UserSettingsState,
    settingsStatus: String?,
    settingsViewModel: SettingsViewModel,
    playerRepository: PlayerRepository,
    trainingRepository: TrainingRepository,
    socialRepository: SocialRepository,
    aiCoachRepository: AiCoachRepository
) {
    var splashCompleted by rememberSaveable { mutableStateOf(false) }

    if (!splashCompleted) {
        SplashScreen(onFinished = { splashCompleted = true })
        return
    }

    val currentUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val isDeviceOnline by remember(context.applicationContext) {
        observeNetworkOnline(context.applicationContext)
    }.collectAsStateWithLifecycle(initialValue = remember(context.applicationContext) { context.applicationContext.isCurrentlyOnline() })

    LaunchedEffect(currentUser) {
        if (currentUser != null && settings.offlineGuestActive) {
            settingsViewModel.setOfflineGuestActive(false)
        }
    }

    when {
        !settings.onboardingCompleted -> {
            OnboardingScreen(
                onFinishOnboarding = { settingsViewModel.setOnboardingCompleted(true) }
            )
        }

        currentUser == null && settings.offlineGuestActive -> {
            val guestProfile = settings.cachedProfile ?: defaultOfflineGuestProfile()
            val guestProfileState = UiState.Success<PlayerProfile?>(guestProfile)
            key(OFFLINE_LOCAL_USER_ID) {
                AuthenticatedBasketMotionShell(
                    uid = OFFLINE_LOCAL_USER_ID,
                    profile = guestProfile,
                    profileState = guestProfileState,
                    isSavingProfile = false,
                    isGuestOffline = true,
                    isDeviceOnline = isDeviceOnline,
                    settings = settings,
                    settingsStatus = settingsStatus,
                    settingsViewModel = settingsViewModel,
                    authProfileVm = null,
                    playerRepository = playerRepository,
                    trainingRepository = trainingRepository,
                    socialRepository = socialRepository,
                    aiCoachRepository = aiCoachRepository,
                    onSignOut = {
                        settingsViewModel.setOfflineGuestActive(false)
                    },
                    onDeleteAccount = {}
                )
            }
        }

        currentUser == null -> {
            LoginScreen(
                onAuthSuccess = {},
                onContinueOffline = { settingsViewModel.setOfflineGuestActive(true) },
                onReplayOnboarding = { settingsViewModel.setOnboardingCompleted(false) }
            )
        }

        else -> {
            val uid = currentUser!!.uid
            key(uid) {
                val authProfileVm: AuthProfileViewModel = viewModel(
                    key = "auth_profile_$uid",
                    factory = viewModelFactory {
                        initializer { AuthProfileViewModel(playerRepository, uid) }
                    }
                )
                val profileState by authProfileVm.playerProfileState.collectAsStateWithLifecycle()
                val isSavingProfile by authProfileVm.isSaving.collectAsStateWithLifecycle()
                val saveProfileError by authProfileVm.saveError.collectAsStateWithLifecycle()

                when (val pState = profileState) {
                    is UiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(ObsidianBg),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = CourtGold)
                        }
                    }

                    is UiState.Error -> {
                        val cachedFallback = settings.cachedProfile
                        if ((settings.offlineTrainingMode || !isDeviceOnline) && cachedFallback != null) {
                            AuthenticatedBasketMotionShell(
                                uid = uid,
                                profile = cachedFallback,
                                profileState = UiState.Success(cachedFallback),
                                isSavingProfile = false,
                                isGuestOffline = false,
                                isDeviceOnline = isDeviceOnline,
                                settings = settings,
                                settingsStatus = settingsStatus,
                                settingsViewModel = settingsViewModel,
                                authProfileVm = authProfileVm,
                                playerRepository = playerRepository,
                                trainingRepository = trainingRepository,
                                socialRepository = socialRepository,
                                aiCoachRepository = aiCoachRepository,
                                onSignOut = {
                                    AuthManager.signOut(credentialManager, scope)
                                },
                                onDeleteAccount = {
                                    settingsViewModel.deleteAccount {
                                        AuthManager.signOut(credentialManager, scope)
                                    }
                                }
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(ObsidianBg)
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                ErrorBanner(
                                    message = pState.message,
                                    onRetry = {
                                        AuthManager.signOut(credentialManager, scope)
                                    }
                                )
                            }
                        }
                    }

                    is UiState.Success -> {
                        val profile = pState.data
                        if (profile == null) {
                            RegistrationProfileScreen(
                                defaultName = currentUser?.displayName.orEmpty(),
                                isSaving = isSavingProfile,
                                errorMessage = saveProfileError,
                                onSaveProfile = { name, pos, lvl, hand, height, weight, goal ->
                                    authProfileVm.savePlayerProfile(
                                        displayName = name,
                                        position = pos,
                                        skillLevel = lvl,
                                        dominantHand = hand,
                                        heightCm = height,
                                        weightKg = weight,
                                        trainingGoal = goal
                                    )
                                }
                            )
                        } else {
                            LaunchedEffect(profile) {
                                settingsViewModel.cacheProfile(profile)
                            }
                            AuthenticatedBasketMotionShell(
                                uid = uid,
                                profile = profile,
                                profileState = pState,
                                isSavingProfile = isSavingProfile,
                                isGuestOffline = false,
                                isDeviceOnline = isDeviceOnline,
                                settings = settings,
                                settingsStatus = settingsStatus,
                                settingsViewModel = settingsViewModel,
                                authProfileVm = authProfileVm,
                                playerRepository = playerRepository,
                                trainingRepository = trainingRepository,
                                socialRepository = socialRepository,
                                aiCoachRepository = aiCoachRepository,
                                onSignOut = {
                                    AuthManager.signOut(credentialManager, scope)
                                },
                                onDeleteAccount = {
                                    settingsViewModel.deleteAccount {
                                        AuthManager.signOut(credentialManager, scope)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedBasketMotionShell(
    uid: String,
    profile: PlayerProfile,
    profileState: UiState<PlayerProfile?>,
    isSavingProfile: Boolean,
    isGuestOffline: Boolean,
    isDeviceOnline: Boolean,
    settings: UserSettingsState,
    settingsStatus: String?,
    settingsViewModel: SettingsViewModel,
    authProfileVm: AuthProfileViewModel?,
    playerRepository: PlayerRepository,
    trainingRepository: TrainingRepository,
    socialRepository: SocialRepository,
    aiCoachRepository: AiCoachRepository,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    val effectiveOffline = isGuestOffline || settings.offlineTrainingMode || !isDeviceOnline
    val dashboardVm: DashboardViewModel = viewModel(
        key = "dashboard_$uid",
        factory = viewModelFactory {
            initializer {
                DashboardViewModel(
                    playerRepository = playerRepository,
                    trainingRepository = trainingRepository,
                    socialRepository = socialRepository,
                    currentUserId = uid,
                    offlineModeProvider = { effectiveOffline },
                    fallbackProfileProvider = { settings.cachedProfile ?: profile },
                    isGuestOffline = isGuestOffline
                )
            }
        }
    )
    LaunchedEffect(effectiveOffline) {
        dashboardVm.setOfflineMode(effectiveOffline)
    }

    val appContext = LocalContext.current.applicationContext
    val replayStore = remember(appContext) {
        PoseReplayStore(appContext)
    }
    val visionVm: VisionViewModel = viewModel(
        key = "vision_$uid",
        factory = viewModelFactory {
            initializer {
                VisionViewModel(
                    trainingRepository = trainingRepository,
                    currentUserId = uid,
                    replayStore = replayStore,
                    isOfflineProvider = { isGuestOffline || settings.offlineTrainingMode || !isDeviceOnline },
                    initialPreferRightHand = profile.dominantHand != "Left"
                )
            }
        }
    )
    LaunchedEffect(profile.dominantHand) {
        visionVm.setPreferRightHand(profile.dominantHand != "Left")
    }
    LaunchedEffect(
        settings.activeWeeklyPlan,
        settings.workoutReminderEnabled,
        settings.workoutReminderHour,
        settings.workoutReminderMinute,
        settings.language
    ) {
        com.example.core.notifications.WorkoutReminderScheduler.sync(
            context = appContext,
            plan = settings.activeWeeklyPlan,
            enabled = settings.workoutReminderEnabled,
            hour = settings.workoutReminderHour,
            minute = settings.workoutReminderMinute,
            languageCode = settings.language.code
        )
    }
    val coachVm: AiCoachViewModel = viewModel(
        key = "coach_$uid",
        factory = viewModelFactory {
            initializer { AiCoachViewModel(aiCoachRepository, trainingRepository) }
        }
    )
    val shootingCoachVm: ShootingCoachViewModel = viewModel(
        key = "shooting_coach_$uid",
        factory = viewModelFactory {
            initializer { ShootingCoachViewModel(aiCoachRepository, trainingRepository) }
        }
    )
    val skillCoachVm: SkillCoachViewModel = viewModel(
        key = "skill_coach_$uid",
        factory = viewModelFactory {
            initializer { SkillCoachViewModel(aiCoachRepository, trainingRepository) }
        }
    )
    val personalTrainVm: PersonalTrainViewModel = viewModel(
        key = "personal_train_$uid",
        factory = viewModelFactory {
            initializer { PersonalTrainViewModel(aiCoachRepository, trainingRepository) }
        }
    )
    val socialVm: SocialViewModel? = if (!isGuestOffline) {
        viewModel(
            key = "social_$uid",
            factory = viewModelFactory {
                initializer { SocialViewModel(playerRepository, socialRepository, uid) }
            }
        )
    } else {
        null
    }

    val dashboardState by dashboardVm.uiState.collectAsStateWithLifecycle()
    val pendingSyncCount by dashboardVm.pendingSyncCount.collectAsStateWithLifecycle()
    val liveVisionState by visionVm.liveState.collectAsStateWithLifecycle()
    val useFrontCamera by visionVm.useFrontCamera.collectAsStateWithLifecycle()
    val preferRightHand by visionVm.preferRightHand.collectAsStateWithLifecycle()
    val shotClockPreset by visionVm.shotClockPreset.collectAsStateWithLifecycle()
    val recordedFrameCount by visionVm.recordedFrameCount.collectAsStateWithLifecycle()
    val isSavingSession by visionVm.isSaving.collectAsStateWithLifecycle()
    val saveSessionFeedback by visionVm.saveFeedback.collectAsStateWithLifecycle()
    val lastSavedSessionId by visionVm.lastSavedSessionId.collectAsStateWithLifecycle()
    var recordedReplayIds by remember(replayStore) { mutableStateOf(emptySet<String>()) }
    var recordedReplays by remember(replayStore) { mutableStateOf<List<com.example.core.ai.RecordedSessionReplay>>(emptyList()) }

    val coachMessages by coachVm.messages.collectAsStateWithLifecycle()
    val coachChatState by coachVm.chatState.collectAsStateWithLifecycle()
    val coachStreamingDraft by coachVm.streamingDraft.collectAsStateWithLifecycle()
    val coachPlanState by coachVm.planState.collectAsStateWithLifecycle()

    val shootingReportState by shootingCoachVm.reportState.collectAsStateWithLifecycle()
    val shootingProgressChars by shootingCoachVm.progressChars.collectAsStateWithLifecycle()
    val shootingSaveStatus by shootingCoachVm.saveStatus.collectAsStateWithLifecycle()
    val shootingFollowUpMessages by shootingCoachVm.followUpMessages.collectAsStateWithLifecycle()
    val shootingFollowUpState by shootingCoachVm.followUpState.collectAsStateWithLifecycle()
    val shootingStreamingFollowUp by shootingCoachVm.streamingFollowUp.collectAsStateWithLifecycle()

    val skillReportState by skillCoachVm.reportState.collectAsStateWithLifecycle()
    val skillProgressChars by skillCoachVm.progressChars.collectAsStateWithLifecycle()
    val skillSaveStatus by skillCoachVm.saveStatus.collectAsStateWithLifecycle()
    val skillFollowUpMessages by skillCoachVm.followUpMessages.collectAsStateWithLifecycle()
    val skillFollowUpState by skillCoachVm.followUpState.collectAsStateWithLifecycle()
    val skillStreamingFollowUp by skillCoachVm.streamingFollowUp.collectAsStateWithLifecycle()

    val personalPlanState by personalTrainVm.planState.collectAsStateWithLifecycle()
    val personalProgressChars by personalTrainVm.progressChars.collectAsStateWithLifecycle()
    val personalSaveStatus by personalTrainVm.saveStatus.collectAsStateWithLifecycle()

    val socialState: UiState<com.example.feature.social.SocialBundle> = if (socialVm != null && !effectiveOffline) {
        socialVm.uiState.collectAsStateWithLifecycle().value
    } else {
        UiState.Loading
    }
    val socialFeedback: String? = socialVm?.feedbackMessage?.collectAsStateWithLifecycle()?.value

    val sessions = (dashboardState as? UiState.Success<DashboardBundle>)?.data?.sessions.orEmpty()
    val exerciseHistory = (dashboardState as? UiState.Success<DashboardBundle>)?.data?.exerciseHistory.orEmpty()
    val aiAnalyses = (dashboardState as? UiState.Success<DashboardBundle>)?.data?.aiAnalyses.orEmpty()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isCameraRoute = currentDestination?.hasRoute<AppRoute.AiCamera>() == true
    LaunchedEffect(replayStore, lastSavedSessionId, currentDestination) {
        recordedReplayIds = replayStore.listRecordedSessionIds()
        recordedReplays = replayStore.listAllReplays()
    }

    val tabs = listOf(
        NavTabItem(AppRoute.HomeDashboard, R.string.nav_home, Icons.Filled.Home, "nav_home"),
        NavTabItem(AppRoute.TrainingDashboard, R.string.nav_train, Icons.Filled.FitnessCenter, "nav_train"),
        NavTabItem(AppRoute.AiCamera(), R.string.nav_vision, Icons.Filled.CameraAlt, "nav_vision"),
        NavTabItem(AppRoute.AiCoach, R.string.nav_coach, Icons.Filled.AutoAwesome, "nav_coach"),
        NavTabItem(AppRoute.CompeteHub, R.string.nav_compete, Icons.Filled.EmojiEvents, "nav_compete")
    )

    fun navigateTopTab(route: AppRoute) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp && !isCameraRoute

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail && !isCameraRoute) {
                    NavigationBar(containerColor = CarbonSurface) {
                        tabs.forEach { tab ->
                            val selected = when (tab.route) {
                                is AppRoute.HomeDashboard -> currentDestination?.hasRoute<AppRoute.HomeDashboard>() == true
                                is AppRoute.TrainingDashboard -> currentDestination?.hasRoute<AppRoute.TrainingDashboard>() == true
                                is AppRoute.AiCamera -> currentDestination?.hasRoute<AppRoute.AiCamera>() == true
                                is AppRoute.AiCoach -> currentDestination?.hasRoute<AppRoute.AiCoach>() == true
                                is AppRoute.CompeteHub -> currentDestination?.hasRoute<AppRoute.CompeteHub>() == true
                                else -> false
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopTab(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CourtGold,
                                    selectedTextColor = CourtGold,
                                    indicatorColor = CharcoalElevated,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = CarbonSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        tabs.forEach { tab ->
                            val selected = when (tab.route) {
                                is AppRoute.HomeDashboard -> currentDestination?.hasRoute<AppRoute.HomeDashboard>() == true
                                is AppRoute.TrainingDashboard -> currentDestination?.hasRoute<AppRoute.TrainingDashboard>() == true
                                is AppRoute.AiCamera -> currentDestination?.hasRoute<AppRoute.AiCamera>() == true
                                is AppRoute.AiCoach -> currentDestination?.hasRoute<AppRoute.AiCoach>() == true
                                is AppRoute.CompeteHub -> currentDestination?.hasRoute<AppRoute.CompeteHub>() == true
                                else -> false
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopTab(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CourtGold,
                                    selectedTextColor = CourtGold,
                                    indicatorColor = CharcoalElevated,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    OfflineModeBanner(
                        visible = !isCameraRoute && (effectiveOffline || (isDeviceOnline && pendingSyncCount > 0 && !isGuestOffline)),
                        isGuestOffline = isGuestOffline,
                        isDeviceOnline = isDeviceOnline,
                        pendingSyncCount = pendingSyncCount,
                        onActionClick = {
                            when {
                                isGuestOffline -> onSignOut()
                                isDeviceOnline && pendingSyncCount > 0 -> {
                                    settingsViewModel.setOfflineTrainingMode(false)
                                    settingsViewModel.syncPendingSessions(trainingRepository, uid)
                                }
                                isDeviceOnline -> settingsViewModel.setOfflineTrainingMode(false)
                                else -> navController.navigate(AppRoute.Settings)
                            }
                        }
                    )
                    NavHost(
                        navController = navController,
                        startDestination = AppRoute.HomeDashboard,
                        modifier = Modifier.weight(1f)
                    ) {
                    composable<AppRoute.HomeDashboard> {
                        HomeDashboardScreen(
                            state = dashboardState,
                            activePlan = settings.activeWeeklyPlan,
                            workoutReminderEnabled = settings.workoutReminderEnabled,
                            workoutReminderHour = settings.workoutReminderHour,
                            workoutReminderMinute = settings.workoutReminderMinute,
                            restTimerSeconds = settings.restTimerSeconds,
                            hapticsEnabled = settings.hapticFeedbackEnabled,
                            audioCuesEnabled = settings.audioCueEnabled,
                            onSelectRestTimerSeconds = { secs -> settingsViewModel.setRestTimerSeconds(secs) },
                            onTogglePlanDay = { idx -> settingsViewModel.toggleActivePlanDay(idx) },
                            onResetPlanWeek = { settingsViewModel.resetActivePlanWeek() },
                            onClearActivePlan = { settingsViewModel.clearActivePlan() },
                            onOpenVision = { navController.navigate(AppRoute.AiCamera()) },
                            onOpenVisionFocus = { mode, move -> navController.navigate(AppRoute.AiCamera(mode, move)) },
                            onOpenPersonalTrain = { navController.navigate(AppRoute.PersonalTrain()) },
                            onOpenElitePlayers = { navController.navigate(AppRoute.ElitePlayers) },
                            onOpenShooting = { navController.navigate(AppRoute.ShootingAnalysis) },
                            onOpenDribbling = { navController.navigate(AppRoute.DribblingAnalysis) },
                            onOpenMoves = { navController.navigate(AppRoute.AdvancedMoves) },
                            onOpenPrograms = { navController.navigate(AppRoute.TrainingPrograms) },
                            onOpenStats = { navController.navigate(AppRoute.Statistics) },
                            onOpenCoach = { navigateTopTab(AppRoute.AiCoach) },
                            onOpenChallenges = { navController.navigate(AppRoute.Challenges) },
                            onOpenProfile = { navController.navigate(AppRoute.PlayerProfile) },
                            onOpenSettings = { navController.navigate(AppRoute.Settings) }
                        )
                    }

                    composable<AppRoute.TrainingDashboard> {
                        TrainingDashboardScreen(
                            onOpenCamera = { navController.navigate(AppRoute.AiCamera()) },
                            onOpenPersonalTrain = { navController.navigate(AppRoute.PersonalTrain()) },
                            onOpenElitePlayers = { navController.navigate(AppRoute.ElitePlayers) },
                            onOpenShooting = { navController.navigate(AppRoute.ShootingAnalysis) },
                            onOpenDribbling = { navController.navigate(AppRoute.DribblingAnalysis) },
                            onOpenMoves = { navController.navigate(AppRoute.AdvancedMoves) },
                            onOpenPrograms = { navController.navigate(AppRoute.TrainingPrograms) },
                            onOpenStats = { navController.navigate(AppRoute.Statistics) }
                        )
                    }

                    composable<AppRoute.PersonalTrain> { backStackEntry ->
                        val args = backStackEntry.toRoute<AppRoute.PersonalTrain>()
                        if (effectiveOffline) {
                            OfflineCloudUnavailableCard(
                                featureTitle = stringResource(R.string.personal_train_title),
                                isGuestOffline = isGuestOffline,
                                onOpenCamera = { navController.navigate(AppRoute.AiCamera()) },
                                onSecondaryAction = { navController.navigate(AppRoute.ElitePlayers) },
                                secondaryActionLabel = stringResource(R.string.elite_players_title),
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            PersonalTrainScreen(
                                inspiredByPlayer = args.inspiredBy,
                                initialFocusCsv = args.focusCsv,
                                initialTrainMode = args.trainMode,
                                profile = profile,
                                sessions = sessions,
                                savedAnalyses = aiAnalyses,
                                activePlanTitle = settings.activeWeeklyPlan?.title,
                                planState = personalPlanState,
                                progressChars = personalProgressChars,
                                saveStatus = personalSaveStatus,
                                languageCode = settings.language.code,
                                onGeneratePlan = { req ->
                                    personalTrainVm.generatePlan(req, profile, sessions)
                                },
                                onPinPlan = { activePlan ->
                                    settingsViewModel.pinActivePlan(activePlan)
                                },
                                onLaunchCamera = { mode, move ->
                                    navController.navigate(AppRoute.AiCamera(mode, move))
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable<AppRoute.ElitePlayers> {
                        ElitePlayersScreen(
                            onTrainLikePlayer = { player ->
                                navController.navigate(
                                    AppRoute.PersonalTrain(
                                        inspiredBy = player.name,
                                        focusCsv = player.defaultFocusImprovements.joinToString(","),
                                        trainMode = player.recommendedTrainMode
                                    )
                                )
                            },
                            onLaunchVision = { mode, focusMove ->
                                navController.navigate(AppRoute.AiCamera(mode, focusMove))
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<AppRoute.AiCamera> { backStackEntry ->
                        val args = backStackEntry.toRoute<AppRoute.AiCamera>()
                        val initialMode = runCatching { VisionMode.valueOf(args.mode) }
                            .getOrDefault(VisionMode.SHOOTING)
                        LaunchedEffect(args.mode, args.focusMove) {
                            visionVm.configureSession(initialMode, args.focusMove)
                        }
                        val activeChallenge = if (args.challengeId.isNotBlank() && socialVm != null && !effectiveOffline) {
                            remember(args.challengeId, socialVm) {
                                socialVm.observeChallenge(args.challengeId)
                            }.collectAsStateWithLifecycle(initialValue = null).value
                        } else {
                            null
                        }
                        val socialBundle = (socialState as? UiState.Success)?.data
                        val opponentUid = activeChallenge?.participantUids?.firstOrNull { it != uid }
                        val opponentName = if (activeChallenge != null && opponentUid != null) {
                            resolveContestPlayerName(
                                uid = opponentUid,
                                challenge = activeChallenge,
                                currentUserId = uid,
                                currentUserName = profile.displayName,
                                discoverablePlayers = socialBundle?.discoverablePlayers.orEmpty(),
                                friendRequests = socialBundle?.friendRequests.orEmpty()
                            )
                        } else null

                        AiCameraScreen(
                            initialMode = initialMode,
                            initialFocusMove = args.focusMove,
                            liveState = liveVisionState,
                            useFrontCamera = useFrontCamera,
                            preferRightHand = preferRightHand,
                            shotClockPreset = shotClockPreset,
                            showSkeletonOverlay = settings.showSkeletonOverlay,
                            showAngleMetrics = settings.showAngleMetrics,
                            hapticsEnabled = settings.hapticFeedbackEnabled,
                            audioCuesEnabled = settings.audioCueEnabled,
                            voiceCoachEnabled = settings.voiceCoachEnabled,
                            isOffline = effectiveOffline,
                            languageCode = settings.language.code,
                            isSaving = isSavingSession,
                            saveFeedback = saveSessionFeedback,
                            onConfigure = { mode, move -> visionVm.configureSession(mode, move) },
                            onToggleCamera = { visionVm.toggleCameraFacing() },
                            onToggleDominantHand = { visionVm.toggleDominantHand() },
                            onSelectShotClockPreset = { preset -> visionVm.selectShotClockPreset(preset) },
                            onToggleHaptics = { settingsViewModel.setHaptics(it) },
                            onToggleAudioCues = { settingsViewModel.setAudioCues(it) },
                            onToggleVoiceCoach = { settingsViewModel.setVoiceCoach(it) },
                            onSynthesizeVoiceCue = { cueKey, cueText, lang ->
                                aiCoachRepository.synthesizeCoachingSpeech(cueKey, cueText, lang)
                            },
                            onReset = { visionVm.resetSession() },
                            onPoseFrame = { frame -> visionVm.onPoseFrame(frame) },
                            onSaveSession = {
                                if (args.challengeId.isNotBlank() && socialVm != null && !effectiveOffline) {
                                    val finalContestScore = com.example.core.social.computeLiveContestScore(
                                        shotsDetected = liveVisionState.shooting.shotsDetected,
                                        avgFormScore = liveVisionState.shooting.averageScore,
                                        targetReps = activeChallenge?.targetReps?.toInt() ?: 15
                                    )
                                    if (finalContestScore > 0) {
                                        socialVm.pushLiveContestScore(args.challengeId, finalContestScore)
                                    }
                                }
                                visionVm.saveCurrentSession()
                            },
                            onBack = { navController.popBackStack() },
                            activeContestTitle = activeChallenge?.title,
                            activeContestMyScore = activeChallenge?.participantScores?.get(uid)?.toInt(),
                            activeContestOpponentScore = opponentUid?.let { activeChallenge.participantScores[it]?.toInt() },
                            activeContestOpponentName = opponentName,
                            activeContestTargetReps = activeChallenge?.targetReps?.toInt() ?: 15,
                            onContestScoreChanged = if (args.challengeId.isNotBlank() && socialVm != null && !effectiveOffline) {
                                { score -> socialVm.pushLiveContestScore(args.challengeId, score) }
                            } else null,
                            recordedFrameCount = recordedFrameCount,
                            lastSavedSessionId = lastSavedSessionId,
                            onReviewReplay = { sessionId ->
                                navController.navigate(AppRoute.FrameScrubber(sessionId))
                            }
                        )
                    }

                    composable<AppRoute.FrameScrubber> { backStackEntry ->
                        val args = backStackEntry.toRoute<AppRoute.FrameScrubber>()
                        FrameScrubberScreen(
                            initialSessionId = args.sessionId,
                            replayStore = replayStore,
                            onOpenCamera = {
                                navController.navigate(AppRoute.AiCamera("SHOOTING", "Jump Shot"))
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<AppRoute.ShootingAnalysis> {
                        ShootingAnalysisScreen(
                            sessions = sessions,
                            recordedSessionIds = recordedReplayIds,
                            onStartLiveShooting = {
                                navController.navigate(AppRoute.AiCamera("SHOOTING", "Jump Shot"))
                            },
                            onOpenShootingCoach = {
                                navController.navigate(AppRoute.ShootingCoach)
                            },
                            onOpenFrameScrubber = { sessionId ->
                                navController.navigate(AppRoute.FrameScrubber(sessionId))
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<AppRoute.ShootingCoach> {
                        if (effectiveOffline) {
                            OfflineCloudUnavailableCard(
                                featureTitle = stringResource(R.string.shooting_coach_title),
                                isGuestOffline = isGuestOffline,
                                onOpenCamera = { navController.navigate(AppRoute.AiCamera("SHOOTING", "Jump Shot")) },
                                onSecondaryAction = { navController.navigate(AppRoute.TrainingPrograms) },
                                secondaryActionLabel = stringResource(R.string.home_tile_programs),
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            ShootingCoachScreen(
                                profile = profile,
                                sessions = sessions,
                                savedAnalyses = aiAnalyses,
                                reportState = shootingReportState,
                                progressChars = shootingProgressChars,
                                saveStatus = shootingSaveStatus,
                                followUpMessages = shootingFollowUpMessages,
                                followUpState = shootingFollowUpState,
                                streamingFollowUp = shootingStreamingFollowUp,
                                languageCode = settings.language.code,
                                onGenerateFeedback = { req ->
                                    shootingCoachVm.generateFeedback(req, profile, sessions)
                                },
                                onAskFollowUp = { q ->
                                    shootingCoachVm.askFollowUp(q, profile, sessions, settings.language.code)
                                },
                                onStartLiveShooting = {
                                    navController.navigate(AppRoute.AiCamera("SHOOTING", "Jump Shot"))
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable<AppRoute.SkillCoach> { backStackEntry ->
                        val args = backStackEntry.toRoute<AppRoute.SkillCoach>()
                        val mode = runCatching { SkillCoachMode.valueOf(args.mode) }
                            .getOrDefault(SkillCoachMode.DRIBBLING)
                        if (effectiveOffline) {
                            OfflineCloudUnavailableCard(
                                featureTitle = stringResource(R.string.nav_coach),
                                isGuestOffline = isGuestOffline,
                                onOpenCamera = {
                                    val camMode = if (mode == SkillCoachMode.DRIBBLING) "DRIBBLING" else "ADVANCED_MOVE"
                                    navController.navigate(AppRoute.AiCamera(camMode, args.initialFocus))
                                },
                                onSecondaryAction = { navController.navigate(AppRoute.TrainingPrograms) },
                                secondaryActionLabel = stringResource(R.string.home_tile_programs),
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            SkillCoachScreen(
                                mode = mode,
                                initialFocus = args.initialFocus,
                                profile = profile,
                                sessions = sessions,
                                savedAnalyses = aiAnalyses,
                                reportState = skillReportState,
                                progressChars = skillProgressChars,
                                saveStatus = skillSaveStatus,
                                followUpMessages = skillFollowUpMessages,
                                followUpState = skillFollowUpState,
                                streamingFollowUp = skillStreamingFollowUp,
                                languageCode = settings.language.code,
                                onModeActive = { m -> skillCoachVm.resetForMode(m) },
                                onGenerateFeedback = { req ->
                                    skillCoachVm.generateFeedback(req, profile, sessions)
                                },
                                onAskFollowUp = { q ->
                                    skillCoachVm.askFollowUp(q, mode, profile, sessions, settings.language.code)
                                },
                                onPracticeInCamera = { moveName ->
                                    val camMode = if (mode == SkillCoachMode.DRIBBLING) "DRIBBLING" else "ADVANCED_MOVE"
                                    navController.navigate(AppRoute.AiCamera(camMode, moveName))
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable<AppRoute.DribblingAnalysis> {
                        DribblingAnalysisScreen(
                            sessions = sessions,
                            recordedSessionIds = recordedReplayIds,
                            onStartLiveDribbling = {
                                navController.navigate(AppRoute.AiCamera("DRIBBLING", "Crossover"))
                            },
                            onOpenDribblingCoach = {
                                navController.navigate(AppRoute.SkillCoach("DRIBBLING", "Crossover"))
                            },
                            onOpenFrameScrubber = { sessionId ->
                                navController.navigate(AppRoute.FrameScrubber(sessionId))
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<AppRoute.AdvancedMoves> {
                        AdvancedMovesScreen(
                            onPracticeMoveInCamera = { moveName ->
                                navController.navigate(AppRoute.AiCamera("ADVANCED_MOVE", moveName))
                            },
                            onOpenMoveAiCoach = { moveName ->
                                navController.navigate(AppRoute.SkillCoach("ADVANCED_MOVE", moveName))
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<AppRoute.TrainingPrograms> {
                        TrainingProgramsScreen(
                            completedHistory = exerciseHistory,
                            onBack = { navController.popBackStack() },
                            onCompleteDrill = { progId, progTitle, cat, diff, drillTitle, mins ->
                                dashboardVm.completeProgramDrill(progId, progTitle, cat, diff, drillTitle, mins)
                            },
                            onLaunchVision = { category ->
                                val mode = when (category) {
                                    "Dribbling", "Ball Handling" -> "DRIBBLING"
                                    "Footwork" -> "ADVANCED_MOVE"
                                    else -> "SHOOTING"
                                }
                                navController.navigate(AppRoute.AiCamera(mode, category))
                            }
                        )
                    }

                    composable<AppRoute.Statistics> {
                        StatisticsScreen(
                            sessions = sessions,
                            profile = profile,
                            activePlan = settings.activeWeeklyPlan,
                            recordedSessionIds = recordedReplayIds,
                            recordedReplays = recordedReplays,
                            onOpenFrameScrubber = { sessionId ->
                                navController.navigate(AppRoute.FrameScrubber(sessionId))
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<AppRoute.AiCoach> {
                        if (effectiveOffline) {
                            OfflineCloudUnavailableCard(
                                featureTitle = stringResource(R.string.nav_coach),
                                isGuestOffline = isGuestOffline,
                                onOpenCamera = { navController.navigate(AppRoute.AiCamera()) },
                                onSecondaryAction = { navController.navigate(AppRoute.ElitePlayers) },
                                secondaryActionLabel = stringResource(R.string.elite_players_title),
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            AiCoachScreen(
                                messages = coachMessages,
                                chatState = coachChatState,
                                streamingDraft = coachStreamingDraft,
                                planState = coachPlanState,
                                profile = profile,
                                sessions = sessions,
                                languageCode = settings.language.code,
                                onSendQuestion = { q ->
                                    coachVm.sendQuestion(q, profile, sessions, settings.language.code)
                                },
                                onGeneratePlan = { override ->
                                    coachVm.generateCustomPlan(profile, sessions, settings.language.code, override)
                                },
                                onOpenShootingCoach = {
                                    navController.navigate(AppRoute.ShootingCoach)
                                },
                                onOpenDribblingCoach = {
                                    navController.navigate(AppRoute.SkillCoach("DRIBBLING", "Crossover"))
                                },
                                onOpenMovesCoach = {
                                    navController.navigate(AppRoute.SkillCoach("ADVANCED_MOVE", "Euro Step"))
                                }
                            )
                        }
                    }

                    composable<AppRoute.CompeteHub> {
                        if (effectiveOffline) {
                            OfflineCloudUnavailableCard(
                                featureTitle = stringResource(R.string.nav_compete),
                                isGuestOffline = isGuestOffline,
                                onOpenCamera = { navController.navigate(AppRoute.AiCamera()) },
                                onSecondaryAction = if (isGuestOffline) onSignOut else null,
                                secondaryActionLabel = if (isGuestOffline) stringResource(R.string.sign_in_google) else null,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            CompeteHubScreen(
                                state = socialState,
                                currentUserId = uid,
                                onOpenFriends = { navController.navigate(AppRoute.Friends) },
                                onOpenTeams = { navController.navigate(AppRoute.Teams) },
                                onOpenChallenges = { navController.navigate(AppRoute.Challenges) },
                                onOpenLeaderboards = { navController.navigate(AppRoute.Leaderboards) }
                            )
                        }
                    }

                    composable<AppRoute.Friends> {
                        if (effectiveOffline || socialVm == null) {
                            OfflineCloudUnavailableCard(
                                featureTitle = stringResource(R.string.social_friends_label),
                                isGuestOffline = isGuestOffline,
                                onOpenCamera = { navController.navigate(AppRoute.AiCamera()) },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            FriendsScreen(
                                state = socialState,
                                currentUserId = uid,
                                myProfile = profile,
                                feedbackMessage = socialFeedback,
                                onSendRequest = { target ->
                                    socialVm.sendFriendRequest(target, profile.displayName, profile.position)
                                },
                                onRespondRequest = { reqId, accept ->
                                    socialVm.respondToFriendRequest(reqId, accept)
                                },
                                onClearFeedback = { socialVm.clearFeedback() },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable<AppRoute.Teams> {
                        if (effectiveOffline || socialVm == null) {
                            OfflineCloudUnavailableCard(
                                featureTitle = stringResource(R.string.teams_title),
                                isGuestOffline = isGuestOffline,
                                onOpenCamera = { navController.navigate(AppRoute.AiCamera()) },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            TeamsScreen(
                                state = socialState,
                                feedbackMessage = socialFeedback,
                                onCreateTeam = { name, tag ->
                                    socialVm.createTeam(name, tag, profile.displayName)
                                },
                                onJoinTeamByCode = { code ->
                                    socialVm.joinTeamByCode(code, profile.displayName)
                                },
                                onClearFeedback = { socialVm.clearFeedback() },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable<AppRoute.Challenges> {
                        if (effectiveOffline || socialVm == null) {
                            OfflineCloudUnavailableCard(
                                featureTitle = stringResource(R.string.challenges_title),
                                isGuestOffline = isGuestOffline,
                                onOpenCamera = { navController.navigate(AppRoute.AiCamera()) },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            ChallengesScreen(
                                state = socialState,
                                currentUserId = uid,
                                feedbackMessage = socialFeedback,
                                onCreateChallenge = { title, mode, category, reps, format ->
                                    socialVm.createChallenge(title, mode, category, reps, profile.displayName, format)
                                },
                                onStartShootingContest = { title, reps, invitedUid, format ->
                                    socialVm.createShootingContest(
                                        title = title,
                                        targetReps = reps,
                                        creatorName = profile.displayName,
                                        invitedFriendUid = invitedUid,
                                        format = format,
                                        onCreated = { challengeId ->
                                            navController.navigate(AppRoute.HeadToHeadArena(challengeId))
                                        }
                                    )
                                },
                                onOpenArena = { challengeId ->
                                    navController.navigate(AppRoute.HeadToHeadArena(challengeId))
                                },
                                onAcceptInvite = { invite ->
                                    socialVm.markInviteRead(invite.id)
                                    val targetId = invite.referenceId
                                    if (!targetId.isNullOrBlank()) {
                                        navController.navigate(AppRoute.HeadToHeadArena(targetId))
                                    }
                                },
                                onJoinChallenge = { ch -> socialVm.joinChallenge(ch) },
                                onSubmitScore = { ch, score -> socialVm.submitChallengeScore(ch, score) },
                                onClearFeedback = { socialVm.clearFeedback() },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable<AppRoute.HeadToHeadArena> { backStackEntry ->
                        val args = backStackEntry.toRoute<AppRoute.HeadToHeadArena>()
                        if (effectiveOffline || socialVm == null) {
                            OfflineCloudUnavailableCard(
                                featureTitle = stringResource(R.string.contest_arena_title),
                                isGuestOffline = isGuestOffline,
                                onOpenCamera = { navController.navigate(AppRoute.AiCamera()) },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            val liveChallenge = remember(args.challengeId, socialVm) {
                                socialVm.observeChallenge(args.challengeId)
                            }.collectAsStateWithLifecycle(initialValue = null).value
                            HeadToHeadArenaScreen(
                                challenge = liveChallenge,
                                socialState = socialState,
                                currentUserId = uid,
                                currentUserName = profile.displayName,
                                feedbackMessage = socialFeedback,
                                onJoinContest = { ch -> socialVm.joinChallenge(ch) },
                                onShootLive = { ch ->
                                    navController.navigate(
                                        AppRoute.AiCamera(
                                            mode = "SHOOTING",
                                            focusMove = "Jump Shot",
                                            challengeId = ch.id
                                        )
                                    )
                                },
                                onInviteFriend = { ch, friend ->
                                    socialVm.inviteFriendToChallenge(
                                        challenge = ch,
                                        friendUid = friend.userId,
                                        friendName = friend.displayName,
                                        senderName = profile.displayName
                                    )
                                },
                                onSubmitScore = { ch, score -> socialVm.submitChallengeScore(ch, score) },
                                onFinalizeContest = { ch -> socialVm.finalizeContest(ch.id) },
                                onClearFeedback = { socialVm.clearFeedback() },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable<AppRoute.Leaderboards> {
                        if (effectiveOffline) {
                            OfflineCloudUnavailableCard(
                                featureTitle = stringResource(R.string.leaderboards_title),
                                isGuestOffline = isGuestOffline,
                                onOpenCamera = { navController.navigate(AppRoute.AiCamera()) },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            LeaderboardsScreen(
                                state = socialState,
                                currentUserId = uid,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable<AppRoute.PlayerProfile> {
                        PlayerProfileScreen(
                            profileState = profileState,
                            isSaving = isSavingProfile,
                            onUpdateProfile = { name, pos, lvl, hand, h, w, goal ->
                                if (isGuestOffline || authProfileVm == null) {
                                    val updated = profile.copy(
                                        displayName = name,
                                        position = pos,
                                        skillLevel = lvl,
                                        dominantHand = hand,
                                        heightCm = h.toLong(),
                                        weightKg = w.toLong(),
                                        trainingGoal = goal
                                    )
                                    settingsViewModel.cacheProfile(updated)
                                } else {
                                    authProfileVm.savePlayerProfile(name, pos, lvl, hand, h, w, goal)
                                }
                            },
                            onOpenSettings = { navController.navigate(AppRoute.Settings) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<AppRoute.Settings> {
                        SettingsScreen(
                            settings = settings,
                            statusMessage = settingsStatus,
                            onSelectLanguage = { lang -> settingsViewModel.setLanguage(lang, !effectiveOffline) },
                            onToggleSkeleton = { settingsViewModel.setSkeletonOverlay(it) },
                            onToggleAngles = { settingsViewModel.setAngleMetrics(it) },
                            onToggleHaptics = { settingsViewModel.setHaptics(it) },
                            onToggleAudioCues = { settingsViewModel.setAudioCues(it) },
                            onToggleVoiceCoach = { settingsViewModel.setVoiceCoach(it) },
                            onToggleNotifications = { settingsViewModel.setNotifications(it, !effectiveOffline) },
                            onToggleWorkoutReminder = { settingsViewModel.setWorkoutReminderEnabled(it) },
                            onSetWorkoutReminderTime = { h, m -> settingsViewModel.setWorkoutReminderTime(h, m) },
                            onSetRestTimerSeconds = { secs -> settingsViewModel.setRestTimerSeconds(secs) },
                            onTogglePublicProfile = { settingsViewModel.setPublicProfile(it, !effectiveOffline) },
                            isDeviceOnline = isDeviceOnline,
                            isGuestOffline = isGuestOffline,
                            pendingSyncCount = pendingSyncCount,
                            onToggleOfflineMode = { enabled -> settingsViewModel.setOfflineTrainingMode(enabled) },
                            onSyncPendingSessions = {
                                settingsViewModel.syncPendingSessions(trainingRepository, uid)
                            },
                            onSignOut = onSignOut,
                            onDeleteAccount = onDeleteAccount,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    }
                }
            }
        }
    }
}
