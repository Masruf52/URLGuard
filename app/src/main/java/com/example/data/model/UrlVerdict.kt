package com.example.data.model

enum class UrlVerdict {
  SAFE,
  SUSPICIOUS,
  DANGEROUS,
  UNKNOWN,
}

enum class ThreatCategory {
  NONE,
  PHISHING,
  MALWARE,
  SUSPICIOUS_REDIRECT,
}

enum class CheckStatusLevel {
  SAFE,
  WARNING,
  DANGER,
  NEUTRAL,
}

data class CheckDetail(
  val label: String,
  val statusText: String,
  val level: CheckStatusLevel,
)

enum class ScanStage {
  NORMALIZING,
  THREAT_INTELLIGENCE,
  REDIRECT_ANALYSIS,
}

data class ScanProgressState(
  val targetUrl: String,
  val currentStage: ScanStage,
  val progressFraction: Float,
)
