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

enum class RedirectTerminationReason {
  NONE,
  FINAL_RESPONSE,
  LOOP_DETECTED,
  MAX_HOPS_REACHED,
  NETWORK_ERROR,
}

data class RedirectHop(
  val step: Int,
  val url: String,
  val host: String,
  val httpStatus: Int,
  val method: String,
  val usedGetFallback: Boolean = false,
  val tlsVersion: String? = null,
  val terminationReason: RedirectTerminationReason = RedirectTerminationReason.NONE,
)
