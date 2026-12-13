package com.example.ui.screens

import android.Manifest
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.example.R
import com.example.camera.QrScannerEngine
import com.example.crypto.MigrationPayloadDecoder
import com.example.ui.components.CapsuleCloseButton
import com.example.ui.components.CardShape
import com.example.ui.components.FloatingHeaderCapsule
import com.example.ui.components.OnyxAtmosphericBackground
import com.example.ui.components.ProgressiveTopBlurOverlay
import com.example.ui.components.onyxCardSurface
import com.example.ui.components.progressiveTopBlurContent
import com.example.ui.theme.Label
import com.example.ui.theme.OnOnyxAccent
import com.example.ui.theme.OnyxAccent
import com.example.ui.theme.SecondaryLabel
import com.example.ui.theme.SystemGreen
import com.example.ui.theme.SystemRed
import com.example.ui.theme.TertiaryLabel
import com.example.ui.theme.TertiarySystemBackground
import com.example.ui.theme.ThmanyahSansFamily
import com.example.ui.theme.ThmanyahSerifDisplayFamily
import com.example.ui.theme.ThmanyahSerifTextFamily
import com.example.viewmodel.OnyxViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun MigrationScannerScreen(
    session: OnyxViewModel.MigrationSessionState,
    onClose: () -> Unit,
    onMigrationScanned: (raw: String) -> OnyxViewModel.MigrationScanOutcome,
    onFinishPartial: () -> Unit,
    modifier: Modifier = Modifier
) {
    var scanError by remember { mutableStateOf<String?>(null) }
    var alreadyScannedHint by remember { mutableStateOf(false) }
    var hintGeneration by remember { mutableIntStateOf(0) }
    val haptic = LocalHapticFeedback.current
    val cameraPermissionState = rememberPermissionState(Manifest.permission.CAMERA)
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val infiniteTransition = rememberInfiniteTransition(label = "scanner_laser")
    val laserOffsetRatio by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laser_y"
    )

    if (cameraPermissionState.status.isGranted) {
        val previewView = remember {
            PreviewView(context).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            }
        }

        val engine = remember(lifecycleOwner, previewView) {
            var engineRef: QrScannerEngine? = null
            QrScannerEngine(lifecycleOwner, previewView) { rawBarcode ->
                if (!MigrationPayloadDecoder.isMigrationUri(rawBarcode)) {
                    scanError = context.getString(R.string.migration_wrong_qr)
                    engineRef?.rescan()
                    return@QrScannerEngine
                }

                when (val outcome = onMigrationScanned(rawBarcode)) {
                    is OnyxViewModel.MigrationScanOutcome.Completed -> {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    is OnyxViewModel.MigrationScanOutcome.ContinueScanning -> {
                        scanError = null
                        if (outcome.alreadyScannedBatch) {
                            alreadyScannedHint = true
                            hintGeneration++
                        } else {
                            alreadyScannedHint = false
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        // Brief pause before re-arming camera so the user has time to switch to the next QR
                        scope.launch {
                            delay(if (outcome.alreadyScannedBatch) 1000L else 700L)
                            engineRef?.rescan()
                        }
                    }
                    is OnyxViewModel.MigrationScanOutcome.Error -> {
                        scanError = outcome.message
                        engineRef?.rescan()
                    }
                }
            }.also { engineRef = it }
        }

        LaunchedEffect(previewView) {
            engine.startCamera()
        }

        DisposableEffect(lifecycleOwner) {
            onDispose { engine.shutdown() }
        }

        LaunchedEffect(hintGeneration) {
            if (alreadyScannedHint) {
                delay(2200)
                alreadyScannedHint = false
            }
        }

        val topOffset = WindowInsets.statusBars
            .union(WindowInsets.displayCutout)
            .asPaddingValues()
            .calculateTopPadding()
            .coerceAtLeast(14.dp)

        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .progressiveTopBlurContent(backgroundColor = Color.Black, topOffset = topOffset)
            ) {
                AndroidView(
                    factory = { previewView },
                    modifier = Modifier.fillMaxSize()
                )

                scanError?.let { msg ->
                    LaunchedEffect(msg) {
                        delay(3500)
                        if (scanError == msg) scanError = null
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 24.dp)
                            .padding(bottom = if (session.totalBatches > 1) 188.dp else 110.dp)
                            .background(SystemRed.copy(alpha = 0.92f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = msg,
                            fontFamily = ThmanyahSansFamily,
                            fontSize = 14.sp,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            ProgressiveTopBlurOverlay(
                backgroundColor = Color.Black,
                topOffset = topOffset,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(18f),
            )

            FloatingHeaderCapsule(
                title = stringResource(R.string.migration_header_title),
                trailingIcon = {
                    CapsuleCloseButton(
                        onClick = onClose,
                        testTag = "migration_close_button",
                        contentDescription = stringResource(R.string.cd_close)
                    )
                },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(20f)
            )

            // Viewfinder Reticle Overlay
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(260.dp)
                        .background(Color.Black.copy(alpha = 0.15f), RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 3.5.dp.toPx()
                        val cornerLen = 32.dp.toPx()
                        val radius = 20.dp.toPx()
                        val w = size.width
                        val h = size.height

                        // Top Right
                        drawLine(OnyxAccent, Offset(w - cornerLen, 0f), Offset(w - radius, 0f), stroke)
                        drawLine(OnyxAccent, Offset(w, radius), Offset(w, cornerLen), stroke)
                        drawArc(OnyxAccent, useCenter = false, startAngle = 270f, sweepAngle = 90f, topLeft = Offset(w - radius * 2, 0f), size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2), style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke))

                        // Top Left
                        drawLine(OnyxAccent, Offset(radius, 0f), Offset(cornerLen, 0f), stroke)
                        drawLine(OnyxAccent, Offset(0f, radius), Offset(0f, cornerLen), stroke)
                        drawArc(OnyxAccent, useCenter = false, startAngle = 180f, sweepAngle = 90f, topLeft = Offset(0f, 0f), size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2), style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke))

                        // Bottom Right
                        drawLine(OnyxAccent, Offset(w - cornerLen, h), Offset(w - radius, h), stroke)
                        drawLine(OnyxAccent, Offset(w, h - radius), Offset(w, h - cornerLen), stroke)
                        drawArc(OnyxAccent, useCenter = false, startAngle = 0f, sweepAngle = 90f, topLeft = Offset(w - radius * 2, h - radius * 2), size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2), style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke))

                        // Bottom Left
                        drawLine(OnyxAccent, Offset(radius, h), Offset(cornerLen, h), stroke)
                        drawLine(OnyxAccent, Offset(0f, h - radius), Offset(0f, h - cornerLen), stroke)
                        drawArc(OnyxAccent, useCenter = false, startAngle = 90f, sweepAngle = 90f, topLeft = Offset(0f, h - radius * 2), size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2), style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke))
                    }

                    val laserY = 16.dp + (228.dp * laserOffsetRatio)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp)
                            .offset(y = laserY - 130.dp)
                            .height(2.5.dp)
                            .shadow(8.dp, CircleShape, spotColor = OnyxAccent)
                            .background(OnyxAccent, CircleShape)
                    )
                }
            }

            // Bottom guidance OR multi-QR batch progress card (keeps camera active like Google Authenticator)
            if (session.totalBatches > 1) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 24.dp, start = 20.dp, end = 20.dp)
                        .fillMaxWidth()
                        .onyxCardSurface(CardShape, elevated = true)
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                        .testTag("migration_batch_progress_card"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = SystemGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                R.string.migration_multi_progress_title,
                                session.scannedIndices.size,
                                session.totalBatches
                            ),
                            fontFamily = ThmanyahSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = Label
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Step pills showing scanned vs pending QR batches
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (idx in 0 until session.totalBatches) {
                            val scanned = idx in session.scannedIndices
                            Box(
                                modifier = Modifier
                                    .height(6.dp)
                                    .width(if (scanned) 20.dp else 10.dp)
                                    .clip(CircleShape)
                                    .background(if (scanned) SystemGreen else TertiaryLabel)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = stringResource(
                            if (alreadyScannedHint) R.string.migration_multi_already_scanned
                            else R.string.migration_multi_scan_next
                        ),
                        fontFamily = ThmanyahSerifTextFamily,
                        fontSize = 13.sp,
                        color = if (alreadyScannedHint) OnyxAccent else SecondaryLabel,
                        textAlign = TextAlign.Center
                    )

                    AnimatedVisibility(visible = session.collectedAccounts.isNotEmpty()) {
                        val collectedCountText = pluralStringResource(
                            R.plurals.accounts_count,
                            session.collectedAccounts.size,
                            session.collectedAccounts.size
                        )
                        Box(
                            modifier = Modifier
                                .padding(top = 10.dp)
                                .clip(CircleShape)
                                .background(TertiarySystemBackground)
                                .clickable(onClick = onFinishPartial)
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                                .testTag("migration_finish_partial_button")
                        ) {
                            Text(
                                text = stringResource(R.string.migration_multi_finish_now, collectedCountText),
                                fontFamily = ThmanyahSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = OnyxAccent
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 32.dp, start = 24.dp, end = 24.dp)
                        .onyxCardSurface(RoundedCornerShape(percent = 50), elevated = true)
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.migration_guidance),
                        fontFamily = ThmanyahSerifTextFamily,
                        fontSize = 13.sp,
                        color = Label,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    } else {
        OnyxAtmosphericBackground(
            modifier = modifier,
            topGlowIntensity = 1.0f
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Text(
                        text = stringResource(R.string.camera_permission_title),
                        fontFamily = ThmanyahSerifDisplayFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Label,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.camera_permission_subtitle),
                        fontFamily = ThmanyahSerifTextFamily,
                        fontSize = 14.sp,
                        color = SecondaryLabel,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = { cameraPermissionState.launchPermissionRequest() },
                        shape = RoundedCornerShape(percent = 50),
                        colors = ButtonDefaults.buttonColors(containerColor = OnyxAccent, contentColor = OnOnyxAccent)
                    ) {
                        Text(text = stringResource(R.string.camera_permission_grant), fontFamily = ThmanyahSansFamily, color = OnOnyxAccent)
                    }
                }
            }
        }
    }
}
