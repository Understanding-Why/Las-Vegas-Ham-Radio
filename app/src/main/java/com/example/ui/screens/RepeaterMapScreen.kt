package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.RepeaterBand
import com.example.data.model.RepeaterSite
import com.example.data.remote.SinCityScraperService
import com.example.ui.components.SafeWebViewPanel
import com.example.ui.components.TelemetryCard
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.SignalCached
import com.example.ui.theme.SignalLive
import com.example.ui.theme.SignalTransmit
import com.example.util.MaidenheadGeo
import kotlin.math.hypot

@Composable
fun RepeaterMapScreen(
  repeaters: List<RepeaterSite>,
  selectedRepeater: RepeaterSite?,
  userGridSquare: String,
  onSelectRepeater: (RepeaterSite?) -> Unit,
  modifier: Modifier = Modifier,
) {
  var useEmbeddedScrgMap by remember { mutableStateOf(false) }

  Column(modifier = modifier.fillMaxSize()) {
    Surface(
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "REPEATER MAP",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          )
          Text(
            text = "Southern Nevada Sites · Grid $userGridSquare",
            style = MonoMetricSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          FilterChip(
            selected = !useEmbeddedScrgMap,
            onClick = { useEmbeddedScrgMap = false },
            label = { Text("Site Map") },
            modifier = Modifier.testTag("map_mode_native"),
          )
          FilterChip(
            selected = useEmbeddedScrgMap,
            onClick = { useEmbeddedScrgMap = true },
            label = { Text("SCRG Map") },
            modifier = Modifier.testTag("map_mode_embedded"),
          )
        }
      }
    }

    if (useEmbeddedScrgMap) {
      SafeWebViewPanel(
        url = SinCityScraperService.MAP_PAGE_URL,
        title = "Sin City Repeater Group Map (lasvegashamradio.com)",
        modifier = Modifier.fillMaxSize().padding(8.dp),
        testTagPrefix = "scrg_map_webview",
      )
    } else {
      NativeRepeaterMap(
        repeaters = repeaters,
        selectedRepeater = selectedRepeater,
        userGridSquare = userGridSquare,
        onSelectRepeater = onSelectRepeater,
        modifier = Modifier.fillMaxSize(),
      )
    }
  }
}

