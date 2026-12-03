package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.UrlGuardViewModel
import com.example.ui.components.UrlGuardBottomBar
import com.example.ui.components.UrlGuardNavRail
import com.example.ui.navigation.Routes
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.QrScannerScreen
import com.example.ui.screens.ScanHistoryScreen
import com.example.ui.screens.ScanResultScreen
import com.example.ui.screens.SecurityActivityScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TrustedWebsitesScreen
import com.example.ui.screens.UrlScannerScreen
import com.example.ui.theme.UrlGuardTheme

class MainActivity : ComponentActivity() {
  private val viewModel: UrlGuardViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
    )
    handleShareIntent(intent)

    setContent {
      UrlGuardTheme {
        UrlGuardApp(viewModel = viewModel)
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleShareIntent(intent)
  }

  private fun handleShareIntent(intent: Intent?) {
    if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
      val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
      if (!sharedText.isNullOrBlank()) {
        viewModel.handleIncomingSharedText(sharedText)
      }
    }
  }
}

@Composable
fun UrlGuardApp(viewModel: UrlGuardViewModel) {
  val navController = rememberNavController()
  val context = LocalContext.current

  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route ?: Routes.SPLASH

  val allScans by viewModel.allScans.collectAsStateWithLifecycle()
  val trustedDomains by viewModel.trustedDomains.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val dashboardMetrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
  val securityActivity by viewModel.securityActivitySummary.collectAsStateWithLifecycle()
  val scannerInput by viewModel.scannerInput.collectAsStateWithLifecycle()
  val homeQuickUrl by viewModel.homeQuickUrl.collectAsStateWithLifecycle()
  val scanProgress by viewModel.scanProgress.collectAsStateWithLifecycle()
  val pendingSharedUrl by viewModel.pendingIncomingSharedUrl.collectAsStateWithLifecycle()
  val qrScannerState by viewModel.qrScannerState.collectAsStateWithLifecycle()

  fun navigateTopTab(route: String) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  fun launchScanAndOpenResult(url: String, source: String) {
    navigateTopTab(Routes.SCANNER)
    viewModel.startUrlScan(rawUrl = url, source = source) { newScanId ->
      navController.navigate(Routes.scanResult(newScanId))
    }
  }

  // Handle incoming Share Intent links automatically when Share Intent Inspection is enabled
  LaunchedEffect(pendingSharedUrl, currentRoute, settings.shareIntentInspection) {
    val shared = pendingSharedUrl
    if (
      shared != null &&
        settings.shareIntentInspection &&
        currentRoute != Routes.SPLASH &&
        currentRoute != Routes.ONBOARDING
    ) {
      viewModel.consumePendingSharedUrl()
      launchScanAndOpenResult(shared, "SHARE_INTENT")
    }
  }

  val showPrimaryChrome =
    currentRoute in setOf(Routes.HOME, Routes.SCANNER, Routes.HISTORY, Routes.SETTINGS)

  BoxWithConstraints(
    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)
  ) {
    val useNavRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = MaterialTheme.colorScheme.surface,
      bottomBar = {
        if (showPrimaryChrome && !useNavRail) {
          UrlGuardBottomBar(
            currentRoute = currentRoute,
            onNavigate = ::navigateTopTab,
          )
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize()) {
        if (showPrimaryChrome && useNavRail) {
          UrlGuardNavRail(
            currentRoute = currentRoute,
            onNavigate = ::navigateTopTab,
          )
        }

        Box(
          modifier =
            Modifier.weight(1f)
              .fillMaxSize()
              .padding(bottom = if (showPrimaryChrome && !useNavRail) innerPadding.calculateBottomPadding() else 0.dp)
        ) {
          NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
          ) {
            composable(Routes.SPLASH) {
              SplashScreen(
                onFinished = {
                  val destination =
                    if (settings.hasCompletedOnboarding) Routes.HOME else Routes.ONBOARDING
                  navController.navigate(destination) {
                    popUpTo(Routes.SPLASH) { inclusive = true }
                  }
                }
              )
            }

            composable(Routes.ONBOARDING) {
              OnboardingScreen(
                onFinish = {
                  viewModel.completeOnboarding()
                  navController.navigate(Routes.HOME) {
                    popUpTo(Routes.ONBOARDING) { inclusive = true }
                  }
                }
              )
            }

            composable(Routes.HOME) {
              HomeDashboardScreen(
                quickUrl = homeQuickUrl,
                onQuickUrlChange = viewModel::updateHomeQuickUrl,
                metrics = dashboardMetrics,
                protectionActive = settings.protectionActive,
                recentScans = allScans,
                onScanUrl = { url -> launchScanAndOpenResult(url, "MANUAL") },
                onOpenQrScanner = { navController.navigate(Routes.QR_SCANNER) },
                onOpenSecurityActivity = { navController.navigate(Routes.SECURITY_ACTIVITY) },
                onOpenHistory = { navigateTopTab(Routes.HISTORY) },
                onOpenScanResult = { id -> navController.navigate(Routes.scanResult(id)) },
              )
            }

            composable(Routes.SCANNER) {
              UrlScannerScreen(
                urlInput = scannerInput,
                onUrlInputChange = viewModel::updateScannerInput,
                scanProgress = scanProgress,
                recentScans = allScans,
                onStartScan = { url -> launchScanAndOpenResult(url, "MANUAL") },
                onCancelScan = viewModel::cancelActiveScan,
                onOpenQrScanner = { navController.navigate(Routes.QR_SCANNER) },
                onOpenScanResult = { id -> navController.navigate(Routes.scanResult(id)) },
              )
            }

            composable(Routes.HISTORY) {
              ScanHistoryScreen(
                scans = allScans,
                onOpenScanResult = { id -> navController.navigate(Routes.scanResult(id)) },
                onDeleteScan = viewModel::deleteScan,
                onClearAll = viewModel::clearHistory,
              )
            }

            composable(Routes.SETTINGS) {
              SettingsScreen(
                settings = settings,
                trustedDomainCount = trustedDomains.size,
                onToggleProtection = viewModel::setProtectionActive,
                onToggleBlockDangerous = viewModel::setBlockDangerousByDefault,
                onToggleFollowRedirects = viewModel::setFollowRedirects,
                onToggleShareIntent = viewModel::setShareIntentInspection,
                onOpenTrustedWebsites = { navController.navigate(Routes.TRUSTED_WEBSITES) },
                onOpenSecurityActivity = { navController.navigate(Routes.SECURITY_ACTIVITY) },
                onReplayOnboarding = {
                  viewModel.resetOnboarding()
                  navController.navigate(Routes.ONBOARDING)
                },
              )
            }

            composable(Routes.QR_SCANNER) {
              QrScannerScreen(
                uiState = qrScannerState,
                blockDangerousByDefault = settings.blockDangerousByDefault,
                onBack = { navController.popBackStack() },
                onQrPayloadDetected = viewModel::processQrPayload,
                onRetryInspection = viewModel::retryQrInspection,
                onError = viewModel::setQrScannerError,
                onResetScanner = viewModel::resetQrScanner,
                onOpenFullReport = { scanId -> navController.navigate(Routes.scanResult(scanId)) },
              )
            }

            composable(Routes.SECURITY_ACTIVITY) {
              SecurityActivityScreen(
                summary = securityActivity,
                onBack = { navController.popBackStack() },
                onOpenScanResult = { id -> navController.navigate(Routes.scanResult(id)) },
              )
            }

            composable(Routes.TRUSTED_WEBSITES) {
              TrustedWebsitesScreen(
                domains = trustedDomains,
                onBack = { navController.popBackStack() },
                onAddDomain = viewModel::addTrustedDomain,
                onRemoveDomain = viewModel::removeTrustedDomain,
              )
            }

            composable(
              route = Routes.SCAN_RESULT,
              arguments = listOf(navArgument("scanId") { type = NavType.LongType }),
            ) { entry ->
              val scanId = entry.arguments?.getLong("scanId") ?: -1L
              val record by viewModel.getScanById(scanId).collectAsStateWithLifecycle(initialValue = null)
              ScanResultScreen(
                record = record,
                blockDangerousByDefault = settings.blockDangerousByDefault,
                onBack = { navController.popBackStack() },
                onReturnToSafety = {
                  navController.popBackStack()
                  navigateTopTab(Routes.HOME)
                },
                onRetryScan = { url ->
                  navController.popBackStack()
                  launchScanAndOpenResult(url, "MANUAL")
                },
                onAddTrustedDomain = { url ->
                  viewModel.addTrustedDomain(url) { added ->
                    val message =
                      if (added) "Domain added to Trusted Websites"
                      else "Could not add domain"
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                  }
                },
              )
            }
          }
        }
      }
    }
  }
}
