package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@Entity(tableName = "waybills")
data class Waybill(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val date: String,
    val vehicleName: String,
    val plateNumber: String,
    val driverName: String,
    val fuelType: String,
    val fuelConsumption: Double, // L/100km
    val fuelLitersEntered: Double, // Liters input by user
    val calculatedDistance: Double, // km computed
    val odometerStart: Int,
    val odometerEnd: Int,
    val routeSummary: String,
    val routeJson: String, // List<TripSegment> serialized as JSON
    val createdTimestamp: Long = System.currentTimeMillis()
) {
    fun getSegments(): List<TripSegment> {
        return try {
            val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
            val type = Types.newParameterizedType(List::class.java, TripSegment::class.java)
            val adapter = moshi.adapter<List<TripSegment>>(type)
            adapter.fromJson(routeJson) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
}

data class TripSegment(
    val id: Int,
    val from: String,
    val to: String,
    val distance: Double,
    val timeStart: String,
    val timeEnd: String
) {
    companion object {
        fun toJson(segments: List<TripSegment>): String {
            return try {
                val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
                val type = Types.newParameterizedType(List::class.java, TripSegment::class.java)
                val adapter = moshi.adapter<List<TripSegment>>(type)
                adapter.toJson(segments)
            } catch (e: Exception) {
                "[]"
            }
        }
    }
}
