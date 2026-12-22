package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AdClaim
import com.example.data.model.AdvertisementItem
import com.example.data.model.PointTransaction
import com.example.data.model.PointsBalance
import com.example.data.model.RedemptionRequest
import com.example.data.model.ReferralRecord
import com.example.data.model.RewardItem
import com.example.data.model.TaskClaim
import com.example.data.model.TaskItem
import com.example.data.model.UserProfile
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class SimonWalletRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun todayKey(): String =
        SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())

    private fun generateReferralCode(uid: String): String {
        val clean = uid.replace(Regex("[^a-zA-Z0-9]"), "").uppercase(Locale.US)
        val suffix = if (clean.length >= 6) clean.take(6) else clean.padEnd(6, 'W')
        return "SM$suffix"
    }

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, OperationType.LIST, path)
            }
            throw error
        }

    // --- User Initialization & Profile ---

    suspend fun ensureUserInitialized(preferredLanguage: String = "ar", pendingReferralCode: String? = null): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val userPath = "users/$uid"
        return try {
            val user = auth.currentUser ?: error("Missing user")
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()

            if (!snap.exists()) {
                val displayName = user.displayName?.takeIf { it.isNotBlank() }?.take(80)
                    ?: user.email?.substringBefore("@")?.take(80)
                    ?: "Simon User"
                val email = user.email?.takeIf { it.isNotBlank() } ?: "$uid@users.simonwallet.ma"
                val referralCode = generateReferralCode(uid)
                val lang = if (preferredLanguage == "en") "en" else "ar"

                val userPayload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "email" to email,
                    "referralCode" to referralCode,
                    "language" to lang,
                    "accountStatus" to "active",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(userPayload).await()

                val codeRef = db.collection("referral_codes").document(referralCode)
                if (!codeRef.get().await().exists()) {
                    codeRef.set(
                        mapOf(
                            "code" to referralCode,
                            "ownerId" to uid,
                            "active" to true,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            val balRef = db.collection("points_balances").document(uid)
            if (!balRef.get().await().exists()) {
                balRef.set(
                    mapOf(
                        "userId" to uid,
                        "currentBalance" to 0L,
                        "totalEarned" to 0L,
                        "adsEarned" to 0L,
                        "tasksEarned" to 0L,
                        "referralsEarned" to 0L,
                        "totalRedeemed" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (!pendingReferralCode.isNullOrBlank()) {
                applyReferralCode(pendingReferralCode)
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    suspend fun checkIsAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        if (user.isEmailVerified && user.email.equals("fakirmohammed541@gmail.com", ignoreCase = true)) {
            return true
        }
        return try {
            db.collection("admins").document(user.uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, path)
        )
    }

    fun observeBalance(userId: String): Flow<PointsBalance> = flow {
        val uid = requireUserId()
        val path = "points_balances/$userId"
        emitAll(
            db.collection("points_balances").document(userId)
                .snapshots()
                .map { snap ->
                    snap.toObject(PointsBalance::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: PointsBalance(userId = userId)
                }
                .logFirestoreErrors(uid, path)
        )
    }

    fun observeTransactions(userId: String): Flow<List<PointTransaction>> = flow {
        val uid = requireUserId()
        val path = "transactions"
        emitAll(
            db.collection("transactions")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PointTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, path)
        )
    }

    suspend fun updateUserLanguage(language: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val normalized = if (language == "en") "en" else "ar"
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "language" to normalized,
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

    suspend fun updateDisplayName(newName: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val trimmed = newName.trim()
            require(trimmed.length in 1..80) { "Name must be between 1 and 80 characters" }
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "displayName" to trimmed,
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

    suspend fun requestAccountDeletion(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "accountStatus" to "deletion_requested",
                        "deletionRequestedAt" to FieldValue.serverTimestamp(),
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

    // --- Advertisements & Claims ---

    fun observeActiveAds(): Flow<List<AdvertisementItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("advertisements")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdvertisementItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.rewardPoints }
                }
                .logFirestoreErrors(uid, "advertisements")
        )
    }

    fun observeUserAdClaims(userId: String): Flow<List<AdClaim>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("ad_claims")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdClaim::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, "ad_claims")
        )
    }

    /**
     * Called ONLY after Google AdMob SDK invokes OnUserEarnedRewardListener.
     * Deterministic doc ID prevents duplicate rewards for the same ad placement.
     */
    suspend fun submitAdCompletionClaim(
        ad: AdvertisementItem,
        claimNonce: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val claimId = if (ad.oneTimePerDay) "${uid}_${ad.id}_${todayKey()}" else "${uid}_${ad.id}"
        val path = "ad_claims/$claimId"
        return try {
            val docRef = db.collection("ad_claims").document(claimId)
            if (docRef.get().await().exists()) {
                return Result.failure(IllegalStateException("Already claimed for this advertisement"))
            }
            val payload = mapOf(
                "userId" to uid,
                "adId" to ad.id,
                "adUnitId" to ad.adUnitId,
                "requestedPoints" to ad.rewardPoints,
                "status" to "pending_verification",
                "claimNonce" to claimNonce.take(120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Tasks & Claims ---

    fun observeActiveTasks(): Flow<List<TaskItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("tasks")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TaskItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.rewardPoints }
                }
                .logFirestoreErrors(uid, "tasks")
        )
    }

    fun observeUserTaskClaims(userId: String): Flow<List<TaskClaim>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("task_claims")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TaskClaim::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, "task_claims")
        )
    }

    suspend fun submitTaskClaim(task: TaskItem, proofNote: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val claimId = if (task.repeatableDaily) "${uid}_${task.id}_${todayKey()}" else "${uid}_${task.id}"
        val path = "task_claims/$claimId"
        return try {
            val docRef = db.collection("task_claims").document(claimId)
            if (docRef.get().await().exists()) {
                return Result.failure(IllegalStateException("Task already submitted"))
            }
            val payload = mapOf(
                "userId" to uid,
                "taskId" to task.id,
                "taskTitle" to task.title.take(120),
                "requestedPoints" to task.rewardPoints,
                "proofNote" to proofNote.trim().take(300),
                "status" to "pending_verification",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Rewards & Redemptions ---

    fun observeActiveRewards(): Flow<List<RewardItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("rewards")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(RewardItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.requiredPoints }
                }
                .logFirestoreErrors(uid, "rewards")
        )
    }

    fun observeUserRedemptions(userId: String): Flow<List<RedemptionRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("redemption_requests")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(RedemptionRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, "redemption_requests")
        )
    }

    suspend fun submitRedemptionRequest(
        reward: RewardItem,
        destinationInfo: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val reqId = "red_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "redemption_requests/$reqId"
        return try {
            val cleanedDestination = destinationInfo.trim()
            require(cleanedDestination.length in 3..160) { "Destination details must be 3-160 characters" }

            val payload = mapOf(
                "userId" to uid,
                "rewardId" to reward.id,
                "rewardTitle" to reward.title.take(100),
                "pointsCost" to reward.requiredPoints,
                "madValueLabel" to reward.madValueLabel.take(64),
                "paymentMethod" to reward.paymentMethod.take(80),
                "destinationInfo" to cleanedDestination,
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("redemption_requests").document(reqId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Referrals ---

    fun observeUserReferrals(userId: String): Flow<List<ReferralRecord>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("referral_records")
                .whereEqualTo("referrerId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, "referral_records")
        )
    }

    suspend fun applyReferralCode(rawCode: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val code = rawCode.trim().uppercase(Locale.US)
        val path = "referral_records/$uid"
        return try {
            require(code.matches(Regex("^[a-zA-Z0-9_\\-]{4,32}$"))) { "Invalid referral code format" }

            val refDoc = db.collection("referral_records").document(uid)
            if (refDoc.get().await().exists()) {
                return Result.failure(IllegalStateException("Referral already applied for this account"))
            }

            val codeSnap = db.collection("referral_codes").document(code).get().await()
            if (!codeSnap.exists() || codeSnap.getBoolean("active") != true) {
                return Result.failure(IllegalStateException("Referral code not found or inactive"))
            }
            val ownerId = codeSnap.getString("ownerId")
                ?: return Result.failure(IllegalStateException("Invalid referral owner"))
            if (ownerId == uid) {
                return Result.failure(IllegalStateException("Self-referral is not allowed"))
            }

            val payload = mapOf(
                "referrerId" to ownerId,
                "referredUserId" to uid,
                "referralCode" to code,
                "rewardPoints" to 50L,
                "status" to "pending_verification",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            refDoc.set(payload).await()

            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "referredByCode" to code,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Admin Management Operations ---

    fun observeAllUsersAdmin(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, "users")
        )
    }

    fun observeAllTasksAdmin(): Flow<List<TaskItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("tasks")
                .snapshots()
                .map { snap ->
                    snap.toObjects(TaskItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, "tasks")
        )
    }

    fun observeAllAdsAdmin(): Flow<List<AdvertisementItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("advertisements")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdvertisementItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, "advertisements")
        )
    }

    fun observeAllRewardsAdmin(): Flow<List<RewardItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("rewards")
                .snapshots()
                .map { snap ->
                    snap.toObjects(RewardItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.requiredPoints }
                }
                .logFirestoreErrors(uid, "rewards")
        )
    }

    fun observeAllRedemptionsAdmin(): Flow<List<RedemptionRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("redemption_requests")
                .snapshots()
                .map { snap ->
                    snap.toObjects(RedemptionRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, "redemption_requests")
        )
    }

    fun observePendingAdClaimsAdmin(): Flow<List<AdClaim>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("ad_claims")
                .whereEqualTo("status", "pending_verification")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdClaim::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, "ad_claims")
        )
    }

    fun observePendingTaskClaimsAdmin(): Flow<List<TaskClaim>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("task_claims")
                .whereEqualTo("status", "pending_verification")
                .snapshots()
                .map { snap ->
                    snap.toObjects(TaskClaim::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, "task_claims")
        )
    }

    fun observePendingReferralsAdmin(): Flow<List<ReferralRecord>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("referral_records")
                .whereEqualTo("status", "pending_verification")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, "referral_records")
        )
    }

    fun observeAllTransactionsAdmin(): Flow<List<PointTransaction>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("transactions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PointTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, "transactions")
        )
    }

    suspend fun saveTaskAdmin(
        taskId: String?,
        title: String,
        description: String,
        category: String,
        rewardPoints: Long,
        active: Boolean,
        repeatableDaily: Boolean,
        actionHint: String?
    ): Result<Unit> {
        val id = taskId?.takeIf { it.isNotBlank() }
            ?: "task_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "tasks/$id"
        return try {
            val docRef = db.collection("tasks").document(id)
            if (taskId.isNullOrBlank()) {
                val payload = mapOf(
                    "title" to title.trim().take(100),
                    "description" to description.trim().take(400),
                    "category" to category,
                    "rewardPoints" to rewardPoints,
                    "active" to active,
                    "repeatableDaily" to repeatableDaily,
                    "actionHint" to actionHint?.trim()?.takeIf { it.isNotEmpty() }?.take(200),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "title" to title.trim().take(100),
                    "description" to description.trim().take(400),
                    "category" to category,
                    "rewardPoints" to rewardPoints,
                    "active" to active,
                    "repeatableDaily" to repeatableDaily,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!actionHint.isNullOrBlank()) {
                    updates["actionHint"] = actionHint.trim().take(200)
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAdAdmin(
        adId: String?,
        title: String,
        description: String,
        adUnitId: String,
        rewardPoints: Long,
        active: Boolean,
        oneTimePerDay: Boolean
    ): Result<Unit> {
        val id = adId?.takeIf { it.isNotBlank() }
            ?: "ad_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "advertisements/$id"
        return try {
            val docRef = db.collection("advertisements").document(id)
            if (adId.isNullOrBlank()) {
                docRef.set(
                    mapOf(
                        "title" to title.trim().take(100),
                        "description" to description.trim().take(300),
                        "adUnitId" to adUnitId.trim().take(100),
                        "rewardPoints" to rewardPoints,
                        "active" to active,
                        "oneTimePerDay" to oneTimePerDay,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to title.trim().take(100),
                        "description" to description.trim().take(300),
                        "adUnitId" to adUnitId.trim().take(100),
                        "rewardPoints" to rewardPoints,
                        "active" to active,
                        "oneTimePerDay" to oneTimePerDay,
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

    suspend fun saveRewardAdmin(
        rewardId: String?,
        title: String,
        description: String,
        requiredPoints: Long,
        madValueLabel: String,
        paymentMethod: String,
        active: Boolean
    ): Result<Unit> {
        val id = rewardId?.takeIf { it.isNotBlank() }
            ?: "rew_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "rewards/$id"
        return try {
            val docRef = db.collection("rewards").document(id)
            if (rewardId.isNullOrBlank()) {
                docRef.set(
                    mapOf(
                        "title" to title.trim().take(100),
                        "description" to description.trim().take(300),
                        "requiredPoints" to requiredPoints,
                        "madValueLabel" to madValueLabel.trim().take(64),
                        "paymentMethod" to paymentMethod.trim().take(80),
                        "active" to active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to title.trim().take(100),
                        "description" to description.trim().take(300),
                        "requiredPoints" to requiredPoints,
                        "madValueLabel" to madValueLabel.trim().take(64),
                        "paymentMethod" to paymentMethod.trim().take(80),
                        "active" to active,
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

    /**
     * Atomically verifies an AdClaim, increments user's points balance, and records a verified transaction.
     */
    suspend fun verifyAdClaimAdmin(claim: AdClaim, approve: Boolean): Result<Unit> {
        val path = "ad_claims/${claim.id}"
        return try {
            val claimRef = db.collection("ad_claims").document(claim.id)
            val balRef = db.collection("points_balances").document(claim.userId)
            val txRef = db.collection("transactions").document("tx_ad_${claim.id}")

            db.runTransaction { tx ->
                val claimSnap = tx.get(claimRef)
                if (!claimSnap.exists() || claimSnap.getString("status") != "pending_verification") {
                    throw IllegalStateException("Claim is no longer pending")
                }
                if (approve) {
                    val balSnap = tx.get(balRef)
                    val pts = claim.requestedPoints
                    if (!balSnap.exists()) {
                        tx.set(
                            balRef,
                            mapOf(
                                "userId" to claim.userId,
                                "currentBalance" to pts,
                                "totalEarned" to pts,
                                "adsEarned" to pts,
                                "tasksEarned" to 0L,
                                "referralsEarned" to 0L,
                                "totalRedeemed" to 0L,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        tx.update(
                            balRef,
                            mapOf(
                                "currentBalance" to FieldValue.increment(pts),
                                "totalEarned" to FieldValue.increment(pts),
                                "adsEarned" to FieldValue.increment(pts),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to claim.userId,
                            "type" to "ad_reward",
                            "amount" to pts,
                            "sourceId" to claim.adId,
                            "description" to "مكافأة مشاهدة إعلان (${claim.adId})",
                            "status" to "verified",
                            "verificationMethod" to "admin_approved",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        claimRef,
                        mapOf(
                            "status" to "verified",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.update(
                        claimRef,
                        mapOf(
                            "status" to "rejected",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun verifyTaskClaimAdmin(claim: TaskClaim, approve: Boolean): Result<Unit> {
        val path = "task_claims/${claim.id}"
        return try {
            val claimRef = db.collection("task_claims").document(claim.id)
            val balRef = db.collection("points_balances").document(claim.userId)
            val txRef = db.collection("transactions").document("tx_task_${claim.id}")

            db.runTransaction { tx ->
                val claimSnap = tx.get(claimRef)
                if (!claimSnap.exists() || claimSnap.getString("status") != "pending_verification") {
                    throw IllegalStateException("Task claim is no longer pending")
                }
                if (approve) {
                    val balSnap = tx.get(balRef)
                    val pts = claim.requestedPoints
                    if (!balSnap.exists()) {
                        tx.set(
                            balRef,
                            mapOf(
                                "userId" to claim.userId,
                                "currentBalance" to pts,
                                "totalEarned" to pts,
                                "adsEarned" to 0L,
                                "tasksEarned" to pts,
                                "referralsEarned" to 0L,
                                "totalRedeemed" to 0L,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        tx.update(
                            balRef,
                            mapOf(
                                "currentBalance" to FieldValue.increment(pts),
                                "totalEarned" to FieldValue.increment(pts),
                                "tasksEarned" to FieldValue.increment(pts),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to claim.userId,
                            "type" to "task_reward",
                            "amount" to pts,
                            "sourceId" to claim.taskId,
                            "description" to "مكافأة مهمة: ${claim.taskTitle}",
                            "status" to "verified",
                            "verificationMethod" to "admin_approved",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        claimRef,
                        mapOf(
                            "status" to "verified",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.update(
                        claimRef,
                        mapOf(
                            "status" to "rejected",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun verifyReferralAdmin(referral: ReferralRecord, rewardPoints: Long, approve: Boolean): Result<Unit> {
        val path = "referral_records/${referral.id}"
        return try {
            val refDoc = db.collection("referral_records").document(referral.id)
            val balRef = db.collection("points_balances").document(referral.referrerId)
            val txRef = db.collection("transactions").document("tx_ref_${referral.id}")

            db.runTransaction { tx ->
                val snap = tx.get(refDoc)
                if (!snap.exists() || snap.getString("status") != "pending_verification") {
                    throw IllegalStateException("Referral is no longer pending")
                }
                if (approve) {
                    val balSnap = tx.get(balRef)
                    if (balSnap.exists()) {
                        tx.update(
                            balRef,
                            mapOf(
                                "currentBalance" to FieldValue.increment(rewardPoints),
                                "totalEarned" to FieldValue.increment(rewardPoints),
                                "referralsEarned" to FieldValue.increment(rewardPoints),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to referral.referrerId,
                            "type" to "referral_reward",
                            "amount" to rewardPoints,
                            "sourceId" to referral.referredUserId,
                            "description" to "مكافأة إحالة صديق (${referral.referralCode})",
                            "status" to "verified",
                            "verificationMethod" to "admin_approved",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        refDoc,
                        mapOf(
                            "rewardPoints" to rewardPoints,
                            "status" to "verified",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.update(
                        refDoc,
                        mapOf(
                            "status" to "rejected",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewRedemptionAdmin(
        request: RedemptionRequest,
        newStatus: String,
        adminNote: String
    ): Result<Unit> {
        val path = "redemption_requests/${request.id}"
        return try {
            val reqRef = db.collection("redemption_requests").document(request.id)
            val balRef = db.collection("points_balances").document(request.userId)
            val txRef = db.collection("transactions").document("tx_red_${request.id}")

            db.runTransaction { tx ->
                val reqSnap = tx.get(reqRef)
                val currentStatus = reqSnap.getString("status")
                    ?: throw IllegalStateException("Request not found")
                if (currentStatus == "fulfilled" || currentStatus == "rejected") {
                    throw IllegalStateException("Request already finalized")
                }

                // Deduct balance only once when moving from pending -> approved or fulfilled
                if (currentStatus == "pending" && (newStatus == "approved" || newStatus == "fulfilled")) {
                    val balSnap = tx.get(balRef)
                    val currentBal = balSnap.getLong("currentBalance") ?: 0L
                    if (currentBal < request.pointsCost) {
                        throw IllegalStateException("Insufficient user balance")
                    }
                    tx.update(
                        balRef,
                        mapOf(
                            "currentBalance" to FieldValue.increment(-request.pointsCost),
                            "totalRedeemed" to FieldValue.increment(request.pointsCost),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to request.userId,
                            "type" to "redemption_debit",
                            "amount" to -request.pointsCost,
                            "sourceId" to request.id,
                            "description" to "استبدال مكافأة: ${request.rewardTitle} (${request.madValueLabel})",
                            "status" to "verified",
                            "verificationMethod" to "admin_approved",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val updates = mutableMapOf<String, Any>(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (adminNote.isNotBlank()) {
                    updates["adminNote"] = adminNote.trim().take(300)
                }
                tx.update(reqRef, updates)
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserStatusAdmin(targetUserId: String, newStatus: String): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            db.collection("users").document(targetUserId)
                .update(
                    mapOf(
                        "accountStatus" to newStatus,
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

    /**
     * Allows an admin to seed standard configurable catalog items (Tasks, AdMob Test Placement, Rewards)
     * without adding any fake user balances or fake transactions.
     */
    suspend fun seedStarterCatalogAdmin(): Result<Unit> {
        return try {
            val batch = db.batch()
            val adRef = db.collection("advertisements").document("admob_rewarded_main")
            batch.set(
                adRef,
                mapOf(
                    "title" to "إعلان الفيديو المكافئ الرئيسي",
                    "description" to "شاهد إعلان Google AdMob بالكامل للحصول على مكافأة النقاط",
                    "adUnitId" to "ca-app-pub-3940256099942544/5224354917",
                    "rewardPoints" to 25L,
                    "active" to true,
                    "oneTimePerDay" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )

            val taskDaily = db.collection("tasks").document("task_daily_checkin")
            batch.set(
                taskDaily,
                mapOf(
                    "title" to "تسجيل الحضور اليومي",
                    "description" to "سجل دخولك اليومي وأرسل تأكيد النشاط",
                    "category" to "daily",
                    "rewardPoints" to 15L,
                    "active" to true,
                    "repeatableDaily" to true,
                    "actionHint" to "اكتب: تم تسجيل الحضور اليومي",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )

            val taskSimple = db.collection("tasks").document("task_complete_profile")
            batch.set(
                taskSimple,
                mapOf(
                    "title" to "إكمال بيانات الملف الشخصي",
                    "description" to "حدّث اسمك المعروض وتأكد من تفعيل بريدك الإلكتروني",
                    "category" to "simple",
                    "rewardPoints" to 30L,
                    "active" to true,
                    "repeatableDaily" to false,
                    "actionHint" to "اكتب: تم التحقق من الملف الشخصي",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )

            val taskRef = db.collection("tasks").document("task_invite_friend")
            batch.set(
                taskRef,
                mapOf(
                    "title" to "دعوة صديق موثق",
                    "description" to "شارك رمز الإحالة الخاص بك مع صديق ليقوم بالتسجيل والتحقق",
                    "category" to "referral",
                    "rewardPoints" to 50L,
                    "active" to true,
                    "repeatableDaily" to false,
                    "actionHint" to "أدخل رمز الإحالة أو اسم الصديق المدعو",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )

            val reward1 = db.collection("rewards").document("reward_voucher_20mad")
            batch.set(
                reward1,
                mapOf(
                    "title" to "قسيمة رصيد رقمية 20 MAD",
                    "description" to "بطاقة تعبئة رقمية يحدد قيمتها وطريقة تسليمها مدير التطبيق",
                    "requiredPoints" to 1000L,
                    "madValueLabel" to "20 MAD",
                    "paymentMethod" to "تعبئة هاتف / قسيمة رقمية",
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )

            val reward2 = db.collection("rewards").document("reward_voucher_50mad")
            batch.set(
                reward2,
                mapOf(
                    "title" to "قسيمة مكافآت 50 MAD",
                    "description" to "مكافأة استبدال خاضعة للمراجعة والتأكيد من الإدارة",
                    "requiredPoints" to 2500L,
                    "madValueLabel" to "50 MAD",
                    "paymentMethod" to "تحويل / قسيمة رقمية معتمدة",
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "catalog_seed")
            Result.failure(e)
        }
    }
}
