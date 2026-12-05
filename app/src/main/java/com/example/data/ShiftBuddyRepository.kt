package com.example.data

import android.content.Context
import com.example.R
import com.example.model.EmployerProfile
import com.example.model.JobApplication
import com.example.model.JobPosting
import com.example.model.ShopReview
import com.example.model.UserProfile
import com.example.model.WorkerProfile
import com.example.util.ImageCompressor
import com.example.util.LocationHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.snapshots
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class JobsPageResult(
    val jobs: List<JobPosting> = emptyList(),
    val lastSnapshot: DocumentSnapshot? = null,
    val hasMore: Boolean = false
)

class ShiftBuddyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirestoreProvider.getDatabase(context)
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
    }

    fun newJobDocumentId(): String = db.collection("jobs").document().id

    fun observeUser(uid: String): Flow<UserProfile?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, OperationType.GET, path, uid) }
        )
    }

    fun observeEmployerProfile(uid: String): Flow<EmployerProfile?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "employer_profiles/$uid"
        emitAll(
            db.collection("employer_profiles").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(EmployerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, OperationType.GET, path, uid) }
        )
    }

    fun observeWorkerProfile(uid: String): Flow<WorkerProfile?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "worker_profiles/$uid"
        emitAll(
            db.collection("worker_profiles").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(WorkerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, OperationType.GET, path, uid) }
        )
    }

    fun observeOpenJobsPaged(uid: String, pageSize: Int = 15): Flow<JobsPageResult> = callbackFlow {
        if (uid.isBlank()) {
            trySend(JobsPageResult())
            close()
            return@callbackFlow
        }
        val path = "jobs"
        val registration = db.collection("jobs")
            .whereIn("status", listOf("open", "active"))
            .limit(pageSize.toLong())
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(error, OperationType.LIST, path)
                    }
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val docs = snapshot.documents
                    val jobs = snapshot.toObjects(
                        JobPosting::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { job ->
                        maxOf((job.createdAt?.seconds ?: 0L) * 1000L, job.createdAtMillis)
                    }
                    trySend(
                        JobsPageResult(
                            jobs = jobs,
                            lastSnapshot = docs.lastOrNull(),
                            hasMore = docs.size >= pageSize
                        )
                    )
                }
            }
        awaitClose { registration.remove() }
    }

    suspend fun fetchMoreOpenJobs(
        uid: String,
        lastSnapshot: DocumentSnapshot,
        pageSize: Int = 15
    ): Result<JobsPageResult> {
        if (uid.isBlank()) return Result.success(JobsPageResult())
        val path = "jobs"
        return try {
            val snapshot = db.collection("jobs")
                .whereIn("status", listOf("open", "active"))
                .startAfter(lastSnapshot)
                .limit(pageSize.toLong())
                .get()
                .await()
            val docs = snapshot.documents
            val jobs = snapshot.toObjects(
                JobPosting::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            Result.success(
                JobsPageResult(
                    jobs = jobs,
                    lastSnapshot = docs.lastOrNull(),
                    hasMore = docs.size >= pageSize
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun fetchJobAudioBase64(context: Context, job: JobPosting): Result<String> {
        if (job.voiceNoteBase64.isNotBlank()) {
            return Result.success(job.voiceNoteBase64)
        }
        val cacheDir = File(context.applicationContext.cacheDir, "voice_playback").apply { mkdirs() }
        val cachedB64File = File(cacheDir, "job_audio_${job.id}.b64")
        val cachedOnDisk = withContext(Dispatchers.IO) {
            if (cachedB64File.exists() && cachedB64File.length() > 0L) {
                runCatching { cachedB64File.readText() }.getOrNull().orEmpty()
            } else {
                ""
            }
        }
        if (cachedOnDisk.isNotBlank()) {
            return Result.success(cachedOnDisk)
        }
        if (!job.hasVoiceAudio) {
            return Result.success("")
        }

        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Please sign in to play voice note."))
        val path = "jobs/${job.id}/media/audio"
        return try {
            val snap = db.collection("jobs")
                .document(job.id)
                .collection("media")
                .document("audio")
                .get()
                .await()
            val b64 = snap.getString("voiceNoteBase64").orEmpty()
            if (b64.isNotBlank()) {
                withContext(Dispatchers.IO) {
                    runCatching { cachedB64File.writeText(b64) }
                }
            }
            Result.success(b64)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (auth.currentUser?.uid == uid) {
                handleFirestoreError(e, OperationType.GET, path)
            }
            Result.failure(e)
        }
    }

    fun observeEmployerJobs(employerId: String): Flow<List<JobPosting>> = flow {
        if (employerId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "jobs"
        emitAll(
            db.collection("jobs")
                .whereEqualTo("employerId", employerId)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    snapshot.toObjects(JobPosting::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { job ->
                            maxOf((job.createdAt?.seconds ?: 0L) * 1000L, job.createdAtMillis)
                        }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, employerId) }
        )
    }

    fun observeWorkerApplications(workerId: String): Flow<List<JobApplication>> = flow {
        if (workerId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "applications"
        emitAll(
            db.collection("applications")
                .whereEqualTo("workerId", workerId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(JobApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, workerId) }
        )
    }

    fun observeEmployerApplications(employerId: String): Flow<List<JobApplication>> = flow {
        if (employerId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "applications"
        emitAll(
            db.collection("applications")
                .whereEqualTo("employerId", employerId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(JobApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, employerId) }
        )
    }

    fun observeAvailableWorkers(uid: String): Flow<List<WorkerProfile>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "worker_profiles"
        emitAll(
            db.collection("worker_profiles")
                .whereEqualTo("availableToday", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WorkerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    private fun handleStreamError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    suspend fun createInitialUserProfile(
        name: String,
        phone: String,
        activeRole: String,
        area: String,
        latitude: Double? = null,
        longitude: Double? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            require(activeRole in listOf("employer", "worker")) { "Invalid role" }
            val safeName = name.trim().ifBlank { "TurantStaff User" }.take(60)
            val safeArea = area.trim().ifBlank { "Wellesley Ganj" }.take(80)
            val safePhone = phone.trim().ifBlank { auth.currentUser?.phoneNumber.orEmpty() }.take(20)
            val (lat, lng) = LocationHelper.resolveCoordinates(latitude, longitude, safeArea)

            val userPayload = mapOf(
                "uid" to uid,
                "phone" to safePhone,
                "name" to safeName,
                "activeRole" to activeRole,
                "area" to safeArea,
                "locality" to safeArea,
                "latitude" to lat,
                "longitude" to lng,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).set(userPayload).await()

            // Create starter worker profile so worker feed & apply always have verified defaults
            val workerDoc = db.collection("worker_profiles").document(uid).get().await()
            if (!workerDoc.exists()) {
                val workerPayload = mapOf(
                    "uid" to uid,
                    "displayName" to safeName,
                    "skills" to listOf("Shop Helper", "Packing"),
                    "expectedDailyPay" to 550,
                    "expectedMonthlyPay" to 12500,
                    "idVerified" to true,
                    "reliabilityScore" to 4.9,
                    "availableToday" to true,
                    "latitude" to lat,
                    "longitude" to lng,
                    "locality" to safeArea,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("worker_profiles").document(uid).set(workerPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserLocation(
        latitude: Double?,
        longitude: Double?,
        locality: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val safeLocality = locality.trim().ifBlank { "Wellesley Ganj" }.take(80)
            val (lat, lng) = LocationHelper.resolveCoordinates(latitude, longitude, safeLocality)

            db.collection("users").document(uid).update(
                mapOf(
                    "area" to safeLocality,
                    "locality" to safeLocality,
                    "latitude" to lat,
                    "longitude" to lng,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val workerRef = db.collection("worker_profiles").document(uid)
            if (workerRef.get().await().exists()) {
                workerRef.update(
                    mapOf(
                        "locality" to safeLocality,
                        "latitude" to lat,
                        "longitude" to lng,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val employerRef = db.collection("employer_profiles").document(uid)
            if (employerRef.get().await().exists()) {
                employerRef.update(
                    mapOf(
                        "locality" to safeLocality,
                        "latitude" to lat,
                        "longitude" to lng,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun switchActiveRole(newRole: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            require(newRole in listOf("employer", "worker"))
            db.collection("users").document(uid).update(
                mapOf(
                    "activeRole" to newRole,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserPhone(phone: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val digits = phone.filter { it.isDigit() }.takeLast(10)
            require(digits.length == 10) { "Please enter a valid 10-digit mobile number" }
            val formattedPhone = "+91$digits"
            db.collection("users").document(uid).update(
                mapOf(
                    "phone" to formattedPhone,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserDetails(
        name: String,
        area: String,
        phone: String,
        latitude: Double? = null,
        longitude: Double? = null,
        locality: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val safeName = name.trim().take(60)
            require(safeName.isNotEmpty()) { "Name is required" }
            val safeArea = area.trim().ifBlank { "Wellesley Ganj" }.take(80)
            val safeLocality = (locality ?: safeArea).trim().ifBlank { safeArea }.take(80)
            val safePhone = phone.trim().take(20)
            val (lat, lng) = LocationHelper.resolveCoordinates(latitude, longitude, safeLocality)

            db.collection("users").document(uid).update(
                mapOf(
                    "name" to safeName,
                    "area" to safeArea,
                    "locality" to safeLocality,
                    "latitude" to lat,
                    "longitude" to lng,
                    "phone" to safePhone,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveWorkerProfile(
        skills: List<String>,
        expectedDailyPay: Int,
        expectedMonthlyPay: Int,
        availableToday: Boolean,
        displayName: String = "",
        latitude: Double? = null,
        longitude: Double? = null,
        locality: String = "Wellesley Ganj"
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "worker_profiles/$uid"
        return try {
            val boundedSkills = skills.take(10)
            val daily = expectedDailyPay.coerceIn(100, 10000)
            val monthly = expectedMonthlyPay.coerceIn(1000, 200000)
            val safeLocality = locality.trim().ifBlank { "Wellesley Ganj" }.take(80)
            val (lat, lng) = LocationHelper.resolveCoordinates(latitude, longitude, safeLocality)
            val safeDisplayName = displayName.trim().take(60)

            val docRef = db.collection("worker_profiles").document(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val rawUpdate = mutableMapOf<String, Any?>(
                    "displayName" to safeDisplayName.ifBlank { null },
                    "skills" to boundedSkills,
                    "expectedDailyPay" to daily,
                    "expectedMonthlyPay" to monthly,
                    "availableToday" to availableToday,
                    "latitude" to lat,
                    "longitude" to lng,
                    "locality" to safeLocality,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                @Suppress("UNCHECKED_CAST")
                val cleanUpdate = rawUpdate.filterValues { it != null } as Map<String, Any>
                docRef.update(cleanUpdate).await()
            } else {
                val rawCreate = mutableMapOf<String, Any?>(
                    "uid" to uid,
                    "displayName" to safeDisplayName.ifBlank { null },
                    "skills" to boundedSkills,
                    "expectedDailyPay" to daily,
                    "expectedMonthlyPay" to monthly,
                    "idVerified" to true,
                    "reliabilityScore" to 4.9,
                    "availableToday" to availableToday,
                    "latitude" to lat,
                    "longitude" to lng,
                    "locality" to safeLocality,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                @Suppress("UNCHECKED_CAST")
                val cleanCreate = rawCreate.filterValues { it != null } as Map<String, Any>
                docRef.set(cleanCreate).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleAvailableToday(available: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "worker_profiles/$uid"
        return try {
            val docRef = db.collection("worker_profiles").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "availableToday" to available,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                saveWorkerProfile(
                    skills = listOf("Shop Helper", "Packing"),
                    expectedDailyPay = 550,
                    expectedMonthlyPay = 12500,
                    availableToday = available
                ).getOrThrow()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveEmployerProfile(
        businessName: String,
        businessType: String,
        landmark: String,
        shopPhotoBase64: String,
        latitude: Double? = null,
        longitude: Double? = null,
        locality: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "employer_profiles/$uid"
        return try {
            val safeBiz = businessName.trim().take(80)
            require(safeBiz.isNotEmpty()) { "Business name is required" }
            require(shopPhotoBase64.isNotBlank()) { "Shop photo is mandatory" }
            require(shopPhotoBase64.length <= 300_000) { "Shop photo is too large. Please select another photo." }
            val safeType = businessType.trim().ifBlank { "Retail Shop" }.take(60)
            val safeLandmark = landmark.trim().take(120)
            val safeLocality = (locality ?: safeLandmark).trim().ifBlank { "Wellesley Ganj" }.take(80)
            val (lat, lng) = LocationHelper.resolveCoordinates(latitude, longitude, safeLocality)

            val docRef = db.collection("employer_profiles").document(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "businessName" to safeBiz,
                        "businessType" to safeType,
                        "landmark" to safeLandmark,
                        "shopPhotoBase64" to shopPhotoBase64,
                        "photoVerified" to true,
                        "latitude" to lat,
                        "longitude" to lng,
                        "locality" to safeLocality,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "uid" to uid,
                        "businessName" to safeBiz,
                        "businessType" to safeType,
                        "landmark" to safeLandmark,
                        "shopPhotoBase64" to shopPhotoBase64,
                        "photoVerified" to true,
                        "latitude" to lat,
                        "longitude" to lng,
                        "locality" to safeLocality,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun postJob(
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
        latitude: Double? = null,
        longitude: Double? = null,
        locality: String? = null,
        preAllocatedJobId: String? = null,
        createdAtMillis: Long = System.currentTimeMillis(),
        payoutCycle: String = "Monthly",
        salarySlab: String = "",
        salaryNotes: String = "",
        weeklyOff: String = "Sunday Off",
        experienceRequired: String = "Fresher OK",
        skillsRequired: List<String> = emptyList(),
        jobHighlights: String = "",
        aboutShop: String = "",
        voiceNoteUrl: String = "",
        voiceNoteBase64: String = "",
        voiceNoteTranscript: String = "",
        voiceNoteDurationSec: Int = 0
    ): Result<JobPosting> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        var docPath = "jobs"
        return try {
            require(shopPhotoBase64.isNotBlank()) {
                "Shop photo is mandatory — upload a real photo of your shop to post"
            }
            require(shopPhotoBase64.length <= 300_000) {
                "Shop photo is too large. Please select another photo."
            }
            val safeTitle = title.trim().take(80)
            require(safeTitle.length >= 2) { "Please select or enter a role title" }
            val safeBiz = businessName.trim().ifBlank { "Local Shop" }.take(80)
            val safeLandmark = landmark.trim().ifBlank { "Wellesley Ganj" }.take(120)
            val safePay = payAmount.coerceIn(100, 200000)
            val safeLocality = (locality?.takeIf { it.isNotBlank() } ?: LocationHelper.normalizeLocality(safeLandmark)).take(80)
            val (lat, lng) = LocationHelper.resolveCoordinates(latitude, longitude, safeLocality)
            val safePhone = employerPhone.ifBlank { "+919839001122" }.take(20)
            val safeDate = date.ifBlank { "Tomorrow" }.take(40)
            val safeTiming = shiftTiming.ifBlank { "9 AM - 6 PM" }.take(60)
            val safeMonths = if (hireType == "fixed_month") (durationMonths ?: 1).coerceIn(1, 24) else null
            val safePayout = if (payoutCycle in listOf("Monthly", "Weekly", "Daily")) payoutCycle else "Monthly"
            val safeSlab = salarySlab.trim().take(60)
            val safeSalaryNotes = salaryNotes.trim().take(240)
            val safeWeeklyOff = weeklyOff.trim().ifBlank { "Sunday Off" }.take(60)
            val safeExp = experienceRequired.trim().ifBlank { "Fresher OK" }.take(40)
            val safeSkills = skillsRequired.map { it.trim().take(40) }.filter { it.isNotBlank() }.take(12)
            val safeHighlights = jobHighlights.trim().take(800)
            val safeAboutShop = aboutShop.trim().take(800)
            val safeVoiceUrl = voiceNoteUrl.trim().take(400)
            val safeVoiceB64 = if (voiceNoteBase64.length <= 220_000) voiceNoteBase64 else ""
            val safeTranscript = voiceNoteTranscript.trim().take(1500)
            val safeVoiceDur = voiceNoteDurationSec.coerceIn(0, 120)

            val docRef = if (!preAllocatedJobId.isNullOrBlank()) {
                db.collection("jobs").document(preAllocatedJobId)
            } else {
                db.collection("jobs").document()
            }
            docPath = docRef.path

            // Warm decoded bitmap LruCache for instant rendering in the feed
            ImageCompressor.preCacheJobShopPhoto(docRef.id, shopPhotoBase64)

            val rawPayload = mutableMapOf<String, Any?>(
                "employerId" to uid,
                "employerPhone" to safePhone,
                "businessName" to safeBiz,
                "shopPhotoBase64" to shopPhotoBase64,
                "title" to safeTitle,
                "hireType" to hireType,
                "durationMonths" to safeMonths,
                "payAmount" to safePay,
                "payUnit" to payUnit,
                "date" to safeDate,
                "shiftTiming" to safeTiming,
                "landmark" to safeLandmark,
                "distanceKm" to "0.5 km",
                "latitude" to lat,
                "longitude" to lng,
                "locality" to safeLocality,
                "spotsLeft" to 1,
                "status" to "active",
                "createdAtMillis" to createdAtMillis,
                "payoutCycle" to safePayout,
                "salarySlab" to safeSlab.ifBlank { null },
                "salaryNotes" to safeSalaryNotes.ifBlank { null },
                "weeklyOff" to safeWeeklyOff,
                "experienceRequired" to safeExp,
                "skillsRequired" to safeSkills,
                "jobHighlights" to safeHighlights.ifBlank { null },
                "aboutShop" to safeAboutShop.ifBlank { null },
                "voiceNoteUrl" to safeVoiceUrl.ifBlank { null },
                "voiceNoteTranscript" to safeTranscript.ifBlank { null },
                "voiceNoteDurationSec" to safeVoiceDur,
                "hasVoiceAudio" to safeVoiceB64.isNotBlank(),
                "shopRating" to 4.8,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            val cleanPayload = rawPayload.filterValues { it != null } as Map<String, Any>
            docRef.set(cleanPayload).await()

            // Store compressed 16kbps AAC voice clip in lazy subcollection jobs/{jobId}/media/audio
            if (safeVoiceB64.isNotBlank()) {
                val audioPayload = mapOf(
                    "employerId" to uid,
                    "jobId" to docRef.id,
                    "voiceNoteBase64" to safeVoiceB64,
                    "durationSec" to safeVoiceDur.coerceIn(1, 60),
                    "format" to "aac_16kbps_mono",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.collection("media").document("audio").set(audioPayload).await()
            }

            // Persist photo and shop location onto employer profile for automatic reuse
            saveEmployerProfile(
                businessName = safeBiz,
                businessType = businessType,
                landmark = safeLandmark,
                shopPhotoBase64 = shopPhotoBase64,
                latitude = lat,
                longitude = lng,
                locality = safeLocality
            )

            Result.success(
                JobPosting(
                    id = docRef.id,
                    employerId = uid,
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
                    locality = safeLocality,
                    spotsLeft = 1,
                    status = "active",
                    createdAtMillis = createdAtMillis,
                    payoutCycle = safePayout,
                    salarySlab = safeSlab,
                    salaryNotes = safeSalaryNotes,
                    weeklyOff = safeWeeklyOff,
                    experienceRequired = safeExp,
                    skillsRequired = safeSkills,
                    jobHighlights = safeHighlights,
                    aboutShop = safeAboutShop,
                    voiceNoteUrl = safeVoiceUrl,
                    voiceNoteBase64 = safeVoiceB64,
                    voiceNoteTranscript = safeTranscript,
                    voiceNoteDurationSec = safeVoiceDur,
                    hasVoiceAudio = safeVoiceB64.isNotBlank(),
                    shopRating = 4.8
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun applyToJob(
        job: JobPosting,
        user: UserProfile?,
        workerProfile: WorkerProfile?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Please sign in before applying."))
        val appId = "${job.id}_$uid"
        val docPath = "applications/$appId"
        return try {
            require(job.id.isNotBlank()) { "Job ID cannot be blank" }
            val appDocRef = db.collection("applications").document(appId)
            if (appDocRef.get().await().exists()) {
                return Result.failure(IllegalStateException("You have already applied to this shift."))
            }
            val workerLocality = (user?.locality?.takeIf { it.isNotBlank() }
                ?: user?.area?.takeIf { it.isNotBlank() }
                ?: workerProfile?.locality?.takeIf { it.isNotBlank() }
                ?: "Wellesley Ganj").take(80)
            val (wLat, wLng) = LocationHelper.resolveCoordinates(
                latitude = user?.latitude ?: workerProfile?.latitude,
                longitude = user?.longitude ?: workerProfile?.longitude,
                fallbackAreaOrLandmark = workerLocality
            )
            val (jLat, jLng) = LocationHelper.resolveCoordinates(
                latitude = job.latitude,
                longitude = job.longitude,
                fallbackAreaOrLandmark = job.locality.ifBlank { job.landmark }
            )
            val computedDist = LocationHelper.calculateDistanceKm(wLat, wLng, jLat, jLng)
            val distText = computedDist?.let { LocationHelper.formatDistanceKm(it) } ?: "0.9 km"

            val payload = mapOf(
                "jobId" to job.id,
                "jobTitle" to job.title.take(80),
                "employerId" to job.employerId,
                "employerPhone" to job.employerPhone.take(20),
                "businessName" to job.businessName.take(80),
                "workerId" to uid,
                "workerName" to (user?.name?.ifBlank { "TurantStaff Worker" } ?: "TurantStaff Worker").take(60),
                "workerPhone" to (user?.phone?.ifBlank { "+919811223344" } ?: "+919811223344").take(20),
                "workerSkills" to (workerProfile?.skills ?: listOf("Shop Helper", "Packing")).take(10),
                "workerVerified" to (workerProfile?.idVerified ?: true),
                "workerRating" to (workerProfile?.reliabilityScore ?: 4.9),
                "workerDistanceKm" to distText.take(20),
                "workerLatitude" to wLat,
                "workerLongitude" to wLng,
                "workerLocality" to workerLocality,
                "payAmount" to job.payAmount,
                "payUnit" to job.payUnit,
                "hireType" to job.hireType,
                "date" to job.date.take(40),
                "shiftTiming" to job.shiftTiming.take(60),
                "landmark" to job.landmark.take(120),
                "status" to "applied",
                "contactUnlocked" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            appDocRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun unlockApplicantContact(applicationId: String): Result<Unit> {
        val docPath = "applications/$applicationId"
        return try {
            requireUserId()
            require(applicationId.isNotBlank())
            db.collection("applications").document(applicationId).update(
                mapOf(
                    "contactUnlocked" to true,
                    "status" to "accepted",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun confirmMorningCheckIn(applicationId: String): Result<Unit> {
        val docPath = "applications/$applicationId"
        return try {
            requireUserId()
            require(applicationId.isNotBlank())
            db.collection("applications").document(applicationId).update(
                mapOf(
                    "status" to "confirmed_morning",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markShiftCompleted(applicationId: String): Result<Unit> {
        val docPath = "applications/$applicationId"
        return try {
            requireUserId()
            require(applicationId.isNotBlank())
            db.collection("applications").document(applicationId).update(
                mapOf(
                    "status" to "completed",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun seedDemoJobsIfEmpty(context: Context, userPhone: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        return try {
            val existing = db.collection("jobs")
                .whereIn("status", listOf("open", "active"))
                .limit(1)
                .get()
                .await()
            if (!existing.isEmpty) return Result.success(Unit)

            val (kiranaB64, garmentB64, warehouseB64) = withContext(Dispatchers.IO) {
                Triple(
                    ImageCompressor.compressDrawableToBase64(context, R.drawable.img_shop_kirana),
                    ImageCompressor.compressDrawableToBase64(context, R.drawable.img_shop_garments),
                    ImageCompressor.compressDrawableToBase64(context, R.drawable.img_shop_warehouse)
                )
            }

            val safePhone = userPhone.ifBlank { "+919839451122" }.take(20)
            val demoJobs = listOf(
                "demo_kirana_1" to mapOf(
                    "employerId" to uid,
                    "employerPhone" to safePhone,
                    "businessName" to "Shree Ganesh Kirana & General Store",
                    "shopPhotoBase64" to kiranaB64,
                    "title" to "Shop Helper & Stocking",
                    "hireType" to "one_day",
                    "payAmount" to 550,
                    "payUnit" to "per_day",
                    "date" to "Today • Same-Day UPI",
                    "shiftTiming" to "9 AM – 7 PM",
                    "landmark" to "Wellesley Ganj Main Road",
                    "distanceKm" to "0.6 km",
                    "latitude" to 25.1460,
                    "longitude" to 82.5690,
                    "locality" to "Wellesley Ganj",
                    "spotsLeft" to 1,
                    "status" to "open",
                    "payoutCycle" to "Daily",
                    "salarySlab" to "₹400–₹500/day",
                    "salaryNotes" to "₹550 same-day cash/UPI + evening chai",
                    "weeklyOff" to "Sunday Off",
                    "experienceRequired" to "Fresher OK",
                    "skillsRequired" to listOf("Packing", "Shop Helper", "Customer Handling"),
                    "jobHighlights" to "Help pack customer grocery bags, arrange shelves, and deliver nearby orders.",
                    "aboutShop" to "Trusted family-run kirana store on Wellesley Ganj Main Road for 18+ years.",
                    "voiceNoteTranscript" to "Namaste, hamari Shree Ganesh Kirana dukan Wellesley Ganj mein hai. Aaj aur kal ke liye ek helper chahiye subah 9 se shaam 7 baje tak, 550 rupaye roz turant UPI milega.",
                    "voiceNoteDurationSec" to 14,
                    "shopRating" to 4.9,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "demo_garments_2" to mapOf(
                    "employerId" to uid,
                    "employerPhone" to safePhone,
                    "businessName" to "Mahalaxmi Bangles & Saree Emporium",
                    "shopPhotoBase64" to garmentB64,
                    "title" to "Counter Staff (Festival Rush)",
                    "hireType" to "fixed_month",
                    "durationMonths" to 2,
                    "payAmount" to 13500,
                    "payUnit" to "per_month",
                    "date" to "2-Month Contract",
                    "shiftTiming" to "10 AM – 8 PM",
                    "landmark" to "Ghantaghar Market, Wellesley Ganj",
                    "distanceKm" to "0.9 km",
                    "latitude" to 25.1486,
                    "longitude" to 82.5724,
                    "locality" to "Wellesley Ganj",
                    "spotsLeft" to 2,
                    "status" to "open",
                    "payoutCycle" to "Monthly",
                    "salarySlab" to "₹12,000–₹15,000/mo",
                    "salaryNotes" to "₹13,500/month fixed + festival sales bonus",
                    "weeklyOff" to "Monday Off",
                    "experienceRequired" to "6+ Months",
                    "skillsRequired" to listOf("Counter", "Customer Handling", "Sales"),
                    "jobHighlights" to "Show sarees & bangles to customers, maintain display racks, and assist billing.",
                    "aboutShop" to "Popular garment & bangle showroom in Ghantaghar Market.",
                    "voiceNoteTranscript" to "Mahalaxmi Emporium Ghantaghar ke liye 2 counter staff chahiye, subah 10 se raat 8 baje tak, 13500 rupaye mahina aur Somvar chutti.",
                    "voiceNoteDurationSec" to 12,
                    "shopRating" to 4.8,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "demo_warehouse_3" to mapOf(
                    "employerId" to uid,
                    "employerPhone" to safePhone,
                    "businessName" to "FastKart Local Parcel Godown",
                    "shopPhotoBase64" to warehouseB64,
                    "title" to "Urgent Parcel Packing Helper",
                    "hireType" to "one_day",
                    "payAmount" to 650,
                    "payUnit" to "per_day",
                    "date" to "Tomorrow • Cash/UPI",
                    "shiftTiming" to "9 AM – 7 PM",
                    "landmark" to "Station Road Depot, Teliyaganj",
                    "distanceKm" to "1.4 km",
                    "latitude" to 25.1388,
                    "longitude" to 82.5594,
                    "locality" to "Teliyaganj",
                    "spotsLeft" to 1,
                    "status" to "open",
                    "payoutCycle" to "Daily",
                    "salarySlab" to "₹400–₹500/day",
                    "salaryNotes" to "₹650/day + ₹100 overtime after 7 PM",
                    "weeklyOff" to "Sunday Off",
                    "experienceRequired" to "Fresher OK",
                    "skillsRequired" to listOf("Packing", "Scanning", "Loading"),
                    "jobHighlights" to "Sort parcel boxes by pincode, tape cartons, and load local delivery vans.",
                    "aboutShop" to "Clean, organized local parcel hub near Teliyaganj Station Road.",
                    "voiceNoteTranscript" to "Teliyaganj godown mein parcel packing ke liye helper chahiye, 650 rupaye daily payout sham ko mil jayega.",
                    "voiceNoteDurationSec" to 10,
                    "shopRating" to 4.7,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "demo_fulltime_4" to mapOf(
                    "employerId" to uid,
                    "employerPhone" to safePhone,
                    "businessName" to "Agarwal Provision & Mart",
                    "shopPhotoBase64" to kiranaB64,
                    "title" to "Full-Time Delivery & Store Boy",
                    "hireType" to "full_time",
                    "payAmount" to 12000,
                    "payUnit" to "per_month",
                    "date" to "Full-Time • Weekly Off",
                    "shiftTiming" to "9 AM – 7 PM",
                    "landmark" to "Near Civil Lines Crossing",
                    "distanceKm" to "1.8 km",
                    "latitude" to 25.1332,
                    "longitude" to 82.5644,
                    "locality" to "Civil Lines",
                    "spotsLeft" to 1,
                    "status" to "open",
                    "payoutCycle" to "Monthly",
                    "salarySlab" to "₹10,000–₹12,000/mo",
                    "salaryNotes" to "₹12,000/mo + fuel allowance for nearby delivery",
                    "weeklyOff" to "Sunday Off",
                    "experienceRequired" to "Fresher OK",
                    "skillsRequired" to listOf("Delivery", "Packing", "Shop Helper"),
                    "jobHighlights" to "Deliver local grocery orders within 2 km and help stock aisles in store.",
                    "aboutShop" to "Modern neighborhood supermarket near Civil Lines Crossing.",
                    "voiceNoteTranscript" to "Civil Lines Agarwal Mart ke liye full time delivery aur store helper chahiye, 12000 mahina milega aur Ravivar chutti.",
                    "voiceNoteDurationSec" to 11,
                    "shopRating" to 4.9,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val batch = db.batch()
            demoJobs.forEach { (docId, payload) ->
                batch.set(db.collection("jobs").document(docId), payload)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "jobs")
            Result.failure(e)
        }
    }

    fun observeShopReviews(employerId: String): Flow<List<ShopReview>> = flow {
        if (employerId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "shop_reviews"
        emitAll(
            db.collection("shop_reviews")
                .whereEqualTo("employerId", employerId)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    snapshot.toObjects(ShopReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, auth.currentUser?.uid.orEmpty()) }
        )
    }

    suspend fun submitShopReview(
        employerId: String,
        businessName: String,
        workerName: String,
        rating: Int,
        comment: String,
        roleWorked: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Please sign in to post a review."))
        val reviewId = "${employerId}_$uid"
        val docPath = "shop_reviews/$reviewId"
        return try {
            val safeComment = comment.trim().take(300)
            require(safeComment.length >= 2) { "Please write a short review comment" }
            val safeRating = rating.coerceIn(1, 5)
            val safeBiz = businessName.trim().ifBlank { "Local Shop" }.take(80)
            val safeWorker = workerName.trim().ifBlank { "TurantStaff Worker" }.take(60)
            val safeRole = roleWorked.trim().take(80)

            val docRef = db.collection("shop_reviews").document(reviewId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val rawUpdate = mutableMapOf<String, Any?>(
                    "rating" to safeRating,
                    "comment" to safeComment,
                    "roleWorked" to safeRole.ifBlank { null },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                @Suppress("UNCHECKED_CAST")
                docRef.update(rawUpdate.filterValues { it != null } as Map<String, Any>).await()
            } else {
                val rawCreate = mutableMapOf<String, Any?>(
                    "employerId" to employerId,
                    "businessName" to safeBiz,
                    "workerId" to uid,
                    "workerName" to safeWorker,
                    "rating" to safeRating,
                    "comment" to safeComment,
                    "roleWorked" to safeRole.ifBlank { null },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                @Suppress("UNCHECKED_CAST")
                docRef.set(rawCreate.filterValues { it != null } as Map<String, Any>).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeFollowedShopIds(uid: String): Flow<Set<String>> = flow {
        if (uid.isBlank()) {
            emit(emptySet())
            return@flow
        }
        val path = "shop_follows"
        emitAll(
            db.collection("shop_follows")
                .whereEqualTo("workerId", uid)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    snapshot.documents.mapNotNullTo(HashSet()) { it.getString("employerId") }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun toggleFollowShop(
        employerId: String,
        businessName: String,
        currentlyFollowing: Boolean
    ): Result<Boolean> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Please sign in first."))
        val followId = "${employerId}_$uid"
        val docPath = "shop_follows/$followId"
        return try {
            val docRef = db.collection("shop_follows").document(followId)
            if (currentlyFollowing) {
                docRef.delete().await()
                Result.success(false)
            } else {
                docRef.set(
                    mapOf(
                        "employerId" to employerId,
                        "businessName" to businessName.trim().ifBlank { "Local Shop" }.take(80),
                        "workerId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeSavedJobIds(uid: String): Flow<Set<String>> = flow {
        if (uid.isBlank()) {
            emit(emptySet())
            return@flow
        }
        val path = "saved_jobs"
        emitAll(
            db.collection("saved_jobs")
                .whereEqualTo("workerId", uid)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    snapshot.documents.mapNotNullTo(HashSet()) { it.getString("jobId") }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun toggleSaveJob(jobId: String, currentlySaved: Boolean): Result<Boolean> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Please sign in first."))
        val savedId = "${jobId}_$uid"
        val docPath = "saved_jobs/$savedId"
        return try {
            val docRef = db.collection("saved_jobs").document(savedId)
            if (currentlySaved) {
                docRef.delete().await()
                Result.success(false)
            } else {
                docRef.set(
                    mapOf(
                        "jobId" to jobId,
                        "workerId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
