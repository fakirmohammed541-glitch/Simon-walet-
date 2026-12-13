package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Wallet
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.PointTransaction
import com.example.data.model.PointsBalance
import com.example.data.model.TaskItem
import com.example.localization.AppStrings
import com.example.ui.components.BalanceHeaderCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SimonLogo
import com.example.ui.components.StatusBadge
import com.example.ui.components.UiState
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SimonDarkGreen
import com.example.ui.theme.SimonGreen
import com.example.ui.theme.SimonMintSoft
import java.util.Calendar

@Composable
fun HomeScreen(
    strings: AppStrings,
    balanceState: UiState<PointsBalance>,
    tasksState: UiState<List<TaskItem>>,
    transactionsState: UiState<List<PointTransaction>>,
    isAdmin: Boolean,
    onWatchVideoClick: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenReferrals: () -> Unit,
    onOpenAdmin: () -> Unit
) {
    val balance = (balanceState as? UiState.Success)?.data ?: PointsBalance()
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()

    val lastVerifiedAdTx = remember(transactions) {
        transactions.firstOrNull { it.type == "ad_reward" && it.status == "verified" }
    }

    val (todayPoints, todayOpsCount) = remember(transactions) {
        val cal = Calendar.getInstance()
        val todayYear = cal.get(Calendar.YEAR)
        val todayDay = cal.get(Calendar.DAY_OF_YEAR)
        val todayTx = transactions.filter { tx ->
            val date = tx.createdAt?.toDate() ?: return@filter false
            val c = Calendar.getInstance().apply { time = date }
            tx.amount > 0 && tx.status == "verified" &&
                c.get(Calendar.YEAR) == todayYear && c.get(Calendar.DAY_OF_YEAR) == todayDay
        }
        todayTx.sumOf { it.amount } to todayTx.size
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SimonLogo(size = 42.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = strings.appName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = SimonDarkGreen
                    )
                }
                Surface(
                    onClick = onOpenWallet,
                    color = SimonMintSoft,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("home_wallet_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Wallet,
                            contentDescription = strings.walletQuickBtn,
                            tint = SimonGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings.walletQuickBtn,
                            style = MaterialTheme.typography.labelLarge,
                            color = SimonDarkGreen
                        )
                    }
                }
            }
        }

        // Prominent Points Balance Card
        item {
            BalanceHeaderCard(
                balance = balance.currentBalance,
                totalEarned = balance.totalEarned,
                strings = strings,
                modifier = Modifier.clickable { onOpenWallet() }
            )
        }

        // Large Video Watching Section
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.linearGradient(listOf(SimonGreen, SimonDarkGreen))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(PureWhite.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = strings.watchVideoNowCta,
                                    tint = PureWhite,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.watchSectionTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = strings.watchSectionSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (lastVerifiedAdTx != null) {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            color = SimonMintSoft,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${strings.lastAdEarnedPrefix} +${lastVerifiedAdTx.amount} ${strings.pointsUnit}",
                                style = MaterialTheme.typography.labelLarge,
                                color = SimonDarkGreen,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = onWatchVideoClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("home_watch_video_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SimonGreen)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.watchVideoNowCta,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Quick Actions Row (Wallet / Referrals / Admin)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Outlined.Wallet,
                    label = strings.walletQuickBtn,
                    onClick = onOpenWallet,
                    modifier = Modifier.weight(1f).testTag("quick_wallet_btn")
                )
                QuickActionTile(
                    icon = Icons.Outlined.GroupAdd,
                    label = strings.referralsQuickBtn,
                    onClick = onOpenReferrals,
                    modifier = Modifier.weight(1f).testTag("quick_referrals_btn")
                )
                if (isAdmin) {
                    QuickActionTile(
                        icon = Icons.Outlined.AdminPanelSettings,
                        label = strings.adminQuickBtn,
                        onClick = onOpenAdmin,
                        modifier = Modifier.weight(1f).testTag("quick_admin_btn")
                    )
                }
            }
        }

        // Daily Earning Activity
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.TrendingUp,
                            contentDescription = null,
                            tint = SimonGreen
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.dailyActivityTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ActivityStatBox(
                            value = "+$todayPoints ${strings.pointsUnit}",
                            label = strings.todayPointsLabel,
                            modifier = Modifier.weight(1f)
                        )
                        ActivityStatBox(
                            value = "$todayOpsCount",
                            label = strings.verifiedOpsCountLabel,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Available Tasks Preview Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.availableTasksTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                TextButton(
                    onClick = onOpenTasks,
                    modifier = Modifier.testTag("home_see_all_tasks")
                ) {
                    Text(strings.seeAllLabel, color = SimonGreen, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (tasks.isEmpty()) {
            item {
                EmptyStateCard(
                    message = strings.noTasksAvailable,
                    icon = Icons.Outlined.TaskAlt
                )
            }
        } else {
            items(tasks.take(3), key = { it.id }) { task ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenTasks() },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = task.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        StatusBadge(
                            label = "+${task.rewardPoints} ${strings.pointsUnit}",
                            statusType = "verified"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = SimonGreen,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ActivityStatBox(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = SimonDarkGreen
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