@Composable
private fun NativeRepeaterMap(
  repeaters: List<RepeaterSite>,
  selectedRepeater: RepeaterSite?,
  userGridSquare: String,
  onSelectRepeater: (RepeaterSite?) -> Unit,
  modifier: Modifier = Modifier,
) {
  var zoom by remember { mutableFloatStateOf(1f) }
  var pan by remember { mutableStateOf(Offset.Zero) }
  val textMeasurer: TextMeasurer = rememberTextMeasurer()
  val userLoc = remember(userGridSquare) { MaidenheadGeo.toLatLon(userGridSquare) }

  // Center map around Las Vegas Valley (36.15 N, -115.25 W)
  val centerLat = 36.15
  val centerLon = -115.25
  val primaryColor = MaterialTheme.colorScheme.primary
  val onSurfaceColor = MaterialTheme.colorScheme.onSurface
  val outlineColor = MaterialTheme.colorScheme.outlineVariant
  val surfaceColor = MaterialTheme.colorScheme.surface
  val bgColor = MaterialTheme.colorScheme.background

  Box(modifier = modifier.fillMaxSize()) {
    Canvas(
      modifier =
        Modifier.fillMaxSize()
          .testTag("repeater_native_map_canvas")
          .pointerInput(Unit) {
            detectTransformGestures { _, panDelta, zoomDelta, _ ->
              zoom = (zoom * zoomDelta).coerceIn(0.6f, 4.5f)
              pan += panDelta
            }
          }
          .pointerInput(repeaters, zoom, pan) {
            detectTapGestures { tapOffset ->
              val w = size.width.toFloat()
              val h = size.height.toFloat()
              val baseScale = minOf(w, h) * 1.15f
              val hit =
                repeaters.minByOrNull { site ->
                  val sx =
                    w / 2f + ((site.longitude - centerLon).toFloat() * baseScale * zoom) + pan.x
                  val sy =
                    h / 2f - ((site.latitude - centerLat).toFloat() * baseScale * 1.25f * zoom) +
                      pan.y
                  hypot(tapOffset.x - sx, tapOffset.y - sy)
                }
              if (hit != null) {
                val sx =
                  w / 2f + ((hit.longitude - centerLon).toFloat() * baseScale * zoom) + pan.x
                val sy =
                  h / 2f - ((hit.latitude - centerLat).toFloat() * baseScale * 1.25f * zoom) +
                    pan.y
                if (hypot(tapOffset.x - sx, tapOffset.y - sy) < 64f) {
                  onSelectRepeater(hit)
                }
              }
            }
          }
    ) {
      drawRect(color = bgColor)
      val w = size.width
      val h = size.height
      val baseScale = minOf(w, h) * 1.15f

      fun project(lat: Double, lon: Double): Offset {
        val x = w / 2f + ((lon - centerLon).toFloat() * baseScale * zoom) + pan.x
        val y = h / 2f - ((lat - centerLat).toFloat() * baseScale * 1.25f * zoom) + pan.y
        return Offset(x, y)
      }

      // Draw range grid lines (0.1 deg steps)
      for (dLat in -4..4) {
        val y = project(centerLat + dLat * 0.1, centerLon).y
        drawLine(color = outlineColor.copy(alpha = 0.45f), start = Offset(0f, y), end = Offset(w, y), strokeWidth = 1f)
      }
      for (dLon in -4..4) {
        val x = project(centerLat, centerLon + dLon * 0.1).x
        drawLine(color = outlineColor.copy(alpha = 0.45f), start = Offset(x, 0f), end = Offset(x, h), strokeWidth = 1f)
      }

      // Draw operator QTH marker & 15km / 30km range rings
      val userPx = project(userLoc.latitude, userLoc.longitude)
      val ring15KmPx = (0.135f * baseScale * zoom)
      val ring30KmPx = (0.27f * baseScale * zoom)
      drawCircle(
        color = primaryColor.copy(alpha = 0.28f),
        radius = ring15KmPx,
        center = userPx,
        style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))),
      )
      drawCircle(
        color = primaryColor.copy(alpha = 0.18f),
        radius = ring30KmPx,
        center = userPx,
        style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))),
      )
      drawCircle(color = SignalCached, radius = 8f, center = userPx)
      drawText(
        textMeasurer = textMeasurer,
        text = "QTH $userGridSquare",
        topLeft = Offset(userPx.x + 10f, userPx.y - 10f),
        style = TextStyle(color = SignalCached, fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
      )

      // Draw repeater markers
      repeaters.forEach { site ->
        val pos = project(site.latitude, site.longitude)
        val isSelected = selectedRepeater?.id == site.id
        val markerColor =
          when {
            isSelected -> SignalTransmit
            site.band == RepeaterBand.VHF_2M -> SignalCached
            else -> SignalLive
          }
        if (isSelected) {
          drawCircle(
            color = SignalTransmit.copy(alpha = 0.25f),
            radius = 28f,
            center = pos,
          )
        }
        drawCircle(color = surfaceColor, radius = 14f, center = pos)
        drawCircle(color = markerColor, radius = 10f, center = pos)

        val label = "${"%.3f".format(site.outputFreqMhz)} ${site.siteName.substringBefore(" (")}"
        drawText(
          textMeasurer = textMeasurer,
          text = label,
          topLeft = Offset(pos.x + 16f, pos.y - 10f),
          style =
            TextStyle(
              color = onSurfaceColor,
              fontSize = 11.sp,
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            ),
        )
      }
    }

    // Zoom & Reset Controls
    Surface(
      modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Column {
        IconButton(
          onClick = { zoom = (zoom * 1.25f).coerceAtMost(4.5f) },
          modifier = Modifier.testTag("map_zoom_in_button"),
        ) {
          Icon(Icons.Default.Add, contentDescription = "Zoom in")
        }
        IconButton(
          onClick = { zoom = (zoom / 1.25f).coerceAtLeast(0.6f) },
          modifier = Modifier.testTag("map_zoom_out_button"),
        ) {
          Icon(Icons.Default.Remove, contentDescription = "Zoom out")
        }
        IconButton(
          onClick = {
            zoom = 1f
            pan = Offset.Zero
          },
          modifier = Modifier.testTag("map_reset_button"),
        ) {
          Icon(Icons.Default.MyLocation, contentDescription = "Reset map view")
        }
      }
    }

    // Selected site bottom overlay
    if (selectedRepeater != null) {
      val distKm =
        MaidenheadGeo.haversineKm(
          userLoc.latitude,
          userLoc.longitude,
          selectedRepeater.latitude,
          selectedRepeater.longitude,
        )
      TelemetryCard(
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .padding(12.dp)
            .testTag("map_selected_site_card"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "${"%.4f".format(selectedRepeater.outputFreqMhz)} MHz (${selectedRepeater.offsetMhz})",
              style = MonoMetricMedium.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = "${selectedRepeater.siteName} · ${selectedRepeater.callsign}",
              style = MaterialTheme.typography.titleSmall,
            )
          }
          IconButton(onClick = { onSelectRepeater(null) }) {
            Icon(Icons.Default.Close, contentDescription = "Close site panel")
          }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text =
            buildString {
              append("Input ${"%.4f".format(selectedRepeater.inputFreqMhz)}")
              selectedRepeater.ctcssTxHz?.let { append(" · PL $it") }
              selectedRepeater.p25Nac?.let { append(" · NAC $it") }
              selectedRepeater.allstarNode?.let { append(" · ASL $it") }
            },
          style = MonoMetricSmall,
        )
        Text(
          text =
            "Modes: ${selectedRepeater.modes.joinToString(", ") { it.label }} · " +
              "Dist from $userGridSquare: ${"%.1f".format(distKm)} km" +
              (selectedRepeater.elevationFt?.let { " · Elev $it ft" } ?: ""),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "Access: ${selectedRepeater.accessRestrictions}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      Surface(
        modifier = Modifier.align(Alignment.BottomStart).padding(12.dp),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Text(
          text = "Pinch/drag to pan & zoom · Tap any site marker for technical specs",
          style = MaterialTheme.typography.bodySmall,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
      }
    }
  }
}
