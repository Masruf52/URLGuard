package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.Https
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.UrlVerdict
import com.example.ui.QrScannerUiState
import com.example.ui.theme.UrlGuardMonoMedium
import com.example.ui.theme.UrlGuardMonoSmall
import com.example.ui.theme.UrlGuardTheme

@Composable
fun ScanningStatusCard() {
  Surface(
    color = UrlGuardTheme.extendedColors.surfaceContainer,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth().testTag("qr_scanning_status_card"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.QrCodeScanner,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(22.dp),
        )
      }
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = "Waiting for QR Code",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text =
            "Detected links are automatically inspected for phishing, SSL, and redirects before opening.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun InspectingDomainCard(
  state: QrScannerUiState.Inspecting,
  onCancel: () -> Unit,
) {
  Surface(
    color = UrlGuardTheme.extendedColors.surfaceContainer,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
    modifier = Modifier.fillMaxWidth().testTag("qr_inspecting_card"),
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
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 2.dp,
          )
          Text(
            text = "INSPECTING DOMAIN...",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        Text(
          text = state.sourceLabel,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Text(
        text = state.extractedDomain,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )

      Text(
        text = state.rawUrl,
        style = UrlGuardMonoSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )

      LinearProgressIndicator(
        color = MaterialTheme.colorScheme.primary,
        trackColor = UrlGuardTheme.extendedColors.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
      )

      OutlinedButton(
        onClick = onCancel,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("qr_cancel_inspect_button"),
      ) {
        Text("Cancel & Scan Again", style = MaterialTheme.typography.labelLarge)
      }
    }
  }
}

@Composable
fun DomainPreviewCard(
  state: QrScannerUiState.UrlPreview,
  blockDangerousByDefault: Boolean,
  onOpenLink: (String) -> Unit,
  onRetry: () -> Unit,
  onOpenFullReport: () -> Unit,
  onScanAgain: () -> Unit,
) {
  val record = state.record
  val threatSpec = evaluateThreatAssessment(record.verdict, record.riskScore)
  val threatPalette = threatPaletteFor(threatSpec.level)

  Surface(
    color = UrlGuardTheme.extendedColors.surfaceContainer,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.5.dp, threatPalette.border),
    modifier = Modifier.fillMaxWidth().testTag("qr_domain_preview_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Top status row: Color-coded Green / Yellow / Red Risk Badge + Source
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ThreatRiskBadge(spec = threatSpec, palette = threatPalette)
        Text(
          text = state.sourceLabel,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      // Domain Spotlight with Threat Shield Accent
      Surface(
        color = UrlGuardTheme.extendedColors.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier.size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(threatPalette.container),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = threatPalette.icon,
              contentDescription = threatSpec.badgeTitle,
              tint = threatPalette.accent,
              modifier = Modifier.size(24.dp),
            )
          }

          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Text(
              text =
                if (state.finalDomain != state.extractedDomain) "SCANNED DOMAIN"
                else "DESTINATION DOMAIN",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = state.extractedDomain,
              style = MaterialTheme.typography.headlineSmall,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("qr_preview_domain_text"),
            )
            Text(
              text = record.originalUrl,
              style = UrlGuardMonoSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("qr_extracted_url_text"),
            )
          }
        }
      }

      // Visual Green / Yellow / Red Threat Assessment Meter
      ThreatAssessmentMeter(
        verdict = record.verdict,
        riskScore = record.riskScore,
        spec = threatSpec,
        palette = threatPalette,
      )

      // SSL & Redirect Target Breakdown
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val sslSecure = record.sslStatus.lowercase().contains("valid")
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = if (sslSecure) Icons.Filled.Https else Icons.Filled.LockOpen,
              contentDescription = null,
              tint = if (sslSecure) MaterialTheme.colorScheme.primary else threatPalette.accent,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "HTTPS & SSL",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Text(
            text = record.sslStatus,
            style = MaterialTheme.typography.labelSmall,
            color = if (sslSecure) MaterialTheme.colorScheme.primary else threatPalette.accent,
          )
        }

        ExpandableRedirectChainCard(
          originalUrl = record.originalUrl,
          finalUrl = record.finalUrl,
          finalDomain = state.finalDomain,
          redirectHops = record.redirectHops,
          redirectStatus = record.redirectStatus,
          redirectChain = record.redirectChain,
          verdict = record.verdict,
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      // Primary Action based on verdict
      when (record.verdict) {
        UrlVerdict.SAFE -> {
          Button(
            onClick = { onOpenLink(record.finalUrl) },
            shape = RoundedCornerShape(12.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("qr_open_link_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.VerifiedUser,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Open Website", style = MaterialTheme.typography.labelLarge)
          }
        }

        UrlVerdict.SUSPICIOUS -> {
          Button(
            onClick = { onOpenLink(record.finalUrl) },
            shape = RoundedCornerShape(12.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = UrlGuardTheme.extendedColors.warningContainer,
                contentColor = UrlGuardTheme.extendedColors.onWarningContainer,
              ),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("qr_caution_open_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Warning,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Open with Caution", style = MaterialTheme.typography.labelLarge)
          }
        }

        UrlVerdict.DANGEROUS -> {
          Button(
            onClick = { if (!blockDangerousByDefault) onOpenLink(record.finalUrl) },
            enabled = !blockDangerousByDefault,
            shape = RoundedCornerShape(12.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                disabledContainerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f),
                disabledContentColor = MaterialTheme.colorScheme.onErrorContainer,
              ),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("qr_blocked_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.GppBad,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text =
                if (blockDangerousByDefault) "Blocked by URLGuard"
                else "Open Anyway (High Risk)",
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }

        UrlVerdict.UNKNOWN -> {
          Button(
            onClick = onRetry,
            shape = RoundedCornerShape(12.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("qr_retry_inspect_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Refresh,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Retry Domain Check", style = MaterialTheme.typography.labelLarge)
          }
        }
      }

      // Secondary row: Full Report + Scan Again
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onOpenFullReport,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          colors =
            ButtonDefaults.outlinedButtonColors(
              containerColor = UrlGuardTheme.extendedColors.surfaceContainerHigh,
              contentColor = MaterialTheme.colorScheme.onSurface,
            ),
          modifier = Modifier.weight(1f).height(48.dp).testTag("qr_full_report_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Shield,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Full Report", style = MaterialTheme.typography.labelLarge)
        }

        OutlinedButton(
          onClick = onScanAgain,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          colors =
            ButtonDefaults.outlinedButtonColors(
              containerColor = UrlGuardTheme.extendedColors.surfaceContainerLow,
              contentColor = MaterialTheme.colorScheme.primary,
            ),
          modifier = Modifier.weight(1f).height(48.dp).testTag("qr_scan_again_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Refresh,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Scan Again", style = MaterialTheme.typography.labelLarge)
        }
      }
    }
  }
}

