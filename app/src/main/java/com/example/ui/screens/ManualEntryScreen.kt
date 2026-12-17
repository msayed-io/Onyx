package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.brandicons.BrandIconRegistry
import com.example.brandicons.BrandIconSpec
import com.example.crypto.OtpAuthParser
import com.example.crypto.TotpGenerator
import com.example.model.OnyxAccount
import com.example.ui.components.AccountAvatar
import com.example.ui.components.CapsuleCloseButton
import com.example.ui.components.CardShape
import com.example.ui.components.FloatingHeaderCapsule
import com.example.ui.components.OnyxAtmosphericBackground
import com.example.ui.components.ProgressiveTopBlurOverlay
import com.example.ui.components.onyxCardSurface
import com.example.ui.components.progressiveTopBlurContent
import com.example.ui.theme.CardBorderTop
import com.example.ui.theme.Label
import com.example.ui.theme.OnOnyxAccent
import com.example.ui.theme.OnyxAccent
import com.example.ui.theme.SecondaryLabel
import com.example.ui.theme.Separator
import com.example.ui.theme.SystemGreen
import com.example.ui.theme.SystemRed
import com.example.ui.theme.TertiaryLabel
import com.example.ui.theme.TertiarySystemBackground
import com.example.ui.theme.ThmanyahSansFamily
import com.example.ui.theme.ThmanyahSerifTextFamily

