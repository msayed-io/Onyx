package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crypto.TotpGenerator
import com.example.model.OnyxAccount
import com.example.ui.components.AccountCodeCard
import com.example.ui.components.CardShape
import com.example.ui.components.CopiedToast
import com.example.ui.components.FloatingHeaderCapsule
import com.example.ui.components.OnyxAtmosphericBackground
import com.example.ui.components.TopVignetteOverlay
import com.example.ui.components.onyxCardSurface
import com.example.ui.components.onyxHeaderContentTopPadding
import com.example.ui.theme.*

@Composable
fun SearchScreen(
    accounts: List<OnyxAccount>,
    searchQuery: String,
    currentTimeSeconds: Long,
    copiedCodeId: String?,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onAccountClick: (OnyxAccount) -> Unit,
    onCopyCode: (OnyxAccount) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val filtered = if (searchQuery.isBlank()) {
        accounts
    } else {
        accounts.filter {
            it.issuer.contains(searchQuery, ignoreCase = true) ||
                    it.accountName.contains(searchQuery, ignoreCase = true)
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        OnyxAtmosphericBackground(
            modifier = modifier,
            topGlowIntensity = 1.0f
        ) {
            val topPadding = onyxHeaderContentTopPadding(12.dp)
            // Scrollable Content
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = topPadding,
                    bottom = 32.dp,
                    start = 16.dp,
                    end = 16.dp
                )
            ) {
                // Search Bar Box
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .onyxCardSurface(RoundedCornerShape(percent = 50))
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = SecondaryLabel,
                                modifier = Modifier.size(20.dp)
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = onQueryChange,
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        fontFamily = ThmanyahSansFamily,
                                        fontSize = 16.sp,
                                        color = Label
                                    ),
                                    cursorBrush = SolidColor(OnyxAccent),
                                    modifier = Modifier
                                        .testTag("search_input_field")
                                        .weight(1f),
                                    decorationBox = { innerTextField ->
                                        if (searchQuery.isEmpty()) {
                                            Text(
                                                text = "بحث في الحسابات",
                                                fontFamily = ThmanyahSansFamily,
                                                fontSize = 16.sp,
                                                color = TertiaryLabel
                                            )
                                        }
                                        innerTextField()
                                    }
                                )
                            }

                            if (searchQuery.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Outlined.Cancel,
                                    contentDescription = "مسح البحث",
                                    tint = SecondaryLabel,
                                    modifier = Modifier
                                        .testTag("clear_search_button")
                                        .size(18.dp)
                                        .clickable { onClearQuery() }
                                )
                            }
                        }
                    }
                }

                // Results count header
                item {
                    Text(
                        text = "النتائج (${filtered.size})",
                        fontFamily = ThmanyahSerifTextFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = SecondaryLabel,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }

                // Results List
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onyxCardSurface(CardShape)
                    ) {
                        if (filtered.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (searchQuery.isBlank()) "لا توجد حسابات مسجلة" else "لا توجد نتائج مطابقة لـ \"$searchQuery\"",
                                    fontFamily = ThmanyahSerifTextFamily,
                                    fontSize = 14.sp,
                                    color = SecondaryLabel
                                )
                            }
                        } else {
                            filtered.forEachIndexed { index, account ->
                                val code = TotpGenerator.generateTotpOrNull(
                                    secretBase32 = account.secret,
                                    timeSeconds = currentTimeSeconds,
                                    period = account.period,
                                    digits = account.digits,
                                    algorithm = account.algorithm
                                )
                                val formattedCode = code?.let { TotpGenerator.formatCodeWithDot(it) } ?: TotpGenerator.INVALID_CODE_LABEL
                                val remainingSeconds = TotpGenerator.getRemainingSeconds(account.period, currentTimeSeconds)
                                val isCopied = copiedCodeId == account.id

                                AccountCodeCard(
                                    account = account,
                                    formattedCode = formattedCode,
                                    remainingSeconds = remainingSeconds,
                                    isCopied = isCopied,
                                    onCopy = { onCopyCode(account) },
                                    onOpenDetails = { onAccountClick(account) }
                                )

                                if (index < filtered.size - 1) {
                                    HorizontalDivider(
                                        thickness = 0.5.dp,
                                        color = Separator,
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = "يتم توليد رموز التحقق محلياً على هذا الجهاز دون اتصال بالإنترنت.",
                        fontFamily = ThmanyahSerifTextFamily,
                        fontSize = 12.sp,
                        color = TertiaryLabel,
                        lineHeight = 16.sp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }

            // Top Vignette Overlay
            TopVignetteOverlay()

            // Floating Top Header Capsule
            CopiedToast(
                visible = copiedCodeId != null,
                modifier = Modifier.align(Alignment.BottomCenter)
            )

            FloatingHeaderCapsule(
                title = "بحث",
                trailingIcon = {
                    Text(
                        text = "إلغاء",
                        fontFamily = ThmanyahSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = OnyxAccent,
                        modifier = Modifier
                            .testTag("search_cancel_button")
                            .clickable { onCancel() }
                    )
                },
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
}
