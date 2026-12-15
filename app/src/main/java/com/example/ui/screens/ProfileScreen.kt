package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.ui.components.CapsuleCloseButton
import com.example.ui.components.CardShape
import com.example.ui.components.FloatingHeaderCapsule
import com.example.ui.components.OnyxAtmosphericBackground
import com.example.ui.components.OnyxHorizontalText
import com.example.ui.components.OnyxProfileAvatar
import com.example.ui.components.ProgressiveTopBlurOverlay
import com.example.ui.components.formatBackupTimestamp
import com.example.ui.components.onyxCardSurface
import com.example.ui.components.progressiveTopBlurContent
import com.example.ui.theme.Label
import com.example.ui.theme.OnOnyxAccent
import com.example.ui.theme.OnyxAccent
import com.example.ui.theme.OnyxShapes
import com.example.ui.theme.SecondaryLabel
import com.example.ui.theme.Separator
import com.example.ui.theme.SystemGreen
import com.example.ui.theme.SystemOrange
import com.example.ui.theme.SystemRed
import com.example.ui.theme.TertiaryLabel
import com.example.ui.theme.ThmanyahSansFamily
import com.example.ui.theme.ThmanyahSerifDisplayFamily
import com.example.ui.theme.ThmanyahSerifTextFamily
import com.example.vault.BackupHealthTracker

/**
 * Local Profile & Security Dashboard screen following Onyx's Obsidian & Copper squircle design.
 * Everything is strictly on-device: name in private preferences, avatar in app filesDir via
 * zero-permission Android Photo Picker, plus live hardware/vault security status.
 */
