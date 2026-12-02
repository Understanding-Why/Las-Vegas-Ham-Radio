package com.example.data.remote

import com.example.data.model.ClubEventItem
import com.example.data.model.ClubNewsItem
import com.example.data.model.ClubResourceSection
import com.example.data.model.DataFreshness
import com.example.data.model.FeedMetadata
import com.example.data.model.NetScheduleItem
import com.example.data.model.OperatingMode
import com.example.data.model.RepeaterBand
import com.example.data.model.RepeaterSite
import com.example.data.model.TechnicalLinkItem
import java.time.DayOfWeek
import org.json.JSONArray
import org.jsoup.Jsoup

class SinCityScraperService {

  companion object {
    const val BASE_URL = "https://lasvegashamradio.com"
    const val WP_POSTS_URL = "$BASE_URL/wp-json/wp/v2/posts?per_page=15"
    const val WP_PAGES_URL = "$BASE_URL/wp-json/wp/v2/pages?per_page=50"
    const val REPEATERS_PAGE_URL = "$BASE_URL/repeaters/"
    const val MAP_PAGE_URL = "$BASE_URL/repeater-map/"
  }

  // Verified documented Sin City Repeater Group repeaters from lasvegashamradio.com.
  // Used only as verified offline/seed baseline and enriched from live WP pages/HTML when reachable.
  fun verifiedScrgBaselineRepeaters(): List<RepeaterSite> =
    listOf(
      RepeaterSite(
        id = "scrg-angel-peak-448325",
        callsign = "N4NJJ / W7RPT",
        siteName = "Angel Peak (Mt. Charleston)",
        locationArea = "Mt. Charleston / NW Valley",
        outputFreqMhz = 448.325,
        inputFreqMhz = 443.325,
        offsetMhz = "-5.000",
        band = RepeaterBand.UHF_70CM,
        ctcssTxHz = "107.2 Hz",
        ctcssRxHz = "107.2 Hz",
        p25Nac = "702",
        modes = listOf(OperatingMode.ANALOG_FM, OperatingMode.P25, OperatingMode.ALLSTAR),
        allstarNode = "42630",
        echolinkNode = null,
        accessRestrictions = "Controlled-access SCRG network; visitors welcome to monitor & check in.",
        notes = "High-elevation wide-area primary coverage across Las Vegas Valley & Mojave.",
        latitude = 36.3189,
        longitude = -115.5744,
        elevationFt = 8850,
        sourceUrl = REPEATERS_PAGE_URL,
      ),
      RepeaterSite(
        id = "scrg-low-potosi-449700",
        callsign = "N4NJJ / W7RPT",
        siteName = "Low Potosi Mountain",
        locationArea = "SW Valley / I-15 Corridor",
        outputFreqMhz = 449.700,
        inputFreqMhz = 444.700,
        offsetMhz = "-5.000",
        band = RepeaterBand.UHF_70CM,
        ctcssTxHz = "107.2 Hz",
        ctcssRxHz = "107.2 Hz",
        p25Nac = "702",
        modes = listOf(OperatingMode.ANALOG_FM, OperatingMode.P25, OperatingMode.ALLSTAR),
        allstarNode = "42631",
        echolinkNode = null,
        accessRestrictions = "Controlled-access SCRG network; review visitor guidelines before TX.",
        notes = "Covers Southwest Las Vegas, Jean, Primm, and I-15 toward Baker.",
        latitude = 35.9667,
        longitude = -115.5019,
        elevationFt = 6400,
        sourceUrl = REPEATERS_PAGE_URL,
      ),
      RepeaterSite(
        id = "scrg-centennial-445375",
        callsign = "N4NJJ / W7RPT",
        siteName = "Centennial Hills",
        locationArea = "NW Las Vegas / Skye Canyon",
        outputFreqMhz = 445.375,
        inputFreqMhz = 440.375,
        offsetMhz = "-5.000",
        band = RepeaterBand.UHF_70CM,
        ctcssTxHz = "107.2 Hz",
        ctcssRxHz = "107.2 Hz",
        p25Nac = null,
        modes = listOf(OperatingMode.ANALOG_FM, OperatingMode.ALLSTAR),
        allstarNode = "42632",
        echolinkNode = null,
        accessRestrictions = "Controlled-access SCRG network; visitor check-ins welcome.",
        notes = "Serves Providence, Skye Canyon, Lone Mountain, Summerlin North & Henderson.",
        latitude = 36.2869,
        longitude = -115.2914,
        elevationFt = 3250,
        sourceUrl = REPEATERS_PAGE_URL,
      ),
      RepeaterSite(
        id = "scrg-henderson-448875",
        callsign = "K7RSW / W7RPT",
        siteName = "Downtown Henderson UHF",
        locationArea = "Downtown Henderson",
        outputFreqMhz = 448.875,
        inputFreqMhz = 443.875,
        offsetMhz = "-5.000",
        band = RepeaterBand.UHF_70CM,
        ctcssTxHz = "114.8 Hz",
        ctcssRxHz = "114.8 Hz",
        p25Nac = "293",
        modes =
          listOf(
            OperatingMode.ANALOG_FM,
            OperatingMode.P25,
            OperatingMode.ALLSTAR,
            OperatingMode.ECHOLINK,
          ),
        allstarNode = "29342",
        echolinkNode = "7745",
        accessRestrictions = "Open / Guest friendly on W7RPT network.",
        notes = "Downtown Henderson hub with Analog FM, P25 mixed-mode, AllStar 29342 & EchoLink 7745.",
        latitude = 36.0395,
        longitude = -114.9817,
        elevationFt = 1870,
        sourceUrl = REPEATERS_PAGE_URL,
      ),
      RepeaterSite(
        id = "scrg-henderson-145390",
        callsign = "W7IVK / W7RPT",
        siteName = "Downtown Henderson 2m",
        locationArea = "Downtown Henderson",
        outputFreqMhz = 145.390,
        inputFreqMhz = 144.790,
        offsetMhz = "-0.600",
        band = RepeaterBand.VHF_2M,
        ctcssTxHz = "100.0 Hz",
        ctcssRxHz = "100.0 Hz",
        p25Nac = null,
        modes = listOf(OperatingMode.ANALOG_FM),
        allstarNode = null,
        echolinkNode = null,
        accessRestrictions = "Open / Visitor friendly 2m entry repeater.",
        notes = "Primary 2-meter entry point near Water Street in Downtown Henderson.",
        latitude = 36.0361,
        longitude = -114.9844,
        elevationFt = 1860,
        sourceUrl = REPEATERS_PAGE_URL,
      ),
      RepeaterSite(
        id = "scrg-bluediamond-447975",
        callsign = "W7RPT",
        siteName = "Blue Diamond Remote Link",
        locationArea = "Blue Diamond / Red Rock",
        outputFreqMhz = 447.975,
        inputFreqMhz = 442.975,
        offsetMhz = "-5.000",
        band = RepeaterBand.UHF_70CM,
        ctcssTxHz = "107.2 Hz",
        ctcssRxHz = null,
        p25Nac = null,
        modes = listOf(OperatingMode.ANALOG_FM, OperatingMode.ALLSTAR),
        allstarNode = "42230",
        echolinkNode = null,
        accessRestrictions = "Private / Controlled-access remote base infrastructure.",
        notes = "Blue Diamond site documented in SCRG network architecture.",
        latitude = 36.0469,
        longitude = -115.4050,
        elevationFt = 3600,
        sourceUrl = REPEATERS_PAGE_URL,
      ),
    )

