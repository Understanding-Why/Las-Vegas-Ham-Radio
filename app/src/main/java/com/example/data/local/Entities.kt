package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "repeaters")
data class RepeaterEntity(
  @PrimaryKey val id: String,
  val callsign: String,
  val siteName: String,
  val locationArea: String,
  val outputFreqMhz: Double,
  val inputFreqMhz: Double,
  val offsetMhz: String,
  val bandName: String,
  val ctcssTxHz: String?,
  val ctcssRxHz: String?,
  val p25Nac: String?,
  val modesCsv: String,
  val allstarNode: String?,
  val echolinkNode: String?,
  val accessRestrictions: String,
  val notes: String,
  val latitude: Double,
  val longitude: Double,
  val elevationFt: Int?,
  val isFavorite: Boolean,
  val sourceUrl: String,
  val updatedAtMillis: Long,
)

@Entity(tableName = "recent_callsigns")
data class RecentCallsignEntity(
  @PrimaryKey val callsign: String,
  val summary: String?,
  val gridSquare: String?,
  val searchedAtMillis: Long,
)

@Entity(tableName = "cached_feeds")
data class CachedFeedEntity(
  @PrimaryKey val feedKey: String,
  val payloadJson: String,
  val sourceUrl: String,
  val fetchedAtMillis: Long,
)
