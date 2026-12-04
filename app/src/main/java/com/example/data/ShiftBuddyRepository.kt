package com.example.data

import android.content.Context
import com.example.R
import com.example.model.EmployerProfile
import com.example.model.JobApplication
import com.example.model.JobPosting
import com.example.model.UserProfile
import com.example.model.WorkerProfile
import com.example.util.ImageCompressor
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class ShiftBuddyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
    }

    fun observeUser(uid: String): Flow<UserProfile?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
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

    fun observeOpenJobs(uid: String): Flow<List<JobPosting>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "jobs"
        emitAll(
            db.collection("jobs")
                .whereEqualTo("status", "open")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(JobPosting::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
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
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(JobPosting::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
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
        area: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            require(activeRole in listOf("employer", "worker")) { "Invalid role" }
            val safeName = name.trim().ifBlank { "TurantStaff User" }.take(60)
            val safeArea = area.trim().ifBlank { "Wellesley Ganj" }.take(80)
            val safePhone = phone.trim().ifBlank { auth.currentUser?.phoneNumber ?: "+919800000000" }.take(20)

            val userPayload = mapOf(
                "uid" to uid,
                "phone" to safePhone,
                "name" to safeName,
                "activeRole" to activeRole,
                "area" to safeArea,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).set(userPayload).await()

            // Create starter worker profile so worker feed & apply always have verified defaults
            val workerDoc = db.collection("worker_profiles").document(uid).get().await()
            if (!workerDoc.exists()) {
                val workerPayload = mapOf(
                    "uid" to uid,
                    "skills" to listOf("Shop Helper", "Packing"),
                    "expectedDailyPay" to 550,
                    "expectedMonthlyPay" to 12500,
                    "idVerified" to true,
                    "reliabilityScore" to 4.9,
                    "availableToday" to true,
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

    suspend fun updateUserDetails(name: String, area: String, phone: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val safeName = name.trim().take(60)
            require(safeName.isNotEmpty()) { "Name is required" }
            val safeArea = area.trim().ifBlank { "Wellesley Ganj" }.take(80)
            val safePhone = phone.trim().take(20)
            db.collection("users").document(uid).update(
                mapOf(
                    "name" to safeName,
                    "area" to safeArea,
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
        availableToday: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "worker_profiles/$uid"
        return try {
            val boundedSkills = skills.take(10)
            val daily = expectedDailyPay.coerceIn(100, 10000)
            val monthly = expectedMonthlyPay.coerceIn(1000, 200000)
            val docRef = db.collection("worker_profiles").document(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "skills" to boundedSkills,
                        "expectedDailyPay" to daily,
                        "expectedMonthlyPay" to monthly,
                        "availableToday" to availableToday,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "uid" to uid,
                        "skills" to boundedSkills,
                        "expectedDailyPay" to daily,
                        "expectedMonthlyPay" to monthly,
                        "idVerified" to true,
                        "reliabilityScore" to 4.9,
                        "availableToday" to availableToday,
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
        shopPhotoBase64: String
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
        landmark: String
    ): Result<Unit> {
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

            // Persist photo onto employer profile for automatic reuse
            saveEmployerProfile(
                businessName = safeBiz,
                businessType = businessType,
                landmark = safeLandmark,
                shopPhotoBase64 = shopPhotoBase64
            )

            val docRef = db.collection("jobs").document()
            docPath = docRef.path
            val rawPayload = mutableMapOf<String, Any?>(
                "employerId" to uid,
                "employerPhone" to employerPhone.ifBlank { "+919839001122" }.take(20),
                "businessName" to safeBiz,
                "shopPhotoBase64" to shopPhotoBase64,
                "title" to safeTitle,
                "hireType" to hireType,
                "durationMonths" to if (hireType == "fixed_month") (durationMonths ?: 1).coerceIn(1, 24) else null,
                "payAmount" to safePay,
                "payUnit" to payUnit,
                "date" to date.ifBlank { "Tomorrow" }.take(40),
                "shiftTiming" to shiftTiming.ifBlank { "9 AM - 6 PM" }.take(60),
                "landmark" to safeLandmark,
                "distanceKm" to "0.6 km",
                "spotsLeft" to 1,
                "status" to "open",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            val cleanPayload = rawPayload.filterValues { it != null } as Map<String, Any>
            docRef.set(cleanPayload).await()
            Result.success(Unit)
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
                "workerDistanceKm" to "0.9 km",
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
                .whereEqualTo("status", "open")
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
                    "shiftTiming" to "9:00 AM – 6:30 PM",
                    "landmark" to "Wellesley Ganj Main Road",
                    "distanceKm" to "0.7 km",
                    "spotsLeft" to 1,
                    "status" to "open",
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
                    "shiftTiming" to "10:30 AM – 8:30 PM",
                    "landmark" to "Ghantaghar Market, Wellesley Ganj",
                    "distanceKm" to "1.1 km",
                    "spotsLeft" to 2,
                    "status" to "open",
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
                    "shiftTiming" to "8:00 AM – 5:00 PM",
                    "landmark" to "Station Road Depot",
                    "distanceKm" to "1.5 km",
                    "spotsLeft" to 1,
                    "status" to "open",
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
                    "shiftTiming" to "9:30 AM – 7:30 PM",
                    "landmark" to "Near Civil Lines Crossing",
                    "distanceKm" to "1.8 km",
                    "spotsLeft" to 1,
                    "status" to "open",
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
}
