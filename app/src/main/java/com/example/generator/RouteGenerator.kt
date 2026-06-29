package com.example.generator

import com.example.data.model.TripSegment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.random.Random

object RouteGenerator {

    // Cities in Odesa region categorized by distance/direction from Odesa
    private val nearOdesa = listOf("Чорноморськ", "Маяки", "Теплодар", "Біляївка", "Овідіополь", "Доброслав", "Южне", "Кароліно-Бугаз", "Авангард", "Дачне")
    private val midOdesa = listOf("Білгород-Дністровський", "Затока", "Березівка", "Роздільна", "Лиманське", "Кучурган", "Чорноморське")
    private val farOdesa = listOf("Подільськ", "Балта", "Ананьїв", "Арциз", "Сарата", "Татарбунари", "Болград", "Ізмаїл", "Кілія", "Вилкове", "Рені")

    suspend fun generateRoute(
        fuelLiters: Double,
        fuelConsumption: Double, // ignored as per "витрата норма — завжди 10 літрів" which defines distance = liters * 10
        startTime: String = "08:00",
        startCity: String = "Одеса"
    ): List<TripSegment> = withContext(Dispatchers.Default) {
        // Distance is strictly based on: consumption rate is 10 L per 100 km (so 10 km per 1 liter)
        // distance = fuelLiters * 10.0
        val targetDistance = Math.round(fuelLiters * 10.0 * 10.0) / 10.0 // rounded to 1 decimal place
        
        return@withContext generateOdesaRouteLocally(targetDistance, startTime, startCity)
    }

    private fun generateOdesaRouteLocally(
        targetDistance: Double,
        startTime: String,
        startCity: String
    ): List<TripSegment> {
        val departure = if (startCity.isBlank()) "Одеса" else startCity

        // Number of intermediate stops based on distance
        val numSegments = when {
            targetDistance <= 50.0 -> 2
            targetDistance <= 150.0 -> 3
            targetDistance <= 300.0 -> 4
            else -> 5
        }

        // Build route sequence starting and ending at departure city
        val routePoints = mutableListOf<String>()
        routePoints.add(departure)

        val pool = mutableListOf<String>()
        if (targetDistance <= 100.0) {
            pool.addAll(nearOdesa)
        } else if (targetDistance <= 250.0) {
            pool.addAll(nearOdesa)
            pool.addAll(midOdesa)
        } else {
            pool.addAll(midOdesa)
            pool.addAll(farOdesa)
        }
        // Filter out departure city
        pool.remove(departure)

        val random = Random(targetDistance.toLong() + startTime.hashCode())
        
        // Pick unique stops
        repeat(numSegments - 1) {
            if (pool.isNotEmpty()) {
                val idx = random.nextInt(pool.size)
                routePoints.add(pool.removeAt(idx))
            } else {
                routePoints.add(nearOdesa[random.nextInt(nearOdesa.size)])
            }
        }
        routePoints.add(departure) // Return to start

        // Split distance among segments
        val segmentsDistances = mutableListOf<Double>()
        var remainingDist = targetDistance
        
        for (i in 0 until numSegments) {
            if (i == numSegments - 1) {
                segmentsDistances.add(Math.round(remainingDist * 10.0) / 10.0)
            } else {
                // First segments get random proportional share, leaving at least 15% of distance for remaining
                val minShare = 0.15
                val maxShare = (remainingDist / targetDistance) - (minShare * (numSegments - 1 - i))
                val share = if (maxShare > minShare) {
                    minShare + random.nextDouble() * (maxShare - minShare)
                } else {
                    1.0 / (numSegments - i)
                }
                
                var dist = Math.round((targetDistance * share) * 10.0) / 10.0
                if (dist <= 2.0) {
                    dist = Math.round((remainingDist / (numSegments - i)) * 10.0) / 10.0
                }
                segmentsDistances.add(dist)
                remainingDist -= dist
            }
        }

        // Parse starting time
        var currentMinutes = try {
            val parts = startTime.split(":")
            parts[0].toInt() * 60 + parts[1].toInt()
        } catch (e: Exception) {
            8 * 60 // 08:00
        }

        val result = mutableListOf<TripSegment>()
        for (i in 0 until numSegments) {
            val from = routePoints[i]
            val to = routePoints[i + 1]
            val dist = segmentsDistances[i]

            // Calculate driving time based on distance (average speed 60-75 km/h)
            val avgSpeedKmH = 55.0 + random.nextDouble() * 15.0
            val driveMinutes = ((dist / avgSpeedKmH) * 60.0).toInt().coerceAtLeast(12)

            val startH = currentMinutes / 60
            val startM = currentMinutes % 60
            val formattedStart = String.format("%02d:%02d", startH % 24, startM)

            currentMinutes += driveMinutes
            val endH = currentMinutes / 60
            val endM = currentMinutes % 60
            val formattedEnd = String.format("%02d:%02d", endH % 24, endM)

            result.add(
                TripSegment(
                    id = i + 1,
                    from = from,
                    to = to,
                    distance = dist,
                    timeStart = formattedStart,
                    timeEnd = formattedEnd
                )
            )

            // 15-40 min break/business stop between segments
            currentMinutes += 15 + random.nextInt(26)
        }

        return result
    }
}
