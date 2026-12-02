package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.BandCondition
import com.example.data.model.ClubResourceSection
import com.example.data.model.DashboardSection
import com.example.data.model.DataFreshness
import com.example.data.model.FeedMetadata
import com.example.data.model.NextNetCountdown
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
import com.example.data.remote.SinCityScraperService
import com.example.data.repository.VegasHamRepository
import com.example.util.TimeUtils
import java.time.Instant
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RepeaterFilterState(
  val searchQuery: String = "",
  val selectedBand: RepeaterBand = RepeaterBand.ALL,
  val selectedMode: OperatingMode = OperatingMode.ALL,
  val selectedLocation: String = "All Locations",
  val favoritesOnly: Boolean = false,
)

class VegasHamViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = VegasHamRepository(application)

  val settings: StateFlow<OperatorSettings> =
    repository.settingsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = OperatorSettings(),
    )

  val allRepeaters: StateFlow<List<RepeaterSite>> =
    repository.repeatersFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val recentCallsigns: StateFlow<List<RecentCallsignItem>> =
    repository.recentCallsignsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  private val _repeaterFilter = MutableStateFlow(RepeaterFilterState())
  val repeaterFilter: StateFlow<RepeaterFilterState> = _repeaterFilter.asStateFlow()

  val filteredRepeaters: StateFlow<List<RepeaterSite>> =
    combine(allRepeaters, _repeaterFilter) { list, filter ->
        list.filter { site ->
          val matchesBand = filter.selectedBand == RepeaterBand.ALL || site.band == filter.selectedBand
          val matchesMode =
            filter.selectedMode == OperatingMode.ALL || site.modes.contains(filter.selectedMode)
          val matchesLocation =
            filter.selectedLocation == "All Locations" ||
              site.locationArea.equals(filter.selectedLocation, ignoreCase = true)
          val matchesFav = !filter.favoritesOnly || site.isFavorite
          val q = filter.searchQuery.trim()
          val matchesQuery =
            q.isBlank() ||
              site.siteName.contains(q, ignoreCase = true) ||
              site.callsign.contains(q, ignoreCase = true) ||
              site.locationArea.contains(q, ignoreCase = true) ||
              "%.3f".format(site.outputFreqMhz).contains(q) ||
              (site.allstarNode?.contains(q) == true) ||
              (site.p25Nac?.contains(q, ignoreCase = true) == true)
          matchesBand && matchesMode && matchesLocation && matchesFav && matchesQuery
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )

  private val _nowInstant = MutableStateFlow(Instant.now())
  val nowInstant: StateFlow<Instant> = _nowInstant.asStateFlow()

  private val _isRefreshing = MutableStateFlow(false)
  val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

  private val _w7rptState =
    MutableStateFlow(
      W7RptNetworkState(
        nodes = emptyList(),
        overallMetadata =
          FeedMetadata(
            freshness = DataFreshness.UNAVAILABLE,
            sourceName = "W7RPT & AllStarLink",
            sourceUrl = AllStarService.W7RPT_URL,
            updatedAtMillis = null,
            detailMessage = "Loading live telemetry…",
          ),
      )
    )
  val w7rptState: StateFlow<W7RptNetworkState> = _w7rptState.asStateFlow()

  private val _solarWeather =
    MutableStateFlow(
      SolarWeatherData(
        solarFluxIndex = null,
        kpIndex = null,
        aIndexEstimate = null,
        rScale = null,
        sScale = null,
        gScale = null,
        geomagneticSummary = "Loading NOAA SWPC telemetry…",
        observedTimeUtc = null,
        metadata =
          FeedMetadata(
            freshness = DataFreshness.UNAVAILABLE,
            sourceName = "NOAA SWPC",
            sourceUrl = "https://www.swpc.noaa.gov/",
            updatedAtMillis = null,
          ),
      )
    )
  val solarWeather: StateFlow<SolarWeatherData> = _solarWeather.asStateFlow()

  private val _propagation =
    MutableStateFlow(
      PropagationSnapshot(
        nearestStation = null,
        regionalStations = emptyList(),
        allStationCount = 0,
        bandConditions = emptyList<BandCondition>(),
        kc2gMetadata =
          FeedMetadata(
            freshness = DataFreshness.UNAVAILABLE,
            sourceName = "KC2G / GIRO",
            sourceUrl = PropagationService.KC2G_HOME_URL,
            updatedAtMillis = null,
          ),
      )
    )
  val propagation: StateFlow<PropagationSnapshot> = _propagation.asStateFlow()

  private val _repeaterMetadata =
    MutableStateFlow(
      FeedMetadata(
        freshness = DataFreshness.CACHED,
        sourceName = "lasvegashamradio.com",
        sourceUrl = SinCityScraperService.REPEATERS_PAGE_URL,
        updatedAtMillis = null,
      )
    )
  val repeaterMetadata: StateFlow<FeedMetadata> = _repeaterMetadata.asStateFlow()

  private val _clubResources =
    MutableStateFlow(SinCityScraperService().defaultClubResources(null))
  val clubResources: StateFlow<ClubResourceSection> = _clubResources.asStateFlow()

  val nextNetCountdown: StateFlow<NextNetCountdown?> =
    combine(_clubResources, settings, _nowInstant) { resources, prefs, now ->
        TimeUtils.computeNextNet(resources.nets, prefs.timezoneId, now)
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null,
      )

  private val _selectedMapRepeater = MutableStateFlow<RepeaterSite?>(null)
  val selectedMapRepeater: StateFlow<RepeaterSite?> = _selectedMapRepeater.asStateFlow()

  private val _qrzQuery = MutableStateFlow("")
  val qrzQuery: StateFlow<String> = _qrzQuery.asStateFlow()

  private val _qrzResult = MutableStateFlow<QrzLookupResult?>(null)
  val qrzResult: StateFlow<QrzLookupResult?> = _qrzResult.asStateFlow()

  private val _isQrzLoading = MutableStateFlow(false)
  val isQrzLoading: StateFlow<Boolean> = _isQrzLoading.asStateFlow()

  init {
    startClock()
    viewModelScope.launch {
      repository.ensureRepeatersSeeded()
      refreshAll()
    }
  }

  private fun startClock() {
    viewModelScope.launch {
      while (true) {
        _nowInstant.value = Instant.now()
        delay(1000L)
      }
    }
  }

  fun refreshAll() {
    if (_isRefreshing.value) return
    viewModelScope.launch {
      _isRefreshing.value = true
      try {
        val grid = settings.value.gridSquare
        val w7Job = async { repository.fetchW7RptNetwork() }
        val solarJob = async { repository.fetchSolarWeather() }
        val repJob = async { repository.refreshRepeaters() }
        val clubJob = async { repository.fetchClubResources() }

        val solarData = solarJob.await()
        _solarWeather.value = solarData
        val propData = repository.fetchPropagation(grid, solarData)
        _propagation.value = propData
        _w7rptState.value = w7Job.await()
        _repeaterMetadata.value = repJob.await()
        _clubResources.value = clubJob.await()
      } finally {
        _isRefreshing.value = false
      }
    }
  }

  fun refreshW7RptOnly() {
    viewModelScope.launch { _w7rptState.value = repository.fetchW7RptNetwork() }
  }

  fun refreshPropagationOnly() {
    viewModelScope.launch {
      val solar = repository.fetchSolarWeather()
      _solarWeather.value = solar
      _propagation.value = repository.fetchPropagation(settings.value.gridSquare, solar)
    }
  }

  fun refreshRepeatersOnly() {
    viewModelScope.launch { _repeaterMetadata.value = repository.refreshRepeaters() }
  }

  fun refreshClubResourcesOnly() {
    viewModelScope.launch { _clubResources.value = repository.fetchClubResources() }
  }

  fun updateRepeaterSearch(query: String) {
    _repeaterFilter.value = _repeaterFilter.value.copy(searchQuery = query)
  }

  fun updateRepeaterBand(band: RepeaterBand) {
    _repeaterFilter.value = _repeaterFilter.value.copy(selectedBand = band)
  }

  fun updateRepeaterMode(mode: OperatingMode) {
    _repeaterFilter.value = _repeaterFilter.value.copy(selectedMode = mode)
  }

  fun updateRepeaterLocation(location: String) {
    _repeaterFilter.value = _repeaterFilter.value.copy(selectedLocation = location)
  }

  fun toggleFavoritesOnly() {
    _repeaterFilter.value =
      _repeaterFilter.value.copy(favoritesOnly = !_repeaterFilter.value.favoritesOnly)
  }

  fun toggleRepeaterFavorite(site: RepeaterSite) {
    viewModelScope.launch { repository.toggleFavoriteRepeater(site.id, !site.isFavorite) }
  }

  fun selectMapRepeater(site: RepeaterSite?) {
    _selectedMapRepeater.value = site
  }

  fun updateQrzQuery(input: String) {
    _qrzQuery.value = input.uppercase().filter { it.isLetterOrDigit() || it == '/' }
  }

  fun performQrzLookup(callsignOverride: String? = null) {
    val target = (callsignOverride ?: _qrzQuery.value).uppercase().trim()
    if (target.isBlank()) return
    _qrzQuery.value = target
    viewModelScope.launch {
      _isQrzLoading.value = true
      try {
        _qrzResult.value = repository.lookupCallsign(target)
      } finally {
        _isQrzLoading.value = false
      }
    }
  }

  fun dismissQrzResult() {
    _qrzResult.value = null
  }

  fun clearRecentCallsigns() {
    viewModelScope.launch { repository.clearRecentCallsigns() }
  }

  fun updateOperatorSettings(
    callsign: String,
    gridSquare: String,
    timezoneId: String,
    themeMode: ThemeMode,
    sections: List<DashboardSection>,
  ) {
    viewModelScope.launch {
      repository.updateCallsign(callsign)
      repository.updateGridSquare(gridSquare)
      repository.updateTimezone(timezoneId)
      repository.updateThemeMode(themeMode)
      repository.updateDashboardSections(sections)
      val solar = _solarWeather.value
      _propagation.value = repository.fetchPropagation(gridSquare, solar)
    }
  }

  fun updateThemeMode(mode: ThemeMode) {
    viewModelScope.launch { repository.updateThemeMode(mode) }
  }
}