  suspend fun fetchLiveRepeaters(): Result<List<RepeaterSite>> {
    val baseline = verifiedScrgBaselineRepeaters().associateBy { "%.4f".format(it.outputFreqMhz) }.toMutableMap()
    val htmlRes = NetworkClient.getText(REPEATERS_PAGE_URL, "text/html,*/*")
    val wpPagesRes = NetworkClient.getText(WP_PAGES_URL, "application/json")

    if (htmlRes.isFailure && wpPagesRes.isFailure) {
      return Result.failure(
        htmlRes.exceptionOrNull() ?: wpPagesRes.exceptionOrNull() ?: IllegalStateException("SCRG unreachable")
      )
    }

    val extracted = mutableListOf<RepeaterSite>()
    htmlRes.getOrNull()?.let { html -> extracted += parseRepeatersFromHtml(html) }
    wpPagesRes.getOrNull()?.let { json ->
      runCatching {
        val arr = JSONArray(json)
        for (i in 0 until arr.length()) {
          val page = arr.optJSONObject(i) ?: continue
          val slug = page.optString("slug", "").lowercase()
          if (slug.contains("repeater") || slug.contains("freq")) {
            val content = page.optJSONObject("content")?.optString("rendered", "") ?: ""
            extracted += parseRepeatersFromHtml(content)
          }
        }
      }
    }

    extracted.forEach { parsed ->
      val key = "%.4f".format(parsed.outputFreqMhz)
      val existing = baseline[key]
      if (existing != null) {
        baseline[key] =
          existing.copy(
            ctcssTxHz = parsed.ctcssTxHz ?: existing.ctcssTxHz,
            p25Nac = parsed.p25Nac ?: existing.p25Nac,
            allstarNode = parsed.allstarNode ?: existing.allstarNode,
            notes = parsed.notes.ifBlank { existing.notes },
          )
      } else {
        baseline[key] = parsed
      }
    }

    return Result.success(baseline.values.sortedBy { it.outputFreqMhz })
  }

