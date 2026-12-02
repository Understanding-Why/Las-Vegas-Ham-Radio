package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.example.data.model.FeedMetadata
import com.example.data.model.OperatingMode
import com.example.data.model.RepeaterBand
import com.example.data.model.RepeaterSite
import com.example.ui.RepeaterFilterState
import com.example.ui.components.SourceAttributionRow
import com.example.ui.components.TelemetryCard
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.SignalStale

@Composable
fun RepeaterDirectoryScreen(
  repeaters: List<RepeaterSite>,
  allRepeaters: List<RepeaterSite>,
  filterState: RepeaterFilterState,
  metadata: FeedMetadata,
  timezoneId: String,
  onSearchChange: (String) -> Unit,
  onBandSelect: (RepeaterBand) -> Unit,
  onModeSelect: (OperatingMode) -> Unit,
  onLocationSelect: (String) -> Unit,
  onToggleFavoritesOnly: () -> Unit,
  onToggleFavorite: (RepeaterSite) -> Unit,
  onRefresh: () -> Unit,
  onOpenOnMap: (RepeaterSite) -> Unit,
  modifier: Modifier = Modifier,
) {
  var detailSite by remember { mutableStateOf<RepeaterSite?>(null) }
  val locations =
    remember(allRepeaters) {
      listOf("All Locations") + allRepeaters.map { it.locationArea }.distinct().sorted()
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
              text = "REPEATER DIRECTORY",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
            Text(
              text = "${repeaters.size} of ${allRepeaters.size} Sin City Repeater Group systems",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(
            onClick = onRefresh,
            modifier = Modifier.testTag("repeaters_refresh_button"),
          ) {
            Icon(Icons.Default.Refresh, contentDescription = "Sync repeater directory")
          }
        }

        SourceAttributionRow(metadata = metadata, timezoneId = timezoneId)
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
          value = filterState.searchQuery,
          onValueChange = onSearchChange,
          modifier = Modifier.fillMaxWidth().testTag("repeaters_search_input"),
          singleLine = true,
          placeholder = { Text("Filter by freq, site, callsign, NAC, AllStar…") },
          leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
          trailingIcon = {
            if (filterState.searchQuery.isNotEmpty()) {
              IconButton(onClick = { onSearchChange("") }) {
                Icon(Icons.Default.Clear, contentDescription = "Clear filter")
              }
            }
          },
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Band & Favorites filter row
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          FilterChip(
            selected = filterState.favoritesOnly,
            onClick = onToggleFavoritesOnly,
            label = { Text("Favorites") },
            leadingIcon = {
              Icon(
                imageVector =
                  if (filterState.favoritesOnly) Icons.Filled.Star else Icons.Outlined.StarBorder,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            modifier = Modifier.testTag("filter_favorites_chip"),
          )
          RepeaterBand.entries.forEach { band ->
            FilterChip(
              selected = filterState.selectedBand == band,
              onClick = { onBandSelect(band) },
              label = { Text(band.label) },
              modifier = Modifier.testTag("filter_band_${band.name}"),
            )
          }
        }

        // Mode filter row
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          OperatingMode.entries.forEach { mode ->
            FilterChip(
              selected = filterState.selectedMode == mode,
              onClick = { onModeSelect(mode) },
              label = { Text(mode.label) },
              modifier = Modifier.testTag("filter_mode_${mode.name}"),
            )
          }
        }

        // Location filter row
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          locations.forEach { loc ->
            FilterChip(
              selected = filterState.selectedLocation == loc,
              onClick = { onLocationSelect(loc) },
              label = { Text(loc) },
            )
          }
        }
      }
    }

    if (repeaters.isEmpty()) {
      Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Text("No repeaters match current filters", style = MaterialTheme.typography.titleSmall)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Try clearing band, mode, location, or favorites filters.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(repeaters, key = { it.id }) { site ->
          RepeaterCard(
            site = site,
            onToggleFavorite = { onToggleFavorite(site) },
            onSelect = { detailSite = site },
            onOpenOnMap = { onOpenOnMap(site) },
          )
        }
      }
    }
  }

  detailSite?.let { site ->
    RepeaterDetailDialog(
      site = site,
      onOpenOnMap = {
        detailSite = null
        onOpenOnMap(site)
      },
      onDismiss = { detailSite = null },
    )
  }
}

