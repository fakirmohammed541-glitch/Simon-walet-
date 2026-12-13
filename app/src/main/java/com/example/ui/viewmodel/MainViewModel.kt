package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import com.example.data.repository.SimonWalletRepository
import com.example.ui.components.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: SimonWalletRepository,
    val currentUserId: String,
    private val initialLanguage: String,
    private val pendingReferralCode: String?
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _actionMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val actionMessage = _actionMessage.asSharedFlow()

    private val _isActionBusy = MutableStateFlow(false)
    val isActionBusy: StateFlow<Boolean> = _isActionBusy.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserInitialized(initialLanguage, pendingReferralCode)
            _isAdmin.value = repository.checkIsAdmin()
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(tagName: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("SimonVM_$tagName", "Error observing stream", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load data"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiStateFlow("Profile")

    val pointsBalance: StateFlow<UiState<PointsBalance>> =
        repository.observeBalance(currentUserId).toUiStateFlow("Balance")

    val transactions: StateFlow<UiState<List<PointTransaction>>> =
        repository.observeTransactions(currentUserId).toUiStateFlow("Transactions")

    val activeAds: StateFlow<UiState<List<AdvertisementItem>>> =
        repository.observeActiveAds().toUiStateFlow("ActiveAds")

    val userAdClaims: StateFlow<UiState<List<AdClaim>>> =
        repository.observeUserAdClaims(currentUserId).toUiStateFlow("AdClaims")

    val activeTasks: StateFlow<UiState<List<TaskItem>>> =
        repository.observeActiveTasks().toUiStateFlow("ActiveTasks")

    val userTaskClaims: StateFlow<UiState<List<TaskClaim>>> =
        repository.observeUserTaskClaims(currentUserId).toUiStateFlow("TaskClaims")

    val activeRewards: StateFlow<UiState<List<RewardItem>>> =
        repository.observeActiveRewards().toUiStateFlow("ActiveRewards")

    val userRedemptions: StateFlow<UiState<List<RedemptionRequest>>> =
        repository.observeUserRedemptions(currentUserId).toUiStateFlow("Redemptions")

    val userReferrals: StateFlow<UiState<List<ReferralRecord>>> =
        repository.observeUserReferrals(currentUserId).toUiStateFlow("Referrals")

    // Admin streams gated behind _isAdmin so non-admins never trigger admin queries
    val adminUsers: StateFlow<UiState<List<UserProfile>>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) repository.observeAllUsersAdmin() else flowOf(emptyList())
        }.toUiStateFlow("AdminUsers")

    val adminTasks: StateFlow<UiState<List<TaskItem>>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) repository.observeAllTasksAdmin() else flowOf(emptyList())
        }.toUiStateFlow("AdminTasks")

    val adminAds: StateFlow<UiState<List<AdvertisementItem>>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) repository.observeAllAdsAdmin() else flowOf(emptyList())
        }.toUiStateFlow("AdminAds")

    val adminRewards: StateFlow<UiState<List<RewardItem>>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) repository.observeAllRewardsAdmin() else flowOf(emptyList())
        }.toUiStateFlow("AdminRewards")

    val adminRedemptions: StateFlow<UiState<List<RedemptionRequest>>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) repository.observeAllRedemptionsAdmin() else flowOf(emptyList())
        }.toUiStateFlow("AdminRedemptions")

    val adminPendingAdClaims: StateFlow<UiState<List<AdClaim>>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) repository.observePendingAdClaimsAdmin() else flowOf(emptyList())
        }.toUiStateFlow("AdminAdClaims")

    val adminPendingTaskClaims: StateFlow<UiState<List<TaskClaim>>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) repository.observePendingTaskClaimsAdmin() else flowOf(emptyList())
        }.toUiStateFlow("AdminTaskClaims")

    val adminPendingReferrals: StateFlow<UiState<List<ReferralRecord>>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) repository.observePendingReferralsAdmin() else flowOf(emptyList())
        }.toUiStateFlow("AdminReferrals")

    val adminTransactions: StateFlow<UiState<List<PointTransaction>>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) repository.observeAllTransactionsAdmin() else flowOf(emptyList())
        }.toUiStateFlow("AdminTransactions")

    private fun runMutation(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = block()
            _isActionBusy.value = false
            result.onSuccess {
                _actionMessage.tryEmit(successMessage)
            }.onFailure { err ->
                _actionMessage.tryEmit(err.message ?: "Operation failed")
            }
        }
    }

    fun submitAdRewardClaim(ad: AdvertisementItem, nonce: String, successMsg: String) {
        runMutation(successMsg) {
            repository.submitAdCompletionClaim(ad, nonce)
        }
    }

    fun submitTaskClaim(task: TaskItem, proofNote: String, successMsg: String) {
        runMutation(successMsg) {
            repository.submitTaskClaim(task, proofNote)
        }
    }

    fun submitRedemption(reward: RewardItem, destinationInfo: String, successMsg: String) {
        runMutation(successMsg) {
            repository.submitRedemptionRequest(reward, destinationInfo)
        }
    }

    fun applyReferralCode(code: String, successMsg: String) {
        runMutation(successMsg) {
            repository.applyReferralCode(code)
        }
    }

    fun updateLanguage(language: String, successMsg: String) {
        runMutation(successMsg) {
            repository.updateUserLanguage(language)
        }
    }

    fun updateDisplayName(name: String, successMsg: String) {
        runMutation(successMsg) {
            repository.updateDisplayName(name)
        }
    }

    fun requestAccountDeletion(successMsg: String) {
        runMutation(successMsg) {
            repository.requestAccountDeletion()
        }
    }

    // Admin actions
    fun saveTaskAdmin(
        taskId: String?,
        title: String,
        description: String,
        category: String,
        rewardPoints: Long,
        active: Boolean,
        repeatableDaily: Boolean,
        actionHint: String?,
        successMsg: String
    ) = runMutation(successMsg) {
        repository.saveTaskAdmin(taskId, title, description, category, rewardPoints, active, repeatableDaily, actionHint)
    }

    fun saveAdAdmin(
        adId: String?,
        title: String,
        description: String,
        adUnitId: String,
        rewardPoints: Long,
        active: Boolean,
        oneTimePerDay: Boolean,
        successMsg: String
    ) = runMutation(successMsg) {
        repository.saveAdAdmin(adId, title, description, adUnitId, rewardPoints, active, oneTimePerDay)
    }

    fun saveRewardAdmin(
        rewardId: String?,
        title: String,
        description: String,
        requiredPoints: Long,
        madValueLabel: String,
        paymentMethod: String,
        active: Boolean,
        successMsg: String
    ) = runMutation(successMsg) {
        repository.saveRewardAdmin(rewardId, title, description, requiredPoints, madValueLabel, paymentMethod, active)
    }

    fun verifyAdClaimAdmin(claim: AdClaim, approve: Boolean, successMsg: String) =
        runMutation(successMsg) { repository.verifyAdClaimAdmin(claim, approve) }

    fun verifyTaskClaimAdmin(claim: TaskClaim, approve: Boolean, successMsg: String) =
        runMutation(successMsg) { repository.verifyTaskClaimAdmin(claim, approve) }

    fun verifyReferralAdmin(referral: ReferralRecord, rewardPoints: Long, approve: Boolean, successMsg: String) =
        runMutation(successMsg) { repository.verifyReferralAdmin(referral, rewardPoints, approve) }

    fun reviewRedemptionAdmin(request: RedemptionRequest, newStatus: String, note: String, successMsg: String) =
        runMutation(successMsg) { repository.reviewRedemptionAdmin(request, newStatus, note) }

    fun updateUserStatusAdmin(userId: String, newStatus: String, successMsg: String) =
        runMutation(successMsg) { repository.updateUserStatusAdmin(userId, newStatus) }

    fun seedStarterCatalogAdmin(successMsg: String) =
        runMutation(successMsg) { repository.seedStarterCatalogAdmin() }
}
