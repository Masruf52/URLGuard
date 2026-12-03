package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ScanRecordEntity
import com.example.ui.DashboardMetrics
import com.example.ui.components.ScanHistoryItemCard
import com.example.ui.components.SharedShellHeader
import com.example.ui.components.formatRelativeTimestamp
import com.example.ui.theme.UrlGuardMonoMedium
import com.example.ui.theme.UrlGuardMonoSmall
import com.example.ui.theme.UrlGuardTheme
import java.util.Calendar

@Composable
fun HomeDashboardScreen(
  quickUrl: String,
  onQuickUrlChange: (String) -> Unit,
  metrics: DashboardMetrics,
  protectionActive: Boolean,
  recentScans: List<ScanRecordEntity>,
  onScanUrl: (String) -> Unit,
  onOpenQrScanner: () -> Unit,
  onOpenSecurityActivity: () -> Unit,
  onOpenHistory: () -> Unit,
  onOpenScanResult: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val clipboardManager = LocalClipboardManager.current
  val greeting = remember {
    when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
      in 5..11 -> "Good morning"
      in 12..16 -> "Good afternoon"
      else -> "Good evening"
    }
  }

  Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
    SharedShellHeader(
      title = "URLGuard",
      subtitle = "$greeting · Link Inspector",
      trailingContent = {
        Surface(
          color =
            if (protectionActive) MaterialTheme.colorScheme.primaryContainer
            else UrlGuardTheme.extendedColors.warningContainer,
          shape = CircleShape,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier =
                Modifier.size(8.dp)
                  .clip(CircleShape)
                  .background(
                    if (protectionActive) MaterialTheme.colorScheme.primary
                    else UrlGuardTheme.extendedColors.warning
                  )
            )
            Text(
              text = if (protectionActive) "Protected" else "Paused",
              style = MaterialTheme.typography.labelSmall,
              color =
                if (protectionActive) MaterialTheme.colorScheme.onPrimaryContainer
                else UrlGuardTheme.extendedColors.onWarningContainer,
            )
          }
        }

        Box(
          modifier =
            Modifier.size(40.dp)
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .background(UrlGuardTheme.extendedColors.surfaceContainer)
              .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
              .clickable(onClick = onOpenSecurityActivity)
              .testTag("home_notifications_button"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Notifications,
            contentDescription = "Security notifications and activity",
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp),
          )
          if (metrics.threatsBlocked > 0) {
            Box(
              modifier =
                Modifier.align(Alignment.TopEnd)
                  .padding(8.dp)
                  .size(8.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.error)
            )
          }
        }
      },
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Main Protection Card
      item {
        Surface(
          color = UrlGuardTheme.extendedColors.surfaceContainer,
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier =
            Modifier.fillMaxWidth()
              .widthIn(max = 600.dp)
              .clip(RoundedCornerShape(16.dp))
              .clickable(onClick = onOpenSecurityActivity)
              .testTag("home_protection_card"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            Box(
              modifier =
                Modifier.size(64.dp)
                  .clip(RoundedCornerShape(20.dp))
                  .background(
                    if (protectionActive) MaterialTheme.colorScheme.primaryContainer
                    else UrlGuardTheme.extendedColors.warningContainer
                  )
                  .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = "Protection shield",
                tint =
                  if (protectionActive) MaterialTheme.colorScheme.primary
                  else UrlGuardTheme.extendedColors.warning,
                modifier = Modifier.size(34.dp),
              )
            }

            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = if (protectionActive) "Protection Active" else "Protection Paused",
                  style = MaterialTheme.typography.headlineSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = if (protectionActive) "ACTIVE" else "PAUSED",
                  style = MaterialTheme.typography.labelSmall,
                  color =
                    if (protectionActive) MaterialTheme.colorScheme.primary
                    else UrlGuardTheme.extendedColors.warning,
                )
              }
              Text(
                text = "Share Intent & link inspection ready before opening external URLs.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              val lastScanText =
                metrics.lastScanTimestamp?.let { "Last scan: ${formatRelativeTimestamp(it)}" }
                  ?: "No scans recorded yet"
              Text(
                text = lastScanText,
                style = UrlGuardMonoSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      // Quick URL Scanner Card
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
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Quick URL Scanner",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Row(
                modifier =
                  Modifier.clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenQrScanner)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("home_qr_scan_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.QrCodeScanner,
                  contentDescription = "Open QR scanner",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = "QR Scan",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }

            OutlinedTextField(
              value = quickUrl,
              onValueChange = onQuickUrlChange,
              placeholder = {
                Text(
                  text = "https://check-link-before-opening.org",
                  style = UrlGuardMonoMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Filled.Link,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              },
              singleLine = true,
              textStyle = UrlGuardMonoMedium.copy(color = MaterialTheme.colorScheme.onSurface),
              keyboardOptions =
                KeyboardOptions(
                  keyboardType = KeyboardType.Uri,
                  imeAction = ImeAction.Go,
                ),
              keyboardActions =
                KeyboardActions(
                  onGo = { if (quickUrl.isNotBlank()) onScanUrl(quickUrl) }
                ),
              shape = RoundedCornerShape(12.dp),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedContainerColor = UrlGuardTheme.extendedColors.surfaceContainerLow,
                  unfocusedContainerColor = UrlGuardTheme.extendedColors.surfaceContainerLow,
                  focusedBorderColor = MaterialTheme.colorScheme.primary,
                  unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                  cursorColor = MaterialTheme.colorScheme.primary,
                ),
              modifier = Modifier.fillMaxWidth().testTag("home_quick_url_input"),
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = {
                  val clipText = clipboardManager.getText()?.text?.trim()
                  if (!clipText.isNullOrEmpty()) {
                    onQuickUrlChange(clipText)
                  } else {
                    onQuickUrlChange("https://secure-billing-update.net/verify?id=8921")
                  }
                },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors =
                  ButtonDefaults.outlinedButtonColors(
                    containerColor = UrlGuardTheme.extendedColors.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                  ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("home_paste_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.ContentPaste,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Paste", style = MaterialTheme.typography.labelLarge, maxLines = 1)
              }

              Button(
                onClick = {
                  val target =
                    quickUrl.trim().ifEmpty { "https://check-link-before-opening.org" }
                  onScanUrl(target)
                },
                shape = RoundedCornerShape(12.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                  ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier = Modifier.weight(2f).height(48.dp).testTag("home_scan_url_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Search,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Scan URL", style = MaterialTheme.typography.labelLarge, maxLines = 1)
              }
            }
          }
        }
      }

      // Statistics 3-Column Grid
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          StatTileCard(
            label = "Scanned",
            value = metrics.totalScanned.toString(),
            caption = "Total URLs",
            valueColor = MaterialTheme.colorScheme.onSurface,
            captionColor = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f).clickable(onClick = onOpenHistory),
          )
          StatTileCard(
            label = "Threats",
            value = metrics.threatsBlocked.toString(),
            caption = "Blocked",
            valueColor = MaterialTheme.colorScheme.error,
            captionColor = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f).clickable(onClick = onOpenSecurityActivity),
          )
          StatTileCard(
            label = "Clean",
            value = metrics.cleanUrls.toString(),
            caption = "Safe URLs",
            valueColor = MaterialTheme.colorScheme.primary,
            captionColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f).clickable(onClick = onOpenHistory),
          )
        }
      }

      // Recent Activity Section Header
      item {
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Recent Activity",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "View All",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier =
              Modifier.clip(RoundedCornerShape(6.dp))
                .clickable(onClick = onOpenHistory)
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .testTag("home_view_all_button"),
          )
        }
      }

      if (recentScans.isEmpty()) {
        item {
          Surface(
            color = UrlGuardTheme.extendedColors.surfaceContainerLow,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "No recent scans yet. Paste or enter a URL above to inspect it.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(16.dp),
            )
          }
        }
      } else {
        items(recentScans.take(3), key = { it.id }) { record ->
          ScanHistoryItemCard(
            record = record,
            onClick = { onOpenScanResult(record.id) },
          )
        }
      }
    }
  }
}

@Composable
private fun StatTileCard(
  label: String,
  value: String,
  caption: String,
  valueColor: Color,
  captionColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = UrlGuardTheme.extendedColors.surfaceContainer,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier.clip(RoundedCornerShape(16.dp)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall,
        color = valueColor,
      )
      Text(
        text = caption,
        style = MaterialTheme.typography.labelSmall,
        color = captionColor,
      )
    }
  }
}
