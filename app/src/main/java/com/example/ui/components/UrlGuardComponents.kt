package com.example.ui.components

import android.text.format.DateUtils
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ScanRecordEntity
import com.example.data.model.UrlVerdict
import com.example.ui.navigation.Routes
import com.example.ui.theme.UrlGuardMonoMedium
import com.example.ui.theme.UrlGuardTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class NavTabItem(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

val PrimaryNavTabs =
  listOf(
    NavTabItem(
      route = Routes.HOME,
      label = "Home",
      selectedIcon = Icons.Filled.Home,
      unselectedIcon = Icons.Outlined.Home,
      testTag = "nav_home",
    ),
    NavTabItem(
      route = Routes.SCANNER,
      label = "Scanner",
      selectedIcon = Icons.Filled.Radar,
      unselectedIcon = Icons.Outlined.Radar,
      testTag = "nav_scanner",
    ),
    NavTabItem(
      route = Routes.HISTORY,
      label = "History",
      selectedIcon = Icons.Filled.History,
      unselectedIcon = Icons.Outlined.History,
      testTag = "nav_history",
    ),
    NavTabItem(
      route = Routes.SETTINGS,
      label = "Settings",
      selectedIcon = Icons.Filled.Settings,
      unselectedIcon = Icons.Outlined.Settings,
      testTag = "nav_settings",
    ),
  )

@Composable
fun UrlGuardBottomBar(
  currentRoute: String,
  onNavigate: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = UrlGuardTheme.extendedColors.surfaceContainerLow,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column {
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        PrimaryNavTabs.forEach { tab ->
          val selected = currentRoute == tab.route
          val tint =
            if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant
          Column(
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onNavigate(tab.route) }
                .padding(vertical = 6.dp)
                .testTag(tab.testTag),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
              contentDescription = tab.label,
              tint = tint,
              modifier = Modifier.size(22.dp),
            )
            Text(
              text = tab.label,
              style = MaterialTheme.typography.labelSmall,
              color = tint,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

@Composable
fun UrlGuardNavRail(
  currentRoute: String,
  onNavigate: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  NavigationRail(
    containerColor = UrlGuardTheme.extendedColors.surfaceContainerLow,
    modifier = modifier,
  ) {
    Spacer(modifier = Modifier.height(16.dp))
    PrimaryNavTabs.forEach { tab ->
      val selected = currentRoute == tab.route
      NavigationRailItem(
        selected = selected,
        onClick = { onNavigate(tab.route) },
        icon = {
          Icon(
            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
            contentDescription = tab.label,
          )
        },
        label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
        colors =
          NavigationRailItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.primary,
            selectedTextColor = MaterialTheme.colorScheme.primary,
            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
          ),
        modifier = Modifier.testTag("${tab.testTag}_rail"),
      )
    }
  }
}

@Composable
fun SharedShellHeader(
  title: String,
  subtitle: String,
  trailingContent: @Composable RowScope.() -> Unit = {},
) {
  Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .statusBarsPadding()
          .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.weight(1f),
      ) {
        Box(
          modifier =
            Modifier.size(36.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.VerifiedUser,
            contentDescription = "URLGuard shield",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
          )
        }
        Column {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = trailingContent,
      )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
  }
}

@Composable
fun ContextualBackHeader(
  title: String,
  onBack: () -> Unit,
  trailingContent: @Composable RowScope.() -> Unit = {},
) {
  Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .statusBarsPadding()
          .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.weight(1f),
      ) {
        Box(
          modifier =
            Modifier.size(40.dp)
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .background(UrlGuardTheme.extendedColors.surfaceContainer)
              .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
              .clickable(onClick = onBack)
              .testTag("back_button"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Navigate back",
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp),
          )
        }
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = trailingContent,
      )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
  }
}

