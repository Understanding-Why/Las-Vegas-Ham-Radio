package com.example.util

import com.example.data.model.DataFreshness
import com.example.data.model.NetScheduleItem
import com.example.data.model.NextNetCountdown
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

object TimeUtils {
  private val localClockFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")
  private val localDateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")
  private val utcClockFormatter = DateTimeFormatter.ofPattern("HH:mm:ss 'UTC'")
  private val shortTimeFormatter = DateTimeFormatter.ofPattern("MMM d, HH:mm")
  private val netTimeFormatter = DateTimeFormatter.ofPattern("EEE MMM d · HH:mm z")
  private val netUtcFormatter = DateTimeFormatter.ofPattern("HH:mm 'UTC'")

  fun safeZoneId(timezoneId: String): ZoneId =
    runCatching { ZoneId.of(timezoneId) }.getOrElse { ZoneId.of("America/Los_Angeles") }

  fun formatLocalTime(now: Instant, timezoneId: String): String =
    ZonedDateTime.ofInstant(now, safeZoneId(timezoneId)).format(localClockFormatter)

  fun formatLocalDate(now: Instant, timezoneId: String): String =
    ZonedDateTime.ofInstant(now, safeZoneId(timezoneId)).format(localDateFormatter)

  fun formatUtcTime(now: Instant): String =
    ZonedDateTime.ofInstant(now, ZoneOffset.UTC).format(utcClockFormatter)

  fun formatShortTimestamp(millis: Long?, timezoneId: String): String {
    if (millis == null) return "Never"
    val zdt = ZonedDateTime.ofInstant(Instant.ofEpochMilli(millis), safeZoneId(timezoneId))
    return zdt.format(shortTimeFormatter)
  }

  fun classifyCacheFreshness(fetchedAtMillis: Long?, staleAfterMinutes: Long): DataFreshness {
    if (fetchedAtMillis == null) return DataFreshness.UNAVAILABLE
    val ageMinutes = Duration.between(Instant.ofEpochMilli(fetchedAtMillis), Instant.now()).toMinutes()
    return if (ageMinutes > staleAfterMinutes) DataFreshness.STALE else DataFreshness.CACHED
  }

  fun computeNextNet(
    nets: List<NetScheduleItem>,
    timezoneId: String,
    now: Instant = Instant.now(),
  ): NextNetCountdown? {
    if (nets.isEmpty()) return null
    val zone = safeZoneId(timezoneId)
    val localNow = ZonedDateTime.ofInstant(now, zone)

    val candidates =
      nets.mapNotNull { net ->
        val dow =
          runCatching { DayOfWeek.of(net.dayOfWeek) }.getOrNull() ?: return@mapNotNull null
        var nextOccurrence =
          localNow
            .with(TemporalAdjusters.nextOrSame(dow))
            .withHour(net.startHourLocal)
            .withMinute(net.startMinuteLocal)
            .withSecond(0)
            .withNano(0)
        if (!nextOccurrence.isAfter(localNow)) {
          nextOccurrence = nextOccurrence.plusWeeks(1)
        }
        net to nextOccurrence
      }

    val (bestNet, bestTime) = candidates.minByOrNull { it.second } ?: return null
    val diff = Duration.between(localNow, bestTime)
    val days = diff.toDays()
    val hours = diff.toHours() % 24
    val mins = diff.toMinutes() % 60
    val countdown =
      buildString {
        if (days > 0) append("${days}d ")
        if (hours > 0 || days > 0) append("${hours}h ")
        append("${mins}m")
      }
    val utcTime = bestTime.withZoneSameInstant(ZoneOffset.UTC)
    return NextNetCountdown(
      net = bestNet,
      nextStartLocalFormatted = bestTime.format(netTimeFormatter),
      nextStartUtcFormatted = utcTime.format(netUtcFormatter),
      countdownLabel = "In $countdown",
    )
  }
}
