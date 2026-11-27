
package com.example.monetization

import android.app.Activity
import android.content.Context
import android.view.ViewGroup
import com.unity3d.ads.BannerAd
import com.unity3d.ads.BannerConfiguration
import com.unity3d.ads.BannerShowListener
import com.unity3d.ads.BannerSize
import com.unity3d.ads.LoadListener
import com.unity3d.ads.UnityAdsError
import com.unity3d.ads.IUnityAdsInitializationListener
import com.unity3d.ads.IUnityAdsLoadListener
import com.unity3d.ads.IUnityAdsShowListener
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsLoadOptions
import com.unity3d.ads.UnityAdsShowOptions

class UnityRewardedAdProvider : AdPlacementProvider,
    IUnityAdsInitializationListener, IUnityAdsLoadListener {

    @Volatile private var initialized = false
    @Volatile private var rewardedLoaded = false
    @Volatile private var interstitialLoaded = false
    private var bannerAd: BannerAd? = null
<<<<<<< HEAD
=======
    @Volatile private var bannerContainer: ViewGroup? = null
>>>>>>> eead772 (Integrate banner interstitial and rewarded ads)

    override fun initialize(context: Context) {
        if (initialized) return
        UnityAds.initialize(context.applicationContext, GAME_ID, true, this)
    }

    override fun onInitializationComplete() {
        initialized = true
        loadRewarded()
        loadInterstitial()
        loadBanner()
    }

    override fun onInitializationFailed(
        error: UnityAds.UnityAdsInitializationError,
        message: String
    ) {
        initialized = false
    }

    private fun loadRewarded() {
        if (!initialized || rewardedLoaded) return
        UnityAds.load(REWARDED_ID, UnityAdsLoadOptions(), this)
    }

    private fun loadInterstitial() {
        if (!initialized || interstitialLoaded) return
        UnityAds.load(INTERSTITIAL_ID, UnityAdsLoadOptions(), this)
    }

    private fun loadBanner() {
        if (!initialized || bannerAd != null) return

        val showListener = object : BannerShowListener {
            override fun onImpression(ad: BannerAd) = Unit
            override fun onClicked(ad: BannerAd) = Unit
            override fun onFailedToShow(
                ad: BannerAd,
                error: UnityAdsError
            ) = Unit
        }

        val config = BannerConfiguration.Builder(
            BANNER_ID,
            BannerSize(320, 50),
            showListener
        ).build()

        BannerAd.load(
            config,
            object : LoadListener<BannerAd> {
                override fun onAdLoaded(
                    ad: BannerAd?,
                    error: UnityAdsError?
                ) {
                    if (ad != null) {
                        bannerAd = ad
                    }
                }
            }
        )
    }

    fun showBannerIn(container: ViewGroup) {
<<<<<<< HEAD
        val view = bannerAd?.view ?: return
        (view.parent as? ViewGroup)?.removeView(view)
        container.addView(view)
=======
        bannerContainer = container
        val view = bannerAd?.view ?: return
        container.post {
            (view.parent as? ViewGroup)?.removeView(view)
            if (view.parent == null) {
                container.removeAllViews()
                container.addView(
                    view,
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                )
            }
        }
>>>>>>> eead772 (Integrate banner interstitial and rewarded ads)
    }

    override fun onUnityAdsAdLoaded(placementId: String) {
        when (placementId) {
            REWARDED_ID -> rewardedLoaded = true
            INTERSTITIAL_ID -> interstitialLoaded = true
        }
    }

    override fun onUnityAdsFailedToLoad(
        placementId: String,
        error: UnityAds.UnityAdsLoadError,
        message: String
    ) {
        when (placementId) {
            REWARDED_ID -> rewardedLoaded = false
            INTERSTITIAL_ID -> interstitialLoaded = false
        }
    }

    override fun isReady(placement: AdPlacement): Boolean {
        return when (placement) {
            AdPlacement.EXTRA_MOVES_REWARDED ->
                initialized && rewardedLoaded
            AdPlacement.LEVEL_INTERSTITIAL ->
                initialized && interstitialLoaded
        }
    }

    override fun showAd(
        activity: Activity,
        placement: AdPlacement,
        onCompleted: (rewarded: Boolean) -> Unit
    ) {
        val placementId = when (placement) {
            AdPlacement.EXTRA_MOVES_REWARDED -> REWARDED_ID
            AdPlacement.LEVEL_INTERSTITIAL -> INTERSTITIAL_ID
        }

        if (!isReady(placement)) {
            onCompleted(false)
            return
        }

        if (placement == AdPlacement.EXTRA_MOVES_REWARDED) {
            rewardedLoaded = false
        } else {
            interstitialLoaded = false
        }

        UnityAds.show(
            activity,
            placementId,
            UnityAdsShowOptions(),
            object : IUnityAdsShowListener {
                override fun onUnityAdsShowStart(placementId: String) = Unit
                override fun onUnityAdsShowClick(placementId: String) = Unit

                override fun onUnityAdsShowComplete(
                    placementId: String,
                    state: UnityAds.UnityAdsShowCompletionState
                ) {
                    onCompleted(
                        placement == AdPlacement.EXTRA_MOVES_REWARDED &&
                            state == UnityAds.UnityAdsShowCompletionState.COMPLETED
                    )
                    reload(placement)
                }

                override fun onUnityAdsShowFailure(
                    placementId: String,
                    error: UnityAds.UnityAdsShowError,
                    message: String
                ) {
                    onCompleted(false)
                    reload(placement)
                }
            }
        )
    }

    private fun reload(placement: AdPlacement) {
        if (placement == AdPlacement.EXTRA_MOVES_REWARDED) {
            loadRewarded()
        } else {
            loadInterstitial()
        }
    }

    companion object {
        const val GAME_ID = "800456439"
        const val REWARDED_ID = "BP_Rewarded_Android"
        const val INTERSTITIAL_ID = "BP_Interstitial_Android"
        const val BANNER_ID = "BP_Banner_Android"
    }
}

interface AdPlacementProvider {
    fun initialize(context: Context)
    fun showBannerIn(container: ViewGroup)
    fun isReady(placement: AdPlacement): Boolean
    fun showAd(
        activity: Activity,
        placement: AdPlacement,
        onCompleted: (rewarded: Boolean) -> Unit
    )
}

enum class AdPlacement {
    EXTRA_MOVES_REWARDED,
    LEVEL_INTERSTITIAL
}
