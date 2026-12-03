package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TrustedDomainEntity
import com.example.ui.components.ContextualBackHeader
import com.example.ui.components.formatShortDate
import com.example.ui.theme.UrlGuardMonoMedium
import com.example.ui.theme.UrlGuardTheme

@Composable
fun TrustedWebsitesScreen(
  domains: List<TrustedDomainEntity>,
  onBack: () -> Unit,
  onAddDomain: (String, (Boolean) -> Unit) -> Unit,
  onRemoveDomain: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var domainInput by remember { mutableStateOf("") }
  var inputError by remember { mutableStateOf<String?>(null) }

  fun submitDomain() {
    onAddDomain(domainInput) { ok ->
      if (ok) {
        domainInput = ""
        inputError = null
      } else {
        inputError = "Enter a valid domain such as docs.flutter.dev"
      }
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
      title = "Trusted Websites",
      onBack = onBack,
      trailingContent = {
        Text(
          text = "${domains.size} DOMAINS",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      },
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Safety Policy Notice
      item {
        Surface(
          color = UrlGuardTheme.extendedColors.surfaceContainerLow,
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Icon(
              imageVector = Icons.Filled.Policy,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp).padding(top = 2.dp),
            )
            Text(
              text =
                "Trusted domains skip heuristic warnings, but never override confirmed malware or phishing matches from threat intelligence.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // Add Trusted Domain form
      item {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = domainInput,
              onValueChange = {
                domainInput = it
                inputError = null
              },
              placeholder = {
                Text(
                  text = "docs.flutter.dev",
                  style = UrlGuardMonoMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              },
              singleLine = true,
              textStyle = UrlGuardMonoMedium.copy(color = MaterialTheme.colorScheme.onSurface),
              keyboardOptions =
                KeyboardOptions(
                  keyboardType = KeyboardType.Uri,
                  imeAction = ImeAction.Done,
                ),
              keyboardActions = KeyboardActions(onDone = { submitDomain() }),
              shape = RoundedCornerShape(12.dp),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedContainerColor = UrlGuardTheme.extendedColors.surfaceContainerLow,
                  unfocusedContainerColor = UrlGuardTheme.extendedColors.surfaceContainerLow,
                  focusedBorderColor = MaterialTheme.colorScheme.primary,
                  unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                ),
              modifier = Modifier.weight(1f).testTag("trusted_domain_input"),
            )

            Button(
              onClick = { submitDomain() },
              shape = RoundedCornerShape(12.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
              modifier = Modifier.height(54.dp).testTag("trusted_add_button"),
            ) {
              Text("Add", style = MaterialTheme.typography.labelLarge)
            }
          }

          if (inputError != null) {
            Text(
              text = inputError.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
            )
          }
        }
      }

      // Custom Allowlist Header
      item {
        Text(
          text = "Custom Allowlist",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      if (domains.isEmpty()) {
        item {
          Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(
              text = "No custom trusted domains added yet.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        items(domains, key = { it.domain }) { item ->
          Surface(
            color = UrlGuardTheme.extendedColors.surfaceContainer,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().testTag("trusted_item_${item.domain}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
              ) {
                Icon(
                  imageVector = Icons.Filled.Verified,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
                Column {
                  Text(
                    text = item.domain,
                    style = UrlGuardMonoMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "Added ${formatShortDate(item.addedAtMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              Spacer(modifier = Modifier.width(8.dp))
              IconButton(
                onClick = { onRemoveDomain(item.domain) },
                modifier = Modifier.testTag("trusted_remove_${item.domain}"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Delete,
                  contentDescription = "Remove ${item.domain}",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}
