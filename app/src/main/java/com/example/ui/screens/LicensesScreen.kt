package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.ui.components.CapsuleCloseButton
import com.example.ui.components.CardShape
import com.example.ui.components.FloatingHeaderCapsule
import com.example.ui.components.OnyxAtmosphericBackground
import com.example.ui.components.ProgressiveTopBlurOverlay
import com.example.ui.components.onyxCardSurface
import com.example.ui.components.progressiveTopBlurContent
import com.example.ui.theme.Label
import com.example.ui.theme.SecondaryLabel
import com.example.ui.theme.Separator
import com.example.ui.theme.ThmanyahSansFamily
import com.example.ui.theme.ThmanyahSerifTextFamily

@Composable
fun LicensesScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val fontsName = stringResource(R.string.license_fonts_name)
    val fontsType = stringResource(R.string.license_fonts_type)
    val licenses = listOf(
        "AndroidX (Compose, Activity, Lifecycle, Biometric, Security-Crypto, DocumentFile, CameraX, Core)" to "Apache License 2.0",
        "Kotlin & kotlinx.coroutines — JetBrains" to "Apache License 2.0",
        "Google ML Kit Barcode Scanning" to "Google APIs Terms of Service",
        "ZXing Core (QR Code Generation)" to "Apache License 2.0",
        "Accompanist Permissions — Google" to "Apache License 2.0",
        fontsName to fontsType,
        "Material Symbols / Icons — Google" to "Apache License 2.0"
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

    OnyxAtmosphericBackground(modifier = modifier, topGlowIntensity = 0.95f) {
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
                text = stringResource(R.string.licenses_subtitle),
                fontFamily = ThmanyahSerifTextFamily,
                fontSize = 15.sp,
                color = SecondaryLabel,
                modifier = Modifier.padding(start = 8.dp, bottom = 16.dp)
            )
            Column(modifier = Modifier.fillMaxWidth().onyxCardSurface(CardShape)) {
                licenses.forEachIndexed { index, (name, license) ->
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Text(text = name, fontFamily = ThmanyahSansFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Label)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(text = license, fontFamily = ThmanyahSerifTextFamily, fontSize = 13.sp, color = SecondaryLabel)
                    }
                    if (index < licenses.size - 1) {
                        HorizontalDivider(thickness = 0.5.dp, color = Separator, modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }
            }
        }
        ProgressiveTopBlurOverlay(
            backgroundColor = bgColor,
            topOffset = topOffset,
            scrollProgress = scrollProgress,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(18f),
        )
        FloatingHeaderCapsule(
            title = stringResource(R.string.licenses_header_title),
            trailingIcon = { CapsuleCloseButton(onClick = onBack, testTag = "licenses_back_button") },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(20f)
        )
    }
}
