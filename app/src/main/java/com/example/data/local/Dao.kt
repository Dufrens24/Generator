package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.Vehicle
import com.example.data.model.Waybill
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {
    @Query("SELECT * FROM vehicles ORDER BY name ASC")
    fun getAllVehicles(): Flow<List<Vehicle>>

    @Query("SELECT * FROM vehicles WHERE id = :id LIMIT 1")
    suspend fun getVehicleById(id: Int): Vehicle?

    @Query("SELECT * FROM vehicles WHERE isDefault = 1 LIMIT 1")
    suspend fun getDefaultVehicle(): Vehicle?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVehicle(vehicle: Vehicle): Long

    @Update
    suspend fun updateVehicle(vehicle: Vehicle)

    @Query("DELETE FROM vehicles WHERE id = :id")
    suspend fun deleteVehicleById(id: Int)

    @Query("UPDATE vehicles SET isDefault = 0")
    suspend fun clearDefaultVehicles()
}

@Dao
interface WaybillDao {
    @Query("SELECT * FROM waybills ORDER BY createdTimestamp DESC")
    fun getAllWaybills(): Flow<List<Waybill>>

    @Query("SELECT * FROM waybills WHERE id = :id LIMIT 1")
    suspend fun getWaybillById(id: Int): Waybill?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWaybill(waybill: Waybill): Long

    @Query("DELETE FROM waybills WHERE id = :id")
    suspend fun deleteWaybillById(id: Int)
}
