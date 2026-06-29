package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vehicles")
data class Vehicle(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val plateNumber: String,
    val fuelConsumption: Double, // liters per 100 km
    val fuelType: String, // e.g. Бензин А-95, Дизель, Газ
    val driverName: String,
    val isDefault: Boolean = false
)
