package com.example.data.model

data class QrzLookupResult(
  val callsign: String,
  val fullName: String?,
  val cityState: String?,
  val country: String?,
  val gridSquare: String?,
  val licenseClass: String?,
  val email: String?,
  val imageUrl: String?,
  val profileUrl: String,
  val apiAuthorized: Boolean,
  val statusMessage: String,
  val lookedUpAtMillis: Long,
)

data class RecentCallsignItem(
  val callsign: String,
  val summary: String?,
  val gridSquare: String?,
  val searchedAtMillis: Long,
)

data class ClubNewsItem(
  val id: String,
  val title: String,
  val excerpt: String,
  val publishedDate: String,
  val url: String,
)

data class NetScheduleItem(
  val id: String,
  val name: String,
  val dayOfWeek: Int, // java.time.DayOfWeek value 1..7, or 0 for daily/monthly
  val recurrenceLabel: String,
  val startHourLocal: Int,
  val startMinuteLocal: Int,
  val frequencyOrVenue: String,
  val mode: String,
  val description: String,
  val sourceUrl: String,
)

data class NextNetCountdown(
  val net: NetScheduleItem,
  val nextStartLocalFormatted: String,
  val nextStartUtcFormatted: String,
  val countdownLabel: String,
)

data class ClubEventItem(
  val id: String,
  val title: String,
  val scheduleText: String,
  val locationOrPlatform: String,
  val description: String,
  val url: String,
)

data class ClubResourceSection(
  val news: List<ClubNewsItem>,
  val nets: List<NetScheduleItem>,
  val events: List<ClubEventItem>,
  val repeaterStatusSummary: String,
  val repeaterStatusUrl: String,
  val technicalGuides: List<TechnicalLinkItem>,
  val logbookInfo: String,
  val logbookUrl: String,
  val membershipInfo: String,
  val membershipUrl: String,
  val metadata: FeedMetadata,
)

data class TechnicalLinkItem(
  val title: String,
  val subtitle: String,
  val url: String,
)
