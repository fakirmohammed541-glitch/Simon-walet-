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
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.PointTransaction
import com.example.data.model.PointsBalance
import com.example.localization.AppStrings
import com.example.ui.components.BalanceHeaderCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.UiState
import com.example.ui.theme.SimonDarkGreen
import com.example.ui.theme.SimonGreen
import com.example.ui.theme.SimonMintSoft
import com.example.ui.theme.StatusRejectedFg
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletScreen(
    strings: AppStrings,
    balanceState: UiState<PointsBalance>,
    transactionsState: UiState<List<PointTransaction>>,
    onBack: () -> Unit
) {
    val balance = (balanceState as? UiState.Success)?.data ?: PointsBalance()
    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()
    val dateFormatter = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.walletTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("wallet_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.cancelLabel)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                BalanceHeaderCard(
                    balance = balance.currentBalance,
                    totalEarned = balance.totalEarned,
                    strings = strings
                )
            }

            item {
                Surface(
                    color = SimonMintSoft,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = SimonGreen)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = strings.serverVerifiedNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = SimonDarkGreen
                        )
                    }
                }
            }

            // Breakdown Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        WalletBreakdownCard(
                            label = strings.adsEarnedLabel,
                            value = "${balance.adsEarned} ${strings.pointsUnit}",
                            modifier = Modifier.weight(1f)
                        )
                        WalletBreakdownCard(
                            label = strings.tasksEarnedLabel,
                            value = "${balance.tasksEarned} ${strings.pointsUnit}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        WalletBreakdownCard(
                            label = strings.referralsEarnedLabel,
                            value = "${balance.referralsEarned} ${strings.pointsUnit}",
                            modifier = Modifier.weight(1f)
                        )
                        WalletBreakdownCard(
                            label = strings.totalRedeemedLabel,
                            value = "${balance.totalRedeemed} ${strings.pointsUnit}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                Text(
                    text = strings.pointsHistoryTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            if (transactions.isEmpty()) {
                item {
                    EmptyStateCard(
                        message = strings.noTransactionsYet,
                        icon = Icons.Outlined.History
                    )
                }
            } else {
                items(transactions, key = { it.id }) { tx ->
                    val dateStr = tx.createdAt?.toDate()?.let { dateFormatter.format(it) } ?: ""
                    val isPositive = tx.amount >= 0
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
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
                                    text = tx.description,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (dateStr.isNotEmpty()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = dateStr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (isPositive) "+${tx.amount} ${strings.pointsUnit}" else "${tx.amount} ${strings.pointsUnit}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPositive) SimonDarkGreen else StatusRejectedFg
                                )
                                Spacer(Modifier.height(4.dp))
                                StatusBadge(
                                    label = if (tx.status == "verified") strings.statusVerified else strings.statusRejected,
                                    statusType = tx.status
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletBreakdownCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SimonDarkGreen
            )
        }
    }
}
