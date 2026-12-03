package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.RedirectHop
import com.example.data.model.ThreatCategory
import com.example.data.model.UrlVerdict

@Entity(tableName = "scan_records")
data class ScanRecordEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val originalUrl: String,
  val finalUrl: String,
  val displayHost: String,
  val verdict: UrlVerdict,
  val riskScore: Int,
  val summary: String,
  val providers: String,
  val phishingStatus: String,
  val malwareStatus: String,
  val sslStatus: String,
  val redirectStatus: String,
  val reputationStatus: String,
  val threatCategory: ThreatCategory,
  val redirectHops: Int,
  val redirectChain: List<RedirectHop> = emptyList(),
  val timestampMillis: Long,
  val source: String = "MANUAL",
)

@Entity(tableName = "trusted_domains")
data class TrustedDomainEntity(
  @PrimaryKey val domain: String,
  val addedAtMillis: Long,
)
