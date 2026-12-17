package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.crypto.TotpGenerator
import com.example.model.OnyxAccount
import com.example.ui.components.AccountCodeCard
import com.example.ui.components.CardShape
import com.example.ui.components.CopiedToast
import com.example.ui.components.FloatingHeaderCapsule
import com.example.ui.components.OnyxAtmosphericBackground
import com.example.ui.components.ProgressiveTopBlurOverlay
import com.example.ui.components.onyxCardSurface
import com.example.ui.components.progressiveTopBlurContent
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
    onIncrementCounter: (OnyxAccount) -> Unit = {},
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val invalidCodeLabel = stringResource(R.string.invalid_code_label)
    val filtered = if (searchQuery.isBlank()) {
        accounts
    } else {
        accounts.filter {
            it.displayName.contains(searchQuery, ignoreCase = true) ||
                it.issuer.contains(searchQuery, ignoreCase = true) ||
                it.accountName.contains(searchQuery, ignoreCase = true)
        }
    }

    val bgColor = MaterialTheme.colorScheme.background
    val listState = rememberLazyListState()
    val fadeTriggerPx = with(LocalDensity.current) { 28.dp.toPx().coerceAtLeast(1f) }
    val scrollProgress: () -> Float = {
        if (listState.firstVisibleItemIndex > 0) 1f
        else (listState.firstVisibleItemScrollOffset / fadeTriggerPx).coerceIn(0f, 1f)
    }
    val topOffset = WindowInsets.statusBars
        .union(WindowInsets.displayCutout)
        .asPaddingValues()
        .calculateTopPadding()
        .coerceAtLeast(14.dp)

    OnyxAtmosphericBackground(
        modifier = modifier,
        topGlowIntensity = 1.0f
    ) {
        // Scrollable Content
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .progressiveTopBlurContent(
                    backgroundColor = bgColor,
                    topOffset = topOffset,
                    scrollProgress = scrollProgress,
                ),
            contentPadding = PaddingValues(
                top = topOffset + 88.dp,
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
                                        text = stringResource(R.string.search_placeholder),
                                        fontFamily = ThmanyahSansFamily,
                                        fontSize = 16.sp,
                                        color = TertiaryLabel
                                    )
                                }
                                innerTextField()
                            }
                        )

                        if (searchQuery.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Outlined.Cancel,
                                contentDescription = stringResource(R.string.cd_clear_search),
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
                    text = stringResource(R.string.search_results_count, filtered.size),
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
                                text = if (searchQuery.isBlank()) {
                                    stringResource(R.string.search_empty_accounts)
                                } else {
                                    stringResource(R.string.search_no_matches, searchQuery)
                                },
                                fontFamily = ThmanyahSerifTextFamily,
                                fontSize = 14.sp,
                                color = SecondaryLabel
                            )
                        }
                    } else {
                        filtered.forEachIndexed { index, account ->
                            val code = TotpGenerator.generateCodeForAccountOrNull(
                                account = account,
                                timeSeconds = currentTimeSeconds
                            )
                            val formattedCode = code?.let { TotpGenerator.formatCodeWithDot(it) } ?: invalidCodeLabel
                            val remainingSeconds = TotpGenerator.getRemainingSeconds(account.effectivePeriod, currentTimeSeconds)
                            val isCopied = copiedCodeId == account.id

                            AccountCodeCard(
                                account = account,
                                formattedCode = formattedCode,
                                remainingSeconds = remainingSeconds,
                                isCopied = isCopied,
                                onCopy = { onCopyCode(account) },
                                onOpenDetails = { onAccountClick(account) },
                                onIncrementCounter = if (account.isHotp) ({ onIncrementCounter(account) }) else null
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
                    text = stringResource(R.string.search_offline_notice),
                    fontFamily = ThmanyahSerifTextFamily,
                    fontSize = 12.sp,
                    color = TertiaryLabel,
                    lineHeight = 16.sp,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(24.dp))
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

        // Floating Top Header Capsule
        CopiedToast(
            visible = copiedCodeId != null,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        FloatingHeaderCapsule(
            title = stringResource(R.string.search_header_title),
            trailingIcon = {
                Text(
                    text = stringResource(R.string.action_cancel),
                    fontFamily = ThmanyahSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = OnyxAccent,
                    modifier = Modifier
                        .testTag("search_cancel_button")
                        .padding(horizontal = 12.dp)
                        .clickable { onCancel() }
                )
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(20f)
        )
    }
}