  private fun parseRepeatersFromHtml(html: String): List<RepeaterSite> {
    val doc = Jsoup.parse(html)
    val results = mutableListOf<RepeaterSite>()
    val freqRegex = Regex("""\b(14[4-8]\.\d{2,4}|44[0-9]\.\d{2,4}|92[0-9]\.\d{2,4})\b""")
    val toneRegex = Regex("""\b(\d{2,3}\.\d)\s*(Hz|PL|CTCSS)?\b""", RegexOption.IGNORE_CASE)
    val nacRegex = Regex("""NAC\s*:?\s*([0-9A-Fa-f]{3})""", RegexOption.IGNORE_CASE)
    val nodeRegex = Regex("""AllStar\s*(?:Node)?\s*:?\s*(\d{4,6})""", RegexOption.IGNORE_CASE)

    val rows = doc.select("tr, li, p")
    rows.forEachIndexed { idx, elem ->
      val text = elem.text().trim()
      val freqMatch = freqRegex.find(text) ?: return@forEachIndexed
      val freq = freqMatch.groupValues[1].toDoubleOrNull() ?: return@forEachIndexed
      val band =
        when {
          freq < 200.0 -> RepeaterBand.VHF_2M
          freq < 500.0 -> RepeaterBand.UHF_70CM
          else -> RepeaterBand.UHF_33CM
        }
      val offset =
        when (band) {
          RepeaterBand.VHF_2M -> "-0.600"
          RepeaterBand.UHF_70CM -> "-5.000"
          else -> "-25.000"
        }
      val offsetVal = offset.toDouble()
      val tone = toneRegex.find(text)?.groupValues?.get(1)?.let { "$it Hz" }
      val nac = nacRegex.find(text)?.groupValues?.get(1)?.uppercase()
      val node = nodeRegex.find(text)?.groupValues?.get(1)
      val modes = buildList {
        add(OperatingMode.ANALOG_FM)
        if (nac != null || text.contains("P25", ignoreCase = true)) add(OperatingMode.P25)
        if (node != null || text.contains("AllStar", ignoreCase = true)) add(OperatingMode.ALLSTAR)
        if (text.contains("EchoLink", ignoreCase = true)) add(OperatingMode.ECHOLINK)
        if (text.contains("DMR", ignoreCase = true) || text.contains("TGIF", ignoreCase = true)) {
          add(OperatingMode.DMR)
        }
      }
      results +=
        RepeaterSite(
          id = "scrg-live-${"%.4f".format(freq)}-$idx",
          callsign = "W7RPT",
          siteName = text.take(48).trim(),
          locationArea = "Las Vegas / Southern NV",
          outputFreqMhz = freq,
          inputFreqMhz = freq + offsetVal,
          offsetMhz = offset,
          band = band,
          ctcssTxHz = tone,
          ctcssRxHz = tone,
          p25Nac = nac,
          modes = modes.distinct(),
          allstarNode = node,
          echolinkNode = null,
          accessRestrictions = "See lasvegashamradio.com access policy",
          notes = text.take(180),
          latitude = 36.1699,
          longitude = -115.1398,
          elevationFt = null,
          sourceUrl = REPEATERS_PAGE_URL,
        )
    }
    return results
  }