@Composable
fun VerdictBadge(
  verdict: UrlVerdict,
  modifier: Modifier = Modifier,
  customLabel: String? = null,
) {
  val (bgColor, textColor, defaultLabel) =
    when (verdict) {
      UrlVerdict.SAFE ->
        Triple(
          MaterialTheme.colorScheme.primaryContainer,
          MaterialTheme.colorScheme.onPrimaryContainer,
          "SAFE",
        )
      UrlVerdict.SUSPICIOUS ->
        Triple(
          UrlGuardTheme.extendedColors.warningContainer,
          UrlGuardTheme.extendedColors.onWarningContainer,
          "SUSPICIOUS",
        )
      UrlVerdict.DANGEROUS ->
        Triple(
          MaterialTheme.colorScheme.errorContainer,
          MaterialTheme.colorScheme.onErrorContainer,
          "DANGEROUS",
        )
      UrlVerdict.UNKNOWN ->
        Triple(
          UrlGuardTheme.extendedColors.neutralBadge,
          UrlGuardTheme.extendedColors.onNeutralBadge,
          "UNKNOWN",
        )
    }

  Surface(
    color = bgColor,
    shape = CircleShape,
    modifier = modifier,
  ) {
    Text(
      text = customLabel ?: defaultLabel,
      style = MaterialTheme.typography.labelSmall,
      color = textColor,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun ScanHistoryItemCard(
  record: ScanRecordEntity,
  onClick: () -> Unit,
  onDelete: (() -> Unit)? = null,
  subtitleOverride: String? = null,
) {
  Surface(
    color = UrlGuardTheme.extendedColors.surfaceContainer,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick)
        .testTag("scan_item_${record.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = record.displayHost,
          style = UrlGuardMonoMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        val subText =
          subtitleOverride
            ?: if (record.verdict == UrlVerdict.UNKNOWN) {
              "${formatRelativeTimestamp(record.timestampMillis)} · Timeout"
            } else {
              "${formatRelativeTimestamp(record.timestampMillis)} · Risk ${record.riskScore}/100"
            }
        Text(
          text = subText,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(modifier = Modifier.width(10.dp))
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        VerdictBadge(verdict = record.verdict)
        if (onDelete != null) {
          IconButton(
            onClick = onDelete,
            modifier = Modifier.size(40.dp).testTag("delete_scan_${record.id}"),
          ) {
            Icon(
              imageVector = Icons.Filled.Delete,
              contentDescription = "Delete scan record",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}

fun formatRelativeTimestamp(timestampMillis: Long): String {
  val now = System.currentTimeMillis()
  val timeFormat = SimpleDateFormat("h:mm a", Locale.US)
  return when {
    DateUtils.isToday(timestampMillis) -> "Today, ${timeFormat.format(Date(timestampMillis))}"
    DateUtils.isToday(timestampMillis + DateUtils.DAY_IN_MILLIS) ->
      "Yesterday, ${timeFormat.format(Date(timestampMillis))}"
    now - timestampMillis < 7 * DateUtils.DAY_IN_MILLIS -> {
      val fmt = SimpleDateFormat("MMM d, h:mm a", Locale.US)
      fmt.format(Date(timestampMillis))
    }
    else -> {
      val fmt = SimpleDateFormat("MMM d, yyyy", Locale.US)
      fmt.format(Date(timestampMillis))
    }
  }
}

fun formatShortDate(timestampMillis: Long): String {
  val fmt = SimpleDateFormat("MMM d, yyyy", Locale.US)
  return fmt.format(Date(timestampMillis))
}

@Composable
fun verdictAccentColor(verdict: UrlVerdict): Color =
  when (verdict) {
    UrlVerdict.SAFE -> MaterialTheme.colorScheme.primary
    UrlVerdict.SUSPICIOUS -> UrlGuardTheme.extendedColors.warning
    UrlVerdict.DANGEROUS -> MaterialTheme.colorScheme.error
    UrlVerdict.UNKNOWN -> UrlGuardTheme.extendedColors.onNeutralBadge
  }
