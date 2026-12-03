package com.example.data.local

import androidx.room.TypeConverter
import com.example.data.model.RedirectHop
import com.example.data.model.RedirectTerminationReason
import com.example.data.model.ThreatCategory
import com.example.data.model.UrlVerdict
import java.net.URLDecoder
import java.net.URLEncoder

class Converters {
  @TypeConverter
  fun fromVerdict(value: UrlVerdict): String = value.name

  @TypeConverter
  fun toVerdict(value: String): UrlVerdict =
    runCatching { UrlVerdict.valueOf(value) }.getOrDefault(UrlVerdict.UNKNOWN)

  @TypeConverter
  fun fromThreatCategory(value: ThreatCategory): String = value.name

  @TypeConverter
  fun toThreatCategory(value: String): ThreatCategory =
    runCatching { ThreatCategory.valueOf(value) }.getOrDefault(ThreatCategory.NONE)

  @TypeConverter
  fun fromRedirectChain(chain: List<RedirectHop>): String {
    if (chain.isEmpty()) return ""
    return chain.joinToString(separator = "\n") { hop ->
      listOf(
          hop.step.toString(),
          hop.httpStatus.toString(),
          encodeField(hop.method),
          hop.usedGetFallback.toString(),
          hop.terminationReason.name,
          encodeField(hop.tlsVersion.orEmpty()),
          encodeField(hop.host),
          encodeField(hop.url),
        )
        .joinToString(separator = "|")
    }
  }

  @TypeConverter
  fun toRedirectChain(raw: String): List<RedirectHop> {
    if (raw.isBlank()) return emptyList()
    return raw.lineSequence().mapNotNull { line ->
      if (line.isBlank()) return@mapNotNull null
      val parts = line.split("|")
      if (parts.size < 8) return@mapNotNull null
      runCatching {
        RedirectHop(
          step = parts[0].toInt(),
          httpStatus = parts[1].toInt(),
          method = decodeField(parts[2]),
          usedGetFallback = parts[3].toBoolean(),
          terminationReason =
            runCatching { RedirectTerminationReason.valueOf(parts[4]) }
              .getOrDefault(RedirectTerminationReason.NONE),
          tlsVersion = decodeField(parts[5]).ifBlank { null },
          host = decodeField(parts[6]),
          url = decodeField(parts[7]),
        )
      }.getOrNull()
    }.toList()
  }

  private fun encodeField(value: String): String =
    URLEncoder.encode(value, Charsets.UTF_8.name())

  private fun decodeField(value: String): String =
    URLDecoder.decode(value, Charsets.UTF_8.name())
}