  suspend fun fetchClubResources(): Result<ClubResourceSection> {
    val now = System.currentTimeMillis()
    val postsRes = NetworkClient.getText(WP_POSTS_URL, "application/json")
    val pagesRes = NetworkClient.getText(WP_PAGES_URL, "application/json")

    if (postsRes.isFailure && pagesRes.isFailure) {
      return Result.failure(
        postsRes.exceptionOrNull() ?: pagesRes.exceptionOrNull() ?: IllegalStateException("Club feed unavailable")
      )
    }

    val news = mutableListOf<ClubNewsItem>()
    postsRes.getOrNull()?.let { raw ->
      runCatching {
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val title = Jsoup.parse(obj.optJSONObject("title")?.optString("rendered", "") ?: "").text()
          val excerpt = Jsoup.parse(obj.optJSONObject("excerpt")?.optString("rendered", "") ?: "").text()
          val date = obj.optString("date", "").take(10)
          val link = obj.optString("link", BASE_URL)
          if (title.isNotBlank()) {
            news += ClubNewsItem(obj.optString("id", "$i"), title, excerpt, date, link)
          }
        }
      }
    }

    var statusSummary = "Live system status & AllStarLink hub monitoring via w7rpt.sincityrepeaters.com"
    var statusUrl = AllStarService.W7RPT_URL
    var logbookInfo = "W7RPT Club & Special Event Logbook hosted by Sin City Repeater Group."
    var logbookUrl = "$BASE_URL/"
    var membershipInfo =
      "Membership in the Sin City Repeater Group (501(c)(3) ARRL Special Service Club) is open to licensed amateur radio operators 18+ with member sponsorship and board approval."
    var membershipUrl = "$BASE_URL/"
    val dynamicGuides = mutableListOf<TechnicalLinkItem>()

