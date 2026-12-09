package com.gpsmapcamera.app.core.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * User-defined custom address anchored to a real hardware GPS position and geofence radius.
 * When the device is inside [radiusMeters] of ([anchorLatitude], [anchorLongitude]),
 * [addressLine], [city], [state], [country] override auto-detected text on the stamp while
 * displayed GPS coordinates remain strictly locked to real live hardware GPS.
 */
@Entity(tableName = "custom_addresses")
data class CustomAddress(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String = "",
    val addressLine: String,
    val city: String,
    val state: String,
    val country: String = "India",
    val anchorLatitude: Double,
    val anchorLongitude: Double,
    val radiusMeters: Int = 50,
    val updatedAt: Long = System.currentTimeMillis()
)
