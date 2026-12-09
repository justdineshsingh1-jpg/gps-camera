package com.gpsmapcamera.app.core.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomAddressDao {

    @Query("SELECT * FROM custom_addresses ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<CustomAddress>>

    @Query("SELECT * FROM custom_addresses ORDER BY updatedAt DESC")
    suspend fun getAll(): List<CustomAddress>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(address: CustomAddress): Long

    @Update
    suspend fun update(address: CustomAddress)

    @Delete
    suspend fun delete(address: CustomAddress)

    @Query("DELETE FROM custom_addresses WHERE id = :id")
    suspend fun deleteById(id: Long)
}
