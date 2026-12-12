package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.ui.components.CardShape
import com.example.ui.components.FloatingHeaderCapsule
import com.example.ui.components.IosSwitch
import com.example.ui.components.OnyxAtmosphericBackground
import com.example.ui.components.OnyxHorizontalText
import com.example.ui.components.TopVignetteOverlay
import com.example.ui.components.onyxCardSurface
import com.example.ui.components.onyxHeaderContentTopPadding
import com.example.ui.theme.*

@Composable
fun SettingsScreen(
    biometricEnabled: Boolean,
    autoLockOption: String,
    hideCodesWhenLocked: Boolean,
    onToggleBiometric: (Boolean) -> Unit,
    onAutoLockChange: (String) -> Unit,
    onToggleHideCodes: (Boolean) -> Unit,
    onNavigateToBackupSync: () -> Unit,
    onOpenWelcome: () -> Unit,
    onOpenTotpMath: () -> Unit,
    onOpenLicenses: () -> Unit,
    modifier: Modifier = Modifier
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        OnyxAtmosphericBackground(
            modifier = modifier,
            topGlowIntensity = 1.0f
        ) {
            val topPadding = onyxHeaderContentTopPadding(16.dp)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(top = topPadding, bottom = 120.dp, start = 16.dp, end = 16.dp)
            ) {
                // Profile Banner Card
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onyxCardSurface(CardShape)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .background(TertiarySystemBackground, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "م",
                            fontFamily = ThmanyahSerifDisplayFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            color = Label
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "محمد",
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
                                tint = OnyxAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Onyx لأندرويد · الحماية البيومترية نشطة",
                                fontFamily = ThmanyahSerifTextFamily,
                                fontSize = 12.sp,
                                color = SecondaryLabel,
                                maxLines = 1
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = TertiaryLabel,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Section: الأمان والخصوصية
                SectionHeader("الأمان والخصوصية")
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
                                OnyxHorizontalText(text = "القفل البيومتري", fontFamily = ThmanyahSansFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Label, minFontSize = 12.sp)
                                OnyxHorizontalText(text = "بصمة الإصبع والوجه لأندرويد", fontFamily = ThmanyahSerifTextFamily, fontWeight = FontWeight.Normal, fontSize = 11.sp, color = SecondaryLabel, minFontSize = 10.sp)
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
                                onAutoLockChange(if (autoLockOption == "فوراً") "بعد دقيقة واحدة" else "فوراً")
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
                            OnyxHorizontalText(text = "القفل التلقائي", fontFamily = ThmanyahSansFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp, color = Label, minFontSize = 13.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = autoLockOption, fontFamily = ThmanyahSansFamily, fontSize = 15.sp, color = SecondaryLabel, maxLines = 1, softWrap = false)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, null, tint = TertiaryLabel, modifier = Modifier.size(16.dp))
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
                            OnyxHorizontalText(text = "إخفاء الرموز في القائمة", fontFamily = ThmanyahSansFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp, color = Label, minFontSize = 13.sp)
                        }
                        IosSwitch(
                            checked = hideCodesWhenLocked,
                            onCheckedChange = onToggleHideCodes,
                            testTag = "switch_hide_codes"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Section: المزامنة والنسخ الاحتياطي
                SectionHeader("المزامنة والنسخ الاحتياطي")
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
                                OnyxHorizontalText(text = "خزنة Onyx المشفرة", fontFamily = ThmanyahSansFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Label, minFontSize = 12.sp)
                                OnyxHorizontalText(text = "ملفات .ox محلية بتشفير AES-256", fontFamily = ThmanyahSerifTextFamily, fontWeight = FontWeight.Normal, fontSize = 11.sp, color = SecondaryLabel, minFontSize = 10.sp)
                            }
                        }
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, null, tint = TertiaryLabel, modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "الحسابات مشفّرة على الجهاز عبر Android Keystore، وملفات .ox مشفّرة بكلمة مرورك قبل الحفظ.",
                    fontFamily = ThmanyahSerifTextFamily,
                    fontSize = 12.sp,
                    color = TertiaryLabel,
                    lineHeight = 17.sp,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Spacer(modifier = Modifier.height(20.dp))

                SectionHeader("التجربة والدليل")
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
                            text = "شاشة الترحيب (الثقة، بالأرقام)",
                            fontFamily = ThmanyahSansFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 16.sp,
                            color = Label,
                            minFontSize = 13.sp,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, null, tint = TertiaryLabel, modifier = Modifier.size(16.dp))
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
                            text = "شرح TOTP (الرياضيات، ببساطة)",
                            fontFamily = ThmanyahSansFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 16.sp,
                            color = Label,
                            minFontSize = 13.sp,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, null, tint = TertiaryLabel, modifier = Modifier.size(16.dp))
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                SectionHeader("حول التطبيق")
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
                            Text(text = "الإصدار", fontFamily = ThmanyahSansFamily, fontSize = 16.sp, color = Label)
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
                            OnyxHorizontalText(text = "التراخيص مفتوحة المصدر", fontFamily = ThmanyahSansFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp, color = Label, minFontSize = 13.sp)
                        }
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, null, tint = TertiaryLabel, modifier = Modifier.size(16.dp))
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "بلا حسابات · بلا خوادم · كل شيء على جهازك",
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

            TopVignetteOverlay()

            // Title lives in its own capsule on the leading (right) edge; navigation is via the bottom bar.
            FloatingHeaderCapsule(
                title = "الإعدادات",
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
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
