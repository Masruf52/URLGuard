package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.RedirectHop
import com.example.data.model.RedirectTerminationReason
import com.example.data.model.ThreatCategory
import com.example.data.model.UrlVerdict
import java.util.concurrent.Executors

@Database(
  entities = [ScanRecordEntity::class, TrustedDomainEntity::class],
  version = 2,
  exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class UrlGuardDatabase : RoomDatabase() {
  abstract fun urlGuardDao(): UrlGuardDao

  companion object {
    @Volatile private var INSTANCE: UrlGuardDatabase? = null

    fun getInstance(context: Context): UrlGuardDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                UrlGuardDatabase::class.java,
                "urlguard_database",
              )
              .fallbackToDestructiveMigration(true)
              .addCallback(SeedCallback())
              .build()
              .also { INSTANCE = it }
        }
    }

    private class SeedCallback : Callback() {
      override fun onCreate(db: SupportSQLiteDatabase) {
        super.onCreate(db)
        Executors.newSingleThreadExecutor().execute {
          INSTANCE?.let { database ->
            val now = System.currentTimeMillis()
            val hour = 3_600_000L
            val day = 86_400_000L

            val initialScans =
              listOf(
                ScanRecordEntity(
                  originalUrl = "https://accounts.google.com/signin",
                  finalUrl = "https://accounts.google.com/v3/signin",
                  displayHost = "accounts.google.com/signin",
                  verdict = UrlVerdict.SAFE,
                  riskScore = 6,
                  summary =
                    "No known phishing or malware threats detected by available checks. Stay cautious with sensitive credentials.",
                  providers = "Local Heuristic · TLS Inspector · Redirect Engine",
                  phishingStatus = "Clean",
                  malwareStatus = "Clean",
                  sslStatus = "Valid (TLS 1.3)",
                  redirectStatus = "Clean (1 hop)",
                  reputationStatus = "Established",
                  threatCategory = ThreatCategory.NONE,
                  redirectHops = 1,
                  redirectChain =
                    listOf(
                      RedirectHop(
                        step = 1,
                        url = "https://accounts.google.com/signin",
                        host = "accounts.google.com",
                        httpStatus = 302,
                        method = "HEAD",
                        tlsVersion = "TLS 1.3",
                      ),
                      RedirectHop(
                        step = 2,
                        url = "https://accounts.google.com/v3/signin",
                        host = "accounts.google.com",
                        httpStatus = 200,
                        method = "HEAD",
                        tlsVersion = "TLS 1.3",
                        terminationReason = RedirectTerminationReason.FINAL_RESPONSE,
                      ),
                    ),
                  timestampMillis = now - 25 * 60_000L,
                  source = "MANUAL",
                ),
                ScanRecordEntity(
                  originalUrl = "https://paypal-verify-login.co/auth",
                  finalUrl = "https://paypal-verify-login.co/auth/session",
                  displayHost = "paypal-verify-login.co/auth",
                  verdict = UrlVerdict.DANGEROUS,
                  riskScore = 92,
                  summary =
                    "Confirmed credential-harvesting phishing pattern mimicking PayPal authentication. Blocked by default.",
                  providers = "Phishing Heuristic · Brand Spoof Check · TLS Inspector",
                  phishingStatus = "Flagged (Spoof)",
                  malwareStatus = "High Risk",
                  sslStatus = "Unverified Cert",
                  redirectStatus = "2 hops",
                  reputationStatus = "Newly Registered",
                  threatCategory = ThreatCategory.PHISHING,
                  redirectHops = 2,
                  redirectChain =
                    listOf(
                      RedirectHop(
                        step = 1,
                        url = "https://paypal-verify-login.co/auth",
                        host = "paypal-verify-login.co",
                        httpStatus = 302,
                        method = "HEAD",
                      ),
                      RedirectHop(
                        step = 2,
                        url = "https://paypal-verify-login.co/step-2",
                        host = "paypal-verify-login.co",
                        httpStatus = 302,
                        method = "HEAD",
                      ),
                      RedirectHop(
                        step = 3,
                        url = "https://paypal-verify-login.co/auth/session",
                        host = "paypal-verify-login.co",
                        httpStatus = 200,
                        method = "HEAD",
                        terminationReason = RedirectTerminationReason.FINAL_RESPONSE,
                      ),
                    ),
                  timestampMillis = now - 2 * hour,
                  source = "SHARE_INTENT",
                ),
                ScanRecordEntity(
                  originalUrl = "https://bit.ly/3xK9mQ2",
                  finalUrl = "https://promo-tracker-hub.net/landing?ref=3xK9mQ2",
                  displayHost = "bit.ly/3xK9mQ2",
                  verdict = UrlVerdict.SUSPICIOUS,
                  riskScore = 46,
                  summary =
                    "Shortened URL masks final destination and redirects through unverified tracking hops.",
                  providers = "Shortener Resolver · Redirect Engine · Heuristic Check",
                  phishingStatus = "Unverified",
                  malwareStatus = "Clean",
                  sslStatus = "Valid",
                  redirectStatus = "Masked (3 hops)",
                  reputationStatus = "Moderate Risk",
                  threatCategory = ThreatCategory.SUSPICIOUS_REDIRECT,
                  redirectHops = 3,
                  redirectChain =
                    listOf(
                      RedirectHop(
                        step = 1,
                        url = "https://bit.ly/3xK9mQ2",
                        host = "bit.ly",
                        httpStatus = 301,
                        method = "HEAD",
                        tlsVersion = "TLS 1.3",
                      ),
                      RedirectHop(
                        step = 2,
                        url = "https://click-metrics.example.net/r/3xK9mQ2",
                        host = "click-metrics.example.net",
                        httpStatus = 302,
                        method = "GET",
                        usedGetFallback = true,
                        tlsVersion = "TLS 1.3",
                      ),
                      RedirectHop(
                        step = 3,
                        url = "https://edge-router.promo-tracker-hub.net/go",
                        host = "edge-router.promo-tracker-hub.net",
                        httpStatus = 307,
                        method = "HEAD",
                        tlsVersion = "TLS 1.3",
                      ),
                      RedirectHop(
                        step = 4,
                        url = "https://promo-tracker-hub.net/landing?ref=3xK9mQ2",
                        host = "promo-tracker-hub.net",
                        httpStatus = 200,
                        method = "HEAD",
                        tlsVersion = "TLS 1.3",
                        terminationReason = RedirectTerminationReason.FINAL_RESPONSE,
                      ),
                    ),
                  timestampMillis = now - day - 2 * hour,
                  source = "QR_CODE",
                ),
                ScanRecordEntity(
                  originalUrl = "https://stripe.com/checkout",
                  finalUrl = "https://stripe.com/checkout",
                  displayHost = "stripe.com/checkout",
                  verdict = UrlVerdict.SAFE,
                  riskScore = 5,
                  summary =
                    "Verified trusted payment domain with valid HTTPS certificate and zero redirect anomalies.",
                  providers = "Allowlist Policy · TLS Inspector · Heuristic Check",
                  phishingStatus = "Clean",
                  malwareStatus = "Clean",
                  sslStatus = "Valid",
                  redirectStatus = "Direct (0 hops)",
                  reputationStatus = "Trusted Allowlist",
                  threatCategory = ThreatCategory.NONE,
                  redirectHops = 0,
                  timestampMillis = now - day - 6 * hour,
                  source = "MANUAL",
                ),
                ScanRecordEntity(
                  originalUrl = "https://185.220.101.45/login",
                  finalUrl = "https://185.220.101.45/login",
                  displayHost = "185.220.101.45/login",
                  verdict = UrlVerdict.SUSPICIOUS,
                  riskScore = 58,
                  summary =
                    "Direct IP-based host without domain identity increases impersonation and interception risk.",
                  providers = "Structure Analyzer · IP Reputation · TLS Inspector",
                  phishingStatus = "Warning",
                  malwareStatus = "Clean",
                  sslStatus = "Self-Signed",
                  redirectStatus = "Direct (0 hops)",
                  reputationStatus = "Direct IP Host",
                  threatCategory = ThreatCategory.SUSPICIOUS_REDIRECT,
                  redirectHops = 0,
                  timestampMillis = now - 2 * day,
                  source = "MANUAL",
                ),
                ScanRecordEntity(
                  originalUrl = "https://portal-internal-sync.org",
                  finalUrl = "https://portal-internal-sync.org",
                  displayHost = "portal-internal-sync.org",
                  verdict = UrlVerdict.UNKNOWN,
                  riskScore = 0,
                  summary =
                    "Threat intelligence timeout prevented full reputation and redirect checks. Do not assume this link is safe.",
                  providers = "Local Heuristic · TLS Inspector",
                  phishingStatus = "Unavailable",
                  malwareStatus = "Unavailable",
                  sslStatus = "Timeout",
                  redirectStatus = "Incomplete",
                  reputationStatus = "Unresolved",
                  threatCategory = ThreatCategory.NONE,
                  redirectHops = 0,
                  timestampMillis = now - 3 * day,
                  source = "MANUAL",
                ),
                ScanRecordEntity(
                  originalUrl = "https://apk-update-bundle.xyz/install.apk",
                  finalUrl = "https://apk-update-bundle.xyz/install.apk",
                  displayHost = "apk-update-bundle.xyz/install.apk",
                  verdict = UrlVerdict.DANGEROUS,
                  riskScore = 89,
                  summary =
                    "Direct executable payload link on high-risk TLD flagged for potential malware distribution.",
                  providers = "Payload Inspector · TLD Risk Engine · Heuristic Check",
                  phishingStatus = "Suspicious",
                  malwareStatus = "Flagged (Payload)",
                  sslStatus = "Missing / Weak",
                  redirectStatus = "1 hop",
                  reputationStatus = "Untrusted TLD",
                  threatCategory = ThreatCategory.MALWARE,
                  redirectHops = 1,
                  timestampMillis = now - 4 * day,
                  source = "SHARE_INTENT",
                ),
              )

            val initialDomains =
              listOf(
                TrustedDomainEntity("github.com", now - 15 * day),
                TrustedDomainEntity("developer.android.com", now - 11 * day),
                TrustedDomainEntity("stripe.com", now - 4 * day),
                TrustedDomainEntity("cloud.google.com", now - 2 * day),
              )

            kotlinx.coroutines.runBlocking {
              database.urlGuardDao().insertScans(initialScans)
              database.urlGuardDao().insertTrustedDomains(initialDomains)
            }
          }
        }
      }
    }
  }
}
