package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.OnyxAtmosphericBackground
import com.example.ui.components.OnyxHeroLogo
import com.example.ui.components.OnyxHorizontalText
import com.example.ui.theme.Label
import com.example.ui.theme.OnOnyxAccent
import com.example.ui.theme.OnyxAccent
import com.example.ui.theme.SecondaryLabel
import com.example.ui.theme.ThmanyahSansFamily
import com.example.ui.theme.ThmanyahSerifDisplayFamily
import com.example.ui.theme.ThmanyahSerifTextFamily

@Composable
fun WelcomeScreen(
    onContinue: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        OnyxAtmosphericBackground(
            modifier = modifier,
            topGlowIntensity = 1.1f,
            hasLowerAmbientGlow = true
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
            Spacer(modifier = Modifier.height(24.dp))

            // Central Hero Content
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.weight(1f)
            ) {
                // Onyx Hero Crest
                OnyxHeroLogo(size = 112.dp)

                Spacer(modifier = Modifier.height(32.dp))

                // Title
                OnyxHorizontalText(
                    text = "الثقة، بالأرقام.",
                    fontFamily = ThmanyahSerifDisplayFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 34.sp,
                    minFontSize = 22.sp,
                    color = Label,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Subtitle
                Text(
                    text = "مصادقة محلية. بلا حسابات. بلا تحليلات.",
                    fontFamily = ThmanyahSerifTextFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 17.sp,
                    color = SecondaryLabel,
                    lineHeight = 24.sp
                )
            }

            // Bottom Actions
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = onContinue,
                    modifier = Modifier
                        .testTag("welcome_continue_button")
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
                        color = OnOnyxAccent
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "تخطي",
                    fontFamily = ThmanyahSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp,
                    color = OnyxAccent,
                    modifier = Modifier
                        .testTag("welcome_skip_button")
                        .clickable { onSkip() }
                        .padding(8.dp)
                )
            }
            }
        }
    }
}
