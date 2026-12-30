package eu.kanade.domain.ui.model

/** Animation speed multiplier for iOS Mode motion. */
enum class IosMotionSpeed(val multiplier: Float) {
    HALF(0.5f),
    NORMAL(1f),
    FAST(1.5f),
}
