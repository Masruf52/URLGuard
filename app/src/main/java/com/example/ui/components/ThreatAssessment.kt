package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.UrlVerdict
import com.example.ui.theme.UrlGuardTheme

enum class ThreatLevel {
  SAFE_GREEN,
  CAUTION_YELLOW,
  DANGER_RED,
  UNKNOWN_NEUTRAL,
}

@Immutable
data class ThreatAssessmentSpec(
  val level: ThreatLevel,
  val badgeTitle: String,
  val riskScoreLabel: String,
  val guidance: String,
)

@Immutable
data class ThreatColorPalette(
  val accent: Color,
  val container: Color,
  val onContainer: Color,
  val border: Color,
  val icon: ImageVector,
)

fun evaluateThreatAssessment(verdict: UrlVerdict, riskScore: Int): ThreatAssessmentSpec =
  when (verdict) {
    UrlVerdict.SAFE ->
      ThreatAssessmentSpec(
        level = ThreatLevel.SAFE_GREEN,
        badgeTitle = "SAFE · LOW RISK",
        riskScoreLabel = "Risk $riskScore/100",
        guidance = "Domain checks passed — safe to preview and open.",
      )
    UrlVerdict.SUSPICIOUS ->
      ThreatAssessmentSpec(
        level = ThreatLevel.CAUTION_YELLOW,
        badgeTitle = "CAUTION · SUSPICIOUS",
        riskScoreLabel = "Risk $riskScore/100",
        guidance = "Warning signs found — verify destination before opening.",
      )
    UrlVerdict.DANGEROUS ->
      ThreatAssessmentSpec(
        level = ThreatLevel.DANGER_RED,
        badgeTitle = "DANGEROUS · HIGH RISK",
        riskScoreLabel = "Risk $riskScore/100",
        guidance = "Threat signature detected — access blocked by default.",
      )
    UrlVerdict.UNKNOWN ->
      ThreatAssessmentSpec(
        level = ThreatLevel.UNKNOWN_NEUTRAL,
        badgeTitle = "UNVERIFIED · INCOMPLETE",
        riskScoreLabel = "Incomplete",
        guidance = "Reputation check timed out — do not assume link is safe.",
      )
  }

@Composable
fun threatPaletteFor(level: ThreatLevel): ThreatColorPalette =
  when (level) {
    ThreatLevel.SAFE_GREEN ->
      ThreatColorPalette(
        accent = MaterialTheme.colorScheme.primary,
        container = MaterialTheme.colorScheme.primaryContainer,
        onContainer = MaterialTheme.colorScheme.onPrimaryContainer,
        border = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
        icon = Icons.Filled.VerifiedUser,
      )
    ThreatLevel.CAUTION_YELLOW ->
      ThreatColorPalette(
        accent = UrlGuardTheme.extendedColors.warning,
        container = UrlGuardTheme.extendedColors.warningContainer,
        onContainer = UrlGuardTheme.extendedColors.onWarningContainer,
        border = UrlGuardTheme.extendedColors.warning.copy(alpha = 0.65f),
        icon = Icons.Filled.Warning,
      )
    ThreatLevel.DANGER_RED ->
      ThreatColorPalette(
        accent = MaterialTheme.colorScheme.error,
        container = MaterialTheme.colorScheme.errorContainer,
        onContainer = MaterialTheme.colorScheme.onErrorContainer,
        border = MaterialTheme.colorScheme.error,
        icon = Icons.Filled.GppBad,
      )
    ThreatLevel.UNKNOWN_NEUTRAL ->
      ThreatColorPalette(
        accent = UrlGuardTheme.extendedColors.onNeutralBadge,
        container = UrlGuardTheme.extendedColors.neutralBadge,
        onContainer = UrlGuardTheme.extendedColors.onNeutralBadge,
        border = MaterialTheme.colorScheme.outline,
        icon = Icons.Filled.Help,
      )
  }

@Composable
fun ThreatRiskBadge(
  spec: ThreatAssessmentSpec,
  palette: ThreatColorPalette,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = palette.container,
    shape = CircleShape,
    border = BorderStroke(1.dp, palette.border),
    modifier = modifier.testTag("threat_risk_badge_${spec.level.name.lowercase()}"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = palette.icon,
        contentDescription = spec.badgeTitle,
        tint = palette.accent,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = spec.badgeTitle,
        style = MaterialTheme.typography.labelSmall,
        color = palette.onContainer,
      )
    }
  }
}

@Composable
fun ThreatAssessmentMeter(
  verdict: UrlVerdict,
  riskScore: Int,
  spec: ThreatAssessmentSpec,
  palette: ThreatColorPalette,
  modifier: Modifier = Modifier,
) {
  val targetFraction =
    when (verdict) {
      UrlVerdict.UNKNOWN -> 0f
      else -> (riskScore.coerceIn(4, 100) / 100f)
    }
  val animatedFraction by
    animateFloatAsState(
      targetValue = targetFraction,
      animationSpec = tween(durationMillis = 450),
      label = "threat_meter_fill",
    )

  Surface(
    color = UrlGuardTheme.extendedColors.surfaceContainerLow,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier.fillMaxWidth().testTag("threat_assessment_meter"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "THREAT LEVEL",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = spec.riskScoreLabel,
          style = MaterialTheme.typography.labelSmall,
          color = palette.accent,
          modifier = Modifier.testTag("threat_risk_score_label"),
        )
      }

      // 3-zone visual scale (Green / Yellow / Red) with active level indicator
      Row(
        modifier = Modifier.fillMaxWidth().height(8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        val isGreenActive = spec.level == ThreatLevel.SAFE_GREEN
        val isYellowActive = spec.level == ThreatLevel.CAUTION_YELLOW
        val isRedActive = spec.level == ThreatLevel.DANGER_RED

        // Green Safe Zone
        Box(
          modifier =
            Modifier.weight(1f)
              .fillMaxHeight()
              .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp))
              .background(
                if (isGreenActive || isYellowActive || isRedActive)
                  MaterialTheme.colorScheme.primary.copy(alpha = if (isGreenActive) 1f else 0.3f)
                else UrlGuardTheme.extendedColors.surfaceContainerHigh
              )
        )
        // Yellow Caution Zone
        Box(
          modifier =
            Modifier.weight(1f)
              .fillMaxHeight()
              .background(
                if (isYellowActive || isRedActive)
                  UrlGuardTheme.extendedColors.warning.copy(alpha = if (isYellowActive) 1f else 0.35f)
                else UrlGuardTheme.extendedColors.surfaceContainerHigh
              )
        )
        // Red Danger Zone
        Box(
          modifier =
            Modifier.weight(1f)
              .fillMaxHeight()
              .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
              .background(
                if (isRedActive) MaterialTheme.colorScheme.error
                else UrlGuardTheme.extendedColors.surfaceContainerHigh
              )
        )
      }

      if (verdict != UrlVerdict.UNKNOWN) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(4.dp)
              .clip(CircleShape)
              .background(UrlGuardTheme.extendedColors.surfaceContainerHigh)
        ) {
          Box(
            modifier =
              Modifier.fillMaxWidth(animatedFraction)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(palette.accent)
          )
        }
      }

      Text(
        text = spec.guidance,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
