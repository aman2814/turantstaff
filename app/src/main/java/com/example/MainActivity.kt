package com.example

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.FirestoreProvider
import com.example.data.ShiftBuddyRepository
import com.example.data.attemptAutoSignIn
import com.example.data.authStateFlow
import com.example.data.signOutUser
import com.example.localization.LanguagePreferenceStore
import com.example.localization.LocalAppLanguage
import com.example.localization.LocalStrings
import com.example.localization.getStringsFor
import com.example.model.CuratedJobsFeed
import com.example.model.JobPosting
import com.example.model.NearbyWorkerListing
import com.example.model.ShopReview
import com.example.model.SortedApplicantItem
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.WorkerDistanceFilter
import com.example.model.WorkerFeedFilter
import com.example.model.WorkerSortOption
import com.example.ui.components.CurvedNavItem
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FilterWorkBottomSheet
import com.example.ui.components.LocationPromptDialog
import com.example.ui.components.SortWorkBottomSheet
import com.example.ui.components.TurantCurvedBottomNavBar
import com.example.ui.components.TurantStaffTopHeader
import com.example.ui.screens.ApplicantsBookingsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.LanguageSelectionScreen
import com.example.ui.screens.LanguageSwitcherDialog
import com.example.ui.screens.MobileNumberOnboardingScreen
import com.example.ui.screens.MyShopScreen
import com.example.ui.screens.NearbyWorkScreen
import com.example.ui.screens.RoleSelectionScreen
import com.example.ui.screens.ShopJobDetailScreen
import com.example.ui.screens.TurantMascotSplash
import com.example.ui.screens.UrgentAndMyShiftsScreen
import com.example.ui.screens.VoicePostWorkScreen
import com.example.ui.screens.WorkerProfileAndSettingsScreen
import com.example.ui.screens.hasSavedMobileNumber
import com.example.ui.theme.PureWhiteCard
import com.example.ui.theme.ShiftBuddyTheme
import com.example.ui.theme.ShiftRoyalBlue
import com.example.util.AdMobConfig
import com.example.util.ImageCompressor
import com.example.util.LocationHelper
import com.example.viewmodel.ShiftBuddyViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AdMobConfig.initialize(applicationContext)
        ImageCompressor.initDiskCache(applicationContext)
        setContent {
            ShiftBuddyTheme {
                TurantStaffRootApp()
            }
        }
    }
}

private object WorkerRoutes {
    const val HOME = "worker_home"
    const val URGENT_SHIFTS = "worker_urgent_shifts"
    const val PROFILE_SETTINGS = "worker_profile_settings"
    const val JOB_DETAIL = "worker_job_detail/{jobId}"

    fun jobDetailRoute(jobId: String): String = "worker_job_detail/$jobId"
}

private object EmployerRoutes {
    const val POST_WORK = "employer_post_work"
    const val APPLICANTS = "employer_applicants"
    const val SHOP_SETTINGS = "employer_shop_settings"
}

