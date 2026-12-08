package com.example.sonicdialer.ui.components

import kotlin.math.abs
import kotlin.math.round

/**
 * Pure Kotlin mathematical helpers for Liquid Glass droplet morphing,
 * two-finger pinch detection, and Visual Position Editor grid snapping.
 */
object LiquidDropletMath {
  /**
   * Computes normalized droplet morph progress [0f..1f] from upward vertical drag delta.
   * dragY <= 0 means dragging upward. Returns 0f for downward/zero drag.
   */
  fun morphProgress(dragY: Float, thresholdPx: Float): Float {
    if (dragY >= 0f || thresholdPx <= 1f) return 0f
    return (abs(dragY) / thresholdPx).coerceIn(0f, 1f)
  }

  /**
   * Determines whether releasing an upward drag should settle into the compact floating pill.
   */
  fun shouldCollapseOnRelease(progress: Float, velocityY: Float): Boolean {
    return progress >= 0.48f || velocityY < -900f
  }

  /**
   * Computes top taper factor for the reverse water-droplet silhouette (narrower peak as morph progresses).
   */
  fun topWidthRatio(progress: Float): Float {
    val p = progress.coerceIn(0f, 1f)
    return 1.0f - (0.38f * p)
  }

  /**
   * Computes bottom bulb bulge factor for the reverse water-droplet base.
   */
  fun bottomNeckPinchRatio(progress: Float): Float {
    val p = progress.coerceIn(0f, 1f)
    return 1.0f - (0.08f * p)
  }
}

object PinchGestureMath {
  /**
   * Evaluates a 2-finger pinch scale change. Returns true when fingers pinched inward enough
   * to trigger smart compact call mode without colliding with normal 1-finger scrolling.
   */
  fun isPinchInTriggered(cumulativeZoom: Float, pointerCount: Int, enabled: Boolean): Boolean {
    if (!enabled || pointerCount != 2) return false
    return cumulativeZoom <= 0.72f
  }
}

object PositionGridMath {
  fun snapDp(valueDp: Float, snapEnabled: Boolean, stepDp: Float = 8f): Float {
    if (!snapEnabled || stepDp <= 0f) return valueDp
    return round(valueDp / stepDp) * stepDp
  }
}
