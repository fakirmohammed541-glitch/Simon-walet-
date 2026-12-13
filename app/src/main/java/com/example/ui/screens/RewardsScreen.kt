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
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.PointsBalance
import com.example.data.model.RedemptionRequest
import com.example.data.model.RewardItem
import com.example.localization.AppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.UiState
import com.example.ui.theme.SimonDarkGreen
import com.example.ui.theme.SimonGreen
import com.example.ui.theme.SimonMintSoft

@Composable
fun RewardsScreen(
    strings: AppStrings,
    balanceState: UiState<PointsBalance>,
    rewardsState: UiState<List<RewardItem>>,
    redemptionsState: UiState<List<RedemptionRequest>>,
    onSubmitRedemption: (reward: RewardItem, destinationInfo: String) -> Unit
) {
    val balance = (balanceState as? UiState.Success)?.data ?: PointsBalance()
    val rewards = (rewardsState as? UiState.Success)?.data.orEmpty()
    val redemptions = (redemptionsState as? UiState.Success)?.data.orEmpty()

    var selectedReward by remember { mutableStateOf<RewardItem?>(null) }
    var destinationInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.rewardsTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = SimonDarkGreen
                )
                StatusBadge(
                    label = "${balance.currentBalance} ${strings.pointsUnit}",
                    statusType = "verified"
                )
            }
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
                    Icon(Icons.Outlined.Info, contentDescription = null, tint = SimonGreen)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = strings.rewardsDisclaimer,
                        style = MaterialTheme.typography.bodySmall,
                        color = SimonDarkGreen
                    )
                }
            }
        }

        if (rewardsState is UiState.Loading) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = SimonGreen)
                }
            }
        } else if (rewards.isEmpty()) {
            item {
                EmptyStateCard(
                    message = strings.noRewardsAvailable,
                    icon = Icons.Outlined.CardGiftcard
                )
            }
        } else {
            items(rewards, key = { it.id }) { reward ->
                val canRedeem = balance.currentBalance >= reward.requiredPoints
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = reward.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            StatusBadge(
                                label = reward.madValueLabel,
                                statusType = "verified"
                            )
                        }

                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = reward.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "${strings.paymentMethodLabel}: ${reward.paymentMethod}",
                            style = MaterialTheme.typography.labelMedium,
                            color = SimonGreen
                        )

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${strings.requiredPointsLabel}: ${reward.requiredPoints} ${strings.pointsUnit}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = SimonDarkGreen
                            )

                            Button(
                                onClick = {
                                    destinationInput = ""
                                    selectedReward = reward
                                },
                                enabled = canRedeem,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SimonGreen),
                                modifier = Modifier.testTag("redeem_btn_${reward.id}")
                            ) {
                                Text(if (canRedeem) strings.redeemNowBtn else strings.insufficientBalanceLabel)
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text(
                text = strings.previousRedemptionsTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        if (redemptions.isEmpty()) {
            item {
                EmptyStateCard(message = strings.noRedemptionsYet)
            }
        } else {
            items(redemptions, key = { it.id }) { req ->
                val statusText = when (req.status) {
                    "approved" -> strings.statusApproved
                    "fulfilled" -> strings.statusFulfilled
                    "rejected" -> strings.statusRejected
                    else -> strings.statusPending
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${req.rewardTitle} (${req.madValueLabel})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            StatusBadge(label = statusText, statusType = req.status)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${req.pointsCost} ${strings.pointsUnit} • ${req.paymentMethod} • ${req.destinationInfo}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!req.adminNote.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = req.adminNote,
                                style = MaterialTheme.typography.labelMedium,
                                color = SimonDarkGreen
                            )
                        }
                    }
                }
            }
        }
    }

    val rewardToRedeem = selectedReward
    if (rewardToRedeem != null) {
        AlertDialog(
            onDismissRequest = { selectedReward = null },
            title = { Text(rewardToRedeem.title, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        text = "${rewardToRedeem.requiredPoints} ${strings.pointsUnit} → ${rewardToRedeem.madValueLabel}",
                        style = MaterialTheme.typography.labelLarge,
                        color = SimonDarkGreen
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = destinationInput,
                        onValueChange = { destinationInput = it },
                        label = { Text(strings.destinationInputLabel) },
                        placeholder = { Text(strings.destinationInputHint) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("redemption_destination_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitRedemption(rewardToRedeem, destinationInput)
                        selectedReward = null
                    },
                    enabled = destinationInput.trim().length >= 3,
                    modifier = Modifier.testTag("confirm_redemption_btn")
                ) {
                    Text(strings.submitRedemptionBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedReward = null }) {
                    Text(strings.cancelLabel)
                }
            }
        )
    }
}
