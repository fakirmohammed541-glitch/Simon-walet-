package com.example.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewarded.ServerSideVerificationOptions
import java.util.UUID

sealed interface AdLoadState {
    data object Idle : AdLoadState
    data object Loading : AdLoadState
    data class Ready(val adUnitId: String) : AdLoadState
    data class Error(val message: String) : AdLoadState
}

/**
 * Real Google AdMob Rewarded Ads integration.
 * Never simulates fake ad views or awards points without OnUserEarnedRewardListener confirmation.
 */
class RewardedAdManager(private val appContext: Context) {
    private var rewardedAd: RewardedAd? = null
    private var loadedAdUnitId: String? = null
    private var isInitialized = false

    fun initializeIfNeeded() {
        if (isInitialized) return
        try {
            MobileAds.initialize(appContext) {
                isInitialized = true
                Log.d(TAG, "AdMob SDK initialized")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize MobileAds", e)
        }
    }

    fun loadRewardedAd(
        adUnitId: String,
        userId: String,
        adPlacementId: String,
        claimDocumentId: String,
        onStateChanged: (AdLoadState) -> Unit
    ): String {
        initializeIfNeeded()
        val nonce = UUID.randomUUID().toString().replace("-", "").take(16)
        onStateChanged(AdLoadState.Loading)

        // Debug builds use Google's official rewarded test unit. Release builds
        // always keep the production unit ID supplied by Firebase.
        val effectiveUnitId = if (BuildConfig.DEBUG) {
            TEST_REWARDED_AD_UNIT_ID
        } else {
            adUnitId.trim()
        }
        if (effectiveUnitId.isBlank()) {
            onStateChanged(AdLoadState.Error("معرّف الإعلان غير موجود في Firebase"))
            return nonce
        }
        Log.i(TAG, "Rewarded ad unit selected: $effectiveUnitId (debug=${BuildConfig.DEBUG})")
        val adRequest = AdRequest.Builder().build()

        RewardedAd.load(
            appContext,
            effectiveUnitId,
            adRequest,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    val ssvOptions = ServerSideVerificationOptions.Builder()
                        .setUserId(userId)
                        .setCustomData("$adPlacementId:$nonce:$claimDocumentId")
                        .build()
                    ad.setServerSideVerificationOptions(ssvOptions)
                    rewardedAd = ad
                    loadedAdUnitId = effectiveUnitId
                    onStateChanged(AdLoadState.Ready(effectiveUnitId))
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    Log.w(TAG, "RewardedAd failed to load: ${loadAdError.message}")
                    rewardedAd = null
                    loadedAdUnitId = null
                    onStateChanged(AdLoadState.Error(loadAdError.message))
                }
            }
        )
        return nonce
    }

    fun showRewardedAd(
        activity: Activity,
        onNetworkConfirmedReward: (rewardAmount: Int, rewardType: String) -> Unit,
        onAdDismissed: () -> Unit,
        onAdFailedToShow: (String) -> Unit
    ) {
        val ad = rewardedAd
        if (ad == null) {
            onAdFailedToShow("Ad is not loaded")
            return
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                loadedAdUnitId = null
                onAdDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                rewardedAd = null
                loadedAdUnitId = null
                onAdFailedToShow(adError.message)
            }
        }

        ad.show(activity) { rewardItem ->
            onNetworkConfirmedReward(rewardItem.amount, rewardItem.type)
        }
    }

    companion object {
        private const val TAG = "RewardedAdManager"
        private const val TEST_REWARDED_AD_UNIT_ID =
            "ca-app-pub-3940256099942544/5224354917"
    }
}
