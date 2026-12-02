package com.example.data.remote

import com.example.data.model.BandCondition
import com.example.data.model.BandQuality
import com.example.data.model.DataFreshness
import com.example.data.model.FeedMetadata
import com.example.data.model.IonosondeStation
import com.example.data.model.PropagationSnapshot
import com.example.data.model.SolarWeatherData
import com.example.util.MaidenheadGeo
import java.time.ZoneOffset
import java.time.ZonedDateTime
import org.json.JSONArray
import org.json.JSONObject

class PropagationService {

  companion object {
    const val NOAA_FLUX_URL = "https://services.swpc.noaa.gov/products/10cm-flux-30-day.json"
    const val NOAA_KP_URL = "https://services.swpc.noaa.gov/products/noaa-planetary-k-index.json"
    const val NOAA_SCALES_URL = "https://services.swpc.noaa.gov/products/noaa-scales.json"
    const val KC2G_STATIONS_URL = "https://prop.kc2g.com/api/stations.json"
    const val KC2G_HOME_URL = "https://prop.kc2g.com/"
  }

  suspend fun fetchSolarWeather(): Result<SolarWeatherData> {
    val now = System.currentTimeMillis()
    val fluxRes = NetworkClient.getText(NOAA_FLUX_URL)
    val kpRes = NetworkClient.getText(NOAA_KP_URL)
    val scalesRes = NetworkClient.getText(NOAA_SCALES_URL)

    if (fluxRes.isFailure && kpRes.isFailure && scalesRes.isFailure) {
      return Result.failure(
        fluxRes.exceptionOrNull() ?: kpRes.exceptionOrNull() ?: IllegalStateException("NOAA unavailable")
      )
    }

    var sfi: Double? = null
    var fluxTime: String? = null
    fluxRes.getOrNull()?.let { raw ->
      runCatching {
        val arr = JSONArray(raw)
        if (arr.length() > 1) {
          val last = arr.optJSONArray(arr.length() - 1)
          if (last != null && last.length() >= 2) {
            fluxTime = last.optString(0)
            sfi = last.optString(1).toDoubleOrNull()
          }
        }
      }
    }

    var kp: Double? = null
    var aEst: Int? = null
    var kpTime: String? = null
    kpRes.getOrNull()?.let { raw ->
      runCatching {
        val arr = JSONArray(raw)
        if (arr.length() > 1) {
          val last = arr.optJSONArray(arr.length() - 1)
          if (last != null && last.length() >= 2) {
            kpTime = last.optString(0)
            kp = last.optString(1).toDoubleOrNull()
            if (last.length() >= 3) {
              aEst = last.optString(2).toDoubleOrNull()?.toInt()
            }
          }
        }
      }
    }

    var rScale: String? = null
    var sScale: String? = null
    var gScale: String? = null
    scalesRes.getOrNull()?.let { raw ->
      runCatching {
        val obj = JSONObject(raw)
        val current = obj.optJSONObject("0")
        if (current != null) {
          rScale = current.optJSONObject("R")?.let { "R${it.optString("Scale", "0")} ${it.optString("Text", "")}".trim() }
          sScale = current.optJSONObject("S")?.let { "S${it.optString("Scale", "0")} ${it.optString("Text", "")}".trim() }
          gScale = current.optJSONObject("G")?.let { "G${it.optString("Scale", "0")} ${it.optString("Text", "")}".trim() }
        }
      }
    }

    val geoSummary =
      when {
        kp == null -> "Kp unavailable"
        kp!! < 3.0 -> "Quiet geomagnetic field (Kp ${"%.1f".format(kp)})"
        kp!! < 4.0 -> "Unsettled geomagnetic conditions (Kp ${"%.1f".format(kp)})"
        kp!! < 5.0 -> "Active geomagnetic conditions (Kp ${"%.1f".format(kp)})"
        else -> "Geomagnetic storm conditions (Kp ${"%.1f".format(kp)})"
      }

    return Result.success(
      SolarWeatherData(
        solarFluxIndex = sfi,
        kpIndex = kp,
        aIndexEstimate = aEst,
        rScale = rScale,
        sScale = sScale,
        gScale = gScale,
        geomagneticSummary = geoSummary,
        observedTimeUtc = kpTime ?: fluxTime,
        metadata =
          FeedMetadata(
            freshness = DataFreshness.LIVE,
            sourceName = "NOAA SWPC",
            sourceUrl = "https://www.swpc.noaa.gov/",
            updatedAtMillis = now,
          ),
      )
    )
  }

