package com.example.data

import com.example.data.local.ScanRecordEntity
import com.example.data.local.TrustedDomainEntity
import com.example.data.local.UrlGuardDao
import com.example.data.model.ScanProgressState
import com.example.data.preferences.SecuritySettings
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.scanner.UrlInspectionEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class UrlGuardRepository(
  private val dao: UrlGuardDao,
  private val preferences: UserPreferencesRepository,
  private val engine: UrlInspectionEngine = UrlInspectionEngine(),
) {
  val allScans: Flow<List<ScanRecordEntity>> = dao.getAllScans()
  val allTrustedDomains: Flow<List<TrustedDomainEntity>> = dao.getAllTrustedDomains()
  val securitySettings: Flow<SecuritySettings> = preferences.settingsFlow

  fun getScanById(id: Long): Flow<ScanRecordEntity?> = dao.getScanById(id)

  suspend fun scanAndSaveUrl(
    rawUrl: String,
    source: String = "MANUAL",
    onProgress: suspend (ScanProgressState) -> Unit,
  ): ScanRecordEntity {
    val trusted = dao.getTrustedDomainsSnapshot().map { it.domain.lowercase() }.toSet()
    val settings = preferences.settingsFlow.first()
    val record =
      engine.inspectUrl(
        rawInput = rawUrl,
        trustedDomains = trusted,
        followRedirects = settings.followRedirects,
        source = source,
        onProgress = onProgress,
      )
    val id = dao.insertScan(record)
    return record.copy(id = id)
  }

  suspend fun deleteScan(id: Long) = dao.deleteScanById(id)

  suspend fun clearHistory() = dao.clearAllScans()

  suspend fun addTrustedDomain(rawDomain: String): Boolean {
    val cleaned =
      rawDomain
        .trim()
        .lowercase()
        .removePrefix("https://")
        .removePrefix("http://")
        .substringBefore("/")
        .substringBefore("?")
    if (cleaned.isBlank() || !cleaned.contains('.')) return false
    dao.insertTrustedDomain(
      TrustedDomainEntity(domain = cleaned, addedAtMillis = System.currentTimeMillis())
    )
    return true
  }

  suspend fun removeTrustedDomain(domain: String) = dao.deleteTrustedDomain(domain)

  suspend fun setOnboardingCompleted(completed: Boolean) =
    preferences.setOnboardingCompleted(completed)

  suspend fun setProtectionActive(enabled: Boolean) = preferences.setProtectionActive(enabled)

  suspend fun setBlockDangerousByDefault(enabled: Boolean) =
    preferences.setBlockDangerousByDefault(enabled)

  suspend fun setFollowRedirects(enabled: Boolean) = preferences.setFollowRedirects(enabled)

  suspend fun setShareIntentInspection(enabled: Boolean) =
    preferences.setShareIntentInspection(enabled)
}