@Composable
private fun RepeaterCard(
  site: RepeaterSite,
  onToggleFavorite: () -> Unit,
  onSelect: () -> Unit,
  onOpenOnMap: () -> Unit,
) {
  TelemetryCard(modifier = Modifier.clickable(onClick = onSelect).testTag("repeater_card_${site.id}")) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = "${"%.4f".format(site.outputFreqMhz)} MHz",
            style = MonoMetricMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "(${site.offsetMhz})",
            style = MonoMetricSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          text = "${site.siteName} · ${site.callsign}",
          style = MaterialTheme.typography.titleSmall,
        )
      }
      IconButton(
        onClick = onToggleFavorite,
        modifier = Modifier.testTag("repeater_fav_${site.id}"),
      ) {
        Icon(
          imageVector = if (site.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
          contentDescription = if (site.isFavorite) "Remove favorite" else "Save favorite",
          tint = if (site.isFavorite) SignalStale else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    Spacer(modifier = Modifier.height(4.dp))
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      SpecTag("IN ${"%.4f".format(site.inputFreqMhz)}")
      site.ctcssTxHz?.let { SpecTag("PL $it") }
      site.p25Nac?.let { SpecTag("NAC $it") }
      site.allstarNode?.let { SpecTag("ASL $it") }
      site.echolinkNode?.let { SpecTag("Echo $it") }
    }

    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = "Modes: ${site.modes.joinToString(" / ") { it.label }} · ${site.locationArea}",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      text = "Access: ${site.accessRestrictions}",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Row(
      modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
      horizontalArrangement = Arrangement.End,
    ) {
      TextButton(onClick = onOpenOnMap, modifier = Modifier.testTag("repeater_map_btn_${site.id}")) {
        Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("View on Map", style = MaterialTheme.typography.labelMedium)
      }
    }
  }
}

@Composable
private fun SpecTag(text: String) {
  Surface(
    shape = MaterialTheme.shapes.small,
    color = MaterialTheme.colorScheme.surfaceVariant,
  ) {
    Text(
      text = text,
      style = MonoMetricSmall,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    )
  }
}

@Composable
private fun RepeaterDetailDialog(
  site: RepeaterSite,
  onOpenOnMap: () -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("${site.siteName} (${site.callsign})") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Output: ${"%.4f".format(site.outputFreqMhz)} MHz", style = MonoMetricMedium)
        Text("Input: ${"%.4f".format(site.inputFreqMhz)} MHz (${site.offsetMhz})", style = MonoMetricSmall)
        site.ctcssTxHz?.let { Text("TX CTCSS: $it", style = MonoMetricSmall) }
        site.ctcssRxHz?.let { Text("RX CTCSS: $it", style = MonoMetricSmall) }
        site.p25Nac?.let { Text("P25 NAC: $it", style = MonoMetricSmall) }
        site.allstarNode?.let { Text("AllStarLink Node: $it", style = MonoMetricSmall) }
        site.echolinkNode?.let { Text("EchoLink Node: $it", style = MonoMetricSmall) }
        HorizontalDivider()
        Text("Location: ${site.locationArea}", style = MaterialTheme.typography.bodySmall)
        site.elevationFt?.let { Text("Elevation: $it ft", style = MaterialTheme.typography.bodySmall) }
        Text("Coordinates: ${"%.4f".format(site.latitude)}, ${"%.4f".format(site.longitude)}", style = MonoMetricSmall)
        Text("Access: ${site.accessRestrictions}", style = MaterialTheme.typography.bodySmall)
        Text(site.notes, style = MaterialTheme.typography.bodySmall)
      }
    },
    confirmButton = {
      Button(onClick = onOpenOnMap) { Text("Show on Map") }
    },
    dismissButton = {
      Row {
        OutlinedButton(onClick = { openExternalUrl(context, site.sourceUrl) }) {
          Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("SCRG")
        }
        Spacer(modifier = Modifier.width(6.dp))
        TextButton(onClick = onDismiss) { Text("Close") }
      }
    },
  )
}
