package com.example.data.repository

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.CachedFeedEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.RecentCallsignEntity
import com.example.data.local.RepeaterEntity
import com.example.data.model.ClubEventItem
import com.example.data.model.ClubNewsItem
import com.example.data.model.ClubResourceSection
import com.example.data.model.DashboardSection
import com.example.data.model.DataFreshness
import com.example.data.model.FeedMetadata
import com.example.data.model.OperatingMode
import com.example.data.model.OperatorSettings
import com.example.data.model.PropagationSnapshot
import com.example.data.model.QrzLookupResult
import com.example.data.model.RecentCallsignItem
import com.example.data.model.RepeaterBand
import com.example.data.model.RepeaterSite
import com.example.data.model.SolarWeatherData
import com.example.data.model.ThemeMode
import com.example.data.model.W7RptNetworkState
import com.example.data.remote.AllStarService
import com.example.data.remote.PropagationService
import com.example.data.remote.QrzApiService
import com.example.data.remote.SinCityScraperService
import com.example.util.TimeUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class VegasHamRepository(context: Context) {

  private val db = AppDatabase.getInstance(context)
  private val repeaterDao = db.repeaterDao()
  private val recentCallsignDao = db.recentCallsignDao()
  private val cachedFeedDao = db.cachedFeedDao()

  val preferences = PreferencesRepository(context)
  private val allStarService = AllStarService()
  private val propagationService = PropagationService()
  private val scraperService = SinCityScraperService()
  private val qrzService = QrzApiService()

  companion object {
    private const val FEED_KC2G_STATIONS = "kc2g_stations"
    private const val FEED_SOLAR_WEATHER = "noaa_solar_weather"
    private const val FEED_CLUB_RESOURCES = "scrg_club_resources"
  }

  val settingsFlow: Flow<OperatorSettings> = preferences.settingsFlow

  val repeatersFlow: Flow<List<RepeaterSite>> =
    repeaterDao.observeRepeaters().map { entities -> entities.map { it.toDomain() } }

  val recentCallsignsFlow: Flow<List<RecentCallsignItem>> =
    recentCallsignDao.observeRecent().map { list ->
      list.map { RecentCallsignItem(it.callsign, it.summary, it.gridSquare, it.searchedAtMillis) }
    }

  suspend fun ensureRepeatersSeeded() {
    if (repeaterDao.getAllRepeatersOnce().isEmpty()) {
      val now = 0L // Marks verified baseline as not yet live-synced from web
      val baseline = scraperService.verifiedScrgBaselineRepeaters().map { it.toEntity(now) }
      repeaterDao.upsertAll(baseline)
    }
  }

  suspend fun refreshRepeaters(): FeedMetadata {
    ensureRepeatersSeeded()
    val res = scraperService.fetchLiveRepeaters()
    val now = System.currentTimeMillis()
    return if (res.isSuccess) {
      val list = res.getOrThrow()
      repeaterDao.replaceKeepingFavorites(list.map { it.toEntity(now) })
      FeedMetadata(
        freshness = DataFreshness.LIVE,
        sourceName = "lasvegashamradio.com",
        sourceUrl = SinCityScraperService.REPEATERS_PAGE_URL,
        updatedAtMillis = now,
      )
    } else {
      val lastUpdated = repeaterDao.getLastUpdatedMillis()?.takeIf { it > 0L }
      val freshness =
        if (lastUpdated == null) DataFreshness.STALE
        else TimeUtils.classifyCacheFreshness(lastUpdated, staleAfterMinutes = 1440)
      FeedMetadata(
        freshness = freshness,
        sourceName = "Offline Cache (SCRG)",
        sourceUrl = SinCityScraperService.REPEATERS_PAGE_URL,
        updatedAtMillis = lastUpdated,
        detailMessage = res.exceptionOrNull()?.message ?: "Showing cached directory",
      )
    }
  }

  suspend fun toggleFavoriteRepeater(id: String, isFavorite: Boolean) {
    repeaterDao.setFavorite(id, isFavorite)
  }

  suspend fun fetchW7RptNetwork(): W7RptNetworkState = allStarService.fetchNetworkState()

  suspend fun fetchSolarWeather(): SolarWeatherData {
    val live = propagationService.fetchSolarWeather()
    if (live.isSuccess) {
      val data = live.getOrThrow()
      saveSolarCache(data)
      return data
    }

    val cached = cachedFeedDao.getFeed(FEED_SOLAR_WEATHER)
    if (cached != null) {
      val parsed = parseSolarCache(cached)
      if (parsed != null) return parsed
    }

    return SolarWeatherData(
      solarFluxIndex = null,
      kpIndex = null,
      aIndexEstimate = null,
      rScale = null,
      sScale = null,
      gScale = null,
      geomagneticSummary = "NOAA Space Weather feed unavailable offline",
      observedTimeUtc = null,
      metadata =
        FeedMetadata(
          freshness = DataFreshness.UNAVAILABLE,
          sourceName = "NOAA SWPC",
          sourceUrl = "https://www.swpc.noaa.gov/",
          updatedAtMillis = null,
          detailMessage = live.exceptionOrNull()?.message,
        ),
    )
  }

  suspend fun fetchPropagation(
    gridSquare: String,
    solarWeather: SolarWeatherData?,
  ): PropagationSnapshot {
    val live = NetworkClientProxy.fetchKc2gRaw()
    if (live.isSuccess) {
      val raw = live.getOrThrow()
      val now = System.currentTimeMillis()
      cachedFeedDao.saveFeed(
        CachedFeedEntity(
          feedKey = FEED_KC2G_STATIONS,
          payloadJson = raw,
          sourceUrl = PropagationService.KC2G_STATIONS_URL,
          fetchedAtMillis = now,
        )
      )
      return runCatching {
        propagationService.parseKc2gStations(raw, gridSquare, solarWeather, now, DataFreshness.LIVE)
      }.getOrElse { err ->
        unavailablePropagation(solarWeather, err.message)
      }
    }

    val cached = cachedFeedDao.getFeed(FEED_KC2G_STATIONS)
    if (cached != null) {
      val freshness = TimeUtils.classifyCacheFreshness(cached.fetchedAtMillis, staleAfterMinutes = 45)
      val parsed =
        runCatching {
          propagationService.parseKc2gStations(
            cached.payloadJson,
            gridSquare,
            solarWeather,
            cached.fetchedAtMillis,
            freshness,
          )
        }.getOrNull()
      if (parsed != null) return parsed
    }

    return unavailablePropagation(solarWeather, live.exceptionOrNull()?.message)
  }

  private fun unavailablePropagation(
    solarWeather: SolarWeatherData?,
    reason: String?,
  ): PropagationSnapshot =
    PropagationSnapshot(
      nearestStation = null,
      regionalStations = emptyList(),
      allStationCount = 0,
      bandConditions = propagationService.deriveBandConditions(null, solarWeather),
      kc2gMetadata =
        FeedMetadata(
          freshness = DataFreshness.UNAVAILABLE,
          sourceName = "KC2G / GIRO Ionosonde Network",
          sourceUrl = PropagationService.KC2G_HOME_URL,
          updatedAtMillis = null,
          detailMessage = reason ?: "KC2G ionosonde API unreachable",
        ),
    )

  suspend fun fetchClubResources(): ClubResourceSection {
    val live = scraperService.fetchClubResources()
    if (live.isSuccess) {
      val section = live.getOrThrow()
      saveClubResourcesCache(section)
      return section
    }
    val cached = cachedFeedDao.getFeed(FEED_CLUB_RESOURCES)
    if (cached != null) {
      parseClubResourcesCache(cached)?.let { return it }
    }
    return scraperService.defaultClubResources(null)
  }

  suspend fun lookupCallsign(callsign: String): QrzLookupResult {
    val clean = callsign.uppercase().trim()
    val res = qrzService.lookupCallsign(clean)
    val summary =
      listOfNotNull(res.fullName, res.cityState, res.licenseClass)
        .joinToString(" · ")
        .ifBlank { if (res.apiAuthorized) res.statusMessage else "QRZ.com Profile" }
    recentCallsignDao.upsert(
      RecentCallsignEntity(
        callsign = res.callsign,
        summary = summary,
        gridSquare = res.gridSquare,
        searchedAtMillis = res.lookedUpAtMillis,
      )
    )
    return res
  }

  suspend fun clearRecentCallsigns() = recentCallsignDao.clearAll()

  suspend fun updateCallsign(callsign: String) = preferences.updateCallsign(callsign)

  suspend fun updateGridSquare(grid: String) = preferences.updateGridSquare(grid)

  suspend fun updateTimezone(timezoneId: String) = preferences.updateTimezone(timezoneId)

  suspend fun updateThemeMode(mode: ThemeMode) = preferences.updateThemeMode(mode)

  suspend fun updateDashboardSections(sections: List<DashboardSection>) =
    preferences.updateDashboardSections(sections)

  private suspend fun saveSolarCache(data: SolarWeatherData) {
    val obj =
      JSONObject().apply {
        put("sfi", data.solarFluxIndex ?: JSONObject.NULL)
        put("kp", data.kpIndex ?: JSONObject.NULL)
        put("aIndex", data.aIndexEstimate ?: JSONObject.NULL)
        put("rScale", data.rScale ?: "")
        put("sScale", data.sScale ?: "")
        put("gScale", data.gScale ?: "")
        put("summary", data.geomagneticSummary)
        put("obs", data.observedTimeUtc ?: "")
      }
    cachedFeedDao.saveFeed(
      CachedFeedEntity(
        feedKey = FEED_SOLAR_WEATHER,
        payloadJson = obj.toString(),
        sourceUrl = "https://www.swpc.noaa.gov/",
        fetchedAtMillis = data.metadata.updatedAtMillis ?: System.currentTimeMillis(),
      )
    )
  }

  private fun parseSolarCache(entity: CachedFeedEntity): SolarWeatherData? =
    runCatching {
      val obj = JSONObject(entity.payloadJson)
      val freshness = TimeUtils.classifyCacheFreshness(entity.fetchedAtMillis, staleAfterMinutes = 90)
      SolarWeatherData(
        solarFluxIndex = if (obj.isNull("sfi")) null else obj.optDouble("sfi"),
        kpIndex = if (obj.isNull("kp")) null else obj.optDouble("kp"),
        aIndexEstimate = if (obj.isNull("aIndex")) null else obj.optInt("aIndex"),
        rScale = obj.optString("rScale").ifBlank { null },
        sScale = obj.optString("sScale").ifBlank { null },
        gScale = obj.optString("gScale").ifBlank { null },
        geomagneticSummary = obj.optString("summary", "Cached NOAA solar summary"),
        observedTimeUtc = obj.optString("obs").ifBlank { null },
        metadata =
          FeedMetadata(
            freshness = freshness,
            sourceName = "NOAA SWPC (Cached)",
            sourceUrl = entity.sourceUrl,
            updatedAtMillis = entity.fetchedAtMillis,
          ),
      )
    }.getOrNull()

  private suspend fun saveClubResourcesCache(section: ClubResourceSection) {
    val newsArr =
      JSONArray().apply {
        section.news.forEach { n ->
          put(
            JSONObject().apply {
              put("id", n.id)
              put("title", n.title)
              put("excerpt", n.excerpt)
              put("date", n.publishedDate)
              put("url", n.url)
            }
          )
        }
      }
    val obj =
      JSONObject().apply {
        put("news", newsArr)
        put("statusSummary", section.repeaterStatusSummary)
        put("statusUrl", section.repeaterStatusUrl)
        put("logbookInfo", section.logbookInfo)
        put("logbookUrl", section.logbookUrl)
        put("membershipInfo", section.membershipInfo)
        put("membershipUrl", section.membershipUrl)
      }
    cachedFeedDao.saveFeed(
      CachedFeedEntity(
        feedKey = FEED_CLUB_RESOURCES,
        payloadJson = obj.toString(),
        sourceUrl = SinCityScraperService.BASE_URL,
        fetchedAtMillis = section.metadata.updatedAtMillis ?: System.currentTimeMillis(),
      )
    )
  }

  private fun parseClubResourcesCache(entity: CachedFeedEntity): ClubResourceSection? =
    runCatching {
      val obj = JSONObject(entity.payloadJson)
      val base = scraperService.defaultClubResources(entity.fetchedAtMillis)
      val newsArr = obj.optJSONArray("news")
      val news = mutableListOf<ClubNewsItem>()
      if (newsArr != null) {
        for (i in 0 until newsArr.length()) {
          val n = newsArr.optJSONObject(i) ?: continue
          news +=
            ClubNewsItem(
              id = n.optString("id"),
              title = n.optString("title"),
              excerpt = n.optString("excerpt"),
              publishedDate = n.optString("date"),
              url = n.optString("url"),
            )
        }
      }
      val freshness =
        TimeUtils.classifyCacheFreshness(entity.fetchedAtMillis, staleAfterMinutes = 720)
      base.copy(
        news = news.ifEmpty { base.news },
        repeaterStatusSummary = obj.optString("statusSummary", base.repeaterStatusSummary),
        repeaterStatusUrl = obj.optString("statusUrl", base.repeaterStatusUrl),
        logbookInfo = obj.optString("logbookInfo", base.logbookInfo),
        logbookUrl = obj.optString("logbookUrl", base.logbookUrl),
        membershipInfo = obj.optString("membershipInfo", base.membershipInfo),
        membershipUrl = obj.optString("membershipUrl", base.membershipUrl),
        metadata =
          FeedMetadata(
            freshness = freshness,
            sourceName = "lasvegashamradio.com (Cached)",
            sourceUrl = entity.sourceUrl,
            updatedAtMillis = entity.fetchedAtMillis,
          ),
      )
    }.getOrNull()

  private object NetworkClientProxy {
    suspend fun fetchKc2gRaw(): Result<String> =
      com.example.data.remote.NetworkClient.getText(PropagationService.KC2G_STATIONS_URL)
  }
}

