package com.example

import com.example.data.remote.SinCityScraperService
import com.example.util.MaidenheadGeo
import com.example.util.TimeUtils
import java.time.DayOfWeek
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VegasHamUnitTest {

  @Test
  fun maidenheadDm26kaResolvesToLasVegas() {
    val loc = MaidenheadGeo.toLatLon("DM26KA")
    assertTrue(loc.latitude in 36.0..36.1)
    assertTrue(loc.longitude in -115.2..-115.0)
  }

  @Test
  fun computeNextNetProducesCountdown() {
    val service = SinCityScraperService()
    val resources = service.defaultClubResources(null)
    val next =
      TimeUtils.computeNextNet(
        resources.nets,
        "America/Los_Angeles",
        Instant.parse("2026-12-01T21:58:00Z"),
      )
    assertNotNull(next)
    assertTrue(next!!.countdownLabel.startsWith("In "))
  }

  @Test
  fun verifiedScrgBaselineRepeatersArePopulated() {
    val service = SinCityScraperService()
    val repeaters = service.verifiedScrgBaselineRepeaters()
    assertTrue(repeaters.size >= 5)
    assertEquals(448.325, repeaters.first().outputFreqMhz, 0.0001)
  }
}
