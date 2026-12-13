package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ReferralRecord
import com.example.data.model.UserProfile
import com.example.localization.AppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.UiState
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SimonDarkGreen
import com.example.ui.theme.SimonGreen
import com.example.ui.theme.SimonMintSoft

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReferralsScreen(
    strings: AppStrings,
    profileState: UiState<UserProfile?>,
    referralsState: UiState<List<ReferralRecord>>,
    onApplyReferralCode: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val profile = (profileState as? UiState.Success)?.data
    val referrals = (referralsState as? UiState.Success)?.data.orEmpty()

    var codeInput by remember { mutableStateOf("") }
    val myCode = profile?.referralCode.orEmpty()
    val verifiedCount = referrals.count { it.status == "verified" }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.referralsTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("referrals_back_button")) {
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
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = SimonDarkGreen)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = strings.yourReferralCode,
                            style = MaterialTheme.typography.labelLarge,
                            color = PureWhite.copy(alpha = 0.85f)
                        )
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            color = PureWhite.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = myCode.ifEmpty { "..." },
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = PureWhite,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (myCode.isNotEmpty()) {
                                        clipboard.setText(AnnotatedString(myCode))
                                        onShowMessage(strings.codeCopiedMsg)
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("copy_referral_btn"),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite)
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.copyCodeBtn)
                            }
                            Button(
                                onClick = {
                                    if (myCode.isNotEmpty()) {
                                        val shareText = "Simon Wallet: $myCode"
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, strings.shareCodeBtn))
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("share_referral_btn"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PureWhite,
                                    contentColor = SimonDarkGreen
                                )
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.shareCodeBtn, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    color = SimonMintSoft,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${strings.successfulReferralsLabel}: $verifiedCount • ${strings.referralConditionsNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SimonDarkGreen,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            if (profile != null && profile.referredByCode.isNullOrBlank()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = strings.applyReferralTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = codeInput,
                                onValueChange = { codeInput = it },
                                label = { Text(strings.applyReferralHint) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("apply_referral_input")
                            )
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    onApplyReferralCode(codeInput)
                                    codeInput = ""
                                },
                                enabled = codeInput.trim().length >= 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("apply_referral_submit_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = SimonGreen)
                            ) {
                                Text(strings.applyReferralBtn)
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = strings.referralHistoryTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            if (referrals.isEmpty()) {
                item {
                    EmptyStateCard(
                        message = strings.noReferralsYet,
                        icon = Icons.Outlined.GroupAdd
                    )
                }
            } else {
                items(referrals, key = { it.id }) { ref ->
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
                                    text = "${ref.referralCode} • ${ref.referredUserId.take(8)}...",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "+${ref.rewardPoints} ${strings.pointsUnit}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SimonDarkGreen
                                )
                            }
                            StatusBadge(
                                label = when (ref.status) {
                                    "verified" -> strings.statusVerified
                                    "rejected" -> strings.statusRejected
                                    else -> strings.statusPending
                                },
                                statusType = ref.status
                            )
                        }
                    }
                }
            }
        }
    }
}
