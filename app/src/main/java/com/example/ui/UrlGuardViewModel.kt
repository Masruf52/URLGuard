package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.UrlGuardRepository
import com.example.data.local.ScanRecordEntity
import com.example.data.local.TrustedDomainEntity
import com.example.data.local.UrlGuardDatabase
import com.example.data.model.ScanProgressState
import com.example.data.model.ThreatCategory
import com.example.data.model.UrlVerdict
import com.example.data.preferences.SecuritySettings
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.scanner.ParsedQrPayload
import com.example.data.scanner.QrPayloadParser
import java.util.Calendar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardMetrics(
  val totalScanned: Int = 0,
  val threatsBlocked: Int = 0,
  val cleanUrls: Int = 0,
  val lastScanTimestamp: Long? = null,
)

data class DayActivityBar(
  val label: String,
  val totalCount: Int,
  val hasThreat: Boolean,
)

data class SecurityActivitySummary(
  val weeklyScans: Int = 0,
  val threatsBlocked: Int = 0,
  val phishingCount: Int = 0,
  val malwareCount: Int = 0,
  val suspiciousRedirectCount: Int = 0,
  val dailyBars: List<DayActivityBar> = emptyList(),
  val recentSecurityEvents: List<ScanRecordEntity> = emptyList(),
)

sealed interface QrScannerUiState {
  data object Scanning : QrScannerUiState

  data class Inspecting(
    val rawUrl: String,
    val extractedDomain: String,
    val sourceLabel: String,
  ) : QrScannerUiState

  data class UrlPreview(
    val record: ScanRecordEntity,
    val extractedDomain: String,
    val finalDomain: String,
    val sourceLabel: String,
  ) : QrScannerUiState

  data class TextPayload(
    val content: String,
    val typeLabel: String,
    val sourceLabel: String,
  ) : QrScannerUiState

  data class Error(val message: String) : QrScannerUiState
}

class UrlGuardViewModel(application: Application) : AndroidViewModel(application) {
  private val repository: UrlGuardRepository

  init {
    val db = UrlGuardDatabase.getInstance(application)
    val prefs = UserPreferencesRepository(application)
    repository = UrlGuardRepository(db.urlGuardDao(), prefs)
  }