@Composable
fun TurantStaffRootApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var showSplash by rememberSaveable { mutableStateOf(true) }

    val languageStore = remember(context) { LanguagePreferenceStore(context) }
    var hasSelectedLanguage by rememberSaveable { mutableStateOf(languageStore.hasSelectedLanguage()) }
    var activeLanguage by remember { mutableStateOf(languageStore.getSelectedLanguage()) }
    var showLanguageSwitcher by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val localizedStrings = remember(activeLanguage) { getStringsFor(activeLanguage) }

    CompositionLocalProvider(
        LocalStrings provides localizedStrings,
        LocalAppLanguage provides activeLanguage
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val user = currentUser
            if (user == null) {
                if (!hasSelectedLanguage) {
                    LanguageSelectionScreen(
                        initialLanguage = activeLanguage,
                        onLanguagePicked = { picked ->
                            activeLanguage = picked
                        },
                        onContinue = { chosen ->
                            activeLanguage = chosen
                            languageStore.saveSelectedLanguage(chosen)
                            hasSelectedLanguage = true
                        }
                    )
                } else {
                    AuthScreen(
                        onAuthSuccess = {},
                        onOpenLanguageSwitcher = { showLanguageSwitcher = true }
                    )
                }
            } else {
                val uid = user.uid
                key(uid) {
                    AuthenticatedTurantStaffShell(
                        currentUserId = uid,
                        authPhone = user.phoneNumber.orEmpty(),
                        isSplashVisible = showSplash,
                        onOpenLanguageSwitcher = { showLanguageSwitcher = true },
                        onLogout = {
                            signOutUser(credentialManager = credentialManager, scope = scope)
                        }
                    )
                }
            }

            if (showLanguageSwitcher) {
                LanguageSwitcherDialog(
                    currentLanguage = activeLanguage,
                    onSelectLanguage = { chosen ->
                        activeLanguage = chosen
                        languageStore.saveSelectedLanguage(chosen)
                        hasSelectedLanguage = true
                    },
                    onDismiss = { showLanguageSwitcher = false }
                )
            }

            AnimatedVisibility(
                visible = showSplash,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                TurantMascotSplash(onDismiss = { showSplash = false })
            }
        }
    }
}

@Composable
private fun AuthenticatedTurantStaffShell(
    currentUserId: String,
    authPhone: String,
    isSplashVisible: Boolean,
    onOpenLanguageSwitcher: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: ShiftBuddyViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirestoreProvider.getDatabase(app)
                ShiftBuddyViewModel(ShiftBuddyRepository(db), currentUserId)
            }
        }
    )

    val userState by viewModel.userState.collectAsStateWithLifecycle()
    val employerProfile by viewModel.employerProfileState.collectAsStateWithLifecycle()
    val workerProfile by viewModel.workerProfileState.collectAsStateWithLifecycle()
    val openJobsState by viewModel.openJobsState.collectAsStateWithLifecycle()
    val curatedFeedState by viewModel.curatedFeedState.collectAsStateWithLifecycle()
    val appliedJobIds by viewModel.appliedJobIds.collectAsStateWithLifecycle()
    val followedShopIds by viewModel.followedShopIds.collectAsStateWithLifecycle()
    val savedJobIds by viewModel.savedJobIds.collectAsStateWithLifecycle()
    val shopReviewsState by viewModel.shopReviewsState.collectAsStateWithLifecycle()
    val hasActiveFilters by viewModel.hasActiveFilters.collectAsStateWithLifecycle()
    val hasMoreJobs by viewModel.hasMoreJobs.collectAsStateWithLifecycle()
    val isLoadingMoreJobs by viewModel.isLoadingMoreJobs.collectAsStateWithLifecycle()
    val employerJobsState by viewModel.employerJobsState.collectAsStateWithLifecycle()
    val workerAppsState by viewModel.workerApplicationsState.collectAsStateWithLifecycle()
    val employerAppsState by viewModel.employerApplicationsState.collectAsStateWithLifecycle()
    val sortedEmployerApplicantsState by viewModel.sortedEmployerApplicantsState.collectAsStateWithLifecycle()
    val nearbyWorkersState by viewModel.nearbyWorkersState.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val selectedDistanceFilter by viewModel.selectedDistanceFilter.collectAsStateWithLifecycle()
    val selectedSkillsFilter by viewModel.selectedSkillsFilter.collectAsStateWithLifecycle()
    val selectedSort by viewModel.selectedSort.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val scrollToFeedTopTrigger by viewModel.scrollToFeedTopTrigger.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var pendingCapturedPhone by rememberSaveable(currentUserId) { mutableStateOf("") }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionMessage()
        }
    }

    LaunchedEffect(currentUserId) {
        viewModel.seedDemoJobsOnce(context, authPhone)
    }

    when (val uState = userState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ShiftRoyalBlue)
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateCard(
                    title = "Account Sync Error",
                    subtitle = uState.message
                )
            }
        }
        is UiState.Success -> {
            val userProfile = uState.data
            val resolvedAuthPhone = authPhone.takeIf { hasSavedMobileNumber(it) } ?: pendingCapturedPhone
            if (userProfile == null) {
                if (!hasSavedMobileNumber(resolvedAuthPhone)) {
                    MobileNumberOnboardingScreen(
                        isBusy = false,
                        onSaveMobile = { formatted -> pendingCapturedPhone = formatted },
                        onLogout = onLogout,
                        onOpenLanguageSwitcher = onOpenLanguageSwitcher
                    )
                } else {
                    RoleSelectionScreen(
                        isBusy = isBusy,
                        initialPhone = resolvedAuthPhone,
                        onCreateProfile = { name, phone, role, area ->
                            viewModel.createUserProfile(name, phone, role, area)
                        },
                        onOpenLanguageSwitcher = onOpenLanguageSwitcher
                    )
                }
            } else if (!hasSavedMobileNumber(userProfile.phone)) {
                MobileNumberOnboardingScreen(
                    isBusy = isBusy,
                    onSaveMobile = { formatted -> viewModel.updateUserPhone(formatted) },
                    onLogout = onLogout,
                    onOpenLanguageSwitcher = onOpenLanguageSwitcher
                )
            } else {
                TurantThreeTabShell(
                    userProfile = userProfile,
                    employerProfile = employerProfile,
                    workerProfile = workerProfile,
                    openJobsState = openJobsState,
                    curatedFeedState = curatedFeedState,
                    appliedJobIds = appliedJobIds,
                    followedShopIds = followedShopIds,
                    savedJobIds = savedJobIds,
                    shopReviewsState = shopReviewsState,
                    hasActiveFilters = hasActiveFilters,
                    hasMoreJobs = hasMoreJobs,
                    isLoadingMoreJobs = isLoadingMoreJobs,
                    employerJobsState = employerJobsState,
                    workerAppsState = workerAppsState,
                    employerAppsState = employerAppsState,
                    sortedEmployerApplicantsState = sortedEmployerApplicantsState,
                    nearbyWorkersState = nearbyWorkersState,
                    selectedFilter = selectedFilter,
                    selectedDistanceFilter = selectedDistanceFilter,
                    selectedSkillsFilter = selectedSkillsFilter,
                    selectedSort = selectedSort,
                    searchQuery = searchQuery,
                    scrollToFeedTopTrigger = scrollToFeedTopTrigger,
                    isBusy = isBusy,
                    isSplashVisible = isSplashVisible,
                    snackbarHostState = snackbarHostState,
                    viewModel = viewModel,
                    onOpenLanguageSwitcher = onOpenLanguageSwitcher,
                    onLogout = onLogout
                )
            }
        }
    }
}

