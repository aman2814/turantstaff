package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.JobsPageResult
import com.example.data.ShiftBuddyRepository
import com.example.model.CuratedJobsFeed
import com.example.model.EmployerProfile
import com.example.model.JobApplication
import com.example.model.JobPosting
import com.example.model.NearbyWorkerListing
import com.example.model.ShopReview
import com.example.model.SortedApplicantItem
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.WorkerDistanceFilter
import com.example.model.WorkerFeedFilter
import com.example.model.WorkerProfile
import com.example.model.WorkerSortOption
import com.example.util.ImageCompressor
import com.example.util.LocationHelper
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class ShiftBuddyViewModel(
    private val repository: ShiftBuddyRepository,
    private val currentUserId: String
) : ViewModel() {

    private companion object {
        const val TAG = "ShiftBuddyVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }

    val userState: StateFlow<UiState<UserProfile?>> = repository.observeUser(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { emit(UiState.Error(unwrapFirestoreMessage(it, "Failed to load user profile"))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val employerProfileState: StateFlow<EmployerProfile?> = repository.observeEmployerProfile(currentUserId)
        .catch { unwrapFirestoreMessage(it, "Employer profile stream warning") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val workerProfileState: StateFlow<WorkerProfile?> = repository.observeWorkerProfile(currentUserId)
        .catch { unwrapFirestoreMessage(it, "Worker profile stream warning") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    private val _optimisticJobs = MutableStateFlow<List<JobPosting>>(emptyList())
    private val _extraPagedJobs = MutableStateFlow<List<JobPosting>>(emptyList())
    private val _justPostedJobIds = MutableStateFlow<List<String>>(emptyList())

    private var _pageOneLastSnapshot: DocumentSnapshot? = null
    private var _pagedLastSnapshot: DocumentSnapshot? = null
    private val _hasMoreJobs = MutableStateFlow(false)
    val hasMoreJobs: StateFlow<Boolean> = _hasMoreJobs.asStateFlow()

    private val _isLoadingMoreJobs = MutableStateFlow(false)
    val isLoadingMoreJobs: StateFlow<Boolean> = _isLoadingMoreJobs.asStateFlow()

    private val _scrollToFeedTopTrigger = MutableStateFlow(0)
    val scrollToFeedTopTrigger: StateFlow<Int> = _scrollToFeedTopTrigger.asStateFlow()

    val openJobsState: StateFlow<UiState<List<JobPosting>>> = combine(
        repository.observeOpenJobsPaged(currentUserId, pageSize = 15)
            .map<JobsPageResult, UiState<JobsPageResult>> { page ->
                _pageOneLastSnapshot = page.lastSnapshot
                if (_pagedLastSnapshot == null) {
                    _hasMoreJobs.value = page.hasMore
                }
                UiState.Success(page)
            }
            .catch { emit(UiState.Error(unwrapFirestoreMessage(it, "Failed to load nearby work"))) },
        _extraPagedJobs,
        _optimisticJobs
    ) { remoteState, extraPages, optimistic ->
        when (remoteState) {
            is UiState.Success -> {
                val mergedMap = LinkedHashMap<String, JobPosting>()
                optimistic.forEach { mergedMap[it.id] = it }
                remoteState.data.jobs.forEach { if (!mergedMap.containsKey(it.id)) mergedMap[it.id] = it }
                extraPages.forEach { if (!mergedMap.containsKey(it.id)) mergedMap[it.id] = it }
                UiState.Success(mergedMap.values.toList())
            }
            is UiState.Loading -> if (optimistic.isNotEmpty()) UiState.Success(optimistic) else UiState.Loading
            is UiState.Error -> if (optimistic.isNotEmpty()) UiState.Success(optimistic) else remoteState
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    fun loadNextJobsPage() {
        val cursor = _pagedLastSnapshot ?: _pageOneLastSnapshot ?: return
        if (_isLoadingMoreJobs.value || !_hasMoreJobs.value) return
        viewModelScope.launch {
            _isLoadingMoreJobs.value = true
            repository.fetchMoreOpenJobs(currentUserId, cursor, pageSize = 15)
                .onSuccess { nextPage ->
                    _pagedLastSnapshot = nextPage.lastSnapshot ?: cursor
                    _hasMoreJobs.value = nextPage.hasMore
                    if (nextPage.jobs.isNotEmpty()) {
                        val existingIds = _extraPagedJobs.value.mapTo(HashSet()) { it.id }
                        val novel = nextPage.jobs.filterNot { existingIds.contains(it.id) }
                        if (novel.isNotEmpty()) {
                            _extraPagedJobs.value = _extraPagedJobs.value + novel
                        }
                    }
                }
            _isLoadingMoreJobs.value = false
        }
    }

    suspend fun loadLazyJobAudioBase64(context: Context, job: JobPosting): Result<String> {
        return repository.fetchJobAudioBase64(context, job)
    }

    val employerJobsState: StateFlow<UiState<List<JobPosting>>> = combine(
        repository.observeEmployerJobs(currentUserId)
            .map<List<JobPosting>, UiState<List<JobPosting>>> { UiState.Success(it) }
            .catch { emit(UiState.Error(unwrapFirestoreMessage(it, "Failed to load your posted jobs"))) },
        _optimisticJobs
    ) { remoteState, optimistic ->
        when (remoteState) {
            is UiState.Success -> {
                val remoteIds = remoteState.data.mapTo(HashSet(remoteState.data.size)) { it.id }
                val pending = optimistic.filter { it.employerId == currentUserId && !remoteIds.contains(it.id) }
                UiState.Success(pending + remoteState.data)
            }
            is UiState.Loading -> if (optimistic.isNotEmpty()) UiState.Success(optimistic) else UiState.Loading
            is UiState.Error -> if (optimistic.isNotEmpty()) UiState.Success(optimistic) else remoteState
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val workerApplicationsState: StateFlow<UiState<List<JobApplication>>> =
        repository.observeWorkerApplications(currentUserId)
            .map<List<JobApplication>, UiState<List<JobApplication>>> { UiState.Success(it) }
            .catch { emit(UiState.Error(unwrapFirestoreMessage(it, "Failed to load your shifts"))) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val employerApplicationsState: StateFlow<UiState<List<JobApplication>>> =
        repository.observeEmployerApplications(currentUserId)
            .map<List<JobApplication>, UiState<List<JobApplication>>> { UiState.Success(it) }
            .catch { emit(UiState.Error(unwrapFirestoreMessage(it, "Failed to load applicants"))) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    private val availableWorkersFlow = repository.observeAvailableWorkers(currentUserId)
        .map<List<WorkerProfile>, UiState<List<WorkerProfile>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(unwrapFirestoreMessage(it, "Failed to load nearby staff"))) }

    private val _selectedFilter = MutableStateFlow(WorkerFeedFilter.ALL)
    val selectedFilter: StateFlow<WorkerFeedFilter> = _selectedFilter.asStateFlow()

    private val _selectedDistanceFilter = MutableStateFlow(WorkerDistanceFilter.NEAREST)
    val selectedDistanceFilter: StateFlow<WorkerDistanceFilter> = _selectedDistanceFilter.asStateFlow()

    private val _selectedSkillsFilter = MutableStateFlow<Set<String>>(emptySet())
    val selectedSkillsFilter: StateFlow<Set<String>> = _selectedSkillsFilter.asStateFlow()

    private val _selectedSort = MutableStateFlow(WorkerSortOption.NEAREST)
    val selectedSort: StateFlow<WorkerSortOption> = _selectedSort.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val debouncedSearchQuery = _searchQuery
        .map { it.trim() }
        .distinctUntilChanged()
        .debounce(150L)

    private val userCoordinatesFlow = userState
        .map { state ->
            val user = (state as? UiState.Success)?.data
            val areaName = user?.locality?.takeIf { it.isNotBlank() }
                ?: user?.area?.takeIf { it.isNotBlank() }
                ?: "Wellesley Ganj"
            LocationHelper.resolveCoordinates(user?.latitude, user?.longitude, areaName)
        }
        .distinctUntilChanged()

    private val filterParamsFlow = combine(
        _selectedFilter,
        _selectedDistanceFilter,
        _selectedSkillsFilter,
        _selectedSort,
        debouncedSearchQuery
    ) { workFilter, distanceFilter, skillsFilter, sortOption, query ->
        FilterParams(workFilter, distanceFilter, skillsFilter, sortOption, query)
    }

    val curatedFeedState: StateFlow<UiState<CuratedJobsFeed>> = combine(
        openJobsState,
        userCoordinatesFlow,
        filterParamsFlow,
        _justPostedJobIds
    ) { jobsState, userCoords, params, justPostedIds ->
        when (jobsState) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> jobsState
            is UiState.Success -> {
                val (userLat, userLng) = userCoords
                val distancesByJobId = HashMap<String, Double>(jobsState.data.size)
                val jobsWithComputedDistance = jobsState.data.map { job ->
                    val (jLat, jLng) = LocationHelper.resolveCoordinates(
                        latitude = job.latitude,
                        longitude = job.longitude,
                        fallbackAreaOrLandmark = job.locality.ifBlank { job.landmark }
                    )
                    val distKm = LocationHelper.calculateDistanceKm(userLat, userLng, jLat, jLng) ?: 0.8
                    distancesByJobId[job.id] = distKm
                    job.copy(distanceKm = LocationHelper.formatDistanceKm(distKm))
                }

                val sorted = filterAndSortJobs(
                    jobs = jobsWithComputedDistance,
                    distancesByJobId = distancesByJobId,
                    workFilter = params.workFilter,
                    distanceFilter = params.distanceFilter,
                    skillsFilter = params.skillsFilter,
                    sortOption = params.sortOption,
                    query = params.query
                )
                val filtered = if (justPostedIds.isEmpty()) {
                    sorted
                } else {
                    val pinnedOrder = justPostedIds.withIndex().associate { it.value to it.index }
                    val pinned = sorted.filter { pinnedOrder.containsKey(it.id) }
                        .sortedBy { pinnedOrder[it.id] ?: Int.MAX_VALUE }
                    val rest = sorted.filterNot { pinnedOrder.containsKey(it.id) }
                    pinned + rest
                }
                val urgent = filtered.filter { it.hireType == "one_day" }
                val monthly = filtered.filter {
                    it.payUnit == "per_month" || it.hireType == "fixed_month" || it.hireType == "full_time"
                }
                val monthlyIds = monthly.mapTo(HashSet()) { it.id }
                val nearby = filtered.filterNot { monthlyIds.contains(it.id) }
                UiState.Success(
                    CuratedJobsFeed(
                        allFilteredJobs = filtered,
                        urgentShifts = urgent,
                        nearbyShops = nearby,
                        monthlyJobs = monthly,
                        distanceKmByJobId = distancesByJobId
                    )
                )
            }
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val sortedEmployerApplicantsState: StateFlow<UiState<List<SortedApplicantItem>>> = combine(
        employerApplicationsState,
        userCoordinatesFlow,
        employerProfileState
    ) { appsState, userCoords, empProfile ->
        when (appsState) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> appsState
            is UiState.Success -> {
                val (empLat, empLng) = if (empProfile != null) {
                    LocationHelper.resolveCoordinates(
                        latitude = empProfile.latitude,
                        longitude = empProfile.longitude,
                        fallbackAreaOrLandmark = empProfile.locality.ifBlank { empProfile.landmark }
                    )
                } else {
                    userCoords
                }
                val sorted = appsState.data.map { app ->
                    val (wLat, wLng) = LocationHelper.resolveCoordinates(
                        latitude = app.workerLatitude,
                        longitude = app.workerLongitude,
                        fallbackAreaOrLandmark = app.workerLocality.ifBlank { app.landmark }
                    )
                    val distKm = LocationHelper.calculateDistanceKm(empLat, empLng, wLat, wLng)
                        ?: parseDistanceKm(app.workerDistanceKm)
                    val label = LocationHelper.formatDistanceKm(distKm)
                    SortedApplicantItem(
                        application = app.copy(workerDistanceKm = label),
                        distanceKm = distKm,
                        distanceLabel = "$label away"
                    )
                }.sortedBy { it.distanceKm }
                UiState.Success(sorted)
            }
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val nearbyWorkersState: StateFlow<UiState<List<NearbyWorkerListing>>> = combine(
        availableWorkersFlow,
        userCoordinatesFlow,
        employerProfileState
    ) { workersState, userCoords, empProfile ->
        when (workersState) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> workersState
            is UiState.Success -> {
                val (empLat, empLng) = if (empProfile != null) {
                    LocationHelper.resolveCoordinates(
                        latitude = empProfile.latitude,
                        longitude = empProfile.longitude,
                        fallbackAreaOrLandmark = empProfile.locality.ifBlank { empProfile.landmark }
                    )
                } else {
                    userCoords
                }
                val sorted = workersState.data
                    .filter { it.uid != currentUserId }
                    .map { worker ->
                        val (wLat, wLng) = LocationHelper.resolveCoordinates(
                            latitude = worker.latitude,
                            longitude = worker.longitude,
                            fallbackAreaOrLandmark = worker.locality
                        )
                        val distKm = LocationHelper.calculateDistanceKm(empLat, empLng, wLat, wLng) ?: 1.2
                        NearbyWorkerListing(
                            worker = worker,
                            distanceKm = distKm,
                            distanceLabel = "${LocationHelper.formatDistanceKm(distKm)} away"
                        )
                    }
                    .sortedBy { it.distanceKm }
                UiState.Success(sorted)
            }
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val appliedJobIds: StateFlow<Set<String>> = workerApplicationsState
        .map { state ->
            (state as? UiState.Success)?.data?.mapTo(HashSet()) { it.jobId } ?: emptySet()
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val followedShopIds: StateFlow<Set<String>> = repository.observeFollowedShopIds(currentUserId)
        .catch { unwrapFirestoreMessage(it, "Followed shops stream warning") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val savedJobIds: StateFlow<Set<String>> = repository.observeSavedJobIds(currentUserId)
        .catch { unwrapFirestoreMessage(it, "Saved jobs stream warning") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    private val _selectedReviewEmployerId = MutableStateFlow("")

    val shopReviewsState: StateFlow<UiState<List<ShopReview>>> = _selectedReviewEmployerId
        .flatMapLatest { employerId ->
            if (employerId.isBlank()) {
                flowOf<UiState<List<ShopReview>>>(UiState.Success(emptyList()))
            } else {
                repository.observeShopReviews(employerId)
                    .map<List<ShopReview>, UiState<List<ShopReview>>> { UiState.Success(it) }
                    .catch { emit(UiState.Error(unwrapFirestoreMessage(it, "Unable to load reviews"))) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val hasActiveFilters: StateFlow<Boolean> = combine(
        _selectedFilter,
        _selectedDistanceFilter,
        _selectedSkillsFilter,
        _searchQuery
    ) { workFilter, distFilter, skillsFilter, query ->
        workFilter != WorkerFeedFilter.ALL ||
            distFilter != WorkerDistanceFilter.NEAREST ||
            skillsFilter.isNotEmpty() ||
            query.isNotBlank()
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private var demoSeedRequested = false

    private data class FilterParams(
        val workFilter: WorkerFeedFilter,
        val distanceFilter: WorkerDistanceFilter,
        val skillsFilter: Set<String>,
        val sortOption: WorkerSortOption,
        val query: String
    )

    private fun filterAndSortJobs(
        jobs: List<JobPosting>,
        distancesByJobId: Map<String, Double>,
        workFilter: WorkerFeedFilter,
        distanceFilter: WorkerDistanceFilter,
        skillsFilter: Set<String>,
        sortOption: WorkerSortOption,
        query: String
    ): List<JobPosting> {
        val matchTelecallerQuery = query.equals("Telecaller", ignoreCase = true)
        val noFilters = workFilter == WorkerFeedFilter.ALL &&
            (distanceFilter == WorkerDistanceFilter.NEAREST || distanceFilter == WorkerDistanceFilter.ALL_AREAS) &&
            skillsFilter.isEmpty() &&
            query.isEmpty()

        val filtered = if (noFilters) {
            jobs
        } else {
            jobs.filter { job ->
                val distKm = distancesByJobId[job.id] ?: parseDistanceKm(job.distanceKm)
                val matchesDistance = when (distanceFilter) {
                    WorkerDistanceFilter.NEAREST, WorkerDistanceFilter.ALL_AREAS -> true
                    WorkerDistanceFilter.WITHIN_2_KM -> distKm <= 2.0
                    WorkerDistanceFilter.WELLESLEY_GANJ -> {
                        job.locality.contains("Wellesley Ganj", ignoreCase = true) ||
                            job.landmark.contains("Wellesley Ganj", ignoreCase = true) ||
                            job.landmark.contains("Ghantaghar", ignoreCase = true)
                    }
                }
                if (!matchesDistance) return@filter false

                val matchesType = when (workFilter) {
                    WorkerFeedFilter.ALL -> true
                    WorkerFeedFilter.ONE_DAY -> job.hireType == "one_day"
                    WorkerFeedFilter.SPECIFIC_MONTH -> job.hireType == "fixed_month"
                    WorkerFeedFilter.MONTHLY -> job.payUnit == "per_month" || job.hireType == "fixed_month" || job.hireType == "full_time"
                    WorkerFeedFilter.MONTHLY_10K_15K -> job.payUnit == "per_month" && job.payAmount in 10000..15000
                }
                if (!matchesType) return@filter false

                if (skillsFilter.isNotEmpty()) {
                    val matchesSkill = skillsFilter.any { skill ->
                        job.title.contains(skill, ignoreCase = true) ||
                            job.businessName.contains(skill, ignoreCase = true) ||
                            (skill.equals("Telecaller", ignoreCase = true) &&
                                job.title.contains("Telecall", ignoreCase = true))
                    }
                    if (!matchesSkill) return@filter false
                }

                if (query.isNotEmpty()) {
                    job.title.contains(query, ignoreCase = true) ||
                        job.businessName.contains(query, ignoreCase = true) ||
                        job.landmark.contains(query, ignoreCase = true) ||
                        job.locality.contains(query, ignoreCase = true) ||
                        (matchTelecallerQuery && job.title.contains("Telecall", ignoreCase = true))
                } else {
                    true
                }
            }
        }

        return when (sortOption) {
            WorkerSortOption.NEAREST -> filtered.sortedBy { job ->
                distancesByJobId[job.id] ?: parseDistanceKm(job.distanceKm)
            }
            WorkerSortOption.RECOMMENDED -> filtered.sortedWith(
                compareBy<JobPosting> { distancesByJobId[it.id] ?: parseDistanceKm(it.distanceKm) }
                    .thenByDescending { it.createdAt?.seconds ?: 0L }
            )
            WorkerSortOption.HIGHEST_PAY -> filtered.sortedByDescending { job ->
                if (job.payUnit == "per_day") job.payAmount else (job.payAmount / 26)
            }
            WorkerSortOption.ONE_DAY_FIRST -> filtered.sortedWith(
                compareByDescending<JobPosting> { if (it.hireType == "one_day") 1 else 0 }
                    .thenBy { distancesByJobId[it.id] ?: parseDistanceKm(it.distanceKm) }
            )
        }
    }

    private fun parseDistanceKm(distanceText: String): Double {
        val cleaned = buildString {
            for (ch in distanceText) {
                if (ch.isDigit() || ch == '.') append(ch)
            }
        }
        return cleaned.toDoubleOrNull() ?: 99.0
    }

    fun setFilter(filter: WorkerFeedFilter) {
        _selectedFilter.value = filter
    }

    fun setDistanceFilter(filter: WorkerDistanceFilter) {
        _selectedDistanceFilter.value = filter
        if (filter == WorkerDistanceFilter.NEAREST) {
            _selectedSort.value = WorkerSortOption.NEAREST
        }
    }

    fun toggleWorkTypeFilter(filter: WorkerFeedFilter) {
        _selectedFilter.value = if (_selectedFilter.value == filter) {
            WorkerFeedFilter.ALL
        } else {
            filter
        }
    }

    fun toggleSkillFilter(skill: String) {
        val current = _selectedSkillsFilter.value
        _selectedSkillsFilter.value = if (current.contains(skill)) {
            current - skill
        } else {
            current + skill
        }
    }

    fun setSortOption(sort: WorkerSortOption) {
        _selectedSort.value = sort
    }

    fun applyFilters(workType: WorkerFeedFilter, skills: Set<String>) {
        _selectedFilter.value = workType
        _selectedSkillsFilter.value = skills
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun resetFilters() {
        _selectedFilter.value = WorkerFeedFilter.ALL
        _selectedDistanceFilter.value = WorkerDistanceFilter.NEAREST
        _selectedSkillsFilter.value = emptySet()
        _selectedSort.value = WorkerSortOption.NEAREST
        _searchQuery.value = ""
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun seedDemoJobsOnce(context: Context, phone: String) {
        if (demoSeedRequested) return
        demoSeedRequested = true
        viewModelScope.launch {
            repository.seedDemoJobsIfEmpty(context.applicationContext, phone)
        }
    }

    fun updateUserLocation(latitude: Double?, longitude: Double?, locality: String) {
        viewModelScope.launch {
            repository.updateUserLocation(latitude, longitude, locality)
                .onSuccess {
                    _actionMessage.value = "Location updated: $locality"
                }
                .onFailure {
                    _actionMessage.value = it.localizedMessage ?: "Failed to update location"
                }
        }
    }

    fun createUserProfile(name: String, phone: String, role: String, area: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createInitialUserProfile(name, phone, role, area)
            _isBusy.value = false
            result.onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to save profile" }
        }
    }

    fun updateUserPhone(phone: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateUserPhone(phone)
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Mobile / WhatsApp number saved!"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to save mobile number"
            }
        }
    }

    fun switchRole(targetRole: String) {
        viewModelScope.launch {
            val result = repository.switchActiveRole(targetRole)
            result.onSuccess {
                _actionMessage.value = if (targetRole == "employer") {
                    "Switched to Employer mode"
                } else {
                    "Switched to Worker mode"
                }
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Unable to switch role"
            }
        }
    }

    fun toggleAvailableToday(available: Boolean) {
        viewModelScope.launch {
            repository.toggleAvailableToday(available)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to update availability" }
        }
    }

    fun applyToJob(job: JobPosting) {
        val user = (userState.value as? UiState.Success)?.data
        val worker = workerProfileState.value
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.applyToJob(job, user, worker)
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Applied to ${job.businessName} for free!"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not apply right now"
            }
        }
    }

    fun confirmMorningCheckIn(applicationId: String) {
        viewModelScope.launch {
            repository.confirmMorningCheckIn(applicationId)
                .onSuccess { _actionMessage.value = "Morning check-in confirmed! Shopkeeper notified." }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to confirm check-in" }
        }
    }

    fun updateWorkerProfile(
        name: String,
        area: String,
        phone: String,
        skills: List<String>,
        expectedDailyPay: Int,
        expectedMonthlyPay: Int,
        availableToday: Boolean
    ) {
        val currentUser = (userState.value as? UiState.Success)?.data
        val safeLocality = area.trim().ifBlank { currentUser?.locality ?: "Wellesley Ganj" }
        val (lat, lng) = if (safeLocality.equals(currentUser?.locality, ignoreCase = true) ||
            safeLocality.equals(currentUser?.area, ignoreCase = true)
        ) {
            LocationHelper.resolveCoordinates(currentUser?.latitude, currentUser?.longitude, safeLocality)
        } else {
            LocationHelper.coordinatesForLocality(safeLocality)
        }
        viewModelScope.launch {
            _isBusy.value = true
            val userRes = repository.updateUserDetails(
                name = name,
                area = safeLocality,
                phone = phone,
                latitude = lat,
                longitude = lng,
                locality = safeLocality
            )
            val profileRes = repository.saveWorkerProfile(
                skills = skills,
                expectedDailyPay = expectedDailyPay,
                expectedMonthlyPay = expectedMonthlyPay,
                availableToday = availableToday,
                displayName = name,
                latitude = lat,
                longitude = lng,
                locality = safeLocality
            )
            _isBusy.value = false
            if (userRes.isSuccess && profileRes.isSuccess) {
                _actionMessage.value = "Worker profile & location saved"
            } else {
                val err = userRes.exceptionOrNull() ?: profileRes.exceptionOrNull()
                _actionMessage.value = err?.localizedMessage ?: "Failed to save profile"
            }
        }
    }

    fun selectShopForReviews(employerId: String) {
        _selectedReviewEmployerId.value = employerId
    }

    fun toggleFollowShop(employerId: String, businessName: String) {
        val currentlyFollowing = followedShopIds.value.contains(employerId)
        viewModelScope.launch {
            repository.toggleFollowShop(employerId, businessName, currentlyFollowing)
                .onSuccess { nowFollowing ->
                    _actionMessage.value = if (nowFollowing) {
                        "Following $businessName for new openings!"
                    } else {
                        "Unfollowed $businessName"
                    }
                }
                .onFailure {
                    _actionMessage.value = it.localizedMessage ?: "Could not update shop follow"
                }
        }
    }

    fun toggleSaveJob(jobId: String) {
        val currentlySaved = savedJobIds.value.contains(jobId)
        viewModelScope.launch {
            repository.toggleSaveJob(jobId, currentlySaved)
                .onSuccess { nowSaved ->
                    _actionMessage.value = if (nowSaved) "Job saved to bookmarks" else "Removed from saved jobs"
                }
                .onFailure {
                    _actionMessage.value = it.localizedMessage ?: "Could not update saved job"
                }
        }
    }

    fun submitShopReview(
        employerId: String,
        businessName: String,
        rating: Int,
        comment: String,
        roleWorked: String,
        onSubmitted: () -> Unit = {}
    ) {
        val workerName = (userState.value as? UiState.Success)?.data?.name
            ?.takeIf { it.isNotBlank() } ?: "TurantStaff Worker"
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.submitShopReview(
                employerId = employerId,
                businessName = businessName,
                workerName = workerName,
                rating = rating,
                comment = comment,
                roleWorked = roleWorked
            )
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Review posted for $businessName!"
                onSubmitted()
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not post review"
            }
        }
    }

    fun postJob(
        employerPhone: String,
        businessName: String,
        businessType: String,
        shopPhotoBase64: String,
        title: String,
        hireType: String,
        durationMonths: Int?,
        payAmount: Int,
        payUnit: String,
        date: String,
        shiftTiming: String,
        landmark: String,
        localityOverride: String? = null,
        payoutCycle: String = "Monthly",
        salarySlab: String = "",
        salaryNotes: String = "",
        weeklyOff: String = "Sunday Off",
        experienceRequired: String = "Fresher OK",
        skillsRequired: List<String> = emptyList(),
        jobHighlights: String = "",
        aboutShop: String = "",
        voiceNoteBase64: String = "",
        voiceNoteTranscript: String = "",
        voiceNoteDurationSec: Int = 0,
        switchToEmployeeFeed: Boolean = true,
        onPosted: () -> Unit
    ) {
        if (shopPhotoBase64.isBlank()) {
            _actionMessage.value = "Shop photo is mandatory — upload a real photo of your shop to post"
            return
        }
        val safeTitle = title.trim().take(80)
        if (safeTitle.length < 2) {
            _actionMessage.value = "Please select or enter a role title"
            return
        }
        val safeBiz = businessName.trim().ifBlank { "Local Shop" }.take(80)
        val safeLandmark = landmark.trim().ifBlank { "Wellesley Ganj" }.take(120)
        val safePay = payAmount.coerceIn(100, 200000)
        val safePhone = employerPhone.ifBlank { "+919839001122" }.take(20)
        val safeDate = date.ifBlank { "Tomorrow" }.take(40)
        val safeTiming = shiftTiming.ifBlank { "9 AM – 7 PM" }.take(60)
        val safeMonths = if (hireType == "fixed_month") (durationMonths ?: 1).coerceIn(1, 24) else null
        val safePayout = if (payoutCycle in listOf("Monthly", "Weekly", "Daily")) payoutCycle else "Monthly"
        val safeSlab = salarySlab.trim().take(60)
        val safeSalaryNotes = salaryNotes.trim().take(240)
        val safeWeeklyOff = weeklyOff.trim().ifBlank { "Sunday Off" }.take(60)
        val safeExp = experienceRequired.trim().ifBlank { "Fresher OK" }.take(40)
        val safeSkills = skillsRequired.map { it.trim().take(40) }.filter { it.isNotBlank() }.take(12)
        val safeHighlights = jobHighlights.trim().take(800)
        val safeAboutShop = aboutShop.trim().take(800)
        val safeVoiceB64 = if (voiceNoteBase64.length <= 220_000) voiceNoteBase64 else ""
        val safeTranscript = voiceNoteTranscript.trim().take(1500)
        val safeVoiceDur = voiceNoteDurationSec.coerceIn(0, 120)

        val currentUser = (userState.value as? UiState.Success)?.data
        val empProfile = employerProfileState.value
        val resolvedLocality = (localityOverride?.takeIf { it.isNotBlank() }
            ?: currentUser?.locality?.takeIf { it.isNotBlank() }
            ?: empProfile?.locality?.takeIf { it.isNotBlank() }
            ?: LocationHelper.normalizeLocality(safeLandmark)).take(80)
        val (lat, lng) = LocationHelper.resolveCoordinates(
            latitude = if (localityOverride.isNullOrBlank() || localityOverride.equals(currentUser?.locality, ignoreCase = true)) {
                currentUser?.latitude ?: empProfile?.latitude
            } else null,
            longitude = if (localityOverride.isNullOrBlank() || localityOverride.equals(currentUser?.locality, ignoreCase = true)) {
                currentUser?.longitude ?: empProfile?.longitude
            } else null,
            fallbackAreaOrLandmark = resolvedLocality
        )

        val newJobId = repository.newJobDocumentId()
        val nowMillis = System.currentTimeMillis()
        val optimisticJob = JobPosting(
            id = newJobId,
            employerId = currentUserId,
            employerPhone = safePhone,
            businessName = safeBiz,
            shopPhotoBase64 = shopPhotoBase64,
            title = safeTitle,
            hireType = hireType,
            durationMonths = safeMonths,
            payAmount = safePay,
            payUnit = payUnit,
            date = safeDate,
            shiftTiming = safeTiming,
            landmark = safeLandmark,
            distanceKm = "0.5 km",
            latitude = lat,
            longitude = lng,
            locality = resolvedLocality,
            spotsLeft = 1,
            status = "active",
            createdAtMillis = nowMillis,
            payoutCycle = safePayout,
            salarySlab = safeSlab,
            salaryNotes = safeSalaryNotes,
            weeklyOff = safeWeeklyOff,
            experienceRequired = safeExp,
            skillsRequired = safeSkills,
            jobHighlights = safeHighlights,
            aboutShop = safeAboutShop,
            voiceNoteBase64 = safeVoiceB64,
            voiceNoteTranscript = safeTranscript,
            voiceNoteDurationSec = safeVoiceDur,
            hasVoiceAudio = safeVoiceB64.isNotBlank(),
            shopRating = 4.8
        )

        viewModelScope.launch {
            _isBusy.value = true
            ImageCompressor.preCacheJobShopPhoto(newJobId, shopPhotoBase64)

            _optimisticJobs.value = listOf(optimisticJob) + _optimisticJobs.value.filterNot { it.id == newJobId }
            _justPostedJobIds.value = listOf(newJobId) + _justPostedJobIds.value.filterNot { it == newJobId }
            resetFilters()
            _scrollToFeedTopTrigger.value += 1
            _actionMessage.value = "Job Posted Live!"
            _isBusy.value = false

            if (switchToEmployeeFeed) {
                launch {
                    repository.switchActiveRole("worker")
                }
            }
            onPosted()

            val result = repository.postJob(
                employerPhone = safePhone,
                businessName = safeBiz,
                businessType = businessType,
                shopPhotoBase64 = shopPhotoBase64,
                title = safeTitle,
                hireType = hireType,
                durationMonths = safeMonths,
                payAmount = safePay,
                payUnit = payUnit,
                date = safeDate,
                shiftTiming = safeTiming,
                landmark = safeLandmark,
                latitude = lat,
                longitude = lng,
                locality = resolvedLocality,
                preAllocatedJobId = newJobId,
                createdAtMillis = nowMillis,
                payoutCycle = safePayout,
                salarySlab = safeSlab,
                salaryNotes = safeSalaryNotes,
                weeklyOff = safeWeeklyOff,
                experienceRequired = safeExp,
                skillsRequired = safeSkills,
                jobHighlights = safeHighlights,
                aboutShop = safeAboutShop,
                voiceNoteBase64 = safeVoiceB64,
                voiceNoteTranscript = safeTranscript,
                voiceNoteDurationSec = safeVoiceDur
            )
            result.onFailure { err ->
                _optimisticJobs.value = _optimisticJobs.value.filterNot { it.id == newJobId }
                _justPostedJobIds.value = _justPostedJobIds.value.filterNot { it == newJobId }
                _actionMessage.value = err.localizedMessage ?: "Failed to post work"
            }
        }
    }

    fun unlockApplicantContact(applicationId: String, workerName: String, usedFallback: Boolean) {
        viewModelScope.launch {
            repository.unlockApplicantContact(applicationId)
                .onSuccess {
                    _actionMessage.value = if (usedFallback) {
                        "$workerName's Call & WhatsApp unlocked!"
                    } else {
                        "Reward earned! $workerName's Call & WhatsApp unlocked forever."
                    }
                }
                .onFailure {
                    _actionMessage.value = it.localizedMessage ?: "Could not unlock contact"
                }
        }
    }

    fun markShiftCompleted(applicationId: String) {
        viewModelScope.launch {
            repository.markShiftCompleted(applicationId)
                .onSuccess { _actionMessage.value = "Shift marked completed!" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not mark completed" }
        }
    }

    fun saveShopProfile(
        ownerName: String,
        area: String,
        phone: String,
        businessName: String,
        businessType: String,
        landmark: String,
        shopPhotoBase64: String
    ) {
        val currentUser = (userState.value as? UiState.Success)?.data
        val safeLocality = area.trim().ifBlank { currentUser?.locality ?: "Wellesley Ganj" }
        val (lat, lng) = if (safeLocality.equals(currentUser?.locality, ignoreCase = true) ||
            safeLocality.equals(currentUser?.area, ignoreCase = true)
        ) {
            LocationHelper.resolveCoordinates(currentUser?.latitude, currentUser?.longitude, safeLocality)
        } else {
            LocationHelper.coordinatesForLocality(safeLocality)
        }
        viewModelScope.launch {
            _isBusy.value = true
            val uRes = repository.updateUserDetails(
                name = ownerName,
                area = safeLocality,
                phone = phone,
                latitude = lat,
                longitude = lng,
                locality = safeLocality
            )
            val eRes = repository.saveEmployerProfile(
                businessName = businessName,
                businessType = businessType,
                landmark = landmark,
                shopPhotoBase64 = shopPhotoBase64,
                latitude = lat,
                longitude = lng,
                locality = safeLocality
            )
            _isBusy.value = false
            if (uRes.isSuccess && eRes.isSuccess) {
                _actionMessage.value = "Shop profile updated"
            } else {
                val err = uRes.exceptionOrNull() ?: eRes.exceptionOrNull()
                _actionMessage.value = err?.localizedMessage ?: "Failed to save shop profile"
            }
        }
    }

    private fun unwrapFirestoreMessage(error: Throwable, fallback: String): String {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, fallback, rootError)
        return rootError.localizedMessage ?: fallback
    }
}

