package com.gpsmapcamera.app.core.overlay

import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sinh

/**
 * Pure Web Mercator projection helpers for interactive slippy map tiles and ground-scale radius rings.
 */
object MapTileProjection {

    fun worldSizePx(zoom: Int, tileSizePx: Float): Double {
        return tileSizePx.toDouble() * (1 shl zoom.coerceIn(1, 20))
    }

    fun latLonToWorldPx(lat: Double, lon: Double, zoom: Int, tileSizePx: Float): Pair<Double, Double> {
        val worldSize = worldSizePx(zoom, tileSizePx)
        val x = (lon + 180.0) / 360.0 * worldSize
        val clampedLat = lat.coerceIn(-85.05112878, 85.05112878)
        val sinLat = sin(Math.toRadians(clampedLat))
        val y = (0.5 - ln((1.0 + sinLat) / (1.0 - sinLat)) / (4.0 * PI)) * worldSize
        return x to y
    }

    fun worldPxToLatLon(worldX: Double, worldY: Double, zoom: Int, tileSizePx: Float): Pair<Double, Double> {
        val worldSize = worldSizePx(zoom, tileSizePx)
        val wrappedX = ((worldX % worldSize) + worldSize) % worldSize
        val lon = (wrappedX / worldSize) * 360.0 - 180.0
        val clampedY = worldY.coerceIn(0.0, worldSize)
        val n = PI - 2.0 * PI * (clampedY / worldSize)
        val lat = Math.toDegrees(atan(sinh(n)))
        return lat to lon
    }

    fun metersPerPixel(lat: Double, zoom: Int, tileSizePx: Float): Double {
        val clampedLat = lat.coerceIn(-85.05112878, 85.05112878)
        val scaleFactor = tileSizePx.toDouble() / 256.0
        return 156543.03392 * cos(Math.toRadians(clampedLat)) / (2.0.pow(zoom.toDouble()) * scaleFactor)
    }
}
