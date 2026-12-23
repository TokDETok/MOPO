package com.sentatsentut.mopo.domain.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.sentatsentut.mopo.domain.model.JogjaArea
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class LocalCoordinate(
    val latitude: Double,
    val longitude: Double
)

object LocationHelper {
    private const val EARTH_RADIUS_KM = 6371.0

    // Center of Yogyakarta (near UGM / Tugu) used as offline fallback reference
    val DEFAULT_JOGJA_CENTER = LocalCoordinate(
        latitude = JogjaArea.UGM_POGUNG.centerLat,
        longitude = JogjaArea.UGM_POGUNG.centerLng
    )

    fun haversineKm(
        lat1: Double,
        lng1: Double,
        lat2: Double,
        lng2: Double
    ): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_KM * c
    }

    fun referenceCoordinateForArea(areaCode: String?): LocalCoordinate {
        val area = JogjaArea.fromCodeOrNull(areaCode)
        return if (area != null) {
            LocalCoordinate(area.centerLat, area.centerLng)
        } else {
            DEFAULT_JOGJA_CENTER
        }
    }

    /**
     * Reads last-known device location in RAM only when permission is granted and GPS/network provider is enabled.
     * Coordinates are NEVER persisted to Room, DataStore, or Logcat.
     */
    @Suppress("MissingPermission")
    fun getEphemeralDeviceCoordinateOrNull(context: Context): LocalCoordinate? {
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasCoarse) return null

        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null

        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var bestLocation: Location? = null
        for (provider in providers) {
            runCatching {
                if (manager.isProviderEnabled(provider)) {
                    val loc = manager.getLastKnownLocation(provider)
                    if (loc != null && (bestLocation == null || loc.time > bestLocation!!.time)) {
                        bestLocation = loc
                    }
                }
            }
        }
        val loc = bestLocation ?: return null
        // Guard: only use GPS coordinate for DIY sorting if reasonably inside DIY region
        if (loc.latitude in -8.35..-7.40 && loc.longitude in 109.90..110.95) {
            return LocalCoordinate(loc.latitude, loc.longitude)
        }
        return null
    }

    fun isInsideDiyBounds(latitude: Double, longitude: Double): Boolean {
        return latitude in -8.25..-7.50 && longitude in 110.00..110.85
    }
}
