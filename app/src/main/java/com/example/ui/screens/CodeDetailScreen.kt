package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.crypto.TotpGenerator
import com.example.model.OnyxAccount
import com.example.ui.components.CapsuleCloseButton
import com.example.ui.components.CardShape
import com.example.ui.components.FloatingHeaderCapsule
import com.example.ui.components.OnyxAtmosphericBackground
import com.example.ui.components.OnyxCodeTimerGlow
import com.example.ui.components.ProgressiveTopBlurOverlay
import com.example.ui.components.onyxCardSurface
import com.example.ui.components.progressiveTopBlurContent
import com.example.ui.theme.*

@Composable
fun CodeDetailScreen(
    account: OnyxAccount,
    currentTimeSeconds: Long,
    isCopied: Boolean,
    onBack: () -> Unit,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val code = TotpGenerator.generateTotpOrNull(
        secretBase32 = account.secret,
        timeSeconds = currentTimeSeconds,
        period = account.period,
        digits = account.digits,
        algorithm = account.algorithm
    )
    val invalidCodeLabel = stringResource(R.string.invalid_code_label)
    val formattedCode = code?.let { TotpGenerator.formatCodeWithDot(it) } ?: invalidCodeLabel
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val remainingSeconds = TotpGenerator.getRemainingSeconds(account.period, currentTimeSeconds)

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

            // Hero Timer Area (keeps exact 220dp footprint; ring replaced by digit glow + elliptical halo)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { contentAreaWidthPx = it.width.toFloat() },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier.size(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val codeFontSize = if (account.digits >= 8) 38.sp else 46.sp
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            OnyxCodeTimerGlow(
                                accountKey = account.id,
                                formattedCode = formattedCode,
                                remainingSeconds = remainingSeconds,
                                period = account.period,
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
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = account.issuer,
                            fontFamily = ThmanyahSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp,
                            color = Label
                        )
                        Text(
                            text = account.accountName,
                            fontFamily = ThmanyahSerifTextFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 13.sp,
                            color = SecondaryLabel
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Action Buttons
            Button(
                onClick = onCopy,
                modifier = Modifier
                    .testTag("detail_copy_button")
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(percent = 50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OnyxAccent,
                    contentColor = OnOnyxAccent
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isCopied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                        tint = OnOnyxAccent
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(if (isCopied) R.string.detail_copied else R.string.detail_copy_code),
                        fontFamily = ThmanyahSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp,
                        color = OnOnyxAccent,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = onEdit,
                modifier = Modifier
                    .testTag("detail_secondary_edit_button")
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(percent = 50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SecondarySystemBackground,
                    contentColor = Label
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp)
            ) {
                Text(
                    text = stringResource(R.string.detail_edit),
                    fontFamily = ThmanyahSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp,
                    color = Label,
                    maxLines = 1,
                    softWrap = false
                )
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
                    DetailRow(label = stringResource(R.string.detail_row_type), value = "TOTP · ${account.algorithm}", isCode = true)
                    HorizontalDivider(thickness = 0.5.dp, color = Separator, modifier = Modifier.padding(horizontal = 16.dp))
                    DetailRow(label = stringResource(R.string.detail_row_digits), value = "${account.digits}", isCode = true)
                    HorizontalDivider(thickness = 0.5.dp, color = Separator, modifier = Modifier.padding(horizontal = 16.dp))
                    DetailRow(
                        label = stringResource(R.string.detail_row_period),
                        value = pluralStringResource(R.plurals.seconds_value, account.period, account.period),
                        isCode = false
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = Separator, modifier = Modifier.padding(horizontal = 16.dp))
                    DetailRow(label = stringResource(R.string.detail_row_added), value = account.addedDate.ifBlank { "—" }, isCode = false)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Destructive action — real deletion with confirmation.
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

            Spacer(modifier = Modifier.height(32.dp))
        }

        if (showDeleteConfirm) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirm = false },
                containerColor = SecondarySystemBackground,
                shape = CardShape,
                title = {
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
            trailingIcon = {
                CapsuleCloseButton(onClick = onBack, testTag = "detail_back_button")
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(20f)
        )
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
