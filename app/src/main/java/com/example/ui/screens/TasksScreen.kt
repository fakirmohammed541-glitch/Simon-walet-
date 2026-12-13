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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.model.TaskClaim
import com.example.data.model.TaskItem
import com.example.localization.AppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.UiState
import com.example.ui.theme.SimonDarkGreen
import com.example.ui.theme.SimonGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TasksScreen(
    strings: AppStrings,
    currentUserId: String,
    tasksState: UiState<List<TaskItem>>,
    taskClaimsState: UiState<List<TaskClaim>>,
    onOpenWatchVideos: () -> Unit,
    onOpenReferrals: () -> Unit,
    onSubmitTaskProof: (task: TaskItem, proofNote: String) -> Unit
) {
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val claims = (taskClaimsState as? UiState.Success)?.data.orEmpty()
    val todayKey = remember { SimpleDateFormat("yyyyMMdd", Locale.US).format(Date()) }

    var selectedCategory by remember { mutableStateOf("all") }
    var dialogTask by remember { mutableStateOf<TaskItem?>(null) }
    var proofInput by remember { mutableStateOf("") }

    val categories = remember(strings) {
        listOf(
            "all" to strings.filterAll,
            "watch_ad" to strings.filterWatchAd,
            "simple" to strings.filterSimple,
            "daily" to strings.filterDaily,
            "referral" to strings.filterReferral
        )
    }

    val filteredTasks = remember(tasks, selectedCategory) {
        if (selectedCategory == "all") tasks else tasks.filter { it.category == selectedCategory }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = strings.tasksTitle,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = SimonDarkGreen,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories) { (key, label) ->
                FilterChip(
                    selected = selectedCategory == key,
                    onClick = { selectedCategory = key },
                    label = { Text(label) },
                    modifier = Modifier.testTag("task_filter_$key")
                )
            }
        }

        if (tasksState is UiState.Loading) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(32.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(color = SimonGreen)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filteredTasks.isEmpty()) {
                    item {
                        EmptyStateCard(
                            message = strings.noTasksAvailable,
                            icon = Icons.Outlined.TaskAlt
                        )
                    }
                } else {
                    items(filteredTasks, key = { it.id }) { task ->
                        val expectedClaimId = if (task.repeatableDaily) {
                            "${currentUserId}_${task.id}_$todayKey"
                        } else {
                            "${currentUserId}_${task.id}"
                        }
                        val existingClaim = claims.firstOrNull { it.id == expectedClaimId }

                        val categoryLabel = when (task.category) {
                            "watch_ad" -> strings.filterWatchAd
                            "daily" -> strings.filterDaily
                            "referral" -> strings.filterReferral
                            else -> strings.filterSimple
                        }

                        val statusLabel = when (existingClaim?.status) {
                            "verified" -> strings.statusVerified
                            "pending_verification" -> strings.statusPending
                            "rejected" -> strings.statusRejected
                            else -> strings.statusAvailable
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = categoryLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SimonGreen,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    StatusBadge(
                                        label = statusLabel,
                                        statusType = existingClaim?.status ?: "active"
                                    )
                                }

                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = task.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "+${task.rewardPoints} ${strings.pointsUnit}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SimonDarkGreen,
                                        fontWeight = FontWeight.Bold
                                    )

                                    if (existingClaim == null) {
                                        Button(
                                            onClick = {
                                                when (task.category) {
                                                    "watch_ad" -> onOpenWatchVideos()
                                                    "referral" -> onOpenReferrals()
                                                    else -> {
                                                        proofInput = ""
                                                        dialogTask = task
                                                    }
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = SimonGreen),
                                            modifier = Modifier.testTag("submit_task_${task.id}")
                                        ) {
                                            Text(
                                                text = when (task.category) {
                                                    "watch_ad" -> strings.watchVideoNowCta
                                                    "referral" -> strings.referralsQuickBtn
                                                    else -> strings.submitTaskBtn
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val pendingTask = dialogTask
    if (pendingTask != null) {
        AlertDialog(
            onDismissRequest = { dialogTask = null },
            title = { Text(strings.taskProofTitle, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        text = pendingTask.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = SimonDarkGreen
                    )
                    if (!pendingTask.actionHint.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = pendingTask.actionHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = proofInput,
                        onValueChange = { proofInput = it },
                        label = { Text(strings.taskProofHint) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("task_proof_input"),
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitTaskProof(pendingTask, proofInput)
                        dialogTask = null
                    },
                    enabled = proofInput.trim().isNotEmpty(),
                    modifier = Modifier.testTag("confirm_task_proof_btn")
                ) {
                    Text(strings.confirmSubmit)
                }
            },
            dismissButton = {
                TextButton(onClick = { dialogTask = null }) {
                    Text(strings.cancelLabel)
                }
            }
        )
    }
}
