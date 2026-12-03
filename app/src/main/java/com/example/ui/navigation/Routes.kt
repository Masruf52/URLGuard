package com.example.ui.navigation

object Routes {
  const val SPLASH = "splash"
  const val ONBOARDING = "onboarding"
  const val HOME = "home"
  const val SCANNER = "scanner"
  const val HISTORY = "history"
  const val SETTINGS = "settings"
  const val QR_SCANNER = "qr_scanner"
  const val SECURITY_ACTIVITY = "security_activity"
  const val TRUSTED_WEBSITES = "trusted_websites"
  const val SCAN_RESULT = "scan_result/{scanId}"

  fun scanResult(scanId: Long): String = "scan_result/$scanId"
}
