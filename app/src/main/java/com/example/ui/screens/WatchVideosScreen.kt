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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.OndemandVideo
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ads.AdLoadState
import com.example.ads.RewardedAdManager
import com.example.data.model.AdClaim
import com.example.data.model.AdvertisementItem
import com.example.localization.AppStrings
import com.example.ui.auth.findActivity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.UiState
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SimonDarkGreen
import com.example.ui.theme.SimonGreen
import com.example.ui.theme.SimonMintSoft
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchVideosScreen(
    strings: AppStrings,
    currentUserId: String,
    adsState: UiState<List<AdvertisementItem>>,
    adClaimsState: UiState<List<AdClaim>>,
    onAdRewardEarned: (ad: AdvertisementItem, nonce: String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val adManager = remember(context.applicationContext) {
        RewardedAdManager(context.applicationContext)
    }

    LaunchedEffect(Unit) {
        adManager.initializeIfNeeded()
    }

    val ads = (adsState as? UiState.Success)?.data.orEmpty()
    val claims = (adClaimsState as? UiState.Success)?.data.orEmpty()
    val todayKey = remember { SimpleDateFormat("yyyyMMdd", Locale.US).format(Date()) }

    var activeLoadingAdId by remember { mutableStateOf<String?>(null) }
    var adState by remember { mutableStateOf<AdLoadState>(AdLoadState.Idle) }
    var readyAdId by remember { mutableStateOf<String?>(null) }
    val nonces = remember { mutableStateMapOf<String, String>() }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.watchVideosTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("watch_back_button")) {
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
                Surface(
                    color = SimonMintSoft,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Verified,
                            contentDescription = null,
                            tint = SimonGreen
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = strings.admobVerifiedNote,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SimonDarkGreen
                        )
                    }
                }
            }

            if (!statusBanner.isNullOrBlank()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = statusBanner.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            if (adsState is UiState.Loading) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = SimonGreen)
                    }
                }
            } else if (ads.isEmpty()) {
                item {
                    EmptyStateCard(
                        message = strings.noAdsAvailable,
                        icon = Icons.Outlined.OndemandVideo
                    )
                }
            } else {
                items(ads, key = { it.id }) { ad ->
                    val expectedClaimId = if (ad.oneTimePerDay) {
                        "${currentUserId}_${ad.id}_$todayKey"
                    } else {
                        "${currentUserId}_${ad.id}"
                    }
                    val existingClaim = claims.firstOrNull { it.id == expectedClaimId }
                    val isClaimed = existingClaim != null
                    val isThisAdLoading = activeLoadingAdId == ad.id && adState is AdLoadState.Loading
                    val isThisAdReady = readyAdId == ad.id && adState is AdLoadState.Ready

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ad.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                if (existingClaim != null) {
                                    StatusBadge(
                                        label = when (existingClaim.status) {
                                            "verified" -> strings.statusVerified
                                            "rejected" -> strings.statusRejected
                                            else -> strings.statusPending
                                        },
                                        statusType = existingClaim.status
                                    )
                                } else {
                                    StatusBadge(
                                        label = "+${ad.rewardPoints} ${strings.pointsUnit}",
                                        statusType = "verified"
                                    )
                                }
                            }

                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = ad.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "${strings.rewardBeforeWatchPrefix} ${ad.rewardPoints} ${strings.pointsUnit}",
                                style = MaterialTheme.typography.labelLarge,
                                color = SimonDarkGreen,
                                fontWeight = FontWeight.SemiBold
                            )

                            Spacer(Modifier.height(14.dp))

                            if (isClaimed) {
                                OutlinedButton(
                                    onClick = {},
                                    enabled = false,
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(strings.adAlreadyClaimedToday)
                                }
                            } else if (isThisAdReady) {
                                Button(
                                    onClick = {
                                        val activity = context.findActivity()
                                        if (activity == null) {
                                            statusBanner = strings.adNotReadyError
                                            return@Button
                                        }
                                        adManager.showRewardedAd(
                                            activity = activity,
                                            onNetworkConfirmedReward = { _, _ ->
                                                val nonce = nonces[ad.id] ?: "ssv_confirmed"
                                                onAdRewardEarned(ad, nonce)
                                                statusBanner = strings.adSuccessVerifiedPending
                                            },
                                            onAdDismissed = {
                                                readyAdId = null
                                                adState = AdLoadState.Idle
                                            },
                                            onAdFailedToShow = { err ->
                                                readyAdId = null
                                                adState = AdLoadState.Error(err)
                                                statusBanner = "${strings.adNotReadyError} ($err)"
                                            }
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("play_ad_${ad.id}"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = SimonGreen)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(strings.playAdButton, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Button(
                                    onClick = {
                                        statusBanner = null
                                        activeLoadingAdId = ad.id
                                        readyAdId = null
                                        val nonce = adManager.loadRewardedAd(
                                            adUnitId = ad.adUnitId,
                                            userId = currentUserId,
                                            adPlacementId = ad.id,
                                            claimDocumentId = expectedClaimId
                                        ) { newState ->
                                            adState = newState
                                            when (newState) {
                                                is AdLoadState.Ready -> {
                                                    readyAdId = ad.id
                                                }
                                                is AdLoadState.Error -> {
                                                    readyAdId = null
                                                    statusBanner = "${strings.adNotReadyError} (${newState.message})"
                                                }
                                                else -> Unit
                                            }
                                        }
                                        nonces[ad.id] = nonce
                                    },
                                    enabled = !isThisAdLoading,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("load_ad_${ad.id}"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = SimonDarkGreen)
                                ) {
                                    if (isThisAdLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = PureWhite,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(strings.adLoadingLabel)
                                    } else {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(strings.loadAdButton, fontWeight = FontWeight.Bold)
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
