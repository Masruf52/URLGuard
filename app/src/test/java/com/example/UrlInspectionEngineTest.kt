package com.example

import com.example.data.model.UrlVerdict
import com.example.data.scanner.UrlInspectionEngine
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlInspectionEngineTest {
  private val engine = UrlInspectionEngine()

  @Test
  fun normalizeUrl_addsHttpsWhenMissing() {
    assertEquals("https://developer.android.com", engine.normalizeUrl("developer.android.com"))
    assertEquals("http://example.org", engine.normalizeUrl("  http://example.org  "))
  }

  @Test
  fun inspectUrl_flagsPhishingPatternAsDangerous() = runTest {
    val result =
      engine.inspectUrl(
        rawInput = "https://paypal-verify-login.co/auth",
        trustedDomains = emptySet(),
        followRedirects = false,
        source = "MANUAL",
        onProgress = {},
      )
    assertEquals(UrlVerdict.DANGEROUS, result.verdict)
    assertTrue(result.riskScore >= 85)
  }

  @Test
  fun inspectUrl_flagsShortenerAsSuspicious() = runTest {
    val result =
      engine.inspectUrl(
        rawInput = "https://bit.ly/3xK9mQ2",
        trustedDomains = emptySet(),
        followRedirects = false,
        source = "QR_CODE",
        onProgress = {},
      )
    assertEquals(UrlVerdict.SUSPICIOUS, result.verdict)
    assertTrue(result.riskScore in 30..74)
  }

  @Test
  fun inspectUrl_allowlistedDomainIsSafeWhenNotMalicious() = runTest {
    val result =
      engine.inspectUrl(
        rawInput = "http://docs.flutter.dev/get-started",
        trustedDomains = setOf("docs.flutter.dev"),
        followRedirects = false,
        source = "MANUAL",
        onProgress = {},
      )
    assertEquals(UrlVerdict.SAFE, result.verdict)
    assertEquals("Trusted Allowlist", result.reputationStatus)
  }

  @Test
  fun inspectUrl_internalTimeoutHostReturnsUnknown() = runTest {
    val result =
      engine.inspectUrl(
        rawInput = "https://portal-internal-sync.org",
        trustedDomains = emptySet(),
        followRedirects = false,
        source = "MANUAL",
        onProgress = {},
      )
    assertEquals(UrlVerdict.UNKNOWN, result.verdict)
  }
}
