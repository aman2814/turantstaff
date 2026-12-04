package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ShiftBuddyRepository
import com.example.model.CuratedJobsFeed
import com.example.model.EmployerProfile
import com.example.model.JobApplication
import com.example.model.JobPosting
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.WorkerFeedFilter
import com.example.model.WorkerProfile
import com.example.model.WorkerSortOption
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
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

    val openJobsState: StateFlow<UiState<List<JobPosting>>> = repository.observeOpenJobs(currentUserId)
        .map<List<JobPosting>, UiState<List<JobPosting>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(unwrapFirestoreMessage(it, "Failed to load nearby work"))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val employerJobsState: StateFlow<UiState<List<JobPosting>>> = repository.observeEmployerJobs(currentUserId)
        .map<List<JobPosting>, UiState<List<JobPosting>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(unwrapFirestoreMessage(it, "Failed to load your posted jobs"))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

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

    private val _selectedFilter = MutableStateFlow(WorkerFeedFilter.ALL)
    val selectedFilter: StateFlow<WorkerFeedFilter> = _selectedFilter.asStateFlow()

    private val _selectedSkillsFilter = MutableStateFlow<Set<String>>(emptySet())
    val selectedSkillsFilter: StateFlow<Set<String>> = _selectedSkillsFilter.asStateFlow()

    private val _selectedSort = MutableStateFlow(WorkerSortOption.RECOMMENDED)
    val selectedSort: StateFlow<WorkerSortOption> = _selectedSort.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val debouncedSearchQuery = _searchQuery
        .map { it.trim() }
        .distinctUntilChanged()
        .debounce(150L)

    val curatedFeedState: StateFlow<UiState<CuratedJobsFeed>> = combine(
        openJobsState,
        _selectedFilter,
        _selectedSkillsFilter,
        _selectedSort,
        debouncedSearchQuery
    ) { jobsState, workFilter, skillsFilter, sortOption, query ->
        when (jobsState) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> jobsState
            is UiState.Success -> {
                val filtered = filterAndSortJobs(
                    jobs = jobsState.data,
                    workFilter = workFilter,
                    skillsFilter = skillsFilter,
                    sortOption = sortOption,
                    query = query
                )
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
                        monthlyJobs = monthly
                    )
                )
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

    val hasActiveFilters: StateFlow<Boolean> = combine(
        _selectedFilter,
        _selectedSkillsFilter,
        _searchQuery
    ) { workFilter, skillsFilter, query ->
        workFilter != WorkerFeedFilter.ALL || skillsFilter.isNotEmpty() || query.isNotBlank()
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private var demoSeedRequested = false

    private fun filterAndSortJobs(
        jobs: List<JobPosting>,
        workFilter: WorkerFeedFilter,
        skillsFilter: Set<String>,
        sortOption: WorkerSortOption,
        query: String
    ): List<JobPosting> {
        val matchTelecallerQuery = query.equals("Telecaller", ignoreCase = true)
        val filtered = if (workFilter == WorkerFeedFilter.ALL && skillsFilter.isEmpty() && query.isEmpty()) {
            jobs
        } else {
            jobs.filter { job ->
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
                        (matchTelecallerQuery && job.title.contains("Telecall", ignoreCase = true))
                } else {
                    true
                }
            }
        }

        return when (sortOption) {
            WorkerSortOption.RECOMMENDED -> filtered
            WorkerSortOption.HIGHEST_PAY -> filtered.sortedByDescending { job ->
                if (job.payUnit == "per_day") job.payAmount else (job.payAmount / 26)
            }
            WorkerSortOption.NEAREST -> filtered.sortedBy { job ->
                parseDistanceKm(job.distanceKm)
            }
            WorkerSortOption.ONE_DAY_FIRST -> filtered.sortedByDescending { job ->
                if (job.hireType == "one_day") 1 else 0
            }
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
        _selectedSkillsFilter.value = emptySet()
        _selectedSort.value = WorkerSortOption.RECOMMENDED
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

    fun createUserProfile(name: String, phone: String, role: String, area: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createInitialUserProfile(name, phone, role, area)
            _isBusy.value = false
            result.onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to save profile" }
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
        viewModelScope.launch {
            _isBusy.value = true
            val userRes = repository.updateUserDetails(name, area, phone)
            val profileRes = repository.saveWorkerProfile(skills, expectedDailyPay, expectedMonthlyPay, availableToday)
            _isBusy.value = false
            if (userRes.isSuccess && profileRes.isSuccess) {
                _actionMessage.value = "Worker profile saved"
            } else {
                val err = userRes.exceptionOrNull() ?: profileRes.exceptionOrNull()
                _actionMessage.value = err?.localizedMessage ?: "Failed to save profile"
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
        onPosted: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.postJob(
                employerPhone = employerPhone,
                businessName = businessName,
                businessType = businessType,
                shopPhotoBase64 = shopPhotoBase64,
                title = title,
                hireType = hireType,
                durationMonths = durationMonths,
                payAmount = payAmount,
                payUnit = payUnit,
                date = date,
                shiftTiming = shiftTiming,
                landmark = landmark
            )
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Work posted live to nearby workers!"
                onPosted()
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to post work"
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
        viewModelScope.launch {
            _isBusy.value = true
            val uRes = repository.updateUserDetails(ownerName, area, phone)
            val eRes = repository.saveEmployerProfile(businessName, businessType, landmark, shopPhotoBase64)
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
