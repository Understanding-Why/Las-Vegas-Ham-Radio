package com.example.data.model

enum class RepeaterBand(val label: String) {
  ALL("All Bands"),
  VHF_2M("2m (144 MHz)"),
  UHF_70CM("70cm (440 MHz)"),
  UHF_33CM("33cm (900 MHz)"),
}

enum class OperatingMode(val label: String) {
  ALL("All Modes"),
  ANALOG_FM("Analog FM"),
  P25("P25"),
  ALLSTAR("AllStarLink"),
  ECHOLINK("EchoLink"),
  DMR("DMR / TGIF"),
}

data class RepeaterSite(
  val id: String,
  val callsign: String,
  val siteName: String,
  val locationArea: String,
  val outputFreqMhz: Double,
  val inputFreqMhz: Double,
  val offsetMhz: String,
  val band: RepeaterBand,
  val ctcssTxHz: String?,
  val ctcssRxHz: String?,
  val p25Nac: String?,
  val modes: List<OperatingMode>,
  val allstarNode: String?,
  val echolinkNode: String?,
  val accessRestrictions: String,
  val notes: String,
  val latitude: Double,
  val longitude: Double,
  val elevationFt: Int?,
  val isFavorite: Boolean = false,
  val sourceUrl: String = "https://lasvegashamradio.com/",
)
