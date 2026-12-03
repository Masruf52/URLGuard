package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AltRoute
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.RedirectHop
import com.example.data.model.RedirectTerminationReason
import com.example.data.model.UrlVerdict
import com.example.ui.theme.UrlGuardMonoSmall
import com.example.ui.theme.UrlGuardTheme

@Composable
fun ExpandableRedirectChainCard(
  originalUrl: String,
  finalUrl: String,
  finalDomain: String,
  redirectHops: Int,
  redirectStatus: String,
  redirectChain: List<RedirectHop>,
  verdict: UrlVerdict,
  modifier: Modifier = Modifier,
) {
  var expanded by rememberSaveable(originalUrl, finalUrl) { mutableStateOf(false) }

  val hasLoop = redirectChain.any { it.terminationReason == RedirectTerminationReason.LOOP_DETECTED }
  val hitMaxCap =
    redirectChain.any { it.terminationReason == RedirectTerminationReason.MAX_HOPS_REACHED }
  val hasExternalRedirect = finalUrl != originalUrl || redirectHops > 0

  val routeAccent =
    when {
      hasLoop || hitMaxCap -> UrlGuardTheme.extendedColors.warning
      verdict == UrlVerdict.DANGEROUS && hasExternalRedirect -> MaterialTheme.colorScheme.error
      hasExternalRedirect && verdict != UrlVerdict.SAFE -> UrlGuardTheme.extendedColors.warning
      else -> MaterialTheme.colorScheme.primary
    }

  val summaryLabel =
    when {
      verdict == UrlVerdict.UNKNOWN && redirectChain.isEmpty() -> "Redirect trace unavailable"
      hasLoop -> "Loop stopped ($redirectHops hop${if (redirectHops == 1) "" else "s"})"
      hitMaxCap -> "Capped at $redirectHops hops"
      redirectHops == 0 && redirectChain.size <= 1 -> "Direct · No redirects"
      redirectHops == 1 -> "1 redirect traced"
      else -> "$redirectHops redirects traced"
    }

  Surface(
    color = UrlGuardTheme.extendedColors.surfaceContainerLow,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      // Final Destination Highlight Block
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "FINAL DESTINATION",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (hasExternalRedirect && finalDomain.isNotBlank()) {
          Surface(
            color = routeAccent.copy(alpha = 0.14f),
            shape = CircleShape,
          ) {
            Text(
              text = redirectStatus.uppercase(),
              style = MaterialTheme.typography.labelSmall,
              color = routeAccent,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
        }
      }

      if (finalDomain.isNotBlank()) {
        Text(
          text = finalDomain,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.testTag("qr_preview_final_domain_text"),
        )
      }

      Text(
        text = finalUrl,
        style = UrlGuardMonoSmall,
        color =
          if (hasExternalRedirect && verdict != UrlVerdict.SAFE) routeAccent
          else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.testTag("qr_preview_redirect_text"),
      )

      // Expandable Toggle Row
      if (redirectChain.isNotEmpty()) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(UrlGuardTheme.extendedColors.surfaceContainerHigh)
              .minimumInteractiveComponentSize()
              .clickable { expanded = !expanded }
              .padding(horizontal = 10.dp, vertical = 8.dp)
              .testTag("redirect_chain_toggle"),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Filled.AltRoute,
              contentDescription = null,
              tint = routeAccent,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = summaryLabel,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = if (expanded) "Hide chain" else "View chain (${redirectChain.size})",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
            Icon(
              imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
              contentDescription = if (expanded) "Collapse redirect chain" else "Expand redirect chain",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
          }
        }

        AnimatedVisibility(
          visible = expanded,
          enter = expandVertically(tween(220)) + fadeIn(tween(200)),
          exit = shrinkVertically(tween(200)) + fadeOut(tween(150)),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp).testTag("redirect_chain_list"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            redirectChain.forEachIndexed { index, hop ->
              RedirectHopRow(
                hop = hop,
                isLast = index == redirectChain.lastIndex,
                routeAccent = routeAccent,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun RedirectHopRow(
  hop: RedirectHop,
  isLast: Boolean,
  routeAccent: Color,
) {
  val statusColor =
    when {
      hop.terminationReason == RedirectTerminationReason.LOOP_DETECTED ||
        hop.terminationReason == RedirectTerminationReason.MAX_HOPS_REACHED ||
        hop.terminationReason == RedirectTerminationReason.NETWORK_ERROR ->
        UrlGuardTheme.extendedColors.warning
      hop.httpStatus in 200..299 -> MaterialTheme.colorScheme.primary
      hop.httpStatus in 300..399 -> UrlGuardTheme.extendedColors.warning
      hop.httpStatus >= 400 -> MaterialTheme.colorScheme.error
      else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

  Row(
    modifier = Modifier.fillMaxWidth().testTag("redirect_hop_item_${hop.step}"),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalAlignment = Alignment.Top,
  ) {
    // Timeline marker column
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(top = 2.dp),
    ) {
      Box(
        modifier =
          Modifier.size(22.dp)
            .clip(CircleShape)
            .background(
              if (isLast) routeAccent.copy(alpha = 0.2f)
              else UrlGuardTheme.extendedColors.surfaceContainerHigh
            ),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = hop.step.toString(),
          style = MaterialTheme.typography.labelSmall,
          color = if (isLast) routeAccent else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (!isLast) {
        Box(
          modifier =
            Modifier.width(1.5.dp)
              .height(28.dp)
              .background(MaterialTheme.colorScheme.outlineVariant)
        )
      }
    }

    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = statusColor.copy(alpha = 0.16f),
          shape = RoundedCornerShape(6.dp),
        ) {
          val methodLabel =
            if (hop.usedGetFallback) "GET · 405 fallback" else hop.method
          val statusLabel =
            if (hop.httpStatus == 0) "ERR · $methodLabel"
            else "${hop.httpStatus} · $methodLabel"
          Text(
            text = statusLabel,
            style = MaterialTheme.typography.labelSmall,
            color = statusColor,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }

        if (!hop.tlsVersion.isNullOrBlank()) {
          Text(
            text = hop.tlsVersion,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
          )
        }
      }

      Text(
        text = hop.host.ifBlank { hop.url },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = hop.url,
        style = UrlGuardMonoSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )

      when (hop.terminationReason) {
        RedirectTerminationReason.LOOP_DETECTED -> {
          TerminationNoticeRow("Redirect loop detected — trace stopped safely")
        }
        RedirectTerminationReason.MAX_HOPS_REACHED -> {
          TerminationNoticeRow("Stopped at 10-hop maximum safety cap")
        }
        RedirectTerminationReason.NETWORK_ERROR -> {
          TerminationNoticeRow("Network timeout or unreachable hop")
        }
        RedirectTerminationReason.NONE,
        RedirectTerminationReason.FINAL_RESPONSE -> Unit
      }
    }
  }
}

@Composable
private fun TerminationNoticeRow(text: String) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
    modifier = Modifier.padding(top = 2.dp),
  ) {
    Icon(
      imageVector = Icons.Filled.Warning,
      contentDescription = null,
      tint = UrlGuardTheme.extendedColors.warning,
      modifier = Modifier.size(14.dp),
    )
    Spacer(modifier = Modifier.width(2.dp))
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = UrlGuardTheme.extendedColors.warning,
    )
  }
}