private fun RepeaterEntity.toDomain(): RepeaterSite =
  RepeaterSite(
    id = id,
    callsign = callsign,
    siteName = siteName,
    locationArea = locationArea,
    outputFreqMhz = outputFreqMhz,
    inputFreqMhz = inputFreqMhz,
    offsetMhz = offsetMhz,
    band = RepeaterBand.entries.firstOrNull { it.name == bandName } ?: RepeaterBand.UHF_70CM,
    ctcssTxHz = ctcssTxHz,
    ctcssRxHz = ctcssRxHz,
    p25Nac = p25Nac,
    modes =
      modesCsv
        .split(",")
        .mapNotNull { name -> OperatingMode.entries.firstOrNull { it.name == name } },
    allstarNode = allstarNode,
    echolinkNode = echolinkNode,
    accessRestrictions = accessRestrictions,
    notes = notes,
    latitude = latitude,
    longitude = longitude,
    elevationFt = elevationFt,
    isFavorite = isFavorite,
    sourceUrl = sourceUrl,
  )

private fun RepeaterSite.toEntity(updatedAtMillis: Long): RepeaterEntity =
  RepeaterEntity(
    id = id,
    callsign = callsign,
    siteName = siteName,
    locationArea = locationArea,
    outputFreqMhz = outputFreqMhz,
    inputFreqMhz = inputFreqMhz,
    offsetMhz = offsetMhz,
    bandName = band.name,
    ctcssTxHz = ctcssTxHz,
    ctcssRxHz = ctcssRxHz,
    p25Nac = p25Nac,
    modesCsv = modes.joinToString(",") { it.name },
    allstarNode = allstarNode,
    echolinkNode = echolinkNode,
    accessRestrictions = accessRestrictions,
    notes = notes,
    latitude = latitude,
    longitude = longitude,
    elevationFt = elevationFt,
    isFavorite = isFavorite,
    sourceUrl = sourceUrl,
    updatedAtMillis = updatedAtMillis,
  )
