package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.JsonStorageManager
import com.example.data.model.TripSegment
import com.example.data.model.Vehicle
import com.example.data.model.Waybill
import com.example.data.repository.WaybillRepository
import com.example.generator.RouteGenerator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val storageManager = JsonStorageManager(application)
    private val repository = WaybillRepository(storageManager)

    val vehicles: StateFlow<List<Vehicle>> = repository.allVehicles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val waybills: StateFlow<List<Waybill>> = repository.allWaybills
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val appData = repository.appData

    val currentWaybillNumber: StateFlow<Int> = repository.appData
        .map { it.currentWaybillNumber }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1)

    val lastOdometer: StateFlow<Int> = repository.appData
        .map { it.lastOdometer }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 100000)

    val customTemplateContent: StateFlow<String?> = repository.appData
        .map { it.customTemplateContent }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val defaultDepartureCity: StateFlow<String> = repository.appData
        .map { it.defaultDepartureCity }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Одеса")

    private val _selectedVehicle = MutableStateFlow<Vehicle?>(null)
    val selectedVehicle = _selectedVehicle.asStateFlow()

    private val _selectedDate = MutableStateFlow(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()))
    val selectedDate = _selectedDate.asStateFlow()

    private val _fuelLiters = MutableStateFlow("")
    val fuelLiters = _fuelLiters.asStateFlow()

    private val _odometerStart = MutableStateFlow("")
    val odometerStart = _odometerStart.asStateFlow()

    private val _startTime = MutableStateFlow("08:00")
    val startTime = _startTime.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating = _isGenerating.asStateFlow()

    private val _generatedWaybill = MutableStateFlow<Waybill?>(null)
    val generatedWaybill = _generatedWaybill.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.allVehicles.collect { vehicleList ->
                if (_selectedVehicle.value == null && vehicleList.isNotEmpty()) {
                    val defaultVeh = vehicleList.find { it.isDefault } ?: vehicleList.first()
                    _selectedVehicle.value = defaultVeh
                }
            }
        }
        
        viewModelScope.launch {
            repository.appData.collect { data ->
                _odometerStart.value = data.lastOdometer.toString()
            }
        }
    }

    fun selectVehicle(vehicle: Vehicle) {
        _selectedVehicle.value = vehicle
    }

    fun setDate(date: String) {
        _selectedDate.value = date
    }

    fun setFuelLiters(liters: String) {
        _fuelLiters.value = liters
    }

    fun setOdometerStart(odo: String) {
        _odometerStart.value = odo
    }

    fun setStartTime(time: String) {
        _startTime.value = time
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun deleteVehicle(id: Int) {
        viewModelScope.launch {
            repository.deleteVehicle(id)
            if (_selectedVehicle.value?.id == id) {
                _selectedVehicle.value = null
            }
        }
    }

    fun addVehicle(name: String, plate: String, consumption: Double, fuelType: String, driver: String, makeDefault: Boolean) {
        viewModelScope.launch {
            val newVeh = Vehicle(
                name = name,
                plateNumber = plate,
                fuelConsumption = consumption,
                fuelType = fuelType,
                driverName = driver,
                isDefault = makeDefault
            )
            repository.insertVehicle(newVeh)
        }
    }

    fun updateVehicle(vehicle: Vehicle) {
        viewModelScope.launch {
            repository.updateVehicle(vehicle)
            if (_selectedVehicle.value?.id == vehicle.id) {
                _selectedVehicle.value = vehicle
            }
        }
    }

    fun updateGeneralSettings(nextNumber: Int, lastOdo: Int, startCity: String) {
        viewModelScope.launch {
            repository.updateSettings(
                currentWaybillNumber = nextNumber,
                lastOdometer = lastOdo,
                customTemplateContent = customTemplateContent.value,
                defaultDepartureCity = startCity
            )
        }
    }

    fun uploadCustomTemplate(content: String?) {
        viewModelScope.launch {
            repository.setCustomTemplateContent(content)
        }
    }

    fun generateWaybill() {
        val vehicle = _selectedVehicle.value
        if (vehicle == null) {
            _errorMessage.value = "Будь ласка, виберіть або додайте автомобіль"
            return
        }

        val liters = _fuelLiters.value.toDoubleOrNull()
        if (liters == null || liters <= 0) {
            _errorMessage.value = "Введіть коректний літраж палива (наприклад: 20)"
            return
        }

        val odoStart = _odometerStart.value.toIntOrNull()
        if (odoStart == null || odoStart < 0) {
            _errorMessage.value = "Введіть початковий спідометр (наприклад: 125400)"
            return
        }

        val startTimeVal = _startTime.value
        if (startTimeVal.isEmpty() || !startTimeVal.contains(":")) {
            _errorMessage.value = "Введіть час виїзду (наприклад: 08:30)"
            return
        }

        _isGenerating.value = true
        _errorMessage.value = null

        viewModelScope.launch {
            try {
                // Generate Odesa route locally
                val segments = RouteGenerator.generateRoute(
                    fuelLiters = liters,
                    fuelConsumption = 10.0, // forced to 10 as per requirements
                    startTime = startTimeVal,
                    startCity = defaultDepartureCity.value
                )

                if (segments.isEmpty()) {
                    _errorMessage.value = "Не вдалося згенерувати маршрут. Спробуйте ще раз."
                    _isGenerating.value = false
                    return@launch
                }

                val totalDistance = segments.sumOf { it.distance }
                val roundedDistance = Math.round(totalDistance * 10.0) / 10.0
                val odoEnd = odoStart + Math.round(roundedDistance).toInt()
                
                val summary = if (segments.size > 1) {
                    val list = mutableListOf<String>()
                    segments.forEach { seg ->
                        if (list.isEmpty()) {
                            list.add(seg.from)
                        }
                        if (list.last() != seg.from) {
                            list.add(seg.from)
                        }
                        if (list.last() != seg.to) {
                            list.add(seg.to)
                        }
                    }
                    list.joinToString(" ➔ ")
                } else if (segments.isNotEmpty()) {
                    "${segments.first().from} ➔ ${segments.first().to}"
                } else {
                    "Службова поїздка"
                }

                val nextId = currentWaybillNumber.value

                val waybill = Waybill(
                    id = nextId,
                    date = _selectedDate.value,
                    vehicleName = vehicle.name,
                    plateNumber = vehicle.plateNumber,
                    driverName = vehicle.driverName,
                    fuelType = vehicle.fuelType,
                    fuelConsumption = 10.0, // rate: 10 L / 100 km
                    fuelLitersEntered = liters,
                    calculatedDistance = roundedDistance,
                    odometerStart = odoStart,
                    odometerEnd = odoEnd,
                    routeSummary = summary,
                    routeJson = TripSegment.toJson(segments)
                )

                _generatedWaybill.value = waybill
            } catch (e: Exception) {
                _errorMessage.value = "Помилка генерації: ${e.message}"
            } finally {
                _isGenerating.value = false
            }
        }
    }

    fun saveWaybill(waybill: Waybill) {
        viewModelScope.launch {
            repository.insertWaybill(waybill)
            _generatedWaybill.value = null
            _fuelLiters.value = ""
            _odometerStart.value = waybill.odometerEnd.toString()
        }
    }

    fun discardGeneratedWaybill() {
        _generatedWaybill.value = null
    }

    fun deleteWaybill(id: Int) {
        viewModelScope.launch {
            repository.deleteWaybill(id)
        }
    }
}
