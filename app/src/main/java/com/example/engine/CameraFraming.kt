package com.example.engine

import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.math.tan

/** Fits a bounding sphere to 78% of the shorter viewport dimension. */
internal fun framingDistance(radius: Float, width: Int, height: Int, fovDegrees: Int): Float {
    val aspect = width.toDouble() / height
    val tangent = 0.78 * min(1.0, aspect) * tan(fovDegrees * PI / 360.0)
    // Project the sphere's silhouette at the tangent point, not at its centre plane.
    return (radius * sqrt(1.0 + 1.0 / (tangent * tangent))).toFloat()
}
