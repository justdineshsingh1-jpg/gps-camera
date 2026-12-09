package com.gpsmapcamera.app.core.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [CachedAddress::class, CustomAddress::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun addressDao(): AddressDao
    abstract fun customAddressDao(): CustomAddressDao
}
