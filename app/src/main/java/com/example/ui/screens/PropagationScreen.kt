package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.IonosondeStation
import com.example.data.model.PropagationSnapshot
import com.example.data.model.SolarWeatherData
import com.example.ui.components.SafeWebViewPanel
import com.example.ui.components.SourceAttributionRow
import com.example.ui.components.TelemetryCard
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.SignalLive
import com.example.ui.theme.SignalStale
import com.example.ui.theme.SignalTransmit
import com.example.ui.theme.SignalUnavailable

enum class Kc2gMapLayer(val label: String) {
  INTERACTIVE("Interactive KC2G"),
  MUF_SVG("MUF (3000km)"),
  FOF2_SVG("foF2 (NVIS)"),
  LOCAL_CONTOUR("Local MOF/LOF"),
}

enum class PathDistancePlan(val label: String, val note: String) {
  NVIS("NVIS (<400 km)", "Uses foF2 critical frequency"),
  REGIONAL("Regional (500–1500 km)", "Uses ~0.65× MUF(3000)"),
  DX("DX (3000+ km)", "Uses full MUF(3000)"),
}

@Composable
fun PropagationScreen(
  propagation: PropagationSnapshot,
  solarWeather: SolarWeatherData,
  gridSquare: String,
  timezoneId: String,
  onRefresh: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedLayer by remember { mutableStateOf(Kc2gMapLayer.INTERACTIVE) }
  var selectedPlanBand by remember { mutableStateOf(14.2) } // 20m default
  var selectedPath by remember { mutableStateOf(PathDistancePlan.DX) }

  val mapUrl =
    when (selectedLayer) {
      Kc2gMapLayer.INTERACTIVE -> "https://prop.kc2g.com/"
      Kc2gMapLayer.MUF_SVG -> "https://prop.kc2g.com/renders/current/mufd-normal-now.svg"
      Kc2gMapLayer.FOF2_SVG -> "https://prop.kc2g.com/renders/current/fof2-normal-now.svg"
      Kc2gMapLayer.LOCAL_CONTOUR ->
        "https://prop.kc2g.com/api/moflof.svg?grid=${gridSquare.lowercase()}&metric=mof_sp"
    }

  Column(modifier = modifier.fillMaxSize()) {
    Surface(
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "HF PROPAGATION (KC2G / NOAA)",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
            Text(
              text = "${propagation.allStationCount} active GIRO ionosondes · Grid $gridSquare",
              style = MonoMetricSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(
            onClick = onRefresh,
            modifier = Modifier.testTag("prop_refresh_button"),
          ) {
            Icon(Icons.Default.Refresh, contentDescription = "Refresh propagation data")
          }
        }
        SourceAttributionRow(metadata = propagation.kc2gMetadata, timezoneId = timezoneId)

        Spacer(modifier = Modifier.height(6.dp))
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Kc2gMapLayer.entries.forEach { layer ->
            FilterChip(
              selected = selectedLayer == layer,
              onClick = { selectedLayer = layer },
              label = { Text(layer.label) },
              modifier = Modifier.testTag("prop_layer_${layer.name}"),
            )
          }
        }
      }
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      item {
        SafeWebViewPanel(
          url = mapUrl,
          title = "prop.kc2g.com · ${selectedLayer.label}",
          modifier = Modifier.fillMaxWidth().height(340.dp),
          allowFullscreen = true,
          testTagPrefix = "kc2g_map",
        )
      }

      item {
        PropagationPlannerCard(
          nearest = propagation.nearestStation,
          solar = solarWeather,
          selectedBandMhz = selectedPlanBand,
          onSelectBandMhz = { selectedPlanBand = it },
          selectedPath = selectedPath,
          onSelectPath = { selectedPath = it },
        )
      }

      if (propagation.regionalStations.isNotEmpty()) {
        item {
          Text(
            text = "NEAREST GIRO IONOSONDE STATIONS TO $gridSquare",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        items(propagation.regionalStations, key = { it.code }) { station ->
          IonosondeStationCard(station)
        }
      }
    }
  }
}

