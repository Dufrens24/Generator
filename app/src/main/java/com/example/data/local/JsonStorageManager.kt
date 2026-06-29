package com.example.data.local

import android.content.Context
import com.example.data.model.Vehicle
import com.example.data.model.Waybill
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

class JsonStorageManager(private val context: Context) {

    data class AppData(
        val vehicles: List<Vehicle> = emptyList(),
        val waybills: List<Waybill> = emptyList(),
        val currentWaybillNumber: Int = 1,
        val lastOdometer: Int = 100000,
        val customTemplateContent: String? = null,
        val defaultDepartureCity: String = "Одеса"
    )

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val appDataAdapter = moshi.adapter(AppData::class.java)
    private val storageFile = File(context.filesDir, "waybills_storage.json")

    private val _dataFlow = MutableStateFlow(AppData())
    val dataFlow: StateFlow<AppData> = _dataFlow.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        try {
            if (storageFile.exists()) {
                val jsonStr = storageFile.readText(Charsets.UTF_8)
                val data = appDataAdapter.fromJson(jsonStr)
                if (data != null) {
                    _dataFlow.value = data
                }
            } else {
                // Initialize default data or write empty
                saveDataDirectly(AppData())
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun saveDataDirectly(data: AppData) {
        try {
            val jsonStr = appDataAdapter.indent("  ").toJson(data)
            storageFile.writeText(jsonStr, Charsets.UTF_8)
            _dataFlow.value = data
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun saveData(data: AppData) = withContext(Dispatchers.IO) {
        saveDataDirectly(data)
    }

    // Vehicle operations
    suspend fun getVehicles(): List<Vehicle> = withContext(Dispatchers.IO) {
        _dataFlow.value.vehicles
    }

    suspend fun getVehicleById(id: Int): Vehicle? = withContext(Dispatchers.IO) {
        _dataFlow.value.vehicles.find { it.id == id }
    }

    suspend fun insertVehicle(vehicle: Vehicle): Int = withContext(Dispatchers.IO) {
        val current = _dataFlow.value
        val newId = (current.vehicles.maxOfOrNull { it.id } ?: 0) + 1
        val newVehicle = vehicle.copy(id = newId)
        
        val updatedVehicles = if (vehicle.isDefault) {
            current.vehicles.map { it.copy(isDefault = false) } + newVehicle
        } else {
            current.vehicles + newVehicle
        }
        
        saveDataDirectly(current.copy(vehicles = updatedVehicles))
        newId
    }

    suspend fun updateVehicle(vehicle: Vehicle) = withContext(Dispatchers.IO) {
        val current = _dataFlow.value
        val updatedVehicles = current.vehicles.map {
            if (it.id == vehicle.id) {
                vehicle
            } else {
                if (vehicle.isDefault) it.copy(isDefault = false) else it
            }
        }
        saveDataDirectly(current.copy(vehicles = updatedVehicles))
    }

    suspend fun deleteVehicle(id: Int) = withContext(Dispatchers.IO) {
        val current = _dataFlow.value
        val updatedVehicles = current.vehicles.filter { it.id != id }
        saveDataDirectly(current.copy(vehicles = updatedVehicles))
    }

    suspend fun clearDefaultVehicles() = withContext(Dispatchers.IO) {
        val current = _dataFlow.value
        val updatedVehicles = current.vehicles.map { it.copy(isDefault = false) }
        saveDataDirectly(current.copy(vehicles = updatedVehicles))
    }

    // Waybill operations
    suspend fun getWaybills(): List<Waybill> = withContext(Dispatchers.IO) {
        _dataFlow.value.waybills
    }

    suspend fun getWaybillById(id: Int): Waybill? = withContext(Dispatchers.IO) {
        _dataFlow.value.waybills.find { it.id == id }
    }

    suspend fun insertWaybill(waybill: Waybill): Int = withContext(Dispatchers.IO) {
        val current = _dataFlow.value
        val newId = current.currentWaybillNumber
        val finalWaybill = waybill.copy(id = newId)
        
        val updatedWaybills = listOf(finalWaybill) + current.waybills
        val nextNumber = newId + 1
        
        saveDataDirectly(current.copy(
            waybills = updatedWaybills,
            currentWaybillNumber = nextNumber,
            lastOdometer = waybill.odometerEnd
        ))
        newId
    }

    suspend fun deleteWaybill(id: Int) = withContext(Dispatchers.IO) {
        val current = _dataFlow.value
        val updatedWaybills = current.waybills.filter { it.id != id }
        saveDataDirectly(current.copy(waybills = updatedWaybills))
    }

    // General settings settings
    suspend fun updateSettings(
        currentWaybillNumber: Int,
        lastOdometer: Int,
        customTemplateContent: String?,
        defaultDepartureCity: String
    ) = withContext(Dispatchers.IO) {
        val current = _dataFlow.value
        saveDataDirectly(current.copy(
            currentWaybillNumber = currentWaybillNumber,
            lastOdometer = lastOdometer,
            customTemplateContent = customTemplateContent,
            defaultDepartureCity = defaultDepartureCity
        ))
    }

    suspend fun setCustomTemplateContent(content: String?) = withContext(Dispatchers.IO) {
        val current = _dataFlow.value
        saveDataDirectly(current.copy(customTemplateContent = content))
    }
}