@Composable
fun NonUrlPayloadCard(
  state: QrScannerUiState.TextPayload,
  onCopyText: () -> Unit,
  onScanAgain: () -> Unit,
) {
  Surface(
    color = UrlGuardTheme.extendedColors.surfaceContainer,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth().testTag("qr_text_payload_card"),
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
        Surface(
          color = UrlGuardTheme.extendedColors.neutralBadge,
          shape = CircleShape,
        ) {
          Text(
            text = state.typeLabel.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = UrlGuardTheme.extendedColors.onNeutralBadge,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
        Text(
          text = state.sourceLabel,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Text(
        text = "Non-URL QR Payload",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )

      Surface(
        color = UrlGuardTheme.extendedColors.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = state.content,
          style = UrlGuardMonoMedium,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.padding(12.dp).testTag("qr_text_payload_content"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Button(
          onClick = onCopyText,
          shape = RoundedCornerShape(12.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
          modifier = Modifier.weight(1f).height(48.dp).testTag("qr_copy_text_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.ContentCopy,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Copy Text", style = MaterialTheme.typography.labelLarge)
        }

        OutlinedButton(
          onClick = onScanAgain,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.weight(1f).height(48.dp).testTag("qr_scan_again_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Refresh,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Scan Again", style = MaterialTheme.typography.labelLarge)
        }
      }
    }
  }
}

@Composable
fun QrErrorCard(
  message: String,
  onResume: () -> Unit,
) {
  Surface(
    color = UrlGuardTheme.extendedColors.surfaceContainer,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
    modifier = Modifier.fillMaxWidth().testTag("qr_error_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onErrorContainer,
      )
      Button(
        onClick = onResume,
        shape = RoundedCornerShape(12.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("qr_resume_button"),
      ) {
        Text("Resume Scanning", style = MaterialTheme.typography.labelLarge)
      }
    }
  }
}
