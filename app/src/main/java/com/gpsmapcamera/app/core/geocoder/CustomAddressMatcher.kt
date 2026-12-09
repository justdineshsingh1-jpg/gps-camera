package com.gpsmapcamera.app.core.geocoder

import com.gpsmapcamera.app.core.data.local.CustomAddress
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure geofence matcher for saved custom addresses.
 * Coordinates are never overridden; only address text is matched within [CustomAddress.radiusMeters].
 */
object CustomAddressMatcher {

    fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    /**
     * Picks the active custom address for ([latitude], [longitude]), or null if auto-detected
     * address should be used.
     *
     * @param forceDetectedOnly True when the user explicitly switched back to "Detected address".
     * @param preferredCustomId Optional explicitly chosen saved address ID.
     */
    fun findMatchingCustomAddress(
        latitude: Double,
        longitude: Double,
        savedAddresses: List<CustomAddress>,
        preferredCustomId: Long? = null,
        forceDetectedOnly: Boolean = false
    ): CustomAddress? {
        if (forceDetectedOnly || savedAddresses.isEmpty()) return null
        if (latitude == 0.0 && longitude == 0.0) return null

        // If user explicitly picked a saved address, keep it active while inside its radius
        // (or always if radiusMeters == 0).
        if (preferredCustomId != null) {
            val preferred = savedAddresses.firstOrNull { it.id == preferredCustomId }
            if (preferred != null) {
                if (preferred.radiusMeters <= 0) return preferred
                val dist = distanceMeters(latitude, longitude, preferred.anchorLatitude, preferred.anchorLongitude)
                if (dist <= preferred.radiusMeters) return preferred
            }
        }

        // Otherwise auto-match any saved address whose geofence covers the live GPS position.
        // Pick the closest anchor among matching entries (ties broken by most recently updated).
        return savedAddresses
            .mapNotNull { addr ->
                val dist = distanceMeters(latitude, longitude, addr.anchorLatitude, addr.anchorLongitude)
                val matches = addr.radiusMeters <= 0 || dist <= addr.radiusMeters
                if (matches) addr to dist else null
            }
            .minWithOrNull(compareBy<Pair<CustomAddress, Double>> { it.second }.thenByDescending { it.first.updatedAt })
            ?.first
    }
}
