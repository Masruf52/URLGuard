package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.ScanRecordEntity
import com.example.data.model.UrlVerdict
import com.example.data.scanner.QrPayloadParser
import com.example.ui.components.ContextualBackHeader
import com.example.ui.components.ExpandableRedirectChainCard
import com.example.ui.components.VerdictBadge
import com.example.ui.components.formatShortDate
import com.example.ui.theme.UrlGuardMonoSmall
import com.example.ui.theme.UrlGuardTheme

@Composable
fun ScanResultScreen(
  record: ScanRecordEntity?,
  blockDangerousByDefault: Boolean,
  onBack: () -> Unit,
  onReturnToSafety: () -> Unit,
  onRetryScan: (String) -> Unit,
  onAddTrustedDomain: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var showProceedWarningDialog by remember { mutableStateOf(false) }

  fun openExternalUrl(url: String) {
    runCatching {
      val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
      context.startActivity(intent)
    }
  }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.surface)
        .navigationBarsPadding()
  ) {
    ContextualBackHeader(
      title = "Security Report",
      onBack = onBack,
      trailingContent = {
        Text(
          text = record?.let { formatShortDate(it.timestampMillis) } ?: "",
          style = UrlGuardMonoSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      },
    )

    if (record == null) {
      Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "Scan report not found.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      return@Column
    }

    if (showProceedWarningDialog) {
      AlertDialog(
        onDismissRequest = { showProceedWarningDialog = false },
        containerColor = UrlGuardTheme.extendedColors.surfaceContainer,
        title = {
          Text(
            text = "Proceed to Unverified Link?",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        },
        text = {
          Text(
            text =
              "This link showed risk indicators (${record.riskScore}/100). Avoid entering passwords, banking details, or personal credentials.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        },
        confirmButton = {
          TextButton(
            onClick = {
              showProceedWarningDialog = false
              openExternalUrl(record.finalUrl)
            }
          ) {
            Text("Open Anyway", color = UrlGuardTheme.extendedColors.warning)
          }
        },
        dismissButton = {
          TextButton(onClick = { showProceedWarningDialog = false }) {
            Text("Cancel", color = MaterialTheme.colorScheme.primary)
          }
        },
      )
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Hero Verdict Card
      item {
        val (icon, iconBg, iconTint, badgeLabel, cardBorder) =
          when (record.verdict) {
            UrlVerdict.SAFE ->
              VerdictVisualSpec(
                icon = Icons.Filled.VerifiedUser,
                iconBg = MaterialTheme.colorScheme.primaryContainer,
                iconTint = MaterialTheme.colorScheme.primary,
                badgeLabel = "SAFE · LOW RISK",
                borderColor = MaterialTheme.colorScheme.outlineVariant,
              )
            UrlVerdict.SUSPICIOUS ->
              VerdictVisualSpec(
                icon = Icons.Filled.Warning,
                iconBg = UrlGuardTheme.extendedColors.warningContainer,
                iconTint = UrlGuardTheme.extendedColors.warning,
                badgeLabel = "SUSPICIOUS · MODERATE RISK",
                borderColor = MaterialTheme.colorScheme.outlineVariant,
              )
            UrlVerdict.DANGEROUS ->
              VerdictVisualSpec(
                icon = Icons.Filled.GppBad,
                iconBg = MaterialTheme.colorScheme.errorContainer,
                iconTint = MaterialTheme.colorScheme.error,
                badgeLabel = "DANGEROUS · CRITICAL RISK",
                borderColor = MaterialTheme.colorScheme.error,
              )
            UrlVerdict.UNKNOWN ->
              VerdictVisualSpec(
                icon = Icons.Filled.Help,
                iconBg = UrlGuardTheme.extendedColors.neutralBadge,
                iconTint = UrlGuardTheme.extendedColors.onNeutralBadge,
                badgeLabel = "UNKNOWN · INCOMPLETE",
                borderColor = MaterialTheme.colorScheme.outlineVariant,
              )
          }

        Surface(
          color = UrlGuardTheme.extendedColors.surfaceContainer,
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, cardBorder),
          modifier = Modifier.fillMaxWidth().testTag("result_verdict_card"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier = Modifier.size(64.dp).clip(CircleShape).background(iconBg),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = icon,
                contentDescription = badgeLabel,
                tint = iconTint,
                modifier = Modifier.size(36.dp),
              )
            }

            VerdictBadge(verdict = record.verdict, customLabel = badgeLabel)

            Text(
              text =
                if (record.verdict == UrlVerdict.UNKNOWN) "Verification Unavailable"
                else "Risk Score: ${record.riskScore} / 100",
              style = MaterialTheme.typography.headlineLarge,
              color = MaterialTheme.colorScheme.onSurface,
              textAlign = TextAlign.Center,
            )

            Text(
              text = record.summary,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        }
      }

      // Action Buttons based on verdict
      item {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          when (record.verdict) {
            UrlVerdict.SAFE -> {
              Button(
                onClick = { openExternalUrl(record.finalUrl) },
                shape = RoundedCornerShape(12.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                  ),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("result_continue_button"),
              ) {
                Text("Continue to Website", style = MaterialTheme.typography.labelLarge)
              }

              OutlinedButton(
                onClick = { onAddTrustedDomain(record.originalUrl) },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors =
                  ButtonDefaults.outlinedButtonColors(
                    containerColor = UrlGuardTheme.extendedColors.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                  ),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("result_trust_button"),
              ) {
                Text("Add Domain to Allowlist", style = MaterialTheme.typography.labelLarge)
              }
            }

            UrlVerdict.SUSPICIOUS -> {
              Button(
                onClick = onReturnToSafety,
                shape = RoundedCornerShape(12.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                  ),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("result_safety_button"),
              ) {
                Text("Return to Safety", style = MaterialTheme.typography.labelLarge)
              }
              OutlinedButton(
                onClick = { showProceedWarningDialog = true },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors =
                  ButtonDefaults.outlinedButtonColors(
                    containerColor = UrlGuardTheme.extendedColors.surfaceContainerHigh,
                    contentColor = UrlGuardTheme.extendedColors.warning,
                  ),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("result_caution_button"),
              ) {
                Text(
                  "Continue Anyway (Proceed with Caution)",
                  style = MaterialTheme.typography.labelLarge,
                )
              }
            }

            UrlVerdict.DANGEROUS -> {
              Button(
                onClick = onReturnToSafety,
                shape = RoundedCornerShape(12.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                  ),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("result_safety_button"),
              ) {
                Text("Return to Safety", style = MaterialTheme.typography.labelLarge)
              }
              Button(
                onClick = {
                  if (!blockDangerousByDefault) showProceedWarningDialog = true
                },
                enabled = !blockDangerousByDefault,
                shape = RoundedCornerShape(12.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    disabledContainerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f),
                    disabledContentColor = MaterialTheme.colorScheme.onErrorContainer,
                  ),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("result_blocked_button"),
              ) {
                Text(
                  text =
                    if (blockDangerousByDefault) "Website Blocked by URLGuard"
                    else "Override Block (Proceed at Own Risk)",
                  style = MaterialTheme.typography.labelLarge,
                )
              }
            }

            UrlVerdict.UNKNOWN -> {
              Button(
                onClick = { onRetryScan(record.originalUrl) },
                shape = RoundedCornerShape(12.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                  ),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("result_retry_button"),
              ) {
                Text("Retry Scan", style = MaterialTheme.typography.labelLarge)
              }
              OutlinedButton(
                onClick = onReturnToSafety,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors =
                  ButtonDefaults.outlinedButtonColors(
                    containerColor = UrlGuardTheme.extendedColors.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                  ),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("result_safety_button"),
              ) {
                Text("Return to Safety", style = MaterialTheme.typography.labelLarge)
              }
            }
          }
        }
      }

      // URL Details Card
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
              text = "URL Details",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "ORIGINAL URL",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = record.originalUrl,
                style = UrlGuardMonoSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            ExpandableRedirectChainCard(
              originalUrl = record.originalUrl,
              finalUrl = record.finalUrl,
              finalDomain = QrPayloadParser.extractHost(record.finalUrl),
              redirectHops = record.redirectHops,
              redirectStatus = record.redirectStatus,
              redirectChain = record.redirectChain,
              verdict = record.verdict,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "Providers",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = record.providers,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.End,
                modifier = Modifier.padding(start = 12.dp),
              )
            }
          }
        }
      }

      // Individual Checks Card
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
              text = "Individual Checks",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            CheckRow("Phishing Intelligence", record.phishingStatus)
            CheckRow("Malware Detection", record.malwareStatus)
            CheckRow("HTTPS & SSL Certificate", record.sslStatus)
            CheckRow("Redirect Analysis", record.redirectStatus)
            CheckRow("Domain Reputation", record.reputationStatus)
          }
        }
      }
    }
  }
}

private data class VerdictVisualSpec(
  val icon: androidx.compose.ui.graphics.vector.ImageVector,
  val iconBg: Color,
  val iconTint: Color,
  val badgeLabel: String,
  val borderColor: Color,
)

@Composable
private fun CheckRow(label: String, status: String) {
  val lower = status.lowercase()
  val statusColor =
    when {
      lower.contains("flag") || lower.contains("high") || lower.contains("missing") ->
        MaterialTheme.colorScheme.error
      lower.contains("warn") ||
        lower.contains("unverified") ||
        lower.contains("masked") ||
        lower.contains("multiple") ||
        lower.contains("no https") ||
        lower.contains("direct ip") ||
        lower.contains("untrusted") ||
        lower.contains("shortener") ||
        lower.contains("homograph") -> UrlGuardTheme.extendedColors.warning
      lower.contains("timeout") ||
        lower.contains("unavailable") ||
        lower.contains("incomplete") ||
        lower.contains("unresolved") -> MaterialTheme.colorScheme.onSurfaceVariant
      else -> MaterialTheme.colorScheme.primary
    }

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
      text = status,
      style = MaterialTheme.typography.labelSmall,
      color = statusColor,
    )
  }
}
