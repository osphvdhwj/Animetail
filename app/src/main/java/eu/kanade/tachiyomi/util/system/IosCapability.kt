package eu.kanade.tachiyomi.util.system

import android.animation.ValueAnimator
import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import tachiyomi.presentation.core.design.IosCapabilityTier

/**
 * Device capability detection for iOS Mode. Defaults stay off on weak devices.
 */
object IosCapability {
    /**
     * Tier 2 (full): API 31+ with RenderEffect blur, not low-RAM, battery saver off.
     * Tier 1: motion on, glass blur off (older Android, low-RAM, or battery saver).
     * Tier 0: minimal fades only (Android 7.1 and older, where modern spring motion is unsafe).
     */
    fun detectTier(context: Context): IosCapabilityTier {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return IosCapabilityTier.TIER_0
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val lowRam = activityManager?.isLowRamDevice == true ||
            (activityManager?.memoryClass ?: 256) < 192
        val powerSave = isBatterySaverOn(context)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !lowRam && !powerSave) {
            IosCapabilityTier.TIER_2
        } else {
            IosCapabilityTier.TIER_1
        }
    }

    /** True when the system lets animations run (animator duration scale is not 0). */
    fun areSystemAnimationsAllowed(context: Context): Boolean {
        val scale = runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
        if (scale == 0f) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ValueAnimator.areAnimatorsEnabled()
        } else {
            true
        }
    }

    fun isBatterySaverOn(context: Context): Boolean =
        runCatching {
            (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isPowerSaveMode == true
        }.getOrDefault(false)

    fun isBlurSupportedByApi(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
}

/**
 * User choice stored in preferences. [AUTO] resolves to ON only on capability Tier 2.
 */
enum class IosModeUserChoice { AUTO, ON, OFF }