    pagesRes.getOrNull()?.let { raw ->
      runCatching {
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val slug = obj.optString("slug", "").lowercase()
          val title = Jsoup.parse(obj.optJSONObject("title")?.optString("rendered", "") ?: "").text()
          val body = Jsoup.parse(obj.optJSONObject("content")?.optString("rendered", "") ?: "").text()
          val link = obj.optString("link", BASE_URL)

          when {
            slug.contains("status") -> {
              if (body.isNotBlank()) statusSummary = body.take(260)
              statusUrl = link
            }
            slug.contains("logbook") || slug.contains("log") -> {
              if (body.isNotBlank()) logbookInfo = body.take(260)
              logbookUrl = link
            }
            slug.contains("member") || slug.contains("join") -> {
              if (body.isNotBlank()) membershipInfo = body.take(300)
              membershipUrl = link
            }
            slug.contains("tech") || slug.contains("chirp") || slug.contains("p25") || slug.contains("allstar") -> {
              dynamicGuides += TechnicalLinkItem(title.ifBlank { slug }, body.take(120), link)
            }
          }
        }
      }
    }

    val baseline = defaultClubResources(now)
    return Result.success(
      baseline.copy(
        news = news.ifEmpty { baseline.news },
        repeaterStatusSummary = statusSummary,
        repeaterStatusUrl = statusUrl,
        technicalGuides = (dynamicGuides + baseline.technicalGuides).distinctBy { it.url },
        logbookInfo = logbookInfo,
        logbookUrl = logbookUrl,
        membershipInfo = membershipInfo,
        membershipUrl = membershipUrl,
        metadata =
          FeedMetadata(
            freshness = DataFreshness.LIVE,
            sourceName = "lasvegashamradio.com",
            sourceUrl = BASE_URL,
            updatedAtMillis = now,
          ),
      )
    )
  }

  fun defaultClubResources(updatedAtMillis: Long?): ClubResourceSection =
    ClubResourceSection(
      news =
        listOf(
          ClubNewsItem(
            id = "scrg-newsletter",
            title = "Sin City Repeater Group Bi-Monthly Newsletter",
            excerpt =
              "ARRL Special Service & Contest Club updates, repeater builds, and Southern Nevada operating news (Jan/Mar/May/Jul/Sep/Nov).",
            publishedDate = "Official Archive",
            url = BASE_URL,
          ),
          ClubNewsItem(
            id = "scrg-hubs",
            title = "W7RPT AllStarLink Hubs 42230, 422314 & 47366",
            excerpt =
              "Hub 42230 serves primary monitoring & public nets; Hub 422314 ('The Soapbox') serves ragchews; Hub 47366 serves High Desert & P25 MMDVM links.",
            publishedDate = "Network Guide",
            url = AllStarService.W7RPT_URL,
          ),
        ),
      nets =
        listOf(
          NetScheduleItem(
            id = "net-new-ham",
            name = "SCRG New Ham Orientation Net",
            dayOfWeek = DayOfWeek.WEDNESDAY.value,
            recurrenceLabel = "1st Wednesday Monthly · 19:00 PT",
            startHourLocal = 19,
            startMinuteLocal = 0,
            frequencyOrVenue = "AllStar 42230 / Zoom",
            mode = "FM / AllStar / Zoom",
            description =
              "Helps newly licensed operators with radio programming, repeater etiquette, and making their first contacts.",
            sourceUrl = BASE_URL,
          ),
          NetScheduleItem(
            id = "net-pixels-pints",
            name = "Pixels & Pints Social Check-In",
            dayOfWeek = DayOfWeek.FRIDAY.value,
            recurrenceLabel = "Fridays · 19:30 PT",
            startHourLocal = 19,
            startMinuteLocal = 30,
            frequencyOrVenue = "W7RPT Hub 42230 / Club Discord",
            mode = "FM / AllStar / Discord",
            description = "Weekly informal social gathering and radio check-in for Las Vegas Valley amateurs.",
            sourceUrl = BASE_URL,
          ),
          NetScheduleItem(
            id = "net-sunday-scrg",
            name = "Southern Nevada W7RPT Linked Check-In",
            dayOfWeek = DayOfWeek.SUNDAY.value,
            recurrenceLabel = "Sundays · 20:00 PT",
            startHourLocal = 20,
            startMinuteLocal = 0,
            frequencyOrVenue = "448.325 MHz (PL 107.2) · Hub 42230",
            mode = "Analog FM / P25 / AllStar",
            description = "Regional network check-in across Angel Peak, Low Potosi, Centennial Hills & Henderson.",
            sourceUrl = BASE_URL,
          ),
        ),
      events =
        listOf(
          ClubEventItem(
            id = "evt-calendar",
            title = "SCRG Community Calendar & Contests",
            scheduleText = "Ongoing Monthly Schedule",
            locationOrPlatform = "Las Vegas Valley & On-Air",
            description =
              "Club demos, ARRL Sweepstakes, CQ contests, Field Day, and STEM outreach events.",
            url = "$BASE_URL/calendar/",
          ),
          ClubEventItem(
            id = "evt-new-ham",
            title = "New Ham Orientation Session",
            scheduleText = "1st Wednesday of each month · 19:00 PT",
            locationOrPlatform = "Zoom & W7RPT",
            description = "Interactive Q&A for new Technician, General, and Extra operators.",
            url = BASE_URL,
          ),
        ),
      repeaterStatusSummary =
        "Multi-site VHF, UHF & 900 MHz W7RPT infrastructure across Angel Peak, Low Potosi, Centennial Hills, Henderson, and Blue Diamond.",
      repeaterStatusUrl = AllStarService.W7RPT_URL,
      technicalGuides =
        listOf(
          TechnicalLinkItem(
            title = "W7RPT Live Node Dashboard",
            subtitle = "AllStarLink hubs 42230 & 47366 live monitor",
            url = AllStarService.W7RPT_URL,
          ),
          TechnicalLinkItem(
            title = "SCRG Repeaters & CHIRP Starter Files",
            subtitle = "Curated Las Vegas frequencies, PL tones & NAC codes",
            url = REPEATERS_PAGE_URL,
          ),
          TechnicalLinkItem(
            title = "Sin City Repeater Map",
            subtitle = "Official regional coverage footprint",
            url = MAP_PAGE_URL,
          ),
          TechnicalLinkItem(
            title = "KC2G Ionospheric Propagation",
            subtitle = "Real-time MUF & foF2 GIRO soundings",
            url = PropagationService.KC2G_HOME_URL,
          ),
        ),
      logbookInfo =
        "W7RPT Logbook & special event QSO records maintained by the Sin City Repeater Group.",
      logbookUrl = BASE_URL,
      membershipInfo =
        "Sin City Repeater Group is a 501(c)(3) ARRL Special Service Club. Membership is open to licensed amateurs 18+ with sponsor & board approval.",
      membershipUrl = "$BASE_URL/membership/",
      metadata =
        FeedMetadata(
          freshness = if (updatedAtMillis == null) DataFreshness.STALE else DataFreshness.CACHED,
          sourceName = "lasvegashamradio.com",
          sourceUrl = BASE_URL,
          updatedAtMillis = updatedAtMillis,
          detailMessage = "Using offline SCRG reference; tap refresh to sync live WordPress feeds.",
        ),
    )
}
