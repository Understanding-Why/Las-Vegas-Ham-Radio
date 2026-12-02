package com.example.data.model

data class SolarWeatherData(
  val solarFluxIndex: Double?,
  val kpIndex: Double?,
  val aIndexEstimate: Int?,
  val rScale: String?,
  val sScale: String?,
  val gScale: String?,
  val geomagneticSummary: String,
  val observedTimeUtc: String?,
  val metadata: FeedMetadata,
)

data class IonosondeStation(
  val code: String,
  val name: String,
  val latitude: Double,
  val longitude: Double,
  val distanceKm: Double,
  val mufdMhz: Double?,
  val foF2Mhz: Double?,
  val hmF2Km: Double?,
  val foEMhz: Double?,
  val confidence: Int?,
  val timeUtc: String?,
)

enum class BandQuality(val label: String) {
  GOOD("Good"),
  FAIR("Fair"),
  POOR("Poor"),
  CLOSED("Closed"),
}

data class BandCondition(
  val band: String,
  val freqRangeMhz: String,
  val dayQuality: BandQuality,
  val nightQuality: BandQuality,
  val notes: String,
)

data class PropagationSnapshot(
  val nearestStation: IonosondeStation?,
  val regionalStations: List<IonosondeStation>,
  val allStationCount: Int,
  val bandConditions: List<BandCondition>,
  val kc2gMetadata: FeedMetadata,
)
