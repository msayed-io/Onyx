package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.compose.ui.zIndex
import com.example.R
import com.example.crypto.OtpAuthUriBuilder
import com.example.crypto.QrCodeGenerator
import com.example.crypto.TotpGenerator
import com.example.model.OnyxAccount
import com.example.ui.components.CapsuleCloseButton
import com.example.ui.components.CardShape
import com.example.ui.components.ConfigureEdgeToEdgeDialogWindow
import com.example.ui.components.FloatingHeaderCapsule
import com.example.ui.components.IosSwitch
import com.example.ui.components.OnyxAtmosphericBackground
import com.example.ui.components.OnyxCodeTimerGlow
import com.example.ui.components.OnyxHorizontalText
import com.example.ui.components.ProgressiveTopBlurOverlay
import com.example.ui.components.onyxCardSurface
import com.example.ui.components.progressiveTopBlurContent
import com.example.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun CodeDetailScreen(
    account: OnyxAccount,
    currentTimeSeconds: Long,
    isCopied: Boolean,
    onBack: () -> Unit,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRequestRevealSecret: (onUnlocked: () -> Unit) -> Unit = { it() },
    onCopySecret: (String) -> Unit = {},
    onIncrementHotp: () -> Unit = {},
    isInWidget: Boolean = false,
    onToggleWidget: (Boolean) -> Unit = {},
    isTrashed: Boolean = false,
    trashedDaysRemaining: Int? = null,
    onRestoreFromTrash: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val code = if (isTrashed) {
        null
    } else {
        TotpGenerator.generateCodeForAccountOrNull(
            account = account,
            timeSeconds = currentTimeSeconds
        )
    }
    val invalidCodeLabel = stringResource(R.string.invalid_code_label)
    val formattedCode = code?.let { TotpGenerator.formatCodeWithDot(it) } ?: invalidCodeLabel
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showSecretSheet by remember(account.id) { mutableStateOf(false) }
    val remainingSeconds = TotpGenerator.getRemainingSeconds(account.effectivePeriod, currentTimeSeconds)

    val bgColor = MaterialTheme.colorScheme.background
    val scrollState = rememberScrollState()
    val fadeTriggerPx = with(LocalDensity.current) { 28.dp.toPx().coerceAtLeast(1f) }
    val scrollProgress: () -> Float = { (scrollState.value / fadeTriggerPx).coerceIn(0f, 1f) }
    val topOffset = WindowInsets.statusBars
        .union(WindowInsets.displayCutout)
        .asPaddingValues()
        .calculateTopPadding()
        .coerceAtLeast(14.dp)

    OnyxAtmosphericBackground(
        modifier = modifier,
        topGlowIntensity = 1.05f
    ) {
        var contentAreaWidthPx by remember { mutableFloatStateOf(0f) }
        // Scrollable Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .progressiveTopBlurContent(
                    backgroundColor = bgColor,
                    topOffset = topOffset,
                    scrollProgress = scrollProgress,
                )
                .verticalScroll(scrollState)
                .navigationBarsPadding()
                .padding(top = topOffset + 88.dp, bottom = 32.dp, start = 24.dp, end = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Hero Code / Status Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { contentAreaWidthPx = it.width.toFloat() },
                contentAlignment = Alignment.Center
            ) {
                if (isTrashed) {
                    val days = (trashedDaysRemaining ?: 0).coerceAtLeast(0)
                    val daysText = pluralStringResource(R.plurals.trash_days_remaining, days, days)
                    Box(
                        modifier = Modifier.size(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(R.string.detail_trashed_status_word),
                                fontFamily = ThmanyahSerifDisplayFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 42.sp,
                                color = SecondaryLabel,
                                modifier = Modifier.testTag("detail_trashed_status")
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(percent = 50))
                                    .background(SystemOrange.copy(alpha = 0.14f))
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.detail_trashed_days_badge, daysText),
                                    fontFamily = ThmanyahSerifTextFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp,
                                    color = SystemOrange,
                                    modifier = Modifier.testTag("detail_trashed_days_badge")
                                )
                            }
                        }
                    }
                } else if (account.isHotp) {
                    val codeFontSize = if (account.effectiveDigits >= 8) 38.sp else 46.sp
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                OnyxCodeTimerGlow(
                                    accountKey = "${account.id}_${account.counter}",
                                    formattedCode = formattedCode,
                                    remainingSeconds = 30,
                                    period = 30,
                                    fontSize = codeFontSize,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    showHeroGlow = true,
                                    heroGlowWidthPx = contentAreaWidthPx
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "${stringResource(R.string.hotp_counter_label)} · ${stringResource(R.string.hotp_counter_value, account.counter)}",
                                fontFamily = ThmanyahSerifTextFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 14.sp,
                                color = SecondaryLabel,
                                modifier = Modifier.testTag("detail_hotp_counter_text")
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Button(
                                onClick = onIncrementHotp,
                                modifier = Modifier
                                    .testTag("detail_hotp_next_button")
                                    .height(48.dp),
                                shape = RoundedCornerShape(percent = 50),
                                contentPadding = PaddingValues(horizontal = 18.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SecondarySystemBackground,
                                    contentColor = OnyxAccent
                                ),
                                elevation = ButtonDefaults.buttonElevation(0.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = stringResource(R.string.cd_hotp_next),
                                    modifier = Modifier.size(18.dp),
                                    tint = OnyxAccent
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.hotp_next_code_cta),
                                    fontFamily = ThmanyahSansFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = OnyxAccent
                                )
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier.size(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val codeFontSize = if (account.effectiveDigits >= 8) 38.sp else 46.sp
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                OnyxCodeTimerGlow(
                                    accountKey = account.id,
                                    formattedCode = formattedCode,
                                    remainingSeconds = remainingSeconds,
                                    period = account.effectivePeriod,
                                    fontSize = codeFontSize,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    showHeroGlow = true,
                                    heroGlowWidthPx = contentAreaWidthPx
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = pluralStringResource(R.plurals.seconds_value, remainingSeconds, remainingSeconds),
                                fontFamily = ThmanyahSerifTextFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 14.sp,
                                color = SecondaryLabel
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Account Details Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(TertiarySystemBackground, OnyxShapes.InnerBadge),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = account.badgeLetter,
                        fontFamily = ThmanyahSerifDisplayFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Label
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = account.issuer,
                        fontFamily = ThmanyahSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp,
                        color = Label,
                        style = TextStyle(textDirection = TextDirection.ContentOrLtr)
                    )
                    if (account.accountName.isNotBlank()) {
                        Text(
                            text = account.accountName,
                            fontFamily = ThmanyahSerifTextFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 13.sp,
                            color = SecondaryLabel,
                            style = TextStyle(textDirection = TextDirection.ContentOrLtr)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            if (isTrashed) {
                // Trashed mode: Restore + biometric-gated QR only (Edit button completely removed)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onRestoreFromTrash,
                        modifier = Modifier
                            .testTag("detail_restore_button")
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(percent = 50),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OnyxAccent,
                            contentColor = OnOnyxAccent
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RestoreFromTrash,
                            contentDescription = stringResource(R.string.detail_trashed_restore_cta),
                            modifier = Modifier.size(18.dp),
                            tint = OnOnyxAccent
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        OnyxHorizontalText(
                            text = stringResource(R.string.detail_trashed_restore_cta),
                            fontFamily = ThmanyahSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            minFontSize = 12.sp,
                            color = OnOnyxAccent
                        )
                    }

                    Button(
                        onClick = { onRequestRevealSecret { showSecretSheet = true } },
                        modifier = Modifier
                            .testTag("detail_show_secret_qr_button")
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(percent = 50),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SecondarySystemBackground,
                            contentColor = Label
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.QrCode2,
                            contentDescription = stringResource(R.string.detail_show_secret_qr),
                            modifier = Modifier.size(18.dp),
                            tint = Label
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        OnyxHorizontalText(
                            text = stringResource(R.string.detail_qr_short),
                            fontFamily = ThmanyahSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            minFontSize = 12.sp,
                            color = Label
                        )
                    }
                }
            } else {
                // Active account mode: Compact horizontal capsule action row: Copy · Edit · QR
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onCopy,
                        modifier = Modifier
                            .testTag("detail_copy_button")
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(percent = 50),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OnyxAccent,
                            contentColor = OnOnyxAccent
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp)
                    ) {
                        Icon(
                            imageVector = if (isCopied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(if (isCopied) R.string.detail_copied else R.string.detail_copy_code),
                            modifier = Modifier.size(17.dp),
                            tint = OnOnyxAccent
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        OnyxHorizontalText(
                            text = stringResource(if (isCopied) R.string.detail_copied_short else R.string.detail_copy_short),
                            fontFamily = ThmanyahSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            minFontSize = 11.sp,
                            color = OnOnyxAccent
                        )
                    }

                    Button(
                        onClick = onEdit,
                        modifier = Modifier
                            .testTag("detail_secondary_edit_button")
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(percent = 50),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SecondarySystemBackground,
                            contentColor = Label
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = stringResource(R.string.detail_edit),
                            modifier = Modifier.size(17.dp),
                            tint = Label
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        OnyxHorizontalText(
                            text = stringResource(R.string.detail_edit),
                            fontFamily = ThmanyahSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            minFontSize = 11.sp,
                            color = Label
                        )
                    }

                    Button(
                        onClick = { onRequestRevealSecret { showSecretSheet = true } },
                        modifier = Modifier
                            .testTag("detail_show_secret_qr_button")
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(percent = 50),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SecondarySystemBackground,
                            contentColor = Label
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.QrCode2,
                            contentDescription = stringResource(R.string.detail_show_secret_qr),
                            modifier = Modifier.size(17.dp),
                            tint = Label
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        OnyxHorizontalText(
                            text = stringResource(R.string.detail_qr_short),
                            fontFamily = ThmanyahSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            minFontSize = 11.sp,
                            color = Label
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Grouped Details Card
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.detail_section_title),
                    fontFamily = ThmanyahSerifTextFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    color = SecondaryLabel,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onyxCardSurface(CardShape)
                ) {
                    val typeValue = when {
                        account.isSteam -> "${stringResource(R.string.type_steam)} · SHA-1"
                        account.isHotp -> "${stringResource(R.string.type_hotp)} · ${account.algorithm}"
                        else -> "TOTP · ${account.algorithm}"
                    }
                    DetailRow(label = stringResource(R.string.detail_row_type), value = typeValue, isCode = true)
                    HorizontalDivider(thickness = 0.5.dp, color = Separator, modifier = Modifier.padding(horizontal = 16.dp))

                    val digitsValue = if (account.isSteam) {
                        stringResource(R.string.detail_steam_digits_value)
                    } else {
                        "${account.digits}"
                    }
                    DetailRow(label = stringResource(R.string.detail_row_digits), value = digitsValue, isCode = !account.isSteam)
                    HorizontalDivider(thickness = 0.5.dp, color = Separator, modifier = Modifier.padding(horizontal = 16.dp))

                    if (account.isHotp) {
                        DetailRow(
                            label = stringResource(R.string.hotp_counter_label),
                            value = stringResource(R.string.hotp_counter_value, account.counter),
                            isCode = true
                        )
                    } else {
                        val effectivePeriod = account.effectivePeriod
                        DetailRow(
                            label = stringResource(R.string.detail_row_period),
                            value = pluralStringResource(R.plurals.seconds_value, effectivePeriod, effectivePeriod),
                            isCode = false
                        )
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = Separator, modifier = Modifier.padding(horizontal = 16.dp))
                    DetailRow(label = stringResource(R.string.detail_row_added), value = account.addedDate.ifBlank { "—" }, isCode = false)

                    if (isTrashed) {
                        HorizontalDivider(thickness = 0.5.dp, color = Separator, modifier = Modifier.padding(horizontal = 16.dp))
                        DetailRow(
                            label = stringResource(R.string.detail_trashed_row_status),
                            value = stringResource(R.string.detail_trashed_row_status_value),
                            isCode = false
                        )
                    }
                }
            }

            if (!isTrashed) {
                Spacer(modifier = Modifier.height(20.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onyxCardSurface(CardShape)
                        .testTag("detail_widget_toggle_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { onToggleWidget(!isInWidget) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(OnyxAccent.copy(alpha = 0.15f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Widgets,
                                    contentDescription = null,
                                    tint = OnyxAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                OnyxHorizontalText(
                                    text = stringResource(R.string.detail_widget_toggle_title),
                                    fontFamily = ThmanyahSansFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = Label,
                                    minFontSize = 12.sp
                                )
                                OnyxHorizontalText(
                                    text = stringResource(R.string.detail_widget_toggle_subtitle),
                                    fontFamily = ThmanyahSerifTextFamily,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 11.sp,
                                    color = SecondaryLabel,
                                    minFontSize = 10.sp
                                )
                            }
                        }
                        IosSwitch(
                            checked = isInWidget,
                            onCheckedChange = onToggleWidget,
                            testTag = "detail_widget_switch"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Destructive action — moves account to 30-day Trash with confirmation.
                Button(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier
                        .testTag("detail_delete_button")
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(percent = 50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SystemRed.copy(alpha = 0.14f),
                        contentColor = SystemRed
                    ),
                    elevation = ButtonDefaults.buttonElevation(0.dp)
                ) {
                    Text(
                        text = stringResource(R.string.detail_delete_account),
                        fontFamily = ThmanyahSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp,
                        color = SystemRed,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }

        if (showDeleteConfirm && !isTrashed) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirm = false },
                properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn),
                containerColor = SecondarySystemBackground,
                shape = CardShape,
                title = {
                    ConfigureEdgeToEdgeDialogWindow()
                    Text(
                        text = stringResource(R.string.detail_delete_confirm_title, account.issuer),
                        fontFamily = ThmanyahSerifDisplayFamily,
                        fontWeight = FontWeight.Bold,
                        color = Label
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.detail_delete_confirm_message),
                        fontFamily = ThmanyahSerifTextFamily,
                        color = SecondaryLabel
                    )
                },
                confirmButton = {
                    TextButton(onClick = { showDeleteConfirm = false; onDelete() }, modifier = Modifier.testTag("detail_delete_confirm")) {
                        Text(text = stringResource(R.string.action_delete), fontFamily = ThmanyahSansFamily, fontWeight = FontWeight.SemiBold, color = SystemRed)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirm = false }) {
                        Text(text = stringResource(R.string.action_cancel), fontFamily = ThmanyahSansFamily, color = OnyxAccent)
                    }
                }
            )
        }

        if (showSecretSheet) {
            SingleAccountSecretBottomSheet(
                account = account,
                onCopySecret = { onCopySecret(account.secret) },
                onDismiss = { showSecretSheet = false }
            )
        }

        ProgressiveTopBlurOverlay(
            backgroundColor = bgColor,
            topOffset = topOffset,
            scrollProgress = scrollProgress,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(18f),
        )

        // Floating Top Header Capsule
        FloatingHeaderCapsule(
            title = stringResource(R.string.detail_header_title),
            backButton = {
                CapsuleCloseButton(onClick = onBack, testTag = "detail_back_button")
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(20f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SingleAccountSecretBottomSheet(
    account: OnyxAccount,
    onCopySecret: () -> Unit,
    onDismiss: () -> Unit
) {
    val otpAuthUri = remember(account) { OtpAuthUriBuilder.build(account) }
    val qrBitmap by produceState<Bitmap?>(initialValue = null, key1 = otpAuthUri) {
        value = withContext(Dispatchers.Default) {
            QrCodeGenerator.generateBitmap(otpAuthUri, sizePx = 720)
        }
    }
    val formattedSecret = remember(account.secret) {
        account.secret.trim().uppercase().replace(" ", "").chunked(4).joinToString(" ")
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        properties = ModalBottomSheetProperties(securePolicy = SecureFlagPolicy.SecureOn),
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
        }
    ) {
        ConfigureEdgeToEdgeDialogWindow()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            OnyxHorizontalText(
                text = stringResource(R.string.detail_secret_sheet_title),
                fontFamily = ThmanyahSerifDisplayFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = Label,
                minFontSize = 17.sp
            )
            Text(
                text = stringResource(R.string.detail_secret_sheet_subtitle),
                fontFamily = ThmanyahSerifTextFamily,
                fontSize = 14.sp,
                color = SecondaryLabel,
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onyxCardSurface(CardShape, elevated = true)
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(212.dp)
                        .clip(AppleContinuousRoundedShape(20.dp))
                        .background(Color.White)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = qrBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "${account.issuer} QR",
                            contentScale = ContentScale.Fit,
                            filterQuality = FilterQuality.None,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("detail_secret_qr_image")
                        )
                    } else {
                        CircularProgressIndicator(
                            color = OnyxAccent,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = "${account.issuer} · ${account.accountName}",
                        fontFamily = ThmanyahSansFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = SecondaryLabel,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onyxCardSurface(CardShape, elevated = true)
                    .padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.detail_secret_key_label),
                    fontFamily = ThmanyahSerifTextFamily,
                    fontSize = 12.sp,
                    color = SecondaryLabel
                )
                Spacer(modifier = Modifier.height(6.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = formattedSecret,
                        fontFamily = ThmanyahSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = Label,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        modifier = Modifier.testTag("detail_secret_key_text")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = OnyxAccent,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.detail_secret_security_note),
                    fontFamily = ThmanyahSerifTextFamily,
                    fontSize = 12.sp,
                    color = TertiaryLabel
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onCopySecret,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("detail_copy_secret_button"),
                shape = RoundedCornerShape(percent = 50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OnyxAccent,
                    contentColor = OnOnyxAccent
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = OnOnyxAccent
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.detail_copy_secret),
                    fontFamily = ThmanyahSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("detail_secret_close_button"),
                shape = RoundedCornerShape(percent = 50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TertiarySystemBackground,
                    contentColor = Label
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp)
            ) {
                Text(
                    text = stringResource(R.string.action_ok),
                    fontFamily = ThmanyahSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = Label
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    isCode: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = ThmanyahSansFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            color = Label,
            maxLines = 1,
            softWrap = false
        )

        if (isCode) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = value,
                    fontFamily = ThmanyahSansFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 15.sp,
                    color = SecondaryLabel,
                    maxLines = 1,
                    softWrap = false,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        } else {
            Text(
                text = value,
                fontFamily = ThmanyahSerifTextFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 15.sp,
                color = SecondaryLabel,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
