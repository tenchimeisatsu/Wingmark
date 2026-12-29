package com.wingmark.app.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

@Singleton
class DefaultDeviceLocationReader
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : DeviceLocationReader {
        @SuppressLint("MissingPermission")
        override suspend fun readCurrentLocation(): GeoCoordinates? {
            if (!hasLocationPermission()) return null
            val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            readFreshLocation(manager)?.let { return it }
            return readLastKnownLocation(manager)
        }

        private fun hasLocationPermission(): Boolean {
            val fine =
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
            val coarse =
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
            return fine == PackageManager.PERMISSION_GRANTED ||
                coarse == PackageManager.PERMISSION_GRANTED
        }

        @SuppressLint("MissingPermission")
        private suspend fun readFreshLocation(manager: LocationManager): GeoCoordinates? {
            val provider = preferredProvider(manager) ?: return null
            return withTimeoutOrNull(LOCATION_TIMEOUT_MS) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    readCurrentLocationApi30(manager, provider)
                } else {
                    readSingleUpdate(manager, provider)
                }
            }
        }

        @SuppressLint("MissingPermission")
        private suspend fun readCurrentLocationApi30(
            manager: LocationManager,
            provider: String,
        ): GeoCoordinates? =
            suspendCancellableCoroutine { continuation ->
                manager.getCurrentLocation(
                    provider,
                    null,
                    context.mainExecutor,
                ) { location ->
                    if (continuation.isActive) {
                        continuation.resume(location?.toCoordinates())
                    }
                }
            }

        @SuppressLint("MissingPermission")
        @Suppress("DEPRECATION")
        private suspend fun readSingleUpdate(
            manager: LocationManager,
            provider: String,
        ): GeoCoordinates? =
            suspendCancellableCoroutine { continuation ->
                val listener =
                    object : LocationListener {
                        override fun onLocationChanged(location: Location) {
                            manager.removeUpdates(this)
                            if (continuation.isActive) {
                                continuation.resume(location.toCoordinates())
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onStatusChanged(
                            provider: String?,
                            status: Int,
                            extras: Bundle?,
                        ) = Unit

                        override fun onProviderEnabled(provider: String) = Unit

                        override fun onProviderDisabled(provider: String) = Unit
                    }
                continuation.invokeOnCancellation { manager.removeUpdates(listener) }
                manager.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper())
            }

        @SuppressLint("MissingPermission")
        private fun readLastKnownLocation(manager: LocationManager): GeoCoordinates? {
            for (provider in PROVIDERS) {
                val location =
                    runCatching {
                        if (!manager.isProviderEnabled(provider)) {
                            null
                        } else {
                            manager.getLastKnownLocation(provider)
                        }
                    }.getOrNull() ?: continue
                return location.toCoordinates()
            }
            return null
        }

        private fun preferredProvider(manager: LocationManager): String? =
            PROVIDERS.firstOrNull { provider ->
                runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false)
            }

        private fun Location.toCoordinates(): GeoCoordinates =
            GeoCoordinates(latitude = latitude, longitude = longitude)

        private companion object {
            const val LOCATION_TIMEOUT_MS = 8_000L
            val PROVIDERS =
                listOf(
                    LocationManager.GPS_PROVIDER,
                    LocationManager.NETWORK_PROVIDER,
                    LocationManager.PASSIVE_PROVIDER,
                )
        }
    }
