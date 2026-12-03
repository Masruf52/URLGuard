package com.example

import com.example.data.local.Converters
import com.example.data.model.RedirectHop
import com.example.data.model.RedirectTerminationReason
import com.example.data.model.ThreatCategory
import com.example.data.model.UrlVerdict
import com.example.data.scanner.UrlInspectionEngine
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlInspectionEngineTest {
  private val engine = UrlInspectionEngine()

  private fun engineWithInterceptor(handler: (okhttp3.Request) -> Response): UrlInspectionEngine {
    val client =
      OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .addInterceptor(Interceptor { chain -> handler(chain.request()) })
        .build()
    return UrlInspectionEngine(client)
  }

  private fun response(
    request: okhttp3.Request,
    code: Int,
    location: String? = null,
  ): Response {
    val builder =
      Response.Builder()
        .request(request)
        .protocol(Protocol.HTTP_1_1)
        .code(code)
        .message("Status $code")
        .body("".toResponseBody(null))
    if (location != null) {
      builder.header("Location", location)
    }
    return builder.build()
  }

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

  @Test
  fun inspectUrl_tracesMultiHopHeadRedirectsAndResolvesFinalDestination() = runTest {
    val tracedEngine = engineWithInterceptor { req ->
      assertEquals("HEAD", req.method)
      when (req.url.toString()) {
        "https://short.example.org/promo" ->
          response(req, 301, "https://router.example.org/step-1")
        "https://router.example.org/step-1" ->
          response(req, 302, "/final-landing")
        "https://router.example.org/final-landing" ->
          response(req, 200)
        else -> response(req, 404)
      }
    }

    val result =
      tracedEngine.inspectUrl(
        rawInput = "https://short.example.org/promo",
        trustedDomains = emptySet(),
        followRedirects = true,
        source = "QR_CODE",
        onProgress = {},
      )

    assertEquals("https://router.example.org/final-landing", result.finalUrl)
    assertEquals(2, result.redirectHops)
    assertEquals(3, result.redirectChain.size)
    assertEquals("HEAD", result.redirectChain[0].method)
    assertEquals(301, result.redirectChain[0].httpStatus)
    assertEquals(302, result.redirectChain[1].httpStatus)
    assertEquals(200, result.redirectChain[2].httpStatus)
    assertEquals(RedirectTerminationReason.FINAL_RESPONSE, result.redirectChain[2].terminationReason)
    assertFalse(result.redirectChain.any { it.usedGetFallback })
  }

  @Test
  fun inspectUrl_fallsBackToGetHeadersWhenServerReturns405() = runTest {
    val tracedEngine = engineWithInterceptor { req ->
      when (req.url.toString()) {
        "https://edge.example.com/go" -> {
          if (req.method == "HEAD") {
            response(req, 405)
          } else {
            response(req, 302, "https://docs.example.com/welcome")
          }
        }
        "https://docs.example.com/welcome" -> response(req, 200)
        else -> response(req, 404)
      }
    }

    val result =
      tracedEngine.inspectUrl(
        rawInput = "https://edge.example.com/go",
        trustedDomains = emptySet(),
        followRedirects = true,
        source = "MANUAL",
        onProgress = {},
      )

    assertEquals("https://docs.example.com/welcome", result.finalUrl)
    assertEquals(1, result.redirectHops)
    assertEquals(2, result.redirectChain.size)
    assertEquals("GET", result.redirectChain[0].method)
    assertTrue(result.redirectChain[0].usedGetFallback)
    assertEquals(302, result.redirectChain[0].httpStatus)
    assertEquals("HEAD", result.redirectChain[1].method)
    assertEquals(UrlVerdict.SAFE, result.verdict)
  }

  @Test
  fun inspectUrl_detectsRedirectLoopAndStopsSafely() = runTest {
    val tracedEngine = engineWithInterceptor { req ->
      when (req.url.toString()) {
        "https://loop-a.example.org/start" -> response(req, 302, "https://loop-b.example.org/mid")
        "https://loop-b.example.org/mid" -> response(req, 302, "https://loop-a.example.org/start")
        else -> response(req, 200)
      }
    }

    val result =
      tracedEngine.inspectUrl(
        rawInput = "https://loop-a.example.org/start",
        trustedDomains = emptySet(),
        followRedirects = true,
        source = "QR_CODE",
        onProgress = {},
      )

    assertEquals(1, result.redirectHops)
    assertEquals(
      RedirectTerminationReason.LOOP_DETECTED,
      result.redirectChain.last().terminationReason,
    )
    assertTrue(result.redirectStatus.contains("Loop"))
    assertEquals(UrlVerdict.SUSPICIOUS, result.verdict)
  }

  @Test
  fun inspectUrl_capsRedirectChainAtTenHops() = runTest {
    val tracedEngine = engineWithInterceptor { req ->
      val path = req.url.encodedPath
      val currentStep = path.removePrefix("/hop-").toIntOrNull() ?: 0
      response(req, 302, "https://chain.example.org/hop-${currentStep + 1}")
    }

    val result =
      tracedEngine.inspectUrl(
        rawInput = "https://chain.example.org/hop-0",
        trustedDomains = emptySet(),
        followRedirects = true,
        source = "MANUAL",
        onProgress = {},
      )

    assertEquals(UrlInspectionEngine.MAX_REDIRECT_HOPS, result.redirectHops)
    assertEquals("https://chain.example.org/hop-10", result.finalUrl)
    assertEquals(
      RedirectTerminationReason.MAX_HOPS_REACHED,
      result.redirectChain.last().terminationReason,
    )
    assertEquals(UrlVerdict.SUSPICIOUS, result.verdict)
  }

  @Test
  fun inspectUrl_escalatesThreatWhenFinalDestinationIsPhishing() = runTest {
    val tracedEngine = engineWithInterceptor { req ->
      when (req.url.toString()) {
        "https://bit.ly/safe-looking" ->
          response(req, 301, "https://paypal-verify-login.co/auth")
        "https://paypal-verify-login.co/auth" -> response(req, 200)
        else -> response(req, 404)
      }
    }

    val result =
      tracedEngine.inspectUrl(
        rawInput = "https://bit.ly/safe-looking",
        trustedDomains = emptySet(),
        followRedirects = true,
        source = "QR_CODE",
        onProgress = {},
      )

    assertEquals("https://paypal-verify-login.co/auth", result.finalUrl)
    assertEquals(UrlVerdict.DANGEROUS, result.verdict)
    assertEquals(ThreatCategory.PHISHING, result.threatCategory)
    assertTrue(result.riskScore >= 90)
  }

  @Test
  fun converters_roundTripRedirectChain() {
    val converters = Converters()
    val original =
      listOf(
        RedirectHop(
          step = 1,
          url = "https://bit.ly/demo?x=1&y=2",
          host = "bit.ly",
          httpStatus = 301,
          method = "GET",
          usedGetFallback = true,
          tlsVersion = "TLS 1.3",
          terminationReason = RedirectTerminationReason.NONE,
        ),
        RedirectHop(
          step = 2,
          url = "https://example.org/landing|pipe",
          host = "example.org",
          httpStatus = 200,
          method = "HEAD",
          usedGetFallback = false,
          tlsVersion = null,
          terminationReason = RedirectTerminationReason.FINAL_RESPONSE,
        ),
      )

    val serialized = converters.fromRedirectChain(original)
    val restored = converters.toRedirectChain(serialized)
    assertEquals(original, restored)
  }
}
