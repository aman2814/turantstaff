package com.example.model

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Immutable
@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val phone: String = "",
    val name: String = "",
    val activeRole: String = "worker", // "employer" | "worker"
    val area: String = "Wellesley Ganj",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locality: String = "Wellesley Ganj",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Immutable
@Keep
@IgnoreExtraProperties
data class EmployerProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val businessName: String = "",
    val businessType: String = "Kirana Store",
    val landmark: String = "",
    val shopPhotoBase64: String = "",
    val photoVerified: Boolean = true,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locality: String = "Wellesley Ganj",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Immutable
@Keep
@IgnoreExtraProperties
data class WorkerProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val skills: List<String> = emptyList(),
    val expectedDailyPay: Int = 550,
    val expectedMonthlyPay: Int = 12500,
    val idVerified: Boolean = true,
    val reliabilityScore: Double = 4.9,
    val availableToday: Boolean = true,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locality: String = "Wellesley Ganj",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Immutable
@Keep
@IgnoreExtraProperties
data class JobPosting(
    @DocumentId val id: String = "",
    val employerId: String = "",
    val employerPhone: String = "",
    val businessName: String = "",
    val shopPhotoBase64: String = "",
    val title: String = "",
    val hireType: String = "one_day", // "one_day" | "fixed_month" | "full_time"
    val durationMonths: Int? = null,
    val payAmount: Int = 500,
    val payUnit: String = "per_day", // "per_day" | "per_month"
    val date: String = "Today",
    val shiftTiming: String = "9 AM - 6 PM",
    val landmark: String = "Wellesley Ganj",
    val distanceKm: String = "0.8 km",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locality: String = "Wellesley Ganj",
    val spotsLeft: Int = 1,
    val status: String = "open", // "open" | "active" | "filled" | "completed"
    val createdAtMillis: Long = 0L,
    val payoutCycle: String = "Monthly", // "Monthly" | "Weekly" | "Daily"
    val salarySlab: String = "",
    val salaryNotes: String = "",
    val weeklyOff: String = "Sunday Off",
    val experienceRequired: String = "Fresher OK",
    val skillsRequired: List<String> = emptyList(),
    val jobHighlights: String = "",
    val aboutShop: String = "",
    val voiceNoteUrl: String = "",
    val voiceNoteBase64: String = "",
    val voiceNoteTranscript: String = "",
    val voiceNoteDurationSec: Int = 0,
    val hasVoiceAudio: Boolean = false,
    val shopRating: Double = 4.8,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Immutable
@Keep
@IgnoreExtraProperties
data class JobAudioMedia(
    @DocumentId val id: String = "",
    val employerId: String = "",
    val jobId: String = "",
    val voiceNoteBase64: String = "",
    val durationSec: Int = 0,
    val format: String = "aac_16kbps_mono",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Immutable
@Keep
@IgnoreExtraProperties
data class ShopReview(
    @DocumentId val id: String = "",
    val employerId: String = "",
    val businessName: String = "",
    val workerId: String = "",
    val workerName: String = "",
    val rating: Int = 5,
    val comment: String = "",
    val roleWorked: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Immutable
@Keep
@IgnoreExtraProperties
data class ShopFollow(
    @DocumentId val id: String = "",
    val employerId: String = "",
    val businessName: String = "",
    val workerId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Immutable
@Keep
@IgnoreExtraProperties
data class SavedJob(
    @DocumentId val id: String = "",
    val jobId: String = "",
    val workerId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Immutable
@Keep
@IgnoreExtraProperties
data class JobApplication(
    @DocumentId val id: String = "",
    val jobId: String = "",
    val jobTitle: String = "",
    val employerId: String = "",
    val employerPhone: String = "",
    val businessName: String = "",
    val workerId: String = "",
    val workerName: String = "",
    val workerPhone: String = "",
    val workerSkills: List<String> = emptyList(),
    val workerVerified: Boolean = true,
    val workerRating: Double = 4.9,
    val workerDistanceKm: String = "0.9 km",
    val workerLatitude: Double? = null,
    val workerLongitude: Double? = null,
    val workerLocality: String = "Wellesley Ganj",
    val payAmount: Int = 500,
    val payUnit: String = "per_day",
    val hireType: String = "one_day",
    val date: String = "Today",
    val shiftTiming: String = "9 AM - 6 PM",
    val landmark: String = "Wellesley Ganj",
    val status: String = "applied", // "applied" | "accepted" | "confirmed_morning" | "completed"
    val contactUnlocked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class WorkerFeedFilter(val label: String) {
    ALL("All Work"),
    ONE_DAY("1-Day Cash"),
    SPECIFIC_MONTH("Specific Month"),
    MONTHLY("Monthly"),
    MONTHLY_10K_15K("₹10k–15k Monthly")
}

enum class WorkerDistanceFilter(val label: String) {
    NEAREST("Nearest"),
    WITHIN_2_KM("Within 2 km"),
    WELLESLEY_GANJ("Wellesley Ganj"),
    ALL_AREAS("All Areas")
}

enum class WorkerSortOption(val label: String) {
    NEAREST("Nearest First"),
    RECOMMENDED("Recommended"),
    HIGHEST_PAY("Highest Pay"),
    ONE_DAY_FIRST("1-Day Urgent First")
}

@Immutable
data class CuratedJobsFeed(
    val allFilteredJobs: List<JobPosting> = emptyList(),
    val urgentShifts: List<JobPosting> = emptyList(),
    val nearbyShops: List<JobPosting> = emptyList(),
    val monthlyJobs: List<JobPosting> = emptyList(),
    val distanceKmByJobId: Map<String, Double> = emptyMap()
)

@Immutable
data class SortedApplicantItem(
    val application: JobApplication,
    val distanceKm: Double,
    val distanceLabel: String
)

@Immutable
data class NearbyWorkerListing(
    val worker: WorkerProfile,
    val distanceKm: Double,
    val distanceLabel: String
)
