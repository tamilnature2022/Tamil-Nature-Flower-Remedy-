package com.tamilnature.ephemeratest

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper

/**
 * Gets the device's CURRENT location for Gocharam.
 *
 * No third-party location dependency is required.
 * If permission is missing, this class requests it and the Activity must call
 * getCurrentLocation() again from onRequestPermissionsResult().
 */
class GocharamLocationManager(
    private val activity: Activity
) {

    data class CurrentCoordinates(
        val latitude: Double,
        val longitude: Double,
        val accuracyMeters: Float,
        val provider: String
    )

    sealed class LocationResult {
        data class Success(val coordinates: CurrentCoordinates) : LocationResult()
        data class Failure(val message: String) : LocationResult()
        object PermissionRequested : LocationResult()
    }

    companion object {
        const val LOCATION_PERMISSION_REQUEST_CODE = 7301
    }

    private val locationManager =
        activity.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private var activeListener: LocationListener? = null

    fun hasLocationPermission(): Boolean {
        val fine = activity.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarse = activity.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun requestLocationPermission(): LocationResult {
        if (hasLocationPermission()) {
            return LocationResult.Failure("Location permission already granted. Call getCurrentLocation().")
        }

        activity.requestPermissions(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ),
            LOCATION_PERMISSION_REQUEST_CODE
        )
        return LocationResult.PermissionRequested
    }

    fun getCurrentLocation(
        callback: (LocationResult) -> Unit
    ) {
        if (!hasLocationPermission()) {
            callback(requestLocationPermission())
            return
        }

        val providers = try {
            locationManager.getProviders(true)
        } catch (_: SecurityException) {
            emptyList()
        }

        val usableProviders = providers.filter {
            it == LocationManager.GPS_PROVIDER ||
                it == LocationManager.NETWORK_PROVIDER
        }

        if (usableProviders.isEmpty()) {
            callback(LocationResult.Failure("GPS / Network location is disabled. Enable Location in device settings."))
            return
        }

        // Return a recent cached fix immediately when it is sufficiently fresh.
        val cached = try {
            usableProviders.mapNotNull { provider ->
                locationManager.getLastKnownLocation(provider)
            }.filter { System.currentTimeMillis() - it.time <= 2 * 60 * 1000L }
                .maxByOrNull { it.time }
        } catch (_: SecurityException) {
            null
        }

        if (cached != null) {
            callback(LocationResult.Success(cached.toCoordinates()))
            return
        }

        stopUpdates()
        var delivered = false

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                if (delivered) return
                delivered = true
                stopUpdates()
                callback(LocationResult.Success(location.toCoordinates()))
            }

            @Deprecated("Deprecated by Android")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

            override fun onProviderEnabled(provider: String) = Unit

            override fun onProviderDisabled(provider: String) = Unit
        }

        activeListener = listener

        try {
            for (provider in usableProviders) {
                locationManager.requestLocationUpdates(
                    provider,
                    0L,
                    0f,
                    listener,
                    Looper.getMainLooper()
                )
            }
        } catch (_: SecurityException) {
            stopUpdates()
            callback(LocationResult.Failure("Location permission was denied."))
        } catch (error: IllegalArgumentException) {
            stopUpdates()
            callback(LocationResult.Failure(error.message ?: "Unable to start location updates."))
        }
    }

    fun stopUpdates() {
        activeListener?.let { listener ->
            try {
                locationManager.removeUpdates(listener)
            } catch (_: SecurityException) {
                // Permission may have been revoked while updates were active.
            }
        }
        activeListener = null
    }

    private fun Location.toCoordinates() = CurrentCoordinates(
        latitude = latitude,
        longitude = longitude,
        accuracyMeters = accuracy,
        provider = provider ?: "unknown"
    )
}
