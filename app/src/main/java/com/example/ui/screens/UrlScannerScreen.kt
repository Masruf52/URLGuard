package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.ScanRecordEntity
import com.example.data.model.ScanProgressState
import com.example.data.model.ScanStage
import com.example.ui.components.ScanHistoryItemCard
import com.example.ui.components.SharedShellHeader
import com.example.ui.theme.UrlGuardMonoMedium
import com.example.ui.theme.UrlGuardMonoSmall
import com.example.ui.theme.UrlGuardTheme

@Composable
fun UrlScannerScreen(
  urlInput: String,
  onUrlInputChange: (String) -> Unit,
  scanProgress: ScanProgressState?,
  recentScans: List<ScanRecordEntity>,
  onStartScan: (String) -> Unit,
  onCancelScan: () -> Unit,
  onOpenQrScanner: () -> Unit,
  onOpenScanResult: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val clipboardManager = LocalClipboardManager.current

  Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
    SharedShellHeader(
      title = "URL Scanner",
      subtitle = "Manual & shared link analysis",
      trailingContent = {
        Surface(
          color = UrlGuardTheme.extendedColors.surfaceContainer,
          shape = CircleShape,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier =
            Modifier.clip(CircleShape)
              .clickable(onClick = onOpenQrScanner)
              .testTag("scanner_qr_pill"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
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
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      },
    )

    if (scanProgress == null) {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Input Card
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
                text = "Website URL",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )

              OutlinedTextField(
                value = urlInput,
                onValueChange = onUrlInputChange,
                placeholder = {
                  Text(
                    text = "https://example.org/path",
                    style = UrlGuardMonoMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Filled.Link,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                trailingIcon = {
                  if (urlInput.isNotEmpty()) {
                    IconButton(
                      onClick = { onUrlInputChange("") },
                      modifier = Modifier.testTag("scanner_clear_input"),
                    ) {
                      Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Clear URL",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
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
                    onGo = { if (urlInput.isNotBlank()) onStartScan(urlInput) }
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
                modifier = Modifier.fillMaxWidth().testTag("scanner_url_input"),
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedButton(
                  onClick = {
                    val clip = clipboardManager.getText()?.text?.trim()
                    if (!clip.isNullOrEmpty()) {
                      onUrlInputChange(clip)
                    } else {
                      onUrlInputChange("https://login-microsoft-secure.co/auth")
                    }
                  },
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                  colors =
                    ButtonDefaults.outlinedButtonColors(
                      containerColor = UrlGuardTheme.extendedColors.surfaceContainerHigh,
                      contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                  modifier = Modifier.weight(1f).height(48.dp).testTag("scanner_paste_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.ContentPaste,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Paste", style = MaterialTheme.typography.labelLarge)
                }

                Button(
                  onClick = {
                    val target = urlInput.trim()
                    if (target.isNotEmpty()) {
                      onStartScan(target)
                    }
                  },
                  enabled = urlInput.isNotBlank(),
                  shape = RoundedCornerShape(12.dp),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = MaterialTheme.colorScheme.primary,
                      contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                  modifier = Modifier.weight(1f).height(48.dp).testTag("scanner_start_button"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Scan URL", style = MaterialTheme.typography.labelLarge)
                }
              }
            }
          }
        }

        // What URLGuard Checks card
        item {
          Surface(
            color = UrlGuardTheme.extendedColors.surfaceContainerLow,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Info,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
                Text(
                  text = "What URLGuard Checks",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
              Text(
                text =
                  "Supports HTTP/HTTPS links, shortened URLs, IP-based hosts, and IDN homographs. Inspects phishing signatures, SSL certificates, allowlist rules, and live redirect chains.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        // Recent Scans
        if (recentScans.isNotEmpty()) {
          item {
            Text(
              text = "Recent Scans",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          items(recentScans.take(4), key = { it.id }) { record ->
            ScanHistoryItemCard(
              record = record,
              onClick = { onOpenScanResult(record.id) },
            )
          }
        }
      }
    } else {
      ActiveScanningView(
        scanProgress = scanProgress,
        onCancelScan = onCancelScan,
      )
    }
  }
}

@Composable
private fun ActiveScanningView(
  scanProgress: ScanProgressState,
  onCancelScan: () -> Unit,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "scan_pulse")
  val scale by
    infiniteTransition.animateFloat(
      initialValue = 1f,
      targetValue = 1.16f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "ring_scale",
    )
  val alpha by
    infiniteTransition.animateFloat(
      initialValue = 0.45f,
      targetValue = 0.1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "ring_alpha",
    )

  Column(
    modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 32.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box(
      modifier = Modifier.size(144.dp),
      contentAlignment = Alignment.Center,
    ) {
      Box(
        modifier =
          Modifier.size(144.dp)
            .scale(scale)
            .alpha(alpha)
            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
      )
      Box(
        modifier =
          Modifier.size(96.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .border(1.dp, MaterialTheme.colorScheme.primary, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.Security,
          contentDescription = "Inspecting URL",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(44.dp),
        )
      }
    }

    Spacer(modifier = Modifier.height(24.dp))

    Text(
      text = "Inspecting URL...",
      style = MaterialTheme.typography.headlineSmall,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = scanProgress.targetUrl,
      style = UrlGuardMonoSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
      modifier = Modifier.widthIn(max = 320.dp),
    )

    Spacer(modifier = Modifier.height(24.dp))

    Surface(
      color = UrlGuardTheme.extendedColors.surfaceContainer,
      shape = RoundedCornerShape(16.dp),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(8.dp)
              .clip(CircleShape)
              .background(UrlGuardTheme.extendedColors.surfaceContainerHigh)
        ) {
          Box(
            modifier =
              Modifier.fillMaxHeight()
                .fillMaxWidth(scanProgress.progressFraction.coerceIn(0.1f, 1f))
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
          )
        }

        val currentIdx = scanProgress.currentStage.ordinal
        ScanStepRow(
          label = "URL Normalization & Structure",
          state = if (currentIdx > 0) StageRowState.DONE else StageRowState.RUNNING,
        )
        ScanStepRow(
          label = "Checking Threat Intelligence",
          state =
            when {
              currentIdx > 1 -> StageRowState.DONE
              currentIdx == 1 -> StageRowState.RUNNING
              else -> StageRowState.QUEUED
            },
        )
        ScanStepRow(
          label = "Analyzing Redirect Chain",
          state =
            when {
              scanProgress.progressFraction >= 1f -> StageRowState.DONE
              currentIdx == 2 -> StageRowState.RUNNING
              else -> StageRowState.QUEUED
            },
        )
      }
    }

    Spacer(modifier = Modifier.height(24.dp))

    OutlinedButton(
      onClick = onCancelScan,
      shape = RoundedCornerShape(12.dp),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      colors =
        ButtonDefaults.outlinedButtonColors(
          containerColor = UrlGuardTheme.extendedColors.surfaceContainerHigh,
          contentColor = MaterialTheme.colorScheme.onSurface,
        ),
      modifier = Modifier.height(48.dp).testTag("scanner_cancel_button"),
    ) {
      Text(
        text = "Cancel Scan",
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.padding(horizontal = 12.dp),
      )
    }
  }
}

private enum class StageRowState {
  DONE,
  RUNNING,
  QUEUED,
}

@Composable
private fun ScanStepRow(label: String, state: StageRowState) {
  val icon =
    when (state) {
      StageRowState.DONE -> Icons.Filled.CheckCircle
      StageRowState.RUNNING -> Icons.Filled.Sync
      StageRowState.QUEUED -> Icons.Filled.HourglassEmpty
    }
  val iconTint =
    when (state) {
      StageRowState.DONE,
      StageRowState.RUNNING -> MaterialTheme.colorScheme.primary
      StageRowState.QUEUED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
  val textColor =
    if (state == StageRowState.QUEUED) MaterialTheme.colorScheme.onSurfaceVariant
    else MaterialTheme.colorScheme.onSurface
  val statusText =
    when (state) {
      StageRowState.DONE -> "Done"
      StageRowState.RUNNING -> "Running"
      StageRowState.QUEUED -> "Queued"
    }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.weight(1f),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = textColor,
      )
    }
    Text(
      text = statusText,
      style = MaterialTheme.typography.labelSmall,
      color = iconTint,
    )
  }
}
