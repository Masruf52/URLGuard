package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.UrlVerdict
import com.example.ui.SecurityActivitySummary
import com.example.ui.components.ContextualBackHeader
import com.example.ui.components.formatRelativeTimestamp
import com.example.ui.theme.UrlGuardMonoMedium
import com.example.ui.theme.UrlGuardMonoSmall
import com.example.ui.theme.UrlGuardTheme

@Composable
fun SecurityActivityScreen(
  summary: SecurityActivitySummary,
  onBack: () -> Unit,
  onOpenScanResult: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.surface)
        .navigationBarsPadding()
  ) {
    ContextualBackHeader(
      title = "Security Activity",
      onBack = onBack,
      trailingContent = {
        Text(
          text = "THIS WEEK",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
        )
      },
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Weekly Summary 2-Col Grid
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            color = UrlGuardTheme.extendedColors.surfaceContainer,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.weight(1f),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = "Weekly Scans",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = summary.weeklyScans.toString(),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "Last 7 days",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }

          Surface(
            color = UrlGuardTheme.extendedColors.surfaceContainer,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.weight(1f),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = "Threats Blocked",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = summary.threatsBlocked.toString(),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.error,
              )
              Text(
                text = "${summary.phishingCount} Phishing · ${summary.malwareCount} Malware",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      // Daily Scanning Activity Bar Chart
      item {
        Surface(
          color = UrlGuardTheme.extendedColors.surfaceContainer,
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "Daily Scanning Activity",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )

            val maxCount = (summary.dailyBars.maxOfOrNull { it.totalCount } ?: 1).coerceAtLeast(1)
            Row(
              modifier = Modifier.fillMaxWidth().height(128.dp).padding(top = 12.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.Bottom,
            ) {
              summary.dailyBars.forEach { bar ->
                val heightFraction =
                  if (bar.totalCount == 0) 0.12f
                  else (bar.totalCount.toFloat() / maxCount.toFloat()).coerceIn(0.22f, 1f)
                val barColor =
                  when {
                    bar.hasThreat -> MaterialTheme.colorScheme.error
                    bar.totalCount == 0 -> UrlGuardTheme.extendedColors.surfaceContainerHigh
                    else -> MaterialTheme.colorScheme.primary
                  }
                Column(
                  modifier = Modifier.weight(1f),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.Bottom,
                ) {
                  Box(
                    modifier =
                      Modifier.fillMaxWidth()
                        .height((96f * heightFraction).dp)
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                        .background(barColor)
                  )
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text = bar.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }

      // Threat Categories
      item {
        Surface(
          color = UrlGuardTheme.extendedColors.surfaceContainer,
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "Threat Categories",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            CategoryCountRow(
              label = "Phishing & Spoofed Logins",
              count = summary.phishingCount,
              color = MaterialTheme.colorScheme.error,
            )
            CategoryCountRow(
              label = "Malware Distribution",
              count = summary.malwareCount,
              color = MaterialTheme.colorScheme.error,
            )
            CategoryCountRow(
              label = "Suspicious Redirects",
              count = summary.suspiciousRedirectCount,
              color = UrlGuardTheme.extendedColors.warning,
            )
          }
        }
      }

      // Recent Security Events
      item {
        Text(
          text = "Recent Security Events",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      if (summary.recentSecurityEvents.isEmpty()) {
        item {
          Surface(
            color = UrlGuardTheme.extendedColors.surfaceContainerLow,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "No suspicious or dangerous URLs intercepted yet.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(16.dp),
            )
          }
        }
      } else {
        items(summary.recentSecurityEvents, key = { it.id }) { event ->
          val isDangerous = event.verdict == UrlVerdict.DANGEROUS
          val icon = if (isDangerous) Icons.Filled.GppBad else Icons.Filled.Warning
          val tint =
            if (isDangerous) MaterialTheme.colorScheme.error
            else UrlGuardTheme.extendedColors.warning
          val headline =
            if (isDangerous) "Blocked high-risk link (${event.source.lowercase().replace('_', ' ')})"
            else "Flagged suspicious URL (${event.source.lowercase().replace('_', ' ')})"

          Surface(
            color = UrlGuardTheme.extendedColors.surfaceContainer,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onOpenScanResult(event.id) }
                .testTag("activity_event_${event.id}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalAlignment = Alignment.Top,
            ) {
              Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp).padding(top = 2.dp),
              )
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  text = headline,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "${event.displayHost} · ${formatRelativeTimestamp(event.timestampMillis)}",
                  style = UrlGuardMonoSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CategoryCountRow(label: String, count: Int, color: Color) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      text = count.toString(),
      style = UrlGuardMonoMedium,
      color = color,
    )
  }
}
