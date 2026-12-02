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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.model.ClubResourceSection
import com.example.data.remote.AllStarService
import com.example.data.remote.SinCityScraperService
import com.example.ui.components.SourceAttributionRow
import com.example.ui.components.TelemetryCard
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.MonoMetricSmall

enum class ResourceCategory(val label: String) {
  ALL("All"),
  NEWS("News"),
  NETS("Nets"),
  EVENTS("Events"),
  STATUS("Status"),
  TECHNICAL("Technical"),
  LOGBOOK("Logbook"),
  MEMBERSHIP("Membership"),
}

@Composable
fun ClubResourcesScreen(
  resources: ClubResourceSection,
  timezoneId: String,
  onRefresh: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var selectedCategory by remember { mutableStateOf(ResourceCategory.ALL) }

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
              text = "SIN CITY REPEATER GROUP",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
            Text(
              text = "W7RPT · lasvegashamradio.com",
              style = MonoMetricSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          IconButton(
            onClick = onRefresh,
            modifier = Modifier.testTag("resources_refresh_button"),
          ) {
            Icon(Icons.Default.Refresh, contentDescription = "Sync club resources")
          }
        }

        SourceAttributionRow(metadata = resources.metadata, timezoneId = timezoneId)
        Spacer(modifier = Modifier.height(6.dp))

        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          ResourceCategory.entries.forEach { cat ->
            FilterChip(
              selected = selectedCategory == cat,
              onClick = { selectedCategory = cat },
              label = { Text(cat.label) },
              modifier = Modifier.testTag("resources_cat_${cat.name}"),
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
      if (selectedCategory == ResourceCategory.ALL || selectedCategory == ResourceCategory.NEWS) {
        item { SectionHeader("CLUB NEWS & ANNOUNCEMENTS") }
        items(resources.news, key = { "news_${it.id}" }) { news ->
          TelemetryCard(modifier = Modifier.clickable { openExternalUrl(context, news.url) }) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = news.title,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
              )
              Text(
                text = news.publishedDate,
                style = MonoMetricSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = news.excerpt,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      if (selectedCategory == ResourceCategory.ALL || selectedCategory == ResourceCategory.NETS) {
        item { SectionHeader("NET SCHEDULES") }
        items(resources.nets, key = { "net_${it.id}" }) { net ->
          TelemetryCard {
            Text(text = net.name, style = MaterialTheme.typography.titleSmall)
            Text(
              text = "${net.recurrenceLabel} · ${net.frequencyOrVenue} · ${net.mode}",
              style = MonoMetricSmall,
              color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = net.description, style = MaterialTheme.typography.bodySmall)
          }
        }
      }

      if (selectedCategory == ResourceCategory.ALL || selectedCategory == ResourceCategory.EVENTS) {
        item { SectionHeader("EVENTS CALENDAR") }
        items(resources.events, key = { "evt_${it.id}" }) { evt ->
          TelemetryCard(modifier = Modifier.clickable { openExternalUrl(context, evt.url) }) {
            Text(text = evt.title, style = MaterialTheme.typography.titleSmall)
            Text(
              text = "${evt.scheduleText} · ${evt.locationOrPlatform}",
              style = MonoMetricSmall,
              color = MaterialTheme.colorScheme.secondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = evt.description, style = MaterialTheme.typography.bodySmall)
          }
        }
      }

      if (selectedCategory == ResourceCategory.ALL || selectedCategory == ResourceCategory.STATUS) {
        item { SectionHeader("REPEATER STATUS") }
        item {
          TelemetryCard {
            Text(text = resources.repeaterStatusSummary, style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Button(onClick = { openExternalUrl(context, AllStarService.W7RPT_URL) }) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("W7RPT Live Portal")
              }
              OutlinedButton(onClick = { openExternalUrl(context, resources.repeaterStatusUrl) }) {
                Text("SCRG Status")
              }
            }
          }
        }
      }

      if (selectedCategory == ResourceCategory.ALL || selectedCategory == ResourceCategory.TECHNICAL) {
        item { SectionHeader("TECHNICAL RESOURCES") }
        items(resources.technicalGuides, key = { "tech_${it.url}_${it.title}" }) { guide ->
          TelemetryCard(modifier = Modifier.clickable { openExternalUrl(context, guide.url) }) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(text = guide.title, style = MaterialTheme.typography.titleSmall)
                Text(
                  text = guide.subtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Icon(
                Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = "Open resource",
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }

      if (selectedCategory == ResourceCategory.ALL || selectedCategory == ResourceCategory.LOGBOOK) {
        item { SectionHeader("W7RPT LOGBOOK") }
        item {
          TelemetryCard {
            Text(text = resources.logbookInfo, style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(onClick = { openExternalUrl(context, resources.logbookUrl) }) {
              Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Open W7RPT Logbook")
            }
          }
        }
      }

      if (selectedCategory == ResourceCategory.ALL || selectedCategory == ResourceCategory.MEMBERSHIP) {
        item { SectionHeader("MEMBERSHIP INFORMATION") }
        item {
          TelemetryCard {
            Text(text = resources.membershipInfo, style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Button(onClick = { openExternalUrl(context, resources.membershipUrl) }) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Membership Info")
              }
              OutlinedButton(onClick = { openExternalUrl(context, SinCityScraperService.BASE_URL) }) {
                Text("SCRG Home")
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SectionHeader(title: String) {
  Text(
    text = title,
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.primary,
    modifier = Modifier.padding(top = 2.dp),
  )
}
