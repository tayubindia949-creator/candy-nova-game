package com.example.monetization

import android.app.Activity
import android.content.Context
import com.unity3d.ads.IUnityAdsInitializationListener
import com.unity3d.ads.IUnityAdsLoadListener
import com.unity3d.ads.IUnityAdsShowListener
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsLoadOptions
import com.unity3d.ads.UnityAdsShowOptions

/** Rewarded-only Unity Ads integration. Test mode stays enabled until the app is verified. */
class UnityRewardedAdProvider : AdPlacementProvider,
    IUnityAdsInitializationListener, IUnityAdsLoadListener {

    @Volatile private var initialized = false
    @Volatile private var loaded = false
    @Volatile private var loading = false
    @Volatile private var pendingRewardCallback: ((Boolean) -> Unit)? = null

    override fun initialize(context: Context) {
        if (initialized) return
        UnityAds.initialize(context.applicationContext, GAME_ID, true, this)
    }

    override fun onInitializationComplete() {
        initialized = true
        loadRewarded()
    }

    override fun onInitializationFailed(error: UnityAds.UnityAdsInitializationError, message: String) {
        initialized = false
        loading = false
    }

    private fun loadRewarded() {
        if (!initialized || loading || loaded) return
        loading = true
        UnityAds.load(PLACEMENT_ID, UnityAdsLoadOptions(), this)
    }

    override fun onUnityAdsAdLoaded(placementId: String) {
        if (placementId == PLACEMENT_ID) loaded = true
        loading = false
    }

    override fun onUnityAdsFailedToLoad(
        placementId: String,
        error: UnityAds.UnityAdsLoadError,
        message: String
    ) {
        loading = false
        loaded = false
    }

    override fun isReady(placement: AdPlacement): Boolean =
        placement == AdPlacement.EXTRA_MOVES_REWARDED && initialized && loaded

    override fun showAd(
        activity: Activity,
        placement: AdPlacement,
        onCompleted: (rewarded: Boolean) -> Unit
    ) {
        if (placement != AdPlacement.EXTRA_MOVES_REWARDED || !isReady(placement)) {
            onCompleted(false)
            loadRewarded()
            return
        }
        loaded = false
        pendingRewardCallback = onCompleted
        UnityAds.show(activity, PLACEMENT_ID, UnityAdsShowOptions(), object : IUnityAdsShowListener {
            override fun onUnityAdsShowStart(placementId: String) = Unit
            override fun onUnityAdsShowClick(placementId: String) = Unit
            override fun onUnityAdsShowComplete(
                placementId: String,
                state: UnityAds.UnityAdsShowCompletionState
            ) {
                finishReward(state == UnityAds.UnityAdsShowCompletionState.COMPLETED)
            }
            override fun onUnityAdsShowFailure(
                placementId: String,
                error: UnityAds.UnityAdsShowError,
                message: String
            ) {
                finishReward(false)
            }
        })
    }

    private fun finishReward(rewarded: Boolean) {
        pendingRewardCallback?.invoke(rewarded)
        pendingRewardCallback = null
        loadRewarded()
    }

    companion object {
        const val GAME_ID = "800456439"
        const val PLACEMENT_ID = "BP_Rewarded_Android"
    }
}

interface AdPlacementProvider {
    fun initialize(context: Context)
    fun isReady(placement: AdPlacement): Boolean
    fun showAd(activity: Activity, placement: AdPlacement, onCompleted: (rewarded: Boolean) -> Unit)
}

enum class AdPlacement { EXTRA_MOVES_REWARDED }
