package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AllStarNodeStatus
import com.example.data.model.BandCondition
import com.example.data.model.BandQuality
import com.example.data.model.DashboardSection
import com.example.data.model.NextNetCountdown
import com.example.data.model.OperatorSettings
import com.example.data.model.PropagationSnapshot
import com.example.data.model.QrzLookupResult
import com.example.data.model.RecentCallsignItem
import com.example.data.model.SolarWeatherData
import com.example.data.model.ThemeMode
import com.example.data.model.W7RptNetworkState
import com.example.data.remote.AllStarService
import com.example.ui.components.DashboardCustomizeSheet
import com.example.ui.components.FreshnessBadge
import com.example.ui.components.QrzLookupCard
import com.example.ui.components.QrzResultDialog
import com.example.ui.components.SourceAttributionRow
import com.example.ui.components.TelemetryCard
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.MonoMetricLarge
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.SignalCached
import com.example.ui.theme.SignalLive
import com.example.ui.theme.SignalStale
import com.example.ui.theme.SignalTransmit
import com.example.ui.theme.SignalUnavailable
import com.example.util.TimeUtils
import java.time.Instant

@Composable
fun DashboardScreen(
  settings: OperatorSettings,
  nowInstant: Instant,
  isRefreshing: Boolean,
  w7rptState: W7RptNetworkState,
  nextNet: NextNetCountdown?,
  propagation: PropagationSnapshot,
  solarWeather: SolarWeatherData,
  qrzQuery: String,
  onQrzQueryChange: (String) -> Unit,
  onQrzSearch: (String?) -> Unit,
  recentCallsigns: List<RecentCallsignItem>,
  onClearRecentCallsigns: () -> Unit,
  qrzResult: QrzLookupResult?,
  onDismissQrzResult: () -> Unit,
  isQrzLoading: Boolean,
  onRefreshAll: () -> Unit,
  onToggleTheme: (ThemeMode) -> Unit,
  onSaveSettings: (String, String, String, ThemeMode, List<DashboardSection>) -> Unit,
  onNavigateToPropagation: () -> Unit,
  onNavigateToResources: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showCustomizeSheet by remember { mutableStateOf(false) }

  Column(modifier = modifier.fillMaxSize()) {
    // Compact Console Header
    Surface(
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Column {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "VEGAS HAM RADIO",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
            Text(
              text = "${settings.callsign} · ${settings.gridSquare} · Southern Nevada",
              style = MonoMetricSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = {
                val next =
                  when (settings.themeMode) {
                    ThemeMode.SYSTEM -> ThemeMode.DARK
                    ThemeMode.DARK -> ThemeMode.LIGHT
                    ThemeMode.LIGHT -> ThemeMode.SYSTEM
                  }
                onToggleTheme(next)
              },
              modifier = Modifier.testTag("dashboard_theme_button"),
            ) {
              Icon(
                imageVector =
                  if (settings.themeMode == ThemeMode.LIGHT) Icons.Default.LightMode
                  else Icons.Default.DarkMode,
                contentDescription = "Cycle theme (${settings.themeMode.label})",
              )
            }
            IconButton(
              onClick = onRefreshAll,
              modifier = Modifier.testTag("dashboard_refresh_button"),
            ) {
              Icon(Icons.Default.Refresh, contentDescription = "Refresh all telemetry")
            }
            IconButton(
              onClick = { showCustomizeSheet = true },
              modifier = Modifier.testTag("dashboard_customize_button"),
            ) {
              Icon(Icons.Default.Tune, contentDescription = "Customize dashboard")
            }
          }
        }
        if (isRefreshing) {
          LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(2.dp))
        }
      }
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      items(settings.visibleSections, key = { it.key }) { section ->
        when (section) {
          DashboardSection.CLOCK_STATION ->
            ClockStationCard(settings = settings, nowInstant = nowInstant)
          DashboardSection.QRZ_LOOKUP ->
            QrzLookupCard(
              query = qrzQuery,
              onQueryChange = onQrzQueryChange,
              onSearch = { onQrzSearch(null) },
              recentSearches = recentCallsigns,
              onSelectRecent = { call -> onQrzSearch(call) },
              onClearRecent = onClearRecentCallsigns,
              isLoading = isQrzLoading,
            )
          DashboardSection.W7RPT_NODES ->
            W7RptNetworkCard(state = w7rptState, timezoneId = settings.timezoneId)
          DashboardSection.NEXT_NET ->
            NextNetCard(nextNet = nextNet, onViewSchedule = onNavigateToResources)
          DashboardSection.HF_BANDS ->
            RegionalHfBandsCard(
              propagation = propagation,
              timezoneId = settings.timezoneId,
              onOpenPropagation = onNavigateToPropagation,
            )
          DashboardSection.SOLAR_GEO ->
            SolarGeomagneticCard(solar = solarWeather, timezoneId = settings.timezoneId)
        }
      }
    }
  }

  if (showCustomizeSheet) {
    DashboardCustomizeSheet(
      currentSettings = settings,
      onSave = onSaveSettings,
      onDismiss = { showCustomizeSheet = false },
    )
  }

  if (qrzResult != null) {
    QrzResultDialog(result = qrzResult, onDismiss = onDismissQrzResult)
  }
}

