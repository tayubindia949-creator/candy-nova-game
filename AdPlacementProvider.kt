package com.example.monetization

/**
 * Modular ad placement abstraction kept cleanly decoupled from gameplay and UI
 * so Unity Ads (interstitial / rewarded) can be plugged in later without refactoring.
 * Currently uses [NoOpAdPlacementProvider] with zero ads enabled.
 */
enum class AdPlacement {
    LEVEL_COMPLETE_INTERSTITIAL,
    EXTRA_MOVES_REWARDED
}

interface AdPlacementProvider {
    fun initialize()
    fun isReady(placement: AdPlacement): Boolean
    fun showAd(placement: AdPlacement, onCompleted: (rewarded: Boolean) -> Unit)
}

class NoOpAdPlacementProvider : AdPlacementProvider {
    override fun initialize() = Unit
    override fun isReady(placement: AdPlacement): Boolean = false
    override fun showAd(placement: AdPlacement, onCompleted: (rewarded: Boolean) -> Unit) {
        onCompleted(false)
    }
}
