package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.UrlVerdict
import com.example.ui.QrScannerUiState
import com.example.ui.components.ContextualBackHeader
import com.example.ui.components.DomainPreviewCard
import com.example.ui.components.InspectingDomainCard
import com.example.ui.components.NonUrlPayloadCard
import com.example.ui.components.QrErrorCard
import com.example.ui.components.ScanningStatusCard
import com.example.ui.components.evaluateThreatAssessment
import com.example.ui.components.threatPaletteFor
import com.example.ui.theme.UrlGuardTheme
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import java.util.concurrent.Executors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun QrScannerScreen(
  uiState: QrScannerUiState,
  blockDangerousByDefault: Boolean,
  onBack: () -> Unit,
  onQrPayloadDetected: (payload: String, sourceLabel: String, forceReplace: Boolean) -> Unit,
  onRetryInspection: (String) -> Unit,
  onError: (String) -> Unit,
  onResetScanner: () -> Unit,
  onOpenFullReport: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val clipboardManager = LocalClipboardManager.current
  val hapticFeedback = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()

  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    )
  }
  var torchEnabled by remember { mutableStateOf(false) }
  var hasFlashUnit by remember { mutableStateOf(false) }
  var boundCamera by remember { mutableStateOf<Camera?>(null) }
  var pendingCautionUrl by remember { mutableStateOf<String?>(null) }

  val isScanningActive by rememberUpdatedState(uiState is QrScannerUiState.Scanning)
  val latestOnDetected by rememberUpdatedState(onQrPayloadDetected)

  LaunchedEffect(uiState) {
    if (uiState is QrScannerUiState.Inspecting || uiState is QrScannerUiState.TextPayload) {
      hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      boundCamera?.cameraControl?.enableTorch(false)
    }
  }

  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasCameraPermission = granted
    }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        scope.launch {
          val decoded = withContext(Dispatchers.IO) { decodeQrFromUri(context, uri) }
          if (!decoded.isNullOrBlank()) {
            latestOnDetected(decoded, "Photo Import", true)
          } else {
            onError("No QR code found in the selected photo.")
          }
        }
      }
    }

  fun openBrowserUrl(url: String) {
    runCatching {
      context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }.onFailure {
      Toast.makeText(context, "No browser available to open link", Toast.LENGTH_SHORT).show()
    }
  }

  if (pendingCautionUrl != null) {
    val targetUrl = pendingCautionUrl.orEmpty()
    AlertDialog(
      onDismissRequest = { pendingCautionUrl = null },
      containerColor = UrlGuardTheme.extendedColors.surfaceContainer,
      title = {
        Text(
          text = "Proceed to Unverified Domain?",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      },
      text = {
        Text(
          text =
            "This QR link triggered security warnings. Confirm the domain and avoid entering credentials or payment details.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            pendingCautionUrl = null
            openBrowserUrl(targetUrl)
          }
        ) {
          Text("Open Anyway", color = UrlGuardTheme.extendedColors.warning)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingCautionUrl = null }) {
          Text("Cancel", color = MaterialTheme.colorScheme.primary)
        }
      },
    )
  }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.surface)
        .navigationBarsPadding()
  ) {
    ContextualBackHeader(
      title = "QR Code Scanner",
      onBack = {
        onResetScanner()
        onBack()
      },
      trailingContent = {
        Box(
          modifier =
            Modifier.size(40.dp)
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .background(
                if (torchEnabled) MaterialTheme.colorScheme.primaryContainer
                else UrlGuardTheme.extendedColors.surfaceContainer
              )
              .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
              .clickable(enabled = hasCameraPermission && (!hasFlashUnit || boundCamera != null)) {
                val next = !torchEnabled
                torchEnabled = next
                boundCamera?.cameraControl?.enableTorch(next)
              }
              .testTag("qr_torch_button"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (torchEnabled) Icons.Filled.FlashlightOff else Icons.Filled.FlashlightOn,
            contentDescription = "Toggle flashlight",
            tint =
              if (torchEnabled) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp),
          )
        }
      },
    )

    Column(
      modifier =
        Modifier.fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Camera Viewfinder with Green/Yellow/Red threat border feedback
      val frameBorderColor =
        when (uiState) {
          is QrScannerUiState.UrlPreview -> {
            val spec = evaluateThreatAssessment(uiState.record.verdict, uiState.record.riskScore)
            threatPaletteFor(spec.level).accent
          }
          is QrScannerUiState.Inspecting,
          is QrScannerUiState.TextPayload -> MaterialTheme.colorScheme.primary
          is QrScannerUiState.Error -> MaterialTheme.colorScheme.error
          is QrScannerUiState.Scanning -> MaterialTheme.colorScheme.outline
        }

      Box(
        modifier =
          Modifier.fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(24.dp))
            .background(UrlGuardTheme.extendedColors.surfaceContainerLow)
            .border(1.5.dp, frameBorderColor, RoundedCornerShape(24.dp)),
        contentAlignment = Alignment.Center,
      ) {
        if (hasCameraPermission) {
          val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
          DisposableEffect(Unit) { onDispose { cameraExecutor.shutdown() } }

          AndroidView(
            factory = { ctx ->
              val previewView = PreviewView(ctx)
              val mainExecutor = ContextCompat.getMainExecutor(ctx)
              val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
              cameraProviderFuture.addListener(
                {
                  runCatching {
                    val cameraProvider = cameraProviderFuture.get()
                    val preview =
                      Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                      }
                    val reader =
                      MultiFormatReader().apply {
                        setHints(
                          mapOf(
                            DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                            DecodeHintType.TRY_HARDER to true,
                          )
                        )
                      }
                    val imageAnalysis =
                      ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also { analysis ->
                          analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                            try {
                              if (isScanningActive) {
                                val decoded = decodeQrFromImageProxy(imageProxy, reader)
                                if (!decoded.isNullOrBlank()) {
                                  mainExecutor.execute {
                                    latestOnDetected(decoded, "Live Camera", false)
                                  }
                                }
                              }
                            } finally {
                              imageProxy.close()
                            }
                          }
                        }
                    cameraProvider.unbindAll()
                    val camera =
                      cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalysis,
                      )
                    boundCamera = camera
                    hasFlashUnit = camera.cameraInfo.hasFlashUnit()
                    camera.cameraControl.enableTorch(torchEnabled)
                  }
                },
                mainExecutor,
              )
              previewView
            },
            modifier = Modifier.fillMaxSize(),
          )
        }

        // Corner Frame & Scan Beam Overlay
        Column(
          modifier = Modifier.fillMaxSize().padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Box(modifier = Modifier.size(210.dp), contentAlignment = Alignment.Center) {
            CornerBrackets()
            if (hasCameraPermission && isScanningActive) {
              ScanningLaserBeam()
            } else if (!hasCameraPermission) {
              Icon(
                imageVector = Icons.Filled.QrCode2,
                contentDescription = "QR viewfinder",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(64.dp),
              )
            } else if (!isScanningActive) {
              Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                shape = CircleShape,
                border = BorderStroke(1.dp, frameBorderColor),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.QrCodeScanner,
                    contentDescription = null,
                    tint = frameBorderColor,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = "QR Captured",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          Text(
            text =
              if (isScanningActive)
                "Align a QR code inside the frame to inspect its domain automatically."
              else "Preview paused. Review the threat assessment below or tap Scan Again.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )

          if (!hasCameraPermission) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(
                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("qr_grant_camera_button"),
              ) {
                Text(
                  text = "Enable Camera",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              OutlinedButton(
                onClick = {
                  photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                  )
                },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("qr_pick_image_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.PhotoLibrary,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "From Photo",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }
        }
      }

      if (hasCameraPermission) {
        OutlinedButton(
          onClick = {
            photoPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          },
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("qr_pick_image_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.PhotoLibrary,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Decode QR from Screenshot / Photo",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      AnimatedContent(targetState = uiState, label = "qr_preview_state") { state ->
        when (state) {
          is QrScannerUiState.Scanning -> ScanningStatusCard()
          is QrScannerUiState.Inspecting ->
            InspectingDomainCard(state = state, onCancel = onResetScanner)
          is QrScannerUiState.UrlPreview ->
            DomainPreviewCard(
              state = state,
              blockDangerousByDefault = blockDangerousByDefault,
              onOpenLink = { url ->
                if (state.record.verdict == UrlVerdict.SUSPICIOUS) {
                  pendingCautionUrl = url
                } else {
                  openBrowserUrl(url)
                }
              },
              onRetry = { onRetryInspection(state.record.originalUrl) },
              onOpenFullReport = { onOpenFullReport(state.record.id) },
              onScanAgain = onResetScanner,
            )
          is QrScannerUiState.TextPayload ->
            NonUrlPayloadCard(
              state = state,
              onCopyText = {
                clipboardManager.setText(AnnotatedString(state.content))
                Toast.makeText(context, "Copied QR text", Toast.LENGTH_SHORT).show()
              },
              onScanAgain = onResetScanner,
            )
          is QrScannerUiState.Error ->
            QrErrorCard(message = state.message, onResume = onResetScanner)
        }
      }

      Text(
        text = "Camera access is used only while this scanner is open.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

@Composable
private fun ScanningLaserBeam() {
  val beamColor = MaterialTheme.colorScheme.primary
  val transition = rememberInfiniteTransition(label = "qr_laser")
  val yFraction by
    transition.animateFloat(
      initialValue = 0.12f,
      targetValue = 0.88f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "laser_y",
    )

  Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
    val y = size.height * yFraction
    drawLine(
      color = beamColor.copy(alpha = 0.85f),
      start = Offset(0f, y),
      end = Offset(size.width, y),
      strokeWidth = 2.5.dp.toPx(),
    )
  }
}

@Composable
private fun CornerBrackets() {
  val strokeColor = MaterialTheme.colorScheme.primary
  Canvas(modifier = Modifier.fillMaxSize()) {
    val strokePx = 4.dp.toPx()
    val cornerLen = 28.dp.toPx()
    val w = size.width
    val h = size.height

    drawLine(strokeColor, Offset(0f, 0f), Offset(cornerLen, 0f), strokeWidth = strokePx)
    drawLine(strokeColor, Offset(0f, 0f), Offset(0f, cornerLen), strokeWidth = strokePx)

    drawLine(strokeColor, Offset(w - cornerLen, 0f), Offset(w, 0f), strokeWidth = strokePx)
    drawLine(strokeColor, Offset(w, 0f), Offset(w, cornerLen), strokeWidth = strokePx)

    drawLine(strokeColor, Offset(0f, h - cornerLen), Offset(0f, h), strokeWidth = strokePx)
    drawLine(strokeColor, Offset(0f, h), Offset(cornerLen, h), strokeWidth = strokePx)

    drawLine(strokeColor, Offset(w - cornerLen, h), Offset(w, h), strokeWidth = strokePx)
    drawLine(strokeColor, Offset(w, h - cornerLen), Offset(w, h), strokeWidth = strokePx)
  }
}

private fun decodeQrFromImageProxy(
  imageProxy: ImageProxy,
  reader: MultiFormatReader,
): String? {
  val plane = imageProxy.planes.firstOrNull() ?: return null
  val width = imageProxy.width
  val height = imageProxy.height
  val buffer = plane.buffer
  val rowStride = plane.rowStride
  val pixelStride = plane.pixelStride

  val yData =
    if (pixelStride == 1 && rowStride == width) {
      ByteArray(buffer.remaining()).also { buffer.get(it) }
    } else {
      val rowBuffer = ByteArray(rowStride)
      val out = ByteArray(width * height)
      for (row in 0 until height) {
        val bytesToRead = minOf(rowStride, buffer.remaining())
        buffer.get(rowBuffer, 0, bytesToRead)
        if (pixelStride == 1) {
          System.arraycopy(rowBuffer, 0, out, row * width, width)
        } else {
          for (col in 0 until width) {
            out[row * width + col] = rowBuffer[col * pixelStride]
          }
        }
      }
      out
    }

  val source =
    PlanarYUVLuminanceSource(yData, width, height, 0, 0, width, height, false)
  return runCatching {
      reader.decodeWithState(BinaryBitmap(HybridBinarizer(source))).text
    }
    .also { reader.reset() }
    .getOrNull()
}

@Suppress("DEPRECATION")
private fun decodeQrFromUri(context: Context, uri: Uri): String? {
  return runCatching {
      val bitmap: Bitmap =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
          val source = ImageDecoder.createSource(context.contentResolver, uri)
          ImageDecoder.decodeBitmap(source) { decoder, _, _ -> decoder.isMutableRequired = true }
            .copy(Bitmap.Config.ARGB_8888, false)
        } else {
          MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
      val width = bitmap.width
      val height = bitmap.height
      val pixels = IntArray(width * height)
      bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
      val source = RGBLuminanceSource(width, height, pixels)
      val reader =
        MultiFormatReader().apply {
          setHints(
            mapOf(
              DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
              DecodeHintType.TRY_HARDER to true,
              DecodeHintType.ALSO_INVERTED to true,
            )
          )
        }
      reader.decode(BinaryBitmap(HybridBinarizer(source))).text
    }
    .getOrNull()
}
