package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Wallet
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.PointsBalance
import com.example.data.model.UserProfile
import com.example.localization.AppStrings
import com.example.ui.components.SimonLogo
import com.example.ui.components.StatusBadge
import com.example.ui.components.UiState
import com.example.ui.theme.SimonDarkGreen
import com.example.ui.theme.SimonGreen
import com.example.ui.theme.StatusRejectedFg

@Composable
fun ProfileScreen(
    strings: AppStrings,
    profileState: UiState<UserProfile?>,
    balanceState: UiState<PointsBalance>,
    isAdmin: Boolean,
    onLanguageSelected: (String) -> Unit,
    onOpenWallet: () -> Unit,
    onOpenReferrals: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenAccountDeletion: () -> Unit,
    onSignOut: () -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    val balance = (balanceState as? UiState.Success)?.data ?: PointsBalance()

    val accountStatusText = when (profile?.accountStatus) {
        "deletion_requested" -> strings.statusDeletionRequested
        "suspended" -> strings.statusSuspended
        else -> strings.statusActive
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = strings.profileTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = SimonDarkGreen
            )
        }

        // User Account Info Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SimonLogo(size = 54.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile?.displayName ?: "...",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = profile?.email ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusBadge(
                            label = accountStatusText,
                            statusType = profile?.accountStatus ?: "active"
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.currentBalanceLabel, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "${balance.currentBalance} ${strings.pointsUnit}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = SimonDarkGreen
                        )
                    }
                }
            }
        }

        // Quick Links Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column {
                    ProfileMenuRow(
                        icon = Icons.Outlined.Wallet,
                        title = strings.walletTitle,
                        onClick = onOpenWallet,
                        testTag = "profile_wallet_row"
                    )
                    HorizontalDivider()
                    ProfileMenuRow(
                        icon = Icons.Outlined.GroupAdd,
                        title = strings.referralsTitle,
                        onClick = onOpenReferrals,
                        testTag = "profile_referrals_row"
                    )
                    if (isAdmin) {
                        HorizontalDivider()
                        ProfileMenuRow(
                            icon = Icons.Outlined.AdminPanelSettings,
                            title = strings.adminPanelTitle,
                            onClick = onOpenAdmin,
                            tint = SimonGreen,
                            testTag = "profile_admin_row"
                        )
                    }
                }
            }
        }

        // Language Settings
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Language, contentDescription = null, tint = SimonGreen)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.languageSettingsTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onLanguageSelected("ar") }
                            .testTag("lang_ar_option"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = strings.langCode == "ar",
                            onClick = { onLanguageSelected("ar") }
                        )
                        Text(strings.arabicLabel)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onLanguageSelected("en") }
                            .testTag("lang_en_option"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = strings.langCode == "en",
                            onClick = { onLanguageSelected("en") }
                        )
                        Text(strings.englishLabel)
                    }
                }
            }
        }

        // Legal & Account Deletion
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column {
                    ProfileMenuRow(
                        icon = Icons.Outlined.Policy,
                        title = strings.privacyPolicyTitle,
                        onClick = onOpenPrivacyPolicy,
                        testTag = "profile_privacy_row"
                    )
                    HorizontalDivider()
                    ProfileMenuRow(
                        icon = Icons.Outlined.Description,
                        title = strings.termsTitle,
                        onClick = onOpenTerms,
                        testTag = "profile_terms_row"
                    )
                    HorizontalDivider()
                    ProfileMenuRow(
                        icon = Icons.Outlined.DeleteForever,
                        title = strings.deleteAccountTitle,
                        onClick = onOpenAccountDeletion,
                        tint = StatusRejectedFg,
                        testTag = "profile_delete_account_row"
                    )
                }
            }
        }

        // Sign Out
        item {
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("profile_sign_out_btn"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusRejectedFg)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(strings.signOutBtn, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    tint: Color = SimonDarkGreen,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = null, tint = tint)
            Spacer(Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = tint
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
