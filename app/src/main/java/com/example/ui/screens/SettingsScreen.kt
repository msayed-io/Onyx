package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.BuildConfig
import com.example.R
import com.example.security.SecurityPreferences
import com.example.ui.components.CardShape
import com.example.ui.components.FloatingHeaderCapsule
import com.example.ui.components.IosSwitch
import com.example.ui.components.OnyxAtmosphericBackground
import com.example.ui.components.OnyxEmblem
import com.example.ui.components.OnyxHorizontalText
import com.example.ui.components.OnyxProfileAvatar
import com.example.ui.components.ProgressiveTopBlurOverlay
import com.example.ui.components.onyxCardSurface
import com.example.ui.components.progressiveTopBlurContent
import com.example.ui.theme.*

@Composable
fun SettingsScreen(
    biometricEnabled: Boolean,
    autoLockOption: String,
    hideCodesWhenLocked: Boolean,
    profileName: String = "",
    profileAvatarPath: String? = null,
    profileAvatarVersion: Int = 0,
    unbackedChangesCount: Int = 0,
    trashedCount: Int = 0,
    onToggleBiometric: (Boolean) -> Unit,
    onAutoLockChange: (String) -> Unit,
    onToggleHideCodes: (Boolean) -> Unit,
    onOpenProfile: () -> Unit = {},
    onNavigateToBackupSync: () -> Unit,
    onOpenTrash: () -> Unit = {},
    onOpenWelcome: () -> Unit,
    onOpenTotpMath: () -> Unit,
    onOpenLicenses: () -> Unit,
    modifier: Modifier = Modifier
) {
    val normalizedAutoLock = SecurityPreferences.normalizeAutoLock(autoLockOption)
    val autoLockLabel = stringResource(
        if (normalizedAutoLock == SecurityPreferences.AUTO_LOCK_ONE_MINUTE) {
            R.string.auto_lock_one_minute
        } else {
            R.string.auto_lock_immediate
        }
    )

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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .progressiveTopBlurContent(
                    backgroundColor = bgColor,
                    topOffset = topOffset,
                    scrollProgress = scrollProgress,
                )
                .verticalScroll(scrollState)
                .padding(top = topOffset + 88.dp, bottom = 120.dp, start = 16.dp, end = 16.dp)
        ) {
            val defaultProfileName = stringResource(R.string.settings_profile_default_name)
            val resolvedProfileName = profileName.trim().ifBlank { defaultProfileName }

            // Profile Banner Card -> opens Profile & Security Dashboard
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onyxCardSurface(CardShape)
                    .clickable { onOpenProfile() }
                    .padding(16.dp)
                    .testTag("settings_profile_card"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OnyxProfileAvatar(
                    displayName = resolvedProfileName,
                    defaultName = defaultProfileName,
                    avatarPath = profileAvatarPath,
                    avatarVersion = profileAvatarVersion,
                    size = 54.dp,
                    badgeFontSize = 24.sp
                )

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = resolvedProfileName,
                        fontFamily = ThmanyahSerifDisplayFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Label
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            tint = if (biometricEnabled) SystemGreen else OnyxAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        OnyxHorizontalText(
                            text = stringResource(
                                if (biometricEnabled) R.string.settings_profile_status_protected
                                else R.string.settings_profile_status_local
                            ),
                            fontFamily = ThmanyahSerifTextFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 12.sp,
                            minFontSize = 10.sp,
                            color = SecondaryLabel
                        )
                    }
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = TertiaryLabel,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Section: Security & Privacy
            SectionHeader(stringResource(R.string.settings_section_security))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onyxCardSurface(CardShape)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .padding(horizontal = 16.dp),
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
                            Icon(Icons.Outlined.Fingerprint, null, tint = OnyxAccent, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            OnyxHorizontalText(text = stringResource(R.string.settings_biometric_title), fontFamily = ThmanyahSansFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Label, minFontSize = 12.sp)
                            OnyxHorizontalText(text = stringResource(R.string.settings_biometric_subtitle), fontFamily = ThmanyahSerifTextFamily, fontWeight = FontWeight.Normal, fontSize = 11.sp, color = SecondaryLabel, minFontSize = 10.sp)
                        }
                    }
                    IosSwitch(
                        checked = biometricEnabled,
                        onCheckedChange = onToggleBiometric,
                        testTag = "switch_biometric"
                    )
                }

                HorizontalDivider(thickness = 0.5.dp, color = Separator, modifier = Modifier.padding(horizontal = 16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clickable {
                            onAutoLockChange(
                                if (normalizedAutoLock == SecurityPreferences.AUTO_LOCK_IMMEDIATE) {
                                    SecurityPreferences.AUTO_LOCK_ONE_MINUTE
                                } else {
                                    SecurityPreferences.AUTO_LOCK_IMMEDIATE
                                }
                            )
                        }
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Icon(Icons.Outlined.Timer, null, tint = Label, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        OnyxHorizontalText(text = stringResource(R.string.settings_auto_lock_title), fontFamily = ThmanyahSansFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp, color = Label, minFontSize = 13.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = autoLockLabel, fontFamily = ThmanyahSansFamily, fontSize = 15.sp, color = SecondaryLabel, maxLines = 1, softWrap = false)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = TertiaryLabel, modifier = Modifier.size(16.dp))
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = Separator, modifier = Modifier.padding(horizontal = 16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        Icon(Icons.Outlined.VisibilityOff, null, tint = Label, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        OnyxHorizontalText(text = stringResource(R.string.settings_hide_codes_title), fontFamily = ThmanyahSansFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp, color = Label, minFontSize = 13.sp)
                    }
                    IosSwitch(
                        checked = hideCodesWhenLocked,
                        onCheckedChange = onToggleHideCodes,
                        testTag = "switch_hide_codes"
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Section: Sync & Backup
            SectionHeader(stringResource(R.string.settings_section_backup))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onyxCardSurface(CardShape)
            ) {
                Row(
                    modifier = Modifier
                        .testTag("settings_backup_row")
                        .fillMaxWidth()
                        .height(54.dp)
                        .clickable { onNavigateToBackupSync() }
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Icon(Icons.Outlined.Security, null, tint = Label, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            OnyxHorizontalText(text = stringResource(R.string.settings_vault_title), fontFamily = ThmanyahSansFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Label, minFontSize = 12.sp)
                            OnyxHorizontalText(
                                text = if (unbackedChangesCount > 0) {
                                    stringResource(R.string.settings_vault_needs_backup, unbackedChangesCount)
                                } else {
                                    stringResource(R.string.settings_vault_subtitle)
                                },
                                fontFamily = ThmanyahSerifTextFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 11.sp,
                                color = if (unbackedChangesCount > 0) SystemOrange else SecondaryLabel,
                                minFontSize = 10.sp
                            )
                        }
                    }
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = TertiaryLabel, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.settings_backup_footer),
                fontFamily = ThmanyahSerifTextFamily,
                fontSize = 12.sp,
                color = TertiaryLabel,
                lineHeight = 17.sp,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Section: Deleted Accounts (30-Day Trash)
            SectionHeader(stringResource(R.string.settings_section_trash))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onyxCardSurface(CardShape)
            ) {
                Row(
                    modifier = Modifier
                        .testTag("settings_trash_row")
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable { onOpenTrash() }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = if (trashedCount > 0) SystemOrange else Label,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            OnyxHorizontalText(
                                text = stringResource(R.string.settings_trash_title),
                                fontFamily = ThmanyahSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = Label,
                                minFontSize = 12.sp
                            )
                            OnyxHorizontalText(
                                text = if (trashedCount > 0) {
                                    stringResource(
                                        R.string.settings_trash_subtitle_count,
                                        pluralStringResource(R.plurals.accounts_count, trashedCount, trashedCount)
                                    )
                                } else {
                                    stringResource(R.string.settings_trash_subtitle_empty)
                                },
                                fontFamily = ThmanyahSerifTextFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 11.sp,
                                color = if (trashedCount > 0) SystemOrange else SecondaryLabel,
                                minFontSize = 10.sp
                            )
                        }
                    }
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = TertiaryLabel, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            SectionHeader(stringResource(R.string.settings_section_guide))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onyxCardSurface(CardShape)
            ) {
                Row(
                    modifier = Modifier
                        .testTag("settings_welcome_row")
                        .fillMaxWidth()
                        .height(52.dp)
                        .clickable { onOpenWelcome() }
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OnyxHorizontalText(
                        text = stringResource(R.string.settings_welcome_row),
                        fontFamily = ThmanyahSansFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 16.sp,
                        color = Label,
                        minFontSize = 13.sp,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = TertiaryLabel, modifier = Modifier.size(16.dp))
                }

                HorizontalDivider(thickness = 0.5.dp, color = Separator, modifier = Modifier.padding(horizontal = 16.dp))

                Row(
                    modifier = Modifier
                        .testTag("settings_totp_math_row")
                        .fillMaxWidth()
                        .height(52.dp)
                        .clickable { onOpenTotpMath() }
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OnyxHorizontalText(
                        text = stringResource(R.string.settings_totp_math_row),
                        fontFamily = ThmanyahSansFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 16.sp,
                        color = Label,
                        minFontSize = 13.sp,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = TertiaryLabel, modifier = Modifier.size(16.dp))
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            SectionHeader(stringResource(R.string.settings_section_about))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onyxCardSurface(CardShape)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Info, null, tint = Label, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(text = stringResource(R.string.settings_version_row), fontFamily = ThmanyahSansFamily, fontSize = 16.sp, color = Label)
                    }
                    Text(text = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", fontFamily = ThmanyahSansFamily, fontSize = 14.sp, color = SecondaryLabel)
                }

                HorizontalDivider(thickness = 0.5.dp, color = Separator, modifier = Modifier.padding(horizontal = 16.dp))

                Row(
                    modifier = Modifier
                        .testTag("settings_licenses_row")
                        .fillMaxWidth()
                        .height(52.dp)
                        .clickable { onOpenLicenses() }
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Icon(Icons.Outlined.Description, null, tint = Label, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        OnyxHorizontalText(text = stringResource(R.string.settings_licenses_row), fontFamily = ThmanyahSansFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp, color = Label, minFontSize = 13.sp)
                    }
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = TertiaryLabel, modifier = Modifier.size(16.dp))
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                OnyxEmblem(
                    size = 36.dp,
                    contentDescription = stringResource(R.string.cd_brand_logo)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.settings_footer_privacy),
                    fontFamily = ThmanyahSerifTextFamily,
                    fontSize = 11.sp,
                    color = SecondaryLabel
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Onyx Authenticator © 2025",
                    fontFamily = ThmanyahSansFamily,
                    fontSize = 11.sp,
                    color = TertiaryLabel
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }

        ProgressiveTopBlurOverlay(
            backgroundColor = bgColor,
            topOffset = topOffset,
            scrollProgress = scrollProgress,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(18f),
        )

        // Title lives in its own capsule on the leading edge; navigation is via the bottom bar.
        FloatingHeaderCapsule(
            title = stringResource(R.string.settings_header_title),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(20f)
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        fontFamily = ThmanyahSerifTextFamily,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = SecondaryLabel,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
    )
}
