package com.example

import com.example.data.model.UrlVerdict
import com.example.ui.components.ThreatLevel
import com.example.ui.components.evaluateThreatAssessment
import org.junit.Assert.assertEquals
import org.junit.Test

class ThreatAssessmentTest {
  @Test
  fun evaluateThreatAssessment_safeMapsToGreen() {
    val spec = evaluateThreatAssessment(UrlVerdict.SAFE, 6)
    assertEquals(ThreatLevel.SAFE_GREEN, spec.level)
    assertEquals("SAFE · LOW RISK", spec.badgeTitle)
    assertEquals("Risk 6/100", spec.riskScoreLabel)
  }

  @Test
  fun evaluateThreatAssessment_suspiciousMapsToYellow() {
    val spec = evaluateThreatAssessment(UrlVerdict.SUSPICIOUS, 46)
    assertEquals(ThreatLevel.CAUTION_YELLOW, spec.level)
    assertEquals("CAUTION · SUSPICIOUS", spec.badgeTitle)
    assertEquals("Risk 46/100", spec.riskScoreLabel)
  }

  @Test
  fun evaluateThreatAssessment_dangerousMapsToRed() {
    val spec = evaluateThreatAssessment(UrlVerdict.DANGEROUS, 92)
    assertEquals(ThreatLevel.DANGER_RED, spec.level)
    assertEquals("DANGEROUS · HIGH RISK", spec.badgeTitle)
    assertEquals("Risk 92/100", spec.riskScoreLabel)
  }

  @Test
  fun evaluateThreatAssessment_unknownMapsToNeutral() {
    val spec = evaluateThreatAssessment(UrlVerdict.UNKNOWN, 0)
    assertEquals(ThreatLevel.UNKNOWN_NEUTRAL, spec.level)
    assertEquals("UNVERIFIED · INCOMPLETE", spec.badgeTitle)
    assertEquals("Incomplete", spec.riskScoreLabel)
  }
}
