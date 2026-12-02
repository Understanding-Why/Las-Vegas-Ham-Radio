package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.data.model.DashboardSection
import com.example.data.model.OperatorSettings
import com.example.data.model.ThemeMode
import com.example.ui.theme.MonoMetricMedium

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardCustomizeSheet(
  currentSettings: OperatorSettings,
  onSave: (String, String, String, ThemeMode, List<DashboardSection>) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var callsign by remember(currentSettings) { mutableStateOf(currentSettings.callsign) }
  var gridSquare by remember(currentSettings) { mutableStateOf(currentSettings.gridSquare) }
  var timezoneId by remember(currentSettings) { mutableStateOf(currentSettings.timezoneId) }
  var themeMode by remember(currentSettings) { mutableStateOf(currentSettings.themeMode) }

  val orderedSections = remember(currentSettings) {
    mutableStateListOf<DashboardSection>().apply {
      addAll(currentSettings.visibleSections)
      DashboardSection.entries.forEach { if (!contains(it)) add(it) }
    }
  }
  val enabledSet = remember(currentSettings) {
    mutableStateListOf<DashboardSection>().apply { addAll(currentSettings.visibleSections) }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "Customize Station & Dashboard",
        style = MaterialTheme.typography.titleMedium,
      )

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = callsign,
          onValueChange = { callsign = it.uppercase().filter { ch -> ch.isLetterOrDigit() || ch == '/' } },
          label = { Text("Operator Callsign") },
          textStyle = MonoMetricMedium,
          singleLine = true,
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
          modifier = Modifier.weight(1f).testTag("settings_callsign_input"),
        )
        OutlinedTextField(
          value = gridSquare,
          onValueChange = { gridSquare = it.uppercase().take(6) },
          label = { Text("Grid Square") },
          textStyle = MonoMetricMedium,
          singleLine = true,
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
          modifier = Modifier.weight(1f).testTag("settings_grid_input"),
        )
      }

      OutlinedTextField(
        value = timezoneId,
        onValueChange = { timezoneId = it },
        label = { Text("Local Timezone ID") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("settings_timezone_input"),
      )

      Text(text = "Theme", style = MaterialTheme.typography.titleSmall)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ThemeMode.entries.forEach { mode ->
          FilterChip(
            selected = themeMode == mode,
            onClick = { themeMode = mode },
            label = { Text(mode.label) },
            modifier = Modifier.testTag("theme_chip_${mode.name}"),
          )
        }
      }

      HorizontalDivider()
      Text(text = "Dashboard Sections & Order", style = MaterialTheme.typography.titleSmall)

      orderedSections.forEachIndexed { index, section ->
        val isChecked = enabledSet.contains(section)
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Checkbox(
            checked = isChecked,
            onCheckedChange = { checked ->
              if (checked && !enabledSet.contains(section)) enabledSet.add(section)
              else if (!checked && enabledSet.size > 1) enabledSet.remove(section)
            },
            modifier = Modifier.testTag("section_toggle_${section.key}"),
          )
          Text(
            text = section.title,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
          )
          IconButton(
            onClick = {
              if (index > 0) {
                val item = orderedSections.removeAt(index)
                orderedSections.add(index - 1, item)
              }
            },
            enabled = index > 0,
          ) {
            Icon(Icons.Default.ArrowUpward, contentDescription = "Move up")
          }
          IconButton(
            onClick = {
              if (index < orderedSections.lastIndex) {
                val item = orderedSections.removeAt(index)
                orderedSections.add(index + 1, item)
              }
            },
            enabled = index < orderedSections.lastIndex,
          ) {
            Icon(Icons.Default.ArrowDownward, contentDescription = "Move down")
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
        horizontalArrangement = Arrangement.End,
      ) {
        OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        Spacer(modifier = Modifier.width(8.dp))
        Button(
          onClick = {
            val finalSections = orderedSections.filter { enabledSet.contains(it) }
            onSave(callsign, gridSquare, timezoneId, themeMode, finalSections)
            onDismiss()
          },
          modifier = Modifier.testTag("settings_save_button"),
        ) {
          Text("Apply")
        }
      }
      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}
