package com.example.data.local

import androidx.room.TypeConverter
import com.example.data.model.ThreatCategory
import com.example.data.model.UrlVerdict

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
}
