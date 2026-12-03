package com.example

import com.example.data.scanner.ParsedQrPayload
import com.example.data.scanner.QrPayloadParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QrPayloadParserTest {
  @Test
  fun parse_httpsUrlExtractsCleanHostDomain() {
    val parsed = QrPayloadParser.parse("https://www.cafe-bistro.org/table/14?ref=qr")
    assertTrue(parsed is ParsedQrPayload.WebUrl)
    val web = parsed as ParsedQrPayload.WebUrl
    assertEquals("cafe-bistro.org", web.hostDomain)
    assertEquals("https://www.cafe-bistro.org/table/14?ref=qr", web.normalizedUrl)
  }

  @Test
  fun parse_bareDomainNormalizesToHttps() {
    val parsed = QrPayloadParser.parse("bit.ly/3xK9mQ2")
    assertTrue(parsed is ParsedQrPayload.WebUrl)
    val web = parsed as ParsedQrPayload.WebUrl
    assertEquals("bit.ly", web.hostDomain)
    assertEquals("https://bit.ly/3xK9mQ2", web.normalizedUrl)
  }

  @Test
  fun parse_wifiPayloadClassifiedAsPlainText() {
    val parsed = QrPayloadParser.parse("WIFI:T:WPA;S:GuestNet;P:secret123;;")
    assertTrue(parsed is ParsedQrPayload.PlainText)
    val text = parsed as ParsedQrPayload.PlainText
    assertEquals("Wi-Fi Network", text.payloadTypeLabel)
  }

  @Test
  fun parse_arbitrarySentenceClassifiedAsPlainText() {
    val parsed = QrPayloadParser.parse("Table 14 order token 8921")
    assertTrue(parsed is ParsedQrPayload.PlainText)
    val text = parsed as ParsedQrPayload.PlainText
    assertEquals("Plain Text", text.payloadTypeLabel)
  }

  @Test
  fun parse_blankReturnsNull() {
    assertNull(QrPayloadParser.parse("   "))
  }
}