@Composable
private fun ClockStationCard(settings: OperatorSettings, nowInstant: Instant) {
  TelemetryCard {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "LAS VEGAS LOCAL (${settings.timezoneId.substringAfter("/")})",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = TimeUtils.formatLocalTime(nowInstant, settings.timezoneId),
          style = MonoMetricLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = TimeUtils.formatLocalDate(nowInstant, settings.timezoneId),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = "COORDINATED UNIVERSAL",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = TimeUtils.formatUtcTime(nowInstant),
          style = MonoMetricLarge,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = "OP: ${settings.callsign} · ${settings.gridSquare}",
          style = MonoMetricSmall,
          color = MaterialTheme.colorScheme.secondary,
        )
      }
    }
  }
}

@Composable
private fun W7RptNetworkCard(state: W7RptNetworkState, timezoneId: String) {
  val context = LocalContext.current
  TelemetryCard {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          Icons.Default.CellTower,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "W7RPT & ALLSTARLINK NODES",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      TextButton(
        onClick = { openExternalUrl(context, AllStarService.W7RPT_URL) },
        modifier = Modifier.testTag("w7rpt_open_portal_button"),
      ) {
        Text("w7rpt.sincityrepeaters.com", style = MaterialTheme.typography.labelSmall)
        Spacer(modifier = Modifier.width(4.dp))
        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
      }
    }

    SourceAttributionRow(metadata = state.overallMetadata, timezoneId = timezoneId)
    Spacer(modifier = Modifier.height(8.dp))

    if (state.nodes.isEmpty()) {
      Text(
        text = "Querying AllStarLink nodes 42230 and 47366…",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    } else {
      state.nodes.forEachIndexed { idx, node ->
        if (idx > 0) {
          HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        }
        AllStarNodeBlock(node = node)
      }
    }
  }
}

@Composable
private fun AllStarNodeBlock(node: AllStarNodeStatus) {
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
          shape = MaterialTheme.shapes.small,
          color = MaterialTheme.colorScheme.primaryContainer,
        ) {
          Text(
            text = "NODE ${node.nodeId}",
            style = MonoMetricSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = node.label,
          style = MaterialTheme.typography.titleSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      FreshnessBadge(freshness = node.metadata.freshness)
    }

    Text(
      text = node.feedRole,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    val txText =
      when {
        node.currentTransmittingStations.isNotEmpty() ->
          "TX Active: ${node.currentTransmittingStations.joinToString(", ")}"
        node.isKeyed == true -> "TX Active: Node ${node.nodeId} keyed"
        node.isKeyed == false -> "TX Idle (no active station keyed)"
        else -> "TX Station Feed: Not exposed by public stats API (check W7RPT portal)"
      }
    Text(
      text = txText,
      style = MonoMetricSmall,
      color =
        if (node.isKeyed == true || node.currentTransmittingStations.isNotEmpty()) SignalTransmit
        else MaterialTheme.colorScheme.onSurfaceVariant,
    )

    if (node.connectedNodes.isNotEmpty()) {
      Text(
        text =
          "Connected (${node.connectedNodes.size}): " +
            node.connectedNodes.take(6).joinToString(" · ") {
              listOfNotNull(it.nodeId, it.callsign).joinToString(" ")
            } +
            if (node.connectedNodes.size > 6) " +${node.connectedNodes.size - 6} more" else "",
        style = MonoMetricSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
    } else {
      Text(
        text = "Connected Nodes: None reported in public snapshot",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    if (node.recentActivity.isNotEmpty()) {
      Text(
        text = node.recentActivity.joinToString(" · "),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun NextNetCard(
  nextNet: NextNetCountdown?,
  onViewSchedule: () -> Unit,
) {
  TelemetryCard {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          Icons.Default.CalendarMonth,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "NEXT SCHEDULED AMATEUR RADIO NET",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.secondary,
        )
      }
      TextButton(onClick = onViewSchedule, modifier = Modifier.testTag("next_net_schedule_button")) {
        Text("Schedule")
      }
    }

    if (nextNet != null) {
      Text(text = nextNet.net.name, style = MaterialTheme.typography.titleMedium)
      Spacer(modifier = Modifier.height(2.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "${nextNet.nextStartLocalFormatted} (${nextNet.nextStartUtcFormatted})",
          style = MonoMetricSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = nextNet.countdownLabel,
          style = MonoMetricSmall.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.primary,
        )
      }
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "${nextNet.net.frequencyOrVenue} · ${nextNet.net.mode}",
        style = MaterialTheme.typography.bodySmall,
      )
    }
  }
}

@Composable
private fun RegionalHfBandsCard(
  propagation: PropagationSnapshot,
  timezoneId: String,
  onOpenPropagation: () -> Unit,
) {
  TelemetryCard {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "REGIONAL HF BAND CONDITIONS",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
      )
      OutlinedButton(
        onClick = onOpenPropagation,
        modifier = Modifier.testTag("dashboard_open_prop_button"),
      ) {
        Text("KC2G Map", style = MaterialTheme.typography.labelSmall)
      }
    }

    SourceAttributionRow(metadata = propagation.kc2gMetadata, timezoneId = timezoneId)

    propagation.nearestStation?.let { st ->
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text =
          "Nearest Ionosonde: ${st.name} (${st.code}, ${st.distanceKm.toInt()} km) · " +
            "MUF ${st.mufdMhz?.let { "%.1f MHz".format(it) } ?: "N/A"} · " +
            "foF2 ${st.foF2Mhz?.let { "%.1f MHz".format(it) } ?: "N/A"}",
        style = MonoMetricSmall,
        color = MaterialTheme.colorScheme.secondary,
      )
    }

    Spacer(modifier = Modifier.height(8.dp))
    Row(modifier = Modifier.fillMaxWidth()) {
      Text("BAND", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.9f))
      Text("DAY", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.9f))
      Text("NIGHT", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.9f))
      Text("ASSESSMENT", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(2.3f))
    }
    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

    propagation.bandConditions.forEach { cond ->
      BandConditionRow(cond)
    }
  }
}

