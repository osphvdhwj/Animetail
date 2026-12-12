package eu.kanade.tachiyomi.rust

import androidx.annotation.VisibleForTesting

/** Pure Kotlin gesture calculations used when the Rust JNI backend is unavailable. */
internal object RustPlaybackGestureFallback {

    internal fun evaluateHorizontalSeekDragKotlin(
            startPosSec: Int,
            currentPosSec: Float,
            durationSec: Float,
            startX: Float,
            curX: Float,
            dragAmount: Float,
            sensPercent: Int,
        ): IntArray {
            if (
                !currentPosSec.isFinite() ||
                !durationSec.isFinite() ||
                !startX.isFinite() ||
                !curX.isFinite() ||
                !dragAmount.isFinite() ||
                durationSec <= 0f
            ) {
                return intArrayOf(0, startPosSec.coerceAtLeast(0), 0)
            }
            if ((currentPosSec <= 0f && dragAmount < 0f) || (currentPosSec >= durationSec && dragAmount > 0f)) {
                return intArrayOf(0, startPosSec.coerceAtLeast(0), 0)
            }
    
            val sens = 0.15f * (sensPercent / 100f)
            val dragDelta = (curX - startX) * sens
            if (!dragDelta.isFinite()) return intArrayOf(0, startPosSec.coerceAtLeast(0), 0)
    
            val start = startPosSec.toLong()
            val rawTarget = start + dragDelta.toInt().toLong()
            val maxSec = durationSec.toInt().coerceAtLeast(0).toLong()
            val target = rawTarget.coerceIn(0L, maxSec)
    
            val deltaMin = -start
            val deltaMax = (durationSec - startPosSec.toFloat()).toInt().toLong()
            val delta = (rawTarget - start)
                .coerceIn(minOf(deltaMin, deltaMax), maxOf(deltaMin, deltaMax))
                .coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong())
                .toInt()
    
            return intArrayOf(1, target.toInt(), delta)
        }

    internal fun evaluateHoldSpeedDragKotlin(startSpeedIdx: Int, startX: Float, curX: Float, speedsLen: Int): Int {
            if (speedsLen <= 0) return 0
            if (!startX.isFinite() || !curX.isFinite()) {
                return startSpeedIdx.coerceIn(0, speedsLen - 1)
            }
            val shift = ((curX - startX) / 100f).toInt()
            val target = startSpeedIdx.toLong() + shift.toLong()
            return target.coerceIn(0L, (speedsLen - 1).toLong()).toInt()
        }

    internal fun evaluateVerticalDragKotlin(
            isBrightness: Boolean,
            origBrightness: Float,
            origVol: Int,
            origMpvVol: Int,
            curVol: Int,
            curMpvVol: Int,
            maxVol: Int,
            boostCap: Int,
            startY: Float,
            mpvStartY: Float,
            curY: Float,
            deltaY: Float,
            sensPercent: Int,
        ): FloatArray {
            if (!startY.isFinite() || !mpvStartY.isFinite() || !curY.isFinite() || !deltaY.isFinite()) {
                return if (isBrightness) {
                    val current = if (origBrightness.isFinite()) origBrightness.coerceIn(-0.75f, 1f) else 0f
                    floatArrayOf(0f, current, 0f, 0f)
                } else {
                    floatArrayOf(1f, origVol.coerceIn(0, maxVol.coerceAtLeast(0)).toFloat(), 0f, 0f)
                }
            }
    
            val vertSens = sensPercent.toDouble() / 100.0
            if (isBrightness) {
                val base = if (origBrightness.isFinite()) origBrightness.toDouble() else 0.0
                val effY = if (startY == 0f) curY else startY
                val brightness = (base + (effY.toDouble() - curY.toDouble()) * 0.001 * vertSens)
                    .coerceIn(-0.75, 1.0)
                    .toFloat()
                return floatArrayOf(0f, brightness, if (startY == 0f) 1f else 0f, 0f)
            }
    
            val mpvOffset = curMpvVol.toLong() - 100L
            val incBoost = boostCap > 0 && curVol == maxVol && mpvOffset < boostCap.toLong() && deltaY < 0f
            val decBoost = boostCap > 0 && curVol == maxVol && mpvOffset in 1L..boostCap.toLong() && deltaY > 0f
            return if (incBoost || decBoost) {
                val effY = if (mpvStartY == 0f) curY else mpvStartY
                val change = ((effY.toDouble() - curY.toDouble()) * 0.001 * boostCap.toDouble() * vertSens).toInt()
                val upper = (100L + boostCap.toLong()).coerceAtMost(Int.MAX_VALUE.toLong())
                val mpvV = (origMpvVol.toLong() + change.toLong()).coerceIn(100L, upper).toInt()
                floatArrayOf(2f, mpvV.toFloat(), 0f, if (mpvStartY == 0f) 1f else 0f)
            } else {
                val effY = if (startY == 0f) curY else startY
                val change = ((effY.toDouble() - curY.toDouble()) * 0.001 * maxVol.coerceAtLeast(1).toDouble() * vertSens).toInt()
                val volume = (origVol.toLong() + change.toLong())
                    .coerceIn(0L, maxVol.coerceAtLeast(0).toLong())
                    .toInt()
                floatArrayOf(1f, volume.toFloat(), if (startY == 0f) 1f else 0f, 0f)
            }
        }
}