  val allScans: StateFlow<List<ScanRecordEntity>> =
    repository.allScans.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val trustedDomains: StateFlow<List<TrustedDomainEntity>> =
    repository.allTrustedDomains.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val settings: StateFlow<SecuritySettings> =
    repository.securitySettings.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = SecuritySettings(),
    )

  val dashboardMetrics: StateFlow<DashboardMetrics> =
    allScans
      .combine(settings) { scans, _ ->
        DashboardMetrics(
          totalScanned = scans.size,
          threatsBlocked = scans.count { it.verdict == UrlVerdict.DANGEROUS },
          cleanUrls = scans.count { it.verdict == UrlVerdict.SAFE },
          lastScanTimestamp = scans.firstOrNull()?.timestampMillis,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardMetrics(),
      )

  val securityActivitySummary: StateFlow<SecurityActivitySummary> =
    allScans
      .combine(settings) { scans, _ ->
        val weekAgo = System.currentTimeMillis() - 7L * 86_400_000L
        val weekScans = scans.filter { it.timestampMillis >= weekAgo }
        val phishing = weekScans.count { it.threatCategory == ThreatCategory.PHISHING }
        val malware = weekScans.count { it.threatCategory == ThreatCategory.MALWARE }
        val redirects = weekScans.count { it.threatCategory == ThreatCategory.SUSPICIOUS_REDIRECT }

        val dayLabels = listOf("M", "T", "W", "T", "F", "S", "S")
        val cal = Calendar.getInstance()
        val countsByDay = IntArray(7)
        val threatByDay = BooleanArray(7)

        weekScans.forEach { record ->
          cal.timeInMillis = record.timestampMillis
          val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2..Sat=7
          val idx = (dayOfWeek + 5) % 7
          countsByDay[idx]++
          if (record.verdict == UrlVerdict.DANGEROUS) {
            threatByDay[idx] = true
          }
        }

        val bars =
          dayLabels.mapIndexed { index, label ->
            DayActivityBar(
              label = label,
              totalCount = countsByDay[index],
              hasThreat = threatByDay[index],
            )
          }

        val events =
          scans
            .filter {
              it.verdict == UrlVerdict.DANGEROUS || it.verdict == UrlVerdict.SUSPICIOUS
            }
            .take(8)

        SecurityActivitySummary(
          weeklyScans = weekScans.size,
          threatsBlocked = phishing + malware,
          phishingCount = phishing,
          malwareCount = malware,
          suspiciousRedirectCount = redirects,
          dailyBars = bars,
          recentSecurityEvents = events,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SecurityActivitySummary(),
      )

  private val _scannerInput = MutableStateFlow("https://account-verify-portal.net/session?token=4819")
  val scannerInput: StateFlow<String> = _scannerInput.asStateFlow()

  private val _homeQuickUrl = MutableStateFlow("")
  val homeQuickUrl: StateFlow<String> = _homeQuickUrl.asStateFlow()

  private val _scanProgress = MutableStateFlow<ScanProgressState?>(null)
  val scanProgress: StateFlow<ScanProgressState?> = _scanProgress.asStateFlow()

  private val _pendingIncomingSharedUrl = MutableStateFlow<String?>(null)
  val pendingIncomingSharedUrl: StateFlow<String?> = _pendingIncomingSharedUrl.asStateFlow()

  private val _qrScannerState = MutableStateFlow<QrScannerUiState>(QrScannerUiState.Scanning)
  val qrScannerState: StateFlow<QrScannerUiState> = _qrScannerState.asStateFlow()

  private var activeScanJob: Job? = null
  private var activeQrInspectionJob: Job? = null

  fun updateScannerInput(url: String) {
    _scannerInput.value = url
  }

  fun updateHomeQuickUrl(url: String) {
    _homeQuickUrl.value = url
  }

  fun handleIncomingSharedText(sharedText: String) {
    val urlRegex = Regex("""https?://[^\s<>"]+""", RegexOption.IGNORE_CASE)
    val extracted = urlRegex.find(sharedText)?.value ?: sharedText.trim()
    if (extracted.isNotBlank()) {
      _scannerInput.value = extracted
      _pendingIncomingSharedUrl.value = extracted
    }
  }

  fun consumePendingSharedUrl() {
    _pendingIncomingSharedUrl.value = null
  }

  fun startUrlScan(
    rawUrl: String,
    source: String = "MANUAL",
    onCompleted: (Long) -> Unit,
  ) {
    val trimmed = rawUrl.trim()
    if (trimmed.isEmpty()) return

    activeScanJob?.cancel()
    _scannerInput.value = trimmed
    activeScanJob =
      viewModelScope.launch {
        try {
          val result =
            repository.scanAndSaveUrl(rawUrl = trimmed, source = source) { progress ->
              _scanProgress.value = progress
            }
          _scanProgress.value = null
          onCompleted(result.id)
        } catch (_: CancellationException) {
          _scanProgress.value = null
        }
      }
  }

  fun cancelActiveScan() {
    activeScanJob?.cancel()
    activeScanJob = null
    _scanProgress.value = null
  }

  fun processQrPayload(
    rawPayload: String,
    sourceLabel: String = "Live Camera",
    forceReplace: Boolean = false,
  ) {
    val current = _qrScannerState.value
    if (!forceReplace && current !is QrScannerUiState.Scanning && current !is QrScannerUiState.Error) {
      return
    }
    when (val parsed = QrPayloadParser.parse(rawPayload)) {
      null -> Unit
      is ParsedQrPayload.PlainText -> {
        activeQrInspectionJob?.cancel()
        _qrScannerState.value =
          QrScannerUiState.TextPayload(
            content = parsed.rawPayload,
            typeLabel = parsed.payloadTypeLabel,
            sourceLabel = sourceLabel,
          )
      }
      is ParsedQrPayload.WebUrl -> {
        activeQrInspectionJob?.cancel()
        _qrScannerState.value =
          QrScannerUiState.Inspecting(
            rawUrl = parsed.normalizedUrl,
            extractedDomain = parsed.hostDomain,
            sourceLabel = sourceLabel,
          )
        activeQrInspectionJob =
          viewModelScope.launch {
            try {
              val saved =
                repository.scanAndSaveUrl(rawUrl = parsed.normalizedUrl, source = "QR_CODE") {}
              val finalDomain = QrPayloadParser.extractHost(saved.finalUrl).ifBlank { parsed.hostDomain }
              _qrScannerState.value =
                QrScannerUiState.UrlPreview(
                  record = saved,
                  extractedDomain = parsed.hostDomain,
                  finalDomain = finalDomain,
                  sourceLabel = sourceLabel,
                )
            } catch (_: CancellationException) {
              // Reset handled by caller
            } catch (_: Exception) {
              _qrScannerState.value =
                QrScannerUiState.Error("Unable to inspect QR link. Tap Scan Again to retry.")
            }
          }
      }
    }
  }

  fun retryQrInspection(rawUrl: String) {
    processQrPayload(rawPayload = rawUrl, sourceLabel = "Retry Inspection", forceReplace = true)
  }

  fun setQrScannerError(message: String) {
    _qrScannerState.value = QrScannerUiState.Error(message)
  }

  fun resetQrScanner() {
    activeQrInspectionJob?.cancel()
    activeQrInspectionJob = null
    _qrScannerState.value = QrScannerUiState.Scanning
  }

  fun getScanById(id: Long): Flow<ScanRecordEntity?> = repository.getScanById(id)

  fun deleteScan(id: Long) {
    viewModelScope.launch { repository.deleteScan(id) }
  }

  fun clearHistory() {
    viewModelScope.launch { repository.clearHistory() }
  }

  fun addTrustedDomain(domain: String, onResult: (Boolean) -> Unit = {}) {
    viewModelScope.launch {
      val ok = repository.addTrustedDomain(domain)
      onResult(ok)
    }
  }

  fun removeTrustedDomain(domain: String) {
    viewModelScope.launch { repository.removeTrustedDomain(domain) }
  }

  fun completeOnboarding() {
    viewModelScope.launch { repository.setOnboardingCompleted(true) }
  }

  fun resetOnboarding() {
    viewModelScope.launch { repository.setOnboardingCompleted(false) }
  }

  fun setProtectionActive(enabled: Boolean) {
    viewModelScope.launch { repository.setProtectionActive(enabled) }
  }

  fun setBlockDangerousByDefault(enabled: Boolean) {
    viewModelScope.launch { repository.setBlockDangerousByDefault(enabled) }
  }

  fun setFollowRedirects(enabled: Boolean) {
    viewModelScope.launch { repository.setFollowRedirects(enabled) }
  }

  fun setShareIntentInspection(enabled: Boolean) {
    viewModelScope.launch { repository.setShareIntentInspection(enabled) }
  }
}
