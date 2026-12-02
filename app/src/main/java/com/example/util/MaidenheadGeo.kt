package com.example.util

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class LatLon(val latitude: Double, val longitude: Double)

object MaidenheadGeo {
  // Converts 4- or 6-char Maidenhead locator (e.g. DM26KA) to center Lat/Lon.
  // Falls back to Las Vegas Valley coordinates if invalid.
  fun toLatLon(grid: String): LatLon {
    val clean = grid.trim().uppercase()
    if (clean.length < 4) return LatLon(36.1699, -115.1398)
    val f0 = clean[0]
    val f1 = clean[1]
    val f2 = clean[2]
    val f3 = clean[3]
    if (f0 !in 'A'..'R' || f1 !in 'A'..'R' || f2 !in '0'..'9' || f3 !in '0'..'9') {
      return LatLon(36.1699, -115.1398)
    }

    var lon = -180.0 + (f0 - 'A') * 20.0 + (f2 - '0') * 2.0
    var lat = -90.0 + (f1 - 'A') * 10.0 + (f3 - '0') * 1.0

    if (clean.length >= 6 && clean[4] in 'A'..'X' && clean[5] in 'A'..'X') {
      lon += (clean[4] - 'A') * (2.0 / 24.0) + (1.0 / 24.0)
      lat += (clean[5] - 'A') * (1.0 / 24.0) + (0.5 / 24.0)
    } else {
      lon += 1.0
      lat += 0.5
    }
    return LatLon(lat, lon)
  }

  fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a =
      sin(dLat / 2).pow(2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return r * c
  }
}
