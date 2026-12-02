package com.example.data.model

enum class DataFreshness {
  LIVE,
  CACHED,
  STALE,
  UNAVAILABLE,
}

data class FeedMetadata(
  val freshness: DataFreshness,
  val sourceName: String,
  val sourceUrl: String,
  val updatedAtMillis: Long?,
  val detailMessage: String? = null,
)

enum class ThemeMode(val label: String) {
  SYSTEM("System"),
  LIGHT("Light"),
  DARK("Dark"),
}

enum class DashboardSection(val key: String, val title: String) {
  CLOCK_STATION("clock_station", "Station & Clocks"),
  QRZ_LOOKUP("qrz_lookup", "QRZ Callsign Lookup"),
  W7RPT_NODES("w7rpt_nodes", "W7RPT & AllStarLink (42230 / 47366)"),
  NEXT_NET("next_net", "Next Scheduled Net"),
  HF_BANDS("hf_bands", "Regional HF Band Conditions"),
  SOLAR_GEO("solar_geo", "Solar Flux & Geomagnetic"),
}

data class OperatorSettings(
  val callsign: String = "KC8UOK",
  val gridSquare: String = "DM26KA",
  val timezoneId: String = "America/Los_Angeles",
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val visibleSections: List<DashboardSection> = DashboardSection.entries,
)
