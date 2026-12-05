package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.roundToInt

data class ResolvedLocation(
    val latitude: Double,
    val longitude: Double,
    val locality: String
)

object LocationHelper {

    val MANUAL_LOCALITY_OPTIONS: List<String> = listOf(
        "Wellesley Ganj",
        "Teliyaganj",
        "Vindhyachal",
        "Civil Lines",
        "All Mirzapur"
    )

    private val localityCoordinates: Map<String, Pair<Double, Double>> = mapOf(
        "Wellesley Ganj" to (25.1460 to 82.5690),
        "Teliyaganj" to (25.1388 to 82.5594),
        "Vindhyachal" to (25.1628 to 82.5015),
        "Civil Lines" to (25.1332 to 82.5644),
        "All Mirzapur" to (25.1445 to 82.5653)
    )

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun coordinatesForLocality(locality: String?): Pair<Double, Double> {
        val normalized = normalizeLocality(locality)
        return localityCoordinates[normalized] ?: (25.1460 to 82.5690)
    }

    fun normalizeLocality(raw: String?): String {
        val text = raw.orEmpty().trim()
        if (text.isBlank()) return "Wellesley Ganj"
        return when {
            text.contains("wellesley", ignoreCase = true) ||
                text.contains("ghantaghar", ignoreCase = true) -> "Wellesley Ganj"
            text.contains("teliyaganj", ignoreCase = true) ||
                text.contains("station", ignoreCase = true) ||
                text.contains("katra", ignoreCase = true) -> "Teliyaganj"
            text.contains("vindhyachal", ignoreCase = true) -> "Vindhyachal"
            text.contains("civil", ignoreCase = true) -> "Civil Lines"
            text.contains("all mirzapur", ignoreCase = true) -> "All Mirzapur"
            else -> text.take(80)
        }
    }

    fun resolveCoordinates(
        latitude: Double?,
        longitude: Double?,
        fallbackAreaOrLandmark: String?
    ): Pair<Double, Double> {
        if (latitude != null && longitude != null &&
            latitude in -90.0..90.0 && longitude in -180.0..180.0 &&
            !(latitude == 0.0 && longitude == 0.0)
        ) {
            return latitude to longitude
        }
        return coordinatesForLocality(fallbackAreaOrLandmark)
    }

    fun calculateDistanceKm(
        lat1: Double?,
        lng1: Double?,
        lat2: Double?,
        lng2: Double?
    ): Double? {
        if (lat1 == null || lng1 == null || lat2 == null || lng2 == null) return null
        if (lat1 !in -90.0..90.0 || lat2 !in -90.0..90.0) return null
        if (lng1 !in -180.0..180.0 || lng2 !in -180.0..180.0) return null
        val results = FloatArray(1)
        Location.distanceBetween(lat1, lng1, lat2, lng2, results)
        return (results[0] / 1000.0).coerceAtLeast(0.1)
    }

    fun formatDistanceKm(distanceKm: Double): String {
        val safeKm = distanceKm.coerceAtLeast(0.1)
        return when {
            safeKm < 10.0 -> String.format(Locale.US, "%.1f km", safeKm)
            safeKm < 100.0 -> String.format(Locale.US, "%.0f km", safeKm)
            else -> "${safeKm.roundToInt()} km"
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(context: Context): ResolvedLocation? {
        if (!hasLocationPermission(context)) return null
        val client = LocationServices.getFusedLocationProviderClient(context.applicationContext)

        val location = withTimeoutOrNull(8_000L) {
            val tokenSource = CancellationTokenSource()
            try {
                client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, tokenSource.token)
                    .await()
            } catch (_: Exception) {
                null
            } ?: try {
                client.lastLocation.await()
            } catch (_: Exception) {
                null
            }
        } ?: return null

        val locality = reverseGeocodeLocality(
            context = context.applicationContext,
            latitude = location.latitude,
            longitude = location.longitude
        )
        return ResolvedLocation(
            latitude = location.latitude,
            longitude = location.longitude,
            locality = locality
        )
    }

    private suspend fun reverseGeocodeLocality(
        context: Context,
        latitude: Double,
        longitude: Double
    ): String = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) {
            return@withContext nearestKnownLocality(latitude, longitude)
        }
        val geocoder = Geocoder(context, Locale.getDefault())
        val address: Address? = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(4_000L) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(latitude, longitude, 1, object : Geocoder.GeocodeListener {
                            override fun onGeocode(addresses: MutableList<Address>) {
                                if (cont.isActive) cont.resume(addresses.firstOrNull())
                            }

                            override fun onError(errorMessage: String?) {
                                if (cont.isActive) cont.resume(null)
                            }
                        })
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
            }
        } catch (_: Exception) {
            null
        }

        val rawLabel = listOfNotNull(
            address?.subLocality,
            address?.thoroughfare,
            address?.locality,
            address?.subAdminArea
        ).firstOrNull { it.isNotBlank() && !it.equals("Unnamed Road", ignoreCase = true) }

        rawLabel?.trim()?.take(80) ?: nearestKnownLocality(latitude, longitude)
    }

    private fun nearestKnownLocality(latitude: Double, longitude: Double): String {
        var bestName = "Wellesley Ganj"
        var bestDist = Double.MAX_VALUE
        localityCoordinates.forEach { (name, coords) ->
            if (name == "All Mirzapur") return@forEach
            val dist = calculateDistanceKm(latitude, longitude, coords.first, coords.second) ?: Double.MAX_VALUE
            if (dist < bestDist) {
                bestDist = dist
                bestName = name
            }
        }
        return if (bestDist <= 30.0) bestName else "Wellesley Ganj"
    }
}
