package com.example.data.scanner

import java.net.URI

sealed interface ParsedQrPayload {
  data class WebUrl(
    val rawPayload: String,
    val normalizedUrl: String,
    val hostDomain: String,
  ) : ParsedQrPayload

  data class PlainText(
    val rawPayload: String,
    val payloadTypeLabel: String,
  ) : ParsedQrPayload
}

object QrPayloadParser {
  private val BARE_DOMAIN_REGEX =
    Regex("""^[a-zA-Z0-9-]+(\.[a-zA-Z0-9-]+)+(:[0-9]{1,5})?(/.*)?$""")

  fun parse(rawInput: String): ParsedQrPayload? {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) return null

    val lower = trimmed.lowercase()
    when {
      lower.startsWith("wifi:") ->
        return ParsedQrPayload.PlainText(trimmed, "Wi-Fi Network")
      lower.startsWith("begin:vcard") ->
        return ParsedQrPayload.PlainText(trimmed, "Contact Card")
      lower.startsWith("mailto:") ->
        return ParsedQrPayload.PlainText(trimmed, "Email Address")
      lower.startsWith("tel:") ->
        return ParsedQrPayload.PlainText(trimmed, "Phone Number")
      lower.startsWith("sms:") || lower.startsWith("smsto:") ->
        return ParsedQrPayload.PlainText(trimmed, "SMS Message")
      lower.startsWith("geo:") ->
        return ParsedQrPayload.PlainText(trimmed, "Location")
      lower.startsWith("otpauth:") ->
        return ParsedQrPayload.PlainText(trimmed, "Authenticator Token")
    }

    if (lower.startsWith("http://") || lower.startsWith("https://")) {
      val host = extractHost(trimmed)
      if (host.isNotBlank()) {
        return ParsedQrPayload.WebUrl(
          rawPayload = trimmed,
          normalizedUrl = trimmed,
          hostDomain = host,
        )
      }
    }

    if (!trimmed.contains(' ') && !trimmed.contains('\n') && BARE_DOMAIN_REGEX.matches(trimmed)) {
      val normalized = "https://$trimmed"
      val host = extractHost(normalized)
      if (host.isNotBlank()) {
        return ParsedQrPayload.WebUrl(
          rawPayload = trimmed,
          normalizedUrl = normalized,
          hostDomain = host,
        )
      }
    }

    return ParsedQrPayload.PlainText(trimmed, "Plain Text")
  }

  fun extractHost(url: String): String {
    val uriHost = runCatching { URI(url.trim()).host }.getOrNull()
    if (!uriHost.isNullOrBlank()) {
      return uriHost.lowercase().removePrefix("www.")
    }
    return url
      .trim()
      .substringAfter("://", url.trim())
      .substringBefore('/')
      .substringBefore('?')
      .substringBefore('#')
      .substringBefore(':')
      .lowercase()
      .removePrefix("www.")
  }
}
