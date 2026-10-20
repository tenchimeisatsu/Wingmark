package com.wingmark.app.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.LocationManager
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

@Singleton
class DefaultDeviceLocationReader
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : DeviceLocationReader {
        @SuppressLint("MissingPermission")
        override suspend fun readCurrentLocation(): GeoCoordinates? {
            if (isPlayServicesAvailable()) {
                readFromFused()?.let { return it }
            }
            return readFromLocationManager()
        }

        private fun isPlayServicesAvailable(): Boolean =
            GoogleApiAvailability.getInstance()
                .isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS

        @SuppressLint("MissingPermission")
        private suspend fun readFromFused(): GeoCoordinates? =
            suspendCancellableCoroutine { continuation ->
                val client = LocationServices.getFusedLocationProviderClient(context)
                val tokenSource = CancellationTokenSource()
                continuation.invokeOnCancellation { tokenSource.cancel() }
                client
                    .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, tokenSource.token)
                    .addOnSuccessListener { location ->
                        if (continuation.isActive) {
                            continuation.resume(
                                location?.let {
                                    GeoCoordinates(
                                        latitude = it.latitude,
                                        longitude = it.longitude,
                                    )
                                },
                            )
                        }
                    }.addOnFailureListener {
                        if (continuation.isActive) {
                            continuation.resume(null)
                        }
                    }
            }

        @SuppressLint("MissingPermission")
        private fun readFromLocationManager(): GeoCoordinates? {
            val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val providers =
                listOf(
                    LocationManager.GPS_PROVIDER,
                    LocationManager.NETWORK_PROVIDER,
                    LocationManager.PASSIVE_PROVIDER,
                )
            for (provider in providers) {
                if (!manager.isProviderEnabled(provider)) continue
                val location = manager.getLastKnownLocation(provider) ?: continue
                return GeoCoordinates(
                    latitude = location.latitude,
                    longitude = location.longitude,
                )
            }
            return null
        }
    }
