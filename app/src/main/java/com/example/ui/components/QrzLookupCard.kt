package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.data.model.QrzLookupResult
import com.example.data.model.RecentCallsignItem
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall

@Composable
fun QrzLookupCard(
  query: String,
  onQueryChange: (String) -> Unit,
  onSearch: () -> Unit,
  recentSearches: List<RecentCallsignItem>,
  onSelectRecent: (String) -> Unit,
  onClearRecent: () -> Unit,
  isLoading: Boolean,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current

  TelemetryCard(modifier = modifier) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "QRZ CALLSIGN LOOKUP",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = "qrz.com",
        style = MonoMetricSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    Spacer(modifier = Modifier.height(8.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.weight(1f).testTag("qrz_callsign_input"),
        singleLine = true,
        placeholder = { Text("Enter callsign (e.g. W7RPT)") },
        textStyle = MonoMetricMedium,
        leadingIcon = {
          Icon(
            imageVector = Icons.Default.Search,
            contentDescription = "Search callsign",
          )
        },
        trailingIcon = {
          if (query.isNotEmpty()) {
            IconButton(
              onClick = { onQueryChange("") },
              modifier = Modifier.testTag("qrz_clear_input_button"),
            ) {
              Icon(Icons.Default.Clear, contentDescription = "Clear callsign")
            }
          }
        },
        keyboardOptions =
          KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            imeAction = ImeAction.Search,
          ),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
      )

      Spacer(modifier = Modifier.width(8.dp))

      Button(
        onClick = onSearch,
        enabled = query.isNotBlank() && !isLoading,
        modifier = Modifier.height(52.dp).testTag("qrz_lookup_button"),
      ) {
        if (isLoading) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
        } else {
          Text("Lookup")
        }
      }
    }

    if (recentSearches.isNotEmpty()) {
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Recent Searches",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(
          onClick = onClearRecent,
          modifier = Modifier.testTag("qrz_clear_recent_button"),
        ) {
          Text("Clear", style = MaterialTheme.typography.bodySmall)
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        recentSearches.forEach { recent ->
          AssistChip(
            onClick = { onSelectRecent(recent.callsign) },
            label = {
              Text(
                text = recent.callsign,
                style = MonoMetricSmall.copy(fontWeight = FontWeight.SemiBold),
              )
            },
            modifier = Modifier.testTag("qrz_recent_${recent.callsign}"),
          )
        }
      }
    }

    if (query.isNotBlank()) {
      Spacer(modifier = Modifier.height(6.dp))
      OutlinedButton(
        onClick = { openExternalUrl(context, "https://www.qrz.com/db/${query.uppercase().trim()}") },
        modifier = Modifier.fillMaxWidth().testTag("qrz_open_page_direct_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.OpenInNew,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text("Open QRZ.com/db/${query.uppercase().trim()}")
      }
    }
  }
}

@Composable
fun QrzResultDialog(
  result: QrzLookupResult,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = result.callsign,
          style = MonoMetricMedium.copy(fontWeight = FontWeight.Bold),
        )
        result.licenseClass?.let { cls ->
          Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
          ) {
            Text(
              text = cls,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = result.statusMessage,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        result.fullName?.let {
          Text("Name: $it", style = MaterialTheme.typography.bodyMedium)
        }
        result.cityState?.let {
          Text("QTH: $it", style = MaterialTheme.typography.bodyMedium)
        }
        result.country?.let {
          Text("Country: $it", style = MaterialTheme.typography.bodyMedium)
        }
        result.gridSquare?.let {
          Text("Grid: $it", style = MonoMetricSmall)
        }
        result.email?.let {
          Text("Email: $it", style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { openExternalUrl(context, result.profileUrl) },
        modifier = Modifier.testTag("qrz_dialog_open_web_button"),
      ) {
        Icon(
          Icons.AutoMirrored.Filled.OpenInNew,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text("Open QRZ Page")
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("qrz_dialog_close_button"),
      ) {
        Text("Close")
      }
    },
  )
}
