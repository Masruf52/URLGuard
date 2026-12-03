package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.UrlGuardTheme

private data class OnboardingStep(
  val icon: ImageVector,
  val isWarningAccent: Boolean,
  val title: String,
  val description: String,
)

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
  val steps = remember {
    listOf(
      OnboardingStep(
        icon = Icons.Filled.AddLink,
        isWarningAccent = false,
        title = "Protect Every Link",
        description = "Check website links for potential threats before visiting.",
      ),
      OnboardingStep(
        icon = Icons.Filled.Radar,
        isWarningAccent = true,
        title = "Detect Online Threats",
        description = "Identify phishing, malware, and suspicious websites.",
      ),
      OnboardingStep(
        icon = Icons.Filled.VerifiedUser,
        isWarningAccent = false,
        title = "Browse With Confidence",
        description = "Make smarter decisions before opening website links.",
      ),
    )
  }

  var currentStep by remember { mutableIntStateOf(0) }
  val isLastStep = currentStep == steps.lastIndex

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.surface)
        .statusBarsPadding()
        .navigationBarsPadding(),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .widthIn(max = 520.dp)
          .padding(horizontal = 16.dp, vertical = 24.dp),
      verticalArrangement = Arrangement.SpaceBetween,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Top header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Shield,
            contentDescription = "URLGuard logo",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
          )
          Text(
            text = "URLGuard",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }

        TextButton(
          onClick = onFinish,
          enabled = !isLastStep,
          modifier =
            Modifier.alpha(if (isLastStep) 0f else 1f)
              .testTag("onboarding_skip_button"),
        ) {
          Text(
            text = "Skip",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Center step content
      AnimatedContent(
        targetState = currentStep,
        label = "onboarding_step",
        modifier = Modifier.weight(1f),
      ) { index ->
        val step = steps[index]
        val iconContainerColor: Color =
          if (step.isWarningAccent) UrlGuardTheme.extendedColors.warningContainer
          else MaterialTheme.colorScheme.primaryContainer
        val iconTint: Color =
          if (step.isWarningAccent) UrlGuardTheme.extendedColors.warning
          else MaterialTheme.colorScheme.primary

        Column(
          modifier = Modifier.fillMaxSize(),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Box(
            modifier =
              Modifier.size(160.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(UrlGuardTheme.extendedColors.surfaceContainer)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center,
          ) {
            Box(
              modifier = Modifier.size(96.dp).clip(CircleShape).background(iconContainerColor),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = step.icon,
                contentDescription = step.title,
                tint = iconTint,
                modifier = Modifier.size(48.dp),
              )
            }
          }

          Spacer(modifier = Modifier.height(24.dp))

          Text(
            text = step.title,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
          )

          Spacer(modifier = Modifier.height(12.dp))

          Text(
            text = step.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 300.dp),
          )
        }
      }

      // Footer indicators + CTA button
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          steps.indices.forEach { index ->
            val selected = index == currentStep
            val width by
              animateDpAsState(targetValue = if (selected) 28.dp else 8.dp, label = "dot_width")
            val color by
              animateColorAsState(
                targetValue =
                  if (selected) MaterialTheme.colorScheme.primary
                  else UrlGuardTheme.extendedColors.surfaceContainerHigh,
                label = "dot_color",
              )
            Box(
              modifier =
                Modifier.width(width)
                  .height(8.dp)
                  .clip(CircleShape)
                  .background(color)
                  .clickable { currentStep = index }
                  .testTag("onboarding_dot_$index")
            )
          }
        }

        Button(
          onClick = {
            if (!isLastStep) {
              currentStep += 1
            } else {
              onFinish()
            }
          },
          shape = RoundedCornerShape(12.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
          modifier =
            Modifier.fillMaxWidth()
              .height(50.dp)
              .testTag("onboarding_next_button"),
        ) {
          Text(
            text = if (isLastStep) "Get Started" else "Next",
            style = MaterialTheme.typography.labelLarge,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}
