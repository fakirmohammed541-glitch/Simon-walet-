package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AdClaim
import com.example.data.model.AdvertisementItem
import com.example.data.model.PointTransaction
import com.example.data.model.RedemptionRequest
import com.example.data.model.ReferralRecord
import com.example.data.model.RewardItem
import com.example.data.model.TaskClaim
import com.example.data.model.TaskItem
import com.example.data.model.UserProfile
import com.example.localization.AppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.UiState
import com.example.ui.theme.SimonDarkGreen
import com.example.ui.theme.SimonGreen
import com.example.ui.theme.StatusRejectedFg

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    strings: AppStrings,
    pendingAdClaimsState: UiState<List<AdClaim>>,
    pendingTaskClaimsState: UiState<List<TaskClaim>>,
    pendingReferralsState: UiState<List<ReferralRecord>>,
    redemptionsState: UiState<List<RedemptionRequest>>,
    tasksState: UiState<List<TaskItem>>,
    adsState: UiState<List<AdvertisementItem>>,
    rewardsState: UiState<List<RewardItem>>,
    usersState: UiState<List<UserProfile>>,
    transactionsState: UiState<List<PointTransaction>>,
    onVerifyAdClaim: (AdClaim, Boolean) -> Unit,
    onVerifyTaskClaim: (TaskClaim, Boolean) -> Unit,
    onVerifyReferral: (ReferralRecord, Long, Boolean) -> Unit,
    onReviewRedemption: (RedemptionRequest, String, String) -> Unit,
    onSaveTask: (String?, String, String, String, Long, Boolean, Boolean, String?) -> Unit,
    onSaveAd: (String?, String, String, String, Long, Boolean, Boolean) -> Unit,
    onSaveReward: (String?, String, String, Long, String, String, Boolean) -> Unit,
    onUpdateUserStatus: (String, String) -> Unit,
    onSeedCatalog: () -> Unit,
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var editingTask by remember { mutableStateOf<TaskItem?>(null) }
    var showNewTaskDialog by remember { mutableStateOf(false) }
    var editingAd by remember { mutableStateOf<AdvertisementItem?>(null) }
    var showNewAdDialog by remember { mutableStateOf(false) }
    var editingReward by remember { mutableStateOf<RewardItem?>(null) }
    var showNewRewardDialog by remember { mutableStateOf(false) }

    val adClaims = (pendingAdClaimsState as? UiState.Success)?.data.orEmpty()
    val taskClaims = (pendingTaskClaimsState as? UiState.Success)?.data.orEmpty()
    val referrals = (pendingReferralsState as? UiState.Success)?.data.orEmpty()
    val redemptions = (redemptionsState as? UiState.Success)?.data.orEmpty()
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val ads = (adsState as? UiState.Success)?.data.orEmpty()
    val rewards = (rewardsState as? UiState.Success)?.data.orEmpty()
    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.adminPanelTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.cancelLabel)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 12.dp,
                contentColor = SimonGreen
            ) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(strings.adminTabsClaims) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(strings.adminTabsRedemptions) })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text(strings.adminTabsCatalog) })
                Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text(strings.adminTabsRewards) })
                Tab(selected = selectedTab == 4, onClick = { selectedTab = 4 }, text = { Text(strings.adminTabsUsers) })
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        if (adClaims.isEmpty() && taskClaims.isEmpty() && referrals.isEmpty()) {
                            item { EmptyStateCard("لا توجد مطالبات معلقة للمراجعة") }
                        }
                        items(adClaims, key = { "ad_${it.id}" }) { claim ->
                            AdminActionCard(
                                title = "إعلان: ${claim.adId} (+${claim.requestedPoints})",
                                subtitle = "المستخدم: ${claim.userId.take(10)} • Nonce: ${claim.claimNonce}",
                                onApprove = { onVerifyAdClaim(claim, true) },
                                onReject = { onVerifyAdClaim(claim, false) },
                                approveText = strings.approveAndCreditBtn,
                                rejectText = strings.rejectBtn
                            )
                        }
                        items(taskClaims, key = { "task_${it.id}" }) { claim ->
                            AdminActionCard(
                                title = "مهمة: ${claim.taskTitle} (+${claim.requestedPoints})",
                                subtitle = "${claim.userId.take(10)} • ${claim.proofNote}",
                                onApprove = { onVerifyTaskClaim(claim, true) },
                                onReject = { onVerifyTaskClaim(claim, false) },
                                approveText = strings.approveAndCreditBtn,
                                rejectText = strings.rejectBtn
                            )
                        }
                        items(referrals, key = { "ref_${it.id}" }) { ref ->
                            AdminActionCard(
                                title = "إحالة: ${ref.referralCode} (+${ref.rewardPoints})",
                                subtitle = "الداعي: ${ref.referrerId.take(8)} ← المدعو: ${ref.referredUserId.take(8)}",
                                onApprove = { onVerifyReferral(ref, ref.rewardPoints.coerceAtLeast(50L), true) },
                                onReject = { onVerifyReferral(ref, 0L, false) },
                                approveText = strings.approveAndCreditBtn,
                                rejectText = strings.rejectBtn
                            )
                        }
                    }

                    1 -> {
                        if (redemptions.isEmpty()) {
                            item { EmptyStateCard("لا توجد طلبات استبدال") }
                        }
                        items(redemptions, key = { it.id }) { req ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${req.rewardTitle} (${req.madValueLabel})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        StatusBadge(label = req.status, statusType = req.status)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "${req.pointsCost} ${strings.pointsUnit} • ${req.paymentMethod} • ${req.destinationInfo}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    if (req.status == "pending" || req.status == "approved") {
                                        Spacer(Modifier.height(10.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (req.status == "pending") {
                                                Button(
                                                    onClick = { onReviewRedemption(req, "approved", "تمت الموافقة") },
                                                    colors = ButtonDefaults.buttonColors(containerColor = SimonGreen)
                                                ) { Text(strings.statusApproved) }
                                            }
                                            Button(
                                                onClick = { onReviewRedemption(req, "fulfilled", "تم التسليم") },
                                                colors = ButtonDefaults.buttonColors(containerColor = SimonDarkGreen)
                                            ) { Text(strings.markFulfilledBtn) }
                                            OutlinedButton(
                                                onClick = { onReviewRedemption(req, "rejected", "مرفوض من الإدارة") },
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusRejectedFg)
                                            ) { Text(strings.rejectBtn) }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { showNewTaskDialog = true },
                                    modifier = Modifier.weight(1f).testTag("admin_add_task_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = SimonGreen)
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.createTaskBtn)
                                }
                                Button(
                                    onClick = { showNewAdDialog = true },
                                    modifier = Modifier.weight(1f).testTag("admin_add_ad_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = SimonDarkGreen)
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.createAdBtn)
                                }
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = onSeedCatalog,
                                modifier = Modifier.fillMaxWidth().testTag("admin_seed_catalog_btn")
                            ) {
                                Text("تهيئة المهام والإعلانات والمكافآت الافتراضية")
                            }
                        }
                        items(tasks, key = { "t_${it.id}" }) { task ->
                            Card(
                                onClick = { editingTask = task },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(task.title, fontWeight = FontWeight.Bold)
                                        Text("${task.category} • +${task.rewardPoints} ${strings.pointsUnit}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    StatusBadge(
                                        label = if (task.active) "مفعل" else "متوقف",
                                        statusType = if (task.active) "active" else "rejected"
                                    )
                                }
                            }
                        }
                        items(ads, key = { "a_${it.id}" }) { ad ->
                            Card(
                                onClick = { editingAd = ad },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ad.title, fontWeight = FontWeight.Bold)
                                        Text("+${ad.rewardPoints} ${strings.pointsUnit} • ${ad.adUnitId.takeLast(12)}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    StatusBadge(
                                        label = if (ad.active) "مفعل" else "متوقف",
                                        statusType = if (ad.active) "active" else "rejected"
                                    )
                                }
                            }
                        }
                    }

                    3 -> {
                        item {
                            Button(
                                onClick = { showNewRewardDialog = true },
                                modifier = Modifier.fillMaxWidth().testTag("admin_add_reward_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = SimonGreen)
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.createRewardBtn)
                            }
                        }
                        items(rewards, key = { it.id }) { reward ->
                            Card(
                                onClick = { editingReward = reward },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${reward.title} (${reward.madValueLabel})", fontWeight = FontWeight.Bold)
                                        Text("${reward.requiredPoints} ${strings.pointsUnit} • ${reward.paymentMethod}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    StatusBadge(
                                        label = if (reward.active) "مفعل" else "متوقف",
                                        statusType = if (reward.active) "active" else "rejected"
                                    )
                                }
                            }
                        }
                    }

                    4 -> {
                        items(users, key = { it.userId }) { user ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(user.displayName, fontWeight = FontWeight.Bold)
                                        Text(user.email, style = MaterialTheme.typography.bodySmall)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val next = if (user.accountStatus == "suspended") "active" else "suspended"
                                            onUpdateUserStatus(user.userId, next)
                                        }
                                    ) {
                                        Text(if (user.accountStatus == "suspended") "تفعيل" else "إيقاف")
                                    }
                                }
                            }
                        }
                        item {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = strings.allTransactionsTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(transactions.take(30), key = { it.id }) { tx ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tx.description, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text(tx.userId.take(12), style = MaterialTheme.typography.labelSmall)
                                    }
                                    Text(
                                        text = "${tx.amount} ${strings.pointsUnit}",
                                        fontWeight = FontWeight.Bold,
                                        color = SimonDarkGreen
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewTaskDialog || editingTask != null) {
        TaskEditorDialog(
            initial = editingTask,
            onDismiss = { showNewTaskDialog = false; editingTask = null },
            onSave = { id, title, desc, cat, pts, active, daily, hint ->
                onSaveTask(id, title, desc, cat, pts, active, daily, hint)
                showNewTaskDialog = false
                editingTask = null
            }
        )
    }

    if (showNewAdDialog || editingAd != null) {
        AdEditorDialog(
            initial = editingAd,
            onDismiss = { showNewAdDialog = false; editingAd = null },
            onSave = { id, title, desc, unitId, pts, active, daily ->
                onSaveAd(id, title, desc, unitId, pts, active, daily)
                showNewAdDialog = false
                editingAd = null
            }
        )
    }

    if (showNewRewardDialog || editingReward != null) {
        RewardEditorDialog(
            initial = editingReward,
            onDismiss = { showNewRewardDialog = false; editingReward = null },
            onSave = { id, title, desc, pts, mad, method, active ->
                onSaveReward(id, title, desc, pts, mad, method, active)
                showNewRewardDialog = false
                editingReward = null
            }
        )
    }
}

@Composable
private fun AdminActionCard(
    title: String,
    subtitle: String,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    approveText: String,
    rejectText: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onApprove,
                    colors = ButtonDefaults.buttonColors(containerColor = SimonGreen)
                ) {
                    Text(approveText)
                }
                OutlinedButton(
                    onClick = onReject,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusRejectedFg)
                ) {
                    Text(rejectText)
                }
            }
        }
    }
}
