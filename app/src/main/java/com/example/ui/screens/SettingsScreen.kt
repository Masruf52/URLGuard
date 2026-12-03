package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.preferences.SecuritySettings
import com.example.ui.components.SharedShellHeader
import com.example.ui.theme.UrlGuardMonoSmall
import com.example.ui.theme.UrlGuardTheme

@Composable
fun SettingsScreen(
  settings: SecuritySettings,
  trustedDomainCount: Int,
  onToggleProtection: (Boolean) -> Unit,
  onToggleBlockDangerous: (Boolean) -> Unit,
  onToggleFollowRedirects: (Boolean) -> Unit,
  onToggleShareIntent: (Boolean) -> Unit,
  onOpenTrustedWebsites: () -> Unit,
  onOpenSecurityActivity: () -> Unit,
  onReplayOnboarding: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
    SharedShellHeader(
      title = "Settings",
      subtitle = "Protection engine & allowlist",
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Protection Toggles Card
      item {
        Surface(
          color = UrlGuardTheme.extendedColors.surfaceContainer,
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            SettingsSwitchRow(
              title = "Real-Time Link Protection",
              subtitle = "Keep URLGuard inspection engine active",
              checked = settings.protectionActive,
              onCheckedChange = onToggleProtection,
              testTag = "settings_protection_switch",
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SettingsSwitchRow(
              title = "Block Dangerous Links",
              subtitle = "Prevent opening confirmed phishing or malware URLs",
              checked = settings.blockDangerousByDefault,
              onCheckedChange = onToggleBlockDangerous,
              testTag = "settings_block_dangerous_switch",
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SettingsSwitchRow(
              title = "Follow Redirect Chains",
              subtitle = "Resolve shortened URLs and inspect final destinations",
              checked = settings.followRedirects,
              onCheckedChange = onToggleFollowRedirects,
              testTag = "settings_redirects_switch",
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SettingsSwitchRow(
              title = "Share Intent Inspection",
              subtitle = "Accept links shared from SMS, browsers, and messaging apps",
              checked = settings.shareIntentInspection,
              onCheckedChange = onToggleShareIntent,
              testTag = "settings_share_intent_switch",
            )
          }
        }
      }

      // Navigation Links Card (Trusted Websites, Security Activity, Onboarding)
      item {
        Surface(
          color = UrlGuardTheme.extendedColors.surfaceContainer,
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            SettingsActionRow(
              icon = Icons.Filled.VerifiedUser,
              title = "Trusted Websites",
              subtitle = "$trustedDomainCount domains in custom allowlist",
              onClick = onOpenTrustedWebsites,
              testTag = "settings_trusted_websites_row",
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SettingsActionRow(
              icon = Icons.Filled.Assessment,
              title = "Security Activity",
              subtitle = "Weekly scan metrics and threat categories",
              onClick = onOpenSecurityActivity,
              testTag = "settings_security_activity_row",
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SettingsActionRow(
              icon = Icons.Filled.Replay,
              title = "Replay Onboarding Tour",
              subtitle = "Review the 3-step URLGuard overview",
              onClick = onReplayOnboarding,
              testTag = "settings_replay_onboarding_row",
            )
          }
        }
      }

      // About Card
      item {
        Surface(
          color = UrlGuardTheme.extendedColors.surfaceContainerLow,
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
              )
              Column {
                Text(
                  text = "URLGuard Security Engine",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Local heuristic, TLS & redirect analyzer",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Text(
              text = "v2.4.0",
              style = UrlGuardMonoSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SettingsSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clickable { onCheckedChange(!checked) }
        .padding(horizontal = 16.dp, vertical = 14.dp)
        .testTag(testTag),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(
      modifier = Modifier.weight(1f).padding(end = 12.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
          checkedTrackColor = MaterialTheme.colorScheme.primary,
          uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
          uncheckedTrackColor = UrlGuardTheme.extendedColors.surfaceContainerHigh,
          uncheckedBorderColor = MaterialTheme.colorScheme.outline,
        ),
    )
  }
}

@Composable
private fun SettingsActionRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  testTag: String,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(4.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 16.dp, vertical = 14.dp)
        .testTag(testTag),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.weight(1f),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(22.dp),
      )
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    Icon(
      imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
