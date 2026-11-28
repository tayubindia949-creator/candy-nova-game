package com.example.monetization

import android.app.Activity
import android.content.Context
import android.view.ViewGroup

class NoOpAdPlacementProvider : AdPlacementProvider {
    override fun initialize(context: Context) = Unit

    override fun showBannerIn(container: ViewGroup) {
        container.removeAllViews()
    }

    override fun isReady(placement: AdPlacement): Boolean = false

    override fun showAd(
        activity: Activity,
        placement: AdPlacement,
        onCompleted: (rewarded: Boolean) -> Unit
    ) {
        onCompleted(false)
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