@Composable
private fun BandConditionRow(cond: BandCondition) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = cond.band,
      style = MonoMetricSmall.copy(fontWeight = FontWeight.Bold),
      modifier = Modifier.weight(0.9f),
    )
    QualityTag(cond.dayQuality, modifier = Modifier.weight(0.9f))
    QualityTag(cond.nightQuality, modifier = Modifier.weight(0.9f))
    Text(
      text = cond.notes,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(2.3f),
    )
  }
}

@Composable
private fun QualityTag(quality: BandQuality, modifier: Modifier = Modifier) {
  val color =
    when (quality) {
      BandQuality.GOOD -> SignalLive
      BandQuality.FAIR -> SignalStale
      BandQuality.POOR -> SignalTransmit
      BandQuality.CLOSED -> SignalUnavailable
    }
  Text(
    text = quality.label,
    style = MonoMetricSmall.copy(fontWeight = FontWeight.SemiBold),
    color = color,
    modifier = modifier,
  )
}

@Composable
private fun SolarGeomagneticCard(solar: SolarWeatherData, timezoneId: String) {
  TelemetryCard {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          Icons.Default.WbSunny,
          contentDescription = null,
          tint = SignalStale,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "SOLAR FLUX & GEOMAGNETIC CONDITIONS",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
    SourceAttributionRow(metadata = solar.metadata, timezoneId = timezoneId)
    Spacer(modifier = Modifier.height(8.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      MetricTile(
        label = "SFI (F10.7)",
        value = solar.solarFluxIndex?.let { "%.0f".format(it) } ?: "N/A",
        modifier = Modifier.weight(1f),
      )
      MetricTile(
        label = "Kp INDEX",
        value = solar.kpIndex?.let { "%.2f".format(it) } ?: "N/A",
        modifier = Modifier.weight(1f),
      )
      MetricTile(
        label = "A EST",
        value = solar.aIndexEstimate?.toString() ?: "N/A",
        modifier = Modifier.weight(1f),
      )
    }

    Spacer(modifier = Modifier.height(6.dp))
    Text(text = solar.geomagneticSummary, style = MaterialTheme.typography.bodyMedium)

    val scales = listOfNotNull(solar.rScale, solar.sScale, solar.gScale).joinToString(" · ")
    if (scales.isNotBlank()) {
      Text(
        text = "NOAA Scales: $scales",
        style = MonoMetricSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun MetricTile(label: String, value: String, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier,
    shape = MaterialTheme.shapes.small,
    color = MaterialTheme.colorScheme.surfaceVariant,
  ) {
    Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(text = value, style = MonoMetricMedium.copy(fontWeight = FontWeight.Bold))
    }
  }
}