  suspend fun fetchKc2gPropagation(
    gridSquare: String,
    solarWeather: SolarWeatherData?,
  ): Result<PropagationSnapshot> {
    val now = System.currentTimeMillis()
    val rawResult = NetworkClient.getText(KC2G_STATIONS_URL)
    return rawResult.mapCatching { raw ->
      parseKc2gStations(raw, gridSquare, solarWeather, now, DataFreshness.LIVE)
    }
  }

  fun parseKc2gStations(
    rawJson: String,
    gridSquare: String,
    solarWeather: SolarWeatherData?,
    fetchedAtMillis: Long,
    freshness: DataFreshness,
  ): PropagationSnapshot {
    val userLoc = MaidenheadGeo.toLatLon(gridSquare)
    val arr = JSONArray(rawJson)
    val parsed = mutableListOf<IonosondeStation>()

    for (i in 0 until arr.length()) {
      val obj = arr.optJSONObject(i) ?: continue
      val stationObj = obj.optJSONObject("station")
      val code = stationObj?.optString("code")?.ifBlank { null } ?: obj.optString("code", "UNK")
      val name = stationObj?.optString("name")?.ifBlank { null } ?: obj.optString("name", code)
      val lat = stationObj?.optDouble("latitude", Double.NaN) ?: obj.optDouble("latitude", Double.NaN)
      var lon = stationObj?.optDouble("longitude", Double.NaN) ?: obj.optDouble("longitude", Double.NaN)
      if (lat.isNaN() || lon.isNaN()) continue
      if (lon > 180.0) lon -= 360.0

      val mufd = obj.optDouble("mufd", Double.NaN).takeUnless { it.isNaN() }
      val fof2 = obj.optDouble("fof2", Double.NaN).takeUnless { it.isNaN() }
      val hmf2 = obj.optDouble("hmf2", Double.NaN).takeUnless { it.isNaN() }
      val foe = obj.optDouble("foe", Double.NaN).takeUnless { it.isNaN() }
      val cs =
        when {
          obj.has("cs") && !obj.isNull("cs") -> obj.optInt("cs")
          obj.has("confidence") && !obj.isNull("confidence") -> obj.optInt("confidence")
          else -> null
        }
      val time = obj.optString("time", "").ifBlank { null }
      val distKm = MaidenheadGeo.haversineKm(userLoc.latitude, userLoc.longitude, lat, lon)

      parsed +=
        IonosondeStation(
          code = code,
          name = name,
          latitude = lat,
          longitude = lon,
          distanceKm = distKm,
          mufdMhz = mufd,
          foF2Mhz = fof2,
          hmF2Km = hmf2,
          foEMhz = foe,
          confidence = cs,
          timeUtc = time,
        )
    }

    val validReadings =
      parsed
        .filter { it.mufdMhz != null || it.foF2Mhz != null }
        .sortedBy { it.distanceKm }

    val nearest = validReadings.firstOrNull()
    val regional = validReadings.take(6)
    val bandConditions = deriveBandConditions(nearest, solarWeather)

    return PropagationSnapshot(
      nearestStation = nearest,
      regionalStations = regional,
      allStationCount = parsed.size,
      bandConditions = bandConditions,
      kc2gMetadata =
        FeedMetadata(
          freshness = freshness,
          sourceName = "KC2G / GIRO Ionosonde Network",
          sourceUrl = KC2G_HOME_URL,
          updatedAtMillis = fetchedAtMillis,
        ),
    )
  }

