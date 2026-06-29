package com.example.data.repository

import com.example.data.local.JsonStorageManager
import com.example.data.model.Vehicle
import com.example.data.model.Waybill
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class WaybillRepository(
    private val jsonStorage: JsonStorageManager
) {
    val allVehicles: Flow<List<Vehicle>> = jsonStorage.dataFlow.map { it.vehicles }
    val allWaybills: Flow<List<Waybill>> = jsonStorage.dataFlow.map { it.waybills }
    val appData = jsonStorage.dataFlow

    suspend fun getVehicleById(id: Int): Vehicle? = jsonStorage.getVehicleById(id)
    suspend fun getDefaultVehicle(): Vehicle? = jsonStorage.getVehicles().find { it.isDefault }

    suspend fun insertVehicle(vehicle: Vehicle): Long {
        val newId = jsonStorage.insertVehicle(vehicle)
        return newId.toLong()
    }

    suspend fun updateVehicle(vehicle: Vehicle) {
        jsonStorage.updateVehicle(vehicle)
    }

    suspend fun deleteVehicle(id: Int) = jsonStorage.deleteVehicle(id)

    suspend fun getWaybillById(id: Int): Waybill? = jsonStorage.getWaybillById(id)
    
    suspend fun insertWaybill(waybill: Waybill): Long {
        val newId = jsonStorage.insertWaybill(waybill)
        return newId.toLong()
    }

    suspend fun deleteWaybill(id: Int) = jsonStorage.deleteWaybill(id)

    suspend fun updateSettings(
        currentWaybillNumber: Int,
        lastOdometer: Int,
        customTemplateContent: String?,
        defaultDepartureCity: String
    ) {
        jsonStorage.updateSettings(
            currentWaybillNumber,
            lastOdometer,
            customTemplateContent,
            defaultDepartureCity
        )
    }

    suspend fun setCustomTemplateContent(content: String?) {
        jsonStorage.setCustomTemplateContent(content)
    }
}