@Composable
private fun TurantThreeTabShell(
    userProfile: UserProfile,
    employerProfile: com.example.model.EmployerProfile?,
    workerProfile: com.example.model.WorkerProfile?,
    openJobsState: UiState<List<JobPosting>>,
    curatedFeedState: UiState<CuratedJobsFeed>,
    appliedJobIds: Set<String>,
    followedShopIds: Set<String>,
    savedJobIds: Set<String>,
    shopReviewsState: UiState<List<ShopReview>>,
    hasActiveFilters: Boolean,
    hasMoreJobs: Boolean,
    isLoadingMoreJobs: Boolean,
    employerJobsState: UiState<List<JobPosting>>,
    workerAppsState: UiState<List<com.example.model.JobApplication>>,
    employerAppsState: UiState<List<com.example.model.JobApplication>>,
    sortedEmployerApplicantsState: UiState<List<SortedApplicantItem>>,
    nearbyWorkersState: UiState<List<NearbyWorkerListing>>,
    selectedFilter: WorkerFeedFilter,
    selectedDistanceFilter: WorkerDistanceFilter,
    selectedSkillsFilter: Set<String>,
    selectedSort: WorkerSortOption,
    searchQuery: String,
    scrollToFeedTopTrigger: Int,
    isBusy: Boolean,
    isSplashVisible: Boolean,
    snackbarHostState: SnackbarHostState,
    viewModel: ShiftBuddyViewModel,
    onOpenLanguageSwitcher: () -> Unit,
    onLogout: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val locationScope = rememberCoroutineScope()
    var showLocationPrompt by rememberSaveable(userProfile.uid) { mutableStateOf(false) }
    var locationPromptManualMode by rememberSaveable(userProfile.uid) { mutableStateOf(false) }
    var hasTriggeredPostLoginLocation by rememberSaveable(userProfile.uid) { mutableStateOf(false) }
    var isResolvingLocation by remember { mutableStateOf(false) }

    val fetchAndSaveGpsLocation = remember(context, viewModel) {
        {
            locationScope.launch {
                isResolvingLocation = true
                val resolved = LocationHelper.fetchCurrentLocation(context)
                isResolvingLocation = false
                if (resolved != null) {
                    viewModel.updateUserLocation(
                        latitude = resolved.latitude,
                        longitude = resolved.longitude,
                        locality = resolved.locality
                    )
                    showLocationPrompt = false
                } else {
                    locationPromptManualMode = true
                    showLocationPrompt = true
                }
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchAndSaveGpsLocation()
        } else {
            locationPromptManualMode = true
            showLocationPrompt = true
        }
    }

    LaunchedEffect(isSplashVisible, userProfile.uid) {
        if (!isSplashVisible && !hasTriggeredPostLoginLocation) {
            hasTriggeredPostLoginLocation = true
            if (LocationHelper.hasLocationPermission(context)) {
                locationScope.launch {
                    val resolved = LocationHelper.fetchCurrentLocation(context)
                    if (resolved != null) {
                        viewModel.updateUserLocation(
                            latitude = resolved.latitude,
                            longitude = resolved.longitude,
                            locality = resolved.locality
                        )
                    }
                }
            } else {
                locationPromptManualMode = false
                showLocationPrompt = true
            }
        }
    }

    val activeRole = userProfile.activeRole
    val isEmployer = activeRole == "employer"

    val workerNavItems = remember(strings) {
        listOf(
            CurvedNavItem(
                label = strings.navHome,
                icon = Icons.Filled.Home,
                testTag = "nav_home"
            ),
            CurvedNavItem(
                label = strings.navUrgentShifts,
                icon = Icons.Filled.LocalFireDepartment,
                testTag = "nav_urgent_shifts"
            ),
            CurvedNavItem(
                label = strings.navProfileSettings,
                icon = Icons.Filled.Settings,
                testTag = "nav_profile_settings"
            )
        )
    }

    val employerNavItems = remember(strings) {
        listOf(
            CurvedNavItem(
                label = strings.navPostWork,
                icon = Icons.Filled.AddCircle,
                testTag = "nav_post_work"
            ),
            CurvedNavItem(
                label = strings.navApplicants,
                icon = Icons.Filled.People,
                testTag = "nav_applicants"
            ),
            CurvedNavItem(
                label = strings.navShopSettings,
                icon = Icons.Filled.Settings,
                testTag = "nav_shop_settings"
            )
        )
    }

    key(activeRole) {
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route
        val isDetailRoute = currentRoute?.startsWith("worker_job_detail") == true
        val startRoute = if (isEmployer) EmployerRoutes.POST_WORK else WorkerRoutes.HOME
        val routeList = if (isEmployer) {
            listOf(EmployerRoutes.POST_WORK, EmployerRoutes.APPLICANTS, EmployerRoutes.SHOP_SETTINGS)
        } else {
            listOf(WorkerRoutes.HOME, WorkerRoutes.URGENT_SHIFTS, WorkerRoutes.PROFILE_SETTINGS)
        }
        val selectedIndex = routeList.indexOf(currentRoute).let { if (it >= 0) it else 0 }

        var showFilterSheet by remember { mutableStateOf(false) }
        var showSortSheet by remember { mutableStateOf(false) }

        BackHandler(enabled = currentRoute != null && currentRoute != startRoute) {
            if (isDetailRoute) {
                navController.popBackStack()
            } else {
                navController.navigate(startRoute) {
                    popUpTo(startRoute) { inclusive = false }
                    launchSingleTop = true
                }
            }
        }

        val activeFilterCount = (if (selectedFilter != WorkerFeedFilter.ALL) 1 else 0) + selectedSkillsFilter.size

        if (showLocationPrompt) {
            LocationPromptDialog(
                currentLocality = userProfile.locality.ifBlank { userProfile.area },
                initialManualMode = locationPromptManualMode,
                isResolvingLocation = isResolvingLocation,
                onAllowLocation = {
                    if (LocationHelper.hasLocationPermission(context)) {
                        fetchAndSaveGpsLocation()
                    } else {
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                },
                onSelectManualArea = { selectedArea ->
                    val (lat, lng) = LocationHelper.coordinatesForLocality(selectedArea)
                    viewModel.updateUserLocation(
                        latitude = lat,
                        longitude = lng,
                        locality = selectedArea
                    )
                    showLocationPrompt = false
                },
                onDismiss = { showLocationPrompt = false }
            )
        }

        if (showFilterSheet) {
            FilterWorkBottomSheet(
                currentWorkType = selectedFilter,
                currentSkills = selectedSkillsFilter,
                onApply = { workType, skills ->
                    viewModel.applyFilters(workType, skills)
                },
                onReset = {
                    viewModel.resetFilters()
                },
                onDismiss = { showFilterSheet = false }
            )
        }

        if (showSortSheet) {
            SortWorkBottomSheet(
                currentSort = selectedSort,
                onSelectSort = viewModel::setSortOption,
                onDismiss = { showSortSheet = false }
            )
        }

        val navItems = if (isEmployer) employerNavItems else workerNavItems

        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = PureWhiteCard,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(bottom = if (isDetailRoute) 118.dp else 82.dp)
                    )
                },
                topBar = {
                    if (!isDetailRoute) {
                        if (!isEmployer) {
                            when (currentRoute) {
                                WorkerRoutes.URGENT_SHIFTS -> TurantStaffTopHeader(
                                    subtitleLabel = strings.headerUrgentShifts,
                                    onOpenLanguageSwitcher = onOpenLanguageSwitcher
                                )
                                WorkerRoutes.PROFILE_SETTINGS -> TurantStaffTopHeader(
                                    centeredWordmark = true,
                                    onOpenLanguageSwitcher = onOpenLanguageSwitcher
                                )
                                else -> TurantStaffTopHeader(
                                    onOpenLanguageSwitcher = onOpenLanguageSwitcher
                                )
                            }
                        } else {
                            val empSubtitle = when (currentRoute) {
                                EmployerRoutes.APPLICANTS -> strings.navApplicants
                                EmployerRoutes.SHOP_SETTINGS -> strings.headerMyShopMode
                                else -> strings.headerHireLocalStaff
                            }
                            TurantStaffTopHeader(
                                subtitleLabel = empSubtitle,
                                onOpenLanguageSwitcher = onOpenLanguageSwitcher
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = innerPadding.calculateTopPadding())
                ) {
                    if (!isEmployer) {
                        NavHost(
                            navController = navController,
                            startDestination = WorkerRoutes.HOME
                        ) {
                            composable(WorkerRoutes.HOME) {
                                NearbyWorkScreen(
                                    userArea = userProfile.locality.ifBlank { userProfile.area },
                                    searchQuery = searchQuery,
                                    curatedFeedState = curatedFeedState,
                                    appliedJobIds = appliedJobIds,
                                    selectedFilter = selectedFilter,
                                    selectedDistanceFilter = selectedDistanceFilter,
                                    selectedSort = selectedSort,
                                    activeFilterCount = activeFilterCount,
                                    hasActiveFilters = hasActiveFilters,
                                    isBusy = isBusy,
                                    hasMoreJobs = hasMoreJobs,
                                    isLoadingMoreJobs = isLoadingMoreJobs,
                                    scrollToTopTrigger = scrollToFeedTopTrigger,
                                    onSearchQueryChange = viewModel::setSearchQuery,
                                    onToggleWorkTypeFilter = viewModel::toggleWorkTypeFilter,
                                    onSelectDistanceFilter = viewModel::setDistanceFilter,
                                    onOpenLocationPicker = {
                                        locationPromptManualMode = false
                                        showLocationPrompt = true
                                    },
                                    onOpenFilterSheet = { showFilterSheet = true },
                                    onOpenSortSheet = { showSortSheet = true },
                                    onResetFilters = viewModel::resetFilters,
                                    onLoadMoreJobs = viewModel::loadNextJobsPage,
                                    onOpenJobDetail = { job ->
                                        navController.navigate(WorkerRoutes.jobDetailRoute(job.id)) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onApplyJob = viewModel::applyToJob
                                )
                            }
                            composable(WorkerRoutes.URGENT_SHIFTS) {
                                UrgentAndMyShiftsScreen(
                                    urgentJobsState = curatedFeedState,
                                    applicationsState = workerAppsState,
                                    appliedJobIds = appliedJobIds,
                                    isBusy = isBusy,
                                    onOpenJobDetail = { job ->
                                        navController.navigate(WorkerRoutes.jobDetailRoute(job.id)) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onApplyJob = viewModel::applyToJob,
                                    onConfirmMorningCheckIn = viewModel::confirmMorningCheckIn
                                )
                            }
                            composable(WorkerRoutes.PROFILE_SETTINGS) {
                                WorkerProfileAndSettingsScreen(
                                    user = userProfile,
                                    workerProfile = workerProfile,
                                    isBusy = isBusy,
                                    onSaveProfile = viewModel::updateWorkerProfile,
                                    onToggleAvailableToday = viewModel::toggleAvailableToday,
                                    onSwitchToEmployer = { viewModel.switchRole("employer") },
                                    onLogout = onLogout
                                )
                            }
                            composable(
                                route = WorkerRoutes.JOB_DETAIL,
                                arguments = listOf(navArgument("jobId") { type = NavType.StringType })
                            ) { backStackEntry ->
                                val targetJobId = backStackEntry.arguments?.getString("jobId").orEmpty()
                                val feed = (curatedFeedState as? UiState.Success)?.data
                                val allOpenJobs = (openJobsState as? UiState.Success)?.data.orEmpty()
                                val empJobs = (employerJobsState as? UiState.Success)?.data.orEmpty()
                                val combinedPool = remember(feed, allOpenJobs, empJobs) {
                                    buildList {
                                        feed?.allFilteredJobs?.let { addAll(it) }
                                        addAll(allOpenJobs)
                                        addAll(empJobs)
                                    }.distinctBy { it.id }
                                }
                                val targetJob = combinedPool.firstOrNull { it.id == targetJobId }
                                if (targetJob != null) {
                                    val distanceLabel = feed?.distanceKmByJobId?.get(targetJob.id)?.let { km ->
                                        "${String.format(Locale.US, "%.1f", km)} km"
                                    } ?: targetJob.distanceKm
                                    val similarJobs = remember(targetJob.id, combinedPool) {
                                        combinedPool.filter { it.id != targetJob.id }.take(8)
                                    }
                                    ShopJobDetailScreen(
                                        job = targetJob,
                                        distanceLabel = distanceLabel,
                                        similarJobs = similarJobs,
                                        isApplied = appliedJobIds.contains(targetJob.id),
                                        isFollowingShop = followedShopIds.contains(targetJob.employerId),
                                        isSavedJob = savedJobIds.contains(targetJob.id),
                                        reviewsState = shopReviewsState,
                                        isBusy = isBusy,
                                        onBack = { navController.popBackStack() },
                                        onResolveVoiceAudio = { jobToLoad ->
                                            viewModel.loadLazyJobAudioBase64(context, jobToLoad).getOrDefault("")
                                        },
                                        onToggleSaveJob = viewModel::toggleSaveJob,
                                        onToggleFollowShop = viewModel::toggleFollowShop,
                                        onSelectShopForReviews = viewModel::selectShopForReviews,
                                        onSubmitReview = viewModel::submitShopReview,
                                        onApplyJob = viewModel::applyToJob,
                                        onOpenSimilarJob = { similar ->
                                            navController.navigate(WorkerRoutes.jobDetailRoute(similar.id)) {
                                                launchSingleTop = true
                                            }
                                        }
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(20.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        EmptyStateCard(
                                            title = strings.noMatchingShiftsTitle,
                                            subtitle = strings.noMatchingShiftsAreaSubtitle
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        NavHost(
                            navController = navController,
                            startDestination = EmployerRoutes.POST_WORK
                        ) {
                            composable(EmployerRoutes.POST_WORK) {
                                VoicePostWorkScreen(
                                    user = userProfile,
                                    employerProfile = employerProfile,
                                    isBusy = isBusy,
                                    onPostWork = { phone, biz, type, photo, title, hireType, months, pay, unit, date, timing, landmark, localityOverride, payoutCycle, salarySlab, salaryNotes, weeklyOff, experienceRequired, skillsRequired, jobHighlights, aboutShop, voiceNoteBase64, voiceTranscript, voiceDurationSec ->
                                        viewModel.postJob(
                                            employerPhone = phone,
                                            businessName = biz,
                                            businessType = type,
                                            shopPhotoBase64 = photo,
                                            title = title,
                                            hireType = hireType,
                                            durationMonths = months,
                                            payAmount = pay,
                                            payUnit = unit,
                                            date = date,
                                            shiftTiming = timing,
                                            landmark = landmark,
                                            localityOverride = localityOverride,
                                            payoutCycle = payoutCycle,
                                            salarySlab = salarySlab,
                                            salaryNotes = salaryNotes,
                                            weeklyOff = weeklyOff,
                                            experienceRequired = experienceRequired,
                                            skillsRequired = skillsRequired,
                                            jobHighlights = jobHighlights,
                                            aboutShop = aboutShop,
                                            voiceNoteBase64 = voiceNoteBase64,
                                            voiceNoteTranscript = voiceTranscript,
                                            voiceNoteDurationSec = voiceDurationSec,
                                            switchToEmployeeFeed = true,
                                            onPosted = {}
                                        )
                                    }
                                )
                            }
                            composable(EmployerRoutes.APPLICANTS) {
                                ApplicantsBookingsScreen(
                                    employerArea = userProfile.locality.ifBlank { userProfile.area },
                                    employerJobsState = employerJobsState,
                                    sortedApplicantsState = sortedEmployerApplicantsState,
                                    nearbyWorkersState = nearbyWorkersState,
                                    onOpenLocationPicker = {
                                        locationPromptManualMode = false
                                        showLocationPrompt = true
                                    },
                                    onUnlockContact = viewModel::unlockApplicantContact,
                                    onMarkCompleted = viewModel::markShiftCompleted
                                )
                            }
                            composable(EmployerRoutes.SHOP_SETTINGS) {
                                val jobsCount = (employerJobsState as? UiState.Success)?.data?.size ?: 0
                                val appsCount = (employerAppsState as? UiState.Success)?.data?.size ?: 0
                                MyShopScreen(
                                    user = userProfile,
                                    employerProfile = employerProfile,
                                    postedJobsCount = jobsCount,
                                    applicantsCount = appsCount,
                                    isBusy = isBusy,
                                    onSaveShopProfile = viewModel::saveShopProfile,
                                    onSwitchToWorker = { viewModel.switchRole("worker") },
                                    onLogout = onLogout
                                )
                            }
                        }
                    }
                }
            }

            // Floating Animated Curved Cutout Bottom Navigation Bar (3 Tabs)
            if (!isDetailRoute) {
                TurantCurvedBottomNavBar(
                    items = navItems,
                    selectedIndex = selectedIndex,
                    onSelect = { index ->
                        val targetRoute = routeList[index]
                        if (currentRoute != targetRoute) {
                            navController.navigate(targetRoute) {
                                popUpTo(startRoute) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}
