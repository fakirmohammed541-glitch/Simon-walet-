package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val referralCode: String = "",
    val referredByCode: String? = null,
    val language: String = "ar",
    val accountStatus: String = "active",
    @ServerTimestamp val deletionRequestedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PointsBalance(
    @DocumentId val id: String = "",
    val userId: String = "",
    val currentBalance: Long = 0L,
    val totalEarned: Long = 0L,
    val adsEarned: Long = 0L,
    val tasksEarned: Long = 0L,
    val referralsEarned: Long = 0L,
    val totalRedeemed: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PointTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "ad_reward",
    val amount: Long = 0L,
    val sourceId: String = "",
    val description: String = "",
    val status: String = "verified",
    val verificationMethod: String = "server_verified",
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class TaskCategory(val wireName: String) {
    WATCH_AD("watch_ad"),
    SIMPLE("simple"),
    DAILY("daily"),
    REFERRAL("referral");

    companion object {
        fun fromWire(value: String): TaskCategory =
            entries.firstOrNull { it.wireName == value } ?: SIMPLE
    }
}

@Keep
@IgnoreExtraProperties
data class TaskItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "simple",
    val rewardPoints: Long = 0L,
    val active: Boolean = true,
    val repeatableDaily: Boolean = false,
    val actionHint: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdvertisementItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val adUnitId: String = "",
    val rewardPoints: Long = 0L,
    val active: Boolean = true,
    val oneTimePerDay: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdClaim(
    @DocumentId val id: String = "",
    val userId: String = "",
    val adId: String = "",
    val adUnitId: String = "",
    val requestedPoints: Long = 0L,
    val status: String = "pending_verification",
    val claimNonce: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TaskClaim(
    @DocumentId val id: String = "",
    val userId: String = "",
    val taskId: String = "",
    val taskTitle: String = "",
    val requestedPoints: Long = 0L,
    val proofNote: String = "",
    val status: String = "pending_verification",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RewardItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val requiredPoints: Long = 0L,
    val madValueLabel: String = "",
    val paymentMethod: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RedemptionRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val rewardId: String = "",
    val rewardTitle: String = "",
    val pointsCost: Long = 0L,
    val madValueLabel: String = "",
    val paymentMethod: String = "",
    val destinationInfo: String = "",
    val status: String = "pending",
    val adminNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReferralRecord(
    @DocumentId val id: String = "",
    val referrerId: String = "",
    val referredUserId: String = "",
    val referralCode: String = "",
    val rewardPoints: Long = 0L,
    val status: String = "pending_verification",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
