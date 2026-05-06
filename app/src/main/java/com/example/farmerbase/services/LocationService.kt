package com.example.farmerbase.services

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.os.Looper
import com.google.android.gms.location.*
import java.util.concurrent.TimeUnit

/**
 * OPTIMIZED: Service to handle real-time GPS tracking for Transporters.
 * Focuses on battery efficiency and minimizing Firestore write costs.
 */
class LocationService(private val context: Context) {

    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    // Performance Constants
    private companion object {
        const val UPDATE_INTERVAL_SECS = 10L        // Slowed down to 10s for battery
        const val FASTEST_INTERVAL_SECS = 5L
        const val MIN_UPDATE_DISTANCE_METERS = 20f  // CRITICAL: Only update if moved 20m
        const val SIGNIFICANT_DISTANCE_THRESHOLD = 50f // For Firestore write optimization
    }

    private var lastReportedLocation: Location? = null
    private var locationCallback: LocationCallback? = null

    // Optimized Location Request
    private val locationRequest = LocationRequest.Builder(
        Priority.PRIORITY_BALANCED_POWER_ACCURACY, // Balanced is better for battery than HIGH_ACCURACY
        TimeUnit.SECONDS.toMillis(UPDATE_INTERVAL_SECS)
    ).apply {
        setMinUpdateIntervalMillis(TimeUnit.SECONDS.toMillis(FASTEST_INTERVAL_SECS))
        setMinUpdateDistanceMeters(MIN_UPDATE_DISTANCE_METERS) // Distance-based throttling
        setWaitForAccurateLocation(false)
    }.build()

    /**
     * Starts continuous location updates with tiered filtering.
     * @param onLocationUpdate Callback for significant movements only.
     */
    @SuppressLint("MissingPermission")
    fun startTracking(onLocationUpdate: (Double, Double) -> Unit) {
        stopTracking()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                val newLocation = locationResult.lastLocation ?: return
                
                // OPTIMIZATION: Check if movement is significant enough to warrant a DB write
                // This drastically reduces Firestore costs and battery drain from radio usage.
                if (shouldUpdateFirestore(newLocation)) {
                    lastReportedLocation = newLocation
                    onLocationUpdate(newLocation.latitude, newLocation.longitude)
                }
            }
        }

        fusedLocationClient.requestLocationUpdates(
            locationRequest,
            locationCallback!!,
            Looper.getMainLooper()
        )
    }

    /**
     * Logic to determine if a new location should be sent to the server.
     * Returns true if distance moved > threshold or if it's the first update.
     */
    private fun shouldUpdateFirestore(newLocation: Location): Boolean {
        if (lastReportedLocation == null) return true
        
        val distance = lastReportedLocation!!.distanceTo(newLocation)
        return distance >= SIGNIFICANT_DISTANCE_THRESHOLD
    }

    /**
     * Stops receiving location updates.
     */
    fun stopTracking() {
        locationCallback?.let {
            fusedLocationClient.removeLocationUpdates(it)
            locationCallback = null
            lastReportedLocation = null
        }
    }
}
