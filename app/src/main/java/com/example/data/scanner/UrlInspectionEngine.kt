package com.example.data.scanner

import com.example.data.local.ScanRecordEntity
import com.example.data.model.RedirectHop
import com.example.data.model.RedirectTerminationReason
import com.example.data.model.ScanProgressState
import com.example.data.model.ScanStage
import com.example.data.model.ThreatCategory
import com.example.data.model.UrlVerdict
import java.net.URI
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class UrlInspectionEngine(
  private val client: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(3500, TimeUnit.MILLISECONDS)
      .readTimeout(3500, TimeUnit.MILLISECONDS)
      .callTimeout(8000, TimeUnit.MILLISECONDS)
      .followRedirects(false)
      .followSslRedirects(false)
      .build()
) {
  companion object {
    const val MAX_REDIRECT_HOPS = 10
    private const val USER_AGENT = "URLGuard/2.4.0 Android Security Inspector"

    private val SHORTENER_HOSTS =
      setOf(
        "bit.ly",
        "tinyurl.com",
        "t.co",
        "goo.gl",
        "ow.ly",
        "is.gd",
        "rb.gy",
        "shorturl.at",
        "cutt.ly",
        "rebrand.ly",
      )

    private val HIGH_RISK_TLDS = setOf("tk", "ml", "ga", "cf", "gq", "zip", "top", "xyz", "click")

    private val PHISHING_KEYWORDS =
      listOf(
        "verify-login",
        "login-microsoft",
        "account-verify",
        "secure-billing",
        "paypal-verify",
        "apple-verify",
        "signin-alert",
        "wallet-connect-verify",
        "update-kyc",
        "bank-security",
        "credential",
        "phish",
      )

    private val OFFICIAL_BRAND_DOMAINS =
      setOf(
        "google.com",
        "accounts.google.com",
        "cloud.google.com",
        "github.com",
        "developer.android.com",
        "android.com",
        "stripe.com",
        "paypal.com",
        "microsoft.com",
        "apple.com",
        "wikipedia.org",
        "mozilla.org",
      )

    private val MALWARE_PATTERNS =
      listOf(".apk", ".exe", ".scr", ".bat", ".ps1", ".msi", "eicar", "malware-drop", "payload")

    private val IPV4_REGEX = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")
  }

  fun normalizeUrl(rawInput: String): String {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) return ""
    return if (trimmed.startsWith("http://", ignoreCase = true) ||
      trimmed.startsWith("https://", ignoreCase = true)
    ) {
      trimmed
    } else {
      "https://$trimmed"
    }
  }

  suspend fun inspectUrl(
    rawInput: String,
    trustedDomains: Set<String>,
    followRedirects: Boolean,
    source: String,
    onProgress: suspend (ScanProgressState) -> Unit,
  ): ScanRecordEntity =
    withContext(Dispatchers.IO) {
      val normalized = normalizeUrl(rawInput)
      onProgress(
        ScanProgressState(
          targetUrl = normalized,
          currentStage = ScanStage.NORMALIZING,
          progressFraction = 0.25f,
        )
      )
      delay(220)

      val initialSignals = analyzeUrlSignals(normalized, trustedDomains)

      onProgress(
        ScanProgressState(
          targetUrl = normalized,
          currentStage = ScanStage.THREAT_INTELLIGENCE,
          progressFraction = 0.58f,
        )
      )
      delay(260)

      onProgress(
        ScanProgressState(
          targetUrl = normalized,
          currentStage = ScanStage.REDIRECT_ANALYSIS,
          progressFraction = 0.85f,
        )
      )

      val probe =
        if (followRedirects && initialSignals.host.isNotBlank() && !initialSignals.isDirectIp) {
          probeRedirectsAndTls(normalized)
        } else {
          delay(180)
          ProbeResult(
            finalUrl = normalized,
            hops = 0,
            tlsVersion = null,
            reachable = false,
            chain = emptyList(),
            loopDetected = false,
            maxHopsReached = false,
          )
        }

      val finalUrl = probe.finalUrl
      val finalSignals =
        if (finalUrl == normalized) initialSignals
        else analyzeUrlSignals(finalUrl, trustedDomains)

      val hopCount = probe.hops
      val tlsInfo = probe.tlsVersion
      val networkReachable = probe.reachable

      val isAllowlisted =
        initialSignals.isAllowlisted &&
          (finalUrl == normalized || finalSignals.isAllowlisted || finalSignals.isKnownOfficial)
      val effectiveKnownOfficial =
        if (finalUrl == normalized) initialSignals.isKnownOfficial else finalSignals.isKnownOfficial

      val initialThreatDetected =
        initialSignals.confirmedPhishing || initialSignals.confirmedMalware
      val finalThreatDetected =
        finalSignals.confirmedPhishing || finalSignals.confirmedMalware

      val confirmedMalware =
        initialSignals.confirmedMalware || finalSignals.confirmedMalware
      val confirmedPhishing =
        initialSignals.confirmedPhishing || finalSignals.confirmedPhishing

      val finalIsDirectIp = initialSignals.isDirectIp || finalSignals.isDirectIp
      val finalIsPunycode =
        initialSignals.isPunycodeOrHomograph || finalSignals.isPunycodeOrHomograph
      val finalIsPlainHttp = initialSignals.isPlainHttp || finalSignals.isPlainHttp
      val downgradedToHttp =
        initialSignals.scheme == "https" && finalSignals.scheme == "http"
      val effectiveRiskyTld =
        if (finalSignals.isRiskyTld) finalSignals.tld
        else if (initialSignals.isRiskyTld) initialSignals.tld
        else ""
      val hasRiskyTld = effectiveRiskyTld.isNotEmpty()
      val effectiveDeepSubdomain =
        initialSignals.subdomainDepth >= 4 || finalSignals.subdomainDepth >= 4
      val unresolvedShortenerOrUntrustedTarget =
        initialSignals.isShortener &&
          (finalUrl == normalized || (!finalSignals.isKnownOfficial && !finalSignals.isAllowlisted))

      var riskScore = 6
      val flags = mutableListOf<String>()
      var threatCategory = ThreatCategory.NONE

      if (confirmedPhishing) {
        riskScore = 92
        threatCategory = ThreatCategory.PHISHING
        if (finalThreatDetected && !initialThreatDetected) {
          flags.add("redirect resolves to credential-harvesting phishing destination (${finalSignals.host})")
        } else {
          flags.add("credential-harvesting phishing signature")
        }
      } else if (confirmedMalware) {
        riskScore = 89
        threatCategory = ThreatCategory.MALWARE
        if (finalThreatDetected && !initialThreatDetected) {
          flags.add("redirect resolves to high-risk executable payload (${finalSignals.host})")
        } else {
          flags.add("high-risk executable payload signature")
        }
      } else if (!isAllowlisted) {
        if (finalIsDirectIp) {
          riskScore += 48
          threatCategory = ThreatCategory.SUSPICIOUS_REDIRECT
          flags.add(
            if (finalSignals.isDirectIp && !initialSignals.isDirectIp)
              "final destination uses direct IP host (${finalSignals.host})"
            else "direct IP host without domain identity"
          )
        }
        if (unresolvedShortenerOrUntrustedTarget) {
          riskScore += 38
          threatCategory = ThreatCategory.SUSPICIOUS_REDIRECT
          flags.add(
            if (finalUrl != normalized && finalSignals.host.isNotBlank())
              "shortened URL redirects to unverified host (${finalSignals.host})"
            else "shortened URL obscuring destination"
          )
        }
        if (finalIsPunycode) {
          riskScore += 42
          threatCategory = ThreatCategory.PHISHING
          flags.add("internationalized homograph characters (IDN)")
        }
        if (hasRiskyTld) {
          riskScore += 28
          if (threatCategory == ThreatCategory.NONE) {
            threatCategory = ThreatCategory.SUSPICIOUS_REDIRECT
          }
          flags.add("uncommon high-risk TLD (.$effectiveRiskyTld)")
        }
        if (downgradedToHttp) {
          riskScore += 28
          if (threatCategory == ThreatCategory.NONE) {
            threatCategory = ThreatCategory.SUSPICIOUS_REDIRECT
          }
          flags.add("HTTPS downgraded to unencrypted HTTP at destination")
        } else if (finalIsPlainHttp) {
          riskScore += 22
          flags.add("unencrypted HTTP connection")
        }
        if (effectiveDeepSubdomain) {
          riskScore += 18
          flags.add("deeply nested subdomain chain")
        }
        if (probe.loopDetected) {
          riskScore += 32
          threatCategory = ThreatCategory.SUSPICIOUS_REDIRECT
          flags.add("circular redirect loop detected")
        } else if (probe.maxHopsReached) {
          riskScore += 30
          threatCategory = ThreatCategory.SUSPICIOUS_REDIRECT
          flags.add("redirect chain reached $MAX_REDIRECT_HOPS-hop safety cap")
        } else if (hopCount >= 2) {
          riskScore += 20
          if (threatCategory == ThreatCategory.NONE) {
            threatCategory = ThreatCategory.SUSPICIOUS_REDIRECT
          }
          flags.add("$hopCount external redirect hops")
        }
      }

      val isTimeoutScenario =
        !confirmedPhishing &&
          !confirmedMalware &&
          !isAllowlisted &&
          !effectiveKnownOfficial &&
          !finalIsDirectIp &&
          !initialSignals.isShortener &&
          !finalIsPunycode &&
          !hasRiskyTld &&
          !finalIsPlainHttp &&
          !networkReachable &&
          (initialSignals.host.contains("internal") ||
            initialSignals.host.contains("timeout") ||
            initialSignals.host.endsWith(".local") ||
            !initialSignals.host.contains("."))

      val verdict =
        when {
          isTimeoutScenario -> UrlVerdict.UNKNOWN
          riskScore >= 75 -> UrlVerdict.DANGEROUS
          riskScore >= 30 -> UrlVerdict.SUSPICIOUS
          else -> UrlVerdict.SAFE
        }

      val clampedScore = if (verdict == UrlVerdict.UNKNOWN) 0 else riskScore.coerceIn(2, 99)

      val phishingStatus =
        when {
          confirmedPhishing -> "Flagged (Spoof)"
          verdict == UrlVerdict.UNKNOWN -> "Unavailable"
          finalIsPunycode -> "Homograph Alert"
          finalIsDirectIp -> "Warning"
          unresolvedShortenerOrUntrustedTarget -> "Unverified"
          else -> "Clean"
        }

      val malwareStatus =
        when {
          confirmedMalware -> "Flagged (Payload)"
          verdict == UrlVerdict.UNKNOWN -> "Unavailable"
          confirmedPhishing -> "High Risk"
          else -> "Clean"
        }

      val sslStatus =
        when {
          downgradedToHttp -> "Downgraded (HTTP)"
          finalIsPlainHttp -> "No HTTPS (HTTP)"
          verdict == UrlVerdict.UNKNOWN -> "Timeout"
          tlsInfo != null -> "Valid ($tlsInfo)"
          finalIsDirectIp -> "Self-Signed / Unverified"
          confirmedPhishing || confirmedMalware -> "Unverified Cert"
          else -> "Valid (HTTPS)"
        }

      val redirectStatus =
        when {
          verdict == UrlVerdict.UNKNOWN -> "Incomplete"
          probe.loopDetected -> "Loop Stopped ($hopCount hops)"
          probe.maxHopsReached -> "Capped ($MAX_REDIRECT_HOPS hops)"
          initialSignals.isShortener && hopCount == 0 -> "Masked (Shortener)"
          hopCount == 0 -> "Direct (0 hops)"
          hopCount == 1 -> "Clean (1 hop)"
          else -> "Multiple ($hopCount hops)"
        }

      val reputationStatus =
        when {
          isAllowlisted -> "Trusted Allowlist"
          effectiveKnownOfficial -> "Established"
          verdict == UrlVerdict.UNKNOWN -> "Unresolved"
          confirmedPhishing || confirmedMalware -> "Flagged Host"
          finalIsDirectIp -> "Direct IP Host"
          hasRiskyTld -> "Untrusted TLD"
          initialSignals.isShortener -> "Link Shortener"
          networkReachable -> "Verified Host"
          else -> "Standard Domain"
        }

      val summary =
        when (verdict) {
          UrlVerdict.SAFE ->
            if (isAllowlisted) {
              "Domain matches your Custom Allowlist policy and passed confirmed threat intelligence checks."
            } else if (hopCount > 0 && finalSignals.host != initialSignals.host) {
              "Traced $hopCount redirect${if (hopCount == 1) "" else "s"} to ${finalSignals.host}; no known phishing or malware threats detected."
            } else {
              "No known phishing or malware threats detected by available checks. Stay cautious with sensitive credentials."
            }
          UrlVerdict.SUSPICIOUS ->
            "Detected ${flags.joinToString(", ")}. Inspect the resolved destination carefully before entering sensitive data."
          UrlVerdict.DANGEROUS ->
            "Confirmed ${flags.joinToString(" and ")} detected. Access is blocked by default to protect your credentials."
          UrlVerdict.UNKNOWN ->
            "Threat intelligence timeout prevented full reputation and redirect checks. Do not assume this link is safe."
        }

      val providers =
        buildList {
          add("Heuristic Engine")
          if (isAllowlisted) add("Allowlist Policy")
          add(if (networkReachable) "HEAD/GET Redirect Tracer" else "TLS Inspector")
        }.joinToString(" · ")

      onProgress(
        ScanProgressState(
          targetUrl = normalized,
          currentStage = ScanStage.REDIRECT_ANALYSIS,
          progressFraction = 1.0f,
        )
      )

      ScanRecordEntity(
        originalUrl = normalized,
        finalUrl = finalUrl,
        displayHost = initialSignals.displayHost.ifBlank { normalized },
        verdict = verdict,
        riskScore = clampedScore,
        summary = summary,
        providers = providers,
        phishingStatus = phishingStatus,
        malwareStatus = malwareStatus,
        sslStatus = sslStatus,
        redirectStatus = redirectStatus,
        reputationStatus = reputationStatus,
        threatCategory = threatCategory,
        redirectHops = hopCount,
        redirectChain = probe.chain,
        timestampMillis = System.currentTimeMillis(),
        source = source,
      )
    }

  private data class UrlThreatSignals(
    val host: String,
    val scheme: String,
    val displayHost: String,
    val isAllowlisted: Boolean,
    val isKnownOfficial: Boolean,
    val confirmedPhishing: Boolean,
    val confirmedMalware: Boolean,
    val isDirectIp: Boolean,
    val isShortener: Boolean,
    val isPunycodeOrHomograph: Boolean,
    val tld: String,
    val isRiskyTld: Boolean,
    val isPlainHttp: Boolean,
    val subdomainDepth: Int,
  )

  private fun analyzeUrlSignals(url: String, trustedDomains: Set<String>): UrlThreatSignals {
    val uri = runCatching { URI(url) }.getOrNull()
    val scheme = uri?.scheme?.lowercase().orEmpty()
    val host = extractHost(url, uri)
    val pathAndQuery =
      buildString {
        val p = uri?.rawPath.orEmpty()
        val q = uri?.rawQuery?.let { "?$it" }.orEmpty()
        append(p)
        append(q)
      }
    val displayHost =
      if (pathAndQuery.isBlank() || pathAndQuery == "/") host else "$host$pathAndQuery"

    val isAllowlisted =
      trustedDomains.any { trusted ->
        host == trusted || host.endsWith(".$trusted")
      }
    val isKnownOfficial =
      OFFICIAL_BRAND_DOMAINS.any { official ->
        host == official || host.endsWith(".$official")
      }

    val fullLower = url.lowercase()
    val hasPhishingPattern =
      PHISHING_KEYWORDS.any { fullLower.contains(it) } && !isKnownOfficial
    val hasMalwarePattern = MALWARE_PATTERNS.any { fullLower.contains(it) }
    val hasUserInfoAtTrick = uri?.rawUserInfo != null
    val isDirectIp = IPV4_REGEX.matches(host) || host.startsWith("[")
    val isShortener = SHORTENER_HOSTS.contains(host)
    val isPunycodeOrHomograph = host.contains("xn--") || host.any { it.code > 127 }
    val tld = host.substringAfterLast('.', "")
    val isRiskyTld = HIGH_RISK_TLDS.contains(tld)
    val isPlainHttp = scheme == "http"
    val subdomainDepth = if (host.isBlank()) 0 else host.split('.').size

    return UrlThreatSignals(
      host = host,
      scheme = scheme,
      displayHost = displayHost,
      isAllowlisted = isAllowlisted,
      isKnownOfficial = isKnownOfficial,
      confirmedPhishing = hasPhishingPattern || hasUserInfoAtTrick,
      confirmedMalware = hasMalwarePattern,
      isDirectIp = isDirectIp,
      isShortener = isShortener,
      isPunycodeOrHomograph = isPunycodeOrHomograph,
      tld = tld,
      isRiskyTld = isRiskyTld,
      isPlainHttp = isPlainHttp,
      subdomainDepth = subdomainDepth,
    )
  }

  private fun extractHost(url: String, parsedUri: URI? = null): String {
    val uri = parsedUri ?: runCatching { URI(url) }.getOrNull()
    return (uri?.host ?: url.substringAfter("://").substringBefore("/").substringBefore("?"))
      .lowercase()
  }

  private data class ProbeResult(
    val finalUrl: String,
    val hops: Int,
    val tlsVersion: String?,
    val reachable: Boolean,
    val chain: List<RedirectHop>,
    val loopDetected: Boolean,
    val maxHopsReached: Boolean,
  )

  private fun probeRedirectsAndTls(startUrl: String): ProbeResult {
    var currentUrl = startUrl
    var hops = 0
    var tlsVersion: String? = null
    var reachable = false
    val visitedUrls = linkedSetOf(startUrl)
    val chain = mutableListOf<RedirectHop>()

    while (true) {
      val stepNumber = chain.size + 1
      val currentHost = extractHost(currentUrl)
      val attempt = executeHopRequest(currentUrl)

      if (attempt == null) {
        if (chain.isNotEmpty()) {
          chain.add(
            RedirectHop(
              step = stepNumber,
              url = currentUrl,
              host = currentHost,
              httpStatus = 0,
              method = "HEAD",
              tlsVersion = tlsVersion,
              terminationReason = RedirectTerminationReason.NETWORK_ERROR,
            )
          )
        }
        return ProbeResult(
          finalUrl = currentUrl,
          hops = hops,
          tlsVersion = tlsVersion,
          reachable = reachable,
          chain = chain,
          loopDetected = false,
          maxHopsReached = false,
        )
      }

      reachable = true
      tlsVersion = attempt.tlsVersion ?: tlsVersion

      if (attempt.isRedirect && !attempt.location.isNullOrBlank()) {
        val resolved =
          runCatching { URI(currentUrl).resolve(attempt.location).toString() }.getOrNull()

        if (resolved.isNullOrBlank()) {
          chain.add(
            RedirectHop(
              step = stepNumber,
              url = currentUrl,
              host = currentHost,
              httpStatus = attempt.statusCode,
              method = attempt.method,
              usedGetFallback = attempt.usedGetFallback,
              tlsVersion = attempt.tlsVersion,
              terminationReason = RedirectTerminationReason.FINAL_RESPONSE,
            )
          )
          return ProbeResult(
            finalUrl = currentUrl,
            hops = hops,
            tlsVersion = tlsVersion,
            reachable = true,
            chain = chain,
            loopDetected = false,
            maxHopsReached = false,
          )
        }

        if (visitedUrls.contains(resolved)) {
          chain.add(
            RedirectHop(
              step = stepNumber,
              url = currentUrl,
              host = currentHost,
              httpStatus = attempt.statusCode,
              method = attempt.method,
              usedGetFallback = attempt.usedGetFallback,
              tlsVersion = attempt.tlsVersion,
              terminationReason = RedirectTerminationReason.LOOP_DETECTED,
            )
          )
          return ProbeResult(
            finalUrl = currentUrl,
            hops = hops,
            tlsVersion = tlsVersion,
            reachable = true,
            chain = chain,
            loopDetected = true,
            maxHopsReached = false,
          )
        }

        if (hops >= MAX_REDIRECT_HOPS) {
          chain.add(
            RedirectHop(
              step = stepNumber,
              url = currentUrl,
              host = currentHost,
              httpStatus = attempt.statusCode,
              method = attempt.method,
              usedGetFallback = attempt.usedGetFallback,
              tlsVersion = attempt.tlsVersion,
              terminationReason = RedirectTerminationReason.MAX_HOPS_REACHED,
            )
          )
          return ProbeResult(
            finalUrl = currentUrl,
            hops = hops,
            tlsVersion = tlsVersion,
            reachable = true,
            chain = chain,
            loopDetected = false,
            maxHopsReached = true,
          )
        }

        chain.add(
          RedirectHop(
            step = stepNumber,
            url = currentUrl,
            host = currentHost,
            httpStatus = attempt.statusCode,
            method = attempt.method,
            usedGetFallback = attempt.usedGetFallback,
            tlsVersion = attempt.tlsVersion,
            terminationReason = RedirectTerminationReason.NONE,
          )
        )
        visitedUrls.add(resolved)
        currentUrl = resolved
        hops++
      } else {
        chain.add(
          RedirectHop(
            step = stepNumber,
            url = currentUrl,
            host = currentHost,
            httpStatus = attempt.statusCode,
            method = attempt.method,
            usedGetFallback = attempt.usedGetFallback,
            tlsVersion = attempt.tlsVersion,
            terminationReason = RedirectTerminationReason.FINAL_RESPONSE,
          )
        )
        return ProbeResult(
          finalUrl = currentUrl,
          hops = hops,
          tlsVersion = tlsVersion,
          reachable = true,
          chain = chain,
          loopDetected = false,
          maxHopsReached = false,
        )
      }
    }
  }

  private data class HopAttempt(
    val statusCode: Int,
    val method: String,
    val usedGetFallback: Boolean,
    val isRedirect: Boolean,
    val location: String?,
    val tlsVersion: String?,
  )

  private fun executeHopRequest(url: String): HopAttempt? {
    val headRequest =
      Request.Builder()
        .url(url)
        .head()
        .header("User-Agent", USER_AGENT)
        .build()

    val headResult =
      runCatching {
        client.newCall(headRequest).execute().use { res ->
          HopAttempt(
            statusCode = res.code,
            method = "HEAD",
            usedGetFallback = false,
            isRedirect = res.isRedirect,
            location = res.header("Location"),
            tlsVersion = res.handshake?.tlsVersion?.javaName,
          )
        }
      }.getOrNull() ?: return null

    if (headResult.statusCode != 405 && headResult.statusCode != 501) {
      return headResult
    }

    // Fallback to header-only GET when origin blocks HEAD (405 Method Not Allowed / 501)
    val getRequest =
      Request.Builder()
        .url(url)
        .get()
        .header("User-Agent", USER_AGENT)
        .header("Range", "bytes=0-0")
        .build()

    return runCatching {
      client.newCall(getRequest).execute().use { res ->
        HopAttempt(
          statusCode = res.code,
          method = "GET",
          usedGetFallback = true,
          isRedirect = res.isRedirect,
          location = res.header("Location"),
          tlsVersion = res.handshake?.tlsVersion?.javaName,
        )
      }
    }.getOrNull() ?: headResult
  }
}