  // Deterministic band guidance derived strictly from measured MUF/foF2/Kp/SFI (no random data).
  fun deriveBandConditions(
    nearest: IonosondeStation?,
    solar: SolarWeatherData?,
  ): List<BandCondition> {
    val muf = nearest?.mufdMhz
    val fof2 = nearest?.foF2Mhz
    val kp = solar?.kpIndex ?: 2.0
    val sfi = solar?.solarFluxIndex ?: 130.0
    val stormPenalty = kp >= 5.0
    val unsettledPenalty = kp >= 4.0

    fun evaluateBand(centerMhz: Double, lowBand: Boolean): Pair<BandQuality, BandQuality> {
      if (muf == null) {
        return BandQuality.FAIR to BandQuality.FAIR
      }
      val dayQ =
        when {
          lowBand && fof2 != null -> {
            // 80m/40m have D-layer absorption during local day, better at night
            if (stormPenalty) BandQuality.POOR else BandQuality.FAIR
          }
          centerMhz <= muf * 0.85 -> {
            when {
              stormPenalty -> BandQuality.POOR
              unsettledPenalty -> BandQuality.FAIR
              else -> BandQuality.GOOD
            }
          }
          centerMhz <= muf * 1.05 -> BandQuality.FAIR
          centerMhz <= muf * 1.25 && sfi >= 150 -> BandQuality.POOR
          else -> BandQuality.CLOSED
        }

      val nightMuf = muf * 0.58
      val nightQ =
        when {
          lowBand -> if (stormPenalty) BandQuality.FAIR else BandQuality.GOOD
          centerMhz <= nightMuf * 0.9 -> if (stormPenalty) BandQuality.POOR else BandQuality.GOOD
          centerMhz <= nightMuf * 1.1 -> BandQuality.FAIR
          else -> BandQuality.CLOSED
        }
      return dayQ to nightQ
    }

    val utcHour = ZonedDateTime.now(ZoneOffset.UTC).hour
    // Las Vegas local daylight approx 14:00 - 01:00 UTC
    val isDaylightVegas = utcHour in 14..23 || utcHour == 0

    return listOf(
      Triple("80m", "3.5–4.0 MHz", true),
      Triple("40m", "7.0–7.3 MHz", true),
      Triple("30m", "10.1 MHz", false),
      Triple("20m", "14.0–14.35 MHz", false),
      Triple("17m", "18.1 MHz", false),
      Triple("15m", "21.0–21.45 MHz", false),
      Triple("12m", "24.9 MHz", false),
      Triple("10m", "28.0–29.7 MHz", false),
    ).map { (band, freq, isLow) ->
      val center =
        when (band) {
          "80m" -> 3.8
          "40m" -> 7.2
          "30m" -> 10.1
          "20m" -> 14.2
          "17m" -> 18.1
          "15m" -> 21.2
          "12m" -> 24.9
          else -> 28.4
        }
      val (dayQ, nightQ) = evaluateBand(center, isLow)
      val activeLabel = if (isDaylightVegas) "Day now: ${dayQ.label}" else "Night now: ${nightQ.label}"
      val note =
        when {
          muf == null -> "Awaiting live ionosonde MUF"
          isLow && fof2 != null && fof2 >= center -> "$activeLabel · NVIS viable (foF2 ${"%.1f".format(fof2)} MHz)"
          center <= muf -> "$activeLabel · Within 3000km MUF (${"%.1f".format(muf)} MHz)"
          else -> "$activeLabel · Above regional MUF (${"%.1f".format(muf)} MHz)"
        }
      BandCondition(
        band = band,
        freqRangeMhz = freq,
        dayQuality = dayQ,
        nightQuality = nightQ,
        notes = note,
      )
    }
  }
}