@Composable
fun ProfileScreen(
    profileName: String,
    profileAvatarPath: String?,
    profileAvatarVersion: Int,
    biometricEnabled: Boolean,
    backupHealth: BackupHealthTracker.Status,
    onSaveName: (String) -> Unit,
    onPickAvatar: (Uri) -> Unit,
    onRemoveAvatar: () -> Unit,
    onOpenBackupSync: () -> Unit,
    onSystemPickerLaunched: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val defaultName = stringResource(R.string.settings_profile_default_name)
    val hasSavedName = profileName.trim().isNotEmpty()
    var nameDraft by remember(profileName) { mutableStateOf(profileName) }
    var isNameEditorVisible by remember { mutableStateOf(false) }
    val nameFieldFocusRequester = remember { FocusRequester() }

    BackHandler {
        if (isNameEditorVisible) {
            focusManager.clearFocus()
            nameDraft = profileName
            isNameEditorVisible = false
        } else {
            onBack()
        }
    }

    LaunchedEffect(isNameEditorVisible) {
        if (isNameEditorVisible) {
            nameFieldFocusRequester.requestFocus()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickAvatar(uri)
        }
    }

    val launchAvatarPicker = {
        onSystemPickerLaunched()
        photoPicker.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val saveAndCollapseNameEditor = {
        val cleaned = nameDraft.trim()
        onSaveName(cleaned)
        focusManager.clearFocus()
        keyboardController?.hide()
        isNameEditorVisible = false
        Toast.makeText(
            context,
            context.getString(R.string.profile_saved_toast),
            Toast.LENGTH_SHORT
        ).show()
    }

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
        topGlowIntensity = 1.25f
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .progressiveTopBlurContent(
                    backgroundColor = bgColor,
                    topOffset = topOffset,
                    scrollProgress = scrollProgress
                )
                .verticalScroll(scrollState)
                .navigationBarsPadding()
                .padding(top = topOffset + 88.dp, bottom = 32.dp, start = 16.dp, end = 16.dp)
        ) {
            // ---- Floating Avatar & Name Hero (directly over Onyx's top warm radial glow) ----
            val avatarRingBrush = remember {
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFF8F4C),
                        OnyxAccent,
                        Color(0xFFB33B0A)
                    )
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    OnyxProfileAvatar(
                        displayName = if (isNameEditorVisible) nameDraft else profileName,
                        defaultName = defaultName,
                        avatarPath = profileAvatarPath,
                        avatarVersion = profileAvatarVersion,
                        size = 140.dp,
                        badgeFontSize = 52.sp,
                        ringBrush = avatarRingBrush,
                        ringWidth = 3.dp,
                        shadowElevation = 20.dp,
                        shadowColor = OnyxAccent.copy(alpha = 0.45f),
                        modifier = Modifier
                            .clickable(onClick = launchAvatarPicker)
                            .testTag("profile_avatar_preview")
                    )

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .shadow(
                                elevation = 8.dp,
                                shape = CircleShape,
                                clip = false,
                                ambientColor = Color.Black.copy(alpha = 0.6f),
                                spotColor = Color.Black.copy(alpha = 0.6f)
                            )
                            .clip(CircleShape)
                            .background(bgColor, CircleShape)
                            .border(3.dp, bgColor, CircleShape)
                            .padding(3.dp)
                            .clip(CircleShape)
                            .background(OnyxAccent, CircleShape)
                            .clickable(onClick = launchAvatarPicker)
                            .testTag("profile_camera_badge"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = stringResource(R.string.profile_change_photo),
                            tint = OnOnyxAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                val displayedHeroName = if (isNameEditorVisible) {
                    nameDraft.trim().ifBlank { defaultName }
                } else {
                    profileName.trim().ifBlank { defaultName }
                }
                val containsArabic = displayedHeroName.any { it in '\u0600'..'\u06FF' }
                Text(
                    text = displayedHeroName,
                    fontFamily = ThmanyahSerifDisplayFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                    letterSpacing = if (containsArabic) 0.sp else (-0.5).sp,
                    color = Label,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_hero_name")
                )

                Spacer(modifier = Modifier.height(20.dp))

                val editNameFill = Brush.horizontalGradient(
                    colors = if (isNameEditorVisible) {
                        listOf(OnyxAccent.copy(alpha = 0.28f), OnyxAccent.copy(alpha = 0.16f))
                    } else {
                        listOf(OnyxAccent.copy(alpha = 0.18f), OnyxAccent.copy(alpha = 0.08f))
                    }
                )
                val removePhotoFill = Brush.horizontalGradient(
                    colors = listOf(SystemRed.copy(alpha = 0.18f), SystemRed.copy(alpha = 0.07f))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            if (isNameEditorVisible) {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                nameDraft = profileName
                                isNameEditorVisible = false
                            } else {
                                nameDraft = profileName
                                isNameEditorVisible = true
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(editNameFill, CircleShape)
                            .border(
                                width = 1.dp,
                                color = OnyxAccent.copy(alpha = if (isNameEditorVisible) 0.65f else 0.42f),
                                shape = CircleShape
                            )
                            .testTag("profile_toggle_name_editor_button"),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = OnyxAccent
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp)
                    ) {
                        Icon(
                            imageVector = if (hasSavedName) Icons.Outlined.Edit else Icons.Outlined.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        OnyxHorizontalText(
                            text = stringResource(
                                if (hasSavedName) R.string.profile_edit_name
                                else R.string.profile_add_name
                            ),
                            fontFamily = ThmanyahSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = OnyxAccent,
                            minFontSize = 11.sp
                        )
                    }

                    if (!profileAvatarPath.isNullOrBlank()) {
                        Button(
                            onClick = onRemoveAvatar,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(CircleShape)
                                .background(removePhotoFill, CircleShape)
                                .border(
                                    width = 1.dp,
                                    color = SystemRed.copy(alpha = 0.36f),
                                    shape = CircleShape
                                )
                                .testTag("profile_remove_photo_button"),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = SystemRed
                            ),
                            elevation = ButtonDefaults.buttonElevation(0.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            OnyxHorizontalText(
                                text = stringResource(R.string.profile_remove_photo),
                                fontFamily = ThmanyahSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = SystemRed,
                                minFontSize = 11.sp
                            )
                        }
                    }
                }
            }

            // ---- Collapsible Name Editor Card (unfolds cleanly below Hero Card) ----
            val hasNameChange = nameDraft.trim() != profileName.trim()
            AnimatedVisibility(
                visible = isNameEditorVisible,
                enter = expandVertically(
                    expandFrom = Alignment.Top,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + slideInVertically(
                    initialOffsetY = { -it / 5 },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeIn(animationSpec = tween(durationMillis = 220)),
                exit = shrinkVertically(
                    shrinkTowards = Alignment.Top,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + slideOutVertically(
                    targetOffsetY = { -it / 5 },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeOut(animationSpec = tween(durationMillis = 170)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = stringResource(R.string.profile_name_label),
                        fontFamily = ThmanyahSerifTextFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = SecondaryLabel,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onyxCardSurface(CardShape)
                            .padding(16.dp)
                            .testTag("profile_name_editor_card")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .onyxCardSurface(RoundedCornerShape(percent = 50), elevated = true)
                                .padding(horizontal = 18.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            BasicTextField(
                                value = nameDraft,
                                onValueChange = { if (it.length <= 36) nameDraft = it },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (hasNameChange) {
                                            saveAndCollapseNameEditor()
                                        } else {
                                            focusManager.clearFocus()
                                            keyboardController?.hide()
                                            isNameEditorVisible = false
                                        }
                                    }
                                ),
                                textStyle = TextStyle(
                                    fontFamily = ThmanyahSansFamily,
                                    fontSize = 16.sp,
                                    color = Label
                                ),
                                cursorBrush = SolidColor(OnyxAccent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(nameFieldFocusRequester)
                                    .testTag("profile_name_input"),
                                decorationBox = { inner ->
                                    if (nameDraft.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.profile_name_placeholder),
                                            fontFamily = ThmanyahSansFamily,
                                            fontSize = 15.sp,
                                            color = TertiaryLabel
                                        )
                                    }
                                    inner()
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = saveAndCollapseNameEditor,
                            enabled = hasNameChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_save_name_button"),
                            shape = RoundedCornerShape(percent = 50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OnyxAccent,
                                contentColor = OnOnyxAccent,
                                disabledContainerColor = OnyxAccent.copy(alpha = 0.35f),
                                disabledContentColor = OnOnyxAccent.copy(alpha = 0.65f)
                            ),
                            elevation = ButtonDefaults.buttonElevation(0.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.profile_save_name),
                                fontFamily = ThmanyahSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // ---- Security Dashboard ("لوحة الأمان") ----
            Text(
                text = stringResource(R.string.profile_security_dashboard),
                fontFamily = ThmanyahSerifTextFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = SecondaryLabel,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onyxCardSurface(CardShape)
            ) {
                SecurityStatusRow(
                    icon = Icons.Outlined.Key,
                    iconTint = SystemGreen,
                    title = stringResource(R.string.profile_sec_keystore_title),
                    subtitle = stringResource(R.string.profile_sec_keystore_sub),
                    statusIcon = Icons.Outlined.VerifiedUser,
                    statusTint = SystemGreen
                )

                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = Separator,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                SecurityStatusRow(
                    icon = Icons.Outlined.Fingerprint,
                    iconTint = if (biometricEnabled) SystemGreen else OnyxAccent,
                    title = stringResource(R.string.profile_sec_biometric_title),
                    subtitle = stringResource(
                        if (biometricEnabled) R.string.profile_sec_biometric_on
                        else R.string.profile_sec_biometric_off
                    ),
                    statusIcon = if (biometricEnabled) Icons.Outlined.CheckCircle else Icons.Outlined.VerifiedUser,
                    statusTint = if (biometricEnabled) SystemGreen else OnyxAccent
                )

                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = Separator,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                val backupSub = when (backupHealth.level) {
                    BackupHealthTracker.HealthLevel.NO_ACCOUNTS -> stringResource(R.string.backup_health_empty_title)
                    BackupHealthTracker.HealthLevel.NEVER_BACKED_UP -> {
                        val cnt = pluralStringResource(
                            R.plurals.accounts_count,
                            backupHealth.totalAccounts,
                            backupHealth.totalAccounts
                        )
                        stringResource(R.string.backup_health_never_sub, cnt)
                    }
                    BackupHealthTracker.HealthLevel.NEEDS_UPDATE -> {
                        val ts = formatBackupTimestamp(context, backupHealth.lastBackupTimestampMs)
                        stringResource(R.string.backup_health_needs_sub, backupHealth.unbackedCount, ts)
                    }
                    BackupHealthTracker.HealthLevel.HEALTHY -> {
                        val ts = formatBackupTimestamp(context, backupHealth.lastBackupTimestampMs)
                        stringResource(R.string.backup_health_ok_sub, ts)
                    }
                }
                val backupTint = when (backupHealth.level) {
                    BackupHealthTracker.HealthLevel.HEALTHY -> SystemGreen
                    BackupHealthTracker.HealthLevel.NO_ACCOUNTS -> SecondaryLabel
                    else -> SystemOrange
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenBackupSync() }
                        .padding(16.dp)
                        .testTag("profile_security_backup_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(backupTint.copy(alpha = 0.14f), OnyxShapes.InnerBadge),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (backupHealth.level == BackupHealthTracker.HealthLevel.HEALTHY) {
                                    Icons.Outlined.Backup
                                } else {
                                    Icons.Outlined.WarningAmber
                                },
                                contentDescription = null,
                                tint = backupTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            OnyxHorizontalText(
                                text = stringResource(R.string.profile_sec_backup_title),
                                fontFamily = ThmanyahSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = Label,
                                minFontSize = 12.sp
                            )
                            Text(
                                text = backupSub,
                                fontFamily = ThmanyahSerifTextFamily,
                                fontSize = 12.sp,
                                color = SecondaryLabel
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.profile_sec_open_backup),
                        tint = TertiaryLabel,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        ProgressiveTopBlurOverlay(
            backgroundColor = bgColor,
            topOffset = topOffset,
            scrollProgress = scrollProgress,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(18f)
        )

        FloatingHeaderCapsule(
            title = stringResource(R.string.profile_header_title),
            backButton = {
                CapsuleCloseButton(
                    onClick = onBack,
                    testTag = "profile_back_button"
                )
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(20f)
        )
    }
}

@Composable
private fun SecurityStatusRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    statusIcon: ImageVector,
    statusTint: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(iconTint.copy(alpha = 0.14f), OnyxShapes.InnerBadge),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = iconTint, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                OnyxHorizontalText(
                    text = title,
                    fontFamily = ThmanyahSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = Label,
                    minFontSize = 12.sp
                )
                Text(
                    text = subtitle,
                    fontFamily = ThmanyahSerifTextFamily,
                    fontSize = 12.sp,
                    color = SecondaryLabel
                )
            }
        }
        Icon(
            imageVector = statusIcon,
            contentDescription = null,
            tint = statusTint,
            modifier = Modifier.size(18.dp)
        )
    }
}
