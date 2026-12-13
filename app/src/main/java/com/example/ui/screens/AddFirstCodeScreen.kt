package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.crypto.TotpGenerator
import com.example.model.OnyxAccount
import com.example.ui.components.AccountCodeCard
import com.example.ui.components.CardShape
import com.example.ui.components.FloatingCapsuleHeader
import com.example.ui.components.OnyxAtmosphericBackground
import com.example.ui.components.OnyxHorizontalText
import com.example.ui.components.ProgressiveTopBlurOverlay
import com.example.ui.components.onyxCardSurface
import com.example.ui.components.progressiveTopBlurContent
import com.example.ui.theme.Label
import com.example.ui.theme.OnOnyxAccent
import com.example.ui.theme.OnyxAccent
import com.example.ui.theme.SecondaryLabel
import com.example.ui.theme.ThmanyahSansFamily
import com.example.ui.theme.ThmanyahSerifDisplayFamily
import com.example.ui.theme.ThmanyahSerifTextFamily

@Composable
fun AddFirstCodeScreen(
    currentTimeSeconds: Long,
    onAddFirst: () -> Unit,
    onDoLater: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewAccount = remember {
        OnyxAccount(
            id = "preview_first",
            issuer = "Google",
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

    val bgColor = MaterialTheme.colorScheme.background
    val topOffset = WindowInsets.statusBars
        .union(WindowInsets.displayCutout)
        .asPaddingValues()
        .calculateTopPadding()
        .coerceAtLeast(14.dp)

    OnyxAtmosphericBackground(
        modifier = modifier,
        topGlowIntensity = 1.05f
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .progressiveTopBlurContent(
                    backgroundColor = bgColor,
                    topOffset = topOffset,
                    scrollProgress = { 0f },
                )
                .navigationBarsPadding()
                .padding(top = topOffset + 88.dp, bottom = 28.dp, start = 20.dp, end = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Central Area
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                OnyxHorizontalText(
                    text = stringResource(R.string.add_first_title),
                    fontFamily = ThmanyahSerifDisplayFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    minFontSize = 20.sp,
                    color = Label,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.add_first_subtitle),
                    fontFamily = ThmanyahSerifTextFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 15.sp,
                    color = SecondaryLabel,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(28.dp))

                // Exact MainScreen AccountCodeCard preview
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
            }

            // Bottom Actions
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = onAddFirst,
                    modifier = Modifier
                        .testTag("add_first_code_primary_button")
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
                        text = stringResource(R.string.empty_add_first_cta),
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
                    text = stringResource(R.string.add_first_later),
                    fontFamily = ThmanyahSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp,
                    color = OnyxAccent,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .testTag("add_first_code_later_button")
                        .clickable { onDoLater() }
                        .padding(8.dp)
                )
            }
        }

        ProgressiveTopBlurOverlay(
            backgroundColor = bgColor,
            topOffset = topOffset,
            scrollProgress = { 0f },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(18f),
        )

        // Two floating capsules like MainScreen
        FloatingCapsuleHeader(
            startContent = {
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        fontFamily = ThmanyahSerifDisplayFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Label
                    )
                }
            },
            endContent = {
                IconButton(
                    onClick = onSettingsClick,
                    modifier = Modifier.testTag("add_first_code_settings")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                        tint = SecondaryLabel,
                        modifier = Modifier.size(20.dp)
                    )
                }
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(20f)
        )
    }
}
