package com.example.ui.screens

import android.text.format.DateUtils
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.ScanRecordEntity
import com.example.data.model.UrlVerdict
import com.example.ui.components.ScanHistoryItemCard
import com.example.ui.components.SharedShellHeader
import com.example.ui.theme.UrlGuardTheme

private enum class DateRangeFilter(val label: String) {
  ALL_TIME("All time"),
  TODAY("Today"),
  LAST_7_DAYS("Last 7 days"),
}

@Composable
fun ScanHistoryScreen(
  scans: List<ScanRecordEntity>,
  onOpenScanResult: (Long) -> Unit,
  onDeleteScan: (Long) -> Unit,
  onClearAll: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedVerdict by remember { mutableStateOf<UrlVerdict?>(null) }
  var dateFilter by remember { mutableStateOf(DateRangeFilter.ALL_TIME) }
  var showClearConfirm by remember { mutableStateOf(false) }

  val filteredScans =
    remember(scans, searchQuery, selectedVerdict, dateFilter) {
      val now = System.currentTimeMillis()
      scans.filter { record ->
        val matchesQuery =
          searchQuery.isBlank() ||
            record.displayHost.contains(searchQuery, ignoreCase = true) ||
            record.originalUrl.contains(searchQuery, ignoreCase = true)
        val matchesVerdict = selectedVerdict == null || record.verdict == selectedVerdict
        val matchesDate =
          when (dateFilter) {
            DateRangeFilter.ALL_TIME -> true
            DateRangeFilter.TODAY -> DateUtils.isToday(record.timestampMillis)
            DateRangeFilter.LAST_7_DAYS -> now - record.timestampMillis <= 7L * 86_400_000L
          }
        matchesQuery && matchesVerdict && matchesDate
      }
    }

  if (showClearConfirm) {
    AlertDialog(
      onDismissRequest = { showClearConfirm = false },
      containerColor = UrlGuardTheme.extendedColors.surfaceContainer,
      title = {
        Text(
          text = "Clear Scan History?",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      },
      text = {
        Text(
          text = "All local URL scan records will be permanently removed from this device.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showClearConfirm = false
            onClearAll()
          }
        ) {
          Text("Clear All", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearConfirm = false }) {
          Text("Cancel", color = MaterialTheme.colorScheme.primary)
        }
      },
    )
  }

  Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
    SharedShellHeader(
      title = "Scan History",
      subtitle = "Local scan log & verdicts",
      trailingContent = {
        Surface(
          color = UrlGuardTheme.extendedColors.surfaceContainer,
          shape = CircleShape,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier =
            Modifier.clip(CircleShape)
              .clickable(enabled = scans.isNotEmpty()) { showClearConfirm = true }
              .testTag("history_clear_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.DeleteSweep,
              contentDescription = "Clear history",
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "Clear",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.error,
            )
          }
        }
      },
    )

    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Search & Date Filter Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = {
            Text(
              text = "Search domain or URL...",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          },
          leadingIcon = {
            Icon(
              imageVector = Icons.Filled.Search,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          },
          singleLine = true,
          textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
          shape = RoundedCornerShape(12.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedContainerColor = UrlGuardTheme.extendedColors.surfaceContainerLow,
              unfocusedContainerColor = UrlGuardTheme.extendedColors.surfaceContainerLow,
              focusedBorderColor = MaterialTheme.colorScheme.primary,
              unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            ),
          modifier = Modifier.weight(1f).testTag("history_search_input"),
        )

        Surface(
          color =
            if (dateFilter == DateRangeFilter.ALL_TIME) UrlGuardTheme.extendedColors.surfaceContainer
            else MaterialTheme.colorScheme.primaryContainer,
          shape = RoundedCornerShape(12.dp),
          border =
            BorderStroke(
              1.dp,
              if (dateFilter == DateRangeFilter.ALL_TIME) MaterialTheme.colorScheme.outline
              else MaterialTheme.colorScheme.primary,
            ),
          modifier =
            Modifier.size(52.dp)
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(12.dp))
              .clickable {
                dateFilter =
                  when (dateFilter) {
                    DateRangeFilter.ALL_TIME -> DateRangeFilter.TODAY
                    DateRangeFilter.TODAY -> DateRangeFilter.LAST_7_DAYS
                    DateRangeFilter.LAST_7_DAYS -> DateRangeFilter.ALL_TIME
                  }
              }
              .testTag("history_date_filter_button"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.CalendarToday,
              contentDescription = "Filter by date: ${dateFilter.label}",
              tint =
                if (dateFilter == DateRangeFilter.ALL_TIME) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      if (dateFilter != DateRangeFilter.ALL_TIME) {
        Text(
          text = "Showing: ${dateFilter.label}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
        )
      }

      // Verdict Filter Chips
      val chipOptions: List<Pair<String, UrlVerdict?>> =
        listOf(
          "All" to null,
          "Safe" to UrlVerdict.SAFE,
          "Suspicious" to UrlVerdict.SUSPICIOUS,
          "Dangerous" to UrlVerdict.DANGEROUS,
          "Unknown" to UrlVerdict.UNKNOWN,
        )

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        chipOptions.forEach { (label, verdict) ->
          val active = selectedVerdict == verdict
          Surface(
            color =
              if (active) MaterialTheme.colorScheme.primary
              else UrlGuardTheme.extendedColors.surfaceContainer,
            shape = CircleShape,
            border =
              if (active) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier =
              Modifier.clip(CircleShape)
                .clickable { selectedVerdict = verdict }
                .testTag("history_chip_${label.lowercase()}"),
          ) {
            Text(
              text = label,
              style = MaterialTheme.typography.labelSmall,
              color =
                if (active) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            )
          }
        }
      }

      if (filteredScans.isEmpty()) {
        Box(
          modifier = Modifier.fillMaxSize().padding(24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.History,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(44.dp),
            )
            Text(
              text = "No matching scans",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Scan a URL or clear your active filters to view local inspection verdicts.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(bottom = 16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(filteredScans, key = { it.id }) { record ->
            ScanHistoryItemCard(
              record = record,
              onClick = { onOpenScanResult(record.id) },
              onDelete = { onDeleteScan(record.id) },
            )
          }
        }
      }
    }
  }
}