@Composable
fun ManualEntryScreen(
    onCancel: () -> Unit,
    /** Returns null on success or an error message to show. */
    onSave: (issuer: String, account: String, secret: String, algorithm: String, digits: Int, period: Int, type: String, counter: Long, displayName: String) -> String?,
    existing: OnyxAccount? = null,
    modifier: Modifier = Modifier
) {
    // Nothing is pre-filled for a new account. In edit mode the real account values are loaded.
    var displayName by remember { mutableStateOf(existing?.displayName ?: "") }
    var issuer by remember { mutableStateOf(existing?.issuer ?: "") }
    var accountName by remember { mutableStateOf(existing?.accountName ?: "") }
    var secretKey by remember { mutableStateOf(existing?.secret ?: "") }
    var isSecretVisible by remember { mutableStateOf(false) }

    var otpType by remember { mutableStateOf(existing?.let { OnyxAccount.normalizeType(it.type) } ?: OnyxAccount.TYPE_TOTP) }
    var algorithm by remember { mutableStateOf(existing?.algorithm ?: "SHA-1") }
    var digits by remember { mutableIntStateOf(existing?.digits ?: 6) }
    var period by remember { mutableIntStateOf(existing?.period ?: 30) }
    var counterText by remember { mutableStateOf((existing?.counter ?: 0L).toString()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val isEdit = existing != null
    var didUserEditIssuer by remember { mutableStateOf(!existing?.issuer.isNullOrBlank()) }
    var autoInferredIssuer by remember { mutableStateOf<String?>(null) }
    var uriAutofillBrand by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val canSave = (displayName.isNotBlank() || issuer.isNotBlank()) && accountName.isNotBlank() && secretKey.isNotBlank()

    fun tryAutofillFromUri(candidate: String): Boolean {
        val trimmed = candidate.trim()
        if (!trimmed.startsWith("otpauth://", ignoreCase = true) &&
            !trimmed.startsWith("steam://", ignoreCase = true)
        ) {
            return false
        }
        val parsed = runCatching { OtpAuthParser.parse(trimmed, context) }.getOrNull() ?: return false
        issuer = parsed.issuer
        accountName = parsed.accountName
        secretKey = parsed.secret
        otpType = parsed.type
        algorithm = parsed.algorithm
        digits = parsed.digits
        period = parsed.period
        counterText = parsed.counter.toString()
        didUserEditIssuer = true
        autoInferredIssuer = null
        uriAutofillBrand = parsed.issuer
        errorMessage = null
        return true
    }

    val effectivePreviewIssuer = issuer.ifBlank { displayName }
    val matchedBrand = remember(effectivePreviewIssuer, accountName) {
        BrandIconRegistry.match(issuer = effectivePreviewIssuer, accountName = accountName)
    }
    val brandSuggestions = remember(issuer, didUserEditIssuer) {
        val trimmed = issuer.trim()
        if (trimmed.length < 2) {
            emptyList()
        } else {
            val matches = BrandIconRegistry.suggestBrands(trimmed, limit = 5)
            if (matches.size == 1 && matches.first().displayName.equals(trimmed, ignoreCase = true)) {
                emptyList()
            } else {
                matches
            }
        }
    }
    val showRawKeyHint = !isEdit &&
        uriAutofillBrand == null &&
        secretKey.isNotBlank() &&
        TotpGenerator.isValidSecret(secretKey) &&
        displayName.isBlank() &&
        issuer.isBlank() &&
        accountName.isBlank()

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
        topGlowIntensity = 1.0f
    ) {
        // Scrollable Content - padded to avoid overlapping floating capsules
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
                .padding(top = topOffset + 88.dp, bottom = 32.dp, start = 16.dp, end = 16.dp)
        ) {
            Text(
                text = stringResource(if (isEdit) R.string.manual_subtitle_edit else R.string.manual_subtitle_new),
                fontFamily = ThmanyahSerifTextFamily,
                fontSize = 15.sp,
                color = SecondaryLabel,
                modifier = Modifier.padding(start = 8.dp, bottom = 16.dp)
            )

            // Section 1: Account Details
            Text(
                text = stringResource(R.string.manual_section_account),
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
                // Row 1: Display Name (optional label shown outside & in Detail) + live brand avatar preview
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.manual_label_display_name),
                        fontFamily = ThmanyahSansFamily,
                        fontSize = 16.sp,
                        color = Label,
                        modifier = Modifier.width(80.dp)
                    )
                    BasicTextField(
                        value = displayName,
                        onValueChange = { newValue ->
                            if (!tryAutofillFromUri(newValue)) {
                                displayName = newValue
                            }
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = ThmanyahSansFamily,
                            fontSize = 16.sp,
                            color = Label
                        ),
                        cursorBrush = SolidColor(OnyxAccent),
                        modifier = Modifier
                            .testTag("input_display_name")
                            .weight(1f),
                        decorationBox = { inner ->
                            if (displayName.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.manual_placeholder_display_name),
                                    fontFamily = ThmanyahSansFamily,
                                    fontSize = 14.sp,
                                    color = TertiaryLabel
                                )
                            }
                            inner()
                        }
                    )
                    val previewAccount = remember(displayName, effectivePreviewIssuer, accountName, secretKey, otpType, existing) {
                        OnyxAccount(
                            id = existing?.id ?: "manual_preview",
                            issuer = effectivePreviewIssuer,
                            accountName = accountName,
                            secret = secretKey,
                            type = otpType,
                            customIconPath = existing?.customIconPath,
                            customIconVersion = existing?.customIconVersion ?: 0,
                            brandIconSuppressed = existing?.brandIconSuppressed ?: false,
                            displayName = displayName
                        )
                    }
                    AnimatedVisibility(
                        visible = matchedBrand != null || displayName.isNotBlank() || issuer.isNotBlank() || accountName.isNotBlank(),
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Spacer(modifier = Modifier.width(8.dp))
                            AccountAvatar(
                                account = previewAccount,
                                size = 30.dp,
                                badgeFontSize = 13.sp,
                                testTagPrefix = "manual_preview_avatar"
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = Separator, modifier = Modifier.padding(horizontal = 16.dp))

                // Row 2: Issuer (Service name used for offline brand icon matching)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.manual_label_issuer),
                        fontFamily = ThmanyahSansFamily,
                        fontSize = 16.sp,
                        color = Label,
                        modifier = Modifier.width(80.dp)
                    )
                    BasicTextField(
                        value = issuer,
                        onValueChange = { newValue ->
                            if (!tryAutofillFromUri(newValue)) {
                                issuer = newValue
                                uriAutofillBrand = null
                                if (newValue.isBlank()) {
                                    didUserEditIssuer = false
                                    autoInferredIssuer = null
                                } else if (newValue != autoInferredIssuer) {
                                    didUserEditIssuer = true
                                    autoInferredIssuer = null
                                }
                            }
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = ThmanyahSansFamily,
                            fontSize = 16.sp,
                            color = Label
                        ),
                        cursorBrush = SolidColor(OnyxAccent),
                        modifier = Modifier
                            .testTag("input_issuer")
                            .weight(1f),
                        decorationBox = { inner ->
                            if (issuer.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.manual_placeholder_issuer),
                                    fontFamily = ThmanyahSansFamily,
                                    fontSize = 14.sp,
                                    color = TertiaryLabel
                                )
                            }
                            inner()
                        }
                    )
                }

                // Live clickable offline brand suggestions strip
                AnimatedVisibility(
                    visible = brandSuggestions.isNotEmpty(),
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (brand in brandSuggestions) {
                            BrandSuggestionChip(
                                brand = brand,
                                onClick = {
                                    issuer = brand.displayName
                                    didUserEditIssuer = true
                                    autoInferredIssuer = null
                                    uriAutofillBrand = null
                                }
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = Separator, modifier = Modifier.padding(horizontal = 16.dp))

                // Account Row (auto-infers service from known email domains when Issuer wasn't manually set)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.manual_label_account),
                        fontFamily = ThmanyahSansFamily,
                        fontSize = 16.sp,
                        color = Label,
                        modifier = Modifier.width(80.dp)
                    )
                    BasicTextField(
                        value = accountName,
                        onValueChange = { newValue ->
                            if (!tryAutofillFromUri(newValue)) {
                                accountName = newValue
                                uriAutofillBrand = null
                                if (!isEdit && (!didUserEditIssuer || issuer == autoInferredIssuer)) {
                                    val inferred = BrandIconRegistry.inferIssuerFromAccount(newValue)
                                    if (inferred != null) {
                                        issuer = inferred.displayName
                                        autoInferredIssuer = inferred.displayName
                                    } else if (issuer == autoInferredIssuer) {
                                        issuer = ""
                                        autoInferredIssuer = null
                                    }
                                }
                            }
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = ThmanyahSansFamily,
                            fontSize = 15.sp,
                            color = Label,
                            textDirection = TextDirection.ContentOrLtr
                        ),
                        cursorBrush = SolidColor(OnyxAccent),
                        modifier = Modifier
                            .testTag("input_account_name")
                            .weight(1f),
                        decorationBox = { inner ->
                            if (accountName.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.manual_placeholder_account),
                                    fontFamily = ThmanyahSansFamily,
                                    fontSize = 14.sp,
                                    color = TertiaryLabel
                                )
                            }
                            inner()
                        }
                    )
                }

                HorizontalDivider(thickness = 0.5.dp, color = Separator, modifier = Modifier.padding(horizontal = 16.dp))

                // Secret Key Row (supports raw Base32 key OR full otpauth:// / steam:// paste extraction)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .padding(start = 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.manual_label_secret),
                        fontFamily = ThmanyahSansFamily,
                        fontSize = 16.sp,
                        color = Label,
                        modifier = Modifier.width(80.dp)
                    )
                    BasicTextField(
                        value = secretKey,
                        onValueChange = { newValue ->
                            if (!tryAutofillFromUri(newValue)) {
                                secretKey = newValue
                                uriAutofillBrand = null
                            }
                        },
                        singleLine = true,
                        visualTransformation = if (isSecretVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        textStyle = TextStyle(
                            fontFamily = ThmanyahSansFamily,
                            fontSize = 14.sp,
                            letterSpacing = 1.sp,
                            color = Label,
                            textDirection = TextDirection.Ltr
                        ),
                        cursorBrush = SolidColor(OnyxAccent),
                        modifier = Modifier
                            .testTag("input_secret_key")
                            .weight(1f),
                        decorationBox = { inner ->
                            if (secretKey.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.manual_placeholder_secret),
                                    fontFamily = ThmanyahSansFamily,
                                    fontSize = 14.sp,
                                    color = TertiaryLabel
                                )
                            }
                            inner()
                        }
                    )
                    IconButton(onClick = { isSecretVisible = !isSecretVisible }) {
                        Icon(
                            imageVector = if (isSecretVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = stringResource(R.string.cd_toggle_secret_visibility),
                            tint = SecondaryLabel,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // Contextual offline recognition feedback (URI extraction / email inference / honest raw-key note)
            AnimatedVisibility(
                visible = uriAutofillBrand != null || autoInferredIssuer != null || showRawKeyHint,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                when {
                    uriAutofillBrand != null -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, start = 4.dp, end = 4.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(SystemGreen.copy(alpha = 0.12f))
                                .border(0.75.dp, SystemGreen.copy(alpha = 0.32f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                .testTag("manual_uri_autofilled_banner"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = SystemGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.manual_uri_autofilled_banner, uriAutofillBrand.orEmpty()),
                                fontFamily = ThmanyahSansFamily,
                                fontSize = 12.5.sp,
                                color = Label,
                                lineHeight = 17.sp
                            )
                        }
                    }
                    autoInferredIssuer != null -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, start = 4.dp, end = 4.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(OnyxAccent.copy(alpha = 0.12f))
                                .border(0.75.dp, CardBorderTop, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                .testTag("manual_email_inferred_banner"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = OnyxAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.manual_email_inferred_banner, autoInferredIssuer.orEmpty()),
                                fontFamily = ThmanyahSansFamily,
                                fontSize = 12.5.sp,
                                color = SecondaryLabel,
                                lineHeight = 17.sp
                            )
                        }
                    }
                    else -> {
                        Text(
                            text = stringResource(R.string.manual_raw_key_hint),
                            fontFamily = ThmanyahSerifTextFamily,
                            fontSize = 12.sp,
                            color = SecondaryLabel,
                            lineHeight = 17.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, start = 8.dp, end = 8.dp)
                                .testTag("manual_raw_key_hint")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Section 2: Advanced Settings
            Text(
                text = stringResource(R.string.manual_section_advanced),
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
                // Type Row (Cycles: TOTP -> HOTP -> Steam Guard)
                val typeLabel = when (otpType) {
                    OnyxAccount.TYPE_HOTP -> stringResource(R.string.type_hotp)
                    OnyxAccount.TYPE_STEAM -> stringResource(R.string.type_steam)
                    else -> stringResource(R.string.type_totp)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clickable {
                            otpType = when (otpType) {
                                OnyxAccount.TYPE_TOTP -> OnyxAccount.TYPE_HOTP
                                OnyxAccount.TYPE_HOTP -> OnyxAccount.TYPE_STEAM
                                else -> OnyxAccount.TYPE_TOTP
                            }
                            if (otpType == OnyxAccount.TYPE_STEAM) {
                                algorithm = "SHA-1"
                                digits = OnyxAccount.STEAM_DIGITS
                                period = 30
                            } else if (digits !in listOf(6, 8)) {
                                digits = 6
                            }
                        }
                        .padding(horizontal = 16.dp)
                        .testTag("manual_type_row"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = stringResource(R.string.manual_label_type), fontFamily = ThmanyahSansFamily, fontSize = 16.sp, color = Label)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = typeLabel, fontFamily = ThmanyahSansFamily, fontSize = 15.sp, color = OnyxAccent)
                        Icon(imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = SecondaryLabel, modifier = Modifier.size(18.dp))
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = Separator, modifier = Modifier.padding(horizontal = 16.dp))

                // Algorithm Row
                val isSteam = otpType == OnyxAccount.TYPE_STEAM
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .then(
                            if (!isSteam) {
                                Modifier.clickable {
                                    algorithm = when (algorithm) {
                                        "SHA-1" -> "SHA-256"
                                        "SHA-256" -> "SHA-512"
                                        else -> "SHA-1"
                                    }
                                }
                            } else Modifier
                        )
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = stringResource(R.string.manual_label_algorithm), fontFamily = ThmanyahSansFamily, fontSize = 16.sp, color = Label)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = if (isSteam) "SHA-1" else algorithm, fontFamily = ThmanyahSansFamily, fontSize = 15.sp, color = if (isSteam) SecondaryLabel else OnyxAccent)
                        if (!isSteam) {
                            Icon(imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = SecondaryLabel, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = Separator, modifier = Modifier.padding(horizontal = 16.dp))

                // Digits Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .then(
                            if (!isSteam) Modifier.clickable { digits = if (digits == 6) 8 else 6 }
                            else Modifier
                        )
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = stringResource(R.string.manual_label_digits), fontFamily = ThmanyahSansFamily, fontSize = 16.sp, color = Label)
                    Text(
                        text = if (isSteam) stringResource(R.string.detail_steam_digits_value) else "$digits",
                        fontFamily = ThmanyahSansFamily,
                        fontSize = 15.sp,
                        color = if (isSteam) SecondaryLabel else OnyxAccent,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }

                HorizontalDivider(thickness = 0.5.dp, color = Separator, modifier = Modifier.padding(horizontal = 16.dp))

                // Period (TOTP/Steam) or Initial Counter (HOTP)
                if (otpType == OnyxAccount.TYPE_HOTP) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = stringResource(R.string.hotp_counter_label), fontFamily = ThmanyahSansFamily, fontSize = 16.sp, color = Label)
                        BasicTextField(
                            value = counterText,
                            onValueChange = { raw ->
                                val filtered = raw.filter { it.isDigit() }
                                if (filtered.length <= 12) counterText = filtered
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            textStyle = TextStyle(
                                fontFamily = ThmanyahSansFamily,
                                fontSize = 15.sp,
                                color = OnyxAccent,
                                fontFeatureSettings = "tnum",
                                textAlign = TextAlign.End,
                                textDirection = TextDirection.Ltr
                            ),
                            cursorBrush = SolidColor(OnyxAccent),
                            modifier = Modifier
                                .width(96.dp)
                                .testTag("input_hotp_counter"),
                            decorationBox = { inner ->
                                if (counterText.isEmpty()) {
                                    Text(
                                        text = "0",
                                        fontFamily = ThmanyahSansFamily,
                                        fontSize = 15.sp,
                                        color = TertiaryLabel,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                inner()
                            }
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .then(
                                if (!isSteam) {
                                    Modifier.clickable {
                                        period = when (period) {
                                            30 -> 60
                                            60 -> 90
                                            90 -> 15
                                            else -> 30
                                        }
                                    }
                                } else Modifier
                            )
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = stringResource(R.string.manual_label_period), fontFamily = ThmanyahSansFamily, fontSize = 16.sp, color = Label)
                        val shownPeriod = if (isSteam) 30 else period
                        Text(
                            text = pluralStringResource(R.plurals.seconds_value, shownPeriod, shownPeriod),
                            fontFamily = ThmanyahSansFamily,
                            fontSize = 15.sp,
                            color = if (isSteam) SecondaryLabel else OnyxAccent,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            errorMessage?.let { msg ->
                Text(
                    text = msg,
                    fontFamily = ThmanyahSansFamily,
                    fontSize = 13.sp,
                    color = SystemRed,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Text(
                text = stringResource(R.string.manual_keystore_notice),
                fontFamily = ThmanyahSerifTextFamily,
                fontSize = 12.sp,
                color = TertiaryLabel,
                lineHeight = 16.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Bottom CTA Button
            Button(
                onClick = {
                    val parsedCounter = counterText.toLongOrNull() ?: 0L
                    errorMessage = onSave(
                        issuer,
                        accountName,
                        secretKey,
                        if (otpType == OnyxAccount.TYPE_STEAM) "SHA-1" else algorithm,
                        if (otpType == OnyxAccount.TYPE_STEAM) OnyxAccount.STEAM_DIGITS else digits,
                        if (otpType == OnyxAccount.TYPE_TOTP) period else 30,
                        otpType,
                        if (otpType == OnyxAccount.TYPE_HOTP) parsedCounter else 0L,
                        displayName
                    )
                },
                enabled = canSave,
                modifier = Modifier
                    .testTag("manual_entry_bottom_add_button")
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(percent = 50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OnyxAccent,
                    contentColor = OnOnyxAccent,
                    disabledContainerColor = OnyxAccent.copy(alpha = 0.35f),
                    disabledContentColor = OnOnyxAccent.copy(alpha = 0.6f)
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp)
            ) {
                Text(
                    text = stringResource(if (isEdit) R.string.manual_cta_save else R.string.manual_cta_add),
                    fontFamily = ThmanyahSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp,
                    color = OnOnyxAccent,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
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
            title = stringResource(if (isEdit) R.string.manual_header_edit else R.string.manual_header_new),
            backButton = {
                CapsuleCloseButton(
                    onClick = onCancel,
                    testTag = "manual_entry_cancel_button",
                    contentDescription = stringResource(R.string.cd_cancel)
                )
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(20f)
        )
    }
}

@Composable
private fun BrandSuggestionChip(
    brand: BrandIconSpec,
    onClick: () -> Unit
) {
    val previewChipAccount = remember(brand.id) {
        OnyxAccount(
            id = "chip_${brand.id}",
            issuer = brand.displayName,
            accountName = "",
            secret = ""
        )
    }
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(34.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(TertiarySystemBackground, RoundedCornerShape(percent = 50))
            .border(0.75.dp, CardBorderTop.copy(alpha = 0.7f), RoundedCornerShape(percent = 50))
            .clickable(onClick = onClick)
            .testTag("manual_brand_suggestion_${brand.id}")
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AccountAvatar(
            account = previewChipAccount,
            size = 20.dp,
            badgeFontSize = 10.sp
        )
        Text(
            text = brand.displayName,
            fontFamily = ThmanyahSansFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            color = Label,
            maxLines = 1,
            softWrap = false
        )
    }
}