@Composable
private fun PropagationPlannerCard(
  nearest: IonosondeStation?,
  solar: SolarWeatherData,
  selectedBandMhz: Double,
  onSelectBandMhz: (Double) -> Unit,
  selectedPath: PathDistancePlan,
  onSelectPath: (PathDistancePlan) -> Unit,
) {
  val bands =
    listOf(
      "80m" to 3.8,
      "40m" to 7.2,
      "30m" to 10.1,
      "20m" to 14.2,
      "17m" to 18.1,
      "15m" to 21.2,
      "12m" to 24.9,
      "10m" to 28.4,
    )

  TelemetryCard {
    Text(
      text = "PROPAGATION PLANNING TOOL",
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.primary,
    )
    Spacer(modifier = Modifier.height(6.dp))

    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      bands.forEach { (label, mhz) ->
        FilterChip(
          selected = selectedBandMhz == mhz,
          onClick = { onSelectBandMhz(mhz) },
          label = { Text(label) },
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      PathDistancePlan.entries.forEach { path ->
        FilterChip(
          selected = selectedPath == path,
          onClick = { onSelectPath(path) },
          label = { Text(path.label) },
        )
      }
    }

    Spacer(modifier = Modifier.height(6.dp))
    val muf = nearest?.mufdMhz
    val fof2 = nearest?.foF2Mhz
    val limitMhz =
      when (selectedPath) {
        PathDistancePlan.NVIS -> fof2
        PathDistancePlan.REGIONAL -> muf?.times(0.65)
        PathDistancePlan.DX -> muf
      }

    val (verdict, verdictColor) =
      when {
        limitMhz == null ->
          "Awaiting live ionosonde MUF/foF2 telemetry to evaluate $selectedBandMhz MHz." to
            SignalStale
        selectedBandMhz <= limitMhz * 0.85 ->
          "SUPPORTED · $selectedBandMhz MHz is well below measured limit (${"%.1f".format(limitMhz)} MHz from ${nearest?.code})." to
            SignalLive
        selectedBandMhz <= limitMhz * 1.05 ->
          "MARGINAL / MUF EDGE · $selectedBandMhz MHz is near measured limit (${"%.1f".format(limitMhz)} MHz)." to
            SignalTransmit
        else ->
          "ABOVE MUF · $selectedBandMhz MHz exceeds measured ${selectedPath.label} limit (${"%.1f".format(limitMhz)} MHz)." to
            SignalUnavailable
      }

    Text(
      text = verdict,
      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
      color = verdictColor,
    )
    Text(
      text =
        "${selectedPath.note} · Solar Flux: ${solar.solarFluxIndex?.let { "%.0f".format(it) } ?: "N/A"} · " +
          "Kp: ${solar.kpIndex?.let { "%.1f".format(it) } ?: "N/A"}",
      style = MonoMetricSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun IonosondeStationCard(station: IonosondeStation) {
  TelemetryCard {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "${station.name} (${station.code})",
          style = MaterialTheme.typography.titleSmall,
        )
        Text(
          text = "${station.distanceKm.toInt()} km · ${station.timeUtc ?: "Timestamp N/A"}",
          style = MonoMetricSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      station.confidence?.let { cs ->
        Text(
          text = "Conf $cs%",
          style = MonoMetricSmall,
          color = MaterialTheme.colorScheme.secondary,
        )
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "MUF: ${station.mufdMhz?.let { "%.2f".format(it) } ?: "—"} MHz",
        style = MonoMetricMedium,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = "foF2: ${station.foF2Mhz?.let { "%.2f".format(it) } ?: "—"} MHz",
        style = MonoMetricMedium,
      )
      Text(
        text = "hmF2: ${station.hmF2Km?.let { "%.0f".format(it) } ?: "—"} km",
        style = MonoMetricSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
