package com.gpsmapcamera.app.core.geocoder

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.os.Build
import com.gpsmapcamera.app.core.data.local.AddressDao
import com.gpsmapcamera.app.core.data.local.CachedAddress
import com.gpsmapcamera.app.core.data.local.CustomAddress
import com.gpsmapcamera.app.core.data.local.CustomAddressDao
import com.gpsmapcamera.app.core.location.OpenLocationCode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

data class ResolvedAddress(
    val formattedAddress: String,
    val city: String?,
    val state: String?,
    val country: String?,
    val isFromCache: Boolean = false,
    val customAddressId: Long? = null
)

data class AreaSearchResult(
    val title: String,
    val subtitle: String,
    val latitude: Double,
    val longitude: Double
)

@Singleton
class AddressRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val addressDao: AddressDao,
    private val customAddressDao: CustomAddressDao
) {
    private val geocoder by lazy { Geocoder(context, Locale.getDefault()) }

    val savedCustomAddresses: Flow<List<CustomAddress>> = customAddressDao.observeAll()

    private val _activeCustomAddressId = MutableStateFlow<Long?>(null)
    val activeCustomAddressId: StateFlow<Long?> = _activeCustomAddressId.asStateFlow()

    private val _forceDetectedOnly = MutableStateFlow(false)
    val forceDetectedOnly: StateFlow<Boolean> = _forceDetectedOnly.asStateFlow()

    private var forcedDetectedLat: Double = 0.0
    private var forcedDetectedLon: Double = 0.0

    fun selectCustomAddress(id: Long) {
        _forceDetectedOnly.value = false
        _activeCustomAddressId.value = id
    }

    fun selectDetectedAddress(currentLat: Double = 0.0, currentLon: Double = 0.0) {
        _activeCustomAddressId.value = null
        _forceDetectedOnly.value = true
        forcedDetectedLat = currentLat
        forcedDetectedLon = currentLon
    }

    suspend fun saveCustomAddress(address: CustomAddress, selectNow: Boolean = true): Long = withContext(Dispatchers.IO) {
        val stamped = address.copy(updatedAt = System.currentTimeMillis())
        val savedId = if (stamped.id > 0L) {
            customAddressDao.update(stamped)
            stamped.id
        } else {
            customAddressDao.insert(stamped)
        }
        if (selectNow) {
            _forceDetectedOnly.value = false
            _activeCustomAddressId.value = savedId
        }
        savedId
    }

    suspend fun deleteCustomAddress(address: CustomAddress) = withContext(Dispatchers.IO) {
        customAddressDao.delete(address)
        if (_activeCustomAddressId.value == address.id) {
            _activeCustomAddressId.value = null
        }
    }

    /**
     * Resolves the address in a layered fashion:
     * 0. Custom geofenced address override (if active or within radiusMeters of locked anchor).
     * 1. Online: Native Geocoder with 2-second timeout.
     * 2. Offline: Embedded regional database (Assam, Manipur, Meghalaya, etc.).
     * 3. Offline: Room database cache if within ~35 meters.
     * 4. Final Fallback: Plus Code.
     */
    suspend fun resolveAddress(
        latitude: Double,
        longitude: Double,
        isOnline: Boolean
    ): ResolvedAddress = withContext(Dispatchers.IO) {
        if (latitude == 0.0 && longitude == 0.0) {
            return@withContext ResolvedAddress("Acquiring GPS...", null, null, null)
        }

        // If the agent moved >50m away from where they clicked "Detected address",
        // re-enable automatic geofence matching for saved custom sites along their route.
        if (_forceDetectedOnly.value && forcedDetectedLat != 0.0) {
            val movedFromOverride = CustomAddressMatcher.distanceMeters(
                latitude, longitude, forcedDetectedLat, forcedDetectedLon
            )
            if (movedFromOverride > 50.0) {
                _forceDetectedOnly.value = false
            }
        }

        val saved = customAddressDao.getAll()
        val matchedCustom = CustomAddressMatcher.findMatchingCustomAddress(
            latitude = latitude,
            longitude = longitude,
            savedAddresses = saved,
            preferredCustomId = _activeCustomAddressId.value,
            forceDetectedOnly = _forceDetectedOnly.value
        )
        if (matchedCustom != null) {
            _activeCustomAddressId.value = matchedCustom.id
            return@withContext ResolvedAddress(
                formattedAddress = matchedCustom.addressLine,
                city = matchedCustom.city.ifBlank { null },
                state = matchedCustom.state.ifBlank { null },
                country = matchedCustom.country.ifBlank { "India" },
                isFromCache = false,
                customAddressId = matchedCustom.id
            )
        } else {
            _activeCustomAddressId.value = null
        }

        resolveDetectedOnly(latitude, longitude, isOnline)
    }

    /**
     * Always resolves the raw detected address (ignoring saved custom overrides)
     * for display on the "Detected address" card inside Edit Address.
     */
    suspend fun resolveDetectedOnly(
        latitude: Double,
        longitude: Double,
        isOnline: Boolean
    ): ResolvedAddress = withContext(Dispatchers.IO) {
        if (latitude == 0.0 && longitude == 0.0) {
            return@withContext ResolvedAddress("Acquiring GPS...", null, null, null)
        }

        // Layer 1: Online Geocoder (if online)
        if (isOnline && Geocoder.isPresent()) {
            val onlineResult = withTimeoutOrNull(2000L) {
                fetchOnlineAddress(latitude, longitude)
            }
            if (onlineResult != null) {
                // Cache into Room for future offline reuse
                cacheAddress(latitude, longitude, onlineResult)
                return@withContext onlineResult
            }
        }

        // Layer 2: Embedded Regional Offline Database (Instant, real-time dynamic distance, direction, and Plus Code)
        // Checked FIRST in offline mode so user gets live on-device geocoding that updates with every move
        val offlineRegionalResult = NortheastOfflineDatabase.resolveOffline(latitude, longitude)
        if (offlineRegionalResult != null) {
            return@withContext offlineRegionalResult
        }

        // Layer 3: Offline Room Cache fallback (only if outside embedded database regions)
        val cached = findCachedAddressWithin35m(latitude, longitude)
        if (cached != null) {
            val shortCode = OpenLocationCode.getShortCode(latitude, longitude)
            val cleaned = cached.formattedAddress.replaceFirst(Regex("^[a-zA-Z0-9]{4}\\+[a-zA-Z0-9]{2,3},\\s*"), "")
            val dynamicAddress = "$shortCode, $cleaned"
            return@withContext ResolvedAddress(
                formattedAddress = dynamicAddress,
                city = cached.city,
                state = cached.state,
                country = cached.country,
                isFromCache = true
            )
        }

        // Layer 4: Final Fallback (Coordinates + Plus Code)
        val plusCode = OpenLocationCode.encode(latitude, longitude)
        val fallbackAddress = "Plus Code: $plusCode"
        ResolvedAddress(
            formattedAddress = fallbackAddress,
            city = null,
            state = null,
            country = null,
            isFromCache = false
        )
    }

    private suspend fun fetchOnlineAddress(latitude: Double, longitude: Double): ResolvedAddress? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { continuation ->
                    geocoder.getFromLocation(latitude, longitude, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) {
                            val addr = addresses.firstOrNull()
                            if (addr != null) {
                                continuation.resume(formatAddress(addr))
                            } else {
                                continuation.resume(null)
                            }
                        }

                        override fun onError(errorMessage: String?) {
                            continuation.resume(null)
                        }
                    })
                }
            } else {
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocation(latitude, longitude, 1)
                addresses?.firstOrNull()?.let { formatAddress(it) }
            }
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Searches areas online via Android Geocoder (when online) and merges offline Northeast/Manipur nodes.
     */
    suspend fun searchArea(query: String, isOnline: Boolean): List<AreaSearchResult> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()

        val results = mutableListOf<AreaSearchResult>()

        if (isOnline && Geocoder.isPresent()) {
            val online = withTimeoutOrNull(2500L) {
                try {
                    val addrs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        suspendCancellableCoroutine<List<Address>> { cont ->
                            geocoder.getFromLocationName(trimmed, 5, object : Geocoder.GeocodeListener {
                                override fun onGeocode(addresses: MutableList<Address>) {
                                    cont.resume(addresses)
                                }
                                override fun onError(errorMessage: String?) {
                                    cont.resume(emptyList())
                                }
                            })
                        }
                    } else {
                        @Suppress("DEPRECATION")
                        geocoder.getFromLocationName(trimmed, 5) ?: emptyList()
                    }
                    addrs.mapNotNull { addr ->
                        if (!addr.hasLatitude() || !addr.hasLongitude()) return@mapNotNull null
                        val title = addr.featureName ?: addr.thoroughfare ?: addr.locality ?: trimmed
                        val subtitle = listOfNotNull(addr.subLocality, addr.locality, addr.adminArea, addr.postalCode)
                            .distinct()
                            .joinToString(", ")
                        AreaSearchResult(title, subtitle, addr.latitude, addr.longitude)
                    }
                } catch (_: Exception) {
                    emptyList()
                }
            } ?: emptyList()
            results.addAll(online)
        }

        val offlineMatches = NortheastOfflineDatabase.searchPlaces(trimmed, limit = 8).map { p ->
            AreaSearchResult(
                title = p.name,
                subtitle = "${p.district}, ${p.state} ${p.pincode}",
                latitude = p.latitude,
                longitude = p.longitude
            )
        }
        for (item in offlineMatches) {
            if (results.none { CustomAddressMatcher.distanceMeters(it.latitude, it.longitude, item.latitude, item.longitude) < 500.0 }) {
                results.add(item)
            }
        }
        results
    }

    private fun formatAddress(addr: Address): ResolvedAddress {
        val parts = mutableListOf<String>()

        val road = addr.thoroughfare ?: addr.subThoroughfare
        if (!road.isNullOrBlank()) parts.add(road)

        val locality = addr.subLocality ?: addr.featureName
        if (!locality.isNullOrBlank() && locality != road) parts.add(locality)

        val city = addr.locality ?: addr.subAdminArea
        if (!city.isNullOrBlank()) parts.add(city)

        val district = addr.subAdminArea
        if (!district.isNullOrBlank() && district != city) parts.add(district)

        val state = addr.adminArea
        val postal = addr.postalCode
        if (!state.isNullOrBlank()) {
            if (!postal.isNullOrBlank()) parts.add("$state $postal") else parts.add(state)
        }

        val country = addr.countryName
        if (!country.isNullOrBlank()) parts.add(country)

        val formatted = if (parts.isNotEmpty()) {
            parts.joinToString(", ")
        } else {
            addr.getAddressLine(0) ?: "Unknown Location"
        }

        return ResolvedAddress(
            formattedAddress = formatted,
            city = city,
            state = state,
            country = country,
            isFromCache = false
        )
    }

    private suspend fun cacheAddress(lat: Double, lon: Double, resolved: ResolvedAddress) {
        try {
            addressDao.insertAddress(
                CachedAddress(
                    latitude = lat,
                    longitude = lon,
                    formattedAddress = resolved.formattedAddress,
                    city = resolved.city,
                    state = resolved.state,
                    country = resolved.country,
                    timestamp = System.currentTimeMillis()
                )
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private suspend fun findCachedAddressWithin35m(lat: Double, lon: Double): CachedAddress? {
        val delta = 0.0004 // ~44 meters
        val candidates = addressDao.findCandidatesInBoundingBox(
            minLat = lat - delta,
            maxLat = lat + delta,
            minLon = lon - delta,
            maxLon = lon + delta
        )

        val results = FloatArray(1)
        for (candidate in candidates) {
            Location.distanceBetween(lat, lon, candidate.latitude, candidate.longitude, results)
            if (results[0] <= 35.0f) {
                return candidate
            }
        }
        return null
    }
}
