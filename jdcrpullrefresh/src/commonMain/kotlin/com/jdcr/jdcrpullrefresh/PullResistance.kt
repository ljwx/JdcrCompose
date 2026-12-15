package com.jdcr.jdcrpullrefresh

import kotlin.math.min
import kotlin.math.pow

internal fun calculatePullOffset(
    rawDistancePx: Float,
    dragRate: Float,
    triggerDistancePx: Float,
    maxPullDistancePx: Float,
    resistanceHeightPx: Float,
): Float {
    if (rawDistancePx <= 0f) return 0f
    val dampedDistance = rawDistancePx * dragRate
    if (dampedDistance <= triggerDistancePx) return dampedDistance

    val overPullInput = dampedDistance - triggerDistancePx
    val maxOverPullDistance = maxPullDistancePx - triggerDistancePx
    val height = resistanceHeightPx.coerceAtLeast(1f)
    val resistedOverPull = maxOverPullDistance *
        (1.0 - 100.0.pow((-overPullInput / height).toDouble())).toFloat()
    return triggerDistancePx + min(resistedOverPull, overPullInput)
}
