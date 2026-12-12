package com.example.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crypto.TotpGenerator
import com.example.model.OnyxAccount
import com.example.ui.components.AccountCodeCard
import com.example.ui.components.CapsuleCloseButton
import com.example.ui.components.CardShape
import com.example.ui.components.FloatingHeaderCapsule
import com.example.ui.components.OnyxAtmosphericBackground
import com.example.ui.components.OnyxHeroLogo
import com.example.ui.components.OnyxHorizontalText
import com.example.ui.components.TopVignetteOverlay
import com.example.ui.components.onyxCardSurface
import com.example.ui.components.onyxHeaderContentTopPadding
import com.example.ui.theme.Label
import com.example.ui.theme.OnOnyxAccent
import com.example.ui.theme.OnyxAccent
import com.example.ui.theme.SecondaryLabel
import com.example.ui.theme.TertiaryLabel
import com.example.ui.theme.ThmanyahSansFamily
import com.example.ui.theme.ThmanyahSerifDisplayFamily
import com.example.ui.theme.ThmanyahSerifTextFamily

@Composable
fun TotpExplanationScreen(
    currentTimeSeconds: Long,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewAccount = remember {
        OnyxAccount(
            id = "preview_totp",
            issuer = "GitHub",
            accountName = "",
            secret = "JBSWY3DPEHPK3PXP",
            algorithm = "SHA-1",
            digits = 6,
            period = 30
        )
    }
    val remainingSeconds = TotpGenerator.getRemainingSeconds(previewAccount.period, currentTimeSeconds)
    val formattedCode = TotpGenerator.generateTotpOrNull(
        secretBase32 = previewAccount.secret,
        timeSeconds = currentTimeSeconds,
        period = previewAccount.period,
        digits = previewAccount.digits,
        algorithm = previewAccount.algorithm
    )?.let { TotpGenerator.formatCodeWithDot(it) } ?: "482 · 913"

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        OnyxAtmosphericBackground(
            modifier = modifier,
            topGlowIntensity = 1.1f,
            hasLowerAmbientGlow = true
        ) {
            val topPadding = onyxHeaderContentTopPadding(16.dp)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(top = topPadding, bottom = 28.dp, start = 24.dp, end = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    OnyxHeroLogo(size = 80.dp, cornerRadius = 22.dp)

                    Spacer(modifier = Modifier.height(24.dp))

                    OnyxHorizontalText(
                        text = "الرياضيات، ببساطة.",
                        fontFamily = ThmanyahSerifDisplayFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 30.sp,
                        minFontSize = 20.sp,
                        color = Label,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "مفتاحك والوقت يولّدان رمزاً متجدداً على جهازك فقط.",
                        fontFamily = ThmanyahSerifTextFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 16.sp,
                        color = SecondaryLabel,
                        lineHeight = 23.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    // Exact MainScreen verification card design
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onyxCardSurface(CardShape)
                    ) {
                        AccountCodeCard(
                            account = previewAccount,
                            formattedCode = formattedCode,
                            remainingSeconds = remainingSeconds,
                            isCopied = false,
                            onCopy = {},
                            onOpenDetails = {}
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Minimal horizontal 3-step summary without text clutter
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onyxCardSurface(CardShape)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StepPill(icon = Icons.Outlined.Key, label = "المفتاح")
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            tint = TertiaryLabel,
                            modifier = Modifier.size(14.dp)
                        )
                        StepPill(icon = Icons.Outlined.Schedule, label = "٣٠ ثانية")
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            tint = TertiaryLabel,
                            modifier = Modifier.size(14.dp)
                        )
                        StepPill(icon = Icons.Outlined.Shield, label = "رمز فوري", highlight = true)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Button(
                        onClick = onContinue,
                        modifier = Modifier
                            .testTag("totp_math_continue_button")
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(percent = 50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OnyxAccent,
                            contentColor = OnOnyxAccent
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp)
                    ) {
                        Text(
                            text = "متابعة",
                            fontFamily = ThmanyahSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp,
                            color = OnOnyxAccent,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "تخطي",
                        fontFamily = ThmanyahSansFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.sp,
                        color = OnyxAccent,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .testTag("totp_math_skip_button")
                            .clickable { onSkip() }
                            .padding(8.dp)
                    )
                }
            }

            TopVignetteOverlay()

            FloatingHeaderCapsule(
                title = "كيف يعمل؟",
                trailingIcon = {
                    CapsuleCloseButton(onClick = onBack, testTag = "totp_math_back_button")
                },
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
}

@Composable
private fun StepPill(
    icon: ImageVector,
    label: String,
    highlight: Boolean = false
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(
                    color = if (highlight) OnyxAccent.copy(alpha = 0.16f) else OnyxAccent.copy(alpha = 0.10f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = OnyxAccent,
                modifier = Modifier.size(15.dp)
            )
        }
        Text(
            text = label,
            fontFamily = ThmanyahSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = if (highlight) Label else SecondaryLabel,
            maxLines = 1,
            softWrap = false
        )
    }
}
