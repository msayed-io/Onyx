package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.crypto.MigrationPayloadEncoder
import com.example.crypto.QrCodeGenerator
import com.example.ui.components.CardShape
import com.example.ui.components.ConfigureEdgeToEdgeDialogWindow
import com.example.ui.components.OnyxHorizontalText
import com.example.ui.components.onyxCardSurface
import com.example.ui.theme.AppleContinuousRoundedShape
import com.example.ui.theme.Label
import com.example.ui.theme.OnOnyxAccent
import com.example.ui.theme.OnyxAccent
import com.example.ui.theme.OnyxShapes
import com.example.ui.theme.SecondaryLabel
import com.example.ui.theme.SecondarySystemBackground
import com.example.ui.theme.SystemOrange
import com.example.ui.theme.SystemRed
import com.example.ui.theme.TertiaryLabel
import com.example.ui.theme.TertiarySystemBackground
import com.example.ui.theme.ThmanyahSansFamily
import com.example.ui.theme.ThmanyahSerifDisplayFamily
import com.example.ui.theme.ThmanyahSerifTextFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Bottom sheet displaying one or more `otpauth-migration://` QR codes in Onyx's signature
 * continuous-squircle sheet aesthetic. Single-batch exports show Cancel + Done; multi-batch
 * exports show Cancel + Next until the final code, which transitions to Done.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrExportBottomSheet(
    batches: List<MigrationPayloadEncoder.ExportBatch>,
    skippedCount: Int,
    onDismiss: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (batches.isEmpty()) return

    var currentIndex by remember(batches) { mutableIntStateOf(0) }
    val safeIndex = currentIndex.coerceIn(0, batches.lastIndex)
    val totalBatches = batches.size
    val isLastBatch = safeIndex >= totalBatches - 1

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = OnyxShapes.BottomSheet,
        containerColor = SecondarySystemBackground,
        tonalElevation = 0.dp,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 4.dp)
                    .width(36.dp)
                    .height(5.dp)
                    .background(SecondaryLabel, CircleShape)
            )
        },
        modifier = modifier
    ) {
        ConfigureEdgeToEdgeDialogWindow()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            OnyxHorizontalText(
                text = stringResource(R.string.qr_export_sheet_title),
                fontFamily = ThmanyahSerifDisplayFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = Label,
                minFontSize = 17.sp
            )
            Text(
                text = if (totalBatches == 1) {
                    stringResource(R.string.qr_export_sheet_subtitle_single)
                } else {
                    stringResource(
                        R.string.qr_export_sheet_subtitle_multi,
                        safeIndex + 1,
                        totalBatches
                    )
                },
                fontFamily = ThmanyahSerifTextFamily,
                fontSize = 14.sp,
                color = SecondaryLabel,
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
            )

            // Batch header pill + step dots when split into multiple QR codes
            if (totalBatches > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .onyxCardSurface(CircleShape, elevated = true)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.qr_export_batch_badge,
                                safeIndex + 1,
                                totalBatches
                            ),
                            fontFamily = ThmanyahSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = OnyxAccent
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(totalBatches) { idx ->
                            val active = idx == safeIndex
                            Box(
                                modifier = Modifier
                                    .height(6.dp)
                                    .width(if (active) 18.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(if (active) OnyxAccent else TertiaryLabel)
                            )
                        }
                    }

                    if (safeIndex > 0) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { currentIndex = (safeIndex - 1).coerceAtLeast(0) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("qr_export_prev_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                contentDescription = null,
                                tint = OnyxAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = stringResource(R.string.qr_export_previous),
                                fontFamily = ThmanyahSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = OnyxAccent
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(48.dp))
                    }
                }
            }

            // QR Code Card
            AnimatedContent(
                targetState = safeIndex,
                transitionSpec = {
                    fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(160))
                },
                label = "qr_export_batch"
            ) { index ->
                val batch = batches[index]
                val qrBitmap by produceState<Bitmap?>(initialValue = null, key1 = batch.uri) {
                    value = withContext(Dispatchers.Default) {
                        QrCodeGenerator.generateBitmap(batch.uri, sizePx = 720)
                    }
                }
                val batchCountText = pluralStringResource(
                    R.plurals.accounts_count,
                    batch.accounts.size,
                    batch.accounts.size
                )
                val previewNames = remember(batch) {
                    val shown = batch.accounts.take(3).map { acc ->
                        acc.issuer.ifBlank { acc.accountName }
                    }
                    val extra = batch.accounts.size - shown.size
                    if (extra > 0) "${shown.joinToString(" · ")} (+$extra)" else shown.joinToString(" · ")
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onyxCardSurface(CardShape, elevated = true)
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(228.dp)
                            .clip(AppleContinuousRoundedShape(20.dp))
                            .background(Color.White)
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = qrBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = stringResource(
                                    R.string.qr_export_qr_cd,
                                    index + 1,
                                    totalBatches
                                ),
                                contentScale = ContentScale.Fit,
                                filterQuality = FilterQuality.None,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("qr_export_code_image")
                            )
                        } else {
                            CircularProgressIndicator(
                                color = OnyxAccent,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = if (previewNames.isNotBlank()) "$batchCountText · $previewNames" else batchCountText,
                        fontFamily = ThmanyahSansFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = SecondaryLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = OnyxAccent,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.qr_export_security_notice),
                    fontFamily = ThmanyahSerifTextFamily,
                    fontSize = 12.sp,
                    color = TertiaryLabel
                )
            }

            if (skippedCount > 0) {
                Text(
                    text = stringResource(R.string.qr_export_skipped_invalid, skippedCount),
                    fontFamily = ThmanyahSerifTextFamily,
                    fontSize = 12.sp,
                    color = SystemOrange,
                    modifier = Modifier.padding(top = 6.dp, start = 4.dp, end = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Action row: Cancel + Next / Done
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("qr_export_cancel_button"),
                    shape = RoundedCornerShape(percent = 50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TertiarySystemBackground,
                        contentColor = OnyxAccent
                    ),
                    elevation = ButtonDefaults.buttonElevation(0.dp)
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        fontFamily = ThmanyahSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = OnyxAccent,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Button(
                    onClick = {
                        if (!isLastBatch) {
                            currentIndex = safeIndex + 1
                        } else {
                            onDone()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag(if (isLastBatch) "qr_export_done_button" else "qr_export_next_button"),
                    shape = RoundedCornerShape(percent = 50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OnyxAccent,
                        contentColor = OnOnyxAccent
                    ),
                    elevation = ButtonDefaults.buttonElevation(0.dp)
                ) {
                    Text(
                        text = stringResource(
                            if (isLastBatch) R.string.qr_export_done else R.string.qr_export_next
                        ),
                        fontFamily = ThmanyahSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = OnOnyxAccent,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/**
 * Bespoke Onyx popup dialog shown after tapping Done on the QR export sheet, asking whether
 * to keep the exported accounts in Onyx or delete them.
 */
@Composable
fun PostExportActionDialog(
    onKeepAccounts: () -> Unit,
    onRequestDeleteAll: () -> Unit
) {
    Dialog(
        onDismissRequest = onKeepAccounts,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        ConfigureEdgeToEdgeDialogWindow()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 420.dp)
                .onyxCardSurface(CardShape, elevated = false)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(OnyxAccent.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.SwapHoriz,
                    contentDescription = null,
                    tint = OnyxAccent,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.qr_export_after_title),
                fontFamily = ThmanyahSerifDisplayFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = Label,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.qr_export_after_message),
                fontFamily = ThmanyahSerifTextFamily,
                fontSize = 14.sp,
                color = SecondaryLabel,
                textAlign = TextAlign.Center,
                lineHeight = 21.sp
            )

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = onKeepAccounts,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("qr_export_keep_button"),
                shape = RoundedCornerShape(percent = 50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OnyxAccent,
                    contentColor = OnOnyxAccent
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp)
            ) {
                Text(
                    text = stringResource(R.string.qr_export_keep_button),
                    fontFamily = ThmanyahSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = OnOnyxAccent,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = onRequestDeleteAll,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("qr_export_delete_button"),
                shape = RoundedCornerShape(percent = 50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SystemRed.copy(alpha = 0.14f),
                    contentColor = SystemRed
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp)
            ) {
                Text(
                    text = stringResource(R.string.qr_export_delete_button),
                    fontFamily = ThmanyahSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = SystemRed,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * Second-step radical deletion warning dialog explaining that all keys and codes will be
 * permanently and irreversibly erased from Onyx.
 */
@Composable
fun RadicalDeleteConfirmDialog(
    accountsCount: Int,
    onConfirmWipe: () -> Unit,
    onCancel: () -> Unit
) {
    val accountsCountText = pluralStringResource(R.plurals.accounts_count, accountsCount, accountsCount)

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        ConfigureEdgeToEdgeDialogWindow()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 420.dp)
                .onyxCardSurface(CardShape, elevated = false)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(SystemRed.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteForever,
                    contentDescription = null,
                    tint = SystemRed,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.qr_export_wipe_confirm_title),
                fontFamily = ThmanyahSerifDisplayFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = Label,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.qr_export_wipe_confirm_message, accountsCountText),
                fontFamily = ThmanyahSerifTextFamily,
                fontSize = 14.sp,
                color = SecondaryLabel,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = onConfirmWipe,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("qr_export_wipe_confirm_button"),
                shape = RoundedCornerShape(percent = 50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SystemRed,
                    contentColor = Label
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp)
            ) {
                Text(
                    text = stringResource(R.string.qr_export_wipe_confirm_button),
                    fontFamily = ThmanyahSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = Label,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = onCancel,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("qr_export_wipe_cancel_button"),
                shape = RoundedCornerShape(percent = 50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TertiarySystemBackground,
                    contentColor = OnyxAccent
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp)
            ) {
                Text(
                    text = stringResource(R.string.qr_export_wipe_cancel_button),
                    fontFamily = ThmanyahSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = OnyxAccent,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
